import assert from "node:assert/strict";
import { after, before, test } from "node:test";
import { createApp } from "../src/app.js";

let server;
let baseUrl;
const calls = [];

before(async () => {
  const app = createApp({
    generateResponse: async (mode, message) => {
      calls.push({ mode, message });
      return ["alternativa 1", "alternativa 2", "alternativa 3"];
    },
  });
  server = app.listen(0, "127.0.0.1");
  await new Promise((resolve) => server.once("listening", resolve));
  baseUrl = `http://127.0.0.1:${server.address().port}`;
});

after(async () => {
  await new Promise((resolve, reject) => server.close((error) => error ? reject(error) : resolve()));
});

test("health responde sin requerir una clave en el cliente", async () => {
  const response = await fetch(`${baseUrl}/health`);
  assert.equal(response.status, 200);
  assert.deepEqual(await response.json(), { status: "ok" });
});

test("valida modo y texto antes de llamar al generador", async () => {
  const invalidMode = await fetch(`${baseUrl}/api/generate`, {
    method: "POST",
    headers: { "content-type": "application/json" },
    body: JSON.stringify({ mode: "unknown", message: "Hola" }),
  });
  assert.equal(invalidMode.status, 400);

  const emptyMessage = await fetch(`${baseUrl}/api/generate`, {
    method: "POST",
    headers: { "content-type": "application/json" },
    body: JSON.stringify({ mode: "reply", message: "  " }),
  });
  assert.equal(emptyMessage.status, 400);

  const invalidImage = await fetch(`${baseUrl}/api/generate`, {
    method: "POST",
    headers: { "content-type": "application/json" },
    body: JSON.stringify({
      mode: "reply",
      message: "",
      image: { mimeType: "image/png", data: "aGVsbG8=" },
    }),
  });
  assert.equal(invalidImage.status, 400);
  assert.equal(calls.length, 0);
});

test("pasa el mensaje validado al generador y devuelve sus alternativas", async () => {
  const response = await fetch(`${baseUrl}/api/generate`, {
    method: "POST",
    headers: { "content-type": "application/json" },
    body: JSON.stringify({ mode: "reply", message: "  Hola  " }),
  });
  assert.equal(response.status, 200);
  assert.deepEqual(await response.json(), {
    alternatives: ["alternativa 1", "alternativa 2", "alternativa 3"],
  });
  assert.deepEqual(calls, [{ mode: "reply", message: "Hola" }]);
});

test("traduce fallos del proveedor a un error explicito sin filtrar detalles", async () => {
  const app = createApp({
    generateResponse: async () => {
      throw new Error("detalle interno");
    },
  });
  const failingServer = app.listen(0, "127.0.0.1");
  await new Promise((resolve) => failingServer.once("listening", resolve));
  try {
    const response = await fetch(`http://127.0.0.1:${failingServer.address().port}/api/generate`, {
      method: "POST",
      headers: { "content-type": "application/json" },
      body: JSON.stringify({ mode: "reply", message: "Hola" }),
    });
    assert.equal(response.status, 502);
    assert.match((await response.json()).error, /Gemini/);
  } finally {
    await new Promise((resolve) => failingServer.close(resolve));
  }
});

test("aplica el limite por IP del cliente detras del proxy", async () => {
  const app = createApp({
    generateResponse: async () => ["respuesta"],
    rateLimitMax: 1,
  });
  const limitedServer = app.listen(0, "127.0.0.1");
  await new Promise((resolve) => limitedServer.once("listening", resolve));
  const url = `http://127.0.0.1:${limitedServer.address().port}/api/generate`;
  const request = (ip) => fetch(url, {
    method: "POST",
    headers: {
      "content-type": "application/json",
      "x-forwarded-for": ip,
    },
    body: JSON.stringify({ mode: "reply", message: "Hola" }),
  });

  try {
    assert.equal((await request("198.51.100.10")).status, 200);
    assert.equal((await request("198.51.100.10")).status, 429);
    assert.equal((await request("198.51.100.11")).status, 200);
  } finally {
    await new Promise((resolve, reject) => limitedServer.close((error) => error ? reject(error) : resolve()));
  }
});

test("acepta una imagen JPEG sin texto y la pasa al generador", async () => {
  let receivedImage;
  const imageServer = createApp({
    generateResponse: async (_mode, message, image) => {
      assert.equal(message, "");
      receivedImage = image;
      return ["respuesta sobre la imagen"];
    },
  }).listen(0, "127.0.0.1");
  await new Promise((resolve) => imageServer.once("listening", resolve));

  try {
    const response = await fetch(`http://127.0.0.1:${imageServer.address().port}/api/generate`, {
      method: "POST",
      headers: { "content-type": "application/json" },
      body: JSON.stringify({
        mode: "reply",
        message: "",
        image: { mimeType: "image/jpeg", data: "aGVsbG8=" },
      }),
    });
    assert.equal(response.status, 200);
    assert.deepEqual(receivedImage, { mimeType: "image/jpeg", data: "aGVsbG8=" });
  } finally {
    await new Promise((resolve, reject) => imageServer.close((error) => error ? reject(error) : resolve()));
  }
});

import assert from "node:assert/strict";
import { test } from "node:test";
import { createGeminiGenerator } from "../src/gemini.js";

test("Gemini generator envia modo y texto al proveedor y acepta tres opciones", async () => {
  let requestUrl;
  let requestOptions;
  const generate = createGeminiGenerator({
    apiKey: "test-key",
    fetchImpl: async (url, options) => {
      requestUrl = url;
      requestOptions = options;
      return Response.json({
        candidates: [{ content: { parts: [{ text: '{"alternatives":["Una","Dos","Tres"]}' }] } }],
      });
    },
  });

  const result = await generate("reply", "Me escribio: hola");
  assert.deepEqual(result, ["Una", "Dos", "Tres"]);
  assert.equal(new URL(requestUrl).searchParams.get("key"), "test-key");
  assert.match(new URL(requestUrl).pathname, /models\/gemini-3\.5-flash-lite:generateContent$/);
  assert.match(JSON.parse(requestOptions.body).contents[0].parts[0].text, /Me escribio: hola/);
});

test("Gemini generator envia imagenes como contenido multimodal", async () => {
  let requestBody;
  const generate = createGeminiGenerator({
    apiKey: "test-key",
    fetchImpl: async (_url, options) => {
      requestBody = JSON.parse(options.body);
      return Response.json({
        candidates: [{ content: { parts: [{ text: '{"alternatives":["Le responderia con calma."]}' }] } }],
      });
    },
  });

  await generate("analyzer", "¿Qué debería responder?", {
    mimeType: "image/jpeg",
    data: "aGVsbG8=",
  });

  const parts = requestBody.contents[0].parts;
  assert.match(parts[0].text, /Tambien recibiras una imagen/);
  assert.deepEqual(parts[1], { inlineData: { mimeType: "image/jpeg", data: "aGVsbG8=" } });
});

test("Gemini generator rechaza una clave ausente y una respuesta mal formada", async () => {
  assert.throws(() => createGeminiGenerator({ apiKey: "" }), /GEMINI_API_KEY/);

  const generate = createGeminiGenerator({
    apiKey: "test-key",
    fetchImpl: async () => Response.json({
      candidates: [{ content: { parts: [{ text: '{"alternatives":["solo una"]}' }] } }],
    }),
  });
  await assert.rejects(generate("reply", "Hola"), /numero esperado/);
});

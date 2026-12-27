import { createPrompt, expectedAlternativeCount } from "./prompts.js";

export function createGeminiGenerator({
  apiKey,
  model = "gemini-3.5-flash-lite",
  fetchImpl = fetch,
}) {
  if (!apiKey) throw new Error("Falta configurar GEMINI_API_KEY en el servidor.");

  return async function generate(mode, message, image) {
    const url = new URL(
      `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(model)}:generateContent`,
    );
    url.searchParams.set("key", apiKey);

    const response = await fetchImpl(url, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      signal: AbortSignal.timeout(45_000),
      body: JSON.stringify({
        contents: [{
          parts: [
            { text: createPrompt(mode, message, image !== undefined) },
            ...(image ? [{ inlineData: { mimeType: image.mimeType, data: image.data } }] : []),
          ],
        }],
        generationConfig: {
          responseMimeType: "application/json",
          responseSchema: {
            type: "OBJECT",
            properties: {
              alternatives: {
                type: "ARRAY",
                items: { type: "STRING" },
              },
            },
            required: ["alternatives"],
          },
        },
      }),
    });

    const payload = await response.json().catch(() => null);
    if (!response.ok) {
      const message = payload?.error?.message;
      throw new Error(message || `Gemini respondio con estado ${response.status}.`);
    }

    const text = payload?.candidates?.[0]?.content?.parts
      ?.map((part) => part.text || "")
      .join("")
      .trim();
    if (!text) throw new Error("Gemini no devolvio contenido. Intenta de nuevo.");

    let result;
    try {
      result = JSON.parse(text);
    } catch {
      throw new Error("Gemini devolvio una respuesta con formato no valido.");
    }

    const alternatives = result?.alternatives;
    if (
      !Array.isArray(alternatives) ||
      alternatives.length !== expectedAlternativeCount(mode) ||
      alternatives.some((item) => typeof item !== "string" || !item.trim())
    ) {
      throw new Error("Gemini no devolvio el numero esperado de respuestas.");
    }

    return alternatives.map((item) => item.trim());
  };
}

import express from "express";
import helmet from "helmet";
import { rateLimit } from "express-rate-limit";
import { MODES } from "./prompts.js";

export function createApp({ generateResponse, rateLimitMax = 20 }) {
  if (typeof generateResponse !== "function") {
    throw new TypeError("Se requiere el generador real de Gemini.");
  }

  const app = express();
  app.disable("x-powered-by");
  app.set("trust proxy", 1);
  app.use(helmet());
  app.use(express.json({ limit: "4mb", strict: true }));
  app.use(
    "/api/",
    rateLimit({
      windowMs: 15 * 60 * 1000,
      limit: rateLimitMax,
      standardHeaders: "draft-7",
      legacyHeaders: false,
      message: { error: "Demasiadas solicitudes. Espera un momento e intenta de nuevo." },
    }),
  );

  app.get("/health", (_request, response) => response.json({ status: "ok" }));

  app.post("/api/generate", async (request, response) => {
    const { mode, message, image } = request.body ?? {};
    if (typeof mode !== "string" || !Object.hasOwn(MODES, mode)) {
      return response.status(400).json({ error: "Selecciona un modo disponible." });
    }
    if (message !== undefined && typeof message !== "string") {
      return response.status(400).json({ error: "El texto debe ser valido." });
    }
    if ((!message || !message.trim()) && image === undefined) {
      return response.status(400).json({ error: "Escribe un mensaje o adjunta una imagen para continuar." });
    }
    if (message && message.length > 5000) {
      return response.status(413).json({ error: "El texto no puede superar los 5000 caracteres." });
    }
    if (
      image !== undefined &&
      (
        image === null ||
        typeof image !== "object" ||
        image.mimeType !== "image/jpeg" ||
        typeof image.data !== "string" ||
        image.data.length === 0 ||
        image.data.length > 3_500_000 ||
        !/^(?:[A-Za-z0-9+/]{4})*(?:[A-Za-z0-9+/]{2}==|[A-Za-z0-9+/]{3}=)?$/.test(image.data)
      )
    ) {
      return response.status(400).json({ error: "La imagen no es valida o supera el tamano permitido." });
    }

    try {
      const alternatives = await generateResponse(mode, message?.trim() || "", image);
      return response.json({ alternatives });
    } catch (error) {
      console.error("Fallo al generar respuesta con Gemini:", error.message);
      return response.status(502).json({
        error: "No pudimos generar una respuesta con Gemini. Revisa la conexion e intenta de nuevo.",
      });
    }
  });

  app.use((error, _request, response, _next) => {
    if (error?.type === "entity.too.large") {
      return response.status(413).json({ error: "La solicitud es demasiado grande." });
    }
    if (error instanceof SyntaxError && "body" in error) {
      return response.status(400).json({ error: "El cuerpo de la solicitud debe ser JSON valido." });
    }
    console.error("Error inesperado en la API:", error.message);
    return response.status(500).json({ error: "Ocurrio un error inesperado en el servidor." });
  });

  return app;
}

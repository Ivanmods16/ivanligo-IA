import "dotenv/config";
import { createGeminiGenerator } from "./gemini.js";
import { createApp } from "./app.js";

const port = Number(process.env.PORT) || 3000;
const generator = createGeminiGenerator({
  apiKey: process.env.GEMINI_API_KEY,
});
const app = createApp({ generateResponse: generator });

app.listen(port, "0.0.0.0", () => {
  console.log(`Ivanligo API escuchando en el puerto ${port}`);
});

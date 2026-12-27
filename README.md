<<<<<<< HEAD
# IVANLIGO AI

Aplicacion Android nativa en Kotlin/Jetpack Compose con una API Express que genera contenido usando Gemini. La clave de Gemini vive unicamente en el servidor; el cliente no contiene una clave ni inventa respuestas cuando la API falla.

## Requisitos

- Android Studio con JDK 17 y Android SDK 35.
- Node.js 20 o posterior.
- Una clave de Gemini API para el backend.

## Iniciar la API

En Windows, haz doble clic en `backend/iniciar-backend.bat`. La ventana que se abre debe permanecer abierta mientras usas la app. El script instala dependencias si faltan y carga la clave privada desde `backend/.env`.

También puedes hacerlo manualmente desde una terminal:

1. Ejecuta `npm install`.
2. Copia `.env.example` a `.env`, abre el archivo local y define `GEMINI_API_KEY` con una clave nueva.
3. Ejecuta `npm start`.
4. Comprueba `http://localhost:3000/health`.

La API limita las solicitudes a 20 por IP cada 15 minutos, valida el modo y el texto, y no guarda el contenido. Puedes adjuntar una imagen en la app; el servidor la comprime en el telefono, la envia a Gemini y no la guarda. Gemini puede leer capturas de chat, analizar el contexto y resolver calculos visibles; revisa los resultados importantes. No publiques el archivo `.env`.

Si compartiste una clave en un chat o captura, revocala y crea otra en Google AI Studio. No pegues claves en mensajes ni las agregues al codigo fuente.

## Usar con datos moviles y la PC apagada (Render)

El archivo `render.yaml` prepara la API para Render en el plan gratuito. Para publicarla:

1. Sube el contenido de esta carpeta a un repositorio privado de GitHub. Confirma que `backend/.env` no se suba; `.env` esta excluido por `.gitignore`.
2. En [Render](https://dashboard.render.com/), elige **New > Blueprint** y conecta ese repositorio. Render detectara `render.yaml` y creara el servicio web.
3. Cuando Render solicite `GEMINI_API_KEY`, pega una clave vigente directamente en el panel de Render. Si la clave anterior se compartio en un chat, revocala y crea otra primero. Nunca la guardes en `render.yaml`, GitHub ni la app.
4. Espera a que el despliegue indique **Live**. Render te dara una URL como `https://ivanligo-ai-api.onrender.com`. Abre `https://<tu-servicio>.onrender.com/health`; debe responder `{"status":"ok"}`.
5. Compila un APK debug que use la URL HTTPS del servicio:

```powershell
.\gradlew.bat :app:assembleDebug -PivanligoDebugApiBaseUrl=https://<tu-servicio>.onrender.com/
```

El APK queda en `app/build/outputs/apk/debug/app-debug.apk`. Instala ese APK en el telefono para usar la API por Wi-Fi o datos moviles, sin depender de que esta PC tenga el backend encendido. Para preparar una compilacion release, usa `-PivanligoReleaseApiBaseUrl=https://<tu-servicio>.onrender.com/` con `:app:assembleRelease`.

**Limite del plan gratuito:** Render apaga el servicio tras 15 minutos sin solicitudes. La primera llamada despues de ese periodo puede tardar cerca de un minuto mientras despierta. Puedes cambiar el servicio a un plan de pago desde Render para evitar ese apagado. El plan gratuito es para pruebas, no se recomienda como servicio de produccion.

La URL publica permite que cualquiera que la conozca intente usar la API. El backend limita solicitudes por IP, pero antes de distribuir la app ampliamente conviene agregar autenticacion y controles de uso. La API no guarda las conversaciones.

## Ejecutar Android

Abre la carpeta raiz en Android Studio y ejecuta la variante `debug` en un emulador. Por defecto usa `http://10.0.2.2:3000/`, la direccion especial del emulador Android hacia el equipo anfitrion.

Para un telefono fisico, inicia el backend y compila debug con la IP LAN del equipo anfitrion (no uses `10.0.2.2`):

```powershell
.\gradlew.bat :app:assembleDebug -PivanligoDebugApiBaseUrl=http://192.168.1.20:3000/
```

El telefono y el equipo deben estar en la misma red Wi-Fi. Reemplaza la IP de ejemplo por la IP LAN actual del equipo y vuelve a compilar si cambia. El permiso de trafico HTTP solo existe en el manifiesto debug.

Para permitir solo el telefono de esta configuracion (`192.168.40.48`) en el firewall de Windows, haz doble clic en `backend/permitir-telefono.bat` y acepta el aviso de Windows. La regla limita el acceso al telefono, Node.js y el puerto 3000 de esta PC.

Para preparar una compilacion de publicacion, configura una URL HTTPS real:

```powershell
.\gradlew.bat assembleRelease -PivanligoReleaseApiBaseUrl=https://api.tu-dominio.com/
```

La variante release rechaza URLs HTTP. Configura TLS, limites y monitorizacion en el proveedor donde despliegues la API antes de publicar. No incluyas la clave de Gemini en Gradle ni en la aplicacion Android.

El historial se conserva localmente en la base de datos privada de la app (ultimos 100 elementos); no se sincroniza con el servidor. Evita pegar datos personales o sensibles.

## Pruebas del backend

Desde `backend/`, ejecuta `npm test`.
# Ivanligo-IA
# Ivanligo-IA
# Ivanligo-IA
# Ivanligo-IA
# Ivanligo-IA
# Ivanligo-IA
# Ivanligo-IA
# Ivanligo-IA
# Ivanligo-IA
# Ivanligo-IA
=======
xxxxsss
>>>>>>> 2805b16f1a76c60c6ec9cb0c5e7f18161a0cf172
# Ivanligo-IA
# ivanligo-IA

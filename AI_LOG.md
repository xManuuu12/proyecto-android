# AI_LOG.md — Registro de Vibecoding (EcoQuiz)

Este archivo documenta los prompts y decisiones tomadas con asistencia de IA durante el desarrollo de **EcoQuiz** para el criterio extra de *Vibecoding*.

## Sesión 1 — Arquitectura y Scaffolding Inicial

- **Herramienta**: Antigravity (AI Coding Assistant)
- **Objetivo**: Generar la estructura completa del proyecto Android con Screaming Architecture (`core/`, `features/auth`, `features/game`, `features/ranking`), caché offline con Room, Google Sign-In (Credential Manager), traducciones ES/EN, CI/CD con GitHub Actions y backend Node.js + Express + MongoDB + Swagger.
- **Prompt utilizado**:
  > Plan "EcoQuiz", un juego de trivia educativa sobre reciclaje y hábitos sostenibles con ranking, Kotlin + Compose + Screaming Architecture, Retrofit, Room offline, Google Sign-In, traducciones es/en, CI/CD y backend Node.js + MongoDB Atlas + Swagger en Render.
- **Resultados verificados**:
  - Estructura modular por features en `app/src/main/java/com/equipo/ecoquiz/`.
  - Soporte offline automático en `GameRepository` con Room (`AppDatabase`, `QuestionDao`) y preguntas de respaldo.
  - Internacionalización en `res/values/strings.xml` (español) y `res/values-en/strings.xml` (inglés).
  - Workflow de CI en `.github/workflows/android.yml`.
  - Backend documentado con OpenAPI/Swagger en `ecoquiz-api/server.js` y script `ecoquiz-api/seed.js` con 30 preguntas.

## Próximas sesiones (por documentar por el equipo)

- [ ] Sesión 2: Configuración de MongoDB Atlas y despliegue en Render (agregar capturas).
- [ ] Sesión 3: Configuración de OAuth 2.0 Web Client ID en Google Cloud Console.
- [ ] Sesión 4: Revisión de PRs en GitHub y pruebas en dispositivo físico.

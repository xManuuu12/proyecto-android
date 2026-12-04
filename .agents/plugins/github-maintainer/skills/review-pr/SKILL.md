---
name: review-pr
description: >-
  Revisa un Pull Request de GitHub en profundidad: analiza el diff, diagnostica
  checks o workflows de CI fallidos, verifica convenciones de EcoQuiz (titulo,
  strings ES/EN, cero secretos), detecta bugs y produce una review estructurada.
  Usar cuando el usuario pida revisar un PR o diagnosticar por que fallo un PR.
---

# Revisión de Pull Request

## 1. Obtener contexto del PR

Usa la mejor fuente disponible (en este orden):
1. **GitHub CLI (`gh`)**:
   - `gh pr view <num> --json title,body,author,baseRefName,headRefName,state,statusCheckRollup`
   - `gh pr diff <num>`
   - `gh pr checks <num>` y, si hay fallos, `gh run view <run-id> --log-failed`
2. **Herramientas MCP de GitHub** (si están configuradas).
3. **Git local** (fallback): `git fetch origin` + `git diff origin/<base>..origin/<head>`.

## 2. Auditar en 5 dimensiones

1. **CI / Build / Formato:** Verifica estado de `Android CI` (`build`) y `PR Title Check` (`EcoQuiz Development Push: ...`). Si algo falló, identifica la causa raíz exacta.
2. **Corrección y Edge Cases:** Lógica errónea, manejo de nulos/red/offline, regresiones respecto a `main`.
3. **Seguridad:** Cero archivos `.env`, `MONGO_URI`, tokens o credenciales reales.
4. **Convenciones EcoQuiz:** Screaming Architecture (`core/`, `features/auth|game|ranking`), textos UI en `values/strings.xml` y `values-en/strings.xml`, `Closes #<num>` en la descripción.
5. **Pruebas:** Verifica si los cambios críticos incluyen tests unitarios.

## 3. Formato de salida

- **Resumen del PR** y alcance real.
- **Estado de CI** (qué pasó / qué falló y por qué).
- **Hallazgos priorizados** (`Bloqueante`, `Importante`, `Sugerencia`) con `archivo:línea` y solución.
- **Veredicto:** `APPROVE`, `COMMENT` o `REQUEST CHANGES`.
- Pregunta al usuario si desea publicar la review con `gh pr review`.

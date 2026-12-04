---
name: create-pr
description: >-
  Prepara y crea un Pull Request hacia main en EcoQuiz cumpliendo el formato
  obligatorio de titulo ("EcoQuiz Development Push: <cambio>"), la plantilla
  del repo y la vinculacion Closes #<issue>. Usar cuando el usuario pida abrir,
  crear o subir un Pull Request.
---

# Crear Pull Request (Formato EcoQuiz)

## 1. Validar estado de la rama

1. Ejecuta `git branch --show-current` y `git status --short`.
2. Verifica que NO estés en `main` (si estás en `main`, detente y crea primero una rama `<iniciales>-<cambio>`).
3. Confirma que no haya secretos ni `.env` rastreados (`git diff main...HEAD --stat`).
4. Revisa los commits de la rama: `git log --oneline main..HEAD`.

## 2. Preparar título y descripción

1. **Título obligatorio:** debe iniciar exactamente con:
   `EcoQuiz Development Push: <descripción clara del cambio>`
2. **Issue vinculado:** pregunta o detecta el número de issue para incluir `Closes #<num>` en la descripción.
3. Completa la plantilla de `.github/PULL_REQUEST_TEMPLATE.md` (Resumen de cambios, Tipo de cambio, Cómo se probó y Checklist).

## 3. Publicar el Pull Request

1. Haz `git push -u origin <rama-actual>` si faltan commits por subir.
2. Ejecuta `gh pr create --base main --head <rama-actual> --title "EcoQuiz Development Push: ..." --body-file <archivo-utf8>` (usando archivo UTF-8 para conservar acentos).
3. Devuelve el enlace del PR creado y recuerda esperar a que pasen los checks `build` (`Android CI`) y `validate-title` (`PR Title Check`) antes de hacer **Squash and merge**.

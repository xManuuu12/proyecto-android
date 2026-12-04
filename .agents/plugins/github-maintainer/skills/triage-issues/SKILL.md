---
name: triage-issues
description: >-
  Clasifica, prioriza, crea y etiqueta issues de GitHub automaticamente usando
  las etiquetas y convenciones de EcoQuiz (android, backend, extra,
  priority:high/medium, ramas <iniciales>-<cambio>). Usar cuando el usuario
  pida clasificar, organizar, priorizar o crear issues.
---

# Clasificación y Gestión de Issues (EcoQuiz)

## 1. Obtener issues y etiquetas

1. Usa `gh issue list --state open --json number,title,body,labels,assignees,author` y `gh label list` (o herramientas MCP de GitHub).
2. Si `gh` no está autenticado, indica al usuario correr `gh auth login`.

## 2. Clasificar o redactar issues

- **Etiquetas del repo:**
  - Tipo: `bug`, `enhancement`, `documentation`
  - Área: `android`, `backend`, `extra`
  - Prioridad: `priority:high`, `priority:medium`
- **Al crear nuevos issues**, incluye siempre:
  - Contexto y objetivo
  - Archivos relevantes del repositorio
  - Guía sugerida para resolverlo y recomendaciones
  - Criterios de aceptación (checklist)
  - Rama sugerida con formato `<2-letras-de-tu-nombre>-<cambio>` (ej. `mg-backend-atlas`)

## 3. Confirmar antes de mutar

Muestra la tabla resumen o borrador y pide confirmación antes de aplicar etiquetas, asignaciones o cierres masivos (salvo que el usuario haya pedido aplicarlos directamente).

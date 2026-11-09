# Plantilla: aprendizaje

Archivo: `memorias/aprendizajes.json` de cada repositorio, un array de entradas. Un aprendizaje es algo que, de haberlo sabido, habría evitado repetir un error o una explicación: una solución que costó encontrar, un criterio que se fijó tras un tropiezo, una limitación de una herramienta. Se apunta al cerrar la tarea en la que surgió y se lee al empezar cualquier tarea.

## Campos

| Campo | Valores |
|---|---|
| `id` | `A-001`, `A-002`… correlativo |
| `titulo` | Frase corta, en forma de regla si se puede («No usar git stash con worktrees») |
| `situacion` | Qué pasó y en qué contexto |
| `aprendizaje` | Qué se aprendió: la regla, la solución o la limitación |
| `aplica_cuando` | En qué situaciones conviene recordarlo, para que otro repo o sesión lo reconozca |
| `etiquetas` | Array de textos (`git`, `windows`, `hooks`…); puede ir vacío |
| `fecha` | Fecha `AAAA-MM-DD` |
| `backlog` | `id` de la entrada en la que surgió (`B-001`) o `null` |
| `origen` | `aina` \| `agente` |
| `estado` | `vigente` \| `obsoleto` |

## Ejemplo

```json
{
  "id": "A-001",
  "titulo": "Un sendFile con ruta absoluta falla dentro de .claude/worktrees",
  "situacion": "Al servir Tardis desde un worktree, index.html devolvía 404 aunque existía.",
  "aprendizaje": "send trata como oculto cualquier segmento que empiece por punto en una ruta absoluta; con `root` solo comprueba la parte relativa.",
  "aplica_cuando": "Cualquier servidor Express que sirva archivos desde una carpeta con un segmento .algo en la ruta.",
  "etiquetas": ["express", "worktrees"],
  "fecha": "2026-10-21",
  "backlog": "B-014",
  "origen": "agente",
  "estado": "vigente"
}
```

Los aprendizajes no se reescriben: si uno deja de valer, pasa a `obsoleto` y se crea otro. Qué no es un aprendizaje: lo que ya está en una decisión (`memorias/decisiones.json`) o en la documentación del repo; ahí se enlaza, no se repite.

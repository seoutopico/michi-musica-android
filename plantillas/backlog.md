# Plantilla: entrada de backlog

Archivo: `memorias/backlog.json` de cada repositorio, un array de entradas. Tardis lee y escribe ahí el backlog de cada iniciativa; el de este repo es el backlog de Tardis.

## Campos

| Campo | Valores |
|---|---|
| `id` | `B-001`, `B-002`… correlativo |
| `titulo` | Frase corta |
| `descripcion` | Qué y por qué |
| `tipo` | `propuesta` \| `tarea` \| `bug` \| `idea` |
| `estado` | `propuesto` \| `aceptado` \| `en_curso` \| `hecho` \| `descartado` |
| `prioridad` | `alta` \| `media` \| `baja` |
| `origen` | `aina` \| `agente` |
| `creado` | Fecha `AAAA-MM-DD` |
| `decision` | `id` de la decisión relacionada (`D-001`) o `null` |

## Ejemplo

```json
{
  "id": "B-001",
  "titulo": "Frase corta",
  "descripcion": "Qué y por qué",
  "tipo": "propuesta",
  "estado": "propuesto",
  "prioridad": "media",
  "origen": "agente",
  "creado": "2026-10-19",
  "decision": null
}
```

# Plantilla: decisión

Archivo: `memorias/decisiones.json` de cada repositorio, un array de entradas. Tardis lee y escribe ahí las decisiones de cada iniciativa; el de este repo son las decisiones de Tardis.

## Campos

| Campo | Valores |
|---|---|
| `id` | `D-001`, `D-002`… correlativo |
| `titulo` | Frase corta |
| `contexto` | Qué problema o pregunta la motiva |
| `decision` | Qué se ha decidido |
| `alternativas` | Opciones descartadas y por qué (texto; puede ir vacío) |
| `estado` | `vigente` \| `sustituida` |
| `fecha` | Fecha `AAAA-MM-DD` |
| `backlog` | `id` de la entrada relacionada (`B-001`) o `null` |

## Ejemplo

```json
{
  "id": "D-001",
  "titulo": "Frase corta",
  "contexto": "Por qué hacía falta decidir",
  "decision": "Qué se decide",
  "alternativas": "Qué se descartó y por qué",
  "estado": "vigente",
  "fecha": "2026-10-20",
  "backlog": "B-001"
}
```

Las decisiones no se borran: si una deja de aplicar, pasa a `sustituida`.

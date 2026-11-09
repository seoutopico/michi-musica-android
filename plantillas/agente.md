# Plantilla: subagente

No hay un formato común entre herramientas: cada subagente tiene **un archivo nativo por herramienta**, con el mismo nombre, la misma descripción y las mismas instrucciones.

| Herramienta | Archivo | Formato |
|---|---|---|
| Claude Code | `.claude/agents/<nombre>.md` | Frontmatter YAML + cuerpo (el cuerpo es el prompt) |
| Codex | `.codex/agents/<nombre>.toml` | TOML |

## Claude Code

```markdown
---
name: <nombre>
description: <cuándo usarlo, en una o dos frases>
tools: <herramientas mínimas, p. ej. Read, Grep, Glob>
omitClaudeMd: true
---

<instrucciones>
```

- Obligatorios: `name`, `description`.
- `tools`: solo las necesarias. `omitClaudeMd: true` para no cargar `CLAUDE.md`/`AGENTS.md` enteros.
- Referencia: https://code.claude.com/docs/en/sub-agents

## Codex

```toml
name = "<nombre>"
description = "<cuándo usarlo, en una o dos frases>"
developer_instructions = """
<instrucciones>
"""
```

- Obligatorios: `name`, `description`, `developer_instructions`.
- Referencia: https://learn.chatgpt.com/docs/agent-configuration/subagents

## Instrucciones (comunes a ambos)

Secciones obligatorias, en este orden:

1. Primera línea: rol y propósito.
2. `## Entrada`: qué recibe.
3. `## Proceso`: pasos numerados.
4. `## Límites`: qué no puede hacer.
5. `## Salida`: formato exacto del informe.

## Regla de sincronía

`name`, `description` e instrucciones deben ser idénticos en los dos archivos. Si cambias uno, cambia el otro.

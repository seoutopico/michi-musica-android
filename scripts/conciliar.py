"""Conciliación del backlog: bloquea si hay cambios y memorias/backlog.json no está entre ellos.

Uso:
  python scripts/conciliar.py stop     # hook Stop de Claude Code y Codex (lee JSON por stdin)
  python scripts/conciliar.py commit   # hook git pre-commit (mira solo lo preparado)

En modo stop, el repositorio que se examina es el campo `cwd` del JSON del hook: en una sesión
dentro de un worktree es la carpeta del worktree, aunque el hook se lance desde el checkout
principal (${CLAUDE_PROJECT_DIR} no sigue al worktree). Sin `cwd`, se usa la carpeta del script.
"""

import json
import subprocess
import sys
from pathlib import Path

# Salida siempre en UTF-8: en Windows la consola y los hooks no la asumen por defecto.
for flujo in (sys.stdout, sys.stderr):
    if hasattr(flujo, "reconfigure"):
        flujo.reconfigure(encoding="utf-8")

RAIZ = Path(__file__).resolve().parent.parent
BACKLOG = "memorias/backlog.json"
MENSAJE = (
    "Hay archivos cambiados y memorias/backlog.json no se ha actualizado. "
    "Concilia el backlog (ver '## Ciclo de tarea' en AGENTS.md) antes de terminar."
)


def git(repo: Path, *args: str) -> list[str]:
    salida = subprocess.run(
        ["git", "-c", "core.quotepath=false", *args],
        cwd=repo, capture_output=True, text=True, encoding="utf-8", check=True,
    ).stdout
    return [linea for linea in salida.splitlines() if linea.strip()]


def cambiados_sin_commit(repo: Path) -> list[str]:
    # Formato porcelain: "XY ruta" o "XY origen -> destino", siempre relativo a la raíz del repo.
    return [linea[3:].split(" -> ")[-1].strip('"') for linea in git(repo, "status", "--porcelain", "--untracked-files=all")]


def preparados(repo: Path) -> list[str]:
    return git(repo, "diff", "--cached", "--name-only")


def falta_conciliar(archivos: list[str]) -> bool:
    return bool(archivos) and BACKLOG not in archivos


def repo_del_evento(evento: dict) -> Path:
    cwd = evento.get("cwd")
    return Path(cwd) if cwd and Path(cwd).is_dir() else RAIZ


def modo_stop() -> int:
    try:
        evento = json.load(sys.stdin)
    except (json.JSONDecodeError, ValueError):
        evento = {}
    if not isinstance(evento, dict):
        evento = {}
    # Segundo intento tras un bloqueo: no bloquear otra vez para evitar bucles.
    if evento.get("stop_hook_active"):
        return 0
    if falta_conciliar(cambiados_sin_commit(repo_del_evento(evento))):
        print(json.dumps({"decision": "block", "reason": MENSAJE}, ensure_ascii=False))
    return 0


def modo_commit() -> int:
    # El pre-commit se ejecuta con el script del propio checkout (o worktree), así que RAIZ es el correcto.
    if falta_conciliar(preparados(RAIZ)):
        print(MENSAJE, file=sys.stderr)
        return 1
    return 0


def main() -> int:
    modo = sys.argv[1] if len(sys.argv) > 1 else ""
    if modo == "stop":
        return modo_stop()
    if modo == "commit":
        return modo_commit()
    print(__doc__, file=sys.stderr)
    return 2


if __name__ == "__main__":
    sys.exit(main())

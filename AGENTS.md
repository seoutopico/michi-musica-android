# AGENTS.md — Michi Música para Android

## Producto

- Aplicación Android nativa, sencilla y privada para reproducir música local.
- Conservar la identidad de gato, la legibilidad y los mensajes comprensibles.
- La música nunca se sube a servicios externos.
- El modo Azar no repite pistas hasta completar una ronda.
- La reproducción debe continuar en segundo plano y responder a los controles del sistema.

## Desarrollo

- Antes de continuar trabajo de producto o interfaz, leer `docs/CONTINUIDAD.md`: dirección vigente, aprobaciones, mapa de código y siguiente comprobación. Los mockups históricos señalados como descartados no son requisitos actuales.
- Al iniciar la sesión, leer `memorias/backlog.json` (ideas, propuestas, tareas y bugs con estado y prioridad) y `memorias/decisiones.json` (decisiones vigentes). Siguen las plantillas de Tardis (`tardis_vs/plantillas/backlog.md` y `decisiones.md`). Un hook de inicio en `.claude/settings.json` imprime su resumen; si no aparece, leerlos a mano.
- Al terminar cualquier tarea, actualizar el estado de sus entradas en `memorias/backlog.json` (`propuesto` → `aceptado` → `en_curso` → `hecho` o `descartado`), añadir las ideas o bugs nuevos con el siguiente `B-###`, y registrar en `memorias/decisiones.json` toda decisión de Aina o de diseño que condicione trabajo futuro. Esto se suma a `docs/BACKLOG.md` e `docs/HISTORIAL_CAMBIOS.md`, no los sustituye: `memorias/` es la vista corta de ideas y decisiones; `docs/` conserva el detalle y la verificación.
- Conservar la dirección visual y los recorridos aprobados en esa guía y en la ficha de cada pantalla. Reutilizar el tema y los componentes de producción; una mejora funcional no autoriza a rediseñar otras pantallas ni a reemplazar las decisiones vigentes por preferencias de quien continúa.
- Antes de editar, comprobar `git status` y conservar cambios existentes. Antes de entregar cambios visuales, compararlos con la ficha vigente y los estados afectados; registrar qué se observó realmente y qué sigue sin comprobar.
- Las pruebas de borrar o reclasificar deben usar audios creados para la validación. No desinstalar la app del usuario para resolver diferencias de firma ni borrar sus datos.

- Kotlin, Jetpack Compose y AndroidX Media3.
- `compileSdk` y `targetSdk` se actualizan únicamente después de revisar compatibilidad y probar.
- No escribir rutas de perfil ni secretos en el repositorio.
- El acceso a música se concede mediante el selector de carpetas de Android.
- Ejecutar `gradlew test lint assembleDebug` antes de entregar una APK.
- Registrar cambios de comportamiento en `docs/HISTORIAL_CAMBIOS.md` y trabajo pendiente en `docs/BACKLOG.md`.

## Sesiones en paralelo

- Antes de empezar: `git status` y fecha de modificación de los archivos que se van a tocar. Si otro proceso los cambió hace minutos, asumir que hay otra sesión trabajando a la vez.
- Una sola sesión por versión: quien sube `versionCode` en `app/build.gradle.kts` instala esa versión en el móvil y escribe su entrada del historial antes de que nadie suba la siguiente.
- No ejecutar `adb install` si otra sesión está usando el móvil. Comprobar con `adb shell dumpsys window | grep mCurrentFocus`; en caso de duda, preguntar a Aina. Instalar siempre con `-r` para conservar los datos.
- Aplicar cada parche sobre el contenido actual del archivo: releerlo justo antes de editar, nunca desde una copia leída minutos antes. Preferir ediciones puntuales a reescrituras completas.
- Si lint o las pruebas fallan por código de la otra sesión, no corregirlo: anotarlo en la entrada propia del historial y verificar con `testDebugUnitTest` y `assembleDebug`.
- Las entradas del historial y del backlog se insertan; no se reescriben las existentes.
- Finales de línea: archivos nuevos en LF y UTF-8, según `.editorconfig`. No renormalizar archivos existentes salvo tarea expresa.

<!-- kit:memorias -->
## Backlog

El backlog vive en `memorias/backlog.json`. Es la lista de propuestas y tareas pendientes, y el único sitio donde el agente deja sus sugerencias.

- El agente puede **añadir** entradas con `estado: "propuesto"` y `origen: "agente"`. Nunca las acepta ni las ejecuta por su cuenta.
- Solo Aina pasa una entrada a `aceptado` o `descartado`. Después el agente ejecuta lo aceptado y lo marca `en_curso` y luego `hecho`. Lo que pide Aina directamente nace con `origen: "aina"` y `estado: "aceptado"`.
- Las entradas no se borran ni se reescriben: solo cambian de estado. Lo descartado se queda como `descartado`; si el alcance cambia, se descarta y se crea otra.
- Cuando una entrada genera una decisión, se apunta en `memorias/decisiones.json` y se enlazan con los campos `decision` y `backlog`. Las decisiones tampoco se reescriben: una nueva sustituye a la anterior (`estado: "sustituida"`).

## Ciclo de tarea

Toda tarea sigue este ciclo. Sin entrada en el backlog no hay trabajo: si falta, créala tú. No es motivo para parar ni para preguntar.

1. **Al empezar:** lee `memorias/backlog.json` y decide a qué entrada pertenece la petición. Si no pertenece a ninguna, crea la entrada antes de trabajar. Lee también `memorias/aprendizajes.json`: ahí está lo que ya se tropezó o se resolvió en este repo.
2. **Al terminar, concilia el backlog:** actualiza el estado de la entrada trabajada; repasa si otras quedan resueltas u obsoletas; registra en `memorias/decisiones.json` las decisiones tomadas y enlázalas; si hubo un aprendizaje reutilizable (algo que evitaría repetir un error o una explicación aquí o en otro repo), apúntalo en `memorias/aprendizajes.json`; lanza el subagente `revisor` sobre los archivos tocados.
3. **En el resumen final:** qué entradas han cambiado de estado y por qué, y qué aprendizajes se han apuntado.

## Plantillas

Antes de crear o editar un archivo con estructura, sigue su plantilla en `plantillas/`:

- Backlog (`memorias/backlog.json`) → [`plantillas/backlog.md`](plantillas/backlog.md)
- Decisiones (`memorias/decisiones.json`) → [`plantillas/decisiones.md`](plantillas/decisiones.md)
- Aprendizajes (`memorias/aprendizajes.json`) → [`plantillas/aprendizajes.md`](plantillas/aprendizajes.md)
- Subagentes (`.claude/agents/*.md` y `.codex/agents/*.toml`) → [`plantillas/agente.md`](plantillas/agente.md)

## Subagentes

Cada subagente tiene un archivo nativo en `.claude/agents/` (Claude Code) y otro en `.codex/agents/` (Codex).

- `revisor`: verifica archivos contra su plantilla. Lánzalo al terminar cualquier tarea que cree o edite un archivo con plantilla.

## Verificación

Antes de dar una tarea por terminada:

- **Estructura:** lanza el subagente `revisor` con la lista de archivos tocados. Si encuentra errores, corrígelos y vuelve a lanzarlo.
- **Conciliación:** el backlog debe reflejar lo hecho. Los hooks de [`scripts/conciliar.py`](scripts/conciliar.py) bloquean el cierre del turno (Claude Code y Codex) y el commit (git) si cambian archivos y `memorias/backlog.json` no.
- **Resumen final:** qué archivos se han verificado, el resultado y qué entradas del backlog han cambiado de estado.
<!-- /kit:memorias -->

<!-- kit:piezas -->
## Piezas reutilizables

`piezas.json`, en la raíz, es el catálogo de lo que este repo sabe hacer y se puede reutilizar en otro proyecto. Sigue [`plantillas/pieza.md`](plantillas/pieza.md).

- **Antes de construir algo nuevo, pregunta qué existe ya.** Lanza la skill `/piezas <problema>` (o consulta `GET http://localhost:4321/api/piezas?q=<problema>` con Tardis arrancado): busca entre las piezas de todos los repos y devuelve las más afines con su repo, rutas y dependencias. Reutiliza antes que reescribir; si decides no reutilizar, di por qué en la tarea.
- **Al crear, cambiar o retirar una pieza, actualiza `piezas.json` en el mismo cambio.** Las rutas declaradas deben existir; una pieza que deja de usarse pasa a `deprecada`, no se borra.
<!-- /kit:piezas -->

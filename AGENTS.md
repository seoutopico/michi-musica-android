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

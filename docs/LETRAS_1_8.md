# Letra y Siguiente en Azar — Michi Música 1.8

El reproductor 1.7 está aprobado por Aina. Esta entrega continúa con Letra y corrige su aviso de que Siguiente quedaba desactivado en Azar.

## Lectura

Cabecera serif, canción y artista, márgenes de 24 dp y versos abiertos sin superficies rectangulares. La línea sincronizada actual se destaca en rosa y negrita. Las letras sin tiempos conservan estrofas y se leen manualmente.

La lectura sincronizada mantiene la línea actual a la vista. Arrastrar la lista desactiva el seguimiento; Seguir canción lo recupera. Tocar un verso sincronizado lleva la reproducción a su tiempo sin cambiar el estado de pausa. El mini reproductor permanece abajo con la navegación común.

## Buscar, revisar y guardar

Sin letra guardada se muestra Buscar letra. Con letra, el menú Opciones de letra ofrece Buscar otra letra y Quitar letra guardada. Quitar pide confirmación dentro de la app y no borra el audio.

La búsqueda tiene campos separados de título y artista; son datos de consulta, no editan los metadatos del audio. Las coincidencias muestran título, artista, álbum, duración y si incluyen tiempos. Ver letra abre una vista previa; Guardar esta letra confirma la selección. Se conservan LRCLIB y el almacenamiento local en Michi Letras.

Carga, búsqueda, guardado, errores y permisos tienen estados propios. Las operaciones quedan asociadas a una canción y carpeta: cambiar de canción cancela su sesión de interfaz para que una respuesta anterior no cambie la letra visible de la nueva canción. Se comprueba el resultado de quitar archivos; la versión de otro formato se elimina después de escribir la nueva.

## Nombre de los archivos y recuperación (1.16.1)

Las letras viven en `Michi Letras`, dentro de la carpeta de música, con el nombre del audio: `X.lrc` si tienen tiempos y `X.txt` si no. Hasta 1.16.0 el `.lrc` se creaba declarándolo texto plano y el proveedor de Android le añadía `.txt` (y `(n)` en guardados posteriores), así que la letra se escribía pero Letra no la volvía a encontrar. Desde 1.16.1 el `.lrc` se crea con tipo genérico para que Android respete el nombre, y al abrir Letra se recuperan los archivos con nombre antiguo: se renombra el más reciente a `X.lrc` y, solo si el renombrado funciona, se retiran las copias anteriores. Quitar letra elimina también esas copias. Funciones puras en `lyrics/LyricsFileNames.kt`, cubiertas por `LyricsFileNamesTest`. Comprobado en el OPPO con It's My Life (MMA-045).

## Pantalla encendida (1.15)

Mientras Letra está abierta y la canción suena, la pantalla no se apaga por el temporizador del sistema. Al pausar, volver atrás o cambiar de pestaña, el apagado normal se recupera. El bloqueo manual con el botón de encendido sigue funcionando. Regla en `keepScreenOnForLyrics` y efecto en `MainActivity.kt`.

## Siguiente en Azar

El botón usaba únicamente la existencia de un siguiente elemento de Media3 y se apagaba en el último del orden aleatorio. Ambos controles de la app ahora usan `NextTrack.kt`: avanzan al siguiente elemento del orden actual y, al agotarlo, vuelven al primero de ese orden si Azar está activo. No se rehace la permutación con cada pulsación ni se repite el último elemento inmediatamente. Una cola de una sola canción no ofrece otra pista.

El avance manual conserva el estado de reproducción/pausa. Este ajuste afecta al mini reproductor y al completo; no modifica los controles de notificación ni introduce repetición automática al acabar el audio.

## Código y validación

`lyrics/LyricsHome.kt`: lectura, búsqueda, vista previa y confirmación. `LyricsState.kt`: operaciones y estados. `LyricsDialog.kt`: sesión por canción. `playback/NextTrack.kt`: avance compartido. Referencia: [listas y control de desplazamiento en Compose](https://developer.android.com/develop/ui/compose/lists).

Android Studio: `LyricsPreviews.kt`, variante debug, Split. Seis previews de componentes reales con versos ficticios originales: sincronizada, vacío, búsqueda, vista previa, texto aumentado y Rosa.

`NextTrackTest` cubre continuidad del orden, final de ronda, fin secuencial, cola vacía y una sola canción. Validación de APK y dispositivo registrada en `HISTORIAL_CAMBIOS.md`. Pendientes ampliados: TalkBack y desplazamiento accesible, errores de red/escritura, quitar y reemplazar letras con archivos reales.

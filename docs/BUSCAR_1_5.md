# Buscar — Michi Música 1.5

> **Desde 1.21.0 (B-037, D-018) la composición de esta pantalla es la de la sección «Rediseño 1.21.0», al final.** La cabecera, el botón «Buscar en YouTube», el texto de entrada y las filas descritas en «Recorrido» son históricos. Siguen vigentes los estados, las miniaturas, los enlaces escritos a mano y Reproducir lo descargado.

Esta ficha conserva el diseño aprobado de 1.5. Desde [Vídeo 1.9](VIDEO_1_9.md), **Ver vídeo** sustituye a Escuchar: reproductor integrado, pantalla completa y pausa al salir. La descarga permanece independiente. Consultar esa ficha para el comportamiento actual de reproducción.

Continuación de la portada aprobada por Aina. Se mantiene el fondo Medianoche, el acento rosa, el emblema felino, el título serif de 36 sp y el margen lateral de 24 dp. Rosa conserva la misma estructura.

## Recorrido

1. Entrada: campo para canción, artista o enlace y botón Buscar en YouTube; también funciona la acción Buscar del teclado. El texto introductorio explica qué se puede hacer sin mostrar sugerencias ficticias.
2. Resultados: miniaturas de YouTube, título de hasta dos líneas, canal y duración. Filas abiertas con separadores sutiles; Escuchar y Guardar MP3 son acciones con icono y etiqueta.
3. Preescucha: Preparando, Escuchando y Pausar en el propio resultado. Al salir de Buscar se pausa. Al iniciar música local también se pausa; al iniciar o reanudar la preescucha se pausa la música local.
4. Descarga: progreso junto al resultado; al terminar, Guardado y Ya está en tu biblioteca. Un error permanece junto a la acción que falló. La carpeta y el motor de descarga existentes se conservan.

El mini reproductor local y las tres pestañas pertenecen al contenedor común. La consulta y los resultados se conservan al cambiar de pestaña durante la misma sesión. Una búsqueda o descarga en curso puede terminar mientras se consulta otra pestaña. Esto no introduce un servicio de descargas: no se garantiza su continuidad tras recrear la actividad o cerrar el proceso.

## Estados y accesibilidad

Carga, error de búsqueda con reintento, ausencia de resultados, falta de carpeta, preparación de audio, error de preescucha, descarga y guardado tienen mensajes propios. No se muestran registros técnicos de yt-dlp en la interfaz. Las acciones tienen una altura mínima de 48 dp; las acciones de resultado pueden pasar a otra línea. Toda la pantalla es desplazable con teclado o texto aumentado.

Se utilizan componentes de texto y semántica de Compose: [entrada y teclado](https://developer.android.com/develop/ui/compose/text/user-input) y [encabezados y anuncios de estado](https://developer.android.com/develop/ui/compose/accessibility/semantics). No se cambian SDK ni dependencias.

Las miniaturas se descargan únicamente para los identificadores de resultados válidos desde el CDN público de YouTube: hasta tres lecturas simultáneas, límite de 1 MB por respuesta, muestreo y caché en memoria de 4 MB. Sin imagen se muestra el emblema felino. No se envían audios locales ni se modifica su metadatado.

## Revisar el diseño

En Android Studio, abrir `SearchPreviews.kt` con Ctrl+Shift+N y seleccionar debug → Split. Seis vistas con componentes reales: entrada, resultados, descarga, error con texto aumentado, Rosa y resultados con texto aumentado. Los ejemplos son ficticios y no ejecutan red, reproducción ni descargas.

Código: `youtube/SearchContent.kt` (interfaz), `youtube/YouTubeDialog.kt` (estado y acciones), `youtube/SearchThumbnail.kt` (miniaturas). La validación de la APK y las comprobaciones en dispositivo se registran en `HISTORIAL_CAMBIOS.md`.

## Enlaces escritos a mano — 1.16.2 (MMA-052)

El teclado del móvil añade un espacio tras «.» y «?» al escribir un enlace, y la búsqueda fallaba con el aviso general. Desde 1.16.2 el campo desactiva la autocorrección, un texto que es claramente un enlace de YouTube se compacta y se completa con `https://` si falta (`normalizeYouTubeInput` en `youtube/YouTubeService.kt`), y un enlace inválido muestra su motivo concreto en lugar del mensaje general. Las búsquedas por nombre conservan sus espacios. Cubierto por `YouTubeInputTest`. No se pudo repetir la prueba en el OPPO tras instalar (la sesión no obtuvo permiso para seguir manejando el móvil); queda cubierto por las pruebas unitarias y pendiente de confirmar a mano.

## Reproducir lo descargado — 1.18.1 (B-019, D-009)

Al guardar un MP3, la acción de su resultado pasa a **Reproducir**, con icono de reproducción y el mensaje «Ya está en tu biblioteca». El archivo no empieza a sonar al acabar la descarga. Al pulsar se pausa el vídeo y se reproduce el documento local exacto guardado, sin abrir otra pantalla ni buscarlo por título. Funciona tanto si se guardó como música como si se eligió Podcasts; en este último caso conserva la posición de escucha.

La asociación entre resultado, carpeta y URI se conserva durante la sesión de Buscar, igual que la consulta. No se ofrece la copia de otra carpeta tras cambiar la carpeta elegida. Si el archivo se ha borrado, el aviso aparece en Buscar y se vuelve a permitir Guardar MP3. Los errores de permiso también se muestran ahí. La fila, los márgenes, Ver vídeo, progreso y navegación conservan el diseño vigente. No se añade reproducción durante la descarga ni restauración de búsquedas tras cerrar el proceso.

## Rediseño 1.21.0 (B-037, D-018)

Aina avisó de que la pantalla tenía demasiado texto y dejaba un solo resultado a la vista. Maqueta aprobada: `mockups/buscar/propuesta-buscar-2026-12-29.html`.

- **Barra fija, fuera de la lista:** gato (lleva arriba; se retira con texto por encima del 115 %) y campo en forma de píldora con el texto «Buscar en YouTube». Vacío enseña el logo de YouTube; con texto, la ✕ que lo borra. No hay título ni botón: se busca con la tecla del teclado. Debajo, una línea de avance mientras busca y, si hay vídeo abierto, el reproductor.
- **Al entrar o con el campo vacío:** «Recientes», las ocho últimas búsquedas, guardadas solo en el móvil. Tocar una la repite; ✕ quita una y «Borrar» todas. Al escribir se filtran. Sin recientes: el gato y «Busca una canción o pega un enlace de YouTube.»
- **Resultados:** filas de 72 dp con margen de 16 dp. Miniatura de 96×54 dp con la duración encima, título de dos líneas, canal y un botón redondo de 40 dp (objetivo de 56 dp), el mismo de Podcasts. **Tocar la fila abre el vídeo; el botón guarda el MP3** y, una vez guardado, reproduce (D-009).
- **Estados de la fila:** en la línea del canal: «Guardando · 42 %» o «Preparando el MP3…» con el aro de avance en lugar del botón; «Viendo ahora · canal» con el título en el acento; «En tu biblioteca · canal». Un error añade una línea en rojo bajo el canal y el botón reintenta.
- **No cambia:** mientras se guarda un audio no se puede buscar ni abrir otro vídeo (B-038). Si se intenta buscar, la pantalla lo explica bajo el campo.

Código: `youtube/SearchContent.kt` (`SearchField`, `SearchResultRow`), `youtube/RecentSearches.kt`, `youtube/YouTubeDialog.kt` (`searchRecent`, `forgetRecent`, `clearRecents`). Previews en `SearchPreviews.kt`, con «01b · Primera vez».

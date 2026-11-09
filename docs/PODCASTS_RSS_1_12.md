# Podcasts RSS — 1.12.0

**Corrección posterior 1.14.1:** el recorte de un enclosure de iVoox no implica ausencia de descarga pública completa. Ver [diagnóstico y corrección de DEX](CORRECCION_IVOOX_1_14_1.md): dos episodios completos comprobados mediante la acción pública de descarga; reintento disponible también para rechazos antiguos. Los resultados siguientes son históricos de 1.12.

Petición aprobada por Aina el 6 de septiembre de 2026: seguir programas, conocer sus publicaciones y descargar episodios, **sin contenido de pago**, conservando el diseño completo de Michi. Instalada en Pixel 7 y probados los recorridos principales con datos reales. La verificación y los casos adicionales pendientes se distinguen al final de esta ficha.

## Recorrido y diseño

- Biblioteca conserva la cabecera felina, título serif de 36 sp, selector Música/Podcasts y tema Medianoche/Rosa. La música, Buscar, Listas y el mini reproductor conservan sus componentes y posición.
- Dentro de Podcasts: **Siguiendo · Novedades · Descargados**. Selector horizontal desplazable para texto grande; acciones Añadir podcast, Actualizar y opciones propias del pódcast. El engranaje superior sigue siendo el de la biblioteca.
- **Añadir podcast** admite la dirección RSS pública HTTPS. No es el enlace de cualquier página web: si se pega una página, se indica copiar Fuente RSS. Se valida antes de seguir, se impiden duplicados y no se descarga el archivo histórico. No se añade ningún programa sin una acción del usuario.
- **Siguiendo** muestra portada publicada por el programa (gato si falta/falla), nombre, número de episodios del feed, novedades y fecha del último. Tocar abre sus episodios. Dejar de seguir requiere confirmar y conserva los audios descargados y las posiciones.
- **Novedades** muestra únicamente episodios publicados en las últimas **72 horas (3 días)**, por fecha descendente. Las fechas futuras o ausentes no se tratan como novedades; los episodios anteriores permanecen en el catálogo de cada programa. La lista y las marcas caducan también con la pantalla abierta y se recalculan al volver a la app. La primera importación muestra el catálogo disponible, sin marcarlo entero como nuevo. Solo los identificadores incorporados después y publicados dentro de esas 72 horas llevan Nuevo; descubrir un episodio antiguo no lo convierte en novedad. Marcar novedades como vistas es independiente de Escuchado y de la posición de reproducción.
- **Descargados** conserva las filas de audio y el reproductor de producción. Añade estado de las descargas en curso/fallidas, progreso, Cancelar y Reintentar. Los audios descargados desde RSS quedan clasificados como Podcasts. El título y nombre del programa se guardan en el catálogo de Michi, sin editar etiquetas del archivo.
- Filas abiertas, márgenes de 24 dp, acento del tema, buscadores con superficie y forma iguales a Biblioteca, controles con objetivos de 48 dp. Descripciones en un diálogo desplazable, mensajes de error junto a su acción y contenidos bajo la navegación persistente.

## Actualización y descargas

- Actualización manual y tarea periódica de Android cada seis horas aproximadamente; requiere red, admite Wi-Fi o datos y está sujeta a batería/cuotas del sistema. Se puede desactivar. La tarea persiste al reiniciar el móvil. Forzar la detención de Michi puede detener los trabajos hasta volver a abrirla.
- Avisos de novedades desactivados inicialmente. Activarlos pide el permiso de notificaciones de Android cuando corresponde. Tocar el aviso abre Podcasts/Novedades. Solo se avisan incorporaciones publicadas dentro de las últimas 72 horas; el aviso tiene caducidad. No se anuncian fechas futuras que el autor no haya publicado.
- Descargas siempre manuales. Un servicio propio en primer plano mantiene la cola durante navegación, segundo plano y recreación de la actividad, con notificación de progreso. Cancelar descarta el temporal. Un fallo permite reintentar; una terminación del proceso conserva un registro de interrupción y requiere reintento al abrir. No se promete continuación por bytes tras reiniciar.
- Antes de descargar se vuelve a leer el RSS público y se comprueba que el episodio siga admitido. Se guarda primero un temporal privado, se comprueba que tenga audio reproducible y se compara su duración con la anunciada, si existe. Se admite una diferencia de hasta el mayor de 30 segundos o un 10 %, para pequeñas diferencias de codificación/anuncios; un recorte mayor se rechaza.
- Copia a la carpeta autorizada mediante un documento `.part`, que no lee la biblioteca. Solo se cambia a extensión de audio al terminar. Nombre disponible, sin sobrescribir. Registro persistente de la URI creada; la limpieza se limita a archivos creados por esa descarga. Límite de 1 GB por episodio.
- Borrar un audio permite volver a descargarlo después. Marcarlo como música se refleja como Guardado en Música; no provoca otra copia ni se revierte la clasificación del usuario. Cambiar de carpeta conserva los registros asociados a cada carpeta.
- Formatos: MP3, M4A, OGG, OPUS, AAC, FLAC y WAV según el MIME de audio del RSS. No convierte audio ni descarga vídeo.

## Solo contenido público: alcance y límites comprobados

No hay inicio de sesión, pagos, cookies de cuenta ni configuración de RSS privados. Se rechazan direcciones con credenciales, rutas privadas y parámetros de autenticación reconocibles. El parser excluye marcas de episodios para mecenas/fans/suscriptores, adelantos/tráilers identificados y `isAccessibleForFree=false`. La disponibilidad real depende del servidor; un RSS no tiene una marca universal de pago o de recorte. No se afirma que todos los enlaces de Substack/iVoox sean compatibles.

Prueba real del [RSS público de Días Extraños](https://feeds.ivoox.com/feed_fg_f1413939_filtro_1.xml), el 6 de septiembre: 250 entradas de origen; el parser Kotlin conserva **209 entradas** y excluye **41 exclusivas**. Son entradas públicas, no 209 descargas completas comprobadas.

Hallazgo adicional: «Sectas 3.0: la nueva era de la captación digital» anuncia 9:00 y 8.654.680 bytes, pero el servidor entrega audio/mpeg de 2.023.160 bytes y **126,354 segundos**. Comprobados HTTP y tipo con el cliente Kotlin y duración con ffprobe sobre una copia temporal local. La comprobación de duración rechaza ese adelanto aunque el RSS diga `episodeType=full`. La interfaz explica Audio completo no disponible. **Seguir este programa para novedades es viable; el RSS no garantiza que pueda descargarse cada episodio completo fuera de iVoox.** No se extrae el audio restringido de su app ni se presenta ese recorte como una descarga completa.

El RSS de Sergio Parra devolvió HTTP 403 en la consulta desde este equipo; no se ha validado su audio ni afirmado que sea de pago. El soporte de RSS público es genérico, sin un extractor específico para Substack.

## Persistencia, red y privacidad

`podcasts.bin` es un snapshot privado, versionado y atómico: programas, identidades vistas, preferencias y registros de descarga. Hasta 100 programas, 1.000 episodios por feed y 20.000 identificadores vistos por programa. Desinstalar o borrar datos pierde ese catálogo; los audios finales de la carpeta permanecen. No se sube música ni se crea una cuenta o servidor de Michi.

HTTPS, validación de redirecciones, rechazo de hosts locales y direcciones privadas resueltas, tiempos de espera y lecturas limitadas a 6 MB por feed. XML sin DTD/entidades externas, profundidad y número de entradas acotados. Portadas muestreadas a 320 px, 3 MB de entrada máximo y caché de hasta 150 imágenes. La reproducción de un audio local solo usa la portada ya guardada en caché, sin iniciar una descarga de imagen. Los proveedores reciben la IP y solicitudes del RSS, portadas o audio; actualizar automáticamente causa conexiones periódicas. Consultar PRIVACY.md.

## Código y verificación

Capturas nativas publicadas: [Siguiendo en Medianoche](screenshots/podcasts-following.png), [Siguiendo en Rosa al 130 %](screenshots/podcasts-following-rose.png) y [episodios y estados de descarga en Rosa](screenshots/podcasts-episodes-rose.png). Procedencia y contexto en [la guía de capturas](screenshots/README.md).

`podcasts/PodcastFeed.kt`: parser y reglas de disponibilidad/identidad. `PodcastNetwork.kt`: red. `PodcastStore.kt` / `PodcastRepository.kt`: persistencia. `PodcastDownloadService.kt`: cola y guardado. `PodcastRefreshService.kt`: actualización y avisos. `PodcastHome.kt` / `PodcastController.kt`: interfaz y acciones. `LibraryHome.kt` incorpora las vistas sin sustituir cabecera, filas locales ni navegación.

Previews de producción en `PodcastPreviews.kt`: Siguiendo, Novedades, Rosa con texto al 130 %/360 dp y vacío. Rutas debug de Showcase: `podcasts`, `podcast-news`, `podcast-empty`, `podcast-rose`. Datos ficticios sin red; no forman parte de la release.

Verificación automatizada: parser, filtros de pago/adelantos, entidades externas/UTF-16, URLs privadas/inseguras, límites, identidad sin GUID, duplicados, novedades vistas, episodio que cambia a pago, duración recortada, nombres sin colisión y snapshot Unicode/truncado/versionado. Resultados de compilación definitivos en HISTORIAL_CAMBIOS.md.

Cierre posterior: regla de 72 horas y corrección de cancelación después/durante la finalización. 82 pruebas por variante y APK oficial firmada verificadas. El [arnés nativo aislado](VALIDACION_PODCASTS.md) pasó por completo en Pixel desbloqueado; debug final instalada conservando preferencias, catálogo y programas. La pantalla Novedades final mostró tres episodios reales (4, 5 y 6 de septiembre) y excluyó los anteriores. Captura final y comprobación de conservación guardadas localmente en `tmp/rss-device-review/` y `tmp/podcast-final-user-state/`.

Validación nativa del 6 de septiembre, Pixel 7, 1.12.0 (22):

- Actualización mediante `adb install -r`, conservando preferencias y catálogo. Corregido el campo RSS para desactivar autocorrección: Gboard introducía espacios tras los puntos del dominio.
- Días Extraños añadido con el RSS de Aina: portada, 209 episodios, fecha del último, búsqueda por título y navegación entre Siguiendo/Novedades/Descargados. El histórico inicial no aparece marcado entero como nuevo.
- «Sectas 3.0» rechazado en el dispositivo con el mensaje de adelanto; no se guarda un audio parcial en la carpeta.
- RSS público de NASA's Curious Universe: 104 episodios admitidos. «Roman Series: Liftoff!» descargado a través de SAF, clasificado como Podcast y visible con título/programa y duración real 21:49 (RSS 21:37). Reproducción confirmada por la sesión Media3 en segundo plano; pausa mediante control multimedia del sistema; reinicio del proceso recupera 0:18 en pausa, sin autoplay. No se afirma escucha humana completa del episodio.
- Retirada mediante la interfaz del audio de validación y del programa NASA. Días Extraños permanece seguido. Los 112 archivos del inventario inicial de la raíz conservan ruta, tamaño y fecha; no queda audio de prueba ni `.part` en ella. Catálogo personal idéntico al inicial; restauradas las dos preferencias de última escucha que cambió la prueba.
- Capturas reales inspeccionadas: Siguiendo en Medianoche; Siguiendo y filas de Novedades en Rosa al 130 %, incluidos error de adelanto y estado Descargado. Contraste con PORTADA_1_4 y BORRADO_Y_PODCASTS: cabecera, márgenes, filas abiertas y navegación conservados; textos legibles y controles sin solapamiento observado. Apariencia, tamaño de texto y tiempo de apagado restaurados al terminar.
- JobScheduler registra el trabajo periódico 1200; ejecución manual forzada aceptada por Android. Avisos opcionales permanecen desactivados. Esto no demuestra la entrega de un aviso ante una publicación futura.

Evidencias locales de validación inicial en `tmp/rss-device-review/`; cierre en `tmp/podcast-regression/` (no se publican indiscriminadamente). La batería final comprobó cancelación activa/en cola/después de completar/durante commit, reintento con audio idéntico y clasificación, corte HTTP controlado, fallo de permiso y creación SAF controlados, interrupción real del proceso y recuperación, aviso de una nueva entrada controlada, apertura de Novedades, actualización repetida sin duplicados y desactivación del trabajo. Se retiró la variante aislada y sus audios de prueba. El tiempo de apagado quedó en su valor original de 60 segundos.

Alcance: los fallos HTTP y de proveedor y la nueva publicación del arnés se simulan; servicios, almacenamiento, audio, JobScheduler y notificación se ejecutan realmente en Android. La ejecución forzada del trabajo no certifica horarios bajo Doze ni puntualidad después de reiniciar el teléfono. No se llenó el almacenamiento ni se revocó la carpeta personal. La reproducción en segundo plano y recuperación se probaron con audio real en la revisión inicial; pantalla bloqueada, Bluetooth y otros dispositivos siguen dentro de las comprobaciones generales del proyecto.

Referencias técnicas: [RSS 2.0](https://www.rssboard.org/rss-specification), [JobScheduler](https://developer.android.com/reference/android/app/job/JobScheduler), [servicio dataSync](https://developer.android.com/develop/background-work/services/fgs/service-types#data-sync) y [permiso de notificaciones](https://developer.android.com/develop/ui/compose/notifications/notification-permission).

## Añadir por nombre o por enlace normal — 1.17.1 (MMA-047)

El diálogo «Añadir podcast» admite el nombre del programa o cualquier enlace habitual. El botón dice **Buscar** con un nombre y **Seguir** con un enlace; la acción Buscar del teclado hace lo mismo.

- **Nombre:** consulta al directorio público de Apple Podcasts (tienda de España, hasta 12 resultados, sin cuenta ni clave). Cada resultado muestra portada, nombre, autor y número de episodios; los ya seguidos aparecen como «Siguiendo». Tocar uno lo sigue por su RSS con el flujo de validación existente (episodios públicos, sin duplicados). Sin resultados: «No encuentro ningún programa llamado «…». Prueba con otro nombre o pega su enlace.»
- **Enlace:** página de programa de iVoox (`…_sq_f1<id>_1.html`) → RSS público `feeds.ivoox.com/feed_fg_f1<id>_filtro_1.xml`; página de episodio de iVoox → se localiza el programa dentro de la página; Apple Podcasts (`…/id<N>`) → consulta del identificador; Spotify → no publica RSS, se lee el nombre del programa y se busca por nombre; cualquier otra página → se usa el RSS que anuncie en su cabecera; RSS y canales de YouTube → como antes. Las direcciones sin `https://` se completan.
- Límites: Días Extraños (Santiago Camacho) no está en Apple Podcasts; hay que pegar su página de iVoox. iVoox no ofrece buscador público. Las páginas y respuestas se limitan a 2 MB y solo HTTPS público, como el resto de la sección.

Código: `podcasts/PodcastDirectory.kt` (`classify`, `resolve`, `parseAppleResults`, `discoverFeed`, `pageTitle`), `PodcastController.lookup`, diálogo en `PodcastHome.kt`. Pruebas: `PodcastDirectoryTest`. Pendiente de comprobar en el OPPO (MMA-047).

## Escuchados — 1.17.2 (MMA-047, paso 6)

En el detalle de un episodio: **Marcar escuchado** / **No escuchado**. Un episodio escuchado muestra «Escuchado» en lugar de «Nuevo», su título en color secundario, deja de contar como novedad y suma en la cabecera del programa («· 2 escuchados»). Se guarda por programa (`PodcastShow.listened`, archivo `podcasts.bin` versión 2; la versión 1 se sigue leyendo) y sobrevive a las actualizaciones del RSS. Comprobado en el OPPO el 21 de octubre. Propuesta de navegación en `mockups/podcasts/propuesta-podcasts-2026-10-21.html` (MMA-054).

## Navegación — 1.18.0 (MMA-054, pasos 1 y 2)

Sustituye el recorrido de la sección descrito arriba (Siguiendo · Novedades · Descargados como pestañas), que queda como historia.

- **Pestaña Podcasts:** «Biblioteca» compacto; «Tus programas» como fila de portadas de 72 dp ordenadas por última publicación, con el número de episodios nuevos sin ver; la última portada es «Añadir». Menú ⋮ de la fila: Actualizar, Marcar novedades como vistas, Ajustes de podcasts.
- **Lista única de episodios** de todos los programas por fecha, con chips **Todos · Nuevos · Sin escuchar · Descargados**. Nuevos: publicados en los últimos 3 días y no escuchados (el aviso del sistema abre con este chip). Sin escuchar: descargados que aún no se han escuchado, es decir, lo que se puede oír ahora. Descargados: la lista de audios descargados, reproducible. Búsqueda de episodios y filtro «Tema» por etiquetas debajo.
- **Página de programa:** «← Podcasts» y menú ⋮ (Etiquetas…, Programas parecidos, Marcar novedades como vistas, Dejar de seguir); portada, título, autor, episodios y escuchados; avisos plegados con «más»; chips Todos · Nuevos · Sin escuchar · Escuchados con recuentos; búsqueda dentro del programa. Marca, título y pestañas de Biblioteca se ocultan dentro del programa.
- Filas: portada 48 dp, título en dos líneas, línea de datos (Nuevo/Escuchado · fecha · duración) y la acción de descarga. El paso 3 de la propuesta (botón único de reproducir) llegará con el streaming.

Código: `PodcastHeader`, `PodcastTile`, `podcastEntries`, `podcastEmptyMessage` y `PodcastFilter` en `podcasts/PodcastHome.kt`; `hideChrome` en `ui/LibraryHome.kt`. Propuesta de referencia: `mockups/podcasts/propuesta-podcasts-2026-10-21.html`. Comprobado en el OPPO el 21 de octubre en Medianoche al 100 %.

## Reproducir desde el episodio descargado — 1.18.1 (B-019, D-009)

El estado descargado de cada fila ofrece **Reproducir** en el mismo lugar que ocupaba Descargar. Al pulsar se reproduce ese archivo local y se conserva la página del programa o la lista que se estaba consultando. Al terminar la descarga no comienza a sonar por sí solo. Si ya se había empezado el episodio, se retoma su posición; si estaba finalizado, empieza desde cero. Sigue usando el servicio y los controles del sistema.

Un episodio reclasificado como música mantiene «Guardado en Música» y también permite reproducirlo, usando su clasificación actual. Las descargas en cola, progreso, cancelación y reintento mantienen su comportamiento. Esto resuelve la acción posterior a la descarga; no implementa el rediseño completo del botón redondo propuesto en B-017, que sigue propuesto. La referencia anterior al streaming como dependencia es histórica: D-007 lo descartó.

## Añadir al principio — 1.18.2 (B-020, D-010)

Por petición de Aina, **Añadir es siempre el primer elemento de Tus programas**, antes de las portadas; sustituye su posición al final descrita en 1.18.0. Los programas mantienen el orden por última publicación. Conserva el diseño y abre el mismo diálogo Añadir podcast.

Comprobado en OPPO con varios programas seguidos: visible al entrar, diálogo accesible, icono y etiqueta completos en Medianoche al 100 % y 130 %. Escala original restaurada. Test/lint/assembleDebug correctos e instalación con datos conservados.

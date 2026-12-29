# Continuidad de Michi Música Android

Actualizado: 2026-10-21. Punto de entrada para continuar sin depender del historial del chat.

**Ubicación (desde el 21 de octubre de 2026):** este repositorio vive en `Repositorios/michi_android/`, al mismo nivel que `reporductor_musica/` (la app de Windows, que solo lo usa como referencia de solo lectura). Antes estaba dentro de aquella como `_michi_musica_android_build/`; esa ruta ya no contiene el código. Abrir las sesiones de IA en la nueva carpeta. Tardis lo lista como la iniciativa «michi-android» y vigila `memorias/`.

## Igualar el volumen — 1.23.0 (29 de diciembre)

Aina pidió igualar el volumen «como en Spotify» (B-041, D-020). Cada audio se mide una vez en el móvil (`playback/Loudness.kt`, `playback/LoudnessAnalyzer.kt`) y `playback/PlaybackService.kt` lo lleva a -14 LUFS al reproducir: baja con el volumen del reproductor y sube con `LoudnessEnhancer`. Interruptor «Igualar el volumen» en Ajustes. Pruebas y lint correctos. Instalada en el OPPO (1.23.0, 48) y cerrada a petición de Aina, sin escuchar en el móvil. **Siguiente comprobación:** escuchar el paso de una canción floja a una fuerte y al revés (por ejemplo «Marta Sánchez – Dime la verdad» y «Soraya – Self Control»); confirmar que la floja sube sin distorsión y que la medición inicial de la biblioteca no frena la app.

## Borrar deslizando, con «Deshacer» — 1.22.0 (29 de diciembre)

Aina pidió rediseñar cómo se borra una canción o un pódcast y ver cómo lo hacen las mejores apps (B-039). Vio la maqueta `mockups/borrar/propuesta-borrar-2026-12-29.html` y respondió «hazlo» (D-019). Hecho en 1.22.0: deslizar la fila a la izquierda borra (`ui/SwipeToDelete.kt`), ningún camino pregunta, una barra ofrece «Deshacer» durante 7 segundos y Descargados tiene «Borrar escuchados». Reglas que deben conservarse: el archivo solo se borra cuando la barra se cierra, al borrar otra cosa o al salir de la app (`commitDeletion` en `MainActivity.kt`); el gesto nunca es el único camino (menú ⋮, ficha y acción de TalkBack); un borrado nuevo no lleva aviso de confirmación, lleva «Deshacer». Pruebas y lint correctos y pantalla vista en imágenes de Robolectric (A-007). **La 1.22.0 (47) está instalada en el OPPO** con `adb install -r` (autorizado por Aina), sin verla ni manejarla por ADB. Siguiente comprobación, con audios creados para la prueba: la lista «Sin comprobar» de la entrada 1.22.0 del historial. «Dejar de seguir» y el borrado de listas no han cambiado.

## Buscar rediseñado — 1.21.0 (29 de diciembre)

Aina avisó de que Buscar tenía demasiado texto y no dejaba ver los resultados (B-037). Vio la maqueta `mockups/buscar/propuesta-buscar-2026-12-29.html` y respondió «hazlo» (D-018). Hecho en 1.21.0: barra fija con el gato y el campo «Buscar en YouTube», sin título ni botón; filas de 72 dp con el botón redondo único de Podcasts; tocar la fila abre el vídeo; búsquedas recientes al entrar. Detalle en [Buscar 1.5](BUSCAR_1_5.md), sección «Rediseño 1.21.0». Regla que debe conservarse: una fila de resultado lleva un solo botón y su estado va en la línea del canal. Pruebas y lint correctos y pantalla vista en imágenes de Robolectric (A-007). **La 1.21.0 (46) está instalada en el OPPO** con `adb install -r` (autorizado por Aina), sin abrirla ni verla: había otra app en primer plano. Siguiente comprobación: buscar, abrir un vídeo, guardar y reproducir, cerrar la app y ver que las recientes siguen, y la opinión de Aina. Queda propuesto B-038: que guardar un audio no bloquee buscar.

## Cabecera fija y volver arriba — 1.20.1 (29 de diciembre)

Aina usó la 1.20.0 y avisó de que la cabecera se iba al desplazar y no podía volver arriba (B-036). Vio la maqueta `mockups/cabecera/propuesta-cabecera-2026-12-29.html` y respondió «hazlo» (D-017). Hecho en 1.20.1: barra fija de una línea `HomeTopBar` en `ui/LibraryHome.kt` (gato, Música / Podcasts, Buscar, Ajustes), vuelta arriba con el gato, la sección elegida o «Biblioteca», agarre rápido `FastScroller` en Música y barra fija `PodcastShowBar` en la página de programa. Regla que debe conservarse: la navegación nunca va dentro de la lista (A-006). Instalada y vista en el OPPO en Medianoche al 100 %. Siguiente comprobación: Rosa, texto al 130 % (el gato se retira por encima del 115 %), TalkBack y la opinión de Aina. Antes de abrir o manejar Michi por ADB, comprobar el foco en una orden aparte y parar si hay otra app delante.

## Podcasts usables: paso 1 — 1.19.0 (28 de diciembre)

Aina pidió hacer usable Podcasts (B-032). Propuesta vigente: `mockups/podcasts/propuesta-podcasts-2026-12-28.html`; respuestas en D-014 (apartados Para escuchar y Novedades, fila que abre ficha, cola en ese orden, sin borrado automático, velocidad solo en pódcast), D-015 (cabecera compacta sin «Biblioteca») y D-016 (etiquetas fuera de la vista y ninguna fila de botones que se corte). Hecho el paso 1 de B-033: fila con botón único (`episodeAction` en `podcasts/PodcastEpisodeState.kt`), ficha en hoja inferior (`PodcastDialogs`) y escuchado automático (`PlaybackService.markFinished`). La 1.20.0 completa los pasos 2 y 3 y la cabecera compacta (B-034): portada con «Para escuchar» y «Novedades», cola en ese orden, Velocidad · Notas · Dormir y «Después» en Ahora suena, y etiquetas ocultas con `TAGS_VISIBLE` en `ui/LibraryHome.kt`. Siguiente: comprobación de Aina en el OPPO (instalada, sin ver), filtros de la página de programa y la decisión 7 (B-035). Lección: Aina aprueba la pantalla entera; no entregar un paso que apenas cambia lo que se ve al abrir.

## Publicidad en pódcast: Atrás 5 · Adelante 5 — 1.18.5 (6 de noviembre)

Aina avisó de que los pódcast descargados traen publicidad. Diagnóstico B-025: va dentro del archivo (Megaphone y Acast la cosen al servir; otros productores la graban); iVoox y Prisa bajan limpios; no hay dirección alternativa. Se propuso detectarla con transcripción e IA (B-026) o botones de salto (B-027); Aina descartó ambas: «no compliquemos, pone un avanzar +05 y listo» (D-012). Hecho B-028 (1.18.4, botón «+5 s» de texto) y, al rechazarlo Aina por estética, B-029 (1.18.5, D-013): con pódcast la fila es Atrás 5 · Reproducir · Adelante 5 con los iconos Material `replay_5`/`forward_5`, sin Anterior ni Siguiente; `skipSeekPosition` en `ui/PlayerHome.kt`. Comprobada por Aina en el OPPO el 9 de noviembre. No retomar la detección automática sin que Aina lo pida; la propuesta visual queda en `mockups/podcasts/propuesta-publi-2026-11-06.html` como referencia descartada. Estado de verificación e instalación en el historial.

## Añadir primero en Podcasts — 1.18.2 (22 de octubre)

B-020 completada y D-010 vigente: Añadir es el primer elemento de Tus programas; después siguen los programas en su orden por última publicación. Esta indicación sustituye la posición final descrita en 1.18.0. Versión 1.18.2 (39) instalada conservando datos; test/lint/assembleDebug correctos. Verificado en OPPO al 100 % y 130 % y comprobada la apertura del diálogo; tamaño habitual restaurado.

## Reproducir desde la descarga — 1.18.1 (22 de octubre)

B-019 completada y D-009 aprobada: al terminar una descarga, Buscar y las filas de Podcasts ofrecen **Reproducir** en el mismo lugar. Solo suena al pulsar; se abre el archivo local exacto y los podcasts retoman su posición. `SavedDownload` conserva carpeta, URI y nombre durante la sesión de Buscar; `MichiRoot` conecta ambas pantallas con la lectura de la carpeta y `playDownloadedSong`, sin cambiar la navegación. No sustituir por streaming ni autoplay.

1.18.1 (38) instalada en OPPO con `-r`. Test/lint/assembleDebug correctos: 178 debug, 165 release y 165 validation; lint sin errores. Descargas reales y reproducción verificadas para canción y podcast, incluida una copia de título duplicado y reanudación. Revisión visual Medianoche 100 % y Podcasts Rosa 130 %; todos los archivos de prueba retirados. Detalle y límites en el historial. B-017 sigue propuesto (rediseño completo del botón), B-006 no se cierra por esta revisión parcial. La memoria A-001 explica cómo evitar evidencias obsoletas de uiautomator durante audio activo.

## Podcasts fácil de navegar (1.18.0, 21 de octubre) y memoria de ideas

Aina aprueba la propuesta visual y se implementan sus pasos 1 y 2: cabecera compacta, portadas con contador de nuevos y «Añadir», lista única de episodios con chips Todos · Nuevos · Sin escuchar · Descargados, página de programa breve con menú ⋮. «Sin escuchar» son los descargados pendientes (aclaración de Aina). Comprobado en el OPPO en Medianoche al 100 %; falta Rosa, 130 %, aviso de novedades y menú ⋮ en dispositivo. El paso 3 (botón único de reproducir) ya no espera al streaming: Aina lo descartó el 21 de octubre junto con el aviso de datos móviles y la descarga automática (D-007, ver más abajo); el botón debe replantearse sobre la descarga. Detalle en [Podcasts RSS 1.12](PODCASTS_RSS_1_12.md), sección 1.18.0.

Desde esta versión existen `memorias/backlog.json` y `memorias/decisiones.json` (plantillas de Tardis): leerlos al empezar y actualizarlos al terminar cada tarea, como pide `AGENTS.md`; un hook `SessionStart` en `.claude/settings.json` imprime su resumen.

## Escuchados, revisión de 1.17.0 y propuesta de Podcasts (1.17.2, 21 de octubre)

Hecho: Marcar escuchado en el detalle del episodio (comprobado en el OPPO) y aviso de iVoox cuando la búsqueda por nombre no encuentra nada. Propuesta visual para la navegación de Podcasts en `docs/mockups/podcasts/propuesta-podcasts-2026-10-21.html` (MMA-054), pendiente de tres decisiones de Aina. Revisión de solo lectura de 1.17.0 (etiquetas, Parecidas, listas con IA): todo trabaja dentro de la biblioteca; lo que Aina quería (descubrir música nueva para descargar y listas con IA que propongan canciones nuevas) no existe y queda propuesto como MMA-053 con las decisiones que debe tomar sobre datos y coste. Registrar escuchas en local: diseño mínimo en MMA-020. ID duplicado resuelto: la corrección de enlaces de Buscar de 1.16.2 pasa a MMA-052; MMA-046 es etiquetas.

## Podcasts por nombre o enlace (1.17.1, 21 de octubre) y resto del plan MMA-047

**Hecho el 21 de octubre (1.17.1, 35):** pasos 1 y 2 de la lista siguiente, descritos en [Podcasts RSS 1.12](PODCASTS_RSS_1_12.md), sección 1.17.1. Comprobada en el OPPO: buscar «Nadie sabe nada», seguir el primer resultado (quedó seguido) y pegar la página de iVoox de Días Extraños (responde «Ya sigues este podcast»). Sin ver en pantalla: Apple, Spotify, RSS anunciado y texto sin resultados. Los pasos 3, 4 y la descarga automática del 6 quedaron descartados el 21 de octubre (D-007): Aina quiere descargar los episodios que elija («la gracia es poder descargar el podcast»), el aviso de datos móviles le da igual y no quiere descarga automática porque no sigue todos los capítulos. Quedan el paso 5 (B-009) y el botón único de la fila (B-017) replanteado sobre la descarga.

Aina cierra el 20 de octubre pidiendo que quede documentada la recomendación de podcasts para retomarla mañana. Estado: la sección Podcasts funciona, pero exige pegar la dirección exacta del RSS; los enlaces normales (página de iVoox, Apple Podcasts, Spotify) se rechazan y eso es lo que hace que «el sistema de podcasts no funciona» para una persona no técnica.

Recomendación, por orden, para implementar en una sesión dedicada (no mezclar con otras pantallas):

1. **Buscar por nombre dentro de Michi** con el directorio público de Apple Podcasts (`https://itunes.apple.com/search?media=podcast&term=<texto>`), que devuelve `feedUrl` sin cuenta ni clave. Añadir un campo «Nombre del programa o enlace» en Podcasts → Seguir, con resultados (nombre, autor, imagen) y botón Seguir que use el flujo RSS actual (`podcasts/PodcastFeed.kt`, `PodcastRepository`). Mantener el diseño de filas abiertas de la ficha [Podcasts RSS 1.12](PODCASTS_RSS_1_12.md).
2. **Aceptar enlaces de página** y deducir el RSS: Apple Podcasts (`podcasts.apple.com/.../id<N>` → `itunes.apple.com/lookup?id=<N>`), iVoox (página del programa → su `feed` público; comprobar con Días Extraños, cuyo RSS ya se usa) y, si es posible, Spotify solo por nombre (no expone RSS).
3. ~~Escuchar en streaming con descarga opcional~~ Descartado por Aina (D-007): la descarga es la gracia.
4. ~~Avisar antes de descargar con datos móviles~~ Descartado por Aina (D-007).
5. Leer la subcarpeta `podcast` de la carpeta de música o mover esos audios a la raíz.
6. Marcar escuchados (hecho en 1.17.2); ~~descarga automática opcional del último episodio~~ descartada por Aina (D-007): quiere elegir qué capítulos bajar.

Además, pendiente del 20 de octubre: restaurar en el OPPO los 11 programas del Pixel (catálogo fusionado preparado en el área temporal de aquella sesión; si no se conserva, volver a fusionar desde `tmp/ivoox-device-review/podcasts-after.bin`). Requiere Michi cerrada y permiso de Aina para escribir en los datos de la app.

Validación en dispositivo de Ahora suena 1.16.6 (MMA-049): completada el 20 de octubre en el OPPO (con la debug 1.17.0 (34) que instaló la otra sesión): deslizar carátula, cola de una pista (podcast), Dormir en música y podcast, Rosa a 1.0 y 1.3, título corto/largo sin desplazamientos y barra fluida, todo correcto; detalle en la entrada «Validación en OPPO» del historial. Queda pendiente solo la cola de una canción en música y las previews. Observaciones nuevas anotadas en MMA-027: Azar apareció desactivado tras pasar por un podcast y volver a música, y en Biblioteca › Podcasts al 130 % «Añadir podcast» se parte y «Descargados» queda cortado.

## Etiquetas, listas propias e IA opcional (1.17.0, 20 de octubre)

Aina pide clasificar música y podcasts con etiquetas cerradas para buscar por ánimo o momento, hacer listas y encontrar parecidos, y pregunta por OpenAI con un modelo barato. Tras el diseño en chat y nueve pantallas aprobadas, **elige el alcance completo y acepta guardar su clave de OpenAI en el móvil, cifrada, con llamadas solo al pulsar**. Implementado en `tags/` y `lists/` con cambios en `MainActivity.kt`, `ui/LibraryHome.kt`, `ui/ListsHome.kt`, `ui/PlayerHome.kt`, `ui/SongActions.kt` y `podcasts/PodcastHome.kt`. Leer [Etiquetas 1.17](ETIQUETAS_1_17.md) antes de tocar nada de esto: vocabulario, reglas, dónde se guarda cada cosa, qué se envía a OpenAI y límites.

Decisiones que deben conservarse: las etiquetas nunca se escriben en el audio (viven en `Michi Etiquetas/etiquetas.json` y en una copia privada); un filtro, «Parecidas a esta» y una lista dinámica son fuentes `michi://tags/...` que viajan por el mismo `playlistUri` que una lista Markdown, con los mismos fallbacks; las listas propias son `.md` en `Michi Listas/` que lee el importador existente; la IA es opcional, propone sin confirmar (borde discontinuo) y nunca trabaja en segundo plano; «Borrar» sigue siendo la última opción de todo menú. El principio «La música nunca se sube a servicios externos» se mantiene: a OpenAI solo viajan título, artista y álbum (o título, autor y descripción de un programa) cuando la persona pulsa, descrito en `PRIVACY.md`, `THIRD_PARTY.md` y `REVISION_SEGURIDAD.md`.

Estado: `gradlew test lint assembleDebug --offline` con JDK 21 correcto, 152 pruebas por variante y lint sin errores (el aviso de indentación que vio la otra sesión a mitad de trabajo ya no existe). Debug 1.17.0 (34) instalada en el OPPO con `adb install -r` conservando datos. Comprobados en pantalla el menú ⋮, la hoja de etiquetas (escribe `musica/Michi Etiquetas/etiquetas.json`), chips y filtro, lista dinámica, menú Añadir lista, editor de lista propia (`musica/Michi Listas/Prueba Michi.md`) y Ajustes › Etiquetas e IA. IA comprobada con la clave de Aina en el móvil: `gpt-4.1-nano` resultó mediocre (63/127, una etiqueta por canción) y Aina decidió **`gpt-6-luna` con razonamiento bajo como modelo único, sin selector**; con él 127/127 canciones etiquetadas en cuatro dimensiones y confirmadas por Aina (128 en `etiquetas.json`). **Sin comprobar Parecidas con la biblioteca etiquetada, reanudación con filtro, Podcasts, «Pedir a la IA» y TalkBack.** Quedan en la carpeta de Aina las etiquetas confirmadas y dos listas de prueba («Alegre» dinámica y «Prueba Michi»), que ella puede quitar desde la app. La última APK compilada (chips «Energía alta») está pendiente de instalar. No manejar el móvil por ADB mientras Aina lo usa: un toque a ciegas abrió Google Wallet y otro arrancó una canción. Siguiente comprobación: MMA-051 del backlog, con audios de prueba. Para añadir una etiqueta nueva: una línea en `TagVocabulary.all` (el esquema de la IA y los chips salen de ahí); para una acción nueva de pista: `songActionLabels` y los dos menús.

## Trabajo de otra sesión en curso (20 de octubre)

Hoy hay dos sesiones de IA editando a la vez este repositorio e instalando en el mismo OPPO. Pertenecen a la otra sesión, no a quien escribe esta guía: la 1.16.3 (30), que añade el logo de YouTube en Buscar (`res/drawable/ic_search_youtube.xml`, `youtube/SearchContent.kt`) y se instaló sin entrada en el historial; y el trabajo en curso de `lists/`, `tags/` (sugerencias de etiquetas por IA), Similares, Añadir a lista y el editor de listas en `MainActivity.kt`, con `docs/ETIQUETAS_1_17.md` sin terminar. A esta fecha no tiene entrada en el historial ni lint limpio (`MainActivity.kt`, SuspiciousIndentation) y `app/build.gradle.kts` ya marca 1.17.0 (34) sin instalar ni documentar. No «arreglar» ni documentar ese código desde otra sesión: le corresponde a quien lo escribe, según «Sesiones en paralelo» de `AGENTS.md`. El commit instantánea `19ef415` conserva el estado conjunto de hoy.

Alcance por confirmar: `tags/` envía títulos y artistas a un servicio externo (OpenAI, cliente `tags/OpenAiChat.kt`) con una clave que la persona guarda cifrada en el móvil (`tags/ApiKeyStore.kt`). `docs/ETIQUETAS_1_17.md` dice que Aina aprobó ese alcance y `PRIVACY.md` ya lo describe, pero `AGENTS.md` mantiene el principio «La música nunca se sube a servicios externos» y `THIRD_PARTY.md` no menciona OpenAI. Hay que contrastar ambas cosas y Aina debe confirmar qué datos pueden salir del dispositivo; esta guía no lo decide.

## Mejoras de producto en Ahora suena (1.16.6, 20 de octubre)

Aina pide aplicar las mejoras de producto de la revisión del día, salvo podcasts: título corto centrado en su bloque, barra de progreso fluida, deslizar la carátula para cambiar de pista y temporizador también para música como cuarto modo de la fila, etiquetado «Dormir» porque «Temporizador» no cabía (aviso de Aina). Detalle en [Player 1.7](PLAYER_1_7.md), sección 1.16.6, y nota en [Temporizador 1.14](TEMPORIZADOR_PODCASTS_1_14.md). 145 pruebas por variante; lint bloqueado por un error ajeno en `MainActivity.kt` (editor de listas de otra sesión en paralelo). Debug 1.16.6 (33) instalada en el OPPO. Durante esta sesión otra sesión editó a la vez `PlayerHome.kt`, `MainActivity.kt` y `LibraryHome.kt` (Etiquetas, Similares, Añadir a lista, editor de listas); los parches se aplicaron sobre el contenido vigente y compilan juntos, pero conviene que una sola sesión instale y documente cada versión.

## Ahora suena sin saltos (1.16.4 y 1.16.5, 20 de octubre)

Aina pide, pensando en UX/UI, que al pasar de canción no se mueva nada: carátula y metadatos fijos y botones que no bailen cuando aparece la carga. Resuelto en `ui/PlayerHome.kt` y `ui/SongArtwork.kt`: título con dos líneas reservadas, «Preparando…» centrado en la fila de tiempos de altura fija (solo tras 400 ms; el error con Reintentar en línea es la única fila que se añade) y carátula que conserva la anterior y se funde (`holdPrevious`, también en el mini reproductor). La 1.16.4 añadía una ranura de 40 dp y Aina avisó de que Azar/Repetir se cortaban en el OPPO; retirada en 1.16.5 (32), que además baja el mínimo de carátula a 120 dp para que todo quepa sin desplazamiento. Reglas en [Player 1.7](PLAYER_1_7.md), sección 1.16.4/1.16.5. 118 pruebas por variante; debug 1.16.5 instalada en el OPPO conservando datos con el móvil bloqueado, sin comprobación visual. Siguiente comprobación: abrir Ahora suena, pulsar Siguiente varias veces (títulos cortos y largos, con y sin carátula) y confirmar que nada se desplaza; después, previews del reproductor en Android Studio.

## Podcasts en el OPPO: diagnóstico y buscador corregido (1.16.2, 20 de octubre)

Aina dice que «el sistema de podcasts no funciona». Comprobado en su OPPO: el catálogo no existía (nunca se había seguido nada en este móvil; sus 11 programas están en el Pixel, copia del 17 de septiembre en `tmp/ivoox-device-review/podcasts-after.bin`). Seguir el RSS de Días Extraños, listar y descargar un episodio completo y «Guardar MP3 → Podcasts» desde Buscar funcionan. El fallo reproducible estaba en Buscar: el teclado mete espacios al escribir un enlace y la app daba un error genérico; corregido en 1.16.2 (`normalizeYouTubeInput`, autocorrección desactivada, mensaje concreto). No se pudo repetir la prueba en el OPPO tras instalar (la sesión no obtuvo permiso para seguir manejando el móvil); queda cubierto por las pruebas unitarias y pendiente de confirmar a mano.

Pendiente inmediato: restaurar los 11 programas en el OPPO. El archivo fusionado está preparado en el área temporal de la sesión (formato `PodcastStore` v1, ida y vuelta verificada byte a byte); hay que escribirlo en `files/podcasts.bin` con `adb exec-in run-as com.ainalluna.michimusica` con Michi cerrada y sin `podcasts.bin.bak` presente. Plan de mejoras en MMA-047; empezar por buscar podcasts por nombre y aceptar enlaces de iVoox/Apple Podcasts.

## Letras sincronizadas recuperadas (1.16.1, 20 de octubre)

Las letras `.lrc` se guardaban con tipo `text/plain` y Android las renombraba a `X.lrc.txt`, de modo que Michi nunca las volvía a encontrar. Arreglado en `lyrics/LyricsStorage.kt` con `lyrics/LyricsFileNames.kt`: tipo genérico al crear el `.lrc`, recuperación automática de los nombres antiguos al abrir Letra (renombra la copia más reciente y retira las anteriores si el renombrado funciona) y limpieza en Quitar letra. 113 pruebas por variante. Debug 1.16.1 (28) instalada en el OPPO; It's My Life comprobada como sincronizada y su archivo renombrado. Pendiente: probar un guardado nuevo desde LRCLIB y Quitar letra con una copia antigua (MMA-028). El almacenamiento de letras es el mismo para música y podcasts.

## Menú de opciones en Ahora suena (1.16.0, 20 de octubre)

Aina pide borrar la canción desde la pantalla de la carátula y aprueba hacerlo como un menú que irá creciendo. Implementado en `ui/PlayerHome.kt` (`PlayerMenu`): botón ⋮ en la esquina superior derecha de la cabecera, en lugar del gato decorativo, con Marcar como podcast/música y Borrar canción/episodio (último y en rojo). Etiquetas compartidas con Biblioteca en `ui/SongActions.kt`; conexión en `NowPlayingScreen` y cierre automático de Ahora suena cuando la pista mostrada desaparece (`closeNowPlayingAfterSongVanished`). 108 pruebas por variante, lint limpio; debug 1.16.0 (27) instalada en el OPPO conservando datos y menú comprobado en captura. Para añadir una opción nueva: un `DropdownMenuItem` más en `PlayerMenu`, manteniendo la acción destructiva al final. Siguiente comprobación con audios de prueba: borrar desde ese menú la pista actual con siguiente, la última de la cola y una reanudación (MMA-035). Aina aún no ha decidido qué más entrará en el menú.

## Letra mantiene la pantalla encendida (1.15.0, 20 de octubre)

Aina pide que en modo letras no se apague la pantalla del OPPO. Implementado en `MainActivity.kt` (`MichiRoot`) con `keepScreenOnForLyrics` de `lyrics/LyricsScreenAwake.kt`: la bandera `FLAG_KEEP_SCREEN_ON` se activa solo con Letra abierta y la canción sonando, y se retira en pausa, al volver atrás o al cambiar de pestaña. Compilación y 105 pruebas por variante correctas con JDK 21. Debug 1.15.0 (26) instalada en el OPPO conservando datos y verificada con `dumpsys window`: la ventana retiene la pantalla solo con Letra abierta y audio sonando; en pausa y fuera de Letra no. Pendiente opcional: esperar el apagado real de 30 s con letra sincronizada. Publicación y Pixel sin cambios.

## OPPO: Niagara personalizado con Michi

Aina rechaza el primer fondo con gato y pide textura sin gato. Sustituido por papel mate azul noche con rosa muy discreto. Desactivadas las previsualizaciones del inicio mediante Productividad → Respuestas rápidas; Telegram vuelve a una sola fila, sin cambiar sus avisos de Android. Conservados los nueve favoritos y Michi con su icono propio, contornos claros, nombres, cabecera y controles multimedia. Copia final `NiagaraLauncherBackup-2026-09-20-083746.nlb` y tema `shared_theme_20260920_083704.nlt` en Descargas. Persistencia comprobada tras relanzar Niagara; apagado restaurado a 30 segundos. [Configuración, verificación y recuperación](OPPO_NIAGARA_MICHI.md). Esta personalización no cambia la interfaz ni el código de Michi.

## Instalación completada el 20 de septiembre en OPPO Find X9 Pro

Aina conecta su OPPO Find X9 Pro (ARM64), activa depuración USB y autoriza ADB. El dispositivo no tenía `com.ainalluna.michimusica`: instalación nueva de la APK debug 1.14.1 (25) preparada con la firma original. `adb install -r` devuelve Success; versión instalada y apertura de MainActivity confirmadas por Android, proceso presente y sin entradas en el registro de fallos filtrado por su PID. El teléfono estaba bloqueado al verificar la pantalla; no se ha comprobado visualmente el inicio ni configurado carpeta o reproducción en este OPPO. No se borraron datos ni se migró la biblioteca del Pixel. La petición de instalación en el OPPO está completada; actualización del Pixel y publicación no realizadas.

### Preparación y bloqueo USB inicial, ya resuelto

La clave existente en `%USERPROFILE%\.android\debug.keystore` coincide ahora con el certificado de la app personal documentado el 17 de septiembre. Se ha firmado la APK 1.14.1 validada mediante `scripts/install_packaged_1_14_1.ps1 -SoloPreparar`; actualización lista en `tmp/install-1.14.1/resultado/Michi-Musica-1.14.1-actualizacion.apk`. `gradlew test lint assembleDebug --offline` completado correctamente, con 102 pruebas por variante sin fallos. La falta de firma descrita abajo es histórica y ya está resuelta en este equipo.

Inicialmente `adb devices -l` devolvía una lista vacía. Windows reconocía el OPPO como dispositivo de archivos; tras habilitar la depuración USB, ADB quedó autorizado. No fue necesario generar claves ni desinstalar. Publicación fuera del alcance de esta petición.

## Corrección de descargas iVoox 1.14.1: validada en Pixel; pendiente de instalar

Aina comunica fallos de muestras y descargas en podcasts y propone DEX como ejemplo. [Diagnóstico y corrección](CORRECCION_IVOOX_1_14_1.md): el RSS de DEX entrega recortes, pero la acción pública de descarga de iVoox permite obtener completos tres episodios comprobados, sin cuenta. Implementada resolución pública por identificador, Referer limitado al host y reintento para registros `unavailable`. Se conserva la verificación de audio, filtros de pago, SAF y diseño vigente. Se corrige la conclusión histórica de que el recorte RSS implica que el audio completo no está disponible públicamente.

Versión 1.14.1 (25); `test lint assembleDebug :app:assembleValidation --offline` correcto, 102 pruebas por variante y lint sin errores/14 advertencias app. **Validada en Pixel:** descarga completa de El Anticristo tiene wifi (10.262 s), reintento de recibo rechazado, SAF/clasificación, reproducción en segundo plano y pausa, regresión RSS completa y mensajes/Reintentar en Medianoche y Rosa al 130 %. Variante aislada retirada; catálogo personal idéntico y Creep pausado en 163.894 ms, ajustes de pantalla restaurados.

**Solo falta actualizar la app personal y publicar cuando se autorice.** Firma debug distinta confirmada contra la APK extraída del móvil: recuperar la clave de firma anterior antes de actualizar. Nunca desinstalar para salvar esa diferencia. ADB ya está autorizado con la clave persistente predeterminada `%USERPROFILE%\.android\adbkey`: no pedir de nuevo el permiso ni confundirla con `debug.keystore`. Procedimiento actualizado en INSTALACION_ADB.md. SDK local en `tmp/build-tools/`, compilación con el JDK 17 disponible junto al repositorio; detalles en el historial.

## Temporizador de podcasts 1.14: instalada y publicada

**Entrega completada:** [1.14.0 estable](https://github.com/seoutopico/michi-musica-android/releases/tag/v1.14.0) publicada como latest, sin borrador ni prerelease, tras recibir autorización explícita de Aina para publicar la APK y sus cinco adjuntos. Los seis archivos remotos coinciden en nombre, tamaño y SHA-256 con los locales verificados. Código integrado en `main` mediante [PR #3](https://github.com/seoutopico/michi-musica-android/pull/3), commit `ba3ff3a5646aceb332e5ad1ed6d7ae91e10e66a6`. El Pixel conserva la edición debug final instalada para mantener sus datos; no desinstalar para sustituir su firma.

Aina pide el 7 de septiembre Fin del episodio, 15, 30 o 45 minutos, conservando la estética. [Temporizador de podcasts](TEMPORIZADOR_PODCASTS_1_14.md): botón de reloj en Ahora suena, hoja inferior completa, contador activo en el acento del tema. Servicio propietario del reloj y pausa nativa al final del elemento; no reiniciar desde la actividad. Compilación final correcta: 94 pruebas por variante, lint sin errores/16 advertencias previas. Batería nativa completa: límites de plazos con reloj inyectado, cancelación/cambio de plazo, seek/velocidad/pausa y servicio real antes de siguiente/repetición, también en segundo plano. Revisados Medianoche/Rosa al 130 %. Corregidos apertura parcial de la hoja y controles de podcast pausado en 0:00 al recrear con temporizador activo. **Debug final 1.14.0 instalada conservando siete archivos privados byte a byte**, última escucha en pausa intacta; variante aislada retirada y ajustes de pantalla restaurados. APK oficial firmada publicada; cierre completado. Límites de reloj acelerado/Doze en la ficha.

## YouTube y orden de programas 1.13: instalada y publicada

**Entrega completada:** [1.13.0 estable](https://github.com/seoutopico/michi-musica-android/releases/tag/v1.13.0) publicada como latest, sin borrador ni prerelease. [PR #2](https://github.com/seoutopico/michi-musica-android/pull/2) integrado en `main` (`14cf9d743581f0d717b3bdf705690654550cc56e`). Los seis adjuntos remotos coinciden en tamaño y SHA-256 con los locales. El Pixel conserva la edición debug final para mantener sus datos; no desinstalar para sustituir su firma.

Aina pide que Podcasts también siga canales de YouTube, incluido `@COASTTOCOASTAMOFFICIAL/videos`, y que Tus programas se ordene por el episodio más reciente. [Podcasts YouTube 1.13](PODCASTS_YOUTUBE_1_13.md) implementa resolución del canal, Atom público y descarga con el motor existente, sin cuentas/pagos. Diseño y ventana de 72 horas conservados. `test lint assembleDebug :app:assembleValidation assembleRelease --offline` correcto: 89 pruebas por variante, lint sin errores/16 advertencias previas. Prueba real de YouTube completada: seguimiento, duplicados, actualización, cancelación, reintento y MP3 reproducible de 60:45. Corregido el exceso de metadatos encontrado en la primera ejecución; la repetición y toda la regresión RSS pasaron. Vistas Medianoche/Rosa al 130 % revisadas. **1.13.0 debug instalada conservando datos**, siete archivos privados idénticos tras instalar. Canal solicitado añadido desde la app personal; ocho programas ordenados por publicación y Novedades limitada a 72 horas observados. Variante aislada retirada, escala/tiempo de apagado restaurados y última escucha conservada en pausa. APK oficial firmada publicada; cierre completado.

## Ampliación vigente: podcasts RSS 1.12.0

Aina autoriza seguir programas, novedades y descargas manuales **sin contenido de pago**, y exige conservar el diseño. Implementación en `podcasts/`, integrada en Biblioteca/Podcasts con Siguiendo · Novedades · Descargados. Leer [Podcasts RSS 1.12](PODCASTS_RSS_1_12.md) antes de continuar. No hay cuentas, pagos ni soporte de feeds privados. Actualización periódica configurable y avisos opcionales. Aina precisa después que una novedad tiene un máximo de 3 días desde su publicación: ventana móvil de 72 horas para Novedades, contadores y avisos; el catálogo completo permanece en Siguiendo.

El RSS real de Días Extraños contiene episodios exclusivos y otros audios recortados aunque anuncie duración completa: 209 entradas admitidas y 41 excluidas por el parser; una muestra pública de 9 minutos devuelve 126,354 segundos. No prometer descarga completa universal de iVoox. El guardado verifica duración y rechaza esos recortes. Sergio Parra: RSS devolvió 403, sin audio validado.

**1.12.0 instalada en Pixel 7 conservando datos.** Verificados seguimiento real de Días Extraños, descarga pública completa de NASA a través de SAF, rechazo nativo del recorte de iVoox, reproducción en segundo plano, posición tras reiniciar en pausa y vistas Medianoche/Rosa con texto al 130 %. Se corrigió la autocorrección del campo RSS. Días Extraños queda seguido; el programa y audio de NASA usados para validar se retiraron. Restauradas última escucha, apariencia, escala de texto y tiempo de apagado; los 112 archivos originales inventariados conservan ruta, tamaño y fecha. La ampliación final está publicada como [1.12.0](https://github.com/seoutopico/michi-musica-android/releases/tag/v1.12.0). MMA-039 está completado; los límites generales se distinguen en la ficha.

**Cierre nativo completado y debug final instalada conservando datos.** Regla de 72 horas, cancelación tardía y avisos comprobados. `scripts/validate_podcasts.ps1` completó toda la batería en Pixel desbloqueado: cancelación activa/en cola/durante commit, reintento, corte HTTP simulado, fallos SAF simulados, cierre del proceso y recuperación, notificación de una nueva entrada, apertura de Novedades y ausencia de duplicados. La variante aislada se retiró al terminar. En la app personal, Novedades muestra únicamente tres episodios del 4, 5 y 6 de septiembre; última escucha conservada. Preferencias, catálogo y podcasts seguidos idénticos inmediatamente después de instalar.

`test lint assembleDebug :app:assembleValidation assembleRelease --offline` correcto: 82 pruebas por variante, lint app sin errores/16 advertencias. APK oficial verificada con la firma de 1.11.1 en `dist/1.12.0/`; debug final en `dist/Michi-Musica-1.12.0-debug-arm64.apk`. Hashes y evidencia en el historial. Los fallos de red/proveedor de la batería son controlados; la frecuencia del trabajo sigue sujeta a Android/Doze. [Método y límites](VALIDACION_PODCASTS.md). **Entrega completada:** PR #1 integrado en `main` y [release estable 1.12.0](https://github.com/seoutopico/michi-musica-android/releases/tag/v1.12.0) publicada. Los seis adjuntos se verificaron por nombre, tamaño y SHA-256 remoto frente a los archivos locales. La edición debug final permanece instalada en el Pixel para conservar sus datos; no sustituirla por la firma oficial mediante desinstalación.

Capturas públicas de 1.12.0 añadidas al README a petición de Aina: `docs/screenshots/podcasts-following.png`, `podcasts-following-rose.png` y `podcasts-episodes-rose.png`. Son imágenes nativas seleccionadas de la validación; la guía de capturas explica cada estado. `podcasts.png` conserva la pantalla anterior y ya no representa la sección RSS en la galería principal.

## Qué leer y qué prevalece

Leer primero `AGENTS.md` en la raíz y esta guía. Después, la ficha de la pantalla que se vaya a tocar, [Historial de cambios](HISTORIAL_CAMBIOS.md) y [Backlog](BACKLOG.md). Las instrucciones posteriores de Aina prevalecen; registrar aquí los cambios de dirección que acepte.

La referencia visual aprobada es [apertura Medianoche](mockups/reinicio/01-apertura-medianoche.png). Es un concepto raster, no una captura de la aplicación. Los componentes de producción y las fichas 1.4–1.9 describen lo implementado. Una discrepancia entre imagen, código y documentación debe revisarse y explicarse antes de considerarla una decisión nueva.

`PROPUESTA_MOCKUPS_UX.md`, `ANALISIS_UX_DESDE_CERO.md`, `mockups/apertura/` y los prototipos debug `ui/proposal/` son históricos. Contienen recorridos sustituidos, como la tarjeta superior Continuar y alternativas de apertura. No reutilizarlos como especificación vigente.

## Método de trabajo acordado

Aina pide trabajar pantalla a pantalla. Antes de proponer un cambio, revisar la función real, el recorrido del usuario, las referencias relevantes y los estados de la pantalla. Explicar una propuesta concreta y su razón. Mantener la dirección ya aprobada entre pantallas y registrar cualquier revisión del criterio. Las instrucciones y aprobaciones existentes permiten continuar el trabajo autorizado; no pedirlas de nuevo para cada paso técnico.

La intención es una app cuidada, cómoda y musical, con el cuidado visual que Aina asocia a Apple. Las referencias de navegación consultadas —Apple Music, Spotify y guías de Apple— están enlazadas en la sección «Criterio de navegación y referencias» de la propuesta histórica. El uso nativo de Compose, sus controles y accesibilidad se referencia en las fichas actuales. Son referencias de diseño, no una certificación de conformidad ni una investigación con participantes: no se ha realizado esa investigación. Si se vuelve a comparar el comportamiento actual de esos productos, comprobar las fuentes de nuevo.

## Criterios que deben conservarse

- **Jerarquía:** música y acciones claras. Filas abiertas; separar con espacio, tipografía y divisores discretos. Reservar fondos y contornos para selección, controles o agrupaciones que los necesiten. Evitar convertir cada dato en una tarjeta redondeada.
- **Paleta:** Medianoche por defecto solo si no hay preferencia guardada; conservar Rosa si ya está elegida. En `MichiTheme.kt`: fondo Medianoche `#090A1B`, acento `#FF88AC`, texto principal `#F8F5FA`, secundario `#BEB0C2`. Usar los roles del tema, también para Rosa.
- **Tipografía y espacio:** títulos editoriales serif; textos y controles sans serif. Biblioteca, Buscar y Listas usan título de 36 sp; Letra usa 30 sp y el título de canción del reproductor 27 sp. Contenido alineado a 24 dp; superficies del mini reproductor/selección a 16 dp. Adaptar con insets, teclado, ancho y texto aumentado; no copiar coordenadas del Pixel como medidas de diseño.
- **Iconos:** sistema Material atribuido en `licenses/`, etiquetas cuando ayudan a entender la acción, objetivos táctiles mínimos de 48 dp y estados accesibles. Ningún botón decorativo sin función.
- **Mensajes:** información normal y contadores en segundo plano. Carga junto al proceso; error junto a la acción que falló y recuperación concreta. Permiso perdido → Elegir carpeta. No usar alertas permanentes para estados correctos.
- **Imágenes:** carátulas existentes en los archivos; marcador felino si faltan. Las portadas del mockup son ejemplos y no se asignan a canciones reales. La búsqueda de YouTube usa las miniaturas de sus resultados.
- **Continuidad:** Biblioteca · Buscar · Listas son los destinos principales. Mini reproductor común abajo en esas pantallas y Letra; Ahora suena usa controles completos y vuelve al origen al minimizar. No mover Play entre cabecera y pie según esté pausado o sonando.
- **Separación del menú:** petición posterior de Aina en 1.9: mantener una línea fina y aire antes de las pestañas, también sin mini reproductor y en Ahora suena. Se resuelve en `HomeNavigation`, compartido por todas las pantallas.
- **Apertura:** mostrar la última escucha disponible en pausa y con su posición; abrir no inicia música. Preparar una cola tampoco inventa una canción seleccionada. Respetar la reproducción que siga activa en el servicio.
- **Alcance:** Aina canceló la actualización/edición de metadatos. Leer etiquetas y carátulas existentes sigue permitido; no retomar su edición sin una nueva petición. Las letras son archivos asociados, no cambios del audio.

## Corrección 1.11.1: Niagara y apertura

La tarjeta de Niagara necesitaba visibilidad del servicio de escucha de notificaciones para que Media3 verificase su identidad. Conservar `<queries>` del manifiesto y el filtro de controladores de confianza; no resolverlo aceptando cualquier controlador. Play/Pausa/Anterior/Siguiente se probaron tocando Niagara.

`MusicFolderReader` usa `LibrarySnapshot` privado, versionado y atómico. `MainActivity` carga la caché en IO antes de la primera composición; luego comprueba cambios en la carpeta. No mostrar biblioteca vacía mientras se hidrata, ni borrar elementos de la cola hasta terminar una lectura válida. Releer fuerza etiquetas; borrado invalida su entrada. Mantener el diseño y las colas independientes. Consultar la última entrada del historial para compilación, instalación y publicación.

## Pantallas y aprobaciones

| Pantalla | Estado al cierre | Especificación y preview debug |
| --- | --- | --- |
| Biblioteca | Diseño aprobado; instalada y revisada, validación ampliada pendiente | [Portada 1.4](PORTADA_1_4.md), `LibraryHomePreviews.kt` |
| Buscar | Rediseñada en 1.21.0 sobre maqueta aprobada (D-018); sin ver en dispositivo. Vídeo integrado de 1.9 sin cambios | [Buscar 1.5](BUSCAR_1_5.md), [Vídeo 1.9](VIDEO_1_9.md), `SearchPreviews.kt` |
| Listas | Diseño aprobado; colección y apertura de lista revisadas | [Listas 1.6](LISTAS_1_6.md), `ListsPreviews.kt` |
| Ahora suena | Diseño aprobado; composición nativa revisada, batería de controles pendiente | [Player 1.7](PLAYER_1_7.md), `PlayerPreviews.kt` |
| Letra | Implementada en 1.8; pendiente de revisión nativa y aprobación de Aina | [Letras 1.8](LETRAS_1_8.md), `LyricsPreviews.kt` |
| Etiquetas, filtro, Parecidas, listas propias e IA | Pantallas aprobadas por Aina en artefacto el 20 de octubre; implementadas en 1.17.0; sin revisión en dispositivo | [Etiquetas 1.17](ETIQUETAS_1_17.md), `TagsPreviews.kt` |

Una aprobación visual no equivale a haber probado todos los estados. Los pendientes concretos están en MMA-023 a MMA-028 del backlog.

## Mapa de implementación

Rutas relativas a `app/src/main/java/com/ainalluna/michimusica/`:

| Responsabilidad | Archivos |
| --- | --- |
| Navegación, permisos, conexión al controlador y restauración | `MainActivity.kt` |
| Etiquetas: vocabulario, reglas, fuentes `michi://`, almacenamiento, chips y hojas | `tags/TagVocabulary.kt`, `tags/TagFilterRules.kt`, `tags/SimilarSongs.kt`, `tags/TagSource.kt`, `tags/TagsRepository.kt`, `tags/TagsStorage.kt`, `tags/TagChips.kt`, `tags/TagFilterSheet.kt`, `tags/TagEditorSheet.kt` |
| IA opcional: clave, cliente, sugerencias, lote, listas por petición, Ajustes | `tags/ApiKeyStore.kt`, `tags/OpenAiChat.kt`, `tags/TagSuggester.kt`, `tags/PlaylistSuggester.kt`, `tags/TagsAiController.kt`, `tags/TagsSettingsSheet.kt`, `tags/AiPlaylistSheet.kt` |
| Listas propias en Markdown: documento, carpeta `Michi Listas`, editor y Añadir a lista | `lists/PlaylistDocument.kt`, `lists/PlaylistStorage.kt`, `lists/PlaylistEditorSheet.kt` |
| Tema, Biblioteca, mini reproductor y pestañas comunes | `ui/MichiTheme.kt`, `ui/LibraryHome.kt` |
| Carátulas locales | `ui/SongArtwork.kt` |
| Colección de listas y reproductor completo | `ui/ListsHome.kt`, `ui/PlayerHome.kt` |
| Reproducción de fondo y avance manual | `playback/PlaybackService.kt`, `playback/NextTrack.kt` |
| Igualar el volumen (medida LUFS y ganancia) | `playback/Loudness.kt`, `playback/LoudnessAnalyzer.kt`; aplicación en `playback/PlaybackService.kt` |
| Clasificación local y posición por episodio | `library/AudioCatalog.kt`; guardado de fondo en `playback/PlaybackService.kt` |
| Lectura de biblioteca e importación Markdown | `library/MusicFolderReader.kt`, `library/MarkdownPlaylist.kt` |
| Buscar y sus operaciones | `youtube/SearchContent.kt`, `youtube/YouTubeDialog.kt`, servicios de `youtube/` |
| Vídeo integrado, identidad y pantalla completa | `youtube/YouTubeVideoPlayer.kt`, `youtube/YouTubeEmbed.kt`; orientación/tamaño en `AndroidManifest.xml` |
| Sesión de Letra, operaciones y vistas | `lyrics/LyricsDialog.kt`, `lyrics/LyricsState.kt`, `lyrics/LyricsHome.kt` |
| Consulta, almacenamiento y tiempos de letras | `lyrics/LyricsRepository.kt`, `lyrics/LyricsStorage.kt`, `lyrics/LrcParser.kt` |

Previews en `app/src/debug/java/com/ainalluna/michimusica/ui/`: abrir por nombre con Ctrl+Shift+N en Android Studio, variante debug, Split, Build & Refresh. Usan componentes reales con datos ficticios; no sustituyen la prueba de permisos, red, audio o archivos. Arquitectura ampliada en [ARQUITECTURA.md](ARQUITECTURA.md).

## Trabajo posterior: borrado y podcasts

Aina pide borrar canciones y plantea separar podcasts de YouTube de su música. Borrado implementado en 1.10.1 (código 19), instalado en Pixel y validado con archivos de prueba; Aina aprueba después la separación de podcasts, implementada en 1.11.0 (código 20). Música/Podcasts comparte Biblioteca y mantiene las colas separadas, con clasificación local y posición por episodio. Especificación y decisiones en [Borrado y podcasts](BORRADO_Y_PODCASTS.md). No borrar audios reales durante pruebas; usar archivos creados para la validación.

## Podcasts 1.11: reglas de continuidad

La sección consultada y la cola de reproducción son independientes. No reintroducir sincronización automática de `songs` hacia Media3 al navegar. La cola se crea al tocar un audio, Azar o Continuar; el servicio conserva su cola mientras se consultan otras secciones/listas. `AudioCatalog` usa URI como clave, sin mover audios ni modificar etiquetas. Las listas se resuelven antes de filtrar podcasts para no marcarlos falsamente como archivos ausentes. Posiciones periódicas y transiciones se guardan en el servicio; la actividad no es su único propietario. Leer `BORRADO_Y_PODCASTS.md` para los estados y límites de persistencia.

## Última entrega y punto exacto de reanudación (histórico: 1.11.0)

Este apartado describe la entrega 1.11.0 y se conserva como historia. El punto de reanudación vigente está siempre en las secciones fechadas del principio de esta guía (la más reciente primero) y en la entrada más nueva de `docs/HISTORIAL_CAMBIOS.md`.

**1.11.0, código 20, validación final:** depuración autorizada y Pixel desbloqueado. Comprobados clasificación reversible, colas independientes al navegar entre Música/Podcasts/Listas, posiciones distintas de dos episodios, Anterior/Siguiente, avance automático, finalizado y reinicio del proceso sin autoplay. Descargas reales a Música y Podcasts, última elección recordada y segunda copia sin sobrescribir la primera (SHA-256 idéntico). Corregida una transición detectada al borrar el episodio actual: el siguiente conserva su posición y queda en pausa. Comprobado tanto al borrar el primero como el último de una cola de dos episodios.

`test lint assembleDebug assembleRelease --offline` final: 51 pruebas por variante, lint sin errores (16 advertencias app/3 iconpack), firma oficial verificada. Debug final instalada conservando datos. APK oficial 1.11.0 y sumas actualizadas para [la release](https://github.com/seoutopico/michi-musica-android/releases/tag/v1.11.0). No volver a subir la APK preliminar cuyo hash empieza por `681a8d`.

Todos los audios creados/descargados para las pruebas se eliminaron mediante la app. Inventario original conservado (nombres, tamaños y fechas), catálogo sin referencias de prueba, carpeta/listas/apariencia y última escucha conservadas. El Pixel quedó en Música, con su podcast original pausado en 12:41; ajuste de pantalla restaurado a 0. Capturas reales revisadas: `docs/screenshots/library.png` y `podcasts.png`. No repetir estas pruebas por una indicación antigua de «Pixel bloqueado»: los pendientes ampliados vigentes están en MMA-035/037, y los límites de seguridad en `REVISION_SEGURIDAD.md`.

Actualización de borrado: **1.10.1**, [release](https://github.com/seoutopico/michi-musica-android/releases/tag/v1.10.1). 43 pruebas por variante, lint sin errores y firma release verificada. El Pixel conserva la firma debug para mantener sus datos. Esta entrega queda sucedida por Podcasts 1.11.0; consultar la entrada más reciente del historial para validación y publicación.

**1.10.0, código 18**, publicada: [repositorio público](https://github.com/seoutopico/michi-musica-android) y [APK firmadas de la release](https://github.com/seoutopico/michi-musica-android/releases/tag/v1.10.0), nuevo icono adaptativo y módulo `iconpack` para Niagara. Aina autoriza crear el repositorio público, distribuir la APK, explicar el uso de IA y facilitar contribuciones. Leer README, CONTRIBUTING, PRIVACY, SECURITY y THIRD_PARTY antes de publicar o cambiar servicios externos. CI aún no está activado: plantilla y explicación en `docs/ci/`; no hay una ejecución remota aprobada. Los informes privados de vulnerabilidades de GitHub sí están habilitados.

La 1.9.1 corrigió el vídeo que se oía sin verse: el iframe tenía altura cero. `YouTubeEmbed.kt` fija dimensiones numéricas del viewport y responde a cambios de tamaño. Instalada 1.9.1 y confirmada imagen dentro de Buscar. Pantalla completa y regreso se observaron durante el diagnóstico con la corrección aplicada en vivo; no equivalen a una regresión completa sobre la APK final. Ver MMA-029.

La 1.10 incorpora lectura acotada de letras/listas, descargas que conservan archivos existentes y usan temporales independientes, controladores de sesión de confianza, copias de app desactivadas y HTTP explícitamente deshabilitado. [Revisión de seguridad](REVISION_SEGURIDAD.md) describe alcance y límites. Se conserva la actualización NIGHTLY solicitada; falta fortalecer su verificación criptográfica.

La firma oficial vive fuera del repositorio y se selecciona con `MICHI_SIGNING_PROPERTIES`. Nunca copiar claves o contraseñas a GitHub. La instalación de desarrollo y la release oficial tienen firmas diferentes: no desinstalar para migrar sin tener en cuenta preferencias y permisos. Se ha instalado debug 1.10 encima de la edición anterior, conservando sus datos; el paquete de iconos se instala con firma de publicación.

Capturas públicas en `docs/screenshots/`: Aina pide expresamente usar su biblioteca y carátulas reales. Se revisan las capturas seleccionadas antes de publicarlas; no subir rutas ni notificaciones personales. Letra conserva texto ficticio mediante `ShowcaseActivity`, exclusiva de debug. No publicar indiscriminadamente las evidencias de `tmp/device-review/`.

Continuar así:

1. Consultar el historial para la última APK, pruebas e instalación confirmadas. Comprobar ADB antes de actuar; «listo» no sustituye la autorización técnica. [Guía ADB](INSTALACION_ADB.md).
2. Completar Buscar → Ver vídeo → controles → pantalla completa → Atrás en la compilación final. Revisar posición al volver, pausa por pestaña/segundo plano y exclusión con música local. No hace falta descargar para probar vídeo.
3. Revisar Siguiente en mini y completo con Azar, incluida una ronda corta. `NextTrack.kt` recorre la permutación actual sin repetir dentro de la ronda y conserva pausa/reproducción; al agotarla vuelve al inicio. No implica una nueva mezcla ni repetición automática al final del audio.
4. Revisar Letra vacía y guardada, seguimiento, arrastre, Seguir canción y salto por verso. Probar escritura y quitar con archivos de prueba; conservar las letras del usuario.
5. Ampliar controles del sistema, bloqueo/Bluetooth, TalkBack, texto grande y fallos de red/permisos/escritura. No prometer descargas persistentes al destruir la actividad.
6. Registrar resultados efectivos en historial/backlog. Las capturas de demostración no prueban red, audio ni permisos; no cerrar pendientes por haber compilado.

## Compilar y entregar sin perder el contexto

API 36, mínimo 26, ARM64; Java/Kotlin generan bytecode 17. Entorno probado de Gradle: **JDK 21**; JBR 25 falló al iniciar Gradle. Elegir JDK 21 en Android Studio. En este equipo se ha usado este comando portable; en otro, seleccionar su instalación equivalente:

```powershell
$env:JAVA_HOME = Join-Path $env:USERPROFILE '.jdks/jbr-21.0.11'
.\gradlew.bat test lint assembleDebug --offline
```

`--offline` requiere dependencias ya descargadas; una máquina nueva necesita resolverlas primero, incluidos Robolectric 4.17 y su imagen `android-all` de la API 36 (solo `testDebugUnitTest`, MMA-050), así que la primera compilación allí debe ir con red. No cambiar SDK/dependencias para solucionar una selección incorrecta de JDK. La APK se genera en `app/build/outputs/apk/debug/app-debug.apk`. Antes de cada nueva entrega ejecutar las tres tareas, anotar versión, pruebas, lint e instalación y actualizar pendientes.

Finales de línea: el índice de Git está en LF y `core.autocrlf=true` convierte a CRLF al extraer en Windows, así que en disco conviven archivos `.kt` y `.md` en CRLF, en LF y mixtos; un parche por texto exacto falla si se prepara con una copia leída antes de la última edición. Existe `.editorconfig` en la raíz (UTF-8, LF, salto de línea final) para los archivos nuevos. No renormalizar archivos existentes ni tocar `.gitattributes`; cambiar a `git config core.autocrlf input` solo si Aina lo aprueba.

Los artefactos de `app/build/` no forman parte de una copia de fuentes habitual. Las capturas de `tmp/device-review/` son evidencias locales temporales y pueden no viajar al compartir el proyecto. Las verificaciones duraderas deben quedar descritas en el historial; si se comparten capturas, revisar que no expongan contenido personal.

No guardar rutas de perfil, claves ADB ni secretos en el repositorio. Resolver rutas locales con variables de entorno. La guía ADB no debe incluir identificadores del dispositivo. Si hay que abrir una URL en Windows para Aina, usar Chrome explícitamente.

## Entrega a otra persona o IA

El repositorio es la fuente de continuidad; no hace falta recuperar este chat. Las aprobaciones, limitaciones y pendientes están descritos aquí y en las fichas enlazadas. La documentación orienta y permite revisar el cumplimiento; no garantiza por sí sola que otra herramienta siga las instrucciones.

1. Abrir la raíz del proyecto, leer `AGENTS.md`, esta guía y la ficha de la pantalla afectada. Comprobar `git status` antes de editar y conservar trabajo existente.
2. Identificar el problema concreto y los estados que cambia. Reutilizar `MichiTheme`, filas, mini reproductor y navegación existentes. Conservar paleta, tipografía, márgenes, jerarquía de mensajes y posición de controles documentados. Si la petición ya autoriza un cambio, aplicarlo sin pedir otra vez la misma aprobación.
3. Implementar dentro de ese alcance y comparar el resultado con la especificación vigente y una captura anterior pertinente. Una nueva función debe mantener los recorridos de las demás pantallas. Los mockups antiguos descartados no son alternativas disponibles.
4. Ejecutar las comprobaciones requeridas y anotar su resultado real. Distinguir diseño aprobado, prueba unitaria, preview, prueba en dispositivo, APK instalada y release publicada. Si Android impide una prueba, dejarla pendiente y describir el bloqueo concreto.
5. Actualizar historial, backlog y esta guía cuando cambie el punto de reanudación. Guardar y subir el trabajo autorizado a Git. Conservar fuera del repositorio claves, preferencias del teléfono y audios de prueba privados; un clon puede compilar debug sin la firma oficial ni acceso al Pixel.

Texto para iniciar otra sesión:

> Continúa Michi Música desde este repositorio. Lee AGENTS.md, docs/CONTINUIDAD.md y la ficha de la pantalla que vayas a modificar. Conserva los diseños y recorridos aprobados y los cambios existentes; no recuperes propuestas descartadas. Retoma la sección fechada más reciente del principio de docs/CONTINUIDAD.md y la última entrada de docs/HISTORIAL_CAMBIOS.md, verifica el estado real y registra pruebas y pendientes sin darlos por completados por inferencia.

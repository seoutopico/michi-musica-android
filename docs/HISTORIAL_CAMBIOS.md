# Historial de cambios

## 2026-12-29 — 1.23.0: igualar el volumen entre audios, como Spotify (B-041, D-020)

Aina preguntó si se podía medir la calidad de las canciones bajadas. La medición de sus 137 audios de música (con FFmpeg, en el PC) enseñó que el defecto que más se oye es el volumen: de -5,3 a -29,2 LUFS, unas cinco veces de diferencia al oído entre dos canciones. Preguntada, respondió «igual como en Spotify».

- **Antes (1.22.0):** cada audio sonaba al volumen con el que se grabó.
- **Ahora todos suenan a -14 LUFS**, el nivel de Spotify y YouTube. Un audio fuerte se baja con el volumen del reproductor; uno flojo se sube con el efecto `LoudnessEnhancer` de Android, como mucho 15 dB y nunca más que el margen que deja su pico. Vale para música y pódcast. Los archivos de música no se modifican.
- **Medición en el móvil** (`playback/Loudness.kt`, `playback/LoudnessAnalyzer.kt`): norma ITU-R BS.1770 con puertas, sobre el audio decodificado por Android. En audios de más de diez minutos se miden los diez primeros. Se hace una vez por audio, en segundo plano y de uno en uno; lo que suena y lo siguiente pasan delante. La medida se guarda en las preferencias `audio_loudness` y se repite si cambia el tamaño del archivo.
- **La primera vez** un audio puede empezar sin medida: suena a su volumen y, cuando la medida llega (unos segundos), el cambio se hace suave en medio segundo. Al cargar la biblioteca se miden todos los audios pendientes.
- **Ajustes › «Igualar el volumen»**: interruptor activado de fábrica. Apagado, todo suena como en 1.22.0.
- **Si el móvil no ofrece el efecto para subir**, los audios flojos se quedan a su volumen y los fuertes se siguen bajando.

**Verificación:** `gradlew test lint assembleDebug --offline` correcto con JDK 21: 617 resultados de pruebas sin fallos y lint sin errores. Pruebas nuevas en `LoudnessTest.kt`: el tono de referencia de 997 Hz marca 0 LUFS a 44,1 y 48 kHz, el mono se mide como suena, el silencio no cuenta y la ganancia respeta el pico. **Instalada en el OPPO (1.23.0, 48) con `adb install -r` y con permiso de Aina; sin escuchar en el móvil:** el teléfono se desconectó del PC justo después de instalar, así que no se pudo ver la medición ni el interruptor de Ajustes. Aina pidió cerrar la tarea. Falta comprobar que `LoudnessEnhancer` sube los audios flojos sin efectos raros en ColorOS, que el cambio entre canciones no se nota y cuánto tarda la medición inicial de la biblioteca. Tampoco se ha comparado en el móvil la medida de Michi con la de FFmpeg.

**Canciones sustituidas (B-044), fuera de la app:** 9 canciones con mala calidad de origen se cambiaron en la carpeta del móvil por una versión mejor de YouTube, con el mismo nombre de archivo, datos y carátula. Las dos copias de «Las chicas son guerreras» no tienen versión mejor. Copia de los archivos antiguos en la carpeta Música del PC.

## 2026-12-29 — 1.22.0: borrar deslizando la fila, con «Deshacer» y sin aviso (B-039, D-019)

Aina pidió rediseñar cómo se borra una canción o un pódcast «de forma sencilla» y ver cómo lo hacen las mejores apps. Vio la maqueta `docs/mockups/borrar/propuesta-borrar-2026-12-29.html` y respondió «hazlo»; se aplica lo recomendado en las tres decisiones.

- **Antes (1.21.0):** una canción eran 3 pasos (⋮, «Borrar canción», aviso con tres líneas de texto) y un episodio desde Podcasts eran 4 (ficha, «Borrar descarga» con icono de cerrar, aviso).
- **Deslizar la fila a la izquierda borra** (`ui/SwipeToDelete.kt`): en Canciones, en Descargados y en los episodios descargados de Podcasts («Para escuchar» y página de programa). Aparece un fondo rojo con «Borrar» y la papelera; al cruzar un tercio del ancho la papelera crece y el móvil vibra; soltar antes cancela. Las filas sin descarga no se deslizan. Con TalkBack la fila ofrece la acción «Borrar canción» o «Borrar descarga».
- **Sin aviso de confirmación** en ningún camino: el menú ⋮ de la fila, la ficha del episodio y el menú de Ahora suena borran al momento. Se retira `ui/SongDeletionDialog.kt`.
- **Barra con «Deshacer» durante 7 segundos** («Canción borrada», «Descarga borrada», «3 descargas borradas»), con una línea que se acorta. La pista se esconde al momento y se saca de la cola; si era la que sonaba, se pausa, como antes. «Deshacer» la devuelve a su puesto en la lista y en la cola; un episodio conserva su posición. El archivo se borra de verdad cuando la barra se cierra, al borrar otra cosa o al salir de Michi (`ON_STOP`). Después no se puede recuperar: Android no ofrece papelera para la carpeta elegida. Con ayudas de accesibilidad activas el plazo se alarga según lo que recomienda Android.
- **Si Android no deja borrar:** la fila vuelve a su sitio y la barra, en rojo, dice el motivo y ofrece «Reintentar». Si el archivo ya no existía, se da por borrado.
- **«Borrar escuchados · N»** en la cabecera de Descargados: borra de una vez los episodios que llegaron al final o están marcados como escuchados en su programa, con el mismo «Deshacer». Con texto por encima del 115 % baja a su propia línea. La fila de Descargados enseña ahora «Escuchado» también para los marcados a mano.
- **Palabras:** el menú de un episodio dice «Borrar descarga» (antes «Borrar episodio»), igual que la ficha, que cambia el icono de cerrar por la papelera Material (`ic_home_delete`).
- **Sin cambios:** «Dejar de seguir» conserva su aviso; el borrado de listas y la regla de no borrar nada automáticamente (D-014) siguen igual. «Borrar» sigue siendo la última opción de cada menú.
- **Código:** `library/PendingDeletion.kt` (estado y reglas puras), `requestDeletion` / `undoDeletion` / `commitDeletion` en `MainActivity.kt`, `MichiSnackbar`, `listenedDownloadUris` en `podcasts/PodcastEpisodeState.kt`, `inversePrimary` en los dos temas para el color de «Deshacer». Mientras un borrado espera, las relecturas de la carpeta no vuelven a enseñar esas pistas.
- **Verificación:** `gradlew test lint assembleDebug --offline` con JDK 21 correcto: 208 pruebas en debug y 194 en release y validation, cero fallos; lint sin errores (22 advertencias). `PendingDeletionTest` nuevo (7 casos). Vistas en imágenes generadas con Robolectric (A-007) y una prueba temporal ya retirada: fila a medio deslizar y pasada del tercio, barra con «Deshacer», barra de error, y Descargados con «Borrar escuchados» en Medianoche al 100 % y Rosa al 130 %. En esa revisión se corrigieron el título «Descargados» partido al 130 % y el color de «Deshacer».
- **Instalación:** debug 1.22.0 (47) instalada en el OPPO con `adb install -r`, con permiso de Aina y conservando los datos; Android confirma la versión. No se abrió ni se manejó la app por ADB.
- **Sin comprobar:** nada en el dispositivo. Faltan, con audios creados para la prueba: deslizar y deshacer una canción y un episodio, dejar que pase el plazo y ver que el archivo desaparece de la carpeta, borrar lo que suena, salir de la app con la barra a la vista, «Borrar escuchados», TalkBack y el choque con el gesto «Atrás» del borde derecho.

## 2026-12-29 — 1.21.0: Buscar con el campo fijo arriba, filas compactas y búsquedas recientes (B-037, D-018)

Aina avisó de que Buscar tenía demasiado texto y no dejaba ver los resultados. Vio la maqueta `docs/mockups/buscar/propuesta-buscar-2026-12-29.html` y respondió «hazlo»; se aplica lo recomendado en las tres decisiones.

- **Medido antes, en el OPPO (1.20.1):** 370 dp de marca, título, campo, botón y rótulo «Resultados» antes del primer resultado; un solo resultado a la vista; filas de 150 dp, 200 dp con una descarga.
- **Barra fija:** gato y campo «Buscar en YouTube» fuera de la lista (`SearchField` en `youtube/SearchContent.kt`). Se van el título «Buscar», la palabra «michi», el botón «Buscar en YouTube» y el rótulo «Resultados · consulta · N vídeos». Se busca con la tecla del teclado. El gato lleva arriba y se retira con texto por encima del 115 %. El logo de YouTube va dentro del campo vacío.
- **Filas de 72 dp:** miniatura 16:9 con la duración encima, título de dos líneas, canal y un único botón redondo, el de Podcasts (`EpisodeActionButton`, ahora `internal`). Tocar la fila abre el vídeo; el botón guarda el MP3, enseña el avance en un aro con el porcentaje y pasa a Reproducir. El estado («Guardando · 42 %», «Viendo ahora», «En tu biblioteca») ocupa la línea del canal; solo un error añade una línea.
- **Búsquedas recientes:** al entrar, las ocho últimas (`youtube/RecentSearches.kt`, preferencias privadas `search_recents`, nunca salen del móvil). Tocar una la repite; cada una se quita con ✕ y «Borrar» las quita todas. Mientras se escribe, se filtran por el texto. Sin recientes: el gato y una frase. Sustituye al párrafo «Dale imagen a tu música».
- **Mensajes:** el aviso de fallo al guardar ya no nombra el botón «Guardar MP3». Si se pulsa Buscar en el teclado mientras se guarda un audio aparece «Se está guardando un audio. Podrás buscar cuando termine.»; el bloqueo en sí no cambia (B-038, propuesto).
- **Sin cambios:** vídeo integrado y pantalla completa, diálogo «Guardar en Música o Podcasts», Reproducir desde la descarga (D-009), motor de búsqueda y descarga.
- **Verificación:** `gradlew test lint assembleDebug --offline` correcto con JDK 21; 201 casos en debug sin fallos, lint sin errores. Pruebas nuevas `RecentSearchesTest` y `DownloadActionTest.searchRecents`; `DownloadActionTest.search*` adaptada al botón único y a tocar la fila. **Visto en imágenes generadas con Robolectric** (composición real, 360×640 dp; método en A-007): resultados con los cuatro estados de fila y recientes en Medianoche al 100 %, primera vez en Rosa, resultados en Rosa al 130 %. Unos 6,5 resultados por pantalla sin mini reproductor.
- **Sin comprobar:** nada en el dispositivo. La 1.21.0 (46) **no está instalada**: al terminar había otra app en primer plano en el OPPO y no se instaló, según «Sesiones en paralelo». Faltan miniaturas reales, teclado, vídeo abierto bajo el campo, guardar y reproducir de verdad, persistencia de las recientes tras cerrar la app y TalkBack.
- **Instalación posterior, el mismo día:** Aina autorizó instalar. `adb install -r` devolvió Success y Android confirma 1.21.0 (46). No se abrió Michi ni se tocó la pantalla: seguía otra app en primer plano. Lo anterior sigue sin ver en el dispositivo.

## 2026-12-29 — 1.20.1: cabecera fija, volver arriba y agarre rápido (B-036, D-017)

Aina vio la maqueta y respondió «hazlo»; se aplica lo recomendado en las tres decisiones.

- **Barra fija de una línea (52 dp):** gato, Música / Podcasts, Buscar y Ajustes salen de la lista y ya no se marchan al desplazar (`HomeTopBar` en `ui/LibraryHome.kt`). Desaparece la palabra «michi». Una línea fina separa la barra cuando la lista está desplazada. Con texto por encima del 115 % el gato se retira para dejar sitio.
- **Volver arriba:** tocar el gato, la sección ya elegida o «Biblioteca» en la barra inferior (`libraryTop` en `MainActivity.kt`). Buscar también sube, porque el campo está al principio.
- **Agarre de desplazamiento rápido:** en Música con 30 canciones o más aparece al desplazar y se arrastra; enseña la inicial solo cuando la lista es la biblioteca entera (`FastScroller`, `fastScrollFraction`, `fastScrollTarget`).
- **Página de programa:** «Podcasts» y el menú ⋮ pasan a una barra fija (`PodcastShowBar` en `podcasts/PodcastHome.kt`); el nombre del programa aparece en ella cuando su portada sale de la vista y tocarlo lleva arriba.
- **Verificación:** `gradlew test lint assembleDebug --offline` correcto con JDK 21; 196 casos en debug sin fallos, lint sin errores. Pruebas nuevas `FastScrollTest`. Instalada con `adb install -r` en el OPPO (1.20.1, 45). **Visto en capturas del OPPO, Medianoche al 100 %:** barra fija al desplazar en Música y Podcasts, vuelta arriba con el gato y con «Biblioteca», agarre con la inicial al arrastrar, y nombre del programa en la barra con vuelta arriba al tocarlo. **Sin comprobar:** Rosa, texto al 130 %, vuelta arriba tocando la sección elegida, lista de reproducción como origen (agarre sin letra), TalkBack y la vista Descargados.
- **Incidencia:** la segunda instalación abrió Michi por ADB cuando en el móvil había otra app en primer plano; la comprobación de foco se hizo en la misma orden y no la detuvo. No se tocó nada más.
- **Observado y no tocado:** en la página de Folio la fila de filtros sigue cortándose por la derecha (pendiente ya anotado en 1.20.0) y aparecía «No hay conexión con el podcast». Al volver de Ahora suena la lista empieza arriba, como antes de este cambio.

## 2026-12-29 — Investigación y propuesta: cabecera fija y volver arriba (B-036)

- Aina avisa de que en la 1.20.0 la cabecera se va al desplazar y no puede volver arriba de golpe, ni en Música ni en Podcasts. Sin cambios de código ni de versión.
- Causa observada en el código: marca, Buscar, Ajustes y las pestañas Música / Podcasts son elementos de la `LazyColumn` de `ui/LibraryHome.kt`; «Podcasts» y el menú ⋮ de la página de programa, de `podcasts/PodcastHome.kt`. Ningún control lleva al principio de la lista.
- Referencias consultadas: guías de Apple (el título grande se encoge dentro de la barra, que permanece), Material (volver a tocar el destino activo lleva arriba), Spotify (cabecera de Tu biblioteca fija) y Nielsen Norman (cabeceras que se esconden y botón «arriba»). Enlaces en la maqueta. Sin comprobar en fuente oficial: índice A–Z de Apple Music y toque en la barra de estado de iOS.
- Propuesta en `docs/mockups/cabecera/propuesta-cabecera-2026-12-29.html`, con móviles que se desplazan: A, barra fija de 52 dp en una línea (recomendada); B, barra que se esconde al bajar; agarre de desplazamiento rápido con letra; barra fija en la página de programa con su nombre al bajar. Comprobado: la maqueta se renderiza en Chrome. Pendiente de tres decisiones de Aina; nada está implementado.

## 2026-12-28 — 1.20.0: Podcasts con «Para escuchar» y «Novedades», cabecera compacta y reproductor de pódcast (B-033, B-034, D-014, D-015, D-016)

Aina instaló la 1.19.0 y avisó de que no era lo acordado: solo cambiaba la fila y la cabecera seguía ocupando la pantalla. Se entrega el resto de una vez.

- **Cabecera común (D-015):** sin el título «Biblioteca»; Buscar es un icono junto a Ajustes y abre el campo; pestañas más bajas; «Canciones · 127 · Azar» en una línea; carátulas de 56 dp; mini reproductor y barra inferior algo más bajos.
- **Etiquetas fuera de la vista (D-016):** `TAGS_VISIBLE = false` en `ui/LibraryHome.kt` esconde la fila de chips, las sugerencias de etiqueta, y «Etiquetas» y «Parecidas» de los menús, también en Podcasts. Datos y código intactos; «Etiquetas e IA…» sigue en Ajustes.
- **Portada de Podcasts (D-014):** portadas de 56 dp sin rótulo, y dos apartados: «Para escuchar» (descargados sin escuchar, el empezado primero) y «Novedades» (recientes sin descargar). Sin fila de filtros. «Descargados» pasa al menú ⋮ con vuelta «Podcasts». Los filtros siguen dentro de cada programa.
- **Cola:** al reproducir un episodio suena después lo que queda de «Para escuchar» (`listenQueue`, `podcastQueueIds`).
- **Ahora suena con pódcast:** Velocidad (1× · 1,2× · 1,5× · 2×, solo pódcast; la música vuelve a 1×) · Notas (descripción) · Dormir, y la línea «Después» con el siguiente.
- **Verificación:** `gradlew test lint assembleDebug` correcto (541 casos). `PlayerLayoutTest` adaptada a la fila nueva. Instalada con `adb install -r` en el OPPO sin abrirla. **Sin comprobar en el dispositivo:** aspecto real, texto al 130 %, velocidad al cambiar entre pódcast y música, y cola al terminar un episodio.
- **Pendiente:** la fila de filtros de la página de programa aún puede cortarse (misma norma de D-016); barra inferior y Listas esperan la decisión 7 (B-035).

## 2026-12-28 — 1.19.0: fila de episodio con botón único, ficha y escuchado automático (B-033 paso 1, D-014)

- **Fila:** una sola línea por episodio. Tocar la fila abre la ficha; el botón redondo de la derecha hace lo que toca: Descargar, Cancelar (con aro de progreso), Reproducir, Pausar o Volver a escuchar. La línea de datos enseña «quedan 43 min» y una barra si el episodio está empezado. Reglas puras en `podcasts/PodcastEpisodeState.kt`.
- **Ficha:** hoja inferior en lugar del diálogo. Acción principal arriba, Marcar escuchado / no escuchado, Ver programa, Borrar descarga (usa la confirmación existente) y descripción.
- **Escuchado automático:** `PlaybackService` marca el episodio al llegar al final o al pasar solo al siguiente (`finishedEpisode`).
- **Verificación:** `gradlew test lint assembleDebug` correcto con JDK 21 (con red: la caché offline estaba incompleta). Pruebas nuevas `PodcastEpisodeStateTest`; `DownloadActionTest` adaptada al botón por descripción. **Sin instalar ni comprobar en el OPPO:** el móvil estaba en uso por otra app. Falta ver en el dispositivo la fila, la hoja con texto al 130 % y el marcado al terminar un episodio real.
- **Instalación:** el 28 de diciembre, con el permiso de Aina, `adb install -r` en el OPPO (CPH2791): pasa de 1.18.5 (42) a 1.19.0 (43) con los datos conservados. No se abrió la app ni se manejó el móvil; la comprobación visual sigue pendiente.
- **Pendiente de B-033:** paso 2 (apartados y cola) y paso 3 (velocidad, notas, «Después»).
- **Listas y etiquetas (B-035, D-016):** investigación de listas en otras apps añadida a la propuesta. Aina decide quitar las etiquetas de la vista; sin código todavía, a la espera de la decisión 7.

## 2026-12-28 — Investigación y propuesta para hacer usable Podcasts (B-032, B-033)

- Aina pide revisar la app, estudiar cómo resuelven los pódcast las mejores apps y recibir una propuesta, porque la sección «no es nada usable». Sin cambios de código ni de versión.
- Observado en el código y en las capturas del OPPO de octubre (no se manejó el móvil; estaba en uso): al abrir Podcasts solo asoma medio episodio; la fila mide unos 155 dp; la lista no enseña la posición guardada; terminar un episodio no lo añade a `listened` (solo `PodcastController.listened` desde el diálogo); la cola de un pódcast son todos los audios de pódcast en orden alfabético de título (`MusicFolderReader` ordena por título); «Descargados» usa las filas de Biblioteca; con un pódcast siguen Azar, Repetir y Letra y no hay velocidad.
- Comparación con Pocket Casts, Apple Podcasts, Overcast, Castro, AntennaPod, Spotify, YouTube Music y Snipd, con fuentes en la maqueta. Lo que no se pudo comprobar en una fuente está marcado como tal.
- Propuesta B-033 en `docs/mockups/podcasts/propuesta-podcasts-2026-12-28.html`: apartados Para escuchar y Novedades, fila con botón único, ficha de episodio, escuchado automático, cola y reproductor de pódcast. Pendiente de cinco decisiones de Aina. Sin comprobar: nada de la propuesta está implementado ni probado.
- Aina añade que la cabecera también se come la pantalla en Música (B-034). Medido en su captura del 22 de octubre: 56 % cabecera, 28 % pie, 17 % lista, una canción visible de 127. Se añade a la maqueta el apartado «Lo mismo pasa en Música» y la decisión 6. Afecta al diseño aprobado de Portada 1.4; sin cambios de código. Después dice que no usa las listas ni las etiquetas (B-035): se añade a la maqueta la opción de ocultarlas y dar la pestaña a Podcasts, y la decisión 7. Afecta a la navegación aprobada; sin cambios de código.

## 2026-11-06 — 1.18.5: Atrás 5 · Reproducir · Adelante 5 en los pódcast (B-029, D-013)

- Aina elige la opción A de la maqueta. `ui/PlayerHome.kt`: con un pódcast, Anterior y Siguiente se sustituyen por Atrás 5 segundos y Adelante 5 segundos (iconos nuevos `ic_player_replay_5` e `ic_player_forward_5`, Material rellenos, Apache 2.0, 38 dp en botones de 56 dp como los demás); llaman a `onSeek(skipSeekPosition(posición, duración, ±PODCAST_SKIP_MS))`, que no baja de 0 ni pasa del final. Desaparecen el botón «+5 s» de texto y `forwardSeekPosition`. Con música la fila es la de siempre.
- `PlayerSeekTest.kt`: pruebas del salto en ambos sentidos, topes y duración desconocida. 182 pruebas unitarias sin fallos, lint sin errores, APK debug 1.18.5 (42) compilada con el trabajo a medias de otra sesión (D-001).
- Instalada en el OPPO con `adb install -r` conservando datos (`versionName=1.18.5`). El móvil se bloqueó justo después de instalar; Aina lo comprobó en pantalla el 9 de noviembre («ya lo veo») y dio el visto bueno para confirmar en git.

## 2026-11-06 — Propuesta visual para el botón de avanzar (B-029)

- Aina rechaza la estética del «+5 s» de 1.18.4 y pregunta cómo lo resuelven otros reproductores. Referencia: Apple Podcasts (15/30), Spotify (15/15), Pocket Casts y Google Podcasts (10/30) usan una flecha circular con el número dentro, a los lados de Reproducir; Material ofrece ese icono (`forward_5`, `replay_5`, también 10 y 30) en la misma variante rellena que los iconos de Michi.
- Maqueta en `docs/mockups/podcasts/propuesta-avanzar-2026-11-06.html` con las referencias redibujadas y tres filas para Michi (A sin Anterior/Siguiente, B con cinco controles, C solo adelante). Sin cambios de código; se implementa cuando Aina elija.

## 2026-11-06 — 1.18.4: botón «+5 s» en Ahora suena para los pódcast (B-028, D-012)

- Aina responde a la propuesta de quitar la publicidad con IA: «no compliquemos, pone un avanzar +05 y listo, ya le iré dando». B-026 y B-027 quedan descartadas y se registra D-012.
- `ui/PlayerHome.kt`: cuando suena un pódcast, la fila de controles añade a la derecha de Siguiente un botón redondo «+5 s» (56 dp, contorno, etiqueta accesible «Avanzar 5 segundos») que llama a `onSeek` con `forwardSeekPosition(posición, duración)`: avanza `FORWARD_STEP_MS` (5 000 ms), nunca pasa del final ni retrocede, y sin duración conocida avanza igualmente. Con música la fila no cambia. Nada más se toca: ni archivos, ni servicio, ni detección.
- `PlayerSeekTest.kt`: dos pruebas nuevas para el salto (avance normal, tope al final, duración desconocida, posición negativa y paso negativo).
- Versión 1.18.4 (41). `gradlew testDebugUnitTest lint assembleDebug --offline` con el JDK `.jdks/jbr-21.0.11`: 182 pruebas unitarias sin fallos, lint sin errores (17 avisos previos), APK debug en `app/build/outputs/apk/debug/app-debug.apk`. La compilación incluye el trabajo a medias de otra sesión en `MainActivity.kt`, `podcasts/` y `youtube/` (instantánea, D-001).
- Instalada en el OPPO con `adb install -r` conservando datos (el móvil estaba en el launcher). Comprobado en pantalla en Medianoche al 100 %: con el pódcast de Terrores Nocturnos en pausa, Ahora suena muestra Anterior · Reproducir · Siguiente · «+5 s»; dos pulsaciones llevan de 36:05 a 36:15 y el restante baja de −14:36 a −14:26. Sin comprobar: Rosa, 130 %, el tope al final del episodio y el comportamiento en reproducción (la lógica está cubierta por `PlayerSeekTest`). El episodio quedó en pausa en 36:15.

## 2026-11-06 — Diagnóstico de la publicidad en los pódcast descargados (B-025) y propuesta para saltarla (B-026, B-027)

- Aina avisa de que los pódcast descargados traen publicidad, sobre todo los añadidos por nombre (Apple). Revisada la cadena completa de descarga (`PodcastDownloadService.kt`, `IvooxPodcastAudio.kt`, `YouTubePodcastAudio.kt`, `PodcastNetwork.kt`, `PodcastFeed.kt`): Michi baja el enclosure del RSS tal cual (iVoox: la descarga pública `listen_md`; YouTube: yt-dlp a MP3) y no añade ni quita nada. Apple solo aporta la dirección del RSS.
- Comprobación real desde el PC, con la misma cabecera `User-Agent` que la app y dos descargas seguidas de cada episodio. Criminopatía 166 (RSS de Apple, servido por `dcs-spotify.megaphone.fm`): 47:13 de archivo con tres bloques de cuñas (Miu Miu, Yoigo, Cupra, YSL) en 0:00–1:13, 18:36–19:21 (corta a la presentadora a media frase) y 45:17–47:13; 3 min 52 s en total. Entiende tu mente 452 (Acast, `stitcher2.acast.com`): 1462 s frente a 23:01 del RSS, cabecera MP3 rota al inicio y un anuncio de Amazon Music leído por los presentadores en 0:52–1:18. Estirando el chicle (Omny/Triton) y La Ruina (Megaphone): 21 s y 70 s más que el RSS. En todos los casos las dos descargas fueron idénticas en bytes (el servidor cachea la misma versión por IP), así que la igualdad de bytes no sirve para descartar la inserción.
- Programas que bajan limpios: Días Extraños «Kratom» (la descarga pública de iVoox devuelve el archivo original de `audio.ivoox.com`, 9:38 exactos, sin cuepoints; el enclosure del RSS es un adelanto de 2:14 servido por Triton) y Nadie Sabe Nada 14x09 (Prisa/Triton, 53:29 exactos, con el corte de publicidad de la radio ya quitado). Ambos transcritos enteros sin anuncios.
- SponsorBlock no cubre los canales de YouTube seguidos: 0 de 8 vídeos consultados (Folio y Coast to Coast) tienen segmentos. No sirve como atajo para la publicidad de YouTube en castellano.
- Conclusión: la publicidad va dentro del audio, cosida por el alojador o grabada por el productor; no hay dirección alternativa. Para quitarla hay que localizar los bloques en el audio. Propuesta B-026: transcribir tras la descarga con la clave de OpenAI ya guardada, clasificar bloques con el modelo y saltarlos en Ahora suena sin tocar el archivo (0,20–0,35 € por hora de episodio; el audio sale del móvil, lo que obliga a revisar B-012). Propuesta B-027: botones −15 s / +30 s y «saltar los primeros N segundos» por programa, sin IA. Propuesta visual con la evidencia y tres pantallas en `docs/mockups/podcasts/propuesta-publi-2026-11-06.html`.
- Demostración audible para Aina en su carpeta de capturas (`publi-podcasts-2026-11-06`): el episodio tal cual lo baja Michi, los tres bloques recortados y una versión sin publi (43:19) generada con ffmpeg a partir de los tiempos de la transcripción (Whisper small, local, en el PC).
- Incidencia ajena a este repo: la skill `audio_transcrip` (OpenAI whisper-1) falla con «No se pudo conectar con OpenAI» aunque `--check` da la credencial como correcta; la transcripción se hizo con faster-whisper local. Pendiente de revisar en minitool-ai.
- Sin cambios de código, versión, APK ni datos del móvil (no había dispositivo conectado). Aprendizajes A-004 y A-005 anotados. Nada se implementa hasta que Aina decida sobre B-026 y B-027.

## 2026-10-23 — Cierre de la sesión de diagnóstico a petición de Aina (B-021)

- Aina pide cerrar la tarea y la sesión. B-021 ya está hecho: causa de la búsqueda identificada y comprobada; no se inicia implementación adicional.
- Al conciliar, se encuentra trabajo posterior documentado en otra sesión: B-024 hecho, versión 1.18.3 instalada y Folio añadido mediante su canal de YouTube con cuatro publicaciones. Esa comprobación pertenece a la entrega B-024; no se repite ni se presenta como validación realizada en esta sesión.
- La incorporación de Folio descrita como pendiente en el diagnóstico inicial queda resuelta según B-024. La mejora general del tratamiento de enlaces de Spotify sigue pendiente: B-022 y B-023 conservan su estado propuesto; cerrar esta sesión no las convierte en implementadas ni autoriza cambios adicionales.
- Sin cambios de código, instalación, commits ni nuevos aprendizajes en este cierre. Se conserva A-002 de la otra sesión y todo el trabajo existente.

## 2026-10-23 — 1.18.3: canales de YouTube sin Shorts ni clips (B-024, D-011)

- Aina pide que al seguir un canal de YouTube solo aparezcan los episodios enteros, porque varios canales publican clips. Medido en el canal de Folio: el feed del canal traía 15 entradas, 11 eran Shorts y el episodio con Rafa Luna quedaba fuera del límite de 15; la lista automática de vídeos largos (`playlist_id=UULF…`) devolvía exactamente los 4 episodios. Comprobado también en The Wild Project: la lista UULF omite los Shorts, aunque conserva los clips horizontales que el canal publica como vídeos normales.
- `YouTubePodcasts.kt`: `feed` pide primero el feed Atom de la lista UULF del canal y, si YouTube no lo sirve, vuelve al feed del canal; una interrupción no se convierte en reintento. `parse` reconoce el feed de lista (`yt:playlistId`), toma el nombre del programa de `author/name` porque la lista se titula «Videos», acepta el `yt:channelId` completo y excluye los títulos con `#Shorts` o `#Short` en cualquier combinación de mayúsculas. El contador `excluded` ya existente los cuenta.
- `PodcastHome.kt`: la nota de la ficha del programa dice ahora «YouTube comparte los vídeos recientes del canal, sin Shorts ni clips verticales». Sin otros cambios visuales.
- Pruebas nuevas en `YouTubePodcastsTest.kt`: preferencia de la lista UULF y respaldo al feed del canal con la secuencia exacta de peticiones, nombre del programa desde el autor, interrupción propagada y exclusión de `#shorts`/`#SHORT` sin tocar títulos que solo contienen la palabra. Versión 1.18.3 (40).
- Verificación: `gradlew testDebugUnitTest lint assembleDebug --offline` con el JDK `.jdks/jbr-21.0.11`: 180 pruebas unitarias sin fallos (9 en `YouTubePodcastsTest`), lint sin errores con las 15 advertencias previas, APK debug 1.18.3 (40) en `app/build/outputs/apk/debug/app-debug.apk`. Instalada después en el OPPO con `adb install -r` conservando datos (de 1.18.2/39 a 1.18.3/40, foco en el launcher antes de instalar). Canal `@FolioEditorial` añadido desde Añadir podcast: la ficha muestra «Folio · 4 publicaciones», la nota nueva y los episodios de Xavi Orri (19 oct) y Deleste y Mapa; ningún Short en la lista. Los tres programas anteriores (Días Extraños, Very Bad Wizards, Terrores Nocturnos) siguen en Tus programas.
- Límite conocido: un clip horizontal publicado como vídeo normal sigue apareciendo; YouTube no lo distingue en sus feeds. Los programas ya seguidos no cambian de identificador (`/channel/UC…`), así que en la siguiente actualización pierden los Shorts sin volver a añadirlos.

## 2026-10-23 — Propuesta de solución para Folio de Alighieria (B-022, B-023)

- Fuente verificada: el programa es un videopódcast de Alighieria que se publica solo en Spotify y en el canal de YouTube `https://www.youtube.com/@FolioEditorial` (identificador `UCp_7uXQGQNDd1nY1WqLc0_g`). El feed público de vídeos de ese canal contiene los episodios, incluido el último que muestra Spotify («Lectores, no tráfico… | Xavi Orri», 19 de octubre de 2026). Fecha de creación del canal según el feed: 26 de septiembre de 2026.
- Michi ya sigue canales de YouTube como pódcasts (`YouTubePodcasts.kt` resuelve `@nombre` leyendo `externalId`); pegar ese enlace en Añadir debería bastar. Límite conocido: el feed de YouTube mezcla episodios completos con clips cortos del mismo canal y devuelve solo los 15 vídeos más recientes.
- Comprobaciones adicionales que confirman que no hay RSS abierto: la web de Alighieria y la newsletter de Substack anuncian el pódcast pero no lo enlazan; el directorio fyyd no lo tiene; la búsqueda de episodios de Apple (`entity=podcastEpisode`) tampoco. El embed público de Spotify devuelve el título «Folio» y el último episodio, pero ningún RSS.
- Nueva propuesta B-023: cuando se pega un enlace de Spotify, filtrar los resultados de Apple por título exacto y, si no queda ninguno, decir que el programa solo está en Spotify y pedir el enlace de su canal de YouTube. B-022 sigue propuesto hasta que Aina confirme el alta en el móvil o apruebe B-023. Sin cambios de código, APK ni datos del móvil; evidencia por consultas HTTP públicas desde el PC. Aprendizaje A-002 registrado.

## 2026-10-23 — Diagnóstico del buscador: Folio de Alighieria (B-021)

- Aina confirma el programa mediante `https://open.spotify.com/show/7imxfpqDaVrCfKp00Gvm5m`. Consulta pública directa: título `Folio`, descripción con autor Alighieria y conversaciones sobre libros y edición. No confundir con The Follio Property Podcast.
- Revisados `PodcastHome.kt`, `PodcastController.kt` y `PodcastDirectory.kt`: Buscar episodio filtra los programas ya seguidos; Añadir consulta Apple ES con límite 12, descarta entradas sin RSS y no tiene paginación ni corrección propia de erratas. Spotify se resuelve leyendo el título de su página y buscando ese título en Apple, sin resolver directamente el RSS del programa enlazado.
- Consultas reales al endpoint usado por Michi: `Follio` devuelve un programa australiano ajeno; `Folio` devuelve 12 resultados ajenos; `Folio Alighieria`, cero; `Alighieria`, dos ajenos. Ampliar `Folio` a límite 200 devuelve 26 resultados tanto en ES como US, sin el programa de Alighieria. En este caso aumentar el límite no basta. Estos resultados no demuestran que el programa no exista en Apple, solo que estas búsquedas no lo devuelven.
- No se ha localizado un RSS público verificable. El RSS de la newsletter `folioeditorial.substack.com/feed` respondió HTTP 403 en esta comprobación; no se afirma que sea el RSS del podcast. El anuncio público de Alighieria menciona YouTube, Spotify y Apple Podcasts, pero no se ha obtenido un enlace directo verificable de Apple para este programa.
- Diagnóstico B-021 completado; incorporación concreta del programa pendiente en B-022 (propuesto). Sin cambios de comportamiento, proveedores, código, APK ni datos del móvil. No se han ejecutado Gradle ni pruebas de dispositivo: la evidencia es inspección del código y consultas HTTP públicas. Sin nuevas decisiones ni aprendizajes: el mecanismo de búsqueda ya figura en D-004; no duplicarlo.

## 2026-10-22 — 1.18.2: Añadir primero en Podcasts (B-020, D-010)

- Aina pide situar Añadir al principio de Tus programas para evitar recorrer todos los programas seguidos. Se mueve el elemento existente al primer puesto de la fila; los programas conservan su orden por última publicación y el acceso abre el mismo diálogo.
- Versión 1.18.2 (39). `gradlew test lint assembleDebug --offline` con JDK 21: correcto. Instalación conservando datos y comprobación visual en dispositivo pendientes de cierre.

### Cierre y verificación de 1.18.2

- Instalación `adb install -r`: Success; OPPO confirma 1.18.2 (39). Añadir ocupa el primer puesto antes de Días Extraños, Terrores Nocturnos y Criminopatía. Se ha abierto el diálogo Añadir podcast desde ese acceso y cancelado sin seguir programas nuevos.
- Capturas reales revisadas en Medianoche con texto al 100 % y 130 %: botón y etiqueta completos y legibles. Escala restaurada a 1.0; reproducción en pausa. Evidencias locales `tmp/download-playback-review/add-first-*.png`. Esta comprobación cubre el movimiento solicitado, sin cerrar la regresión general pendiente de Podcasts.
- B-020 pasa de en_curso a hecho; D-010 conserva la instrucción de Aina para futuras modificaciones.

## 2026-10-22 — 1.18.1: reproducir desde una descarga terminada (B-019, D-009)

- Aprobado por Aina: al terminar una descarga aparece «Reproducir» en su fila; el audio solo empieza al pulsar. En Buscar sustituye al botón desactivado «Guardado» y conserva «Ya está en tu biblioteca». En Podcasts sustituye a «Descargado», sin sacar a la persona del programa o de la lista que consulta. También funciona si el episodio se reclasificó como música, conservando esa indicación.
- Buscar conserva la URI exacta devuelta al guardar el MP3, asociada a la carpeta y al resultado durante la sesión. No busca por título ni nombre aproximado. Al reproducir se relee la carpeta, se comprueba que el documento se pueda abrir y se usa Media3 con la cola local de su categoría. Los podcasts conservan su posición; la reproducción local pausa el vídeo. Los fallos de acceso se muestran en la pantalla actual; un archivo desaparecido permite volver a descargar desde Buscar.
- Versión 1.18.1 (38). Pruebas nuevas: `DownloadActionTest` (Medianoche/Rosa al 130 %, transición tras descarga, sin autoplay, acción exacta sin navegar y episodio reclasificado) y `DownloadPlaybackTest` (URI con título duplicado, colas separadas, posición guardada/actual/finalizada y ausencia de archivo). Los nueve casos han pasado. Verificación completa test/lint/assembleDebug e instalación autorizada por Aina en curso; resultados finales se añadirán al cerrar.

### Cierre y verificación de 1.18.1

- `gradlew test lint assembleDebug --offline` con JDK 21: correcto; 178 pruebas debug, 165 release y 165 validation, sin fallos. Lint: 0 errores, 15 advertencias y 1 sugerencia en app; 3 advertencias en iconpack. Instalación `adb install -r`: Success. OPPO confirma 1.18.1, código 38.
- Dispositivo: descarga real del audio corto «Me at the zoo», botón Reproducir visible, mini reproductor anterior en pausa hasta pulsar; MediaSession confirma PLAYING con ese título y cola de música. Una segunda copia permite comprobar que se abre la URI terminada en `(1).mp3`, sin confundirla con el primer archivo del mismo título.
- Podcasts: descarga nueva de «Realidad virtual: cuando el cerebro dice basta», 9:29, desde Días Extraños. Al finalizar aparece Reproducir y no comienza audio; al pulsar, MediaSession confirma PLAYING, título correcto y cola de dos podcasts. La lista se mantiene visible. Nueva pulsación tras pausa retoma desde unos 3 s; también comprobado después de cambiar la escala del texto.
- Comparación visual con las fichas de Buscar y Podcasts: mismo botón en la fila, icono y etiqueta legibles, márgenes y navegación conservados. Capturas reales revisadas en Medianoche 100 % y Podcasts en Rosa 130 %; pruebas de Compose cubren Buscar y Podcasts en ambas configuraciones. La revisión no cierra B-006 ni el rediseño completo B-017. No se ha hecho una regresión nueva de Bluetooth, TalkBack ni de todos los proveedores.
- Limpieza: retiradas desde Michi las dos copias de la canción y el podcast descargados solo para esta prueba. Comparado el inventario antes/después: los 128 archivos regulares originales conservan nombres, tamaños y fechas. Apariencia Medianoche y font_scale 1.0 restaurados; reproducción en pausa. Sin desinstalación ni borrado de datos. Evidencias locales en `tmp/download-playback-review/`, no publicadas.
- B-019 pasa de en_curso a hecho. D-009 registra la elección aprobada. A-001 documenta el XML obsoleto que puede dejar uiautomator al fallar durante la reproducción. Revisión estructural de memorias y documentación realizada mediante el subagente revisor.

## 2026-10-22 — Diagnóstico de reproducción tras descargar (B-019)

- Aina pide poder reproducir una canción o un podcast desde su descarga. En `youtube/SearchContent.kt`, «Guardado» está desactivado; `YouTubeSearchController` conserva IDs de vídeos y el descargador devuelve el nombre, sin enlazar el resultado con el audio local. En `podcasts/PodcastHome.kt`, «Descargado» cambia a la lista de audios en lugar de reproducir el episodio seleccionado.
- Registrada B-019 como aceptada. Pendiente respuesta de Aina sobre botón «Reproducir» al terminar o reproducción automática, conforme a su instrucción de aprobar cambios de comportamiento y presentación. No hay cambios de código, APK ni verificación en dispositivo en este diagnóstico. B-017 conserva su estado propuesto.

## 2026-10-22 — Kits de memorias 1.1.0 y Git 1.0.0 (B-018, D-008)

- Aplicados desde `../kits` con `aplicar.py`, tras simular. Git existente conservado; versiones registradas en `memorias/kits.json`. Sin commits ni cambios de remotos.
- Creados `memorias/aprendizajes.json` (vacío, sin aprendizajes nuevos en esta tarea) y `plantillas/aprendizajes.md`. Actualizados solo el bloque de memorias de `AGENTS.md` y los revisores de Claude Code y Codex, que coincidían con el kit anterior sin adaptaciones locales.
- Conservados backlog y decisiones anteriores, hooks de Claude/Codex, `scripts/conciliar.py`, `.gitignore` y `CLAUDE.md`. Verificados `core.hooksPath=.githooks` y `@AGENTS.md`. `.codex/` continúa ignorado por la configuración previa del proyecto: su revisor se ha actualizado localmente.
- Verificación: archivos de soporte coinciden con el kit; reaplicación simulada sin cambios ni avisos `revisar`; Stop bloquea sin backlog y permite con backlog, con prevención de bucles; pre-commit bloquea y permite según los archivos preparados en un repositorio temporal. Stop real y `git hook run pre-commit` ejecutados correctamente. Git Bash necesitó ejecución fuera del entorno restringido para esta última comprobación.
- Sin cambios de aplicación ni APK; no se ejecuta Gradle en esta tarea de configuración.

## 2026-10-21 — Aina descarta streaming, aviso de datos móviles y descarga automática de podcasts (D-007)

- Aina, al revisar el backlog: «La propuesta B-002 no la vamos a hacer. La gracia es poder descargar el podcast. B-007 tampoco, me da igual. B-008 tampoco, puesto que no suelo ser fiel a todos los capítulos: quiero poder elegir».
- B-002 (streaming con descarga opcional), B-007 (aviso con datos móviles) y B-008 (descarga automática del último episodio) pasan a `descartado` en `memorias/backlog.json`; nueva decisión D-007 en `memorias/decisiones.json`. En `docs/BACKLOG.md`, MMA-047 marca descartados sus pasos 3, 4 y la descarga automática del 6; MMA-054 y B-017 (botón único de reproducir) dejan de depender del streaming y deben replantearse sobre la descarga. `docs/CONTINUIDAD.md` actualizado. Sin cambios de código ni de versión.

## 2026-10-21 — El repositorio Android pasa a `Repositorios/michi_android`

- Aina pregunta si la parte Android tiene algo que ver con el repositorio de Windows y pide moverla a la raíz de `Repositorios` («¿Puedes moverlos a la raíz de /repositorios/michi_android?»). Motivo: Tardis (`tardis_vs`) solo reconoce como iniciativa cada carpeta de primer nivel de `Repositorios` y busca `memorias/` en su raíz, así que el backlog de Michi Android aparecía vacío mientras vivía dentro de `reporductor_musica/_michi_musica_android_build/`.
- Hecho: la carpeta completa (código, `.git`, `docs/`, `memorias/`, `dist/`, `tmp/`, `.claude/`) se movió a `Repositorios/michi_android/`. Quedan en la ruta antigua solo `build/`, `.gradle/` y `.kotlin/`, regenerables, y un `.git/` vacío, porque las sesiones abiertas de Claude Code tenían esa carpeta como directorio de trabajo y Windows no deja renombrarla; Aina puede borrar lo que queda de `_michi_musica_android_build/` cuando cierre esas sesiones. `git fsck` y `git status` limpios en la nueva ruta (`main`, 8 commits por delante de `origin/main`, sin subir).
- La app de Windows no depende de este código: su `AGENTS.md` y `docs/COMPARATIVA_ANDROID_WINDOWS.md` ahora apuntan a `../michi_android/` como referencia de solo lectura. Nada cambia en el código Android ni en la app instalada en el OPPO. Tardis ya lista «michi-android» con las 17 entradas de `memorias/backlog.json` y, al vigilar ese archivo, refleja los cambios sin reescanear.
- La memoria de sesión de Claude Code se copió a la carpeta de proyecto de la nueva ruta. Las próximas sesiones deben abrirse en `Repositorios/michi_android`.

## 2026-10-21 — 1.18.0: Podcasts fácil de navegar (MMA-054, pasos 1 y 2) y memoria de ideas

- Aina aprueba la propuesta visual del día («adelante con la propuesta visual»). Implementado en `podcasts/PodcastHome.kt`, `ui/LibraryHome.kt` y `MainActivity.kt`:
  - **Cabecera compacta** dentro de Podcasts: «Biblioteca» a 26 sp y pestañas Música/Podcasts con menos aire. Dentro de un programa se ocultan marca, título y pestañas (`hideChrome`); la página trae «← Podcasts».
  - **Tus programas como portadas** (`PodcastTile`): fila horizontal de 72 dp con el número de episodios nuevos sin ver, ordenada por última publicación; la última portada es «Añadir» y abre el diálogo de buscar por nombre o pegar enlace. Actualizar, Marcar novedades como vistas y Ajustes pasan al menú ⋮ de la fila.
  - **Lista única de episodios** de todos los programas por fecha, con chips Todos · Nuevos (últimos 3 días no escuchados, con recuento) · Sin escuchar · Descargados. Siguiendo/Novedades/Descargados dejan de ser pestañas; el aviso de novedades del sistema abre con el chip Nuevos (`PodcastNavigation.filter`). «Descargados» cambia a la lista de audios descargados de siempre (`PodcastTab.DOWNLOADED`), reproducible.
  - **Sin escuchar** significa descargados y aún no escuchados, es decir, lo que se puede oír ahora mismo. Aclaración de Aina durante la prueba («¿sin escuchar son los descargados que no he escuchado?»); la primera versión filtraba todos los episodios del RSS no marcados, inútil con 209 episodios. Mensajes de lista vacía por filtro (`podcastEmptyMessage`).
  - **Página de programa**: fila «← Podcasts» con menú ⋮ (Etiquetas…, Programas parecidos, Marcar novedades como vistas, Dejar de seguir), portada de 96 dp con título serif, autor, número de episodios y escuchados, avisos de iVoox/YouTube y fecha de comprobación plegados en dos líneas con «más», chips Todos · Nuevos · Sin escuchar · Escuchados con recuentos, búsqueda dentro del programa. Las filas no repiten el nombre del programa.
  - Filas de episodio más compactas (portada 48 dp, título en dos líneas). Filtro de tema por etiquetas conservado bajo la búsqueda con el rótulo «Tema».
- Versión 1.18.0 (37). `PodcastFilterTest` (5 casos: orden, Nuevos, Sin escuchar = descargados pendientes, búsqueda sin acentos, mensajes de vacío). `gradlew testDebugUnitTest assembleDebug --offline`: 169 pruebas debug, cero fallos. Lint no repetido (última ejecución limpia en 1.17.1; sin recursos nuevos).
- Debug 1.18.0 (37) instalada en el OPPO y comprobada en capturas (`tmp/device-review/podcasts-1180/`): en la pestaña Podcasts el primer episodio ya se ve sin desplazar (antes, ninguno); portadas DEX y Criminopatía con «Añadir»; chips con «Todos» activo; página de Días Extraños con dos episodios visibles sobre el mini reproductor; chip «Sin escuchar 2» lista exactamente los dos episodios descargados pendientes. No comprobado: Rosa, texto al 130 % (la prueba de pantalla de Ahora suena no cubre Podcasts), aviso de novedades abriendo con Nuevos, menú ⋮ del programa y chips «Escuchados»/«Descargados» en dispositivo.
- Memoria de ideas y decisiones con las plantillas de Tardis: `memorias/backlog.json` (16 entradas B-001…B-016) y `memorias/decisiones.json` (D-001…D-005). `AGENTS.md` pide leerlas al empezar y actualizarlas al terminar cada tarea; `.claude/settings.json` añade un hook `SessionStart` que imprime su resumen con `node`. La actualización al acabar sigue siendo una regla, no un hook: un hook `Stop` no puede saber si la tarea terminó y bloquear a ciegas provoca bucles.
- Ajuste posterior a petición de Aina: el chip «Sin escuchar» de la pestaña Podcasts muestra también el recuento de descargados pendientes de la carpeta actual (`PodcastHeader(folder)`), como ya hacía en la página del programa. Reinstalado con el mismo código de versión y visto en el OPPO: «Sin escuchar 3» (dos episodios de Días Extraños y uno de Criminopatía), captura `tmp/device-review/podcasts-1180/06-sin-escuchar-recuento.png`.
- Pendiente del rediseño: paso 3 (botón único de reproducir) depende del streaming (B-002); comprobar al 130 % que portadas y chips caben (B-006).

## 2026-10-21 — 1.17.2: marcar episodios como escuchados, aviso de iVoox y propuesta visual de Podcasts (MMA-047)

- **Marcar escuchado** (paso 6 del plan de podcasts): en el detalle de un episodio aparece «Marcar escuchado» (o «No escuchado» si ya lo está). El episodio pasa a mostrar «Escuchado» en su línea de datos en lugar de «Nuevo», con el título en color secundario, deja de contar como novedad y la cabecera del programa suma «· N escuchados». Se guarda por programa en `PodcastShow.listened`; `PodcastStore` pasa a la versión 2 del archivo y sigue leyendo la 1 (sin escuchados). La lista sobrevive a las actualizaciones del RSS (`mergePodcast`). `PodcastRepository.markListened`, `PodcastController.listened`.
- **Aviso al no encontrar nada**: «No encuentro ningún programa llamado «…». Prueba con otro nombre. Si es un programa exclusivo de iVoox, pega el enlace de su página.» (Días Extraños es un iVoox Originals y no está en el directorio de Apple.)
- Versión 1.17.2 (36). Pruebas: `PodcastStoreTest` +2 (lectura de un archivo versión 1 sin escuchados; escuchados conservados tras actualizar) y el `fixture` incluye escuchados. `gradlew testDebugUnitTest assembleDebug --offline`: 164 pruebas debug, cero fallos. Debug 1.17.2 (36) instalada en el OPPO con `adb install -r` y comprobada: detalle de «Kratom: dos drogas en una hoja» → Marcar escuchado → la fila muestra «Escuchado · 20 oct 2026 · 9:38» con título atenuado; vuelto a desmarcar y la fila recupera su aspecto (capturas en `tmp/device-review/podcasts-1172/`). Lint no repetido en esta versión (sin cambios de recursos; última ejecución limpia en 1.17.1).
- **Propuesta visual de Podcasts** a petición de Aina («difícil de navegar»): `docs/mockups/podcasts/propuesta-podcasts-2026-10-21.html` (publicada también como página privada en claude.ai). Diagnóstico medido en la captura del OPPO: al abrir un programa no se ve ningún episodio sin desplazar porque hay cinco niveles de cabecera. Propuesta: cabecera compacta, programas como fila de portadas con contador de nuevos y «Añadir» al final, lista única de episodios de todos los programas con chips Nuevos · Sin escuchar · Descargados · Todos, una sola acción por fila (reproducir; descarga desde el menú), página de programa con cabecera breve y avisos plegados. No implementada: pendiente de que Aina elija entre las decisiones listadas en la página (Novedades como chip, gesto para Escuchado, ocultar o atenuar escuchados).
- **Revisión de 1.17.0 (otra sesión)** por un agente de solo lectura, resumida para Aina: «Parecidas» y «Pedir a la IA» solo eligen dentro de la biblioteca; no existe descubrir música nueva para descargar. Hallazgos: el texto «Qué se envía» de Ajustes dice «nunca los nombres de archivo», pero cuando una canción no tiene título se envía el nombre de archivo sin extensión; el mensaje de error 400/404 remite a un selector de modelo que no existe; funciones sin uso (`SimilarSongs.shared`, `TagsRepository.confirm`, `TagsRepository.pendingSuggestions`); validación en dispositivo pendiente (MMA-051). El identificador duplicado MMA-046 se resuelve renumerando la corrección de enlaces de Buscar de 1.16.2 como MMA-052 (backlog, ficha de Buscar y comentarios de `SearchContent.kt` y `YouTubeService.kt`); el ID MMA-046 queda para etiquetas.
- Sin cambios de código en `tags/` ni `lists/`. Pendiente de decisión de Aina: función «Descubrir» (propuesta en el backlog como MMA-053) e historial de escuchas (MMA-020 ampliado).

## 2026-10-21 — 1.17.1: añadir podcasts por nombre o por enlace normal (MMA-047, pasos 1 y 2)

- Primer paso del plan de podcasts documentado el 20 de octubre. «Añadir podcast» deja de exigir la dirección exacta del RSS: el campo pasa a ser «Nombre del programa o enlace». Si se escribe un nombre, Michi consulta el directorio público de Apple Podcasts (`itunes.apple.com/search`, tienda de España, sin cuenta ni clave) y muestra hasta 12 programas con portada, autor y número de episodios; tocar uno lo sigue por su RSS con el flujo existente. Si se pega un enlace, se deduce el RSS: página de programa de iVoox (`…_sq_f1<id>_1.html` → `feeds.ivoox.com/feed_fg_f1<id>_filtro_1.xml`), enlace de Apple Podcasts (`/id<N>` → `itunes.apple.com/lookup`), Spotify (no publica RSS: se lee el nombre del programa de la página y se busca por nombre), cualquier página web con RSS anunciado (`<link rel="alternate" type="application/rss+xml">`) o una página de episodio de iVoox (se localiza el programa). Los RSS y canales de YouTube se siguen como antes. Botón «Buscar» para nombres y «Seguir» para enlaces; la acción Buscar del teclado también vale.
- Código: nuevo `podcasts/PodcastDirectory.kt` (clasificación de la entrada, direcciones del directorio, lectura de resultados con `tags/MiniJson`, descubrimiento de RSS en páginas, `resolve`), `PodcastController.lookup/results/clearResults`, diálogo de `PodcastHome.kt`. Las descargas de páginas y JSON pasan por `PodcastNetwork` (solo HTTPS público, 2 MB). Versión 1.17.1 (35).
- Comprobado desde este equipo: el directorio devuelve RSS para «Nadie sabe nada», «Coast to Coast AM» y «La Ruina»; la página de iVoox de Días Extraños redirige a su dirección canónica y el RSS deducido en `feeds.ivoox.com` responde con 75 entradas. Límite conocido: Días Extraños (Santiago Camacho) no aparece en Apple Podcasts, así que hay que pegar su página de iVoox; iVoox no ofrece un buscador público utilizable.
- `PodcastDirectoryTest` (6 casos: texto frente a enlace, hosts reconocidos, resultados de Apple con `http` subido a `https`, direcciones, páginas con RSS o título, resolución completa con descargas simuladas). `gradlew testDebugUnitTest assembleDebug lint --offline` con JDK 21: BUILD SUCCESSFUL, 162 pruebas debug, cero fallos, lint 0 errores/15 advertencias (el error de `MainActivity.kt` de la otra sesión ya no aparece).
- Debug 1.17.1 (35) instalada en el OPPO con `adb install -r` (Success) y comprobada en pantalla (capturas en `tmp/device-review/podcasts-1171/`): «Nadie sabe nada» devuelve cinco programas con portada, autor y episodios (SER Podcast el primero); tocar Seguir en el primero lo añade a Tus programas (quedó seguido: Aina puede retirarlo con Dejar de seguir); al escribir la página de iVoox de Días Extraños el teclado del OPPO metió espacios («www. ivoox. com») y la primera versión respondía «El enlace no es válido»; corregido compactando los espacios cuando el texto empieza por http(s) (prueba añadida), y tras reinstalar el enlace resolvió el RSS y respondió «Ya sigues este podcast.», que es lo correcto. Sin probar en pantalla: enlace de Apple Podcasts, Spotify, página con RSS anunciado y texto sin resultados (cubiertos por pruebas unitarias con descargas simuladas).
- Privacidad: al buscar por nombre, Apple recibe el texto escrito y la IP; al pegar un enlace, el servidor de esa página recibe la petición. La música local no sale del dispositivo. Anotado en `PRIVACY.md`.

## 2026-10-20 — Validación en OPPO de Ahora suena 1.16.6 (MMA-049)

- Objetivo: cerrar en el OPPO Find X9 Pro (1080×2354, 360 dp) las comprobaciones pendientes de MMA-048 y MMA-049 por ADB, sin tocar código. La app instalada resultó ser la debug **1.17.0 (34)**, que incluye el reproductor de 1.16.6; no se reinstaló nada. Capturas en `tmp/device-review/ux-estable/` (no versionadas). Dos intentos previos se abortaron: pantalla bloqueada y, después, Aina usando el móvil (pantalla Letra de Garbage); en ese segundo intento un toque y dos deslizamientos por ADB cayeron sobre su pantalla de letras.
- Estado inicial real: Ahora suena con la cola «Energía alta», «Asi Me Gusta a Mi» (Chimo Bayo) en pausa a 0:10, Azar activo, Medianoche, `font_scale` 1.0, `screen_off_timeout` 30000 (`inicio-biblioteca.png`).
- Resultados, todos vistos en captura:
  1. **Deslizar carátula (Medianoche 1.0): OK.** Izquierda → «Rainbow II» (Virthu-All); derecha → vuelve a «Asi Me Gusta a Mi» a 0:00 (`01-antes-deslizar.png`, `01-tras-deslizar-izquierda.png`, `01-tras-deslizar-derecha.png`).
  2. **Cola de una pista: OK, probado con un podcast.** No hay lista de una canción y tocar el único resultado de «Buscar en tu música» (Gnossiennes) crea la cola «Música» completa, no de una pista (`02-busqueda-filtrada.png`, `02-cola-una-pista-tras-izquierda.png` cambia a «Metamorphosis: One»). El único episodio descargado sí forma cola de un elemento (Anterior/Siguiente atenuados): deslizar en ambos sentidos deja la captura idéntica píxel a píxel (`02-podcast-una-pista-tras-izquierda.png`, `-derecha.png`).
  3. **Dormir en música: OK.** Hoja con «Pausar la música» y «Fin de la canción» (`03-hoja-dormir-musica.png`); «15 minutos» → etiqueta «14:58» en rosa bajo el icono (`03-dormir-15-cuenta-atras.png`); «Desactivado» → «Dormir». Entre ambas capturas solo difiere la celda de Dormir (x 847–956, y 1611–1742 px): la fila no cambia de altura.
  4. **Dormir en podcast: OK.** «El templo, el planeta y el grillo…» (DIAS EXTRAÑOS): hoja «Pausar el podcast» / «Fin del episodio» (`04-hoja-dormir-podcast.png`); etiqueta «Al final» en rosa (`04-dormir-al-final.png`); Desactivado devuelve la pantalla idéntica (`04-dormir-desactivado.png`). Efecto colateral: el episodio pasa de «Sin empezar» a «Continuar · 0:04».
  5. **Rosa 1.0 y Rosa 1.3, música y podcast: OK.** La fila Azar · Repetir · Letra · Dormir cabe entera sin desplazar en los cuatro casos (`05-rosa-10-musica.png`, `05-rosa-10-podcast.png`, `05-rosa-13-musica.png`, `05-rosa-13-podcast.png`). Al 1.3 el texto «Dormir» termina en y = 1928 px y la línea de la barra inferior está en y = 1970 px: 42 px (≈14 dp) de margen, sin recorte. Tema cambiado desde Ajustes de la app; el diálogo de 1.17.0 tiene la fila «Etiquetas e IA…», así que las coordenadas de Medianoche/Listo no son las de 1.16.6.
  6. **Título corto → largo (Medianoche 1.0): OK.** «Ave María» (una línea) → «Avenged Sevenfold - Afterlife [Official Music …» (dos líneas): carátula en x 277–803 / y 343–869 px en ambas, botón Reproducir idéntico y, por debajo de y = 1250 px, solo cambia el tiempo restante (`06-siguiente-1.png`, `06-siguiente-2.png`).
  7. **Barra fluida: OK.** Con «Bientôt tu l'oublieras» sonando y el tiempo mostrado aún en 0:02, cuatro capturas seguidas sitúan el centro del punto en x = 107, 112, 113 y 115 px (`barra-1.png`…`barra-4.png`); se mueve entre lecturas de 500 ms.
- Observaciones fuera del alcance (no corregidas): al 1.3 en Biblioteca › Podcasts «Añadir podcast» se parte en dos líneas y «Descargados» queda cortado (`05-biblioteca-13.png`, para MMA-047); Azar estaba activo en música, siguió activo al crear la cola «Música» y apareció desactivado tras pasar por un podcast y volver a música (`05-rosa-13-musica.png`): comprobar si cambiar de tipo de audio reinicia Azar.
- Estado restaurado: `font_scale` 1.0, `screen_off_timeout` 30000 (sin tocar), `skin` = `midnight` desde la app, `svc power stayon false`, app en Biblioteca con «Asi Me Gusta a Mi» en pausa a 0:01 (`final-biblioteca.png`). No se pudo recuperar la cola «Energía alta» ni la posición 0:10: la cola queda «Música» y Azar desactivado. Sin desinstalar, borrar ni descargar nada; `docs/screenshots/` sin cambios.

## 2026-10-20 — Prueba de pantalla de Ahora suena con Robolectric (MMA-050)

- Objetivo: que una prueba JVM detecte el fallo real de la 1.16.4, cuando una fila extra de 40 dp empujó Azar · Repetir · Letra fuera de un móvil de 360 dp de ancho (MMA-048). Nueva `app/src/testDebug/java/com/ainalluna/michimusica/PlayerLayoutTest.kt`: compone `PlayerHome` real dentro de `MichiTheme` + `Scaffold` con `HomeNavigation` (como `PlayerPreviewContent`) en una ventana de 360×640 dp xxhdpi, en modo inspección (sin leer carátulas) y con la escala de texto fijada por `LocalDensity`. Cuatro casos: música y podcast a escala 1.0 (Azar, Letra y Dormir visibles, con límites recortados iguales a los reales, y el recorrido de desplazamiento restante no mayor que el relleno inferior de 8 dp de la columna) y música y podcast a 1.3 (solo que Dormir existe y que Reproducir no cambia de altura). En todos, el título pasa de «Luz de septiembre» al largo de dos líneas sin volver a componer y Reproducir conserva su altura (±0,5 dp).
- `app/build.gradle.kts`: `testDebugImplementation` del BOM de Compose, `androidx.compose.ui:ui-test-junit4` y `org.robolectric:robolectric:4.17` (última estable en Maven Central, 10 de septiembre de 2026; soporta SDK 36). `testOptions.unitTests`: `isIncludeAndroidResources = true` (los iconos son `R.drawable`) y, adaptación no prevista, `jvmArgs("--add-opens=java.base/jdk.internal.access=ALL-UNNAMED")` en los tests unitarios, porque Robolectric con SDK 36 falla al crear `ApplicationSharedMemory` sin esa apertura en JDK 21 («Failed to interact with raw FileDescriptor internals»). Release y validation no cargan Robolectric. Sin cambios de SDK ni de dependencias de producción.
- Ejecuciones con JDK 21: primera `testDebugUnitTest --tests '*PlayerLayoutTest*'` con red, 38 s hasta compilar (resolución de Robolectric y `ui-test-junit4`); la imagen `android-all` de la API 36 se descargó en la segunda ejecución (2 min 11 s). Con todo descargado, la clase tarda unos 13 s (7 s de pruebas). `gradlew test --offline`: debug 156 pruebas, release 152, validation 152, cero fallos (las cuatro nuevas solo en debug). Medidas reales de la prueba: ventana 640 dp, columna de Ahora suena 555 dp, carátula en su mínimo de 120 dp y 3,3 dp de sobrante dentro del relleno inferior; por eso la tolerancia es 8 dp.
- Verificación negativa en `ui/PlayerHome.kt` (edición temporal, revertida byte a byte, comprobado con `git diff`): subir la reserva a `maxHeight - 520.dp` **no** hace fallar la prueba, porque en esta ventana la carátula ya está en el mínimo y el contenido no cambia; subir el mínimo de carátula a 160 dp (40 dp más de contenido, la geometría de la 1.16.4) sí falla: «Azar queda recortada por el desplazamiento expected 590.3 but was 555.0». Revertido y la prueba vuelve a pasar.
- Límites: no mide el OPPO real (sin barra de estado ni insets del sistema; la ventana de Robolectric es la completa); `createComposeRule` de `ui-test-junit4` avisa de que está obsoleto a favor de la variante `v2` (no migrado para no cambiar la sincronización); lint no ejecutado (error ajeno en `MainActivity.kt:659`). Sin instalación ni ADB en esta tarea.

## 2026-10-20 — 1.17.0: etiquetas cerradas, búsqueda por etiquetas, listas propias e IA opcional (MMA-046)

- Aina pide clasificar música y podcasts con etiquetas cerradas para buscar por ánimo o momento, crear listas y encontrar parecidos, valorando OpenAI con un modelo barato. Tras un diseño en chat y nueve pantallas aprobadas (artefacto «Buscar por etiquetas»), elige el alcance completo con la clave en el móvil. Especificación en [Etiquetas 1.17](ETIQUETAS_1_17.md).
- Código nuevo en `tags/` (vocabulario versionado, modelo, JSON con lector propio sin dependencias, reglas de filtro, búsqueda por etiqueta, parecidas, fuentes `michi://`, almacenamiento SAF con copia privada, chips, hoja de filtro, hoja de etiquetas, clave cifrada con Keystore, cliente OpenAI con `json_schema` estricto, sugerencias por lote y listas por petición, hoja de Ajustes) y en `lists/` (documento Markdown compatible con el importador, almacenamiento en `Michi Listas`, editor con subir/bajar/quitar y buscador, diálogo Añadir a lista). Cambios en `MainActivity.kt` (fuentes por etiquetas en el mismo camino que las listas Markdown, hojas y operaciones de listas), `ui/LibraryHome.kt` (chips, chip de coincidencia, cabecera, franja Parecidas, menú ampliado), `ui/ListsHome.kt` (sección Por etiqueta, menú de Añadir lista, acciones por lista), `ui/PlayerHome.kt` y `ui/SongActions.kt` (Etiquetas…, Parecidas a esta, Añadir a lista… antes de clasificar; Borrar sigue última), `podcasts/PodcastHome.kt` (chips de Tema, etiquetas por programa, Programas parecidos). `PRIVACY.md`, `REVISION_SEGURIDAD.md`, `ARQUITECTURA.md` y `README.md` actualizados. Versión 1.17.0 (34). Sin dependencias nuevas.
- Pruebas: `TagVocabularyTest`, `TagsJsonTest`, `TagFilterRulesTest`, `SimilarSongsTest`, `PlaylistDocumentTest`, `TagSuggesterTest` y `SongActionsTest` ampliado (16 casos nuevos). `gradlew test lint assembleDebug --offline` con JDK 21: BUILD SUCCESSFUL, 152 pruebas por variante (debug, release y validation), cero fallos, lint sin errores (15 advertencias previas y 1 sugerencia). Previews `TagsPreviews.kt` compiladas.
- Debug 1.17.0 (34) instalada en el OPPO Find X9 Pro con `adb install -r` conservando datos (Success; Android confirma versión y código), sin entradas en el registro de fallos. Con el móvil desbloqueado, comprobado por ADB y capturas: menú ⋮ de Biblioteca con Etiquetas…, Parecidas a esta (desactivada con «Etiqueta esta canción primero»), Añadir a lista…, Marcar como podcast y Borrar al final; hoja de etiquetas sobre «Ain't Right» (Media, Alegre, Moverse, Pop) que escribió `musica/Michi Etiquetas/etiquetas.json` con `["E2","A1","M3","G1"]`; fila de chips con recuentos; filtro Alegre con cabecera «1 de 128 · Alegre», «Guardar como lista» y «Ver toda»; hoja «Lista por etiqueta» con recuentos en vivo y lista dinámica «Alegre» visible en Listas › Por etiqueta; menú «Añadir lista» con las cuatro opciones (Pedir a la IA desactivada sin clave); editor «Nueva lista» con buscador, dos canciones añadidas y guardado en `musica/Michi Listas/Prueba Michi.md` (formato compatible con el importador), abierta después como fuente «Prueba Michi · 2 canciones»; Ajustes › Etiquetas e IA con campo de clave, «Qué se envía» y «Etiquetar lo nuevo (127)» desactivado sin clave. La etiqueta y las dos listas de prueba quedan en la carpeta de Aina y se pueden quitar desde la app. **No comprobado:** Parecidas con varias canciones etiquetadas, reanudación con filtro activo, Podcasts (el OPPO no sigue programas), TalkBack y ninguna llamada a OpenAI; la clave no se ha introducido. Incidencia: una pulsación de «atrás» de más salió de Michi y el toque siguiente abrió Google Wallet en el inicio del OPPO; se cerró con «atrás» sin tocar nada dentro. Pendientes en MMA-051.
- IA probada de verdad en el OPPO: Aina pide pegar su clave sin que pase por el chat; se copió del portapapeles del PC al campo de la app por USB (`adb input text` desde PowerShell sin mostrarla) y quedó guardada cifrada («sk-…» más cuatro caracteres). Primer lote con `gpt-4.1-nano`: 4 lotes completos sin errores de red, pero solo 63 de 127 canciones reconocidas, 49 con una sola etiqueta y géneros equivocados (Chimo Bayo y un trance como «Jazz y soul»/«Urbano»); Aina lo califica de mediocre. Cambios: instrucciones que obligan a rellenar Energía, Ánimo y Género, «Descartar todas» en la hoja (`TagsRepository.discardSuggestions`), `reasoning_effort: low` y más margen de salida para modelos con razonamiento, y por decisión de Aina **modelo único `gpt-6-luna`** (listado en su cuenta; posterior al conocimiento de esta IA) sin selector. Segunda pasada: 127 de 127 reconocidas, todas con energía, ánimo y género y 115 con algún momento; Aina la aprueba («va muy bien, mucho mejor») y pide confirmarlas: 128 canciones confirmadas en `etiquetas.json`. Después, chips de Biblioteca con forma contextual («Energía alta») porque «Media/Alta» sueltos no se entendían. Compilación final: 156 pruebas debug (152 release/validation; las 4 extra son Robolectric de otra sesión), lint sin errores. La APK final con los chips contextuales está compilada pero **no instalada** (Aina estaba usando el móvil); la instalada es la inmediatamente anterior, con `gpt-6-luna`.
- Observaciones: durante esta entrega otra sesión trabajó en paralelo sobre el mismo árbol (1.16.3 a 1.16.6, instantánea Git `19ef415` que incluyó este código a medias y pruebas Robolectric en curso); los cambios de ambas se conservaron. Límites conocidos en la ficha: desempate de Parecidas solo observable con la cola cargada, listas importadas no editables (se duplican), nombres de archivo con `%`/`+` protegidos en el `.md`.

## 2026-10-20 — 1.16.6: mejoras de producto en Ahora suena (MMA-049)

- Aina pide aplicar las mejoras de producto propuestas en la revisión del día, salvo las de podcasts (otra sesión). Cuatro cambios, todos en Ahora suena y sin añadir filas a la pantalla:
  1. **Hueco bajo el título.** Título y artista forman ahora un bloque de altura reservada (dos líneas de título + artista) y un título corto se centra en ese bloque en lugar de dejar la línea vacía justo debajo. La barra y los controles siguen sin moverse entre canciones.
  2. **Barra de progreso fluida.** La actividad sigue leyendo la posición cada 500 ms; entre lecturas el punto avanza de forma continua hacia la posición prevista (`progressTarget`, `Animatable` con `tween` lineal de 500 ms). Al arrastrar, en pausa o al retroceder se coloca de inmediato. No cambia el audio ni la frecuencia de lectura.
  3. **Deslizar la carátula.** Hacia la izquierda Siguiente, hacia la derecha Anterior, con umbral de 64 dp (`swipeTrackAction`); la carátula acompaña el dedo un tercio del recorrido y vuelve con animación. Respeta la disponibilidad real de la cola; los botones siguen siendo el camino accesible y la carátula describe el gesto para TalkBack.
  4. **Temporizador también para música.** Deja de ser una fila propia de podcasts y pasa a ser el cuarto elemento de la fila Azar · Repetir · Letra · Temporizador (`SleepTimerMode` en `ui/PodcastTimerControl.kt`), con cuenta atrás en el acento del tema. En música la hoja dice «Pausar la música» y la opción de fin se llama «Fin de la canción». `SleepPlan` recuerda el tipo de audio con el que se activó y se cancela al cambiar entre música y podcasts, como antes; `PlaybackSleepTimer.choose` acepta cualquier pista con identificador. La carátula reserva ahora la misma altura (440 dp) en música y podcasts.
- Versión 1.16.6 (33). Pruebas nuevas: `PlayerGesturesTest` (3 casos: umbral y sentido del deslizamiento, límites de cola y entradas inválidas, objetivo de la barra) y dos casos más en `PodcastSleepTimerTest` (plan de música entre canciones y al pasar a podcasts; etiquetas adaptadas). `gradlew test --offline` con JDK 21: 145 pruebas por variante, cero fallos. `assembleDebug` correcto.
- **Lint no pasa por un error ajeno:** `MainActivity.kt:659` (`SuspiciousIndentation` en el editor de listas que otra sesión está escribiendo en paralelo). No se ha tocado ese código; hay que repetir `lint` cuando esa sesión termine.
- Debug 1.16.6 (33) instalada dos veces en el OPPO con `adb install -r` (Success; la segunda con la etiqueta «Dormir»), actividad abierta sin fallos en el registro. Comprobado en capturas reales (Medianoche, escala 1.0): la pantalla entera cabe sin desplazamiento con la fila de cuatro modos; «Dormir» cabe bajo el icono; un deslizamiento hacia la izquierda sobre la carátula por ADB (`input swipe`) pasó de ERA - Ameno a Erik Satie - Gnossiennes, y carátula, bloque de título, barra, tiempos, controles y modos quedaron en las mismas coordenadas en ambas capturas (`tmp/device-review/ux-estable/v1166-02-dormir.png` y `v1166-03-tras-deslizar.png`). Sin comprobar: avance continuo de la barra (no se aprecia en captura), hoja del temporizador en música, Rosa y texto al 130 %. Efecto colateral: la escucha quedó en Erik Satie en pausa a 0:00 en lugar de la canción que Aina tenía en pausa.
- Aina avisa en la primera prueba de que «Temporizador» no cabe entero bajo el icono; la etiqueta inactiva pasa a «Dormir» (la hoja sigue titulándose Temporizador). Decisiones que Aina puede revisar: «Al final» como etiqueta corta del fin de pista; el cambio entre música y podcasts sigue cancelando el temporizador.

## 2026-10-20 — 1.16.5: Ahora suena vuelve a caber en una pantalla

- Aina, con la 1.16.4 instalada, avisa de que Azar y Repetir ya no se ven enteros: la ranura de estado de 40 dp hacía que el contenido superase la altura disponible en su OPPO (360 dp de ancho, carátula ya en el mínimo de 160 dp) y la pantalla pasaba a desplazarse. Captura real en `tmp/device-review/ux-estable/despues-00.png`.
- Corrección en `ui/PlayerHome.kt`: desaparece la ranura. «Preparando la canción…» (indicador de 12 dp y texto de 12 sp) se muestra centrado en la fila de tiempos, que pasa a tener 20 dp fijos entre el tiempo transcurrido y el restante, por lo que no añade altura. El error «No se puede reproducir esta canción.» con Reintentar en línea es la única fila que se añade, solo en ese estado excepcional. Título con 16 dp de separación sobre la carátula en lugar de 22, modos sin relleno inferior propio, constantes de reserva de altura de vuelta a 440 dp (música) y 488 dp (podcast) y mínimo de carátula bajado a 120 dp para que móviles con poca altura no desplacen. Versión 1.16.5 (32).
- `gradlew test lint assembleDebug --offline` con JDK 21: BUILD SUCCESSFUL en 2 min 3 s, 118 pruebas por variante, cero fallos, lint 0 errores/14 advertencias. Debug 1.16.5 (32) instalada en el OPPO con `adb install -r` (Success, versión confirmada) y actividad abierta sin fallos en el registro.
- Límite: la pantalla del OPPO se bloqueó durante la comprobación y las capturas posteriores salieron negras. Sin confirmación visual de que todo cabe sin desplazamiento ni de que nada se mueve al pasar de pista; es la primera comprobación pendiente (MMA-048).

## 2026-10-20 — 1.16.4: Ahora suena sin saltos al cambiar de canción

- Aina, pensando en UX/UI, pide que en Ahora suena nada se mueva al pasar de canción: carátula y metadatos fijos, y que los botones no se desplacen cuando aparece el aviso de carga. Causas encontradas en `ui/PlayerHome.kt` y `ui/SongArtwork.kt`: (1) el título ocupaba una o dos líneas según la canción, así que artista, barra y controles subían o bajaban; (2) la fila «Preparando la canción…» se insertaba entre los controles y Azar/Repetir/Letra en cada cambio de pista y los empujaba hacia abajo; (3) la carátula se vaciaba al marcador felino en cada cambio antes de cargar la imagen nueva.
- Corrección: el título reserva siempre dos líneas (`minLines = 2`); la zona de estado pasa a ser una ranura fija de 40 dp bajo los controles, dentro de la cual se muestran, sin cambiar la altura, tanto «Preparando la canción…» como el error con Reintentar en línea; el aviso de preparación solo aparece si la espera dura más de 400 ms (`playerStatus`, `PREPARING_NOTICE_DELAY_MS`), de modo que un cambio de pista normal no muestra nada; `SongArtwork` admite `holdPrevious`, que conserva la carátula anterior hasta conocer la nueva (imagen o ausencia) y funde el cambio con `Crossfade`; activado en Ahora suena y en el mini reproductor, no en las filas de listas. La altura reservada al calcular la carátula sube 40 dp (480 dp música / 528 dp podcast). Versión 1.16.4 (31).
- `PlayerStatusTest` (3 casos: cambio normal sin aviso, preparación larga anunciada, error prevalece). `gradlew test lint assembleDebug --offline` con JDK 21: BUILD SUCCESSFUL en 1 min 47 s, 118 pruebas por variante (debug, release y validation), cero fallos, lint 0 errores/14 advertencias.
- Debug 1.16.4 (31) instalada en el OPPO Find X9 Pro con `adb install -r` (Success; Android confirma versión y código) con la pantalla apagada y Michi en pausa. El móvil estaba bloqueado, así que no se observó el resultado en pantalla: pendiente comprobar a mano que al pasar de canción nada se desplaza, en Medianoche/Rosa y con texto al 130 % (MMA-048). Previews de `PlayerPreviews.kt` sin cambios de parámetros; no revisadas en Android Studio en esta sesión. Decisión de diseño que Aina puede querer revisar: con títulos de una línea queda una línea en blanco bajo el título; es el precio de que nada se mueva.
- Observación: al empezar, el repositorio ya estaba en 1.16.3 (30), instalada en el OPPO, con cambios en Buscar (logo de YouTube) de otra sesión en curso y sin entrada en este historial; esta entrega no los modifica.

## 2026-10-20 — 1.16.2: Buscar tolera enlaces escritos a mano

- Al revisar los podcasts en el OPPO, escribir un enlace de vídeo en Buscar fallaba con el aviso genérico «No se pudo buscar». Causa: el teclado añade un espacio tras «.» y «?» («https://youtu. be/…», «watch? v=…»), el campo no tenía desactivada la autocorrección (el de añadir RSS sí, desde 1.12) y el enlace con espacios no se reconocía; además el `catch` de la búsqueda sustituía el motivo concreto por el mensaje general. La búsqueda por texto funcionaba.
- Corrección en `youtube/YouTubeService.kt`: `normalizeYouTubeInput` compacta los espacios cuando el texto es un enlace (`http(s)://` o empieza por `youtube.com`, `youtu.be`, `www.`, `m.`, `music.`) y completa `https://` si falta; las búsquedas por nombre conservan sus espacios. `SearchContent.kt`: `autoCorrectEnabled = false` en el campo. `YouTubeDialog.kt`: si el fallo es un enlace inválido se muestra su mensaje («El enlace debe ser de YouTube», «Copia el enlace de un vídeo…»); los fallos de red o de YouTube conservan el aviso general. Versión 1.16.2 (29).
- `YouTubeInputTest`: enlaces con espacios y sin esquema, y búsquedas de texto que conservan espacios. `gradlew test lint assembleDebug --offline` con JDK 21: BUILD SUCCESSFUL, 115 pruebas por variante, cero fallos, lint sin errores.
- Debug 1.16.2 (29) instalada en el OPPO con `adb install -r` conservando datos. No se pudo repetir la prueba en el OPPO tras instalar (la sesión no obtuvo permiso para seguir manejando el móvil); queda cubierto por las pruebas unitarias y pendiente de confirmar a mano.
- Hallazgos del mismo repaso de podcasts, sin cambio de código: el OPPO no tenía ningún programa seguido (el catálogo `podcasts.bin` no existía; los 11 programas de Aina están en el Pixel y hay una copia del 17 de septiembre en `tmp/ivoox-device-review/podcasts-after.bin`). Seguir el RSS de Días Extraños, listar episodios y descargar uno completo (57 MB, por iVoox público, por 5G) funcionó; también «Guardar MP3 → Podcasts» desde Buscar. Se preparó un catálogo fusionado (11 programas + estado actual) en el área temporal de la sesión, pero escribirlo en el móvil requiere permiso explícito; pendiente de Aina. Mejoras propuestas en el backlog (MMA-047).

## 2026-10-20 — 1.16.1: recuperar las letras sincronizadas que no se volvían a encontrar

- Aina pregunta si las letras no se guardan. Revisión del OPPO (carpeta `musica/Michi Letras`): 11 archivos, 10 de ellos letras sincronizadas con nombre `X.lrc.txt` o `X.lrc (1).txt` y uno `X.txt` correcto. Causa: `LyricsStorage.save` creaba el `.lrc` declarando `text/plain`; el proveedor de almacenamiento de Android añade la extensión del tipo cuando no coincide con la del nombre, y numera la siguiente copia. `load` buscaba `X.lrc` o `X.txt`, así que la letra existía pero Letra mostraba «Buscar letra», y cada reintento creaba otra copia. Las letras sin tiempos no se veían afectadas.
- Corrección: nuevo `lyrics/LyricsFileNames.kt` con `lyricsFileName`, `lyricsMimeType` (`application/octet-stream` para `.lrc`, que obliga al proveedor a respetar el nombre) e `isLegacySyncedLyricsName`. En `LyricsStorage`: `save` usa ese tipo, comprueba el nombre real del archivo creado y retira la versión del otro formato y las copias antiguas; `load` recupera las copias antiguas renombrando la más reciente a `X.lrc` y, solo si el renombrado funciona, borra las anteriores (ya sustituidas por la persona al volver a guardar); `remove` limpia también esas copias. Versión 1.16.1 (28).
- `LyricsFileNamesTest` (5 casos: nombres, tipos, detección de nombres antiguos, descartes y caracteres especiales del título). `gradlew test lint assembleDebug --offline` con JDK 21: BUILD SUCCESSFUL, 113 pruebas por variante, cero fallos, lint sin errores.
- Debug 1.16.1 (28) instalada en el OPPO Find X9 Pro con `adb install -r` conservando datos. Comprobación real: reproducida It's My Life y abierta Letra; se mostró «Sincronizada» con los versos y la línea actual en rosa, el archivo quedó como `No Doubt - It's My Life.lrc` (versión de las 14:17) y desapareció `No Doubt - It's My Life.lrc.txt`. Las otras nueve letras siguen con nombre antiguo hasta que se abra Letra de cada canción. Reproducción pausada al terminar y `svc power stayon` restaurado.
- Límites: no se probó un guardado nuevo desde LRCLIB con la corrección ni Quitar letra sobre una copia antigua. Sin cambios en Pixel ni publicación.

## 2026-10-20 — 1.16.0: menú de opciones en Ahora suena

- Aina pide un botón para borrar la canción desde la pantalla de la carátula y acepta la propuesta de ubicarlo en un menú ampliable. Añadido en `ui/PlayerHome.kt` un botón ⋮ «Opciones de <título>» en la esquina superior derecha de la cabecera, donde estaba el gato decorativo (sigue mostrándose si la pantalla no recibe acciones, por ejemplo en previews). El menú ofrece Marcar como podcast/música y, en color de error y siempre en último lugar, Borrar canción/episodio. Reutiliza el diálogo `SongDeletionDialog` y la lógica de borrado y reclasificación existentes en `MainActivity.kt`.
- Las etiquetas de ambas acciones se centralizan en `ui/SongActions.kt` y las usa también el menú de cada fila de Biblioteca, de modo que no pueden divergir. En `MichiRoot`, si la pista mostrada en Ahora suena deja de existir (borrada sin siguiente en cola, o reanudación borrada), la pantalla vuelve sola a la pantalla de origen; en el arranque o la recreación sin biblioteca cargada no se cierra. Previews del reproductor actualizadas para mostrar el menú. Versión 1.16.0 (27).
- `SongActionsTest` (3 casos: etiquetas, orden del menú y regla de cierre). `gradlew test lint assembleDebug --offline` con JDK 21: BUILD SUCCESSFUL, 108 pruebas por variante (debug, release y validation), cero fallos, lint sin errores.
- Debug 1.16.0 (27) instalada en el OPPO Find X9 Pro con `adb install -r`: Success, 132 canciones y reanudación conservadas. Capturas reales de Ahora suena en Medianoche: botón ⋮ alineado con la flecha de minimizar y menú abierto con «Marcar como podcast» y «Borrar canción» en rojo.
- Límites: no se confirmó ningún borrado sobre la biblioteca real de Aina (el diálogo es el ya validado en MMA-035) ni se observó en dispositivo el cierre automático al desaparecer la pista. Durante la comprobación la reproducción avanzó y arrancó sin orden de ADB (varias canciones seguidas con Repetir una activo y un panel de Bluetooth del sistema apareció en pantalla), compatible con uso manual del móvil o con un dispositivo conectado; se dejó de interactuar con el teléfono para no interferir. La captura `docs/screenshots/player.png` es anterior y aún muestra el gato en la cabecera. No publicado; el Pixel no se actualizó.

## 2026-10-20 — 1.15.0: la pantalla no se apaga en Letra

- Aina pide, para su OPPO Find X9 Pro, que la pantalla no se apague en modo letras. Añadido `lyrics/LyricsScreenAwake.kt` con `keepScreenOnForLyrics(lyricsOpen, playing)` y, en `MichiRoot` de `MainActivity.kt`, un `DisposableEffect` que añade `FLAG_KEEP_SCREEN_ON` a la ventana de la actividad solo mientras Letra está abierta con una canción sonando, y lo retira al pausar, al volver atrás o al cambiar de pestaña. Decisión: en pausa vuelve el apagado normal del sistema para no gastar batería; cambiar la regla es una línea del helper.
- El vídeo de YouTube conserva su propia bandera en su diálogo; no se tocan servicio, notificación ni otras pantallas. Versión 1.15.0 (26).
- `LyricsScreenAwakeTest` (3 casos). `gradlew test lint assembleDebug --offline` con JDK 21 (`%USERPROFILE%\.jdks\jbr-21.0.11`; el JBR 25 de Android Studio falla con Gradle 8.13): BUILD SUCCESSFUL, 105 pruebas por variante, cero fallos, lint sin errores.
- Aina autoriza la depuración USB del OPPO Find X9 Pro durante la tarea. `adb install -r` de la debug 1.15.0 (26) con la firma local: Success, datos conservados (131 canciones y reanudación visibles). Verificado con `dumpsys window`: `mHoldScreenWindow` apunta a MainActivity con Letra abierta y audio sonando, es `null` al pausar, vuelve al reanudar y es `null` al salir a Ahora suena. Capturas revisadas de Letra (sin letra guardada) y Ahora suena en Medianoche.
- Límites: la navegación por ADB avanzó la cola (quedó Laura non c'è de Nek en pausa en lugar de It's My Life); no se esperó el apagado de 30 s ni se probó con pantalla de bloqueo o letra sincronizada real. Archivos temporales del móvil borrados. No publicado; el Pixel no se actualizó.

## 2026-09-20 — Corrección del fondo y las notificaciones de Niagara

- Aina rechaza el fondo inicial y precisa textura sin gato. Generado y aplicado `branding/wallpapers/medianoche-textura-oppo.png`: papel mate azul noche con matiz rosa discreto, sin dibujos. El primer diseño queda como histórico rechazado.
- Desactivado Productividad → Respuestas rápidas, con las dos confirmaciones nativas de Niagara. Interruptor leído como desactivado; controles multimedia, calendario y clima conservados. Sin cambios en permisos ni canales de notificaciones de Android.
- Verificados Telegram sin cuerpo de mensajes, diez favoritos completos y reproductor en pausa. El aviso de Telegram sigue en la barra de estado. Persistencia tras relanzar Niagara comprobada; apagado restaurado y leído como 30.000 ms.
- Tema y copia final guardados en Descargas y en `tmp/oppo-michi-setup/`, sin enviar ni publicar. Nombres y recuperación en OPPO_NIAGARA_MICHI.md. No se cambia código ni se entrega otra APK.

## 2026-09-20 — Niagara del OPPO personalizado con Michi

- Aina solicita inicio fluido y minimalista, elige Medianoche y rosa y conserva los favoritos. Creado y aplicado fondo propio, tema guardado con contornos blancos y etiquetas visibles, cabecera elevada y tamaño de iconos reducido para ver los diez accesos con controles multimedia.
- Instalado Michi Iconos y asignado gato rosa transparente a Michi Música; añadido al final conservando los nueve favoritos y su orden de edición. No se altera el código de la aplicación.
- Verificados icono, composición real, apertura de Michi, regreso al inicio, navegación alfabética y persistencia tras relanzar Niagara. Animaciones conservadas y apagado original restaurado a 30 segundos. Sin afirmación de mejora de FPS ni pruebas de todos los estados de ColorOS.
- Copias anterior/final y tema exportado guardados en el teléfono y en `tmp/oppo-michi-setup/`, excluido de Git. Fondo y prompt en `branding/wallpapers/`; [ficha de configuración y límites](OPPO_NIAGARA_MICHI.md).

## 2026-09-20 — Michi 1.14.1 instalada en OPPO Find X9 Pro

- Aina habilitó la depuración USB del OPPO y ADB confirmó conexión autorizada. El teléfono no tenía Michi instalada; no era el Pixel de las validaciones anteriores.
- Instalada la APK debug preparada con la firma original, SHA-256 `741dfd6c48d380cfc5379b020225ade73e432e708ea70a8407e345b5d38217c0`. Verificados hash y firma antes de `adb install -r`, resultado Success. Android confirma versión 1.14.1, código 25.
- Apertura de MainActivity con `am start -W`, Status ok; proceso presente y registro de fallos filtrado por PID vacío. Pantalla apagada/bloqueada durante la comprobación: no se afirma revisión visual ni prueba de reproducción en OPPO. No se eligió carpeta ni se migraron datos desde el Pixel.
- Instalación solicitada completada, sin desinstalar ni borrar datos. Actualización del Pixel y publicación no realizadas. Evidencia local privada en `tmp/install-1.14.1/`; comprobaciones de compilación en la entrada siguiente.

## 2026-09-20 — Actualización 1.14.1 preparada con la firma original

- Aina solicita instalar Michi en el móvil conectado. La clave local existente `%USERPROFILE%\.android\debug.keystore` coincide con el certificado de la app personal registrado previamente; resuelto el bloqueo de firma del 17 de septiembre sin copiar ni regenerar claves.
- Comprobado el SHA-256 de la APK validada contra el esperado por `install_packaged_1_14_1.ps1`; preparada y verificada la actualización con la firma original en `tmp/install-1.14.1/resultado/Michi-Musica-1.14.1-actualizacion.apk`.
- `gradlew test lint assembleDebug --offline`: BUILD SUCCESSFUL; 102 pruebas por variante, cero fallos/errores (tareas de pruebas al día). Sin cambios en código de producto.
- Instalación pendiente: ADB devuelve lista vacía, también fuera del entorno restringido. Solicitada reconexión del teléfono. No se ha instalado ni borrado nada en el dispositivo. Al reconectar, comprobar la firma instalada y actualizar conservando datos; no publicar como parte de esta solicitud.

## 2026-09-17 — 1.14.1 validada en Pixel, actualización pendiente por firma

- Reutilizada la autorización ADB existente: clave persistente predeterminada, sin generar claves ni revocar permisos. Aina desbloquea el móvil; comprobados visualmente DEX y el rechazo de El Anticristo en la app personal. Guía INSTALACION_ADB actualizada para comprobar el estado vigente y distinguir ADB, bloqueo de pantalla y firma de APK.
- `validate_ivoox_podcasts.ps1` completado en Pixel, salida 0 e IVOOX COMPLETE: servicio real reintenta un recibo `unavailable` de El Anticristo, obtiene el audio completo, valida 10.262 s, guarda mediante SAF y clasifica Podcast. Descargados muestra 171:02; Media3 reproduce en segundo plano y responde a pausa. Sin escucha humana completa.
- Capturas del estado rechazado sembrado en la variante aislada: Medianoche y Rosa al 130 %, mensaje y Reintentar legibles, accesibles al desplazar y sin solapamientos observados con controles comunes. Diseño comparado con la ficha RSS; no rediseñadas otras pantallas.
- Regresión RSS completa aprobada: SUITE COMPLETE, RECOVERY COMPLETE y NEWS COMPLETE, incluidos cancelación, reintento, cortes HTTP/fallos SAF controlados, cierre de proceso, notificación y Novedades sin duplicados. Actualizada la fecha fija obsoleta del feed sintético y localización de ADB por PATH; código de producción de novedades sin cambios.
- Compilación obligatoria final correcta, 102 pruebas por variante y lint sin errores. Retirada solo la variante de validación con sus audios; escala de texto 1.0 y apagado 60.000 ms restaurados. Catálogo personal idéntico byte por byte (SHA-256 `b449c0887e250079d522e6a53d4eb1976b3f93a89f66b4578b1f7a0ca918bf14`); Creep permanece pausado en 163.894 ms.
- La app personal sigue 1.14.0: falta la clave de firma anterior para instalar 1.14.1 sin perder datos. ADB ya está operativo y no bloquea esta tarea. Solicitada la ubicación del ordenador/copia anterior; no se desinstaló la app personal. No publicada. Evidencias y límites en CORRECCION_IVOOX_1_14_1.md.

## 2026-09-17 — 1.14.1: corrección de descargas públicas iVoox/DEX

- Aina pide revisar los podcasts que fallan con muestras/no disponibles, usando DEX como ejemplo. Confirmado con red real que los enclosures RSS entregan recortes, pero la acción pública de descarga de iVoox proporciona completos DEX 10x02 (7.880,568 s; 126.090.043 bytes) y «Lo que no debería estar ahí» (3.187,670 s; 51.003.977 bytes). Duraciones verificadas con ffprobe sobre temporales locales; no se redistribuye audio. [Diagnóstico y límites](CORRECCION_IVOOX_1_14_1.md).
- Nuevo `IvooxPodcastAudio`: consulta la acción pública por el identificador del enclosure después de volver a validar el RSS; exige enlace HTTPS del mismo episodio. Referer de la página pública solo para el host inicial, sin enviarlo a otros hosts en redirecciones. Sin cuentas/cookies, cambios del catálogo ni dependencias nuevas. URLs temporales resueltas de nuevo en cada intento y no persistidas. Guardado SAF, límites, filtro de pago y comprobación de duración conservados.
- La fila de un episodio `unavailable` vuelve a ofrecer Reintentar, también para registros de 1.14.0. Mensaje de duración corregido: recibir un audio corto no prueba que el completo no exista. Texto informativo de iVoox actualizado en el componente existente; recorrido, tema y otras pantallas conservados.
- `test lint assembleDebug :app:assembleValidation --offline` **correcto**: 102 pruebas en cada variante debug/release/validation, cero fallos y cero omitidas. Lint app: cero errores/14 advertencias; iconpack: cero errores/3 advertencias. Ocho pruebas nuevas para iVoox. APK debug y de validación generadas; código 25, versión 1.14.1. SDK/target 36 y dependencias sin cambios.
- Entorno del equipo anterior no disponible: reutilizado JDK 17 local y caché Gradle, preparado SDK 36/Build Tools 35.0.0 en `tmp/build-tools/`, ajustado únicamente `local.properties` ignorado por Git. El antiguo JDK 21 de la guía no existe en este equipo; no se cambió el bytecode 17 del proyecto.
- Prueba nativa **pendiente**: ADB indica `unauthorized`. Arnés y `scripts/validate_ivoox_podcasts.ps1` compilados para reintentar un rechazo anterior, guardar DEX completo por SAF y comprobar audio/clasificación/limpieza en el paquete aislado. No ejecutados ni instalada la corrección. Comparación de código con la ficha RSS conserva estructura; falta observar mensajes/Reintentar en Medianoche/Rosa al 130 % y completar regresión nativa.
- **Firma incompatible comprobada** con apksigner: la APK debug anterior de `dist/` tiene certificado SHA-256 `0b86c34ddf201fb57a3d1622b7f6ff6d160ee450d91f620a7e6e63bf1130d300`; la nueva, `038146f913d78e734caa9b50dd4cf7c45325dd214e078d8dbdc0beb94318ff3c`. No se encontró la antigua `debug.keystore` en el árbol local de proyectos. Recuperarla del equipo anterior antes de actualizar la app personal; no desinstalar ni borrar datos. No publicada.

- Comprobación posterior solicitada por Aina: ADB ya autorizado, Pixel bloqueado. Leído catálogo privado sin modificarlo: Días Extraños tiene 210 episodios/40 excluidos y tres descargas `unavailable` («Sectas 3.0», «El Anticristo tiene wifi» y «Las Noticias Extrañas… 10x01»). Firma de APK extraída del teléfono coincide con la debug anterior. Verificado también en escritorio el completo de «El Anticristo tiene wifi»: 10.262,126 s y 164.195.265 bytes. Arnés ajustado para ese episodio por defecto y compilación obligatoria repetida correctamente. Sigue pendiente desbloquear pantalla, ejecutar pruebas nativas y recuperar la clave anterior para instalar sin perder datos.

## 2026-09-07 — 1.14.0 publicada

- Aina autorizó explícitamente publicar la APK 1.14.0 y sus cinco adjuntos; resuelto el bloqueo de autorización registrado abajo.
- [1.14.0](https://github.com/seoutopico/michi-musica-android/releases/tag/v1.14.0) publicada como estable y latest, sin borrador ni prerelease. Tag sobre `ba3ff3a5646aceb332e5ad1ed6d7ae91e10e66a6`, integración de PR #3.
- Los seis adjuntos remotos coinciden por nombre, tamaño y SHA-256 con los archivos locales: APK oficial, APK de iconos, sumas, certificado público y dos archivos de fuentes. No se publicaron copias privadas ni la APK debug.
- El Pixel ya conserva la 1.14.0 debug final instalada y verificada sin pérdida de datos. Documentación de continuidad y ficha actualizadas; cierre completado.

## 2026-09-07 — 1.14 integrada; publicación pendiente de autorización explícita

- PR #3 integrado en `main` (`ba3ff3a5646aceb332e5ad1ed6d7ae91e10e66a6`). Debug final ya instalada y comprobada; APK oficial y cinco adjuntos preparados.
- La revisión automática rechazó crear la release con archivos: consideró que actualizar Git no autorizaba publicar este payload. Se solicitó autorización explícita a Aina. No se subió ni publicó la 1.14; la estable pública sigue siendo 1.13.0. La instalación y las pruebas completadas no quedan pendientes por ese bloqueo.

## 2026-09-07 — Cierre nativo e instalación de 1.14.0

- Batería del temporizador completada y repetida tras ajustes: 15/30/45 minutos con reloj inyectado sobre ExoPlayer real; pausa y guardado exactamente al vencer, sustitución/desactivación, seek/velocidad/pausa sin reiniciar plazos. Servicio real: fin de episodio antes de siguiente y repetición, cambio a música y pausa en segundo plano.
- Revisión real Medianoche/Rosa con texto al 130 %. Hoja abierta completa para mostrar 45 minutos sin rozar la navegación. Corregidos controles deshabilitados tras recrear un podcast pausado en 0:00 con temporizador activo; contador conservado al cambiar de tema/escala. Selección de plazo, Fin del episodio y Desactivado comprobadas por UI.
- Debug final 1.14.0 (24) instalada sin desinstalar, siete archivos privados idénticos antes/después y última escucha original conservada en pausa. Retirada únicamente la variante de validación y sus audios sintéticos; escala 1.0 y apagado de 60 segundos restaurados.
- `test lint assembleDebug :app:assembleValidation assembleRelease --offline`: 94 pruebas por variante, lint sin errores/16 advertencias previas. APK oficial 56.910.615 bytes, SHA-256 `12a9b2e4b5770dd0c0cfcead732aec5fbef0060aa3231032bfa53291f950a950`; firma oficial conservada. Debug instalada: `cea1dd2e824893618459979a2eb43a1dba9d4529fe5520e0b1580ccdd9478ca4`.
- Los plazos de minutos se aceleraron en la batería; fin de episodio y segundo plano se probaron con tiempo real. No se afirma verificación de 45 minutos bajo Doze o pantalla bloqueada. Publicación preparada como último paso.

## 2026-09-07 — Temporizador de podcasts 1.14 en desarrollo

- Opciones Desactivado, Fin del episodio, 15, 30 y 45 minutos desde Ahora suena, en una hoja inferior con el tema existente. Botón discreto con reloj y contador en el color de acento; controles musicales conservados.
- Reloj monotónico en el servicio de reproducción, independiente de la actividad. Al vencer pausa y guarda posición; fin de episodio usa la pausa nativa de ExoPlayer. Cambio a música, fin de cola o destrucción del servicio cancelan el temporizador. CPU mantenida durante la reproducción para su funcionamiento con pantalla apagada.
- Versión 1.14.0, código 24. `test lint assembleDebug :app:assembleValidation assembleRelease --offline` correcto, 94 pruebas por variante y lint sin errores/16 advertencias previas. Arnés nativo con audios sintéticos preparado; pendiente ejecutar y revisar las vistas con el Pixel desbloqueado antes de instalar o publicar.

## 2026-09-06 — 1.13.0 publicada

- [Release estable 1.13.0](https://github.com/seoutopico/michi-musica-android/releases/tag/v1.13.0) publicada y marcada latest; GitHub confirma `isDraft=false`, `isPrerelease=false`. PR #2 integrado en `main`, commit `14cf9d743581f0d717b3bdf705690654550cc56e`.
- Los seis adjuntos (APK oficial, iconos sin cambios, sumas, certificado público y fuentes/manifest) coinciden en tamaño y SHA-256 remoto con los archivos locales. Se publicó la APK final corregida, hash `f5c970efe295e1360be731bcab5bba43650b2e04144d9ef8c32843af8c7c7151`; no la compilación preliminar de la primera prueba.
- Pixel con debug final 1.13.0, datos conservados, canal solicitado seguido y orden por publicación comprobado. Ningún archivo ni registro personal de las nuevas comprobaciones se publicó.

## 2026-09-06 — Cierre nativo de YouTube y orden de programas 1.13.0

- Canal real de Aina: 15 entradas públicas con fecha, duplicado canónico rechazado y actualización sin novedades falsas. Cancelación real limpia temporales; reintento guarda MP3 decodificable de 60:45 por SAF y lo clasifica como Podcast. Reproducción comprobada desde Descargados.
- La primera descarga reveló un JSON de yt-dlp de más de 9 MB, rechazado por el límite del comprobador. Corregido para pedir únicamente los metadatos necesarios tanto antes como después de extraer el audio; repetición completa correcta. Sin eliminar la verificación de identidad, disponibilidad pública o duración.
- Toda la regresión RSS pasó en la variante aislada: cancelaciones, reintentos, fallos controlados de HTTP/SAF, cierre real del proceso, recuperación y aviso que abre Novedades sin duplicados. Validación visual Medianoche y Rosa con texto al 130 %, conservando componentes de producción.
- Debug 1.13.0 (23) instalada con siete archivos privados idénticos byte a byte inmediatamente tras instalar. Canal solicitado añadido desde la app personal; ocho programas observados en orden descendente por publicación, Novedades con ocho entradas dentro de 72 horas y última escucha anterior en pausa conservada. No se añadieron audios de prueba a la carpeta personal. Variante aislada retirada, escala 1.0 y apagado de 60 segundos restaurados.
- `test lint assembleDebug :app:assembleValidation assembleRelease --offline` final correcto: 89 pruebas por variante y lint sin errores/16 advertencias previas. APK oficial 56.877.486 bytes, SHA-256 `f5c970efe295e1360be731bcab5bba43650b2e04144d9ef8c32843af8c7c7151`, firma oficial conservada. Debug instalada: `5576cbfed233db8244d872d5929a64a62790dec97e50497ac5520c91090258ee`. Publicación preparada para el último paso.

## 2026-09-06 — Ampliación de Podcasts a canales de YouTube

- Corrección del alcance señalado por Aina: Añadir podcast acepta también canales de YouTube, incluido el enlace con `/videos`, resueltos a una identidad estable sin duplicados. Consulta de publicaciones recientes mediante Atom público; las novedades mantienen 72 horas desde publicación.
- Tus programas pasa de orden alfabético a última publicación descendente, común para RSS y YouTube; fechas futuras o ausentes no adelantan un programa.
- Descarga de audio público como MP3 mediante el motor existente, verificación del canal/disponibilidad/duración, cancelación del proceso y guardado SAF con diario. No se usan cuentas ni se obtiene contenido exclusivo; el vídeo público puede ser un extracto editorial.
- Código 23, versión 1.13.0 en preparación. `test lint assembleDebug :app:assembleValidation assembleRelease --offline` correcto: 89 pruebas por variante, cero fallos; lint app sin errores/16 advertencias previas. Firma oficial conservada. Validación nativa, instalación y publicación pendientes del Pixel desbloqueado; 1.12.0 sigue siendo la entrega publicada hasta completar este cierre.

## 2026-09-06 — 1.12.0 publicada

- [Release estable 1.12.0](https://github.com/seoutopico/michi-musica-android/releases/tag/v1.12.0) publicada tras completar la batería nativa y actualizar el Pixel conservando datos. PR #1 integrado en `main`, commit de integración `668568d6b5c4311b885c2ad5b1aefac08a45f5f2`.
- Seis adjuntos comprobados por nombre, tamaño y SHA-256 de GitHub: APK oficial de música, iconos sin cambios, SHA256SUMS, certificado público y fuentes/manifest de youtubedl-android. APK oficial 56.870.366 bytes, SHA-256 `4970776e55aad37306fc12376ffbc0e0041b2710e1ad3af5808eb8e049e87c5e`; misma firma oficial que 1.11.1. GitHub confirma `isDraft=false`, `isPrerelease=false` y versión latest 1.12.0.
- Capturas de Podcasts visibles en la galería del README de `main` y en el PR. No se publicaron los registros personales de validación. La firma debug del Pixel se conserva para mantener preferencias, permisos y catálogo.

## 2026-09-06 — Cierre nativo de 1.12.0 completado

- Batería aislada completa en Pixel desbloqueado, script con salida 0: seguimiento, cancelación activa/en cola/tardía/durante commit, reintento, corte HTTP y fallos SAF controlados, interrupción del proceso y recuperación. Aviso de exactamente una entrada nueva, apertura de Novedades, actualización sin duplicados, marcas vistas y desactivación del trabajo comprobados. Informe local `tmp/podcast-regression/report.txt`.
- Corregida la transición entre fases del arnés al reutilizar Android la actividad y la comprobación de texto acentuado en PowerShell. Sin cambios adicionales de producción: las APK firmada/debug conservan los hashes registrados abajo.
- Debug final instalada con `adb install -r`. Preferencias, catálogo de audio y podcasts seguidos idénticos byte por byte antes y después de instalar. Captura real inspeccionada de Novedades: tres episodios publicados los días 4, 5 y 6, sin entradas anteriores; última escucha en pausa conservada. La actualización automática había detectado una nueva entrada real de Días Extraños.
- Variante de validación y audios sintéticos retirados. Tiempo de apagado original de 60 segundos verificado. MMA-039 completado; quedan los límites generales documentados de Doze, bloqueo/Bluetooth y otros dispositivos, sin presentarlos como probados. APK oficial preparada y firma verificada, lista para el paso de publicación.

## 2026-09-06 — Primera ejecución de la regresión aislada

- Pixel reconectado. Corregidos dos detalles del arnés: Android exige DocumentsProvider exportado y protegido con MANAGE_DOCUMENTS; el script debe esperar la creación asíncrona del informe sin abortar en PowerShell. La actividad de validación mantiene la pantalla activa mientras está visible. Sin cambios de código de producción ni de la APK oficial preparada.
- Comprobados en Android: seguimiento inicial, cancelación durante transferencia, reintento con WAV idéntico y clasificación SAF, cancelación después de terminar, cancelación durante commit y cancelación de un elemento en cola conservando el activo.
- Batería incompleta: el Pixel seguía bloqueado y Android rechazó un nuevo inicio del servicio. El registro mostró el mensaje de recuperación de inicio de descarga; no se atribuye a un corte HTTP probado. Solicitado desbloqueo, sin modificar ni eludir el bloqueo. Continuar ejecutando el script completo con el Pixel desbloqueado. Las APK de producción no se han reinstalado ni publicado en este paso.

## 2026-09-06 — Límite de novedades y preparación del cierre de 1.12.0

- Aina define novedad como un episodio con un máximo de 3 días desde su publicación. Novedades filtra una ventana móvil de 72 horas; fechas futuras/ausentes y entradas anteriores quedan fuera. Siguiendo conserva el catálogo completo. Contadores, marcas y avisos respetan la misma regla. La interfaz recalcula al volver a primer plano y al caducar un episodio; el aviso tiene caducidad.
- Corregida la cancelación tardía: no cambia un registro ya completado ni elimina un documento cuya finalización atómica ha terminado. La cancelación de un elemento pendiente comprueba de nuevo si la cola ha avanzado durante la escritura del registro.
- `test lint assembleDebug :app:assembleValidation assembleRelease --offline`: **BUILD SUCCESSFUL en 2m 41s**. **82 pruebas por variante** (debug, release y validation), sin fallos ni errores; lint app conserva 0 errores/16 advertencias. Tras ampliar la prueba de identidad y el arnés, repetidos `test :app:assembleValidation` (21 s) y compilación de validación (4 s), correctos.
- APK oficial preparada en `dist/1.12.0/Michi-Musica-1.12.0-arm64.apk`: SHA-256 `4970776e55aad37306fc12376ffbc0e0041b2710e1ad3af5808eb8e049e87c5e`. Firma verificada, misma huella oficial que 1.11.1. Debug actualizada: `dist/Michi-Musica-1.12.0-debug-arm64.apk`, SHA-256 `d838f36bebc819a958a759ecad4bfafc3a892cb24be6da1ad5f234d1445c1443`.
- Batería nativa aislada en `app/src/validation/` y `scripts/validate_podcasts.ps1`; [alcance y ejecución](VALIDACION_PODCASTS.md). Simula respuestas de red y proveedor SAF para probar servicios reales sin tocar biblioteca personal. Verificado que el arnés no aparece en los DEX de release. **Compilada, aún no ejecutada**: el Pixel pasó de bloqueado a desconectado durante la preparación. Las pruebas nativas anteriores siguen siendo las registradas en la entrada inicial, no se atribuyen a estos últimos cambios.
- **Cierre pendiente de reconectar el Pixel:** ejecutar el arnés, corregir cualquier fallo que revele, instalar la debug final conservando datos y comprobar Novedades con la regla de 72 horas. La APK oficial todavía no se ha publicado y `main` conserva la versión anterior.

## 2026-09-06 — Capturas públicas de Podcasts RSS

- A petición de Aina, añadidas tres capturas reales de la validación de 1.12.0 en Pixel: Siguiendo en Medianoche, Siguiendo en Rosa al 130 % y episodios con estados de descarga en Rosa. La galería principal del README muestra ahora la sección RSS; se conserva la captura antigua como referencia histórica.
- Galería ampliada y procedencia enlazadas desde README y la ficha de Podcasts. Imágenes inspeccionadas antes de publicar; sin modificar píxeles ni incluir los demás registros privados de validación. Verificados archivos, referencias y correspondencia con los originales. Cambio documental, sin cambios de app ni nueva APK.

## 2026-09-06 — 1.12.0: programas RSS y descargas públicas

- Aina autoriza seguir podcasts, consultar publicaciones y descargar episodios sin contenido de pago, conservando el diseño de Michi. Biblioteca/Podcasts incorpora Siguiendo · Novedades · Descargados, con componentes del tema, cabecera y navegación existentes. No se cambia el reproductor ni las colas de música/podcasts.
- RSS público HTTPS, programas persistentes, novedades por identidad y marcas vistas independientes de la escucha. Actualizar manualmente, comprobación periódica cada seis horas aproximadas y avisos opcionales. Añadir valida antes de seguir; quitar conserva audios/progreso. No hay cuentas, pagos ni entrada de credenciales.
- Descargas manuales mediante servicio en primer plano: cola, progreso, cancelación, reintento, archivo temporal privado y copia SAF con nombre disponible. No se hace visible un documento `.part` en Biblioteca. Validación de pista de audio y duración; las posiciones siguen usando el servicio de reproducción existente. Catálogo privado y snapshot atómico; sin edición de etiquetas.
- Filtros de mecenas/fans/pago, adelantos/tráilers identificados y metadatos de acceso de pago. Límites de XML/red, DTD/entidades externas deshabilitados y rechazo de URLs locales/privadas o con credenciales. Portadas en caché muestreada; nuevas conexiones y permisos documentados en PRIVACY.md.
- Datos reales: el parser Kotlin admite 209 de las 250 entradas del RSS de Días Extraños y excluye 41 exclusivas. El cliente HTTPS Kotlin obtiene HTTP 200/audio-mpeg para la muestra pública. **No equivale a 209 audios completos verificados:** la muestra «Sectas 3.0» anuncia 540 s pero entrega 126,354 s según ffprobe; la comprobación de duración rechaza ese recorte. RSS de Sergio Parra: HTTP 403, audio no validado. Límites completos en PODCASTS_RSS_1_12.md.
- `gradlew test lint assembleDebug --offline`, JDK 21: **BUILD SUCCESSFUL en 1m 12s**. **80 pruebas debug y 80 release**, sin fallos ni errores (25 nuevas). Lint app: **0 errores/16 advertencias**, las mismas advertencias preexistentes; iconpack conserva 0 errores/3 advertencias. No se actualizan SDK ni dependencias. Previews de producción compiladas para Siguiendo/Novedades/vacío y Rosa con texto grande.
- APK debug 1.12.0 (22), firma debug verificada con apksigner: `dist/Michi-Musica-1.12.0-debug-arm64.apk`. SHA-256: `76017e59c7291f8521c3f444de8c8c41ef2f68ffcdf3d10c2a7a507b920a08ca`. Los artefactos de dist no se versionan.
- **Instalada en Pixel 7 mediante actualización, sin borrar datos.** Corrección nativa del campo RSS: desactivar autocorrección para evitar espacios en el dominio. Verificados seguimiento/búsqueda de Días Extraños, rechazo del recorte, descarga completa NASA por SAF, clasificación y metadatos, reproducción en segundo plano y recuperación de posición en pausa tras reiniciar. Revisadas capturas reales en Medianoche y Rosa con texto al 130 %. JobScheduler acepta la ejecución forzada; avisos opcionales siguen desactivados.
- Retirados programa y audio NASA de validación; Días Extraños queda seguido. Catálogo personal idéntico y última escucha restaurada. Los 112 archivos originales inventariados de la raíz conservan ruta, tamaño y fecha; sin audio de prueba ni temporales. Restaurados tema y ajustes de pantalla. Ficha PODCASTS_RSS_1_12.md detalla evidencias y límites: cancelación/reintento/interrupción, permisos/espacio, avisos futuros, Doze y pantalla bloqueada siguen pendientes en MMA-039. No publicada como release estable.

## 2026-09-05 — 1.11.1: controles de Niagara y biblioteca conservada

- Reproducido el rechazo de Play de la tarjeta de Niagara: Android filtraba `bitpit.launcher` por visibilidad de paquetes y Media3 registraba «Package … doesn’t exist» / `COMMAND_PLAY_PAUSE not being available`. Se declara visibilidad de servicios `NotificationListenerService`, según la [guía de Android](https://developer.android.com/training/package-visibility/declaring). Se mantiene la comprobación de controladores de confianza; sin permiso para consultar todas las aplicaciones.
- Comprobados mediante toques reales en Niagara: Play, Pausa, Siguiente y Anterior, conservando la pausa al cambiar de pista. No confundir estas pruebas con enviar teclas multimedia mediante ADB.
- Arranque con insets configurados antes de dibujar y espera del primer fotograma hasta hidratar la caché, siguiendo la [recomendación de Android para datos locales de inicio](https://developer.android.com/develop/ui/views/launch/splash-screen). Se evita enseñar una ventana vacía durante esa lectura breve.
- Catálogo privado persistente y en memoria, asociado a la carpeta SAF. Se hidrata antes de componer Biblioteca para evitar el parpadeo de biblioteca vacía. Consulta única de hijos de la carpeta y reutilización de etiquetas por URI, nombre, fecha y tamaño; lectura completa solo de audios nuevos/modificados o con datos de cambio desconocidos. «Releer música» fuerza una lectura de etiquetas existentes. No se editan metadatos ni se sube audio.
- Validación nativa incremental: WAV propio añadido detectado (110 → 111 canciones), cambio de duración de 0:02 a 0:03 detectado al reabrir y borrado mediante el diálogo de Michi.
- Borrar retira también la entrada de caché. La cola activa solo se reconcilia tras una lectura completa válida, nunca contra una caché provisional o una lectura fallida. Caché versionada, escritura atómica y recuperación por relectura si falta o está dañada. Cuatro pruebas nuevas de persistencia Unicode, biblioteca vacía, invalidación y rechazo de caché truncada/incompatible.

- APK debug 1.11.1 (21) instalada con `install -r`. Apertura fría final medida por Android: 1.205 ms y 1.214 ms, con catálogo de 110 canciones disponible en la primera vista; carátulas siguen cargándose de forma asíncrona. No es un benchmark general para otros móviles/proveedores.
- Inventario original de audio idéntico tras limpiar el WAV; carpeta, listas y apariencia comparadas y conservadas. Caché privada de 31.990 bytes, sin fixture; lectura directa desde shell denegada. Configuración de pantalla restaurada. 55 pruebas debug y 55 release sin fallos; lint sin errores.

- Compilación final `test lint assembleDebug assembleRelease --offline`: BUILD SUCCESSFUL en 2m 47s. Firma oficial verificada; APK SHA-256 `7c4f799993848c6097fa95a8ea67b4258a70aefcf4848a3965123a5070dc5c6e`. Lint: app 0 errores/16 advertencias; iconpack 0 errores/3 advertencias.

## 2026-09-05 — Validación final de 1.11.0 en Pixel y corrección de reanudación al borrar

- Pixel autorizado y desbloqueado: Música/Podcasts y clasificación reversible probadas con dos WAV propios. A conserva 0:52 y B 1:49 usando Anterior/Siguiente; B conserva 2:17 tras cerrar el proceso y abrir de nuevo, sin autoplay. Navegar por Música, Listas y una lista de 17 canciones mantiene la cola de podcasts. Azar de Música crea su propia cola y Siguiente cambia de pista estando en pausa.
- A termina en segundo plano, queda Escuchado y B recupera su posición; al seleccionar A finalizado empieza desde cero. Control de pausa del sistema comprobado. Cancelar borrado conserva el archivo; borrar B retira su referencia y conserva A seleccionado; borrar el actual pausa antes de cambiar de audio.
- Hallazgo nativo corregido: al borrar el episodio actual, Media3 seleccionaba el siguiente en cero aunque tuviera progreso. `episodeTransitionPosition` recupera su posición también en transiciones REMOVE, respetando posiciones explícitas y episodios finalizados. Dos pruebas nuevas. Verificado en APK final al borrar el primer y el último episodio de colas de dos: el audio restante queda pausado en su 12:41 guardado.
- Dos descargas MP3 reales del vídeo oficial de Blender «Caminandes 3: Llamigos» (SkVqJ1SGeL0), una a Música y otra a Podcasts; elección anterior recordada después de reinstalar debug. La segunda crea `(1)` y la primera mantiene exactamente su SHA-256. Categorías verificadas en el catálogo. Material de prueba libre: [publicación de Blender y licencia Creative Commons](https://vimeo.com/153608970); no se redistribuyen los MP3.
- `test lint assembleDebug assembleRelease --offline`: BUILD SUCCESSFUL en 5m 29s, JDK 21. 51 pruebas debug y 51 release sin fallos; lint app 0 errores/16 advertencias, iconpack 0 errores/3 advertencias. Firma release verificada. APK final SHA-256 `bbb58b8f448446fb0a44c3b70e8dbce3299a6f7de0c81992a4d02b2b911369ae`.
- Catálogo privado existente: lectura directa desde shell denegada por Android; no equivale a una prueba de intrusión de todos los componentes. Revisión de seguridad conserva sus límites de dependencias, actualizador, Bluetooth y proveedores.
- Eliminados solo WAV/MP3 de prueba mediante los diálogos de la app. Comparación del inventario original: mismos nombres, tamaños y fechas; sin datos de prueba en catálogo. Carpeta, listas, apariencia y última escucha originales conservadas. Pantalla restaurada a su configuración previa. Capturas reales nuevas de Música/Podcasts revisadas; instrucciones de continuidad reforzadas para otras personas o IA.


## 2026-09-05 — Michi Música 1.11.0: Música y Podcasts

- Aina aprueba la propuesta de separar podcasts. Selector Música/Podcasts en Biblioteca, sin añadir destinos inferiores ni cambiar el lugar del mini reproductor. Filas de episodios con estado Sin empezar/Continuar/Escuchado.
- Guardar MP3 pide Música o Podcasts y recuerda la última elección confirmada. Clasificación de la URI exacta creada, sin mover archivos ni editar sus etiquetas. Opciones Marcar como podcast / Marcar como música en los audios existentes.
- Las listas resuelven todos los archivos y después omiten podcasts sin contarlos como ausentes. Música, su búsqueda y Azar quedan separados de los episodios. Navegar entre secciones o listas no reemplaza la cola activa; comenzar un episodio crea su cola y desactiva Azar/Repetir.
- Posición por episodio en preferencias locales, guardada desde PlaybackService cada cinco segundos, al pausar y cambiar de audio. Siguiente/Anterior y avance automático recuperan posiciones. Episodios finalizados comienzan desde cero al volver a seleccionarlos. Borrar un audio limpia su clasificación/progreso.
- Si se reclasifica el audio actual, continúa con una cola de un solo audio para no mezclar categorías. La clasificación se conserva al actualizar y volver a la misma URI; desinstalar o borrar datos la elimina. Se mantiene lectura directa de carpeta, sin recursión. Especificación en `BORRADO_Y_PODCASTS.md`.
- Pruebas: 49 debug y 49 release sin fallos. Seis nuevas pruebas del catálogo cubren persistencia independiente, reclasificación reversible, borrado aislado, destino de descarga y límites de reanudación.
- `test lint assembleDebug assembleRelease --offline`, JDK 21: BUILD SUCCESSFUL en 6m 26s tras declarar el opt-in de `PositionInfo.mediaItem` exigido por lint. App: 0 errores/16 advertencias; iconpack: 0 errores/3 advertencias. Firma release v2 RSA 3072 verificada, mismo certificado oficial.
- Instalada debug 1.11.0 (código 20) final en Pixel conservando datos. La jerarquía nativa muestra Biblioteca con Música/Podcasts, las 110 canciones originales más dos WAV de prueba y mini reproductor pausado. El dispositivo se bloqueó antes de reclasificar o probar reproducción: esos recorridos NO están validados aún. Se retiraron únicamente los dos WAV propios y se restauró el ajuste de pantalla original. No se borraron audios del usuario.
- APK firmada preparada `Michi-Musica-1.11.0-arm64.apk`, SHA-256 `681a8d164752c2572426d61f4bb87295e6ea7c25eccdf13b335b489f195525a6`. Publicación preparada como borrador hasta completar la comprobación nativa; última release pública estable: 1.10.1.

## 2026-09-05 — Michi Música 1.10.1: borrar canciones

- Menú de tres puntos en las filas de Biblioteca, también dentro de una lista importada. Duración en la línea secundaria para reservar espacio al menú.
- Borrar canción pide confirmación con título, archivo y alcance. Cancelar conserva el audio; la operación muestra progreso y errores con reintento. Solo elimina el archivo de audio seleccionado directamente dentro de la carpeta SAF autorizada. No modifica los Markdown ni borra letras asociadas.
- Tras éxito, retira todas las referencias de la cola, actualiza biblioteca/listas y descarta la reanudación del audio eliminado. Si es la pista actual, pausa antes de retirarla; no inicia otra automáticamente.
- `test lint assembleDebug assembleRelease --offline`, JDK 21: BUILD SUCCESSFUL. 43 pruebas debug y 43 release sin fallos; lint app 0 errores/16 advertencias. Firma release verificada con apksigner.
- Instalada debug 1.10.1 (código 19) en Pixel 7 conservando datos. Prueba con WAV silencioso creado expresamente: Cancelar conserva el archivo; confirmar lo elimina y vuelve de 111 a 110 canciones. Segunda prueba con audio de tres minutos en reproducción: borrado confirmado, siguiente pista pausada en 0:00 y archivo ausente. Solo se borraron los archivos de prueba; se conservan las 110 canciones originales. Pendientes proveedores con errores/permisos y casos ampliados de cola: MMA-035.
- APK oficial `Michi-Musica-1.10.1-arm64.apk`, SHA-256 `2d68ef2beea05a17302bae668c0d4cd843a5d0ce7d126378bb5b017f996fb7fa`.
- Aina plantea separar podcasts de YouTube de la música normal. Propuesta registrada en `BORRADO_Y_PODCASTS.md`: Música/Podcasts dentro de Biblioteca, destino al guardar, clasificación de audios existentes, colas separadas y posición por episodio. No implementada en esta versión.


## 2026-09-05 — Aclaración de las funciones de YouTube en README

- Sustituida la frase ambigua «Ver no descarga un MP3» por dos funciones explícitas: Ver vídeo reproduce dentro de la app y Guardar MP3 descarga el audio a la carpeta de música para escucharlo sin conexión. Cambio documental; la descarga sigue disponible y no cambia la APK.

## 2026-09-05 — Michi Música 1.10.0: identidad y publicación comunitaria

- Publicados [repositorio público](https://github.com/seoutopico/michi-musica-android) y [release v1.10.0](https://github.com/seoutopico/michi-musica-android/releases/tag/v1.10.0): APK firmadas, sumas SHA-256, certificado público y archivo upstream. GitHub confirma reporte privado de vulnerabilidades habilitado.

- Petición de Aina: adaptar el icono al diseño aprobado, crear variantes para Niagara, abrir el código y distribuir una APK instalable, documentar todas las funciones y el desarrollo con IA, y revisar la seguridad.
- Icono adaptativo Medianoche con capa monocroma. SVG/PNG editables y generador en el repositorio. Nuevo módulo Michi Iconos 1.0.0 con tres variantes y sin permisos.
- Corregida lectura sin límite de letras/Markdown, sustitución destructiva de MP3 al descargar, temporales compartidos y acceso indiscriminado a la sesión. Copias de app desactivadas y HTTP explícitamente deshabilitado. Revisión y riesgos restantes en `REVISION_SEGURIDAD.md`.
- Firma privada de publicación separada de debug y excluida de Git. Manifiestos finales revisados: release no depurable, sin ShowcaseActivity; iconpack sin permisos. Ambas APK verificadas con apksigner (v2, RSA 3072).
- `test lint assembleDebug assembleRelease --offline` correcto con JDK 21: 40 pruebas debug y 40 release, sin fallos. Lint de app: 0 errores/16 advertencias; iconpack: 0 errores/3 advertencias.
- Instaladas debug 1.10 sobre la versión anterior e Iconos release 1.0.0 en Pixel 7. Biblioteca real de 110 canciones, carátulas, lista de 17 canciones, reproductor, seek pausado a 1:11 y cambio Rosa/Medianoche revisados. A petición posterior de Aina, las capturas públicas utilizan su biblioteca real; Letra conserva texto ficticio. Estas capturas no completan la batería de funciones del backlog.
- Niagara reconoce el paquete instalado y su asignación a Michi. Selector nativo con tres variantes comprobado; aplicada Medianoche a la app sin modificar los iconos de las demás aplicaciones. Búsqueda real de YouTube con ocho resultados y miniaturas confirmada en 1.10.
- README público con descarga, requisitos Android 8+/ARM64, funciones, capturas, licencia GPL-3.0, atribución de IA con dirección humana y guías de instalación/contribución. Añadidas privacidad, seguridad, licencias externas, guía Niagara, continuidad y plantilla CI con acciones fijadas a SHA. GitHub rechazó subir el workflow por falta de alcance OAuth `workflow`; se conserva en `docs/ci/` y no se da por ejecutado.
- APK oficial `Michi-Musica-1.10.0-arm64.apk`, código 18, SHA-256 `3ef74fd943a9e112f871a566d23973ad68da1c9549420c40bf8fa14e1c288404`. Iconos `Michi-Iconos-1.0.0.apk`, SHA-256 `6edabf8a97b249ec505af5fd9e80b27c586ef69c3740239541950dea6a288589`.

## 2026-09-05 — Michi Música 1.9.1: imagen del vídeo

- Diagnóstico en WebView: reproducción en marcha pero iframe y body con altura cero. Tamaño explícito con dimensiones numéricas del viewport; reajuste al rotar/cambiar tamaño y al regresar de pantalla completa, sin recrear el vídeo.
- `test lint assembleDebug --offline` correcto: 36 pruebas por variante sin fallos, lint sin errores. Instalación de APK 1.9.1 confirmada y vídeo visible dentro de Buscar. Pantalla completa y vuelta observadas durante el diagnóstico aplicando la corrección en vivo; la regresión completa final permanece en MMA-029.
- APK de desarrollo 1.9.1, código 17, 70.929.877 bytes. SHA-256 `449102102D1587A8C86652669FE27DDF609CDDCD6E12660031DEDD4289666F26`.

## 2026-09-05 — Michi Música 1.9.0: vídeo en Buscar y separación inferior

- Aina pide reproducir vídeos de YouTube dentro de Buscar, sin descargarlos, y abrirlos a pantalla completa. Ver vídeo sustituye a Escuchar en los resultados; Guardar MP3 conserva su acción independiente. Se retira la extracción de URL para la antigua preescucha de audio.
- Reproductor oficial integrado con WebView y HTML local: controles de YouTube, título, cerrar, posición de sesión, estados de carga/error, reintento y salida a YouTube si no se puede insertar. No se añaden SDK ni dependencias. Identidad Referer/origin derivada de la app, IDs validados, sin títulos/consultas interpolados en HTML; acceso a archivos/contenido desactivado y puente limitado a eventos.
- Pantalla completa mediante la vista entregada por WebChromeClient, salida con Atrás o botón, orientación horizontal temporal y restauración al salir. Orientación/tamaño gestionados sin recrear la actividad. Vídeo y música local se pausan mutuamente; vídeo pausado al salir de Buscar o pasar a segundo plano.
- Petición visual: HomeNavigation incorpora 8 dp de aire, divisor fino y 4 dp antes de las pestañas. Se aplica también en Ahora suena y cuando no hay mini reproductor.
- Documentación y continuidad actualizadas; especificación en `docs/VIDEO_1_9.md`. Letra y Siguiente en Azar conservan sus pendientes nativos anteriores.
- Validación final: `test lint assembleDebug --offline`, JDK 21, BUILD SUCCESSFUL en 1m 4s. 36 pruebas en debug y 36 en release, sin fallos/errores; lint 0 errores y 17 advertencias. Cuatro pruebas nuevas cubren validación de entradas del HTML, identidad/restauración sin autoplay, tiempos inválidos y mensajes de inserción restringida.
- APK final `app/build/outputs/apk/debug/Michi-Musica-1.9.0.apk`, versión 1.9.0, código 16, 70.931.205 bytes; SHA-256 `BEBD01EA74BDDB09E5EAD371972F95C1AE25CE62F97FF145E5F650660818398D`.
- ADB recuperó autorización y se instalaron/abrieron compilaciones de prueba 1.9 conservando datos. Se observó Buscar con Ver vídeo, separación del menú y apertura del contenedor integrado. Capturas locales `tmp/device-review/video-opening.png` y `video-loaded.png`; no prueban reproducción. El usuario navegaba durante la revisión; después el móvil se bloqueó y finalmente desapareció de ADB. La instalación de la APK final falló con `no devices found`; queda instalada una compilación de prueba anterior de 1.9. No se verificaron vídeo en reproducción, pantalla completa ni la interacción nativa completa: MMA-029.

## 2026-09-05 — Guía de continuidad para personas e IA

- Añadida `docs/CONTINUIDAD.md` y enlazada desde README y AGENTS: dirección aprobada, criterios de jerarquía/espaciado/navegación, alcance cancelado de metadatos, mapa de código, aprobaciones por pantalla, validación y orden de reanudación.
- Marcadas las propuestas y aperturas anteriores como históricas para evitar recuperar decisiones descartadas. Aclarado JDK 21 para ejecutar Gradle frente al objetivo de bytecode 17.
- Último estado observado del Pixel: detectado por ADB como `unauthorized`; sigue pendiente la prueba nativa de Letra y Siguiente 1.8. No se da por resuelta por el mensaje «listo».
- Cambio exclusivamente documental; no modifica la APK 1.8.0 ni sus resultados de pruebas.

## 2026-09-05 — Michi Música 1.8.0: Letra y Siguiente en Azar

- Aina aprueba el reproductor y pide Letra. Durante ese trabajo comunica que Siguiente queda apagado con Azar. Se incorpora la corrección a ambos controles de la app y a la reanudación con avance.
- El avance continúa el orden existente y, al agotar una ronda en Azar, vuelve al primer elemento de esa permutación. No repite dentro de la ronda ni vuelve a sortear cada pulsación. Con una sola pista no ofrece otra. Conserva reproducción/pausa y el fin secuencial normal.
- Nueva Letra: cabecera serif, versos abiertos y línea activa destacada. Seguimiento automático que se detiene al arrastrar, Seguir canción y salto a un verso con tiempos. Mini reproductor inferior conservado.
- Búsqueda en vista separada con campos de consulta, resultados informativos, vista previa y Guardar esta letra. Menú secundario para buscar otra letra o quitar la guardada con confirmación. Los campos no editan metadatos de audio.
- Estados de carga, búsqueda, escritura y error; sesión de operaciones ligada a canción/carpeta. Se verifica el borrado de letras y se escribe la nueva antes de retirar la versión del otro formato. Ningún audio se modifica.
- Seis previews reales con datos ficticios en `LyricsPreviews.kt`; detalles y límites en `docs/LETRAS_1_8.md`. SDK y dependencias conservados.
- Validación: `test lint assembleDebug --offline`, JDK 21, BUILD SUCCESSFUL; 32 pruebas en debug y 32 en release sin fallos. Incluye tres pruebas nuevas de avance y final de ronda. Lint: 0 errores, 17 advertencias.
- APK `app/build/outputs/apk/debug/Michi-Musica-1.8.0.apk`, 70.899.025 bytes; SHA-256 `7FEBA7C422DAF411C2651F1B65639F47AD84358A60926CA6A13B1967742E1F03`. Versión 1.8.0, código 15. `adb install -r` y arranque de actividad correctos en Pixel 7.
- El dispositivo se desconecta después de la instalación y antes de revisar Letra y probar Siguiente. No se da por verificado el renderizado ni la interacción nativa de esta entrega; pendiente MMA-028.

## 2026-09-05 — Michi Música 1.7.0: reproductor completo

- Aina aprueba Listas y pide continuar con el player. Ahora suena usa carátula real, título serif, márgenes de 24 dp y reproducción/pausa dominante. Azar, Repetir y Letra tienen iconos Material y etiquetas; se elimina Más opciones sin acción.
- Carátula adaptada al espacio disponible con lectura de hasta 1024 px, sin modificar imágenes ni metadatos. Marcador felino cuando no hay carátula. Contenido desplazable en poca altura o con texto aumentado.
- Progreso fino con control circular y área táctil nativa; posición de arrastre independiente del reloj y salto al soltar. Preparación y error de reproducción con reintento explícitos. El mismo MediaController y servicio conservan reproducción, cola y controles del sistema.
- Cinco previews en `PlayerPreviews.kt` y documentación en `docs/PLAYER_1_7.md`. SDK y dependencias sin cambios.
- Validación final: `test lint assembleDebug --offline`, JDK 21, BUILD SUCCESSFUL. 29 pruebas por variante debug/release sin fallos, incluidas tres pruebas nuevas de cálculo y límites de seek. Lint: 0 errores, 17 advertencias.
- APK `app/build/outputs/apk/debug/Michi-Musica-1.7.0.apk`, 71.027.069 bytes; SHA-256 `92BC33E28D1E09A41844A9269E1981F99F13FE7303BD66732D1D5EE25E2A2F71`. Versión 1.7.0, código 14. Instalación con `adb install -r` y arranque correctos en Pixel 7.
- Tras desbloquear el Pixel, revisada la APK final con Alegria de Cirque du Soleil: carátula real cargada, barra fina, tiempos, controles y tres destinos inferiores visibles sin solapamientos. Apertura desde el mini reproductor y regreso a Listas observados con escucha pausada en 0:06. Captura final en `tmp/device-review/player-final-loaded.png`. Aina está navegando durante la revisión; no se interrumpe esa interacción ni se da por verificado el arrastre o todos los controles en dispositivo. Validación ampliada en MMA-027.

## 2026-09-05 — Michi Música 1.6.0: Listas sigue el estilo aprobado

- Aina aprueba Buscar y pide continuar con Listas. Nueva pantalla con emblema felino, título serif, márgenes de 24 dp y acción Añadir lista. Toda tu música queda separada de Tus listas por un divisor discreto.
- Filas abiertas con composición de carátulas existentes, nombre, recuento y señal explícita de selección actual. Solo la selección lleva fondo tonal y línea lateral. Las referencias ausentes se muestran como información secundaria.
- Estados de carga y colección vacía, contenido desplazable y cabecera adaptable. El mini reproductor y la navegación inferior siguen siendo los componentes comunes. Tocar una lista abre sus canciones en Biblioteca; Toda tu música restaura la colección completa.
- Resúmenes de listas calculados en E/S sobre una copia de la biblioteca; se conservan las primeras cuatro canciones para las carátulas. Importador y archivos sin modificaciones.
- Cinco previews en `ListsPreviews.kt`, componentes en `ui/ListsHome.kt`; recorrido y límites en `docs/LISTAS_1_6.md`. SDK y dependencias sin cambios.
- Validación: `test lint assembleDebug --offline` con JDK 21, BUILD SUCCESSFUL; 26 pruebas en debug y 26 en release, sin fallos. Lint: 0 errores y 17 advertencias.
- APK `app/build/outputs/apk/debug/Michi-Musica-1.6.0.apk`, 70.826.677 bytes; SHA-256 `1526C2D9859E468B69BDB2F1738A60D24F1B679BAB9E28B7DA39DC8230463667`. Versión 1.6.0, código 13, instalada mediante `adb install -r` en Pixel 7.
- Tras desbloquear el Pixel, revisada la captura nativa de Listas: composición de cuatro carátulas reales para Electrónica: de menos a más, 17 canciones, acceso a Toda tu música con 105 canciones y reproductor inferior. Al abrir la lista se verifica Biblioteca con sus 17 canciones y Ver toda. Evidencias en `tmp/device-review/lists-new.png` y `list-open.xml`. Aina continúa probando otras pantallas; no se fuerza una pantalla final ni se considera completada la validación ampliada de MMA-025.

## 2026-09-05 — Michi Música 1.5.0: Buscar sigue la portada aprobada

- Aina aprueba Biblioteca en el Pixel y pide continuar con Buscar. Nueva pantalla con cabecera felina, título serif, márgenes de 24 dp, campo amplio y acción Buscar en YouTube. Filas sin tarjetas, miniaturas reales, título/canal/duración y acciones Escuchar / Guardar MP3.
- Estados de carga, falta de resultados, error con reintento, preparación, descarga y guardado junto a la acción correspondiente. El teclado permite enviar la consulta. El mini reproductor inferior conserva su posición y representa la música local.
- El estado y las operaciones de Buscar pertenecen al contenedor común: se conservan consulta y resultados al cambiar de pestaña. La preescucha se pausa al salir o iniciar audio local, y pausa el audio local al iniciarse o reanudarse. No se garantiza la continuidad de descargas tras destruir la actividad.
- Corregido un fallo observado durante la revisión: el filtro de Biblioteca retenía la lista vacía del primer escaneo porque su clave era una lista mutable. Ahora observa sus cambios y muestra las canciones al terminar la carga.
- Seis previews de producción en `SearchPreviews.kt`; recorrido, referencias y límites en `docs/BUSCAR_1_5.md`. SDK y dependencias sin cambios; iconos Material atribuidos en `docs/licenses`.
- Validación final: `test lint assembleDebug --offline` con JDK 21, BUILD SUCCESSFUL. 26 pruebas por variante debug/release sin fallos; lint 0 errores y 17 advertencias.
- APK `app/build/outputs/apk/debug/Michi-Musica-1.5.0.apk`, 70.912.505 bytes; SHA-256 `6850C9C2E21E1200657DF1F7423DECE14D8964EE79B9A87650257A89E9348D65`. Versión 1.5.0, código 12, instalada con `adb install -r` en Pixel 7.
- Capturas nativas: entrada Medianoche, carga y ocho resultados reales de Debussy con miniaturas. Verificado regreso Biblioteca → Buscar con consulta/resultados conservados y escucha local pausada en las mismas coordenadas. Verificada carga de 105 canciones en Biblioteca tras la instalación. Evidencias locales en `tmp/device-review/`.
- Preescucha real comprobada: Preparando → Escuchando/Pausar; al salir a Biblioteca y regresar a Buscar vuelve a Escuchar, con la música local aún pausada. Se deja Buscar abierto con resultados. No se ejecuta una descarga de prueba; validación ampliada en MMA-024.

## 2026-09-05 — Portada 1.4.0 instalada y revisada en Pixel 7

- Actualización mediante `adb install -r` correcta, conservando los datos. Confirmados `versionCode=11` y `versionName=1.4.0`; actividad abierta correctamente.
- Revisadas capturas nativas de Biblioteca en Rosa y Medianoche: 104 canciones, carátulas reales, cabecera, filas, mini reproductor pausado y tres destinos visibles, sin solapamientos en la captura.
- Comprobado el cambio a Listas y Buscar y el regreso a Biblioteca: la canción pausada y las coordenadas del mini reproductor se mantienen. Seleccionada Medianoche desde Ajustes para dejar visible la dirección aprobada.
- Evidencias locales en `tmp/device-review/`. La validación ampliada de reproducción, permisos, teclado, texto aumentado y TalkBack sigue pendiente en MMA-023.

## 2026-09-05 — Michi Música 1.4.0: portada aprobada

- Implementada la referencia aprobada `docs/mockups/reinicio/01-apertura-medianoche.png`: Biblioteca con cabecera felina, título serif, búsqueda local, filas sin tarjetas y carátulas existentes en los archivos. Sin carátula se muestra un marcador felino; no se editan metadatos ni se buscan imágenes externas.
- Mini reproductor inferior compartido con la última escucha pausada o la sesión activa. Abrir la aplicación no inicia audio. La restauración espera a la fuente y al orden correctos de la cola; la carga inicial no borra la sesión en segundo plano. Azar empieza por el primer elemento del orden aleatorio para recorrer la ronda.
- Avisos de permiso con acción, estados de carga y vacío, iconos Material, áreas táctiles de 48 dp, márgenes de contenido de 24 dp e insets del sistema y teclado. Medianoche por defecto sin sobrescribir una preferencia Rosa guardada.
- Previews actuales: `app/src/debug/java/com/ainalluna/michimusica/ui/LibraryHomePreviews.kt`. Reutilizan los componentes productivos; estados Medianoche, sin escucha previa, texto aumentado y Rosa. Detalles en `docs/PORTADA_1_4.md`.
- Versión `versionCode` 11, `versionName` 1.4.0; SDK y dependencias conservados.
- Validación final: `test lint assembleDebug --offline` con JDK 21, BUILD SUCCESSFUL. 26 pruebas en debug y 26 en release, sin fallos. Lint: 0 errores y 17 advertencias; informe en `app/build/reports/lint-results-debug.html`.
- Artefacto: `app/build/outputs/apk/debug/Michi-Musica-1.4.0.apk`. SHA-256 `2D2EEF900784FBA9937F6886C632F3F040D37E6D92AA29DD5E23C9A9F669A08D`.
- Sin dispositivo ni emulador conectado: instalación y revisión visual nativa pendientes en MMA-023. El mockup aprobado es una imagen conceptual, no una captura del resultado Compose. Las demás pantallas siguen pendientes de revisión individual en MMA-022.

## 2026-09-05 — Reinicio visual en formato de imagen

- A petición de Aina se descartan las direcciones visuales anteriores como referencia de trabajo. Los archivos permanecen únicamente como historial.
- Se cambia a exploración de una sola pantalla de apertura mediante generación de imagen de alta fidelidad. La imagen es un concepto visual, no una captura de la aplicación ni una implementación validada.
- Se conserva el alcance funcional: canciones accesibles al abrir, reproducción persistente y navegación Biblioteca · Buscar · Listas. Sin trabajo de metadatos.

## 2026-09-05 — Alternativa B de apertura para comparar estructura

- La revisión A de apertura no se considera validada: su composición se percibe igual al diseño previo.
- B propone una entrada a la colección con emblema felino, Ver canciones y Azar, conservando el reproductor inferior. Navega al listado en el prototipo y permite volver. Añade un toque para elegir una canción específica; no se declara superior sin evaluación.
- Dos previews B en `AperturaMichi.kt` y lámina `docs/mockups/apertura/coleccion-b.svg`; compilación debug Kotlin aprobada con JDK 21. Sin cambios productivos ni trabajo de metadatos.

## 2026-09-05 — Revisión pantalla a pantalla: apertura habitual

- Nueva propuesta independiente en `AperturaMichi.kt`: Biblioteca con jerarquía tipográfica, filas sin tarjetas, filtro local y reproductor inferior continuo. Cuatro previews para regreso pausado, reproducción, ausencia de escucha anterior y texto aumentado.
- Se toma provisionalmente la apertura habitual como escenario. Los destinos externos a esa pantalla están identificados como simulaciones de maqueta, sin diseñar nuevas capas en esta revisión.
- Lámina vectorial y PNG inspeccionada en `docs/mockups/apertura`; criterio, referencias, alcance y limitaciones en su README. El PNG es un render del SVG, no una captura Compose.
- `:app:compileDebugKotlin --offline` aprobado con JDK 21. Render de Compose y validación de interacción en dispositivo pendientes; app productiva y metadatos sin cambios.

## 2026-09-05 — Revisión de propuesta: continuidad del reproductor

- Se elimina la tarjeta superior Continuar escuchando de los mockups: la última canción pausada y la reproducción activa comparten el mini reproductor inferior en Biblioteca, Buscar y Listas.
- Se añade posición simulada compartida con Ahora suena y control compacto en Letra; seleccionar una canción nueva reinicia la posición. Primera apertura y biblioteca sin historial no inventan una selección.
- Catorce previews, incluidas Biblioteca sin escucha previa y Listas con escucha pausada. Se documentan referencias de Apple Music, Spotify y HIG, razonamiento de usuario y recorrido de revisión en `docs/PROPUESTA_MOCKUPS_UX.md`.
- Alcance: propuesta debug; la app productiva no se modifica. Compilación y revisión visual se registran en el documento de propuesta; MMA-021 y MMA-022 continúan pendientes.

## 2026-09-05 — Propuesta de mockups para revisión en Android Studio

- Doce previews Compose en `app/src/debug/java/com/ainalluna/michimusica/ui/proposal/MichiProposal.kt`: apertura, Biblioteca, Buscar, Listas, detalle, reproducción, letras, Medianoche, carpeta vacía y texto aumentado.
- Navegación interactiva simulada con datos de ejemplo; propuesta aislada en debug, sin alterar el comportamiento de la app instalada.
- Análisis y especificación en `docs/PROPUESTA_MOCKUPS_UX.md`; revisión visual e implementación pendientes en MMA-021 y MMA-022.
- Validación: `:app:compileDebugKotlin --offline` aprobado con JDK 21. El JBR 25 de Android Studio no inició correctamente este Gradle. No se entrega APK ni se da por verificado el renderizado de previews.

## 2026-09-05 — Michi Música 1.3.2: ancho correcto del menú

- Causa confirmada mediante captura del Pixel: al ocultar el mini reproductor, el `Column` del `bottomBar` medía la navegación por su ancho mínimo; las opciones se solapaban y Buscar quedaba invisible.
- Corrección: el contenedor de la barra inferior ocupa siempre el ancho completo, también en Ahora suena y Letra.
- Versión: `versionCode` 10 y `versionName` 1.3.2.
- Validación: `test lint assembleDebug` aprobado; instalada en el Pixel 7 y verificada mediante captura y jerarquía de UI con las tres opciones visibles a ancho completo.
- Artefacto: `app/build/outputs/apk/debug/Michi-Musica-1.3.2.apk`, 70.566.612 bytes, SHA-256 `662831A0EBED1254CB6270355CDFACB4EC042E86DBFFA1B9466908F2B9818B03`.

## 2026-09-05 — Michi Música 1.3.1: navegación persistente en reproducción

- Corrección: Ahora suena y Letra permanecen dentro del `Scaffold` principal, por lo que el menú **Música · Buscar · Listas** está visible y operativo también en ambas capas.
- Letra: el acceso **Ver letra** se sitúa inmediatamente bajo el título y el artista para que no pueda quedar desplazado fuera de pantalla.
- Previews: las variantes Rosa y Medianoche de Ahora suena muestran en Android Studio la misma navegación inferior que tendrá el teléfono.
- Versión: `versionCode` 9 y `versionName` 1.3.1.
- Validación: `test lint assembleDebug` aprobado; instalada y abierta correctamente en el Pixel 7 conservando los datos.
- Artefacto: `app/build/outputs/apk/debug/Michi-Musica-1.3.1.apk`, SHA-256 `6F2F76C3A8E446E5B98BB30AE2DE68637877799F6F76C95939DB1B2605408EE8`.

## 2026-09-04 — Michi Música 1.3.0: rediseño fiel al escritorio

- Navegación: la estructura definitiva pasa a **Música · Buscar · Listas**. Ahora suena y Letra son capas contextuales de la canción, no destinos principales.
- Inicio: preparar la cola ya no hace aparecer un reproductor falso. El mini reproductor solo se muestra después de elegir una pista, reanudarla o existir una sesión activa real.
- Continuidad: se guardan canción, posición y fuente de la cola. **Continuar** aparece en Música y recupera el punto exacto únicamente al tocarlo; abrir la app nunca inicia audio por sí solo.
- Listas: las playlists Markdown autorizadas se conservan como colección, muestran su resumen y pueden alternarse con toda la biblioteca sin copiar ni modificar canciones.
- Identidad: nueva traducción móvil del Michi de escritorio con superficies cálidas, ilustración felina, controles centrales, skins Rosa y Medianoche y lenguaje directo.
- Buscar: YouTube mantiene búsqueda interna, preescucha y guardado MP3, pero queda explicado como una fuente externa y separado del buscador local de Música.
- Regresión: se añadieron pruebas para los estados del mini reproductor y los límites de reanudación.
- Versión: `versionCode` 8 y `versionName` 1.3.0.
- Validación: `test lint assembleDebug` aprobado con JDK 21. La comprobación visual y funcional en el Pixel 7 continúa pendiente en `MMA-012`.
- Artefacto: `app/build/outputs/apk/debug/Michi-Musica-1.3.0.apk`, 70.566.904 bytes, SHA-256 `9D0980452D6290A31B4E9DF20F29A70ECB7CA086BD1E79B94465916CC6CB49C0`.

## 2026-09-04 — Reinicio del análisis UX Android

- Objetivo: descartar los mockups y decisiones visuales anteriores y reconstruir la propuesta desde las funciones reales de Michi Música.
- Limpieza: se eliminaron `docs/mockups/android`, el paquete `ui/mockups` y la propuesta UX anterior. La interfaz productiva se devolvió a su estado funcional previo; no queda un rediseño parcial.
- Análisis: se revisaron la aplicación principal de Windows, la implementación Android, la arquitectura Media3, playlists Markdown, YouTube, letras y guías actuales oficiales de Android y Apple.
- Hallazgo principal: el mini reproductor inicial aparece porque la cola preparada en el índice 0 se interpreta como una pista elegida; la futura UI debe separar ambos estados.
- Propuesta corregida tras validación con Aina: Música · Buscar · Listas como destinos; Ahora suena y Letra como capas contextuales. Se autoriza añadir Continuar escuchando, historial local y una colección real de playlists Markdown.
- Referencia: la interfaz de escritorio y sus mockups son la dirección visual; Android será una adaptación muy fiel, retirando solo controles propios de una ventana y delegando el volumen al sistema.
- Archivo: `docs/ANALISIS_UX_DESDE_CERO.md`.
- Verificación: `:app:compileDebugKotlin --offline` aprobado con JDK 21. No se generó una APK nueva porque esta fase no implementa comportamiento.

## 2026-09-04 — Michi Música 1.2.1: navegación siempre visible

- Corrección visual: se eliminan los mosaicos de carátula provisionales porque no representan portadas reales y ocupaban demasiado espacio.
- Ahora suena: la cabecera felina queda compacta y título, artista, progreso, controles y acceso a Letra permanecen dentro de la pantalla.
- Navegación: Biblioteca, Buscar y Letra son pantallas reales dentro del mismo `Scaffold`; dejan de abrir diálogos que ocultaban el menú inferior.
- Consistencia: la navegación inferior también permanece visible en Ahora suena.
- Versión: `versionCode` 7 y `versionName` 1.2.1.
- Validación: `test lint assembleDebug` aprobado; instalación pendiente porque el Pixel dejó de aparecer en ADB.

## 2026-09-04 — Michi Música 1.2.0: rediseño UX/UI móvil

- Arquitectura: la pantalla única se reorganiza en Biblioteca, Buscar y Letra mediante una navegación inferior estable.
- Reproducción: se añaden un mini reproductor persistente y una pantalla Ahora suena; ambas vistas comparten el mismo `MediaController` y no duplican la cola.
- Primera apertura: nuevo onboarding con una única acción para elegir carpeta, formatos compatibles y explicación de privacidad.
- Biblioteca: búsqueda, contador, fuente activa, relectura, carpeta y playlists quedan agrupados; las filas incorporan mosaicos de carátula provisionales, duración y estado de reproducción.
- Apariencia: Rosa Serena es el tema predeterminado y Medianoche Focus conserva la misma estructura desde Ajustes.
- Accesibilidad: controles frecuentes con áreas táctiles de 48 dp y descripciones semánticas para las acciones principales.
- Compatibilidad: se conserva Storage Access Framework, reproducción Media3 en segundo plano, Azar sin repeticiones, Repetir, letras, YouTube y descarga local.
- Versión: `versionCode` 6 y `versionName` 1.2.0.
- Validación: `test lint assembleDebug` aprobado; prueba visual, gestual y de funciones externas en Pixel 7 pendiente en `MMA-012`.

## 2026-09-04 — Michi Música 1.1.2: actualización de yt-dlp

- Causa: la APK inicializaba siempre el `yt-dlp` incluido en la dependencia 0.18.1, pero nunca ejecutaba el actualizador de la propia librería. Al superar 90 días, YouTube impedía resolver el audio para **Oír** y **MP3**.
- Resultado: antes de la primera preescucha o descarga se comprueba e instala el canal NIGHTLY de `yt-dlp`; las siguientes acciones reutilizan esa comprobación durante 24 horas.
- Robustez: un `Mutex` evita actualizaciones simultáneas y solo se guarda la fecha cuando la comprobación termina correctamente, por lo que un fallo de red permite reintentarlo.
- Regresión: `YouTubeRuntimeTest` cubre primera ejecución, ventana de 24 horas, vencimiento y cambio hacia atrás del reloj del dispositivo.
- Versión: `versionCode` 5 y `versionName` 1.1.2.
- Pruebas: `test lint assembleDebug --offline` aprobado; 20 pruebas debug sin fallos y lint sin errores bloqueantes.
- Artefacto: `app/build/outputs/apk/debug/Michi-Musica-1.1.2.apk`, 70.477.896 bytes, SHA-256 `0B59AC6318710B9EC496EEB51ABD268E1EBA7F9A723B4C3F0A6A169B4AFE14C3`.
- Verificación del manifiesto: paquete `com.ainalluna.michimusica`, versión 1.1.2 (código 5), mínimo API 26 y objetivo API 36.
- Validación pendiente: instalar en el Pixel y confirmar una preescucha y una descarga reales con conexión; se mantiene en `MMA-012`.

## 2026-09-04 — Michi Música 1.1.1: buscador de YouTube interno

- Objetivo: corregir la primera adaptación Android, que abría YouTube fuera de Michi y descargaba automáticamente el primer resultado en vez de reproducir el flujo del escritorio.
- Resultado: texto devuelve hasta ocho resultados dentro de la aplicación; un enlace directo devuelve solo su vídeo. Cada fila muestra título, canal y duración y ofrece **Oír/Pausa** y **MP3** para ese resultado concreto.
- Reproducción: la preescucha obtiene la URL temporal con `yt-dlp`, pausa la biblioteca local y usa un `ExoPlayer` independiente que se libera al cerrar el panel.
- Descarga: el botón pasa únicamente un identificador de vídeo validado al descargador; se mantiene conversión MP3, progreso y relectura automática de la biblioteca.
- Regresión: `YouTubeInputTest` cubre texto, enlaces cortos, Music, Shorts, dominio externo y rechazo de listas/canales.
- Versión: `versionCode` 4 y `versionName` 1.1.1.
- Pruebas: construcción limpia `clean test lint assembleDebug` aprobada, con 79 tareas ejecutadas y 0 errores de lint.
- Artefacto: `app/build/outputs/apk/debug/Michi-Musica-1.1.1.apk`, 70.475.708 bytes, SHA-256 `3EF1D801F909EE82BDD00E5C2F27C63853CB55DF0AE51F1A77C94D828D886BF8`.
- Entrega: copiada por MTP a `Download` del Pixel 7 y recuperada después para verificar exactamente tamaño y SHA-256 frente al artefacto original.
- Limitación: búsqueda, preescucha y descarga reales continúan pendientes de validación manual en el Pixel dentro de `MMA-012`.

## 2026-09-04 — Michi Música 1.1.0: paridad funcional móvil

- Objetivo: incorporar búsqueda en la lista y trasladar al Pixel las playlists, metadatos, letras y funciones de YouTube de la aplicación de escritorio.
- Biblioteca: filtro por título, artista, álbum o archivo sin distinguir mayúsculas ni acentos; lectura de metadatos y selector de playlists Markdown con vuelta a toda la música.
- Letras: búsqueda en LRCLIB, resultados sincronizados o de texto, guardado y retirada en la subcarpeta `Michi Letras`, seguimiento de la línea actual y límites de 300 KB.
- YouTube: búsqueda o enlace directo, apertura externa y descarga/conversión MP3 local con `youtubedl-android` 0.18.1, QuickJS y FFmpeg. El resultado se copia a la carpeta autorizada y fuerza un nuevo escaneo.
- Seguridad y privacidad: hosts de enlace cerrados a YouTube, `--no-playlist`, trabajo temporal en caché privada, URI de Storage Access Framework y ninguna credencial o ruta de perfil incorporada.
- Regresión: nuevas pruebas para playlists Markdown, parser LRC y entradas de YouTube; se mantienen las de formatos, azar y sincronización de cola.
- Versión: `versionCode` 3 y `versionName` 1.1.0; binarios nativos limitados a ARM64 para el Pixel 7.
- Pruebas: `clean test lint assembleDebug` terminó correctamente tras descargar dependencias y una segunda ejecución offline `test lint assembleDebug` también terminó correctamente. Lint: 0 errores, 12 avisos y 1 sugerencia no bloqueantes.
- Artefacto: `app/build/outputs/apk/debug/Michi-Musica-1.1.0.apk`, 70.451.624 bytes, SHA-256 `B84849F3493FB988B52E6B6D67489F91187F0F8EA28BC33A7C642663B6387B01`.
- Entrega al dispositivo: copiada por MTP a `Download` del Pixel 7 y recuperada después a una carpeta temporal; tamaño y SHA-256 coinciden exactamente con el artefacto original.
- Limitaciones reales: falta probar en el Pixel la interfaz, la consulta LRCLIB, la escritura SAF y una descarga MP3 autorizada; ADB continúa sin autorización. Las carátulas siguen pendientes en `MMA-005`.
- Archivos relevantes: `MainActivity.kt`, `library/*`, `lyrics/*`, `youtube/*`, `AndroidManifest.xml`, `app/build.gradle.kts`, `gradle.properties`, pruebas, README y documentación.

## 2026-09-04 — Michi Música 1.0.1: cola sincronizada al cambiar de lista

- Objetivo: corregir el bloqueo observado en el Pixel cuando se cambiaba de lista y Media3 conservaba la cola anterior.
- Causa: la cola solo se cargaba cuando `mediaItemCount` era cero; volver a seleccionar la misma carpeta tampoco repetía el escaneo porque el URI no cambiaba.
- Resultado: la biblioteca y la cola se comparan por ID y se resincronizan cuando cambia el contenido o el orden. Se conserva canción, posición y reproducción cuando la pista actual sigue presente; elegir de nuevo la misma carpeta fuerza una lectura nueva.
- Regresión: `PlaylistSyncTest` cubre canciones añadidas, cola ya sincronizada y cambio de orden.
- Versión: `versionCode` 2 y `versionName` 1.0.1.
- Pruebas: `clean test lint assembleDebug` terminó correctamente y sin red, con 79 tareas ejecutadas.
- Artefacto: `app/build/outputs/apk/debug/Michi-Musica-1.0.1.apk`, 15.024.395 bytes, SHA-256 `0F77B5683F8EE27035A65D7CCC3F64C399B48BBCF261C1EFA98505A08ACF9242`.
- Entrega al dispositivo: la carpeta local de música se copió a `Almacenamiento interno compartido/musica` con 112 archivos y 609.307.179 bytes; la APK 1.0.1 se copió a `Download` y se recuperó para verificar el mismo SHA-256.
- Limitación: ADB continúa sin autorización, por lo que la instalación de 1.0.1 y la prueba manual del cambio de lista deben realizarse desde el Pixel.
- Archivos: `app/build.gradle.kts`, `MainActivity.kt`, `PlaylistSyncTest.kt`, `README.md`, `docs/ARQUITECTURA.md`, `docs/BACKLOG.md` y este historial.

## 2026-09-03 — Primera APK de desarrollo validada

- Objetivo: completar `MMA-007` y convertir el MVP Android incompleto en un proyecto compilable.
- Compatibilidad: se fijaron `core-ktx` 1.17.0 y `lifecycle-runtime-compose` 2.9.4 para mantener SDK 36 y Android Gradle Plugin 8.13.2; las versiones anteriores exigían SDK 37 y el plugin 9.1.
- Código: se añadió el import ausente de `setContent` y se sustituyó `Context.mainExecutor`, disponible desde API 28, por `ContextCompat.getMainExecutor` para respetar el mínimo API 26.
- Pruebas: `clean test lint assembleDebug` terminó correctamente y sin red, con 79 tareas ejecutadas. Lint informó 0 errores y 7 advertencias no bloqueantes.
- Artefacto: `app/build/outputs/apk/debug/app-debug.apk`, 15.024.395 bytes, SHA-256 `296CB1522FD4D05D10912E2B66C18FA1465A515396B1BF8B43AB270E1D6550F1`.
- Inspección: paquete `com.ainalluna.michimusica`, versión `1.0.0`, mínimo API 26 y objetivo API 36.
- Limitación: Windows y `adb devices -l` todavía no detectaron el Pixel conectado, por lo que no se instaló ni se probó reproducción real, segundo plano, bloqueo o Bluetooth. Continúa pendiente `MMA-002`.
- Archivos: `app/build.gradle.kts`, `MainActivity.kt`, `README.md`, `docs/ARQUITECTURA.md`, `docs/BACKLOG.md` y este historial.

## 2026-09-03 — Primer intento de validación del MVP

- Objetivo: comprobar el proyecto existente con pruebas unitarias, lint y compilación de la APK de desarrollo.
- Entorno comprobado: Android SDK Platform 36 y Build Tools 35.0.0 disponibles; Gradle arrancó correctamente con JDK 17 y una caché temporal, sin introducir rutas de perfil en el proyecto.
- Resultado: la ejecución alcanzó `:app:checkDebugAarMetadata` durante la descarga inicial de dependencias y se interrumpió a petición de la usuaria por la lentitud de la red.
- Estado real: no se ejecutaron completamente `test` ni `lint`, no se compiló el código de la aplicación y no existe `app/build/outputs/apk/debug/app-debug.apk`.
- Continuación: completar `MMA-007`, registrar cualquier corrección necesaria y, después, realizar `MMA-002` en un Pixel 7 real.
- Archivos: `README.md`, `docs/BACKLOG.md` y este historial. No se modificó código fuente.

## 2026-09-03 — MVP Android nativo

- Objetivo: crear un repositorio Android independiente para usar Michi Música en un Pixel 7 actualizado.
- Resultado: proyecto Kotlin/Compose con selector persistente de carpeta, biblioteca local, Media3 en segundo plano, controles del sistema, progreso, navegación, Azar, Repetir y skins Rosa/Medianoche.
- Privacidad: se usan URI concedidos por Android; no hay subida de audio, analítica, credenciales ni permiso general de almacenamiento.
- Pruebas: se añadieron unitarias para formatos admitidos y barajado seguro. La compilación, lint y prueba en dispositivo deben registrarse al ejecutarse.
- Limitaciones: no incluye todavía playlists Markdown, letras, metadatos completos ni búsqueda/descarga desde YouTube.

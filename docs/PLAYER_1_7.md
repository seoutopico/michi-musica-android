# Reproductor — Michi Música 1.7

Continúa la dirección de Biblioteca, Buscar y Listas aprobada por Aina. Carátula real como protagonista, título serif, márgenes de 24 dp y controles con la paleta Medianoche/Rosa.

## Recorrido

- Minimizar reproductor vuelve a la pantalla de origen. La cabecera muestra Ahora suena y la fuente de la colección.
- Carátula cuadrada ajustada al espacio disponible, con lectura de hasta 1024 px. Las filas siguen usando versiones pequeñas. Sin imagen incrustada aparece el marcador felino.
- Título de hasta dos líneas y artista. Barra fina de progreso con control circular, tiempo transcurrido y restante. El área táctil es la del Slider nativo; el salto se aplica al soltar.
- Anterior, reproducción/pausa dominante y Siguiente. Los controles reflejan la disponibilidad de la cola real.
- Azar y Repetir con icono, etiqueta y estado de interruptor accesible. Repetir alterna entre desactivado y repetir una canción, como antes. Letra abre la pantalla existente.

La pantalla completa puede desplazarse con texto aumentado o poca altura. Preparación y error con Reintentar tienen mensajes propios. Se elimina el botón Más opciones que no tenía acción. El servicio de audio no cambia y el mini reproductor reaparece en su posición habitual al minimizar.

## Código y revisión

Componentes en `ui/PlayerHome.kt`, integración en `MainActivity.kt` y carátulas compartidas en `ui/SongArtwork.kt`. Referencia de interacción: [Slider de Compose](https://developer.android.com/develop/ui/compose/components/slider). Iconos Material atribuidos en `docs/licenses`.

Android Studio: Ctrl+Shift+N → `PlayerPreviews.kt` → debug → Split. Cinco previews: Medianoche, texto al 130 % con título largo, Rosa, error y horizontal. Datos y acciones simulados; componente productivo.

`PlayerSeekTest` comprueba fracción a milisegundos, límites, duración no disponible y valores no finitos. Pruebas y revisión nativa registradas en `HISTORIAL_CAMBIOS.md`. Validación ampliada pendiente en MMA-027: TalkBack, fuentes grandes en dispositivo, errores de audio, bloqueo y Bluetooth.

## Menú de opciones — 1.16.0 (MMA-044)

La esquina superior derecha de la cabecera, antes ocupada por el gato decorativo, pasa a ser un botón ⋮ «Opciones de <título>», simétrico con la flecha de minimizar. Abre un menú con **Marcar como podcast** (o **Marcar como música**) y, siempre en último lugar y en color de error, **Borrar canción** (o **Borrar episodio**). Las etiquetas son las mismas que en el menú de cada fila de Biblioteca y viven en `ui/SongActions.kt`. Borrar abre el diálogo de confirmación existente; tras borrar la pista actual, la pantalla muestra la siguiente en pausa o, si no queda ninguna, vuelve a la pantalla de origen. El gato sigue apareciendo en la carátula cuando el archivo no tiene imagen, y en la cabecera solo si la pantalla se usa sin acciones (previews).

Decisión de Aina: este menú es el lugar donde irán entrando futuras opciones de la pista; la acción destructiva se mantiene la última. Para añadir una opción: un `DropdownMenuItem` más en `PlayerMenu` de `ui/PlayerHome.kt` y su callback en `NowPlayingScreen` de `MainActivity.kt`.

Comprobado el 20 de octubre en el OPPO Find X9 Pro (Medianoche): botón visible y menú abierto con los dos elementos. `SongActionsTest` cubre etiquetas, orden y regla de cierre. Pendiente en MMA-035: borrar desde este menú con audios de prueba (actual con siguiente, última de la cola y reanudación). La captura `docs/screenshots/player.png` es anterior a este cambio.

## Estabilidad al cambiar de pista — 1.16.4 y 1.16.5 (MMA-048)

Petición de Aina: al pasar de canción, nada debe moverse. Reglas que se conservan a partir de esta versión:

- El título ocupa siempre la altura de dos líneas, aunque tenga una. Así el artista, la barra de progreso, los tiempos y los controles no cambian de sitio entre canciones.
- «Preparando la canción…» se muestra centrado en la fila de tiempos, que tiene 20 dp fijos; no se inserta ninguna fila y Azar, Repetir y Letra no se desplazan. Una ranura de estado aparte (1.16.4) hizo que la pantalla no cupiera en el OPPO y se desplazara; no volver a añadir filas de estado.
- El aviso de preparación se muestra solo si la espera supera 400 ms (`playerStatus` en `ui/PlayerHome.kt`); un cambio de pista normal no enseña nada. El error «No se puede reproducir esta canción.» con Reintentar en línea se muestra de inmediato y es la única fila que se añade, por ser un estado excepcional en el que hay que actuar.
- Toda la pantalla debe caber sin desplazamiento en un móvil de 360 dp de ancho: la carátula absorbe la altura sobrante (entre 120 y 340 dp) y el resto del contenido suma unos 440 dp (488 con el temporizador de podcasts). Con texto aumentado se admite el desplazamiento.
- La carátula no pasa por el marcador felino en cada cambio: `SongArtwork(holdPrevious = true)` conserva la imagen anterior hasta conocer la nueva y las funde. Si la canción nueva no tiene imagen, aparece el gato. El mini reproductor usa la misma regla; las filas de Biblioteca y Listas no.

Al añadir elementos a esta pantalla, no condicionar la presencia de una fila a un estado pasajero; reservar su espacio y cambiar solo su contenido. Pendiente de observar en dispositivo (MMA-048).

## Mejoras de producto — 1.16.6 (MMA-049)

- **Título y artista** forman un bloque de altura fija (dos líneas de título más el artista). Un título de una línea se centra en el bloque; uno de dos lo llena. La barra y los controles no se mueven.
- **Barra fluida:** el punto avanza de forma continua entre lecturas de posición (cada 500 ms) apuntando a la posición prevista; se coloca de inmediato al arrastrar, en pausa o al retroceder. `progressTarget` en `ui/PlayerHome.kt`.
- **Deslizar la carátula:** izquierda → Siguiente, derecha → Anterior, umbral de 64 dp, solo si la cola lo permite (`swipeTrackAction`). La carátula acompaña el dedo y vuelve. La descripción accesible de la carátula explica el gesto; los botones siguen siendo el camino principal.
- **Dormir** (temporizador) como cuarto elemento de la fila de modos, en música y podcasts (`SleepTimerMode` en `ui/PodcastTimerControl.kt`). Inactivo: «Dormir» («Temporizador» no cabía en un cuarto de fila, aviso de Aina); activo: cuenta atrás o «Al final», en el acento del tema. La hoja y sus etiquetas se adaptan a música («Pausar la música», «Fin de la canción»). La fila de modos no cambia de altura al activarlo. La reserva de altura de la carátula es la misma (440 dp) para música y podcasts.

Pendiente de observar en dispositivo (MMA-049). Previews del reproductor sin revisar tras este cambio.

## Atrás 5 y Adelante 5 en pódcast — 1.18.5 (B-028, B-029, D-012, D-013)

- Con un pódcast sonando, la fila de controles es Atrás 5 · Reproducir/Pausa · Adelante 5, como Apple Podcasts y Spotify (opción A de `mockups/podcasts/propuesta-avanzar-2026-11-06.html`, elegida por Aina). Iconos Material `replay_5` y `forward_5` rellenos (`ic_player_replay_5`, `ic_player_forward_5`), 38 dp dentro de botones de 56 dp, etiquetas accesibles «Atrás 5 segundos» y «Adelante 5 segundos»; se desactivan sin duración conocida. Anterior y Siguiente quedan en el gesto de la carátula y en la notificación.
- Cada pulsación aplica `onSeek(skipSeekPosition(posición mostrada, duración, ±PODCAST_SKIP_MS))`: 5 000 ms, sin bajar de 0 ni pasar del final. Es el recurso contra la publicidad grabada en los episodios; Aina descartó la detección automática (`mockups/podcasts/propuesta-publi-2026-11-06.html`). El «+5 s» de texto de 1.18.4 duró una versión: le pareció «terrible».
- Con música la pantalla no cambia. Pruebas en `PlayerSeekTest` (ambos sentidos, topes, duración desconocida).

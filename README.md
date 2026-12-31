<p align="center"><img src="branding/michi-midnight.png" width="112" alt="Gato de Michi Música"></p>

# Michi Música para Android

Un reproductor sencillo y privado para **tu música y tus pódcast**. Los audios viven en tu móvil. Sin cuentas, sin anuncios y sin servidor propio.

**[Descargar la app](https://github.com/seoutopico/michi-musica-android/releases/latest)** · [Instalar](#instalar) · [Cómo ha crecido](#cómo-ha-crecido) · [Privacidad](PRIVACY.md) · [Contribuir](CONTRIBUTING.md)

## Así es Michi

<p>
  <img src="docs/screenshots/library.png" width="230" alt="Música: cabecera fija, canciones con carátula y mini reproductor">
  <img src="docs/screenshots/player.png" width="230" alt="Ahora suena con una canción: carátula, progreso y los modos Azar, Repetir, Letra y Dormir">
  <img src="docs/screenshots/lyrics.png" width="230" alt="Letra sincronizada con la canción">
</p>
<p>
  <img src="docs/screenshots/podcasts.png" width="230" alt="Podcasts: tus programas, Para escuchar y Novedades">
  <img src="docs/screenshots/player-podcast.png" width="230" alt="Ahora suena con un pódcast: Atrás 5, Adelante 5, Velocidad, Notas y Dormir">
  <img src="docs/screenshots/search.png" width="230" alt="Buscar en YouTube: campo fijo y resultados compactos">
  <img src="docs/screenshots/rose.png" width="230" alt="La misma app con la apariencia Rosa">
</p>

Capturas tomadas en un móvil Android, con la biblioteca real de Aina-Lluna. [Procedencia de cada captura](docs/screenshots/README.md). La app no incluye canciones: las carátulas pertenecen a sus titulares.

## Qué hace

### Tu música

- **Elige una carpeta y escucha.** MP3, WAV, OGG, M4A, AAC, FLAC y OPUS. Michi lee las carátulas y los datos que ya tienen tus archivos.
- **Sigue sonando** con la pantalla apagada o en otra app. Responde a los controles del sistema, de los auriculares y del lanzador.
- **Azar sin repetir:** no vuelve a sonar una canción hasta completar la ronda.
- **Mismo volumen en todas las canciones,** como en Spotify. Michi mide cada audio en el móvil y lo ajusta al reproducir. No modifica tus archivos y se puede apagar en Ajustes.
- **Dormir:** pausa al final de la canción o a los 15, 30 o 45 minutos.
- **Retoma donde lo dejaste.** Abrir la app no arranca la música.
- **Borrar es un gesto:** desliza la fila a la izquierda. Tienes 7 segundos para «Deshacer».
- **Lista larga, manejo corto:** cabecera fija, vuelta arriba de un toque y agarre de desplazamiento rápido con la inicial.

### Tus pódcast

- **Añade un programa por su nombre.** También vale pegar la página de iVoox, el enlace de Apple Podcasts, un RSS o un canal de YouTube.
- **«Para escuchar» y «Novedades»:** lo que ya tienes descargado y lo publicado en los últimos días.
- **Un solo botón por episodio:** descargar, reproducir, pausar o volver a escuchar, según toque.
- **Se escuchan descargados,** sin conexión. Tú eliges qué episodios bajar.
- **Recuerda por dónde ibas** en cada episodio y lo marca como escuchado al terminar.
- **Atrás 5 · Adelante 5** para pasar la publicidad, velocidad de 1× a 2×, notas del episodio y cola con lo siguiente.
- **De YouTube, solo los vídeos largos:** sin Shorts ni clips.

### Buscar, ver y guardar

- **Busca en YouTube** o pega un enlace. Tocar un resultado abre el vídeo dentro de la app, con pantalla completa.
- **Guarda el audio en MP3** en Música o en Podcasts y reprodúcelo desde el mismo botón. No sobrescribe archivos. Conserva solo contenido que tengas derecho a descargar.
- **Búsquedas recientes** a un toque. No salen del móvil.

### Letras, listas y apariencia

- **Letras sincronizadas:** se buscan en LRCLIB, se guardan junto a tu música y se leen sin conexión. Toca un verso para ir a ese momento. La pantalla no se apaga mientras lees.
- **Listas en Markdown:** selecciones que apuntan a tu música, sin duplicar audios.
- **Dos apariencias:** Medianoche y Rosa.
- **Icono para Niagara** y paquete de iconos opcional. [Guía](docs/NIAGARA.md).

### Tus datos

- Los audios no salen del dispositivo.
- Buscar, ver vídeos, descargar, seguir pódcast y consultar letras necesitan internet y hablan con servicios externos.
- Hay funciones opcionales con IA que solo trabajan si pones tu propia clave y pulsas el botón.

Detalle completo en [Privacidad](PRIVACY.md).

## Instalar

**Necesitas:** Android 8.0 o posterior y un móvil **ARM64** (casi todos los actuales). No sirve para móviles de 32 bits ni emuladores x86.

1. Abre [Releases](https://github.com/seoutopico/michi-musica-android/releases/latest) y descarga la APK de **Michi Música (ARM64)**.
2. Ábrela en el móvil. Si Android lo pide, permite instalar desde ese navegador o gestor de archivos. Puedes retirar el permiso después.
3. Abre Michi y elige tu carpeta de música.
4. Opcional: instala `Michi-Iconos-1.0.0.apk` y sigue la [guía de Niagara](docs/NIAGARA.md).

No hace falta cuenta ni Android Studio. Cada versión trae `SHA256SUMS.txt` y la huella del certificado para verificar los archivos. Las actualizaciones oficiales usan la misma firma y se instalan encima conservando tus datos.

**Si vienes de una APK de desarrollo:** su firma es distinta y Android no deja actualizar una sobre otra. Desinstalar la de desarrollo borra sus preferencias y permisos, no tu carpeta de música.

Los fallos se comunican mediante Issues. Los límites conocidos están en el [backlog](docs/BACKLOG.md).

## Cómo ha crecido

Michi empezó en septiembre de 2026 como un reproductor de música local. Cada versión responde a algo que estorbaba al usarla a diario.

| Versión | Fecha | Qué trajo | Descarga |
| --- | --- | --- | --- |
| 1.4 – 1.9 | 5 sept. 2026 | Las pantallas base: Biblioteca, Buscar, Listas, reproductor completo, Letra sincronizada y vídeo dentro de la app. | — |
| **1.10** | 5 sept. 2026 | Primera versión pública. Icono propio y paquete para Niagara. Borrar canciones (1.10.1). | [1.10.1](https://github.com/seoutopico/michi-musica-android/releases/tag/v1.10.1) |
| **1.11** | 5 sept. 2026 | Música y Podcasts separados, con posición guardada por episodio. Controles desde Niagara. | [1.11.1](https://github.com/seoutopico/michi-musica-android/releases/tag/v1.11.1) |
| **1.12** | 6 sept. 2026 | Seguir programas por RSS, novedades y descargas. | [1.12.0](https://github.com/seoutopico/michi-musica-android/releases/tag/v1.12.0) |
| **1.13** | 6 sept. 2026 | Canales de YouTube como programas. | [1.13.0](https://github.com/seoutopico/michi-musica-android/releases/tag/v1.13.0) |
| **1.14** | 7 sept. 2026 | Temporizador para dormir. Descargas completas de iVoox (1.14.1). | [1.14.0](https://github.com/seoutopico/michi-musica-android/releases/tag/v1.14.0) |
| 1.15 – 1.16 | 20 oct. 2026 | Ahora suena pulido: nada salta al cambiar de canción, deslizar la carátula, menú de opciones y Dormir también para música. Letra mantiene la pantalla encendida. | En el código |
| 1.17 | 20 – 21 oct. 2026 | Añadir pódcast por nombre o enlace normal. Marcar escuchados. Etiquetas y listas con IA opcional. | En el código |
| 1.18 | 21 oct. – 6 nov. 2026 | Podcasts más fácil de recorrer. Reproducir desde la descarga. YouTube sin Shorts. Atrás 5 · Adelante 5. | En el código |
| 1.19 – 1.20 | 28 – 29 dic. 2026 | «Para escuchar» y «Novedades», botón único por episodio, cola, velocidad y notas. Cabecera compacta y fija. | En el código |
| 1.21 | 29 dic. 2026 | Buscar rediseñado: campo fijo, filas compactas y búsquedas recientes. | En el código |
| 1.22 | 29 dic. 2026 | Borrar deslizando, con «Deshacer» y sin avisos. | En el código |
| 1.23 | 29 dic. 2026 | Mismo volumen en todas las canciones. | En el código |
| 1.24 – 1.30 | 30 dic. 2026 | En desarrollo: un modo para practicar inglés con las letras de tus canciones. | — |

«En el código» significa que puedes compilarla tú, pero aún no hay APK publicada de esa versión. El detalle de cada cambio, con lo que se comprobó y lo que no, está en el [historial](docs/HISTORIAL_CAMBIOS.md).

## Hecha con IA y dirección humana

Aina-Lluna define la idea, las funciones, el diseño y las decisiones de producto. El código, las propuestas de pantalla y la documentación se producen con asistentes de IA, y ella los revisa y los prueba en su móvil. La app usa además bibliotecas de código abierto de sus autores. El uso de IA no sustituye las pruebas ni una auditoría independiente.

## Código abierto

Publicada bajo **GPL-3.0**. Puedes estudiarla, modificarla y redistribuirla cumpliendo la licencia. [Licencia](LICENSE) · [Componentes externos](THIRD_PARTY.md).

Tecnología: Kotlin, Jetpack Compose y AndroidX Media3. API mínima 26, objetivo 36.

```sh
git clone https://github.com/seoutopico/michi-musica-android.git
cd michi-musica-android
./gradlew test lint assembleDebug
```

Usa **JDK 21** y Android SDK 36. En Windows, `./gradlew.bat`. No hacen falta claves de publicación para compilar. La [guía de contribución](CONTRIBUTING.md) explica módulos, pruebas, firma de forks y capturas.

## Documentación para continuar

- [Continuidad](docs/CONTINUIDAD.md): decisiones vigentes, pantallas aprobadas y mapa de código.
- [Arquitectura](docs/ARQUITECTURA.md), [historial](docs/HISTORIAL_CAMBIOS.md) y [backlog](docs/BACKLOG.md).
- Pantallas: [Biblioteca](docs/PORTADA_1_4.md), [Buscar](docs/BUSCAR_1_5.md), [Listas](docs/LISTAS_1_6.md), [reproductor](docs/PLAYER_1_7.md), [letras](docs/LETRAS_1_8.md), [vídeo](docs/VIDEO_1_9.md), [pódcast](docs/PODCASTS_RSS_1_12.md).
- [Seguridad](SECURITY.md) y [revisión realizada](docs/REVISION_SEGURIDAD.md).

Lee [AGENTS.md](AGENTS.md) antes de cambiar código o diseño.

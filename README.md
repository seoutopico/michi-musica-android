<p align="center"><img src="branding/michi-midnight.png" width="112" alt="Gato de Michi Música"></p>

# Michi Música para Android

Tu música local, con una interfaz sencilla y cuidada. Biblioteca, vídeos de YouTube, listas Markdown y letras sincronizadas. Sin cuentas ni servidor propio.

**[Descargar la app](https://github.com/seoutopico/michi-musica-android/releases/latest)** · [Instalación](#instalar) · [Icono para Niagara](docs/NIAGARA.md) · [Contribuir](CONTRIBUTING.md) · [Privacidad](PRIVACY.md)

**Proyecto desarrollado mediante IA, con dirección y revisión humana.** Aina-Lluna ha definido la idea, las funciones, la dirección visual y las decisiones de producto; el código propio, las propuestas de interfaz y la documentación se han producido en un flujo de trabajo con IA (Codex), revisando y probando el resultado de forma iterativa. La app utiliza también bibliotecas de código abierto creadas por sus respectivos autores. El uso de IA no sustituye las pruebas ni una auditoría independiente.

## Así es Michi

<p>
  <img src="docs/screenshots/library.png" width="230" alt="Biblioteca Medianoche">
  <img src="docs/screenshots/podcasts-following.png" width="230" alt="Podcasts: Días Extraños en Siguiendo, tema Medianoche">
  <img src="docs/screenshots/search.png" width="230" alt="Buscar vídeos en YouTube">
  <img src="docs/screenshots/lists.png" width="230" alt="Colección de listas">
</p>
<p>
  <img src="docs/screenshots/player.png" width="230" alt="Reproductor completo">
  <img src="docs/screenshots/lyrics.png" width="230" alt="Letras sincronizadas">
  <img src="docs/screenshots/rose.png" width="230" alt="Apariencia Rosa">
</p>

Capturas de Android con la biblioteca y carátulas reales de Aina-Lluna, publicadas con su autorización. La pantalla de letras usa texto ficticio de demostración. Las imágenes ilustran la interfaz: no se distribuyen las canciones ni los archivos de la biblioteca. Las carátulas pertenecen a sus respectivos titulares; cuando un archivo no tiene imagen, la app muestra el gato.

## Qué puedes hacer

- **Biblioteca local:** elegir una carpeta de Android y reproducir MP3, WAV, OGG, M4A, AAC, FLAC y OPUS; buscar por título, artista, álbum o archivo.
- **Podcasts fáciles de recorrer:** tus programas como portadas con el número de episodios nuevos, una sola lista de episodios con los filtros Todos · Nuevos · Sin escuchar · Descargados, y cada programa con su página breve. Marca episodios como escuchados desde su detalle.
- **Podcasts separados:** selector Música / Podcasts en Biblioteca, clasificación desde las opciones de cada audio y posición guardada por episodio. Los podcasts no entran en las listas ni en Azar de Música.
- **Dormir con música o podcasts:** en Ahora suena, junto a Azar, Repetir y Letra, el modo Dormir pausa al final de la canción o del episodio, o a los 15, 30 o 45 minutos. Deslizar la carátula cambia de canción. Contador visible, cambio o desactivación desde una hoja con el tema de la app; pausa y posición guardada desde el servicio. [Funcionamiento y verificación](docs/TEMPORIZADOR_PODCASTS_1_14.md).
- **Borrar canciones:** menú de tres puntos de cada pista en Biblioteca, o del mismo menú en la esquina superior de Ahora suena, → Borrar canción, con confirmación antes de eliminar el archivo de la carpeta. Ese menú también permite marcar el audio como podcast o como música.
- **Escucha continua:** reproducción en segundo plano, controles del sistema, pausa, anterior, siguiente, progreso, Azar sin repeticiones dentro de una ronda y repetir una canción.
- **Retomar:** última canción y posición guardadas; abrir la app no inicia música automáticamente. El mini reproductor mantiene su lugar sobre la navegación.
- **Ver vídeos de YouTube:** busca o pega un enlace y pulsa **Ver vídeo** para reproducirlo dentro de la app, con controles y pantalla completa. Algunos vídeos pueden restringir su inserción y ofrecer apertura en YouTube.
- **Descargar música en MP3:** pulsa **Guardar MP3** en el resultado elegido y elige **Música** o **Podcasts** para descargar el audio a tu carpeta y escucharlo después sin conexión. No sobrescribe un archivo existente: utiliza un nombre disponible. Conserva únicamente contenido que tengas derecho a descargar.
- **Listas Markdown:** importar y recordar selecciones que referencian tu música, sin duplicar audios.
- **Etiquetas:** pon a cada canción su energía, ánimo, momento y género desde el menú de tres puntos, y a cada podcast su tema y tono. Filtra con los chips bajo el buscador, guarda un filtro como lista que se actualiza sola, pide «Parecidas a esta» o crea listas propias canción a canción (se guardan como Markdown en `Michi Listas`). Con tu clave de OpenAI, la app puede sugerir etiquetas o montar una lista a partir de lo que le pidas; lo revisas antes de guardar. [Etiquetas 1.17](docs/ETIQUETAS_1_17.md).
- **Letras:** buscar en LRCLIB, revisar antes de guardar, leer sin conexión, seguir el verso sincronizado y tocarlo para ir a ese momento. Con la letra abierta y la canción sonando, la pantalla no se apaga.
- **Rosa y Medianoche:** dos apariencias, marca felina, filas abiertas y separación clara entre contenido y menú.
- **Niagara:** icono adaptativo y paquete opcional con variantes Medianoche, Rosa y transparente.

Los audios locales permanecen en el dispositivo. Buscar vídeos, verlos, descargar o consultar letras necesita conexión con servicios externos. Consulta los detalles en [Privacidad](PRIVACY.md).

**Añadir podcasts en 1.17.1:** escribe el nombre del programa y elige entre los resultados, o pega la página de iVoox, el enlace de Apple Podcasts, el RSS o un canal de YouTube; Michi encuentra el RSS por ti. **Podcasts RSS y YouTube en 1.13.0:** pega un RSS público o el enlace de un canal de YouTube, también con `/videos`. Tus programas se ordena por el episodio más reciente; Novedades mantiene los últimos 3 días. Incluye avisos opcionales y descargas manuales de audio público, con cancelación y reintento. Conserva Siguiendo · Novedades · Descargados dentro de la biblioteca. YouTube comparte sus publicaciones recientes, normalmente 15, y un vídeo público puede ser un extracto del programa original. Algunos RSS de iVoox solo entregan adelantos fuera de su app. Sin cuentas ni contenido de pago. [YouTube y orden de programas](docs/PODCASTS_YOUTUBE_1_13.md) · [RSS y límites de proveedores](docs/PODCASTS_RSS_1_12.md).

### Podcasts RSS en el móvil

Capturas reales de la versión 1.12.0 en Pixel 7: **Siguiendo en Medianoche**, **Siguiendo en Rosa** y **episodios de Novedades en Rosa**. Las dos capturas Rosa usan texto al 130 %. En los episodios se ven una descarga completa de NASA y el rechazo de un adelanto de iVoox; la lista está desplazada para mostrar esos estados.

<p>
  <img src="docs/screenshots/podcasts-following.png" width="230" alt="Siguiendo: Días Extraños y fecha de su última publicación">
  <img src="docs/screenshots/podcasts-following-rose.png" width="230" alt="Programas seguidos en Rosa con texto al 130 por ciento">
  <img src="docs/screenshots/podcasts-episodes-rose.png" width="230" alt="Episodios: audio completo no disponible en iVoox y episodio de NASA descargado">
</p>

[Procedencia y contexto de las capturas](docs/screenshots/README.md). El programa y audio de NASA se utilizaron para validar la descarga y se retiraron al terminar.

## Instalar

**Requisitos:** Android 8.0 o posterior y dispositivo **ARM64**. La APK actual no cubre móviles de 32 bits ni emuladores x86. Las comprobaciones nativas se realizan en Pixel 7.

1. Abre [Releases](https://github.com/seoutopico/michi-musica-android/releases/latest) y descarga la APK de **Michi Música (ARM64)** de la versión estable disponible.
2. Abre la APK en Android. Si lo solicita, permite a ese navegador o gestor de archivos instalar aplicaciones desde esa fuente. Puedes retirar ese permiso después.
3. Abre Michi Música y elige tu carpeta de música mediante el selector de Android.
4. Opcional: instala `Michi-Iconos-1.0.0.apk` y sigue la [guía de Niagara](docs/NIAGARA.md).

No necesitas Android Studio ni una cuenta para usarla. Las releases incluyen `SHA256SUMS.txt` y la huella del certificado para verificar los archivos. Las actualizaciones oficiales usan la misma firma y normalmente se instalan encima conservando los datos.

**Si vienes de una APK de desarrollo:** la firma de publicación es diferente. Android no permite actualizar una app firmada por otra clave. Conserva tus archivos y ten presente que desinstalar la edición de desarrollo elimina preferencias y permisos de esa edición; tendrás que volver a elegir la carpeta/listas. No borres tu carpeta de música. Un fork con otro `applicationId` puede convivir con la oficial.

Esta es una primera publicación comunitaria. Los límites y comprobaciones pendientes están visibles en el [backlog](docs/BACKLOG.md); puedes comunicar errores mediante Issues.

## Código abierto: úsala y mejórala

Publicada bajo **GPL-3.0**. Puedes descargar el código, estudiarlo, modificarlo y redistribuirlo cumpliendo la licencia. Los cambios que distribuyas deben conservar las libertades y atribuciones correspondientes. [Licencia](LICENSE) · [Componentes externos y fuentes](THIRD_PARTY.md).

Tecnología: Kotlin, Jetpack Compose, AndroidX Media3, Storage Access Framework y un reproductor integrado de YouTube. API mínima 26, objetivo 36. `yt-dlp`, Python, QuickJS y FFmpeg explican buena parte del tamaño de la APK.

```sh
git clone https://github.com/seoutopico/michi-musica-android.git
cd michi-musica-android
./gradlew test lint assembleDebug
```

Usa **JDK 21** para Gradle y Android SDK 36. En Windows, ejecuta `./gradlew.bat`. No se necesitan claves de publicación para compilar. La [guía de contribución](CONTRIBUTING.md) explica los módulos, previews, pruebas, firma de forks y capturas.

## Documentación para continuar, también con otra IA

- [Continuidad](docs/CONTINUIDAD.md): decisiones vigentes, pantallas aprobadas, mapa de código y próximos pasos.
- [Arquitectura](docs/ARQUITECTURA.md), [historial](docs/HISTORIAL_CAMBIOS.md) y [backlog](docs/BACKLOG.md).
- Pantallas: [Biblioteca](docs/PORTADA_1_4.md), [Buscar](docs/BUSCAR_1_5.md), [Listas](docs/LISTAS_1_6.md), [reproductor](docs/PLAYER_1_7.md), [letras](docs/LETRAS_1_8.md), [vídeo](docs/VIDEO_1_9.md).
- [Seguridad](SECURITY.md) y [revisión realizada](docs/REVISION_SEGURIDAD.md), con hallazgos corregidos y límites explícitos.

La [plantilla de comprobaciones automáticas](docs/ci/README.md) está preparada; su activación en GitHub Actions queda pendiente.

Lee [AGENTS.md](AGENTS.md) antes de cambiar código o diseño. Las propuestas antiguas marcadas como históricas no son la dirección visual vigente.

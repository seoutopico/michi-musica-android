# Privacidad

Michi Música no tiene servidor propio, cuentas, analítica ni publicidad propia. No sube tus archivos de audio a un servicio de Michi. La reproducción local, las listas y las letras guardadas funcionan sin conexión.

## Permisos y datos locales

- Android permite elegir una carpeta mediante su selector de documentos. Michi conserva acceso a esa carpeta: lee audio y carátulas y, cuando lo pides, guarda MP3 o letras. El proveedor de documentos que elijas tiene sus propias condiciones.
- Carpeta, listas y última escucha se guardan en preferencias privadas. La copia automática de datos de la app está desactivada.
- Reproducción en segundo plano utiliza un servicio multimedia. El sistema, Bluetooth y los controladores que Android considera de confianza pueden acceder a la sesión multimedia.
- El temporizador de podcasts funciona localmente. Durante la reproducción se mantiene la CPU activa mediante WAKE_LOCK para poder pausar con la pantalla apagada; no necesita cuentas, red ni permiso de alarmas exactas.
- Quitar una letra afecta a su archivo asociado. Desinstalar la app no borra los audios ni las letras guardadas en la carpeta elegida.

## Conexiones externas bajo petición

| Acción | Destino y datos necesarios |
| --- | --- |
| Buscar o ver vídeos | YouTube/Google recibe la consulta, el vídeo solicitado, la IP y los datos propios de su reproductor/WebView. Puede mostrar anuncios o aplicar restricciones. |
| Mostrar miniaturas | `i.ytimg.com` recibe el identificador público del vídeo y la IP. |
| Buscar letras | LRCLIB recibe el título y artista escritos para la consulta y la IP. |
| Guardar MP3 | YouTube y sus servidores de medios reciben la petición del vídeo seleccionado. |
| Actualizar el motor de descarga | GitHub y sus servidores de descarga reciben la consulta de versión y la petición de yt-dlp NIGHTLY. |
| Buscar un podcast por nombre o pegar su enlace | Apple (`itunes.apple.com`) recibe el texto escrito o el identificador del programa y la IP; no hace falta cuenta ni clave. Si pegas la página de un programa (iVoox, Spotify u otra), ese servidor recibe la petición de la página y la IP. |
| Seguir/actualizar un podcast RSS | El proveedor del RSS público recibe la petición del programa y la IP. La comprobación automática puede conectarse aproximadamente cada seis horas y se desactiva en Opciones de podcasts. |
| Seguir/actualizar un canal de YouTube | YouTube recibe la dirección del canal y la IP al resolverlo y consultar sus publicaciones públicas. Comparte la actualización automática y las opciones de los podcasts RSS. Descargar un episodio solicita su vídeo y audio público a YouTube y sus servidores de medios, sin cuenta ni cookies de acceso. |
| Ver portadas de podcasts | El servidor de imágenes indicado por el RSS recibe la petición de la portada y la IP; se conserva una caché local limitada. |
| Descargar un episodio RSS | El servidor de audio indicado por el RSS y sus redirecciones reciben la solicitud del episodio elegido y la IP. Para enlaces de audio RSS de iVoox, Michi consulta además su acción pública de descarga (`vcore-web.ivoox.com`), enviando el identificador y la página pública del episodio como referencia. No se envían credenciales ni se accede a contenido de pago. |
| Etiquetar con IA o pedir una lista (opcional, con tu clave de OpenAI) | OpenAI (`api.openai.com`) recibe tu clave de API, el número, título, artista y álbum de las canciones del lote (o el título, autor y descripción de un programa), o el catálogo compacto con sus códigos de etiqueta y el texto que escribas al pedir una lista, además de la IP. No se envía audio, nombres de archivo de tu carpeta ni letras. Solo ocurre al pulsar «Sugerir», «Etiquetar lo nuevo» o «Pedir a la IA»; nunca en segundo plano. La clave se guarda cifrada en este dispositivo y se puede borrar en Ajustes › Etiquetas e IA. Las peticiones se envían con `store: false`. |

El vídeo utiliza el reproductor oficial de YouTube. WebView puede mantener caché y almacenamiento web, sujetos a las políticas de Google. Ver un vídeo no añade un MP3 a tu carpeta. No se solicitan credenciales de Google en Michi.

Michi Iconos es una APK independiente sin permisos de red ni acceso a tus archivos; contiene tres imágenes y un selector para launchers.

## Etiquetas y listas propias

Desde 1.17, las etiquetas que pones a canciones y programas (energía, ánimo, momento, género, tema y tono) se guardan en `Michi Etiquetas/etiquetas.json` dentro de la carpeta que elegiste y en una copia privada de la app. Las listas creadas en la app se guardan como archivos Markdown en `Michi Listas/`, dentro de la misma carpeta. Nada de esto se escribe en los archivos de audio ni se sube a ningún servicio, salvo que uses la IA opcional descrita arriba. Quitar una etiqueta o una lista no toca los audios.

## Clasificación y progreso de podcasts

Música/Podcasts, la última categoría elegida al guardar y la posición de cada episodio se conservan únicamente en las preferencias privadas de la app. No se suben ni se escriben en las etiquetas del audio. Una actualización conserva estos datos; desinstalar o borrar datos de Michi los elimina. Mover o renombrar archivos puede requerir reclasificarlos porque Android puede cambiar su URI.

Desde el código 1.12 se guardan también, en un archivo privado de la app, los programas seguidos, episodios del RSS, novedades vistas, preferencias y registros de descarga. Las descargas RSS son manuales y usan un servicio en primer plano para continuar al navegar o salir de la actividad; los avisos de episodios nuevos son opcionales y requieren el permiso de Android. Eliminar un programa de Siguiendo no borra sus audios ni las posiciones. No se solicitan cuentas, pagos ni RSS privados. Un proveedor puede incluir publicidad en su propio audio; Michi no la añade ni la elimina.

# Descargas públicas de iVoox — 1.14.1

Aina solicita revisar los fallos de podcasts y usar DEX como ejemplo. El diagnóstico del 17 de septiembre de 2026 confirma el recorte del RSS, pero corrige una conclusión anterior: ese recorte no demuestra que iVoox carezca de una descarga pública completa.

## Causa y comprobación real

Se consultó el [RSS de Días Extraños](https://feeds.ivoox.com/feed_fg_f1413939_filtro_1.xml), sus enclosures y la descarga pública del mismo episodio. La acción pública está descrita también en el [extractor upstream de iVoox de yt-dlp](https://github.com/yt-dlp/yt-dlp/blob/master/yt_dlp/extractor/ivoox.py). No se copiaron sus fuentes ni se añadieron dependencias.

| Episodio | Duración RSS | Audio del enclosure | Descarga pública completa |
| --- | --- | --- | --- |
| DEX 10x02 «Nuestra arma secreta» (180437551) | 7.880 s | 727,353 s; 11.639.147 bytes | 7.880,568 s; 126.090.043 bytes |
| Lo que no debería estar ahí, con Pablo Fuente (180707670) | 3.187 s | 687,360 s; 10.999.252 bytes | 3.187,670 s; 51.003.977 bytes |
| DEx 10x01: El Anticristo tiene wifi (180032290), fallido en el móvil | 10.262 s | Rechazado por 1.14.0; no medido de nuevo | 10.262,126 s; 164.195.265 bytes |
| Boris Porsnev: el científico que cazó leyendas (180456207) | 476 s | 113,345 s; 1.815.016 bytes | No comprobada |

Copias temporales locales analizadas con ffprobe. Las tres descargas completas usaron la acción pública `GET /v1/public/audios/{id}/download-url`, sin cuentas, cookies ni credenciales. Devuelve una ruta de descarga temporal en iVoox. Esta petición requiere la página pública del episodio como `Referer`: sin ella la descarga puede devolver HTML. Se verificó también la petición equivalente a producción, retirando Referer al redirigir a otro host: HTTP 200, `audio/mpeg`, 126.090.043 bytes para DEX 10x02. No se redistribuyen los audios de prueba.

## Cambio de comportamiento

- Tras volver a leer el RSS y filtrar contenido restringido, los enclosures reconocidos de `ivoox.com`/`www.ivoox.com` consultan la descarga pública del mismo identificador. Los demás proveedores conservan su recorrido.
- El enlace devuelto debe ser HTTPS de iVoox y corresponder al mismo episodio. Se vuelve a resolver al reintentar; no se guarda su firma temporal en el catálogo. Las redirecciones conservan los controles de HTTPS, hosts públicos, límites y tiempos de espera.
- Continúan la validación de duración/audio, la cancelación, el servicio en primer plano y el guardado SAF sin sobrescribir. No se promete que todo episodio de iVoox tenga descarga pública completa.
- Los registros antiguos `unavailable` ofrecen **Reintentar** desde la fila del episodio. La diferencia de duración informa de audio más corto de lo anunciado, sin afirmar que el completo no existe.
- Solo cambian el texto informativo de iVoox y esa acción en la interfaz; se reutilizan los componentes, colores, márgenes y navegación vigentes. No cambia el catálogo ni se exige volver a seguir programas.

## Verificación completada en Pixel y siguiente paso

- `test lint assembleDebug :app:assembleValidation --offline` correcto: 102 pruebas por variante, sin fallos; lint sin errores, 14 advertencias app y 3 iconpack. APK debug y de validación generadas. Ocho pruebas JVM nuevas cubren identidad, hosts falsos, destinos inseguros/otro episodio, enlaces renovados, fallos de red, cancelación y duraciones medidas.
- ADB autorizado con la clave persistente existente del equipo; Pixel desbloqueado por Aina. Inspección de la app personal 1.14.0: Días Extraños con 210 episodios/40 excluidos, sin error de lectura; tres recibos `unavailable` («Sectas 3.0», «El Anticristo tiene wifi» y «Las Noticias Extrañas… 10x01»). Observados en pantalla el mensaje antiguo y la ausencia de Reintentar para El Anticristo.
- `scripts/validate_ivoox_podcasts.ps1` completado con salida 0 e `IVOOX COMPLETE`: descarga real de «DEx 10x01: El Anticristo tiene wifi» en el paquete aislado, partiendo de un recibo `unavailable`. Android confirma 10.262 segundos, audio presente, archivo SAF, clasificación Podcast y limpieza de temporales. La opción `-EpisodeId` permite probar otro episodio del feed.
- Interfaz real Descargados: un episodio, duración 171:02. Reproducción Media3 observada en segundo plano con estado PLAYING, posición avanzando y sin error; pausa mediante el control multimedia del sistema. No equivale a escucha humana completa de las 2 h 51 min.
- Rechazo sembrado únicamente en el catálogo de validación para observar error y Reintentar en Medianoche y Rosa al 130 %. Capturas revisadas: mensaje legible, botón visible al desplazar, sin solapamiento con mini reproductor o navegación. Componentes y recorrido coinciden con la ficha RSS. El arnés verificó el reintento mediante la operación de producción; estas capturas por sí solas no prueban una pulsación del botón.
- Regresión RSS completa con salida 0: SUITE COMPLETE, RECOVERY COMPLETE y NEWS COMPLETE. Cancelación activa/en cola/durante commit, reintento, corte HTTP, fallo SAF, interrupción del proceso, notificación y apertura de Novedades, sin duplicados. Se corrigió la fecha fija obsoleta de los audios sintéticos para mantener la prueba de novedades dentro de 72 horas; no se cambió la regla de producción. ADB localizado desde PATH para evitar la ruta del SDK anterior.
- Retirada exclusivamente la variante `.validation` y sus audios de prueba. Restaurados tamaño de texto 1.0 y apagado 60.000 ms. Michi personal permanece 1.14.0, catálogo de podcasts idéntico byte por byte al previo; Radiohead/Creep sigue pausado en 163.894 ms. No se modificaron sus archivos de música.

**Pendiente instalar la corrección personal:** apksigner confirma que la APK extraída del móvil coincide con la debug anterior y tiene una firma distinta de la nueva. Es necesario recuperar la `debug.keystore` anterior para actualizar sin desinstalar ni borrar datos. La clave ADB actual ya funciona y no necesita sustitución; ver INSTALACION_ADB.md. No publicada.

Evidencias locales privadas en `tmp/ivoox-podcasts/native-report.txt`, `tmp/podcast-regression/report.txt` y `tmp/ivoox-device-review/`. No subir indiscriminadamente capturas ni catálogos personales.

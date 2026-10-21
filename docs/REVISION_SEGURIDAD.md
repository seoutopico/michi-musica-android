# Revisión de seguridad — publicaciones 1.10 y 1.11

Fecha: 2026-09-05. Revisión estática asistida por IA, pruebas unitarias, lint y comprobaciones de APK. No se presenta como pentest ni auditoría independiente de terceros.

## Hallazgos corregidos

| Hallazgo | Impacto | Cambio |
| --- | --- | --- |
| Letras y listas se leían completas antes de comprobar su tamaño | Un proveedor o respuesta excesiva podía agotar memoria | `readBoundedText` limita durante la lectura: 300.000 caracteres para letras/JSON y 1.000.000 para Markdown. Test con proveedor de longitud infinita. |
| Una descarga eliminaba el MP3 del mismo nombre antes de copiar el nuevo | Posible pérdida del archivo existente si la copia fallaba | Se conserva el existente y se elige un nombre con sufijo libre. Solo se elimina un documento incompleto recién creado por esa operación. |
| Descargas compartían una carpeta temporal que se limpiaba al empezar | Riesgo de interferir con trabajo de otra sesión | Carpeta privada UUID por operación y limpieza en `finally`. |
| El servicio devolvía la sesión a cualquier controlador | Aplicaciones no confiables podían intentar controlar la sesión o consultar su cola | Solo mismo UID o controladores que Media3/Android considera de confianza. Pendiente ampliar prueba Bluetooth y notificaciones tras el cambio. |
| Copia de datos de aplicación permitida | Preferencias e historial podían entrar en copias gestionadas por Android | `allowBackup=false`. Los archivos de la carpeta elegida siguen bajo el proveedor del usuario. |
| Política de tráfico HTTP implícita | Dependía del valor por defecto de la plataforma | `usesCleartextTraffic=false` explícito. |

## Controles revisados

- Selector SAF con acceso persistente a la carpeta elegida; sin permiso general para todo el almacenamiento ni subida de audio local.
- IDs de vídeo de 11 caracteres permitidos, enlaces con hosts cerrados, consultas limitadas y argumentos de yt-dlp separados. No se ejecuta texto de búsqueda como una orden de shell.
- WebView sin acceso `file://`/contenido local, sin contenido mixto y con HTML generado sin interpolar títulos o consultas. Puente JavaScript limitado a eventos y valores numéricos de reproducción; no expone archivos, tokens ni intents.
- Miniaturas con límite de bytes durante la lectura, tiempos de espera y caché acotada. La lectura de carátulas usa muestreo y concurrencia limitada.
- Firma de publicación RSA de 3072 bits. Secretos externos al repositorio y acceso local restringido. Clones y CI no necesitan esa clave para compilar.
- Plantilla CI con permisos de lectura y acciones fijadas a SHA (pendiente de activar por falta de alcance OAuth `workflow`); escaneo del contenido preparado para Git para evitar claves, rutas de perfil y evidencias privadas.

## Riesgos y límites que permanecen

- YouTube, LRCLIB, WebView, Media3, Python, FFmpeg y yt-dlp son dependencias externas. No se ha auditado línea a línea su código ni los binarios nativos. No afirmar que se ha completado un escaneo de todas las CVE.
- Se conserva la actualización NIGHTLY de yt-dlp solicitada previamente. La biblioteca 0.18.1 descarga desde releases de GitHub por HTTPS; su actualizador no verifica una firma independiente del artefacto. Se confía en GitHub y el proyecto upstream. La actualización incorpora código nuevo fuera del ciclo de firma de la APK; fortalecer su verificación queda en el backlog.
- El servicio admite controladores de confianza del sistema, incluidos los autorizados por Android; no supone que únicamente la interfaz de Michi pueda consultar/controlar la reproducción.
- Escribir letras del mismo formato no es una transacción atómica en todos los proveedores SAF. Revisión ampliada de errores de escritura pendiente.
- Los límites de letras/listas no hacen inocuo cualquier archivo multimedia malformado; mantener Android y los decodificadores actualizados.
- Pruebas manuales ampliadas de red/permisos, TalkBack, grandes bibliotecas, Bluetooth y restauración siguen en el backlog. Los resultados efectivamente completados figuran en el historial de cambios.

## Cómo repetir la revisión

Ejecutar `./gradlew test lint assembleDebug assembleRelease` con JDK 21 y SDK 36. Consultar los informes en `app/build/reports/` y `iconpack/build/reports/`. Verificar las APK con `apksigner verify --verbose --print-certs`, revisar manifiestos y comprobar que la release no contiene `ShowcaseActivity` ni está marcada como depurable. La firma requiere configuración privada solo para la APK oficial; sin ella, release se genera sin firmar.

## Ampliación 1.11.0 — podcasts y borrado

Revisada el 2026-09-05 sobre el código `adf7797` y la APK firmada 1.11.0 preparada en borrador. La publicación estable pública sigue siendo 1.10.1. Esta ampliación es una revisión estática y de artefacto, no una auditoría independiente.

- **Borrado:** confirmación explícita con nombre de archivo y alcance; el proveedor elimina solo un audio compatible cuya URI coincide con un hijo directo de la carpeta autorizada. No acepta rutas arbitrarias ni borra directorios o letras. Tras éxito se limpia el catálogo y la cola. Las pruebas nativas de cancelación/borrado de archivos propios se hicieron en 1.10.1; falta ampliar errores y proveedores.
- **Podcasts:** clasificación y posiciones en SharedPreferences con `MODE_PRIVATE`; no modifica etiquetas, mueve archivos ni añade envíos de estos datos a servicios externos. La actualización conserva el catálogo; borrar datos o desinstalar lo elimina. La categoría de una descarga se asigna a la URI exacta creada por SAF. Las modificaciones de categorías se sincronizan entre instancias del catálogo.
- **APK final 1.11.0:** `apksigner verify --verbose` correcto, firma v2. Manifiesto binario revisado con `aapt`: sin `debuggable` habilitado ni `ShowcaseActivity`, `allowBackup=false` y `usesCleartextTraffic=false`. Sin permisos generales de almacenamiento, micrófono, cámara o ubicación. Incluye permisos de servicio multimedia, Internet, estado de red y wake lock de sus componentes.
- **Sesión de reproducción:** conserva la comprobación de mismo UID o controlador de confianza antes de exponer MediaSession. Los nuevos cambios no añaden componentes exportados al manifiesto principal.
- **Validación existente de esta APK:** 49 pruebas por variante aprobadas, lint de app sin errores y con 16 advertencias. Son pruebas funcionales/estáticas; no equivalen a pruebas de intrusión ni a cobertura completa de seguridad. La prueba nativa de clasificación, colas y reanudación de podcasts sigue pendiente por bloqueo del Pixel.
- **GitHub:** confirmado código en `main`, borrador 1.11.0 con artefactos y reportes privados de vulnerabilidades habilitados. CI sigue pendiente de activación; no se atribuyen comprobaciones automáticas remotas.

Permanecen los límites anteriores, especialmente el actualizador NIGHTLY de yt-dlp sin verificación de firma independiente y la falta de auditoría exhaustiva de vulnerabilidades de dependencias y binarios nativos. No se declara la aplicación libre de vulnerabilidades.

## Comprobación nativa y artefacto final 1.11.0

Después de la revisión preliminar se autorizó el Pixel. Android rechazó la lectura directa desde shell del catálogo privado existente. Se probaron cancelación/borrado de audios propios y descargas reales a ambas categorías; una segunda descarga conservó el SHA-256 de la primera. Los archivos originales conservan nombres, tamaños y fechas; las pruebas y sus referencias privadas se limpiaron. Detectada y corregida la pérdida aparente de posición al borrar el episodio actual; confirmada recuperación en pausa en el dispositivo. APK final: 51 pruebas por variante, lint sin errores y firma verificada; hash y detalles en el historial. Esto sustituye el bloqueo nativo indicado en la revisión preliminar, sin convertirla en auditoría independiente ni cerrar los riesgos del actualizador/dependencias.

## Corrección 1.11.1 — identidad de Niagara y caché

La reproducción desde Niagara fallaba por filtrado de visibilidad de paquetes. Se añade una consulta limitada a servicios de escucha de notificaciones; no se añade `QUERY_ALL_PACKAGES`, se mantienen los controles de confianza de Media3 y `onGetSession`. Verificada respuesta a Play/Pausa/Anterior/Siguiente desde la tarjeta real del launcher.

El catálogo se guarda en `filesDir/library-snapshot.bin`, privado, sin audio y excluido de copias por `allowBackup=false`. La caché queda asociada a la URI de carpeta; se comprueba el permiso persistente antes de hidratarla. Formato versionado con límite de entradas y rechazo de datos truncados; escritura atómica. La caché no concede permisos de acceso ni sustituye la validación de borrado SAF. Los límites de auditoría y dependencias anteriores permanecen.

## Ampliación 1.17.0 — etiquetas, listas propias e IA opcional

Revisión estática del código 1.17.0 (20 de octubre de 2026), no una auditoría independiente.

- **Clave de OpenAI:** solo existe si la persona la pega en Ajustes › Etiquetas e IA. Se cifra con una clave AES-256/GCM del `AndroidKeyStore` (`tags/ApiKeyStore.kt`) y se guarda en preferencias privadas; si el Keystore falla no se guarda nada. Nunca se registra, no entra en mensajes de error ni en documentación, y se puede borrar desde la misma hoja. Su forma se valida antes de guardar.
- **Llamadas:** una única ruta (`tags/OpenAiChat.kt`) a `api.openai.com` por HTTPS, con tiempos de espera, respuesta acotada (200 KB), `store: false`, salida `json_schema` estricta construida desde el vocabulario y mensajes de error traducidos por código HTTP sin incluir el cuerpo. Solo al pulsar; sin servicio ni trabajo en segundo plano.
- **Datos enviados:** número, título, artista y álbum de las pistas del lote, o título, autor y descripción de un programa, y el texto de la petición de lista. Se limpian separadores y controles y se acotan a 120 caracteres por campo. No se envían nombres de archivo, audio, letras ni URIs.
- **Entradas externas:** `etiquetas.json` se lee con límite de 2 MB, versión obligatoria, códigos filtrados por el vocabulario y topes de 20 000 canciones, 200 programas, 100 listas y 12 códigos por entrada. Las respuestas de la IA pasan por el mismo filtro; los números fuera de rango se descartan. Los nombres de lista se sanean antes de crear archivos.
- **Escritura en la carpeta:** solo dentro de `Michi Etiquetas/` y `Michi Listas/`; los audios no se tocan. La escritura de etiquetas usa un temporal verificado y renombrado con copia privada atómica como red. Las listas importadas desde fuera de `Michi Listas` no se modifican.
- **Fuentes `michi://`:** se analizan como cadenas acotadas (4 KB) y solo producen filtros, identificadores de lista o identificadores de canción ya presentes en la biblioteca; nunca abren documentos.
- **Pendiente:** prueba en dispositivo de las llamadas reales a OpenAI con clave inválida, sin red y con un lote completo; revisión de TalkBack sobre los chips y las hojas.
- **Prueba real (20 de octubre, OPPO):** la clave se introdujo desde el portapapeles del PC al campo de la app por USB sin mostrarse en pantalla ni en el chat; la hoja la muestra enmascarada. Cuatro lotes a `api.openai.com` sin errores. Modelo fijado por Aina a `gpt-6-luna` con `reasoning_effort: low`; se retiró el selector de modelo de la interfaz para que la app no pueda enviar peticiones a un modelo distinto del documentado.

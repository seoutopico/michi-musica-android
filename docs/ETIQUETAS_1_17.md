# Etiquetas, búsqueda por etiquetas, listas e IA — Michi Música 1.17

Petición de Aina del 20 de octubre de 2026: clasificar música y podcasts con un vocabulario cerrado para buscar por ánimo o momento, crear listas (a mano, desde un filtro o pidiéndoselas a una IA) y encontrar música o programas parecidos. Aina aprobó las nueve pantallas del artefacto «Buscar por etiquetas» y pidió el alcance completo, con la clave de OpenAI guardada en el móvil. Las etiquetas nunca se escriben en los archivos de audio: Aina canceló la edición de metadatos y esa decisión se mantiene.

## Vocabulario cerrado (versión 1)

| Dimensión | Selección | Etiquetas |
| --- | --- | --- |
| Energía (música) | una | E1 Tranquila · E2 Media · E3 Alta |
| Ánimo (música) | una | A1 Alegre · A2 Melancólica · A3 Relajante · A4 Intensa · A5 Romántica · A6 Festiva |
| Momento (música) | varias | M1 Dormir · M2 Concentrarse · M3 Moverse · M4 Fiesta · M5 Viaje (en cabeceras: «Para dormir», «Para el viaje»…) |
| Género (música) | una | G1 Pop · G2 Rock · G3 Indie · G4 Electrónica · G5 Urbano · G6 Latina · G7 Clásica · G8 Jazz y soul · G9 Folk y cantautor · G10 Banda sonora · G11 Infantil · G12 Otros |
| Tema (podcast) | una | T1 Actualidad · T2 Misterio · T3 Ciencia · T4 Historia · T5 Humor · T6 Entrevistas · T7 Sucesos · T8 Tecnología · T9 Cultura · T10 Bienestar |
| Tono (podcast) | una | O1 Serio · O2 Divulgativo · O3 Humor |

Los códigos son lo único que se guarda y se envía a la IA; las palabras pueden cambiar sin reetiquetar. `tags/TagVocabulary.kt` es la fuente única: de él salen los chips, el esquema estricto de la IA y las instrucciones del modelo. Cualquier código desconocido se descarta al leer.

## Recorrido

1. **Biblioteca en reposo.** Bajo «Buscar en tu música» aparece una fila de chips con las ocho etiquetas más usadas de tu música, ordenadas por cantidad, y «Todas…». Si nada está etiquetado, la fila no existe y la pantalla es la de 1.16. Las filas de canciones no cambian.
2. **Escribir sigue funcionando.** El buscador compara también los nombres de etiqueta. Si la consulta coincide con uno («tranqui» → Tranquila) aparece un chip con borde discontinuo «Etiqueta: Tranquila»; tocarlo vacía el campo y deja la etiqueta como filtro.
3. **Filtro activo.** Los chips elegidos pasan a relleno en el acento y se mueven al principio. La cabecera dice «9 de 110 · Tranquila y Para dormir». La lista visible es la fuente que suena: Azar, Siguiente y la cola la respetan igual que una lista Markdown. Aparece «Guardar como lista» y «Ver toda». El filtro se guarda como fuente (`michi://tags/filter?...`) y se recuerda al reanudar.
4. **Hoja «Filtrar por etiqueta».** Todas las dimensiones con recuentos en vivo: dentro de un grupo los chips suman (Alegre o Festiva), entre grupos acotan (Tranquila y Para dormir). Lo que daría cero queda atenuado pero visible. «Sin etiquetar» muestra lo pendiente y, con clave de IA, ofrece «Etiquetar con IA». El botón principal dice cuántas canciones verás.
5. **Menú ⋮ (Ahora suena y filas de Biblioteca).** Entran «Etiquetas…», «Parecidas a esta» y «Añadir a lista…» antes de «Marcar como podcast/música»; «Borrar» sigue siendo la última. «Parecidas a esta» se desactiva con el texto «Etiqueta esta canción primero» si la canción no tiene etiquetas.
6. **Hoja de etiquetas.** Misma hoja para etiquetar a mano y para revisar una sugerencia de la IA: lo sugerido lleva borde discontinuo hasta que se toca o se pulsa «Aceptar todas». Guardar escribe solo lo sólido. Sin clave de IA, la franja de sugerencias no existe.
7. **Listas.** «Añadir lista» abre un menú: Desde un filtro de etiquetas · Nueva lista · Pedir a la IA · Importar Markdown. Sección «Por etiqueta» con listas dinámicas (se actualizan solas al etiquetar) y menú ⋮ con Renombrar, Exportar a Markdown y Quitar. Las listas propias viven como `.md` en `Michi Listas/` y tienen Editar (nombre, añadir, subir/bajar, quitar). Las listas importadas no se modifican; ofrecen «Duplicar para editar».
8. **Parecidas a esta.** Fuente temporal: franja «Parecidas a X · N canciones» con ✕ que devuelve a la fuente anterior. Es el único sitio donde las filas muestran sus etiquetas, porque explican por qué entra cada canción. Puntuación local, sin red: mismo Ánimo 2, misma Energía 2, mismo Género 1, cada Momento compartido 1; entran las de 3 puntos o más, ordenadas por puntos y, en empate, por el orden de la ronda de Azar de la cola (si no están en la cola, un orden fijo por semilla). Con menos de 1 resultado: «Aún hay pocas canciones etiquetadas como esa».
9. **Podcasts.** Las etiquetas van por programa; los episodios descargados las heredan. En Siguiendo, chips de Tema bajo «Buscar programa»; en el programa abierto, «Etiquetas…» y «Programas parecidos» (mismo Tema, entre los seguidos). Novedades y Descargados no llevan chips.

## Dónde se guardan

- `Michi Etiquetas/etiquetas.json` dentro de la carpeta autorizada, legible desde Windows, indexado por nombre de archivo (música) y por URL del programa (podcasts). Se escribe con un temporal verificado y renombrado; si el proveedor no renombra, escritura directa. `tags/TagsStorage.kt`.
- Copia privada atómica `files/tags-cache.json` para arrancar al instante y como red de seguridad; al abrir se compara la fecha con la de la carpeta y gana la más reciente. `tags/TagsRepository.kt`.
- Las listas dinámicas viajan dentro del mismo JSON. Las listas propias son Markdown en `Michi Listas/` y se registran como cualquier lista importada, así que el importador existente las resuelve. `lists/PlaylistDocument.kt`, `lists/PlaylistStorage.kt`.
- Límites de lectura: 2 MB para etiquetas, 300.000 caracteres por lista, 20.000 canciones, 200 programas, 100 listas, 12 códigos por entrada.

## IA (opcional, con la clave de la persona)

- Ajustes › **Etiquetas e IA**: pegar o borrar la clave de OpenAI (cifrada con una clave AES del Android Keystore; nunca en claro ni en registros), ver qué se envía, «Etiquetar lo nuevo (N)» con progreso por lotes y cancelación, y «Sugerencias pendientes (K)» con Revisar, Confirmar todas y Descartar todas. El modelo es único y lo decidió Aina el 20 de octubre tras la prueba real: **`gpt-6-luna` con `reasoning_effort: low`**; no hay selector. `gpt-4.1-nano` se probó primero y quedó descartado: reconoció 63 de 127 canciones, en 49 propuso una sola etiqueta y falló géneros evidentes (trance como «Jazz y soul»). Con `gpt-6-luna`, 127 de 127 con energía, ánimo y género, 115 con algún momento, y las mismas canciones bien clasificadas.
- Qué se envía: número, título, artista y álbum de cada canción del lote (o título, autor y descripción de un programa) y el texto escrito al pedir una lista. Nunca el audio, los nombres de archivo ni las letras. Solo al pulsar; nunca en segundo plano.
- Cómo: Chat Completions con `response_format` `json_schema` estricto construido desde el vocabulario, `store: false`, lotes de 40, 60 tokens de salida por pista más una reserva de 1.500 para el razonamiento, `reasoning_effort: low` (los modelos gpt-4 antiguos recibirían `temperature 0` en su lugar). Las instrucciones piden rellenar siempre Energía, Ánimo y Género y reservar «?» para pistas irreconocibles. Las respuestas se validan contra el vocabulario; las pistas no reconocidas no se guardan ni se reenvían en la misma sesión, salvo que se descarten las sugerencias.
- En Biblioteca los chips sueltos usan la forma con contexto («Energía alta», «Para dormir»), porque fuera de su grupo «Alta» o «Dormir» no se entienden; dentro de las hojas, agrupados por dimensión, usan la forma corta.
- «Pedir a la IA» una lista: se envía el catálogo compacto («n|título|artista|códigos», hasta 1.500 canciones, primero las etiquetadas) y la petición; la respuesta son números del catálogo, nombre y una línea. Vista previa con casillas antes de guardar como `.md`.
- Errores en lenguaje claro junto a la acción: clave inválida (401), modelo no disponible (400/404), límite o saldo (429), servicio caído (5xx), sin conexión, respuesta incompleta o rechazada. Ningún mensaje incluye la clave ni el cuerpo de la respuesta.

## Fuente activa y reanudación

Las fuentes por etiquetas usan el mismo camino que las listas Markdown: `playlistUri` admite `michi://tags/filter|similar|list`. `asMediaItem` guarda esa cadena en la cola, el servicio la recuerda en `PREF_LAST_PLAYLIST` y «Continuar» la vuelve a resolver en memoria. Si al reanudar la canción ya no cumple el filtro, o la semilla de Parecidas se borró, se aplica el mismo fallback que con una lista Markdown vacía: toda la música y un aviso. Cambiar etiquetas con un filtro activo cambia la lista visible, no la cola que suena (regla de 1.11).

## Revisión

- Pruebas unitarias en `app/src/test/`: `TagVocabularyTest`, `TagsJsonTest` (incluye el lector JSON propio), `TagFilterRulesTest` (reglas, recuentos, búsqueda por etiqueta), `SimilarSongsTest` (puntuación, umbral, desempate y fuentes `michi://`), `PlaylistDocumentTest` (ida y vuelta por el importador, nombres seguros y únicos, reordenar), `TagSuggesterTest` (líneas, lotes, esquema, parseo, mensajes de error sin clave, forma de la clave, listas por IA) y `SongActionsTest` ampliado.
- Previews debug: `TagsPreviews.kt` (chips, hoja de filtro, hoja de etiquetas manual y con sugerencia, Listas con «Por etiqueta», editor de lista, Ajustes de IA) en Medianoche y Rosa.
- Lo comprobado en dispositivo y lo que queda sin comprobar se registra en `HISTORIAL_CAMBIOS.md` y en el backlog (MMA-046).

## Límites conocidos

- El desempate «orden de la ronda de Azar» solo es observable cuando la cola contiene las candidatas; fuera de ese caso el orden es fijo por semilla.
- Las listas importadas desde fuera de `Michi Listas` no se editan en la app (permiso de solo lectura); «Duplicar para editar» crea una copia propia.
- Un nombre de archivo con `%` o `+` se escribe protegido en el `.md` para que el importador lo recupere igual; otros caracteres raros se escriben tal cual.
- La IA acierta bien con canciones conocidas y adivina con las raras; por eso todo lo que propone queda como sugerencia hasta confirmarla.
- No hay descubrimiento de podcasts fuera de los seguidos ni dependencia nueva: `org.json` no se usa en `tags/` para poder probar sin Android.

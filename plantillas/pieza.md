# Plantilla: piezas reutilizables

Archivo: `piezas.json` en la raíz del repositorio. Es el catálogo de lo que este repo sabe hacer y se puede volver a usar en otro proyecto sin reinventarlo. Está escrito en lenguaje de problema, no de archivo: lo busca alguien que todavía no sabe que la pieza existe. Tardis lo lee para buscar piezas entre todos los repos y la skill `/piezas` lo consulta desde cualquiera de ellos.

## Qué es una pieza

Algo que resuelve un problema concreto y se reutiliza tal cual o con pocos cambios: un conector a una fuente, un pipeline, un prompt, una skill, un script, un servicio, un modelo de datos, una pantalla o un método documentado que funcionó. No es una pieza una función auxiliar, una dependencia externa ni un archivo de configuración.

## Estructura del archivo

| Campo | Valores |
|---|---|
| `version` | `1` |
| `problema` | Una frase: el problema que resuelve el repo entero |
| `piezas` | Array de piezas (puede ir vacío mientras se rellena) |

## Campos de cada pieza

| Campo | Valores |
|---|---|
| `id` | Slug único dentro del repo: minúsculas, sin acentos, guiones (`descubrimiento-por-nicho`) |
| `nombre` | Nombre corto |
| `problema` | Una frase con el problema que resuelve, como lo escribiría quien lo busca («Encontrar canales de YouTube de un nicho sin una lista previa») |
| `que_hace` | Dos o tres frases: cómo lo resuelve y qué no hace |
| `tipo` | `conector` \| `pipeline` \| `prompt` \| `skill` \| `script` \| `servicio` \| `modelo_datos` \| `interfaz` \| `metodo` |
| `rutas` | Array de rutas relativas al repo donde vive la pieza. Deben existir |
| `entradas` | Qué necesita para funcionar (datos, parámetros) |
| `salidas` | Qué devuelve o produce |
| `dependencias` | Array: claves de entorno, APIs, servicios o paquetes sin los que no funciona (`"OPENAI_API_KEY"`, `"API de YouTube"`). Vacío si no tiene |
| `reutilizacion` | `copiar` (copiar los archivos) \| `importar` (instalar o importar como paquete) \| `servicio` (llamarla en marcha) \| `metodo` (seguir el procedimiento documentado) |
| `estado` | `vigente` \| `congelada` (funciona pero no se toca) \| `deprecada` (sustituida, se conserva) \| `plan` (diseñada, sin implementar) |
| `etiquetas` | Array de palabras en minúsculas, sin acentos y en singular, en lenguaje de problema |
| `notas` | Opcional: límites conocidos, coste, qué haría distinto |

## Etiquetas

Usa las que ya existan en otros repos antes de inventar una; Tardis las lista. Punto de partida: `nicho`, `busqueda-web`, `scraping`, `rss`, `youtube`, `transcripcion`, `audio`, `newsletter`, `seo`, `keyword`, `tendencia`, `llm`, `prompt`, `rag`, `wiki`, `email`, `marca`, `agente`, `hook`, `worktree`, `windows`, `android`, `cms`, `pdf`, `api`, `cola-de-trabajos`, `sqlite`.

## Ejemplo

```json
{
  "version": 1,
  "problema": "Curar creadores de YouTube de un nicho con criterio editorial.",
  "piezas": [
    {
      "id": "descubrimiento-por-nicho",
      "nombre": "Descubrimiento semántico de canales por nicho",
      "problema": "Encontrar canales de YouTube de un nicho sin tener una lista previa.",
      "que_hace": "Pide al modelo una lista corta y justificada de canales y fuentes usando búsqueda web; la respuesta sale en JSON estricto. No da métricas: eso lo hace después la API de YouTube.",
      "tipo": "servicio",
      "rutas": ["src/llm_discovery.py", "src/prompt_templates.py"],
      "entradas": "Brief del nicho: tema, idioma y país opcional",
      "salidas": "Lista de candidatos con URL, temática, audiencia estimada y fuentes",
      "dependencias": ["OPENAI_API_KEY", "OpenAI Responses API con web_search"],
      "reutilizacion": "copiar",
      "estado": "vigente",
      "etiquetas": ["nicho", "youtube", "busqueda-web", "descubrimiento"],
      "notas": "Cada consulta cuesta una llamada de búsqueda web; cachear por brief."
    }
  ]
}
```

## Reglas

- Una pieza por problema. Si un módulo resuelve dos problemas distintos, son dos piezas con rutas que pueden coincidir.
- `problema` nombra el problema, no la tecnología: «Encontrar temas en alza alrededor de un territorio», no «Script de Google Trends».
- Las rutas se comprueban: una pieza con una ruta que ya no existe aparece como rota en Tardis. Al mover o borrar archivos, actualiza o retira la pieza.
- Una pieza no se borra al dejar de usarse: pasa a `deprecada` y `notas` dice qué la sustituye.

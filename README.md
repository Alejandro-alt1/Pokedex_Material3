#  Spinner con Material Design 3 y Material You: Pokédex con datos de WikiDex (Java)

**Asignatura:** Diseño y Desarrollo de Interfaces Móviles  
**Carrera:** Ingeniería en Sistemas Computacionales  
**Institución:** Tecnológico de Estudios Superiores de Coacalco (TESOEM)  
**Estudiante:** [Tu Nombre Completo]  
**Grupo:** [Tu Grupo]  
**Profesor:** M. en S.C.D. Gustavo Moisés Romero González

---

## 1. Introducción y Fase de Investigación

### Concepto de Componente: Spinner
En Android, un **`Spinner`** es un componente de UI que proporciona una forma rápida de seleccionar un valor de un conjunto. En su estado normal, muestra el valor seleccionado actualmente. Al tocarlo, despliega un menú flotante con todos los demás valores disponibles, permitiendo al usuario elegir una nueva opción. En Material Design 3, los Spinners adoptan la estética de menús desplegables expuestos (*Exposed Dropdown Menus*), con bordes redondeados consistentes, elevaciones controladas y retroalimentación táctil de Material You.

### Fuente de Datos: WikiDex (API de MediaWiki)
A diferencia de la mayoría de aplicaciones de Pokémon que consumen PokéAPI (en formato JSON directo), esta aplicación se conecta directamente a la **API de MediaWiki de WikiDex** (`https://www.wikidex.net/api.php`).
- **Descarga de la Pokédex:** Se realiza una consulta masiva de la categoría "Pokémon" dividida en 10 generaciones mediante wikitexto. La app procesa las cadenas de texto del servidor para extraer el número nacional, nombre oficial y tipo elemental de cada uno de los 1,025 Pokémon.
- **Detalle de la Ficha:** Al seleccionar un Pokémon, se realiza una petición específica para extraer la introducción del artículo (*TextExtracts*) y la ilustración oficial (*PageImages*).

---

##  2. Las 3 Mejoras Implementadas 

### Mejora 1: Interfaz de Usuario Avanzada (Material Design 3 + Material You)
- **Chips de Tipo Dinámicos con Roles M3:** Se reemplazaron las etiquetas fijas por un `ChipGroup` de Material 3. En lugar de colores hexadecimales duros, los chips se colorean en tiempo de ejecución utilizando roles semánticos de Material 3 (`colorErrorContainer`, `colorPrimaryContainer`, `colorTertiaryContainer`, `colorSecondaryContainer` y sus respectivos contrastes `colorOn*`) mediante `MaterialColors`. Esto asegura que los colores de tipo armonicen automáticamente con el tema del dispositivo en **Modo Claro, Modo Oscuro y paleta dinámica Material You**.
- **Control Explícito de la Ficha:** Se añadió un botón explícito de **Cerrar** (`botonCerrarFicha`) en la cabecera/pie de la tarjeta flotante (`PopupWindow`), complementando el toque fuera de la ventana.
- **Indicador de Resultados:** La barra superior (`MaterialToolbar`) muestra de forma reactiva el conteo exacto de Pokémon filtrados ("151 Pokémon mostrados", "1025 Pokémon en la Pokédex").

### Mejora 2: Filtrado Avanzado por Generación y Búsqueda Cruzada
- **Spinner Secundario de Generaciones:** Se introdujo un segundo `Spinner` en la tarjeta principal (`spinnerGeneracion`) que permite segmentar la Pokédex Nacional en 10 opciones:
    - *Todas las generaciones (1–1025)*
    - *1.ª Gen · Kanto (#0001–#0151)*
    - *2.ª Gen · Johto (#0152–#0251)*
    - ... hasta la *9.ª Gen · Paldea (#0906–#1025)*.
- **Filtrado Bidireccional en Tiempo Real:** Al cambiar de generación, se actualiza automáticamente el `PokemonSpinnerAdapter` mediante `notifyDataSetChanged()`. El buscador inteligente ahora busca **únicamente dentro de la generación activa** (o en toda la Pokédex si se selecciona "Todas"), permitiendo búsquedas rápidas por parte del nombre o número nacional exacto.

### Mejora 3: Caché Persistente Offline-First y Actualización Controlada
- **Persistencia en Disco (`pokedex_cache.json`):** Al descargar la lista completa desde WikiDex, se serializa y guarda en el directorio interno `getCacheDir()`, registrando la fecha y hora de la última sincronización.
- **Funcionamiento Offline-First:** Al iniciar la app, se lee instantáneamente desde la caché local sin consumir red, permitiendo el uso completo de la Pokédex sin conexión. Se muestra el estado `"Cargado desde caché local (1025 Pokémon) · Última act: DD/MM/AAAA HH:MM"`.
- **Caché de Fichas Consultadas:** Las descripciones e imágenes de los Pokémon abiertos se almacenan en un subdirectorio `fichas/`, permitiendo reabrir fichas previamente visitadas sin acceso a Internet.
- **Actualización Bajo Demanda:** Un botón de actualización (`↻`) en la `MaterialToolbar` permite forzar una recarga fresca desde los servidores de WikiDex y actualizar la caché.

---

## 3. Fase de Diseño (UI/UX)

### Boceto / Sketch Inicial
Trazos conceptuales iniciales realizados a mano alzada para definir la distribución de la pantalla principal y la ventana emergente:

![Sketch Conceptual de la Interfaz](docs/imagenes/sketch_pokedex.jpg)

### Wireframe Estructural (Baja Fidelidad)
Esquema de componentes y jerarquía visual en escala de grises:

![Wireframe Estructural](docs/imagenes/wireframe_pokedex.jpg)

### Mockup de Alta Fidelidad (Material Design 3)
Maquetación visual final en Modo Claro y Modo Oscuro aplicando la paleta de Material You:

![Mockup de Alta Fidelidad](docs/imagenes/mockup_pokedex.jpg)

---

## 4. Fase de Implementación (Capturas del Emulador)

### A. Tema Claro, Modo Oscuro y Paleta Dinámica (Material You)
Comparativa de la pantalla principal adaptándose automáticamente al tema del sistema y a distintas paletas de color dinámicas de Material You (azul en modo claro y acento alternativo en modo oscuro), mostrando el filtro de generación activo:

| Modo Claro (Material You) | Modo Oscuro (Paleta Alternativa) |
| :---: | :---: |
| ![Pantalla Principal Modo Claro](docs/imagenes/Index_claro.png) | ![Pantalla Principal Modo Oscuro](docs/imagenes/index_oscuro_alt.png) |

### B. Ficha Flotante (`PopupWindow`) con Chips Semánticos Material 3
Demostración de la tarjeta flotante coloreando dinámicamente los chips según el tipo elemental del Pokémon mediante roles de contenedor de Material 3 (verde para tipo Planta y rojo para tipo Fuego) junto con el botón explícito de cierre:

| Pokémon Tipo Planta (Contenedor Verde) | Pokémon Tipo Fuego (Contenedor Rojo) |
| :---: | :---: |
| ![Ficha Tipo Planta](docs/imagenes/Pokemon_card1.png) | ![Ficha Tipo Fuego](docs/imagenes/Pokemon_card2.png) |

### C. Funcionamiento Offline-First (Caché Local de Lista y Fichas)
Comprobación de la aplicación operando completamente sin conexión a Internet, cargando los 1,025 Pokémon desde `pokedex_cache.json` y abriendo fichas previamente consultadas desde `getCacheDir()/fichas/`:

| Carga de Lista sin Conexión | Apertura de Ficha sin Conexión |
| :---: | :---: |
| ![Lista Offline](docs/imagenes/Carga_lista_sinconexion.png) | ![Ficha Offline](docs/imagenes/Carga_card_sinconexion.png) |
---

## 5. Estructura de Clases del Proyecto

- **`MainActivity.java`**: Controlador principal de la UI. Gestiona la lógica de ambos Spinners, el motor de búsqueda combinada, la descarga/caché de red y la invocación de la ficha flotante (`PopupWindow`).
- **`PokedexCache.java`**: Gestor de persistencia en disco (`getCacheDir()`). Serializa los 1,025 Pokémon en un archivo JSON y almacena en caché local las descripciones y recursos de imagen consultados.
- **`WikiDexCliente.java`**: Conector HTTP asíncrono con la API de MediaWiki de WikiDex.
- **`PokemonSpinnerAdapter.java`**: Adaptador personalizado para renderizar cada elemento del `Spinner` con formato `#0000 Nombre` y estilo Material 3.
- **`Pokemon.java` & `DetallePokemon.java`**: Modelos de datos para representar las entidades Pokémon y sus fichas descriptivas.
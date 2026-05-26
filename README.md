# 🌌 Aura - Gestor de Tareas & Productividad Elegante

Aura es una aplicación de gestión de tareas offline-first, diseñada de manera nativa para Android con un enfoque estético, minimalista y de alto rendimiento. Aura utiliza Jetpack Compose y la especificación más reciente de Material Design 3 para ofrecer una interfaz fluida, interactiva y con un tema visual oscuro de tipo "Cosmic Twilight" de alta gama.

---

## 🚀 Puntos Fuertes (Características Destacadas)

*   **⚡ Visualización Adaptativa (Tarjetas vs. Lista):** Cambia dinámicamente el estilo visual de visualización de tus tareas con un solo botón en la barra superior. Disfruta de un formato de tarjetas ampliado para mayor comodidad y legibilidad visual, o de una lista ultra compacta para un escaneo diario rápido.
*   **📐 Panel de Métricas Dinámico Colapsable:** Diseñado para evitar la fatiga visual. El panel de progreso del día y las tarjetas de filtros rápidos de tiempo (Hoy, Vencidas, Próximos 7 días, Sin fecha) se pueden contraer o expandir instantáneamente mediante el botón principal **"Panel"**, liberando la pantalla para concentrarse totalmente en las tareas registradas.
*   **🔒 Privacidad y Control Total de tus Datos (Offline-First):** Toda la información se gestiona localmente en un archivo de base de datos cifrado. 
*   **🔄 Copias de Seguridad Encriptadas:** Exporta tus datos localmente en formato cifrado JSON para mover tu historial con total seguridad, y restáuralo al instante en cualquier otro dispositivo.
*   **🧭 Filtros Inteligentes Multidimensionales:** Filtra instantáneamente por categorías con tags de hermosos colores predestinados (Trabajo, Personal, Salud, Compras, Ideas, Estudios) combinados con filtros de estado (Todas, Pendientes, Completadas) y búsquedas recursivas por texto en tiempo real.
*   **⏰ Notificaciones Locales de Alta Precisión:** Utilizando el programador del sistema nativo y `WorkManager`, Aura despierta al dispositivo en el momento exacto para recordar vencimientos, optimizando el consumo de batería.
*   **📊 Estadísticas de Rendimiento Visuales:** Visualizador de gráficos dinámicos integrados nativamente para realizar un seguimiento del cumplimiento diario de metas y mantener altas rachas de productividad.

---

## 🛠️ Cómo Funciona (Arquitectura y Stack Tecnológico)

El proyecto está diseñado bajo prácticas de desarrollo modular con patrones de arquitectura robustos y modernos:

*   **Arquitectura MVVM (Model-View-ViewModel):** Desacoplamiento de la interfaz gráfica y los datos del dominio gracias a la gestión de datos reactiva mediante la API `StateFlow` y `collectAsStateWithLifecycle()`.
*   **Base de Datos Local (Room Database):** Persistencia nativa orientada a objetos en SQLite que garantiza almacenamiento en caché offline en cualquier escenario.
*   **Concurrencia con Kotlin Coroutines y Flow:** Flujos de datos reactivos asíncronos sin bloqueos de la interfaz para búsquedas o transacciones complejas.
*   **Jetpack Compose:** Interfaz de usuario declarativa en su totalidad, animada por transiciones suaves de Material 3 y layouts receptivos.
*   **Android WorkManager:** Programación y ejecución confiable de tareas de segundo plano, garantizando notificaciones precisas de alertas de tareas.

---

## ⚙️ Pasos para Clonar y Ejecutar el Proyecto

Si deseas descargar Aura, compilarlo localmente y probarlo en tu emulador o dispositivo real, sigue detalladamente las instrucciones a continuación:

### 🎒 Requisitos Previos

Asegúrate de tener instalado en tu estación de trabajo lo siguiente:
- **Android Studio** (versión Ladybug, Koala o posterior recomendada).
- **JDK 17** o JDK 21 configurado por defecto en la máquina local.
- Un dispositivo físico Android o cargado un Emulador con nivel de API 26+ (compatible con notificaciones y persistencia de alarmas).

---

### 💻 Guía de Clonación y Ejecución

#### 1. Clonar el repositorio
Abre una terminal en tu computadora y clona el proyecto con el siguiente comando de Git:
```bash
git clone https://github.com/tu-usuario/aura-task-manager.git
```

#### 2. Abrir en Android Studio
1. Abre Android Studio.
2. Haz clic en **File > Open** o **Open an Existing Project**.
3. Selecciona la carpeta raíz donde clonaste el proyecto y espera a que Android Studio inicialice el sistema de compilación de Gradle.

#### 3. Sincronizar y Descargar Dependencias
Android Studio descargará automáticamente las dependencias declaradas en el catálogo de versiones `libs.versions.toml`. Puedes verificar que se sincronicen correctamente ejecutando la tarea Gradle correspondiente desde la barra de herramientas.

#### 4. Compilar la aplicación en Local
Para compilar la aplicación y asegurarte de que todo buildee de manera impecable, ejecuta los comandos estándar o utiliza la consola de tu terminal dentro del proyecto:
```bash
gradle assembleDebug
```

#### 5. Ejecutar Pruebas Unitarias
El proyecto cuenta con un conjunto de pruebas unitarias locales y de integración basadas en **Robolectric** y **Roborazzi**:
```bash
gradle :app:testDebugUnitTest
```

#### 6. Instalar y Desplegar
Conecta tu dispositivo móvil o inicia tu emulador en Android Studio, luego presiona el botón verde de reproducción **"Run"** (`Shift + F10`) para generar el fichero APK e instalar Aura de manera inmediata.

---

## 🎨 Diseño Visual

*   **Tema Oscuro Cosmic Slate:** Paleta balanceada de negros y morados profundos para evitar sobreesfuerzos lumbares o fatigas oculares durante noches largas de planificación.
*   **Ripples y Feedback Táctil Integrado:** Gestos suaves para el cambio de tareas y vistas del panel para mantener un comportamiento premium e inmersivo en todo momento.

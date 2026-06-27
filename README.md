<p align="center">
  <img src="assets/logo.png" width="128" height="128" alt="IronPulse Logo" />
</p>

<h1 align="center">IronPulse</h1>
<p align="center"><i>Kotlin Multiplatform Mobile App</i></p>
<p align="center"><a href="README_EN.md">English</a></p>



Este es un proyecto personal y de código abierto desarrollado como hobby para explorar el desarrollo móvil multiplataforma y mejorar el seguimiento de entrenamientos. A pesar de ser un pasatiempo, está diseñado bajo estándares profesionales de ingeniería de software para asegurar un código limpio, legible y escalable.

La aplicación está construida con **Kotlin Multiplatform (KMP)** y **Compose Multiplatform**, compartiendo más del 85% de la interfaz de usuario y la lógica de negocio en Android e iOS, integrando al mismo tiempo APIs de sistema para notificaciones y temporizadores en segundo plano.

---

## Capturas de Pantalla

Recorrido visual por las pantallas de la aplicación en ejecución:

| Estado de Recuperación | Calendario e Historial | Tracker de Fuerza |
| :---: | :---: | :---: |
| ![Estado de Recuperación](assets/dashboard.png) | ![Historial y Calendario](assets/calendar.png) | ![Rutina de Fuerza](assets/workout_tracker.png) |

| Temporizador Cardio HIIT | Temporizadores en Segundo Plano |
| :---: | :---: |
| ![Cardio HIIT](assets/cardio_timer.png) | ![Notificación de Descanso](assets/rest_notification.png) |

---

## Características Principales

*   **Monitoreo del Estado de Recuperación:** Permite visualizar de forma gráfica la fatiga de tus grupos musculares. La aplicación incluye una representación anatómica (vista frontal y trasera) interactiva que cambia de color según el estado del músculo: fatigado (rojo, menos de 24 horas), en recuperación (amarillo) o listo para entrenar (gris).
*   **Gestión de Series en Rutinas de Fuerza:** Registro progresivo de ejercicios. Permite marcar las series que vas completando, visualizar repeticiones objetivo y controlar los tiempos de descanso de manera ordenada.
*   **Temporizador Cardio HIIT:** Un temporizador circular diseñado específicamente para rutinas de intervalos de alta intensidad. Permite pausar, sumar tiempo extra (+5 segundos) o saltar el calentamiento según el ritmo del entrenamiento.
*   **Historial de Entrenamientos:** Calendario mensual interactivo que registra los días de actividad física y muestra un listado detallado con la duración exacta de cada sesión reciente.
*   **Temporizador de Descanso en Segundo Plano:** El contador de tiempo continúa ejecutándose si sales de la aplicación o bloqueas el dispositivo, emitiendo una notificación nativa en cuanto debes iniciar la siguiente serie.

---

## Arquitectura del Proyecto

El código compartido dentro del directorio `shared` sigue principios de **Clean Architecture** organizado por características (*Feature-First*):

*   **`core/`** ([shared/src/commonMain/kotlin/com/example/gym/core](./shared/src/commonMain/kotlin/com/example/gym/core)): Utilidades de formato de tiempo, extensiones y el gestor de notificaciones multiplataforma (`TimerNotificationManager`).
*   **`data/`** ([shared/src/commonMain/kotlin/com/example/gym/data](./shared/src/commonMain/kotlin/com/example/gym/data)): Repositorios y almacenamiento local del historial y el estado muscular.
*   **`domain/`** ([shared/src/commonMain/kotlin/com/example/gym/domain](./shared/src/commonMain/kotlin/com/example/gym/domain)): Modelos de datos del dominio y lógica de negocio pura.
*   **`feature/`** ([shared/src/commonMain/kotlin/com/example/gym/feature](./shared/src/commonMain/kotlin/com/example/gym/feature)): Módulos de pantalla (dashboard, calendar, strength, cardio, settings) con sus respectivos ViewModels y componentes de interfaz en Compose.
*   **`di/`** ([shared/src/commonMain/kotlin/com/example/gym/di](./shared/src/commonMain/kotlin/com/example/gym/di)): Contenedor para la inyección de dependencias.

---

## Estructura Multiplataforma (KMP)

Organización de código compartida utilizando la estructura modular estándar:

*   **`/shared`** ([/shared/src](./shared/src)): Contiene toda la lógica común y vistas en Compose Multiplatform.
    *   `commonMain`: Punto central común para Android e iOS.
    *   `iosMain`: Implementación de notificaciones del sistema de Apple y enlaces de Live Activities.
*   **`/iosApp`** ([/iosApp](./iosApp/iosApp)): Contenedor nativo en SwiftUI para iOS.
*   **`/androidApp`**: Punto de entrada de la aplicación para Android.

---

## Cómo Ejecutar la Aplicación

### Requisitos Previos
*   **Desarrollo**:
    *   **Android Studio** (Koala o superior) con el plugin Kotlin Multiplatform.
    *   **Xcode** (necesario solo para compilar y ejecutar en iOS).
    *   Java Development Kit (JDK) 17 o superior.
*   **Dispositivo de Ejecución (Android)**:
    *   **Versión Mínima**: Android 7.0 (API 24 - Nougat) o superior.
    *   **Versión de Destino (Target SDK)**: Android 16 (API 36).

### Ejecución en Android
Para compilar y empaquetar la aplicación de Android en modo debug, ejecuta en tu terminal:
```bash
./gradlew :androidApp:assembleDebug
```

### Ejecución en iOS

> [!WARNING]
> La versión de iOS **no ha sido probada** en dispositivos reales o simuladores locales por mi parte. El desarrollo de este proyecto de hobby se ha enfocado principalmente en la versión de Android.

Abre el directorio `/iosApp` en Xcode para iniciar el simulador o dispositivo:
1. Abre Xcode.
2. Selecciona **Open project or file** y abre la carpeta `/iosApp`.
3. Selecciona tu dispositivo de pruebas y presiona `Cmd + R` para compilar.

Para aprender más sobre cómo funciona este flujo de desarrollo, puedes revisar la documentación de [Kotlin Multiplatform](https://www.jetbrains.com/help/kotlin-multiplatform-dev/get-started.html).

---

## Agradecimientos Especiales

Este proyecto utiliza ideas y lógica inspiradas en el repositorio [MuscleMap](https://github.com/melihcolpan/MuscleMap) para la representación gráfica y cálculo del mapa de calor de recuperación muscular. ¡Muchas gracias a su creador por compartir su trabajo con la comunidad de código abierto!

---

## Contribuciones y Licencia

Este es un proyecto open source y las contribuciones de cualquier tipo (como sugerencias, reportes de bugs o mejoras en el código) son bienvenidas. Si deseas colaborar:
1. Haz un fork del repositorio.
2. Crea una rama para tu característica (`git checkout -b feature/nueva-mejora`).
3. Envía un Pull Request para revisión.

La aplicación está disponible bajo la licencia **MIT**. Eres libre de usarla, modificarla y distribuirla como desees.
<div align="center">

<img src="Assets/PhoneLab_icon_512x512.png" width="96" alt="Senstrument icon">

# Senstrument

*PhoneLab → Senstrument (2.0)*

**Cada sensor de hardware, estadística del sistema y zona térmica de tu teléfono — en vivo, en una sola pantalla.**

[![Android CI](https://github.com/DrummingBird1/PhoneLab/actions/workflows/android-ci.yml/badge.svg)](https://github.com/DrummingBird1/PhoneLab/actions/workflows/android-ci.yml)
[![Latest release](https://img.shields.io/github/v/release/DrummingBird1/PhoneLab)](https://github.com/DrummingBird1/PhoneLab/releases/latest)

**Leer en otro idioma:** [English](README.md) · [עברית](README.he.md) · Español · [العربية](README.ar.md)

[**⬇ Descargar el último APK**](https://github.com/DrummingBird1/PhoneLab/releases/latest) · [Sitio web](https://senstrument.pages.dev/) · [Política de privacidad](https://senstrument.pages.dev/privacy)

</div>

---

## ¿Qué es Senstrument?

Senstrument es una app de Android para quien quiera saber exactamente qué está haciendo el hardware de su dispositivo en este momento — desarrolladores que prueban el comportamiento de sensores, entusiastas de la tecnología, jugadores vigilando la temperatura, o cualquiera con curiosidad por lo que hay dentro de su teléfono.

Sin anuncios. Sin cuenta. Sin servicios en segundo plano cuando no estás usando la app. La aplicación solo lee sensores y archivos del sistema a los que cualquier app de Android ya tiene acceso y **no tiene permiso de internet**, ni en Google Play ni en GitHub / F-Droid. Todos los detalles en la [Política de privacidad](https://senstrument.pages.dev/privacy).

Senstrument se desarrolló con la ayuda de IA y fue revisada por el desarrollador.

## Capturas de pantalla

<div align="center">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1_measure.png" width="180" alt="Medir">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2_monitor.png" width="180" alt="Monitor">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3_device_check.png" width="180" alt="Revisión">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4_tools.png" width="180" alt="Herramientas">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5_device.png" width="180" alt="Dispositivo">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/6_record.png" width="180" alt="Grabaciones">
</div>

## Funciones

**Medir**

- Lecturas en vivo e historial gráfico de hasta 24 sensores, velocidad y altitud GPS y nivel de sonido, como texto o indicadores circulares
- Gráfico a pantalla completa por sensor, con zoom
- Busca, ordena y oculta tarjetas

**Herramientas**

- Nivel de burbuja, inclinómetro y regla en pantalla
- Brújula con norte verdadero y calibración, y detector de metales
- Luxómetro, vibración y espectro de sonido

**Revisión del dispositivo**

- 18 pruebas guiadas en recorrido rápido, completo o de compra de un teléfono usado
- Guarda resultados y comparte un informe en texto, imagen o PDF

**Grabar**

- Elige sensores y frecuencia, añade marcas o empieza al moverse el teléfono
- Dibuja la ruta GPS de una grabación
- Ve, compara y analiza grabaciones en la app, o compártelas en CSV

**Monitor y dispositivo**

- Laboratorio de batería: potencia de carga y descarga, tiempo estimado, aviso de carga y una semana de historial
- Prueba de estrés que muestra la ralentización por calor y para en un límite de temperatura
- Temperaturas, frecuencias de CPU y prueba de rendimiento con almacenamiento
- Cámaras, códecs, modos de pantalla, nivel DRM y todos los sensores, como texto
- Alertas, widgets de batería, temperatura de la CPU o cualquier sensor y mosaico de Ajustes rápidos

Los sensores varían según el dispositivo; la app indica los que faltan. Inglés, hebreo, español y árabe. Gratis y de código abierto (GPL-3.0). Creada con ayuda de IA y revisada por el desarrollador.

## Senstrument Web

Un panel de sensores complementario basado en el navegador vive en este repositorio, dentro de [`Web/`](Web/), y funciona en vivo en **[phonelab-4de.pages.dev](https://phonelab-4de.pages.dev)** — sin instalación. Refleja lo que la plataforma web expone en tu navegador/dispositivo actual: sensores de movimiento y orientación, GPS, luz ambiente, un test de velocidad de internet, y exportación a CSV/PNG de todo lo que lee. Todo se ejecuta en el cliente; no se envía nada a ningún sitio.

## Descargar

- **APK:** descarga `PhoneLab-v<version>.apk` desde la **[página de Releases](https://github.com/DrummingBird1/PhoneLab/releases)** — cada versión detalla qué cambió en lenguaje sencillo.
- **Obtainium:** añade `https://github.com/DrummingBird1/PhoneLab` para recibir actualizaciones directamente desde los releases.
- **F-Droid:** previsto (la receta está lista). **IzzyOnDroid:** en pausa.
- **Google Play:** próximamente.

Ninguna versión (GitHub / F-Droid ni Google Play) contiene bibliotecas propietarias ni permiso de internet. La versión de Google Play la firma Google, así que cambiar entre Play y un APK requiere desinstalar primero.

## Compilar desde el código fuente

Requisitos: **JDK 21**, Android SDK 36, y el Gradle wrapper (incluido — no hace falta instalar Gradle aparte).

La app tiene dos flavors: `foss` (GitHub, F-Droid y otras tiendas — sin bibliotecas propietarias) y `play` (Google Play, añade el botón de valorar). Ninguno tiene bibliotecas propietarias ni compras dentro de la app.

```bash
cd App
./gradlew assembleFossDebug    # APK debug → app/build/outputs/apk/foss/debug/
./gradlew assembleFossRelease  # APK release → app/build/outputs/apk/foss/release/
./gradlew test                 # pruebas unitarias JUnit
```

Una compilación release firmada necesita una clave de firma: copia `App/key.properties.template` a `App/key.properties` y completa los datos de tu propio keystore. Sin `key.properties`, las compilaciones release igual se generan — solo que sin firmar.

Consulta [AGENTS.md](AGENTS.md) para un recorrido completo de la arquitectura (fragments, clases auxiliares, modelo de permisos, detalles no evidentes) — es el mismo documento de orientación usado para el desarrollo asistido por IA en este repositorio, y también funciona como documentación técnica viva.

## Stack tecnológico

Java, Views clásicas de Android + Material Components (sin Compose), una barra inferior (lateral en pantallas anchas) que cambia de fragment, `WorkManager` para comprobaciones térmicas en segundo plano, un `Service` en primer plano para la grabación CSV, `TileService` para el mosaico de ajustes rápidos, y `AppWidgetProvider` para el widget de pantalla de inicio. El panel web está hecho con Vite + TypeScript, sin framework.

## Estructura del proyecto

```
PhoneLab/
├── App/            el proyecto Gradle — ábrelo en Android Studio
├── Web/            el panel del navegador (Vite + TypeScript)
├── Assets/         textos de la ficha de la tienda, iconos, capturas, changelogs
├── fastlane/       textos, icono y capturas para las tiendas (F-Droid / IzzyOnDroid)
├── Distribution/   receta de F-Droid y guía de tiendas (compilaciones y claves ignoradas por git)
└── archive/        instantáneas congeladas de versiones anteriores
```

## Licencia

Senstrument es software libre bajo la **[Licencia Pública General GNU v3.0](LICENSE)** (GPL-3.0-only). Puedes usarlo, estudiarlo, compartirlo y modificarlo; las versiones modificadas que distribuyas deben mantener la misma licencia con su código fuente disponible.

<!-- solvaris-links:start -->

---

<p align="center">
  <b>Hecho por Solvaris</b><br>
  <a href="https://solvaris-website.pages.dev/es/projects/phonelab/">Página del proyecto</a> · <a href="https://solvaris-website.pages.dev/es/">Más aplicaciones, juegos y extensiones</a>
</p>

<p align="center">
  <a href="https://www.youtube.com/@solvaris-studio"><img src="https://img.shields.io/badge/YouTube-FF0000?logo=youtube&amp;logoColor=white" alt="YouTube"></a>
  <a href="https://www.instagram.com/sol.varis/"><img src="https://img.shields.io/badge/Instagram-E4405F?logo=instagram&amp;logoColor=white" alt="Instagram"></a>
  <a href="https://www.tiktok.com/@solvaris1"><img src="https://img.shields.io/badge/TikTok-000000?logo=tiktok&amp;logoColor=white" alt="TikTok"></a>
</p>

<p align="center">
  Este proyecto es gratuito. Si te resulta útil, puedes apoyar su desarrollo:
</p>

<p align="center">
  <a href="https://ko-fi.com/solvaris1"><img src="https://img.shields.io/badge/Ko--fi-FF5E5B?logo=kofi&amp;logoColor=white" alt="Ko-fi"></a>
  <a href="https://buymeacoffee.com/solvaris"><img src="https://img.shields.io/badge/Buy%20Me%20a%20Coffee-FFDD00?logo=buymeacoffee&amp;logoColor=black" alt="Buy Me a Coffee"></a>
  <a href="https://www.patreon.com/c/Solvaris"><img src="https://img.shields.io/badge/Patreon-FF424D?logo=patreon&amp;logoColor=white" alt="Patreon"></a>
</p>

<!-- solvaris-links:end -->

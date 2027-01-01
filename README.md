<div align="center">

<br/>

<img src="assets/logo.svg" alt="Cardeck app icon" width="168" />

# Cardeck

### Tarjetero Digital 3D para Android

<br/>

[![Release](https://img.shields.io/github/v/release/Frankie-Devs/Cardeck?style=for-the-badge&label=Versi%C3%B3n&color=14B8A6&labelColor=0d1117)](https://github.com/Frankie-Devs/Cardeck/releases/latest)
[![Build](https://img.shields.io/github/actions/workflow/status/Frankie-Devs/Cardeck/release.yml?branch=main&style=for-the-badge&label=Release%20APK&labelColor=0d1117)](https://github.com/Frankie-Devs/Cardeck/actions/workflows/release.yml)
[![Descargas](https://img.shields.io/github/downloads/Frankie-Devs/Cardeck/total?style=for-the-badge&label=Descargas&color=0F766E&labelColor=0d1117)](https://github.com/Frankie-Devs/Cardeck/releases)
[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white&labelColor=0d1117)](https://github.com/Frankie-Devs/Cardeck/releases/latest)
[![Licencia](https://img.shields.io/badge/Licencia-GPL--3.0-blue?style=for-the-badge&labelColor=0d1117)](LICENSE)

<br/>

[**Características**](#caracteristicas) · [**Descarga**](#descarga) · [**Compilación**](#compilacion) · [**Releases**](#releases) · [**Licencia**](#licencia)

<br/>

</div>

> [!NOTE]
> Cardeck funciona **100% en local y sin cuentas**. Todas tus tarjetas, fotografías, datos OCR y notas bloqueadas se almacenan únicamente en tu dispositivo.

---

<div align="center">

<h1><a id="caracteristicas"></a>Características</h1>

<table>
  <tr>
    <td width="50%" valign="top">

#### Vistas 3D y Organización
- **Tres modos interactivos 3D:** **Cascada 3D** tipo mazo, **Carrusel vertical 3D** y **Carrusel horizontal 3D** con inclinación, espaciado y distancia de cámara ajustables en vivo.
- **Carpetas personalizables:** Íconos temáticos, paleta con selector manual y contraste **WCAG**, reordenamiento *drag & drop* y carpeta automática `Sin carpeta`.
- **Modo Foco con giro 3D realista:** Rotación fluida de 180° entre anverso y reverso con iluminación dinámica y sombra de contacto.
- **Búsqueda global instantánea:** Busca en nombre, cargo, empresa, teléfonos, cuentas bancarias, CCI, correos, notas y texto OCR completo.

#### Escaneo Inteligente y OCR
- **Captura con recorte automático:** Escanea anverso y reverso en un solo flujo con **Google ML Kit Document Scanner** o importa imágenes desde galería.
- **Extracción automática de contactos:** Reconoce texto con **ML Kit Text Recognition** y rellena campos editables en línea.
- **Detección bancaria y CCI:** Separa automáticamente cuentas bancarias (14 dígitos y otros bancos) y cuentas interbancarias **CCI** (20 dígitos) de los números telefónicos.
- **Códigos QR integrados:** Detecta y reconstruye códigos QR presentes en las tarjetas mediante **ZXing**.

    </td>
    <td width="50%" valign="top">

#### Notas Privadas y Transferencia
- **Panel deslizable de notas:** Haz *swipe* de derecha a izquierda (o toca el botón superior) para crear múltiples notas por tarjeta, también indexadas en la búsqueda.
- **Bloqueo de privacidad:** Bloquea notas sensibles para impedir su edición o borrado hasta desbloquearlas y excluirlas automáticamente al compartir.
- **Compartir por cercanía (QR sin internet):** Envía una **tarjeta**, una **carpeta completa** o **todo tu tarjetero** vía **Nearby Connections** o como archivo `.cardeck`.
- **ID único y carpeta sugerida:** Reconoce tarjetas repetidas al volver a compartirlas para actualizarlas sin duplicarlas y preselecciona la carpeta de origen con su nombre, ícono y color.

#### Personalización, Respaldo y OTA
- **Diseño adaptable y OLED:** Modos Sistema, Claro y Oscuro, acento personalizado o **Material You**, adaptación a fuentes grandes y fondo negro puro en pantallas OLED.
- **Acciones rápidas de contacto:** Llamar, WhatsApp, correo, web, copiar cualquier campo con un toque o exportar como vCard (`.vcf`) y Contactos de Android.
- **Respaldo completo (`.zip`):** Guarda y restaura carpetas, tarjetas, fotos, códigos QR, notas y toda la configuración de la app.
- **Actualizaciones OTA vía GitHub Releases:** Verifica, descarga e instala automáticamente el APK compatible con el ABI del dispositivo usando el ID inmutable (`1516652283`).

    </td>
  </tr>
</table>

</div>

---

<div align="center">

<h1><a id="descarga"></a>Descarga</h1>

<a href="https://github.com/Frankie-Devs/Cardeck/releases/latest" target="_blank" rel="noopener noreferrer"><img src="https://cdn.jsdelivr.net/gh/JMcrafter26/badges@main/src/assets/supported/android/cozy.svg" alt="Disponible en Android" height="56" /></a>

<br/>

Descarga el último APK firmado (`arm64-v8a`, `armeabi-v7a`, `x86_64` o universal) desde la página de [Releases](https://github.com/Frankie-Devs/Cardeck/releases/latest).

Para la instalación manual (*sideload*) o actualizaciones OTA, habilita **"Instalar aplicaciones desconocidas"** en Android cuando el sistema lo solicite.

</div>

---

<div align="center">

<h1><a id="compilacion"></a>Compilación</h1>

</div>

### Requisitos

- **JDK 21** (Kotlin + Jetpack Compose + Material 3)
- **Android SDK** (`compileSdk 35`, `minSdk 26`, `targetSdk 35`)
- **Gradle Wrapper** incluido en el repositorio

### Comandos

```powershell
# Compilar APK Debug
.\gradlew.bat :app:assembleDebug

# Compilar APK Release (splits ABI + universal)
.\gradlew.bat :app:assembleRelease

# Ejecutar pruebas unitarias
.\gradlew.bat :app:testDebugUnitTest
```

---

<div align="center">

<h1><a id="releases"></a>Releases y Firma</h1>

</div>

- Este repositorio está excluido del hook global (`core.hooksPath = .githooks`).
- El versionado SemVer, los tags `vX.Y.Z`, las notas limpias de actualización, la compilación de APKs con checksums `SHA256SUMS.txt` y la publicación de GitHub Releases se gestionan automáticamente en [`.github/workflows/release.yml`](.github/workflows/release.yml) mediante `Frankie-Devs/workflows` (pipeline de 4 etapas con respaldo local) al hacer merge en `main`.
- La firma fija de Release usa `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` y `ANDROID_KEY_PASSWORD` en GitHub Secrets (o `keystore.properties` en local).

---

<div align="center">

<h1><a id="licencia"></a>Licencia</h1>

</div>

Copyright © 2027 **Frankie Technologies**.

Este proyecto se distribuye bajo la licencia **GNU General Public License v3.0 (GPL-3.0)**. Consulta el archivo [`LICENSE`](LICENSE) para los términos completos y [`NOTICE`](NOTICE) para las atribuciones de librerías de terceros.

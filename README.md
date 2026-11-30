<p align="center"><img src="docs/icono.png" width="96" alt="Icono de Tiempo ES"></p>

<h1 align="center">Tiempo ES</h1>

<p align="center"><b>El tiempo de AEMET e IPMA, sol y luna, mareas, embalses, tu estación Netatmo y cuatro widgets</b></p>

<p align="center"><img alt="versión: 0.4.2" src="https://img.shields.io/badge/versi%C3%B3n-0.4.2-2E7D32"> <img alt="Android: 12+" src="https://img.shields.io/badge/Android-12%2B-3DDC84?logo=android&logoColor=white"> <img alt="GrapheneOS: sin Google" src="https://img.shields.io/badge/GrapheneOS-sin%20Google-1A73E8"> <img alt="Kotlin: Compose" src="https://img.shields.io/badge/Kotlin-Compose-7F52FF?logo=kotlin&logoColor=white"></p>

<p align="center">
  <img src="docs/capturas/tiempo-aemet.webp" width="200" alt="Previsión de AEMET por horas y días">
  <img src="docs/capturas/tiempo-solluna.webp" width="200" alt="Sol y luna con el calendario">
  <img src="docs/capturas/tiempo-embalses.webp" width="200" alt="Embalses de España">
</p>

Es la versión para Android de [Tiempo ES](https://github.com/baltamir1978/AEMET-Netatmo-ios), la app de iOS, escrita desde cero en Kotlin + Jetpack Compose. Funciona sin Google Play (GrapheneOS): ubica y busca sin geocodificador, con el nomenclátor y los términos municipales dentro de la app. Sin clave de AEMET, todo sale de **Open-Meteo** con la misma pantalla.

## Descargar

El APK firmado de la última versión está en **[Releases](../../releases/latest)**: se descarga y se abre en el móvil.

El APK de Releases va **sin claves**: el tiempo sale de Open-Meteo hasta que pongas tu clave de AEMET (gratis en [opendata.aemet.es](https://opendata.aemet.es)) en Ajustes, y Netatmo usa la sesión de Calefacción o la que inicies en Ajustes.

## Qué hace

- Predicción por horas y días, con la curva de temperatura y la lluvia de las próximas 48 h,
  temperatura de la estación de AEMET (la más cercana o una de las cinco más próximas, con su
  distancia y altitud) y **avisos** de AEMET.
- Si AEMET no contesta, la página lo dice; **Ajustes comprueba la clave** y avisa de cuándo caduca,
  y desde dos semanas antes lo recuerda también la página del tiempo.
- **Sin clave de AEMET, todo sale de Open-Meteo** con la misma pantalla.
- **Portugal con el IPMA** (sin clave): previsión, observaciones y avisos; lejos de sus 35
  localidades, Open-Meteo con tu punto exacto (se puede elegir).
- **Una página por ubicación** (la del GPS y las que sigas); el pueblo o el distrito, no sólo el
  municipio, que sale del término municipal en el que estás.
- **Buscador instantáneo** de municipios y pueblos, sin red.
- Aire, polen y UV.
- **Sol y luna** (orto, ocaso, fase, calendario lunar, eventos astronómicos y una fecha a
  elegir) y **mareas del IHM** en la hora del puerto.
- **Embalses**: la reserva de España y por cuencas, tus favoritos, los más cercanos, la ficha de
  cada uno (frente al año pasado y a la media de 10 años) y un mapa, con el boletín semanal de MITECO.
- **Netatmo**: tu estación meteorológica (interior, exterior y pluviómetro) en la pestaña
  Actual, con gráficas al tocar cada medida. Usa la sesión de **Calefacción** si la tienes
  instalada; si no, la suya propia. La estación se pide como mucho cada 10 minutos.
- **Cuatro widgets**: Tiempo (2×2, 4×2 y 4×4), Netatmo, Sol·Luna y Mareas, con la ciudad, el
  puerto, el fondo y su opacidad a elegir, y seis escalas de color según la temperatura. Iconos del tiempo
  dibujados por la app (sol, luna en su fase, nubes, lluvia, nieve, tormenta, niebla), la lluvia
  marcada en azul y, en el grande, la curva de seis horas. El widget de la ubicación actual
  sigue tu posición: se actualiza al volver a la app y, con «Permitir siempre», también con la
  app cerrada.
- **Modo escritorio** (pantallas grandes y ventanas): riel de navegación, contenido centrado,
  flechas para pasar de ciudad y sin recrearse al cambiar el tamaño de la ventana.
- Español, inglés, gallego, euskera y catalán.

## Compilar

```sh
Tools/instalar-entorno.sh      # JDK 17, Android SDK y Gradle en ~/Android, sin sudo
cat >> local.properties <<'X'  # todo opcional; también se puede poner en Ajustes
aemet.apiKey=…
netatmo.clientId=…
netatmo.clientSecret=…
netatmo.refreshToken=…
X
./gradlew testDebugUnitTest lintDebug assembleRelease
```

Hace falta clonar también [droid-common](https://github.com/baltamir1978/droid-common) **en la
carpeta de al lado** (`../droid-common`): el código que comparten las apps de Android, que Gradle
incluye desde ahí. En cada push, GitHub Actions pasa las pruebas y el lint
(`.github/workflows/android.yml`).

Para iniciar sesión en Netatmo desde Tiempo (sin Calefacción), la app de dev.netatmo.com tiene
que tener la Redirect URI `tiempo-netatmo://oauth-callback`; si no, se pega un refresh token.

Ver los widgets y la gráfica sin móvil (los pinta a PNG con Robolectric):

```sh
./gradlew testDebugUnitTest --tests '*WidgetRender*' --tests '*ChartRender*' -Dwidgets.out=/tmp/widgets
```

Traducciones: `Tools/traducciones.tsv` (la clave es el español) → `python3 Tools/i18n.py`.

## Datos

© AEMET · IPMA · Open-Meteo (CC BY 4.0) · © Instituto Hidrográfico de la Marina · Netatmo ·
embalses del Boletín hidrológico de MITECO · mapa © colaboradores de OpenStreetMap ·
pueblos y aldeas de [GeoNames](https://www.geonames.org/) (CC BY 4.0) · términos municipales del
IGN (es-atlas, CC BY 4.0) · contorno de Portugal de Natural Earth (dominio público).

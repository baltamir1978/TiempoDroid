<p align="center"><img src="docs/icono.png" width="96" alt="Icono de Tiempo ES"></p>

<h1 align="center">Tiempo ES</h1>

<p align="center"><b>El tiempo de AEMET e IPMA, sol, luna y eventos astronómicos, mareas, embalses, tu estación Netatmo y cuatro widgets</b></p>

<p align="center"><img alt="versión: 0.6.4" src="https://img.shields.io/badge/versi%C3%B3n-0.6.4-2E7D32"> <img alt="Android: 12+" src="https://img.shields.io/badge/Android-12%2B-3DDC84?logo=android&logoColor=white"> <img alt="GrapheneOS: sin Google" src="https://img.shields.io/badge/GrapheneOS-sin%20Google-1A73E8"> <img alt="Kotlin: Compose" src="https://img.shields.io/badge/Kotlin-Compose-7F52FF?logo=kotlin&logoColor=white"></p>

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

### El tiempo
- **Una página por ubicación**: la del GPS y las que sigas, pasando con el dedo. Dice el pueblo o el
  distrito, no sólo el municipio (sale del término municipal en el que estás).
- **El cielo que hace** de fondo, con la luna en su fase, y un **resumen**: cuándo llueve o nieva, si hiela y si habrá rachas.
- **El paisaje del sitio** al pie del cielo, ilustrado y con la luz del momento (de noche enciende las ventanas): por ahora Madrid, La Granja y la playa de Toranda, en Llanes, que sube y baja con la marea. También de fondo en los widgets de Netatmo y de Sol y Luna.
- **Próximas 48 horas** con la curva de temperatura y la lluvia, **próximos 7 días** y **detalles de
  hoy** (temperatura, humedad, viento, presión, lluvia y mínima/máxima de la última hora).
- **Estación de AEMET**: la más cercana o una de las cinco más próximas, con su distancia y altitud.
- **Avisos** de AEMET (y del IPMA en Portugal) con su nivel y color.
- **Aire, polen y UV**.
- **Sin clave de AEMET, todo sale de Open-Meteo** con la misma pantalla. Ajustes comprueba la clave y
  avisa de cuándo caduca; desde dos semanas antes lo recuerda también la página del tiempo.
- **Portugal con el IPMA** (sin clave): previsión, observaciones y avisos; lejos de sus 35 localidades,
  Open-Meteo con tu punto exacto (se puede elegir).
- **Buscador instantáneo** de municipios y pueblos, sin red: el nomenclátor va dentro de la app.

### Sol, luna y astronomía (pestaña Sol·Luna)
- **Sol**: orto, mediodía solar, ocaso y duración del día.
- **Luna**: fase, porcentaje iluminado, salida y puesta.
- **Cualquier fecha**: con el calendario de arriba se mueven el sol, la luna, el calendario y las mareas.
- **Calendario lunar** de los próximos doce meses: cada día con su fase o su evento; al tocar un día, el
  sol de ese día y lo que pasa en él.
- **Eventos astronómicos**, calculados para tu posición: equinoccios y solsticios; eclipses de sol y de
  luna (total, parcial, anular, penumbral) y dónde se ven; **superlunas y microlunas**; lluvias de
  estrellas (Cuadrántidas, Líridas, Eta Acuáridas, Delta Acuáridas, Perseidas, Leónidas, Gemínidas)
  con su pico y meteoros por hora; conjunciones de planetas y oposiciones; Venus como lucero del alba o
  vespertino; y los días del amanecer y el atardecer más tempranos y más tardíos (desde cuándo las
  tardes se alargan o se acortan). Los de los próximos 30 días, resaltados.

### Mareas
- **Pleamares y bajamares del Instituto Hidrográfico de la Marina** con su hora y altura, en la hora del
  puerto, para el día elegido y los siguientes.
- **70 puertos** del Cantábrico, Galicia, el golfo de Cádiz, el Estrecho y Canarias (y Ceuta, Tánger y Lisboa): los más cercanos a cada ubicación primero, con su
  distancia, y el resto en lista. También desde el interior.

### Embalses
- La **reserva de España** y **por cuencas**, tus **favoritos** y los **más cercanos**.
- La ficha de cada embalse: capacidad, agua embalsada, **las últimas semanas**, el **año hidrológico** y
  **comparado** con el año pasado y con la media de 10 años, y un mapa. Datos del boletín semanal de MITECO.

### Netatmo
- Tu estación meteorológica (interior, exterior y pluviómetro) en la pestaña **Actual**, con gráficas por
  periodos al tocar cada medida. Usa la sesión de **Calefacción** si la tienes instalada; si no, la suya
  propia. La estación se pide como mucho cada 10 minutos.

### Widgets
- **Tiempo** (2×2, 4×2 y 4×4), **Netatmo**, **Sol·Luna** y **Mareas**, con la ciudad, el puerto, el fondo
  y su opacidad a elegir.
- Seis **escalas de color** según la temperatura (mapa clásico, pocas bandas, blanco en el medio, tierra,
  neón y nocturna) e iconos del tiempo dibujados por la app (sol, luna en su fase, nubes, lluvia, nieve,
  tormenta, niebla), la lluvia marcada en azul y, en el grande, la curva de seis horas.
- El de la ubicación actual sigue tu posición: se actualiza al volver a la app y, con «Permitir
  siempre», también con la app cerrada.

### Además
- **Modo escritorio** (pantallas grandes y ventanas): riel de navegación, contenido centrado, flechas
  para pasar de ciudad y sin recrearse al cambiar el tamaño de la ventana.
- Español, inglés, gallego, euskera y catalán.
- Sin Google: ubica y busca sin geocodificador, con los términos municipales dentro de la app.

## Compatible con Jarvis

La app tiene una puerta para [Jarvis](https://github.com/baltamir1978/droid-common) (un asistente personal): desde él se puede preguntar el tiempo de los sitios guardados o de cualquier pueblo, avisos, aire, sol y luna, mareas, embalses y la estación Netatmo. Es un proveedor de contenido (`JarvisDoor`, sobre `JarvisLink` de droid-common) que sólo contesta a la app del asistente, comprobando su firma; sin ella instalada no hace nada.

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

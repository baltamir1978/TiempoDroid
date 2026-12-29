# TiempoDroid — contexto del repositorio

Versión para Android de **Tiempo ES** (AppPersonal, iOS), escrita **desde cero en Kotlin + Jetpack
Compose**. En el móvil se llamará **Tiempo ES**, como en el iPhone. Lo común a las apps de Android
(firma, `versionCode`, secretos, distribución, código compartido) está en el `CLAUDE.md` de la
carpeta de proyectos; aquí va lo propio de esta.

## Estado (29-dic-2026)

**0.6.4 (29-dic-2026; sin ver en el móvil): el paisaje en Netatmo y Sol·Luna, y la playa con su marea.** Tres peticiones de Bruno.
- **Netatmo, «pon el fondo de La Granja»**: el verde pasa a ser el cielo con el palacio (la estación está allí; va fijo, la
  instantánea de Netatmo no guarda coordenadas). Con el fondo de temperatura elegido, sigue el de temperatura.
- **Sol·Luna, «de cada ubicación igual»**: el paisaje del sitio del widget (`sceneryOf`); sin paisaje, el verde de siempre.
- En los dos, el cielo sale de la última previsión guardada de ese sitio (`sceneSky`: el código de la instantánea del widget de
  Tiempo, o despejado si no hay) y la noche se calcula al pintar. `sceneryArt` hace el fondo.
- **La playa de Toranda con la marea** («¿sería ya excesivo?»: no): `tideFraction` (0 bajamar, 1 pleamar, sobre las mareas de
  ayer a mañana del puerto más cercano, `portsByDistance`) mueve la orilla en `Skyline.posada`. `Scenery.coast` marca los
  paisajes de costa. La instantánea guarda esas mareas (`Snapshot.tides`; se piden aparte al guardar y se conservan entre
  guardados) y la fracción se calcula al pintar; la tarjeta las pide con `produceState`. Sin mareas, media marea.

**0.6.3 (29-dic-2026; sin ver en el móvil): el resto de widgets, al tamaño de verdad.** Bruno: «dale una vuelta al resto de
widgets ya que estamos». **Mareas ancho**: la altura a 50 sp y, a la derecha, las mareas de hoy con la próxima en negrita (en
vez del «Luego»). **Los pequeños (2×2)**, cuando miden 200 dp de alto o más: Tiempo añade las tres próximas horas; Netatmo, dos
anillos (humedad de fuera y CO₂) y la lluvia de hoy; Sol·Luna, el largo del día y la luna; Mareas, la marea siguiente.
**El 2×2 no está medido en el móvil**: las pruebas lo pintan a 195 × 218 dp (`real2-*`), que es lo que saldría por la rejilla; si
Bruno manda una captura, afinar con la medida de verdad. Los 4×4 y 4×5 siguen sin tocar (reparten el sitio con pesos).

**0.6.2 (29-dic-2026; sin ver en el móvil): Netatmo y Sol·Luna, también al tamaño de verdad.** Lo mismo que la 0.6.1 en los otros
dos widgets anchos que dejaban sitio vacío a 406 × 218 dp (`roomy`, alto real de 200 dp o más). **Netatmo** enseña los seis
sensores que antes sólo cabían en el grande: fuera, humedad, presión y lluvia; dentro, humedad, CO₂ y ruido, con las dos
temperaturas más grandes. **Sol·Luna** crece entero (horas del sol a 36 sp, la luna a 70 dp). **Mareas** ya lo llenaba: sin tocar.

**0.6.1 (29-dic-2026; sin ver en el móvil): el widget ancho, al tamaño de verdad.** En el móvil de Bruno el 4×2 mide unos
**406 × 218 dp** (medido en su captura), no los 360 × 170 de las pruebas, y quedaba un hueco vacío en medio. Lo pidió él: «que
tengas en cuenta a futuro para todos los widget estas medidas y que replanteemos los datos para que se vean mejor y sin ese
espacio en medio vacío». Cuando el widget ancho mide 200 dp de alto o más (`roomy`, con `realSize`): letra e iconos más
grandes, el resumen de las 24 h en el hueco y seis horas en vez de cinco (si mide 390 dp de ancho o más). Más bajo, como antes.
`WidgetRender` pinta `real-*` a 406 × 218, también Netatmo, Sol·Luna y Mareas (replanteados en la 0.6.2). Los otros tamaños (2×2, 4×4) no están medidos.

**0.6.0 (29-dic-2026; en Play, prueba interna, desde el mismo día; el widget ancho, visto en el móvil de Bruno con la ubicación del GPS en Ciudad Lineal: «funciona»; la tarjeta y los otros dos sitios, sin ver en el móvil): el paisaje del sitio.** Lo pidió Bruno:
además del cielo, «el skyline o un fondo acorde con la ubicación», con el estilo del widget del tiempo de muestra de la app de
Claude (una ilustración a color al pie del cielo). Empieza con sus tres sitios.
- **`Skyline`** (`widget/Skyline.kt`) pinta el paisaje con `android.graphics.Canvas`, igual para la tarjeta y para el fondo del
  widget, en unidades propias (suelo en y = 0, franja de 400 de ancho, relleno a los lados). `Pen.tone` da a cada color la luz
  del momento: se apaga con lluvia, se pierde en la niebla y de noche enciende ventanas (siempre las mismas).
- **Qué sitios**: `Scenery` y `sceneryOf` (`core/SkyLook.kt`), por distancia al centro (Madrid 12 km, La Granja 4, Posada 9), así
  que vale también para la ubicación del GPS. **Las referencias las dio Bruno, no se inventan**: Madrid, los edificios de una
  lámina de skyline (Pirulí, Cuatro Torres, KIO, Oso y Madroño, Cibeles, Colón, Telefónica, Edificio España, Torre de Madrid;
  al redondo y al puente les puse nombre yo: Las Ventas y el de Segovia; Caleido la añadí yo); La Granja, el Palacio Real desde
  los jardines (foto de Wikipedia), con más cielo que edificio; Posada, la playa de Toranda (foto de Wikimedia Commons).
  Para añadir un sitio: pedirle la referencia, una entrada en `Scenery` y su función en `Skyline`.
- **Tarjeta** (`SkyCard`): el paisaje a todo color al pie de la cabecera, que crece 78 dp para no tapar humedad, viento y ocaso.
- **Widget**, sólo con el fondo «Cielo»: el fondo entero (cielo + paisaje) es un mapa de bits del tamaño de verdad del widget
  (`realSize`, de `LocalAppWidgetOptions`; el de `LocalSize` es el de la plantilla y lo deformaría), a 0,6 de resolución por el
  tope de memoria de los mapas de bits. La instantánea guarda `scenery`. **El de Bruno es el ancho (4×2)**: eligió las cinco
  horas encima del paisaje (opción A de tres) y lo pidió «un poco menos difuminado»; por eso `soft` sólo baja lo muy claro
  (tope de luminancia 178) y añade poca bruma. Los 4×4 y 4×5 lo llevan detrás de la cabecera, **sin afinar**.
- Jarvis: no hay dato nuevo, así que no hay orden nueva. Pruebas: `sceneryIsForThePlaceAndItsSurroundings`; `WidgetRender` y
  `ChartRender` pintan `paisaje-*`.

**0.5.0 (28-dic-2026; probada en el emulador con datos de AEMET, sin probar en el móvil; en Play, prueba interna, desde el mismo día): el cielo.** Lo pidió
Bruno: llevar a la app la tarjeta del tiempo que le gustó del panel de Home Assistant (`~/homeassistant/paneles/www/tiempo-card.js`).
- **`SkyCard`** (`ui/SkyCard.kt`) sustituye a la tarjeta verde, a la de 48 horas y a la gráfica: cielo de fondo según el tiempo
  y la noche (`skyGradient`), icono animado, resumen en una frase (`skySummary`: agua o nieve, helada, rachas ≥ 50 km/h) y la
  tira de 48 h con la curva y la lluvia (`HourStrip`). Los días, con barra en la escala de la semana.
- **Iconos nuevos en toda la app y en los widgets** (`WeatherIcons.paintSky`, el diseño de la tarjeta), con la luna en su fase
  real (`SunMoon.phaseFraction`, Meeus; la pestaña Sol·Luna sigue con la edad media de iOS). La noche va por el orto y el ocaso
  del sitio (`isNight`), no por la «n» de AEMET.
- **Widget de Tiempo**: fondo a elegir, Cielo / Temperatura / Verde (`WidgetBackground`). Los ya puestos conservan el suyo
  (`keepOldBackgrounds`, una vez); los nuevos salen con Cielo. Tamaño nuevo, 4×5, con el resumen.
- **Jarvis**: `tiempo` devuelve `resumen_24h`. **Pruebas**: `SkyLookTest`; `ChartRender`, `PageRender` y `DesktopRender` pintan
  pantallas con `RenderApp` (la app de verdad con WorkManager; `DesktopRender` fallaba por no tenerla). Para compilar en `plex`
  hacen falta `JAVA_HOME=~/Android/jdk` y `ANDROID_HOME=~/Android/Sdk`.

**0.4.4 (22-dic-2026; probado en el emulador, no en el móvil): la puerta para Jarvis.** `JarvisDoor`
(`droid-common/JarvisLink`, proveedor `es.altamirano.tiempo.jarvis`) da a la app del asistente los mismos datos
que enseña la app (misma caché y fuentes): `ubicaciones`, `tiempo` (observación, horas, días con tramos, avisos y
aire; el lugar puede ser uno guardado o cualquier núcleo del nomenclátor), `sol_luna`, `mareas` (puerto por
nombre o el más cercano a un sitio), `embalses` (total, favoritos, por nombre o cuenca) y `netatmo`.
**Toda función nueva debe tener su orden ahí.** En el emulador: La Granja, Ribadesella (tiempo y mareas),
sol y luna de Madrid y El Atazar contestan bien; Netatmo sin probar (no está configurado allí).

**0.4.3 (20-dic-2026; sin probar en el móvil): arreglos de la revisión general del código.**
- **Vistas previas de los widgets: en el selector del launcher salían en blanco porque sólo tenían el hueco de «cargando». Cada widget da ahora un `providePreview` con datos de ejemplo y `publishWidgetPreviews` lo registra con `setWidgetPreviews` (Android 15 o posterior; una vez por versión, y lo que el sistema no admita por su límite se reintenta en otro arranque).** Tiempo y Netatmo enseñan datos inventados (Madrid, una estación de ejemplo), no los de verdad; Sol·Luna calcula el de hoy en Madrid y Mareas pinta una marea de ejemplo.
- **Gráficas de Netatmo**: «Mes» y «3 Meses» compartían caché (misma escala `1day`) y durante una hora el segundo que se abría enseñaba los datos del primero. La clave de `Netatmo.measure` lleva ahora el día de comienzo.
- **Open-Meteo**: se le mandan las coordenadas con dos decimales (~1 km; su malla es más gruesa) y el aire y el UV se guardan 30 min en memoria en vez de pedirse en cada recarga.
- `USER_AGENT` sin número de versión (decía «0.1»).
- `SecureFile` (en `droid-common`) ya no pierde lo escrito si el renombrado falla.
- Sin tocar: `WeatherRepo.primed()` sigue leyendo la caché en el hilo de la pantalla (es a propósito, para pintar al instante; si se notan tirones al pasar de ciudad, mirar ahí).

**Probada en el móvil (24-nov-2026):** Bruno la da por buena («tiempoes ok»).

**0.4.2 (26-nov-2026): por Google Play.** Mismo código que la 0.4.1. Desde el 26-nov-2026 Tiempo
ES se reparte por la prueba interna de Google Play (ver el `CLAUDE.md` de `~/Proyectos`), firmada
con la clave de siempre (`tiempo-release`), así que la huella que comparte con Calefacción no
cambia. La 0.4.1 salió en Play con la «protección automática» que Play activa por defecto; Bruno
pidió quitarla y esta versión se publicó ya sin ella.

**0.4.1 (22-nov-2026): aspecto Material 3 Expressive, como GpsDroid.** Lo pidió Bruno («dale una vuelta al aspecto del resto de apps con este lenguaje de diseño; lo seleccionado debería estar en un verde clarito, no en el mismo gris»). El tema sale de `droid-common` (`ui/Expressive.kt`: `AppTheme` = `MaterialExpressiveTheme` + `MotionScheme.expressive()` + esquinas grandes, y `withBrandSelection`, que pone `secondaryContainer` —chips, indicador de la barra, botones segmentados— en un tono clarito del color de la app). material3 1.5.0-rc01 en todas. Los verdes de siempre; la barra inferior pasa a cristal (`GlassNavigationBar`) con el indicador en verde clarito (antes, `primaryContainer` casi blanco). APK en `~/Documentos/Tiempo-0.4.1.apk`.

**0.4 (13-nov-2026): pestaña «Embalses».** La reserva de España y por cuencas, tus favoritos, los cinco más cercanos (a la ubicación del GPS o a la primera ciudad que sigues), buscador, ficha de cada embalse (esta semana frente a la misma del año pasado y a la media de 10 años, el año hidrológico y las últimas semanas) y un mapa de OpenStreetMap con los embalses coloreados según su llenado. Embalses.net no tiene API: los datos salen de los servicios públicos de ArcGIS del **Boletín hidrológico de MITECO**, sin clave (`services-eu1.arcgis.com/RvnYk1PBUJ9rrAuT/arcgis/rest/services/Embalses_Mapa`, la semana en curso, y `Embalses_Total`, el histórico semanal desde 1988, con un máximo de 2.000 filas por consulta). El año pasado y la media de 10 años se calculan con la semana más cercana y coinciden con embalses.net. La lógica está en `core/Embalses.kt` (con `EmbalsesTest` y sus dos muestras), la red y la caché en `data/EmbalsesRepo.kt` y las pantallas en `ui/Embalses.kt`. El mapa es `osmdroid` 6.1.20 (dependencia nueva: Bruno prefirió un mapa de OSM a uno dibujado o a uno por cuencas); las teselas de OSM piden nuestro `User-Agent` y la atribución, que está en el mapa y en Ajustes. Textos nuevos en `Tools/traducciones.tsv` (380 claves). Se escribió el 11-nov en el portátil sobre la 0.3.9 y el 13-nov se puso encima de la 0.3.13: la pestaña entra en `AdaptiveNavigation` y sus listas usan `gutter()`. Pasan las 44 pruebas y lint. La release firmada se abrió en el emulador (AVD `prueba`, Android 15): arranca, la pestaña carga la reserva y los embalses más cercanos y el mapa abre con su leyenda, sin caídas; no se pudo ver si las teselas se pintan (sin ventana, las capturas salen en negro). **Confirmada por Bruno en el móvil el 13-nov-2026**: el mapa se ve bien (las teselas de OSM se pintan) y el resto de la pestaña (favoritos, buscador, ficha) «está todo». El modo escritorio, probado por Bruno el 25-nov-2026. APK en `~/Documentos/Tiempo-0.4.apk`.

**0.3.13 (13-nov-2026): aviso de caducidad de la clave de AEMET en la página del tiempo** desde 14 días antes (`aemetKeyWarning` en `data/Data.kt`, en el pie de la página; con sus traducciones). El `state` de OAuth de Netatmo se guarda en disco (`netatmo-oauth-state.bin`) y **se exige a la vuelta del navegador** (antes, si Android mataba la app durante el inicio de sesión, no se comprobaba). El certificado de depuración sólo se acepta como firma de Calefacción en builds de depuración. `app_name` ya no se pide traducido; reglas de copia de seguridad explícitas (`res/xml/data_extraction_rules.xml`). El `Text` propio de `ui/Theme.kt` pasa los argumentos por nombre (Material 3 metió `autoSize` en medio). APK en `~/Documentos/Tiempo-0.3.13.apk`.

**Común a las cinco apps (13-nov-2026):** dependencias al día (Gradle 9.9.1, AGP 9.5.1 con Kotlin integrado —ya no se aplica `kotlin.android`—, Kotlin 2.4.21, Compose BOM 2026.09, `compileSdk` 37, `targetSdk` 36); **código compartido en `../droid-common`** (aquí: `SecureFile` y las piezas de modo escritorio; `ui/Adaptive.kt` se queda con el riel y su `gutter`), que hay que tener clonado al lado (`includeBuild` en `settings.gradle.kts`); **CI** en GitHub Actions (`.github/workflows/android.yml`: pruebas, lint y APK de depuración en cada push); `lintDebug` pasa sin errores y forma parte de la comprobación (`./gradlew testDebugUnitTest lintDebug`). `NonObservableLocale` va como aviso: al cambiar el idioma Android recrea la actividad. **Nada de esto está probado en el móvil.**

**0.3.12: compila y pasan las pruebas.** APK en `~/Documentos/Tiempo-0.3.12.apk`.
0.3.12: el widget de la ubicación actual seguía sin cambiar de sitio. Causas: (1) sólo se localizaba al crearse la pestaña Tiempo (`LaunchedEffect(Unit)`): volver a la app ya abierta en segundo plano no localizaba; ahora en cada `ON_RESUME` (`LifecycleResumeEffect`). (2) Con la app cerrada, Android no da la ubicación sin `ACCESS_BACKGROUND_LOCATION`: el `RefreshWorker` caía siempre al sitio guardado. Ahora se pide «Permitir siempre» (diálogo una vez si hay widget de la ubicación actual, y botón en Ajustes → Ubicación). Con él: `HourlyWorker` localiza cada hora (`refreshCurrentPlace`: recarga si cambió el nombre o el dato tiene > 3 h) y el proveedor pasivo (`LocationStore.watch`, PendingIntent → `LocationReceiver` → `CurrentPlaceWorker`) recoge gratis las posiciones que piden otras apps. (3) La estación encontrada al cargar una ubicación actual ya vieja la volvía a guardar como actual (`onStation` en `TiempoApp`): ahora sólo si las coordenadas coinciden.
0.3.11: el widget de la ubicación actual se quedaba en el sitio de antes (San Blas-Canillejas con la app ya en Fuencarral): la página sólo volvía a guardar lo del widget si cambiaba el municipio, y los dos distritos son Madrid. Ahora también si cambia el nombre, y al localizar al abrir la app se guarda siempre (antes sólo al conceder el permiso).
0.3.10: **modo escritorio**: en ventana ancha (modo escritorio, tableta) el contenido se centra a 720 dp con el margen como `contentPadding` (la rueda del ratón desplaza también sobre él), y la actividad no se recrea al redimensionar (`configChanges`). Piezas en `ui/Adaptive.kt`; probado en modo escritorio por Bruno (25-nov-2026: funciona en todas). En ventana ancha, riel a la izquierda en vez de barra inferior (`AdaptiveNavigation`) y flechas para pasar de ciudad (los puntos también se pueden tocar). `DesktopRender` pinta la página de una ciudad a 1280×800 dp como los widgets.
0.3.9: la configuración del widget ya no queda bajo la barra de estado y la cámara (`safeDrawingPadding`: con targetSdk 35 todo va de borde a borde).
0.3.8: en la configuración de cada widget, el interruptor «Color según la temperatura» se guarda al
momento (antes sólo al tocar una ciudad: al volver atrás se perdía) y **opacidad del fondo** (0–100 %,
en los cuatro; `LocalWidgetOpacity`, el degradado y la playa se pintan ya con ese alfa); botón «Listo»
en todos y la ciudad o el puerto actuales marcados.
0.3.7: cabeceras a la misma altura en todas las pestañas (Sol·Luna y Ajustes bajo la barra de estado; las barras de título, de 48 dp en vez de 64) y el calendario lunar sin iconos cortados (el `lineHeight` de 24 sp por omisión no cabía en la celda).
0.3.6: los widgets hacen caso a la ciudad o el puerto elegidos al ponerlos (ver «Trampas de Glance»).
0.3.5: el icono principal del widget de Tiempo, grande y superpuesto en la esquina (no empuja
las horas); Netatmo, Sol·Luna y Mareas rehechos con letra fina grande, anillos e iconos mayores y
menos hueco (Sol·Luna con la duración del día; Mareas con la marea siguiente a la próxima).
0.3.4: la gráfica de temperatura de la app rehecha como la de iOS (curva suave naranja, eje de
grados, lluvia en barras en su franja, horas alineadas con sus puntos: antes se descuadraban
hasta 5 h); widget de Tiempo con letra e iconos más grandes y la lluvia marcada en azul con su
gota (en el grande, barras con su porcentaje bajo la curva).
0.3.3: widgets rehechos con el aire de Breezy Weather: iconos del tiempo dibujados por nosotros
(`widget/WeatherIcons.kt`: sol, luna en su fase, nubes, gotas, copos, rayo, niebla; nada de
emojis), temperatura grande en letra fina, el aviso como etiqueta y en el grande la curva de seis
horas. 0.3.2: selector de estación con las 5 más próximas (la lista de AEMET trae una fila por
estación y hora: hay que deduplicar), «AEMET no disponible: …» en la página si cae a Open-Meteo, y
Ajustes comprueba la clave y dice cuándo caduca (si la de Ajustes caduca antes que la del APK,
manda la del APK).

**Ver los widgets sin móvil:** `./gradlew testDebugUnitTest --tests '*WidgetRender*' --tests '*ChartRender*'
-Dwidgets.out=<carpeta>` los pinta a PNG, y la gráfica de la app (`captureToImage` se cuelga en
Robolectric: se pinta la vista a mano) (Robolectric, Glance → RemoteViews). Las esquinas salen
rectas y las fechas en inglés sólo ahí.

Hecho, traducido de la app de iOS:
- **Tiempo**: una página por ubicación (GPS y las que sigues), pasando con el dedo, cada una con
  su caché; tarjetas como `AemetCityView`: avisos, la grande en degradado verde (temperatura de
  la estación si es de hace ≤ 2 h, si no la de esta hora), 48 horas, curva de temperatura, 7 días,
  detalles de hoy, estación, aire·polen·UV (Open-Meteo) y fuente.
- **AEMET** en dos pasos, peticiones espaciadas 1,2 s, reintento si 429 y caché en disco a la
  que se vuelve si falla. **Si AEMET no da nada (sin clave, caducada o caída), Open-Meteo**
  adaptado a las mismas estructuras, como en iOS sin clave.
- **Avisos CAP**: el `.tar` de la comunidad, punto en polígono, el nivel más alto por fenómeno,
  sin los ya caducados.
- **Ubicación sin geocodificador** (no hay sin Google Play): `LocationManager`, el municipio por
  **término municipal** (punto en polígono sobre `assets/Recintos.bin`, IGN vía es-atlas 0.6.0,
  `Tools/build_recintos.py`; el punto más cercano sólo si no cae en ninguno), el núcleo del
  nomenclátor (`assets/Nucleos.tsv`) y los distritos de Madrid (`assets/Distritos.tsv`).
  **Buscador instantáneo** sin red, con las 35 localidades del IPMA.
- **Portugal con el IPMA** (0.3, `core/Ipma.kt`): previsión (`aggregate`), observación de la
  estación más cercana y avisos, adaptados a las estructuras de AEMET. Un sitio es portugués por
  su código `pt-<globalId>`. Fuente: el IPMA si su localidad está a ≤ 25 km, si no Open-Meteo; se
  cambia tocando la tarjeta del sitio (selector de fuente, como en iOS). Los avisos, siempre del
  IPMA. Para el GPS: si no cae en un término de España y sí en el contorno de Portugal
  (`assets/Portugal.txt`, Natural Earth 10m, `Tools/build_portugal.py`), en Madeira o Azores, o a
  12 km de una localidad del IPMA (la costa de Natural Earth es gruesa).
- **Netatmo** (0.3): **la estación meteorológica** (base interior, módulo exterior `NAModule1` y
  pluviómetro `NAModule3`), no el termostato. Pestaña **Actual** (sólo si está configurado) con
  exterior e interior, pilas de los módulos y avisos del pluviómetro; **gráficas** al tocar cada
  tarjeta (semana, mes, 3 meses, año; la lluvia con `sum_rain` en tiempo real y el pluviómetro
  re-detectado si cambió); **widget** en tres tamaños con anillos (mapas de bits) y fondo verde o
  según la temperatura; refresco cada hora si hay widget. **Sesión compartida con Calefacción**:
  su proveedor `es.altamirano.calefaccion.netatmo` da un `access_token` válido sólo a Tiempo
  firmada con su clave, y Tiempo comprueba la firma de Calefacción (`SharedSession`). Si no, sesión
  propia: credenciales en Ajustes y refresh token pegado (como iOS) o inicio de sesión en el
  navegador con `tiempo-netatmo://oauth-callback` (hay que darla de alta en dev.netatmo.com).
  Cifrada con una clave del Keystore. **La estación se pide como mucho cada 10 min** (caché en
  disco común a la app y al widget), por los límites de Netatmo (ver «Límites de Netatmo»).
- **Sol·Luna**: traducción línea a línea de `SunMoonService` (NOAA); fase, iluminación, próximas
  fases, **selector de fecha** (0.3), calendario lunar con eventos astronómicos (`core/Astro.kt`).
  **Mareas del IHM** con la conversión UTC → hora del puerto; el puerto elegido guardado (Llanes
  por omisión).
- **Cuatro widgets** (Tiempo, Netatmo, Sol·Luna, Mareas). El de Tiempo, en los tres tamaños de
  iOS (0.3.1): 2×2; 4×2 (por omisión al ponerlo) con sitio y aviso, temperatura, máx/mín, humedad,
  viento y cinco horas con su lluvia; 4×4 con seis horas y cinco días con barra de la semana. Todos cada uno con su configuración (ciudad,
  fondo o puerto) y abriendo su pestaña (`tiempo://aemet|netatmo|cosmos|tides`). Fondo según la
  temperatura con **las seis escalas de iOS copiadas exactas** (`core/TempScale.kt`), ahora con el
  degradado de verdad (mapa de bits estirado). Mareas: la playa con el agua a la altura de la marea.
  Avisos a los widgets agrupados (3 s); tiempo cada 3 h y Netatmo/Sol·Luna/Mareas cada hora.
- **Idiomas** (0.3): es, en, gl, eu, ca. Como en iOS, **la clave es el texto en español**:
  `Tools/traducciones.tsv` (las de iOS copiadas y el resto nuevas) → `python3 Tools/i18n.py` →
  `assets/i18n/<idioma>.tsv`. Se traduce al pintar: los `Text` de `ui` y `widget` son nuestros
  (`ui/Theme.kt`, `widget/GlanceText.kt`) y pasan por `core/I18n.kt`, con huecos `{}` (o `{1}`,
  `{2}` para cambiar el orden) y traduciendo también lo que cae en el hueco. Así salen traducidos
  hasta los cielos que manda AEMET. **Texto nuevo en pantalla: añadirlo a `traducciones.tsv`.**
  El idioma se puede elegir para la app en Ajustes de Android (`locales_config.xml`).
- Arreglado respecto a iOS: la probabilidad de lluvia de la franja «2002» (20 a 02 h, cruza la
  medianoche) no salía nunca; aquí sí.

Probada en el móvil el 24-nov-2026.

**Clave de AEMET renovada el 6-nov-2026; caduca el 14-feb-2027** (la fecha va en el `exp` del JWT).
Cuando caduca, AEMET contesta 401 a todo y la app tira de Open-Meteo. Va en
`local.properties` (`aemet.apiKey`), nunca en el repo, o en Ajustes dentro de la app.

## La especificación es el original

`../AppPersonal` (`github.com/baltamir1978/AEMET-Netatmo-ios`): leer su `README.md` y su
`REVISION.md`. Qué hace:

- **Predicción de AEMET** por horas y días, temperatura observada en la estación más cercana y
  **avisos CAP** de la comunidad autónoma. **Sin clave de AEMET, todo sale de Open-Meteo** con la
  misma interfaz.
- **Portugal con el IPMA** (sin clave): previsión, observaciones y avisos. Allí el selector de
  estación pasa a ser un selector de fuente (la capital del IPMA más próxima u Open-Meteo).
- **Una página por ubicación** (GPS y ciudades que sigas), cada una con su caché en disco.
- **Estación a elegir** por municipio.
- **Sol y luna** (orto, ocaso, crepúsculos, fase, calendario), eventos astronómicos, y **mareas del
  IHM**.
- **Netatmo** opcional: medidas en tiempo real y gráficas al tocar cada tarjeta (ya no hay pestaña
  de gráficas).
- **Nomenclátor** de unos 29.000 núcleos y **buscador instantáneo** sin red.
- **Cuatro widgets**: Tiempo, Netatmo, Sol·Luna y Mareas, configurables (ciudad y fondo) y con
  **fondo según la temperatura** en 6 escalas a elegir en Ajustes (por omisión, «Pocas bandas»).

## Cómo se hace en Android

| En iOS | Aquí |
|---|---|
| WidgetKit + App Group | Glance; los widgets leen la misma caché que la app, en el mismo proceso |
| `WidgetConfigIntent` | Actividad de configuración del widget (ciudad y fondo) |
| `BackgroundTasks` | WorkManager |
| CoreLocation + geocodificador de Apple | **`LocationManager`**, no `FusedLocationProviderClient`, que es de Google Play (GrapheneOS). **`Geocoder` tampoco sirve**: sin Google Play no tiene servicio detrás. No hace falta: el nomenclátor y los municipios de AEMET y del IPMA ya van dentro de la app, así que la ubicación se resuelve sin red buscando el núcleo más cercano |
| Swift Charts | Vico |
| `SunMoonService`, `MoonPhasesService` | Traducir los cálculos o usar una librería (p. ej. `commons-suncalc`) y comprobarla contra la app de iOS |
| OAuth de Netatmo | AppAuth, compartido con CalefaccionDroid |

**Datos que se reutilizan tal cual:** `Nucleos.tsv` y su generador `Tools/build_nomenclator.py`, y
las tablas de las escalas de color (`AppPersonalWidget/WidgetTheme.swift`).

## Límites de Netatmo (desde el 1-mar-2027)

Netatmo baja el límite de **500 a 100 llamadas por usuario y hora** (correo del 1-dic-2026; el
primero, del 5-nov-2026, sólo lo anunciaba y empujaba a los webhooks, que piden un servidor con
HTTPS público). **Tiempo y Calefacción gastan del mismo cupo**: con la sesión compartida, Tiempo
llama con el `client_id` de Calefacción. Cuenta hecha el 1-dic-2026 (con 2-3 casas):

- Sin tocar nada, ~5 por hora: los avisos de Calefacción (`homesdata` + un `homestatus` por casa)
  y el widget de Netatmo de Tiempo (un `getstationsdata`).
- Una hora de mucho uso, ~55-70: abrir Calefacción (4), volver (3 cada vez, si han pasado más de
  2 min), cada cambio (4), la pestaña Actual (6 como mucho, por la caché de 10 min) y cada gráfica
  (1; la de lluvia, hasta 4).

Cabe, y Bruno lo dio por cerrado. Lo que lo sostiene, y no hay que quitar: la estación se pide como
mucho cada 10 min, las gráficas se guardan 10 min (semana) o 1 h, el widget refresca cada hora y la
sesión se comparte con Calefacción. Si un día aparecen 429, lo primero es alargar los 2 min de
Calefacción; el último recurso, el Home Assistant de `plex` (su Netatmo usa la aplicación de Home
Assistant Cloud, otro cupo).

## Trampas de Glance

- **Una `Column` o `Row` no pinta más de 10 hijos**: el resto desaparece sin aviso (así faltaba el
  quinto día del widget grande). Agrupar en columnas anidadas.
- **`provideGlance` sólo corre al abrir la sesión**, y la sesión sigue viva un rato: lo que se lea
  ahí (ciudad, puerto, fondo, datos) se queda viejo aunque se llame a `update()`. Por eso el
  Sol·Luna no hacía caso a la ciudad elegida al ponerlo. Cada widget lee dentro de
  `provideContent` con `remember(widgetStamp())`, y `refreshWidget`/`updateAllWidgets` cambian
  ese sello en el estado de Glance antes de `update()`.
- Un `Paint` reutilizado tras pintar con alfa conserva ese alfa también con `shader`.

## Trampas que vienen del original

- **AEMET responde en dos pasos**: la primera llamada devuelve una URL de `datos` que caduca. Hay
  que reintentar cuando falla.
- **El IHM publica las mareas en UTC sin decirlo**, y su parámetro `date` elige un día UTC. Pasar
  cada hora a la del puerto y reagrupar por día local pidiendo las dos o tres tablas que solapan;
  sin esto, en verano la pleamar sale dos horas antes.
- **Portugal en mareas**: el IHM sólo sirve Lisboa, que da medio metro de más. Usar el puerto más
  próximo (A Guarda al norte, Ayamonte al sur).
- **Cada sitio en su hora**: la zona horaria sale del territorio (`Atlantic/Canary`, Madeira,
  Azores), también en los widgets.
- **El geocodificador no pasa del municipio** (en todo Llanes devuelve «Llanes»): el nomenclátor
  elige el núcleo más cercano.
- **Los widgets tienen un cupo de recargas**: avisarles agrupado, no en cada página que se pasa (en
  iOS, avisar en cada cambio los dejaba congelados).
- **Escalas de color**: en tramos, sin degradado entre temperaturas; si se mezcla, dentro de una
  banda y en OKLab. Texto azul marino `#0B2236` sobre fondos claros. Bruno eligió las escalas con
  mucho detalle: copiarlas exactas.
- Claves de AEMET y Netatmo en `local.properties`, nunca en el repositorio.

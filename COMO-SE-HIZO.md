# Saint Seiya: The Hades Android v1.0 — cómo se hizo

## Por qué Android (2026-12-28)

Smok tiene el juego y le encanta Saint Seiya. En la RG40XX H no es
candidato (runtime PS2 completo + Vulkan, que la Mali-G31 no ofrece en
firmwares normales; estimación 5-15 %). En la Retroid Pocket 5 el
Snapdragon tiene Vulkan de verdad y el proyecto ya compila en ARM64
(macOS Apple Silicon, sse2neon), así que el APK es el camino. No hay
versión Android oficial; el proyecto la lista como objetivo futuro.


## Base

- Proyecto: https://github.com/matpdev/SaintSeiyaRecomp, commit
  `0dd5252`. Código MIT; datos del juego fuera del APK (BYOF).
- Recompilación estática: el MIPS R5900 del ejecutable PS2 traducido a
  C en `generated/` (Europa) y `generated-jp/` (Japón), programas VU1
  ya compilados en `generated/vu/` (sin compilador en tiempo de
  ejecución: los no incluidos caerían al intérprete, y sin fuentes
  junto al ejecutable ni lo intenta). Runtime propio: kernel EE, IOP
  con intérprete MIPS para el driver de sonido, SPU2 emulado, y
  DMAC→VIF→VU→GS→Vulkan vía SDL3 GPU (SPIR-V).
- El disco se lee como ISO9660 (sectores 2048/2448/2352) y el
  ejecutable se verifica por FNV-1a al arrancar (`game_select`).

## Compilación Android

- SDL3 3.4.22 (tarball ya presente en el workspace) compilado con
  CMake + NDK 27.3.13750724, arm64-v8a, android-26, Release; GPU
  Vulkan y audio AAudio/OpenSL ES activados. Java de SDLActivity del
  propio SDL3 para que coincida con la librería.
- Shaders GLSL→SPIR-V con el `glslc` del NDK y `tools/spv2h.py` del
  proyecto, como hace `configure.py`.
- `libmain.so`: código generado EU+JP y VU a -O1, runtime a -O2,
  `-fno-strict-aliasing -ffp-contract=off -mcpu=generic`, enlazado con
  libSDL3, libm, libdl, liblog y libandroid (`build-native.sh`).
- Sin FFmpeg (vídeo de apertura omitido, como prevé el proyecto) y
  sin FreeType (fuente del disco). Son los dos opcionales de
  `configure.py`; quedan como mejora posible.
- Parches Android sobre la base (`parche-saintseiya-android-v1.0.patch`,
  verificado en reversa): `SDL_main.h` en `port/main.c`, registro a
  archivo alcanzable con `SSTHEH_LOGFILE`, panel de rendimiento
  apagado por defecto (no hay F3 en la consola), botón atrás de
  Android para salir en los dos bucles de ventana y
  `posix_memalign` en vez de `aligned_alloc` (bionic: API 28+).
- Empaquetado manual sin Gradle (`build-apk.sh`): aapt2, javac, d8,
  zipalign y apksigner con clave debug propia (no va en el pack git:
  quien recompile firmará con la suya y no podrá actualizar encima).
- Resultado: APK de 21 MB, solo `libmain.so` + `libSDL3.so` arm64,
  sin datos del juego. SHA-256
  `3ad8c057d639fed34317764aca46e5bed266f6757a881041f389f6ed80ec20d9`.

## App e importador BYOF

- Paquete `org.saintseiya.android`, minSdk 26, targetSdk 34, Vulkan
  1.1 requerido en el manifiesto.
- `LauncherActivity`: elige un `.zip` con la ISO dentro (o la ISO
  suelta) con el selector del sistema; extrae la ISO mayor del zip a
  `files/sstheh/disc/game.iso` con progreso, verifica el disco
  buscando `SLES_541.62`/`SLPS_257.44` en la raíz ISO9660 y
  comprobando su SHA-1 contra `config/*.sha1` (espejo de
  `tools/disc.py`, incluidos layouts de sector crudo), copia el
  ejecutable junto a la ISO y ofrece borrar el archivo original con
  `DocumentsContract.deleteDocument`; si Android no lo concede, avisa
  de que ya puede borrarse a mano. Nunca borra sin preguntar y nunca
  toca la ISO importada.
- `GameActivity`: SDLActivity, argumentos `<ejecutable> --iso
  <game.iso>`, entorno `HOME`/`XDG_DATA_HOME` a la carpeta de datos
  (ajustes y `memcard1/` en `files/sstheh/`), `SSTHEH_WINDOW=full`,
  `SSTHEH_VSYNC=1`, `SSTHEH_PERF_LOG=1` (fps/CPU/GS/VU1 cada segundo
  en el log), log en `files/sstheh/log.txt` y teclado en pantalla
  desactivado. Panorámico 16:9 y 60 Hz. La primera v1.0 dejó la escala
  automática del proyecto, que a 1920x1080 eligió escala 4.
- Controles: los del proyecto con mando SDL (sur=Cruz, este=Círculo,
  oeste=Cuadrado, norte=Triángulo, gatillos analógicos como L2/R2,
  sticks y clics, segundo mando jugador 2). Select+Start abre el menú
  de entrenamiento/opciones del propio port. Sin controles táctiles:
  pensado para consolas con mando.
- Actualizar el APK encima conserva disco, ajustes y memoria.

## Estado y límites honestos

- Primera v1.0 probada en Retroid (arranque y juego, escala 4 justa);
  reemisión equilibrada sin probar aún. Ayaneo 4:3 sin probar.
- Vídeo de apertura omitido y fuente del disco (sin FFmpeg/FreeType).
- Post no publicado hasta confirmación en la Retroid:
  importación del zip, menú, combate, sonido, mando y guardado.
- Si falla: no borrar datos de la app; pasar
  `Android/data/org.saintseiya.android/files/sstheh/log.txt` entero
  o `adb logcat -d`, con foto.


## Corrección v1.0 reemitida: perfil equilibrado (2026-12-29)

Confirmado en la Retroid Pocket 5 que la v1.0 arrancaba a la
primera, importaba el disco europeo y jugaba con sonido, pero a
40-52 fps con bajones a 32-35 en efectos y cinemáticas. El registro
decía `vulkan renderer, scale 4`: escala interna 4, el valor
automático del proyecto para PC a 1080p, con primitivas de
500.000-800.000/s, unas 3.000 subidas de textura/s y CPU total
90-132 % (VU1, GS y juego). La lógica se mantenía a 60 en buena
parte de la caída; lo que no llegaba era la presentación. No es la
Adreno: el trabajo caro de los efectos lo hacen pocos hilos de CPU
del runtime PS2.

Corrección en la misma v1.0, versionCode 2, solo Java: selector de
perfil en la pantalla inicial, recordado en SharedPreferences.
Rendimiento = `SSTHEH_SCALE=1`, `SSTHEH_INTERP=0`; Equilibrado
(por defecto) = escala 2, interpolación 1; Calidad = escala 4,
interpolación 1, como la primera v1.0. `GameActivity` fija esas
variables antes de SDL y el registro nativo dirá `scale 2` en
Equilibrado. Instalar encima conserva disco, ajustes y memoria.
APK reemitido SHA-256 `3ad8c057d639fed34317764aca46e5bed266f6757a881041f389f6ed80ec20d9`.
Pendiente confirmación en las mismas escenas.

## Reemisión v1.0 con escala 3 (2026-12-29)

Confirmado en la Retroid Pocket 5 que a escala 2 va mejor y
preguntó por un x3 como posible punto dulce entre nitidez y
rendimiento. El motor acepta `SSTHEH_SCALE` de 1 a 8, así que no
hizo falta tocar el código nativo: solo Java. El selector queda
Rendimiento = escala 1 sin interpolación, Equilibrado = escala 2
con interpolación (por defecto, el perfil ya confirmado mejor),
Calidad = escala 3 con interpolación y Máxima = escala 4 con
interpolación, como la primera v1.0. La preferencia guardada se
migra con clave nueva `perfil_v2`: quien tuviera guardada la antigua
escala 4 conserva escala 4 y no cae en silencio a x3. Misma v1.0,
versionCode 3, para instalar encima conservando disco importado,
ajustes y tarjeta de memoria. El registro nativo dirá `scale 3` en
Calidad. APK reemitido SHA-256
`0098ecd7348da0a90d26af940312dad6d047f03f0e8fedc94525ff1d65a18836`.
Pendiente confirmación de x3 en las mismas cinemáticas y efectos.

## Confirmación x3 y cierre publicable v1.0 (2026-12-29)

Probado el perfil Calidad a escala 3 en su Retroid Pocket 5 y
confirmó que va también muy bien, después de que x2 ya hubiera
mejorado frente a los 40-52 fps con bajones a 32-35 de x4 en efectos
y cinemáticas. Con esa confirmación en hardware, x3 pasa a ser el
perfil recomendado y el que viene por defecto en instalaciones
nuevas. Solo cambia la parte Java: la etiqueta del selector dice
«Calidad (escala 3, recomendado)», `profileIndex` devuelve Calidad
cuando no hay ninguna preferencia guardada y conserva intacta
cualquier elección anterior, incluida la migración de la antigua
escala 4 a Máxima. Misma v1.0, versionCode 4, para instalar encima
conservando disco importado, ajustes y tarjeta de memoria.

El APK final se llama `saintseiya-the-hades-v1.0-android.apk` para
distinguirlo del de Sanctuary, pesa 21 MB y su SHA-256 es
`385c659f27635167f3c54ca424ece8cf976165267c353090dcbe1b5ea87b5616`.
Firma verificada con esquemas v2 y v3; dentro solo van
`libmain.so` y `libSDL3.so` arm64, sin ningún dato del juego.
Portada final con nombre nuevo
(`cover-saintseiya-the-hades-android-v10-final.png`), verificada
visualmente, con 16:9, 60 Hz y x3 recomendado, sin texto interno de
publicación. Post marcado SE PUEDE PUBLICAR. Sin probar todavía:
otras consolas Android y segundo jugador.

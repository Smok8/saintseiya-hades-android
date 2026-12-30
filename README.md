# ♈ Saint Seiya: The Hades — Android v1.0

Los Caballeros del Zodiaco en tu consola Android: el juego de lucha de
PlayStation 2 de la saga de Hades recompilado a código nativo arm64
(proyecto [Saint Seiya Recomp](https://github.com/matpdev/SaintSeiyaRecomp)),
sin emulador, con panorámico 16:9, modo 60 Hz, selector de perfil de
optimización en la pantalla inicial y modo entrenamiento. La edición
europea trae los textos en castellano, con voces japonesas subtituladas.

El APK **no lleva el juego dentro** (BYOF): cada uno importa su propio
disco.

| Portada | En combate |
| --- | --- |
| [![Portada](screenshots/cover.png)](screenshots/cover.png) | [![Combate Seiya contra Hyoga](screenshots/gameplay.png)](screenshots/gameplay.png) |

*Captura de combate: LaunchBox Games Database.*

## ⬇️ Descarga

- 📱 APK en el canal: https://t.me/smok008/570 — APK directo: https://t.me/smok008/572
- 📦 Release v1.0 con la guía: https://github.com/Smok8/saintseiya-hades-android/releases/tag/v1.0
- SHA-256 del APK:
  `385c659f27635167f3c54ca424ece8cf976165267c353090dcbe1b5ea87b5616`
  (21 MB, solo `libmain.so` + `libSDL3.so` arm64, sin datos del juego)

## 📦 Instalación (BYOF)

1. Instala `saintseiya-the-hades-v1.0-android.apk` (Android arm64 con
   Vulkan; pensado para Retroid Pocket 5 y similares, con mando físico).
2. Mete la ISO de tu disco de PS2 dentro de un `.zip` —ocupa mucho
   menos para copiarla— y pásalo a la consola. Vale la edición europea
   **SLES-54162** (textos en castellano) o la japonesa **SLPS-25744**.
   Una traducción de fans no funciona: el importador verifica el disco
   exacto.
3. Abre la app, pulsa **Importar** y elige ese zip. Se extrae la ISO,
   se verifica y, al terminar, la app te ofrece **borrar el zip
   original** para recuperar el espacio (si Android no concede el
   borrado, te avisa de que ya puedes borrarlo a mano). Durante la
   importación conviven zip e ISO: deja libres unos 6 GB. También
   vale elegir la ISO suelta.
4. Deja el perfil **Calidad (escala 3, recomendado)** y pulsa
   **Jugar**. La elección se recuerda entre arranques.

Actualizar el APK encima conserva disco importado, ajustes y tarjeta
de memoria. No borres los datos de la app para arreglar un fallo sin
mirar antes el registro.

Guía completa de juego: [COMO-SE-JUEGA.md](COMO-SE-JUEGA.md) ·
Cómo se ha hecho: [COMO-SE-HIZO.md](COMO-SE-HIZO.md)

## 🔍 Perfiles de optimización

El selector vive en la pantalla inicial de la app, antes de pulsar
Jugar. El menú de Select+Start dentro del juego es el de entrenamiento
y opciones del propio port, no el de optimización.

- **Rendimiento**: escala interna 1, sin interpolación.
- **Equilibrado**: escala interna 2, con interpolación.
- **Calidad**: escala interna 3, con interpolación. **Recomendado y
  por defecto en instalaciones nuevas.**
- **Máxima**: escala interna 4, con interpolación, como la primera
  v1.0.

La escala multiplica la resolución interna a la que el GS de PS2
rasteriza la imagen antes de presentarla en pantalla: a más escala,
más nitidez y más trabajo para la consola. En la Retroid Pocket 5,
x3 es el punto dulce confirmado; x4 bajaba a 40-52 fps con caídas a
32-35 en efectos y cinemáticas.

## 🕹️ Controles (mando físico)

- Cruceta y stick izquierdo: moverse / menús
- A (sur): ✕ Cruz · B (este): ○ Círculo · X (oeste): □ Cuadrado ·
  Y (norte): △ Triángulo
- L1/R1 y L2/R2: gatillos de PS2 · clics de stick: L3/R3
- Start: pausa · Select: select
- **Select+Start**: menú de entrenamiento y opciones (auto-mash de
  Big Bang, revivals, contadores)
- Segundo mando: jugador 2
- Botón atrás de Android: salir del juego

No hay controles táctiles: está pensado para consolas Android con
mando.

## 💾 Datos y registro

Todo vive en `Android/data/org.saintseiya.android/files/sstheh/`:
el disco en `disc/` (`game.iso` + ejecutable), la tarjeta de memoria
en `memcard1/` y el registro en `log.txt`. Si algo falla, pasa ese
`log.txt` entero (o un `adb logcat -d`) con una foto, sin borrar datos.

## ⚠️ Estado y límites honestos de la v1.0

- **Confirmado en Retroid Pocket 5** (2026-12-29): importa el disco
  europeo, juega con sonido y a **escala 3 va muy bien**, así que
  Calidad x3 es el perfil recomendado y por defecto en instalaciones
  nuevas. A escala 4 iba a 40-52 fps con bajones a 32-35 en efectos
  y cinemáticas; a escala 2, mejor.
- El vídeo de apertura se omite (sin FFmpeg en esta versión) y los
  textos usan la fuente del disco (sin FreeType).
- Solo arm64 y Vulkan: no vale para la RG40XX H. Otras consolas
  Android y el segundo jugador no están probados todavía.

## 🔧 Técnica en corto

Recompilación estática del código MIPS de PS2 a nativo arm64 sobre
[Saint Seiya Recomp](https://github.com/matpdev/SaintSeiyaRecomp)
(commit `0dd5252`, código MIT), con runtime propio para kernel EE,
IOP, VU1 y GS→Vulkan mediante SDL3. App Android propia con importador
BYOF que verifica el disco por SHA-1. Detalle completo, parches y
fallos por versión en [COMO-SE-HIZO.md](COMO-SE-HIZO.md) y
[parches-codigo/](parches-codigo/).

# Saint Seiya: The Hades para Android — cómo se juega

Guía de juego de la v1.0 para Android (BYOF). El APK no lleva el
juego dentro: cada uno importa su propio disco de PlayStation 2.

## Qué es

Juego de lucha 3D de la saga de Hades: combates uno contra uno con
los Caballeros de Atenea y los Espectros de Hades, con modo historia
que sigue el arco de las Doce Casas, escenas entre combates y voces
japonesas subtituladas. La edición europea trae los textos en
castellano. Esta versión Android añade panorámico 16:9, modo 60 Hz,
selector de perfil de rendimiento y un modo entrenamiento que el
original no tenía.

## Antes de jugar: importar tu disco

1. Instala `saintseiya-the-hades-v1.0-android.apk` en una consola
   Android arm64 con Vulkan (Retroid Pocket 5 o similar). No hay
   controles táctiles: hace falta mando físico.
2. Prepara tu disco: mete la ISO de tu PS2 dentro de un `.zip` para
   copiarla ocupando menos, o deja la ISO suelta. Ediciones válidas:
   europea **SLES-54162** (textos en castellano) y japonesa
   **SLPS-25744**. El importador verifica el disco exacto, así que
   una traducción de fans o otra edición no pasará la comprobación.
3. Abre la app y pulsa **Importar**. Elige el zip o la ISO con el
   selector del sistema. La app extrae la ISO, comprueba que es el
   disco correcto y copia lo necesario a su carpeta de datos.
4. Al terminar te ofrece **borrar el zip original** para recuperar
   el espacio. Nunca borra sin preguntar; si Android no concede el
   borrado, te avisa de que ya puedes borrarlo a mano. Durante la
   importación conviven el zip y la ISO extraída: deja libres unos
   **6 GB**.
5. Elige perfil (abajo) y pulsa **Jugar**.

Actualizar el APK encima conserva el disco importado, los ajustes y
la tarjeta de memoria. No borres los datos de la app para arreglar
un fallo sin mirar antes el registro (ver «Si algo falla»).

## Perfiles de optimización

El selector vive en la pantalla inicial de la app, antes de pulsar
Jugar, y la elección se recuerda entre arranques. La escala
multiplica la resolución interna a la que se rasteriza la imagen:
más escala, más nitidez y más trabajo para la consola.

- **Rendimiento** — escala 1, sin interpolación. Para consolas más
  justas.
- **Equilibrado** — escala 2, con interpolación de fotogramas.
- **Calidad** — escala 3, con interpolación. **Recomendado y por
  defecto en instalaciones nuevas**: en la Retroid Pocket 5 es el
  punto dulce entre nitidez y fluidez.
- **Máxima** — escala 4, con interpolación. En la Retroid bajaba a
  40-52 fps, con caídas a 32-35 en efectos y cinemáticas.

Si ya tenías un perfil guardado de una instalación anterior, la app
respeta tu elección y no te cambia a x3 en silencio.

## Controles (mando físico, como en PS2)

| Mando | Función |
| --- | --- |
| Cruceta / stick izquierdo | Moverse y navegar por menús |
| A (sur) | ✕ Cruz |
| B (este) | ○ Círculo |
| X (oeste) | □ Cuadrado |
| Y (norte) | △ Triángulo |
| L1 / R1 y L2 / R2 | Gatillos de PS2 |
| Clics de stick | L3 / R3 |
| Start | Pausa |
| Select | Select |
| **Select+Start** | Menú de entrenamiento y opciones |
| Segundo mando | Jugador 2 |
| Botón atrás de Android | Salir del juego |

Los botones hacen en cada pantalla lo que hacía su equivalente de
PS2 en el original: los menús del juego indican ✕/○ y aquí son
A/B en su posición física.

## Modos

- **Modo historia**: el arco de Hades combate a combate, con
  escenas ilustradas y cinemáticas entre luchas. Guarda en la
  tarjeta de memoria propia de la app, como en PS2.
- **Combates sueltos / versus**: elige luchadores y escenario; con
  un segundo mando, el jugador 2 entra como en la consola original
  (sin probar todavía en esta versión).
- **Entrenamiento** (nuevo en este port): practica sin presión. Con
  **Select+Start** abres su menú de opciones, con ayudas como
  auto-mash de Big Bang, revivals y contadores.

## Consejos

- Empieza en **Calidad x3**; si tu consola no es una Retroid Pocket
  5 y notas tirones en efectos, baja a Equilibrado x2 antes de
  tocar otra cosa.
- El vídeo de apertura se omite en esta versión: no es un fallo de
  tu disco, es que el port no incluye FFmpeg todavía. Los textos
  usan la fuente del disco.
- Guarda a menudo en el modo historia: la tarjeta de memoria vive
  en la carpeta de datos de la app y sobrevive a actualizar el APK,
  pero no a borrar los datos de la app.

## Datos y registro

Todo vive en `Android/data/org.saintseiya.android/files/sstheh/`:
el disco importado en `disc/`, la tarjeta de memoria en `memcard1/`
y el registro en `log.txt`.

## Si algo falla

- **El importador rechaza el disco**: comprueba que es la edición
  europea SLES-54162 o la japonesa SLPS-25744, sin parchear. Una
  traducción de fans no funciona.
- **No hay espacio al importar**: durante la importación conviven
  zip e ISO; libera unos 6 GB y reintenta.
- **Va lento**: baja el perfil a Equilibrado x2 o Rendimiento x1 en
  la pantalla inicial.
- **No arranca o se cierra**: no borres los datos. Pasa el
  `log.txt` entero de la carpeta de datos (o un `adb logcat -d`)
  con una foto de dónde se queda.

## Límites honestos de la v1.0

- Solo Android **arm64 con Vulkan**; no vale para la RG40XX H ni
  consolas sin Vulkan.
- Confirmado en Retroid Pocket 5 a x3. Otras consolas Android y el
  segundo jugador están sin probar todavía.
- Sin vídeo de apertura (sin FFmpeg) y con la fuente del disco
  (sin FreeType) en esta versión.

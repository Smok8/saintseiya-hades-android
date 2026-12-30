#!/bin/bash
# Compila libmain.so arm64 (Saint Seiya recomp + runtime) con el NDK.
# Sin FFmpeg (video de apertura omitido) y sin FreeType (fuente del disco),
# que el proyecto trata como opcionales.
set -euo pipefail
ROOT=$HOME/workspace/saintseiya-android
SRC=$ROOT/src
SDK=$HOME/workspace/frogatto-android/toolchain/android-sdk
NDK=$SDK/ndk/27.3.13750724
TC=$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin
CC=$TC/aarch64-linux-android26-clang
GLSLC=$NDK/shader-tools/linux-x86_64/glslc
OBJ=$ROOT/build/obj
mkdir -p "$OBJ" "$ROOT/build/shaders"

# shaders GLSL -> SPIR-V -> cabecera de bytes (como configure.py)
for sh in "$SRC"/port/gs/shaders/*.vert "$SRC"/port/gs/shaders/*.frag; do
  "$GLSLC" -O "$sh" -o "$ROOT/build/shaders/$(basename "$sh").spv"
done
python3 "$SRC/tools/spv2h.py" "$ROOT/build/shaders/shaders.h" "$ROOT"/build/shaders/*.spv

INC="-I$SRC/port/runtime -I$SRC/port/kernel -I$SRC/port/iop -I$SRC/port/gs -I$SRC/generated/recomp -I$ROOT/build/shaders -I$ROOT/sdl3/include"
BASE="-fno-strict-aliasing -ffp-contract=off -mcpu=generic -fPIC -D_FILE_OFFSET_BITS=64"
# codigo generado: -O1 sin avisos; runtime: -O2 (como configure.py)
GEN=$(ls "$SRC"/generated/recomp/rc_*.c "$SRC"/generated/recomp/functab.c \
         "$SRC"/generated-jp/recomp/rc_*.c "$SRC"/generated-jp/recomp/functab.c \
         "$SRC"/generated/vu/*.c)
PORT=$(find "$SRC/port" -name '*.c' | sort)

compile() { # $1=fuente $2=opt
  local o="$OBJ/$(echo "$1" | sed "s|$SRC/||; s|/|_|g").o"
  if [ ! -f "$o" ] || [ "$1" -nt "$o" ]; then
    echo "cc $2 $(basename "$1")"
    $CC -c "$2" -w $BASE $INC "$1" -o "$o"
  fi
  echo "$o"
}
export SRC OBJ CC BASE INC
# compilacion en paralelo con xargs (2 procesos: la memoria del host va justa)
printf '%s\n' $GEN > "$ROOT/build/gen.txt"
printf '%s\n' $PORT > "$ROOT/build/port.txt"
compile_one() {
  local src=$1 opt=$2
  local o="$OBJ/$(echo "$src" | sed "s|$SRC/||; s|/|_|g").o"
  if [ ! -f "$o" ] || [ "$src" -nt "$o" ]; then
    $CC -c "$opt" -w $BASE $INC "$src" -o "$o" || { echo "FALLO $src"; return 1; }
  fi
}
export -f compile_one
xargs -a "$ROOT/build/gen.txt" -P2 -I{} bash -c 'compile_one "$1" -O1' _ {}
xargs -a "$ROOT/build/port.txt" -P2 -I{} bash -c 'compile_one "$1" -O2' _ {}

OBJS=$(ls "$OBJ"/*.o)
echo "enlazando libmain.so ($(echo $OBJS | wc -w) objetos)"
$CC -shared -o "$ROOT/build/libmain.so" $OBJS \
  -L"$ROOT/build/sdl3" -lSDL3 -lm -ldl -llog -landroid
ls -lh "$ROOT/build/libmain.so"

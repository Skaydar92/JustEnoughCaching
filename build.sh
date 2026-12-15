#!/bin/bash
set -eu
LIB=$(realpath "${1:?Supply the libraries directory of an installed Forge 47.3.0 server}")
JEI=$(realpath "${2:?Supply JEI Forge 15.75.0.244 JAR}")
IRON=$(realpath "${3:?Supply irons_spellbooks-1.20.1-3.16.4.jar}")
cd "$(dirname "$0")"
CP=$(find "$LIB/net/minecraftforge/forge" -name '*-server.jar' | paste -sd:):$(find "$LIB" -name '*.jar' | grep -vE 'unpacked|slim|/server/1.20.1/' | paste -sd:)
CP="$IRON:$JEI:$CP"
mkdir -p build/main build/test
java -m jdk.compiler/com.sun.tools.javac.Main -source 17 -target 17 -proc:none -cp "$CP" -d build/main src/*.java
python3 - <<'PY'
import zipfile,pathlib
with zipfile.ZipFile("RecipeWire-1.20.1-0.14.0.jar","w",zipfile.ZIP_DEFLATED) as z:
 for base in ["build/main","resources"]:
  for p in pathlib.Path(base).rglob("*"):
   if p.is_file():z.write(p,p.relative_to(base))
PY
if [ -f test/Check.java ]; then
 java -m jdk.compiler/com.sun.tools.javac.Main -source 17 -target 17 -proc:none -cp "build/main:$CP" -d build/test test/*.java
 java -Drecipewire.memoryOnly=true -ea -cp "build/test:build/main:$CP" dev.recipewire.Check
 java -ea -cp "build/test:build/main:$CP" dev.recipewire.Restart write
 java -ea -cp "build/test:build/main:$CP" dev.recipewire.Restart read
fi

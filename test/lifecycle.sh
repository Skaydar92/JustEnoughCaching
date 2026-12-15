#!/bin/bash
set -eu
LIB=$(realpath "$1")
JEI=$(realpath "$2")
cd "$(dirname "$0")/.."
CP="$(pwd)/build/main:$(pwd)/build/test:$JEI:$(find "$LIB/net/minecraftforge/forge" -name '*-server.jar' | paste -sd:):$(find "$LIB" -name '*.jar' | grep -vE 'unpacked|slim|/server/1.20.1/' | paste -sd:)"
java -m jdk.compiler/com.sun.tools.javac.Main -source 17 -target 17 -proc:none -cp "$CP" -d build/test test/ProcessTest.java
cd "$(mktemp -d build/lifecycle.XXXXXX)"
touch sandbox-marker
mkdir mods config
echo one > config/example.toml
echo one > mods/example.jar
run_case(){ java -ea -cp "$CP" dev.recipewire.ProcessTest "$1"; }
echo '{power: 20, tiers: [1,2], name: "test // string"}' > config/powah.json5
for file in config/{oculus,packetfixer}.properties; do printf '#Monday\na=true\nb=10\n' > "$file"; done
run_case create
echo '{/* changed */ name:"test // string", tiers:[1, 2], power:20}' > config/powah.json5
for file in config/{oculus,packetfixer}.properties; do printf '#Tuesday\nb=10\na=true\n' > "$file"; done
run_case hit
sed -i 's/1, 2/2, 1/' config/powah.json5
run_case powah-change
sed -i 's/2, 1/1, 2/' config/powah.json5
for file in config/{oculus,packetfixer}.properties; do
    echo 'a=false' >> "$file"
    run_case property-change
    sed -i '$d' "$file"
done
run_case hit
run_case different-player
echo two > config/example.toml
run_case config-change
echo one > config/example.toml
java -Drecipewire.noTips=true -ea -cp "$CP" dev.recipewire.ProcessTest noTips
run_case hit
echo two > mods/example.jar
run_case mod-change
echo one > mods/example.jar
java -Drecipewire.memoryOnly=true -ea -cp "$CP" dev.recipewire.ProcessTest memory-only
echo corrupted >recipewire-cache/jei-v7.bin
run_case damaged

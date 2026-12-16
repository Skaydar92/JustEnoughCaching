#!/bin/bash
set -eu
LIB=$(realpath "$1")
JEI=$(realpath "$2")
cd "$(dirname "$0")/../jeicache"
CP="$(pwd)/build/classes/java/main:$(pwd)/build/classes/java/test:$JEI:$(find "$LIB/net/minecraftforge/forge" -name '*-server.jar' | paste -sd:):$(find "$LIB" -name '*.jar' | grep -vE 'unpacked|slim|/server/1.20.1/' | paste -sd:)"
cd "$(mktemp -d build/lifecycle.XXXXXX)"
touch sandbox-marker
mkdir mods config
echo one > config/example.toml
echo one > mods/example.jar
run_case(){ java -ea -cp "$CP" dev.jeicache.ProcessTest "$1"; }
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
java -Drecipewire.noTips=true -ea -cp "$CP" dev.jeicache.ProcessTest noTips
run_case hit
echo two > mods/example.jar
run_case mod-change
echo one > mods/example.jar
java -Drecipewire.memoryOnly=true -ea -cp "$CP" dev.jeicache.ProcessTest memory-only
echo corrupted >recipewire-cache/jei-v8.bin
run_case damaged

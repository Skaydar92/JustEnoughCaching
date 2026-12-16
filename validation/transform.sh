#!/bin/bash
set -eu
LIB=$(realpath "$1")
JEI=$(realpath "$2")
MEZZ=$(realpath "$3")
LAUNCH=$(realpath "$4")
CREATE=$(realpath "$5")
ORE=$(realpath "$6")
JER=$(realpath "$7")
IRON=$(realpath "$8")
GT=$(realpath "$9")
if [ "$#" -eq 11 ]; then WCWT=$(realpath "${10}"); AE=$(realpath "${11}"); fi
cd "$(dirname "$0")"
CP=$GT:$IRON:$JER:$CREATE:$ORE:.:$LAUNCH:$(realpath ../build/libs/JustEnoughCaching-1.20.1-0.25.0-alpha.1.jar):$JEI:$MEZZ:$(find "$LIB" -name '*.jar' |grep -vE 'unpacked|slim|/server/1.20.1/|modlauncher|fmlloader|securejarhandler'|paste -sd:)
java -m jdk.compiler/com.sun.tools.javac.Main -proc:none -cp "$CP" TransformSix.java
if [ "$#" -eq 11 ]; then java -Djec.benchmark=off -cp "$WCWT:$AE:$CP" TransformSix wcwt; fi
for mode in enabled baseline off; do java -Djec.benchmark="$mode" -cp "$CP" TransformSix; done

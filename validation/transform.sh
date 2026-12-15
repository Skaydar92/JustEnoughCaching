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
cd "$(dirname "$0")"
CP=$IRON:$JER:$CREATE:$ORE:.:$LAUNCH:../RecipeWire-1.20.1-0.14.0.jar:$JEI:$MEZZ:$(find "$LIB" -name '*.jar' |grep -vE 'unpacked|slim|/server/1.20.1/|modlauncher|fmlloader|securejarhandler'|paste -sd:)
java -m jdk.compiler/com.sun.tools.javac.Main -proc:none -cp "$CP" TransformSix.java
java -cp "$CP" TransformSix

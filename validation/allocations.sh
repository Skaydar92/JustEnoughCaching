#!/bin/bash
set -eu
LIB=$(realpath "$1")
JEI=$(realpath "$2")
cd "$(dirname "$0")/.."
CP="$(pwd)/jeicache/build/classes/java/test:$JEI:$(find "$LIB" -name '*.jar' |grep -vE 'unpacked|slim|/server/1.20.1/'|paste -sd:)"
work=$(mktemp -d build/allocations.XXXXXX)
for version in 0.20.0-alpha.1 0.21.0-alpha.1; do
    jar="releases/$version/JustEnoughCaching-1.20.1-$version.jar"
    java -m jdk.compiler/com.sun.tools.javac.Main -proc:none -d "$work" -cp "$jar:$CP" validation/RestoreAllocation.java
    java -Xmx512m -ea -cp "$work:$jar:$CP" dev.jeicache.RestoreAllocation "$version"
done

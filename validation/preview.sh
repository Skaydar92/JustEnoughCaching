#!/bin/bash
set -eu
lib=$(realpath "$1")
if [ "$#" -gt 1 ]; then jei=$(realpath "$2"); fi
cd "$(dirname "$0")/.."
jar=$(realpath build/libs/*0.25.0-alpha.1.jar)
cp="$jar:$(find "$lib" -name '*.jar'|grep -vE 'unpacked|slim|/server/1.20.1/'|paste -sd:)"
work=$(mktemp -d build/preview.XXXXXX)
java -m jdk.compiler/com.sun.tools.javac.Main -proc:none -cp "$cp" -d "$work" validation/PreviewTest.java
java -ea -cp "$work:$cp" dev.justenoughcaching.PreviewTest
if [ "$#" -gt 1 ]; then
    cp="$cp:$jei"
    java -m jdk.compiler/com.sun.tools.javac.Main -proc:none -cp "$cp" -d "$work" validation/ButtonTest.java
    java -ea -cp "$work:$cp" dev.jeioptimizer.mixin.ButtonTest
fi

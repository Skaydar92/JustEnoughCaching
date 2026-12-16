#!/bin/bash
set -eu
lib=$(realpath "$1")
cd "$(dirname "$0")/.."
jar=$(realpath build/libs/*0.23.0-alpha.1.jar)
cp="$jar:$(find "$lib" -name '*.jar'|grep -vE 'unpacked|slim|/server/1.20.1/'|paste -sd:)"
work=$(mktemp -d build/preview.XXXXXX)
java -m jdk.compiler/com.sun.tools.javac.Main -proc:none -cp "$cp" -d "$work" validation/PreviewTest.java
java -ea -cp "$work:$cp" dev.justenoughcaching.PreviewTest

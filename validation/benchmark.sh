#!/bin/bash
set -eu
LIB=$(realpath "$1")
JEI=$(realpath "$2")
cd "$(dirname "$0")"
CP="$(realpath ../build/libs/*0.21.0-alpha.1.jar):$JEI:$(find "$LIB" -name '*.jar' |grep -vE 'unpacked|slim|/server/1.20.1/'|paste -sd:)"
for mode in baseline enabled; do
  work=$(mktemp -d ../build/benchmark.XXXXXX)
  java -m jdk.compiler/com.sun.tools.javac.Main -proc:none -d "$work" -cp "$CP" BenchmarkTest.java
  (cd "$work"; java -ea -Djec.benchmark="$mode" -cp ".:$CP" dev.justenoughcaching.BenchmarkTest "$mode")
done

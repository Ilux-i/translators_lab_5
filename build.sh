#!/bin/sh
set -eu
cd "$(dirname "$0")"

mkdir -p target
tmp=$(mktemp -d target/build.XXXXXXXX)
trap 'rm -rf "$tmp"' EXIT

find src/main/java -type f -name '*.java' > "$tmp/sources.txt"
javac --release 21 -encoding UTF-8 -d "$tmp/classes" @"$tmp/sources.txt"
jar --create --file "$tmp/translator.jar" \
    --main-class ru.smirnov.translator.TranslatorApplication \
    -C "$tmp/classes" . -C src/main/resources .
mv "$tmp/translator.jar" target/translator.jar

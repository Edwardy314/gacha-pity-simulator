#!/usr/bin/env bash
cd "$(dirname "$0")"
mkdir -p out
javac -encoding UTF-8 -d out src/gachaLab/*.java && java -cp out gachaLab.Main

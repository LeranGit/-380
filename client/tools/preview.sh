#!/usr/bin/env bash
# Run from anywhere. Requires JDK 21, FFmpeg with x264, Noto Sans CJK SC and DejaVu Sans.
set -euo pipefail
target="${1:-$PWD/Harmony380-preview.mp4}"
cd "$(dirname "$0")/../.."
classes="$(mktemp -d)"
trap 'rm -rf "$classes"' EXIT
mkdir -p "$classes/assets/harmony380"
cp art/models.json src/main/resources/assets/harmony380/{letters.txt,fittings.json,nose.bin,terminal.bin,track.bin} "$classes/assets/harmony380/"
mkdir -p "$classes/assets/harmony380/textures"
cp src/main/resources/assets/harmony380/textures/track.png "$classes/assets/harmony380/textures/"
java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 -d "$classes" \
  $(find client/src/main client/stubs geometry/src/main sim/src/main -name '*.java') \
  src/main/java/rail380/app/{Line,Stations,Terminal}.java stubs/net/fabricmc/fabric/api/event/Event.java \
  stubs/net/minecraft/class_243.java client/tools/PreviewFilm.java
java -Xmx768m -Djava.awt.headless=true -cp "$classes" rail380.client.PreviewFilm |
    ffmpeg -loglevel error -n -f rawvideo -pix_fmt rgb24 -s 1920x1080 -r 30 -i - \
    -vf 'scale=1280:720:flags=lanczos,format=yuv420p' -vcodec libx264 -threads 4 \
    -preset veryfast -crf 17 -movflags +faststart "$target"

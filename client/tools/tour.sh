#!/usr/bin/env bash
set -euo pipefail
target="${1:-$PWD/Harmony380-Tour.mp4}"
cd "$(dirname "$0")/../.."
dir=$(mktemp -d)
trap 'rm -rf "$dir"' EXIT
mkdir -p "$dir/assets/harmony380" build
cp art/models.json src/main/resources/assets/harmony380/{letters.txt,fittings.json,nose.bin,terminal.bin,track.bin} "$dir/assets/harmony380/"
mkdir -p "$dir/assets/harmony380/textures"
cp src/main/resources/assets/harmony380/textures/track.png "$dir/assets/harmony380/textures/"
java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 -d "$dir" \
  $(find client/src/main client/stubs geometry/src/main sim/src/main -name '*.java') \
  src/main/java/rail380/app/{Stations,Line,Terminal}.java stubs/net/fabricmc/fabric/api/event/Event.java \
  stubs/net/minecraft/class_243.java client/tools/{PreviewFilm,Tour}.java
if [ "$target" = "stills" ];then
  java -Xmx750m -cp "$dir" rail380.client.Tour stills
else
  java -Xmx780m -cp "$dir" rail380.client.Tour | ffmpeg -loglevel error -n -f rawvideo -pix_fmt rgb24 -s 1920x1080 -r 30 -i - \
    -vf 'scale=1280:720:flags=lanczos,format=yuv420p' -vcodec libx264 -threads 4 -preset veryfast -crf 17 -movflags +faststart "$target"
fi

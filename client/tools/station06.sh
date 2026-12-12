#!/usr/bin/env bash
# Build the production JAR first. Footage uses classes and assets directly from it.
set -euo pipefail
target="${1:-$PWD/Harmony380-TongchengEast-0.6.mp4}"
root="$(cd "$(dirname "$0")/../.." && pwd)"
jar="${2:-$root/downloads/harmony380-0.6.0-alpha.6.jar}"
test -s "$jar" || { echo "Missing Harmony 380 jar at $jar" >&2; exit 1; }
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 -cp "$jar" -d "$work" \
    "$root/client/tools/PreviewFilm.java" "$root/client/tools/Station06.java"
java -Djava.awt.headless=true -Xmx900m -cp "$work:$jar" rail380.client.Station06 | \
    ffmpeg -loglevel error -n -f rawvideo -pix_fmt rgb24 -s 1920x1080 -r 24 -i - \
    -vf 'scale=1280:720:flags=lanczos:out_color_matrix=bt709,format=yuv420p' \
    -colorspace bt709 -color_primaries bt709 -color_trc bt709 -c:v libx264 -threads 3 \
    -preset veryfast -crf 16 -movflags +faststart "$target"

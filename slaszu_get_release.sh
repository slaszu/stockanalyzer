#!/bin/bash

if [ -z "$1" ]; then
    echo "Usage: $0 <tag>"
    exit 1
fi

TAG="$1"
URL="https://github.com/slaszu/stockanalyzer/releases/download/${TAG}/stockanalyzer.tar.gz"
TARGET_DIR="./stockanalyzer-release"
ARCHIVE="./stockanalyzer.tar.gz"

echo "Downloading $URL"
curl -fL "$URL" -o "$ARCHIVE" || exit 1

rm -rf "$TARGET_DIR"
mkdir -p "$TARGET_DIR"
tar -xzf "$ARCHIVE" -C "$TARGET_DIR" || exit 1
rm -f "$ARCHIVE"

chmod +x "$TARGET_DIR/stockanalyzer"
echo "Extracted release to $TARGET_DIR"

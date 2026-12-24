#!/usr/bin/env bash
# Builds one mod (or all of them) from this repo into dist/.
#   ./build.sh item-giver                 build one mod
#   ./build.sh all                        build every mod
# It compiles against the Minecraft, Fabric Loader and Fabric API files already in your .minecraft
# folder, so play Minecraft 26.2 with Fabric once first. Set MINECRAFT_DIR if yours is somewhere else.
set -euo pipefail
cd "$(dirname "$0")"
MODS=(item-giver effect-menu netherrack-furnace max-level-255 max-enchant)
MC="${MINECRAFT_DIR:-$HOME/.minecraft}"
RELEASE="${JAVA_RELEASE:-25}"
[ $# -ge 1 ] || { echo "Usage: ./build.sh <$(IFS='|'; echo "${MODS[*]}")|all>"; exit 1; }
[ -d "$MC/libraries" ] || { echo "Can't find $MC/libraries. Set MINECRAFT_DIR to your .minecraft folder."; exit 1; }
command -v javac >/dev/null || { echo "javac not found. Install a JDK 25 (for example Eclipse Temurin 25)."; exit 1; }

CP_DIR="${CLASSPATH_DIR:-build/classpath}"
if [ ! -f "$CP_DIR/.done" ]; then
  echo "Collecting Minecraft and Fabric jars from $MC ..."
  rm -rf "$CP_DIR"; mkdir -p "$CP_DIR"
  find "$MC/versions" -name '*.jar' -path "*${MC_VERSION:-26.2}*" -exec cp {} "$CP_DIR/" \;
  find "$MC/libraries" -name '*.jar' -exec cp {} "$CP_DIR/" \;
  api=$(ls "$MC"/mods/fabric-api-*.jar 2>/dev/null | head -1)
  [ -n "$api" ] || { echo "Fabric API isn't in $MC/mods."; exit 1; }
  cp "$api" "$CP_DIR/"
  (cd "$CP_DIR" && unzip -qoj "$(basename "$api")" 'META-INF/jars/*.jar' -d .)
  touch "$CP_DIR/.done"
fi

build_mod() {
  local mod=$1 out=build/$1
  echo "== Building $mod"
  rm -rf "$out"; mkdir -p "$out/classes" dist
  find "$mod/src" -name '*.java' > "$out/sources.txt"
  javac --release "$RELEASE" -proc:none -nowarn -encoding UTF-8 -cp "$CP_DIR/*" -d "$out/classes" @"$out/sources.txt"
  cp -r "$mod/resources/." "$out/classes/"
  [ -f "$mod/LICENSE" ] && cp "$mod/LICENSE" "$out/classes/LICENSE_$mod"
  local id version
  id=$(python3 -c "import json;print(json.load(open('$out/classes/fabric.mod.json'))['id'])" 2>/dev/null || sed -n 's/.*"id": *"\([^"]*\)".*/\1/p' "$out/classes/fabric.mod.json" | head -1)
  version=$(python3 -c "import json;print(json.load(open('$out/classes/fabric.mod.json'))['version'])" 2>/dev/null || sed -n 's/.*"version": *"\([^"]*\)".*/\1/p' "$out/classes/fabric.mod.json" | head -1)
  if [ -d "$mod/variants" ]; then
    for v in "$mod"/variants/*/; do
      v=$(basename "$v")
      rm -rf "$out/v"; cp -r "$out/classes" "$out/v"; cp -r "$mod/variants/$v/." "$out/v/"
      (cd "$out/v" && jar --create --file "../../../dist/$mod-$v-$version.jar" .)
      echo "   dist/$mod-$v-$version.jar"
    done
  fi
  if [ ! -d "$mod/variants" ]; then
    (cd "$out/classes" && jar --create --file "../../../dist/$mod-$version.jar" .)
    echo "   dist/$mod-$version.jar"
  fi
}

if [ "$1" = all ]; then for m in "${MODS[@]}"; do build_mod "$m"; done; else build_mod "${1%/}"; fi

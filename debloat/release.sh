#!/usr/bin/env bash
# Makes lilytv-debloat-VERSION.zip from the last commit. home.py stays out until its test on a TV passes.
set -euo pipefail

version=$1
cd "$(dirname "$0")/.."
name=lilytv-debloat-$version
git archive --format=zip --prefix="$name/" --add-file=LICENSE -o "$name.zip" HEAD:debloat debloat.py README.md lists

work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
unzip -q "$name.zip" -d "$work"
[ "$(python3 -B "$work/$name/debloat.py" --version)" = "$version" ]
[ ! -e "$work/$name/home.py" ]
unzip -l "$name.zip"

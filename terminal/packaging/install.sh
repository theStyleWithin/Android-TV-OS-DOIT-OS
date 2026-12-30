#!/usr/bin/env bash
# Rewritten from Alias Maker (Apache 2.0, theStyleWithin) for DOIT OS. See NOTICE.
# Lays the command layer into a terminal build's $PREFIX. It is a packaging step for the DOIT
# terminal's own package set (see docs/FORK.md), not something a person runs on a box.
#   install.sh PREFIX [APP_ID] [DESTDIR]
# PREFIX is the path on the box; DESTDIR, if given, is put in front of it while building.
set -eu

[ $# -ge 1 ] && [ "${1#/}" != "$1" ] || { echo "usage: install.sh PREFIX [APP_ID] [DESTDIR]" >&2; exit 2; }
prefix="${1%/}"
app_id="${2:-}"
destdir="${3:-}"
src="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
app="$destdir$prefix/share/doit-terminal"

mkdir -p "$app/doit_terminal" "$app/data" "$app/shell" "$destdir$prefix/bin"
cp "$src"/doit_terminal/*.py "$app/doit_terminal/"
cp "$src"/data/*.json "$app/data/"
cp "$src"/shell/doit.bash "$app/shell/"
cp "$src"/doit "$src"/LICENSE "$src"/NOTICE "$app/"
if [ -n "$app_id" ]; then
    case "$app_id" in *[!A-Za-z0-9._]*) echo "bad app id" >&2; exit 2;; esac
    sed -i "s/\"app_id\": \"[^\"]*\"/\"app_id\": \"$app_id\"/" "$app/data/target.json"
fi
printf '#!%s/bin/sh\nexec python3 "%s/share/doit-terminal/doit" "$@"\n' "$prefix" "$prefix" > "$destdir$prefix/bin/doit"
chmod 755 "$destdir$prefix/bin/doit" "$app/doit"
echo "Installed under $destdir$prefix. Add to the end of \$PREFIX/etc/bash.bashrc:"
echo "  [ -r \"$prefix/share/doit-terminal/shell/doit.bash\" ] && . \"$prefix/share/doit-terminal/shell/doit.bash\""

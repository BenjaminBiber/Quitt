#!/usr/bin/env bash
# Bricht ab, wenn die APK eine Berechtigung hat, die Quitt nicht haben soll (NFR-01).
#
# Aufruf: check-permissions.sh <apk>
set -euo pipefail

apk="${1:?APK fehlt}"
aapt2=$(find "$ANDROID_HOME/build-tools" -name 'aapt2*' -type f | sort -V | tail -n 1)
[[ -n "$aapt2" ]] || { echo "::error::aapt2 nicht gefunden unter $ANDROID_HOME/build-tools"; exit 1; }

# Erst speichern, dann prüfen: so geht ein Fehler von aapt2 nicht in einer Pipe unter.
permissions=$("$aapt2" dump permissions "$apk")
echo "$permissions"

if grep -qE "name='android\.permission\.INTERNET'" <<<"$permissions"; then
  echo "::error::Die APK verlangt INTERNET. Vermutlich bringt eine neue Bibliothek die Berechtigung mit."
  exit 1
fi
echo "Keine Internet-Berechtigung."

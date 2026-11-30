#!/usr/bin/env bash
# Wireless debugging helper (Android 11+).
#   1) Phone: Developer options → Wireless debugging → ON → "Pair device with pairing code"
#   2) scripts/wifi.sh pair  <ip:pairport> <code>     (once per laptop)
#   3) scripts/wifi.sh connect <ip:port>              (the port shown on the Wireless debugging screen)
# The connect address is saved, so update.sh / install.sh reconnect automatically next time.
set -euo pipefail
source "$(dirname "$0")/env.sh"
case "${1:-}" in
  pair)    adb pair "${2:?ip:pairport}" "${3:?pairing code}" ;;
  connect) adb connect "${2:?ip:port}" && echo "$2" > "$WIFI_FILE" && c_ok "সংরক্ষিত: $2" ;;
  status)  adb devices -l; [ -f "$WIFI_FILE" ] && echo "সংরক্ষিত Wi-Fi: $(cat "$WIFI_FILE")" ;;
  *) sed -n '2,7p' "$0"; exit 1 ;;
esac

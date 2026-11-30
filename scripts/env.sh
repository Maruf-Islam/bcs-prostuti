# Shared environment for all scripts. Usage: source "$(dirname "$0")/env.sh"
# Works without editing ~/.zshrc: finds JDK 21/17 and the Android SDK itself.

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
PKG="com.maruf.bcsprostuti"
APK="$ROOT/app/build/outputs/apk/debug/app-debug.apk"
WIFI_FILE="$ROOT/scripts/.adb-wifi"   # one line "ip:port" (gitignored via .adb-wifi pattern below)

# --- JDK: Android Gradle Plugin needs 17+, and is tested on 21. System default here may be newer. ---
if [ -z "${BCS_JAVA_HOME:-}" ]; then
  for j in /usr/lib/jvm/java-21-openjdk /usr/lib/jvm/java-17-openjdk; do
    if [ -x "$j/bin/javac" ]; then BCS_JAVA_HOME="$j"; break; fi
  done
fi
if [ -n "${BCS_JAVA_HOME:-}" ]; then export JAVA_HOME="$BCS_JAVA_HOME"; fi

# --- Android SDK ---
export ANDROID_HOME="${ANDROID_HOME:-$HOME/Android/Sdk}"
export PATH="$ANDROID_HOME/platform-tools:$ANDROID_HOME/cmdline-tools/latest/bin:$PATH"
if [ ! -f "$ROOT/local.properties" ]; then
  echo "sdk.dir=$ANDROID_HOME" > "$ROOT/local.properties"
fi

c_ok()   { printf '\033[32m%s\033[0m\n' "$*"; }
c_warn() { printf '\033[33m%s\033[0m\n' "$*"; }
c_err()  { printf '\033[31m%s\033[0m\n' "$*" >&2; }
step()   { printf '\n\033[1;34m== %s ==\033[0m\n' "$*"; }

require_jdk() {
  if [ -z "${JAVA_HOME:-}" ] || [ ! -x "$JAVA_HOME/bin/javac" ]; then
    c_err "JDK 21 পাওয়া যায়নি। চালান: sudo pacman -S --needed jdk21-openjdk"
    exit 1
  fi
}

version_name() { grep '^versionName=' "$ROOT/version.properties" | cut -d= -f2; }
version_code() { grep '^versionCode=' "$ROOT/version.properties" | cut -d= -f2; }

# Make sure exactly one phone is reachable: USB first, then the saved Wi-Fi address.
ensure_device() {
  command -v adb >/dev/null || { c_err "adb নেই। চালান: sudo pacman -S --needed android-tools"; exit 1; }
  local n
  n=$(adb devices | awk 'NR>1 && $2=="device"' | wc -l)
  if [ "$n" -eq 0 ] && [ -f "$WIFI_FILE" ]; then
    adb connect "$(cat "$WIFI_FILE")" >/dev/null 2>&1 || true
    sleep 1
    n=$(adb devices | awk 'NR>1 && $2=="device"' | wc -l)
  fi
  if [ "$n" -eq 0 ]; then
    c_err "কোনো ফোন পাওয়া যায়নি। USB লাগান (USB debugging চালু), অথবা scripts/wifi.sh দিয়ে Wi-Fi যুক্ত করুন।"
    adb devices
    exit 1
  fi
  if [ "$n" -gt 1 ] && [ -z "${ANDROID_SERIAL:-}" ]; then
    export ANDROID_SERIAL
    ANDROID_SERIAL=$(adb devices | awk 'NR>1 && $2=="device"{print $1; exit}')
    c_warn "একাধিক ডিভাইস — $ANDROID_SERIAL ব্যবহার করছি (বদলাতে ANDROID_SERIAL সেট করুন)"
  fi
}

# --user 0: Samsung Secure Folder (user 150) is off-limits to adb, so always target the main user.
app_installed() { adb shell pm list packages --user 0 "$PKG" 2>/dev/null | grep -q "package:$PKG\$"; }
adb_install() { adb install --user 0 "$@"; }

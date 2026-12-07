#!/usr/bin/env bash
set -euo pipefail

APK_PATH="${1:-app/build/outputs/apk/release/seekerpulse-v1.0.apk}"
OUT_DIR="${2:-demo_out}"
mkdir -p "$OUT_DIR"

echo "=== Preparing emulator & FakeWallet ==="
adb wait-for-device
adb shell input keyevent 82 || true
adb shell dumpsys battery set ac 1 || true
adb shell dumpsys battery set level 100 || true

FAKEWALLET_APK="$OUT_DIR/fakewallet-v1-debug.apk"
FAKEWALLET_URL="https://github.com/solana-mobile/mobile-wallet-adapter/releases/download/v2.2.1/fakewallet-v1-debug.apk"
echo "Downloading FakeWallet APK from $FAKEWALLET_URL"
curl -fL --retry 3 --retry-delay 3 -o "$FAKEWALLET_APK" "$FAKEWALLET_URL"

echo "Installing FakeWallet and SeekerPulse APKs..."
adb install -r -g "$FAKEWALLET_APK"
adb install -r -g "$APK_PATH"

adb logcat -c
echo "Starting screenrecord..."
adb shell "rm -f /sdcard/seekerpulse_raw.mp4"
adb shell "screenrecord --bit-rate 6000000 --time-limit 120 /sdcard/seekerpulse_raw.mp4" &
REC_PID=$!

cleanup() {
  echo "Stopping screenrecord cleanly..."
  adb shell "pkill -SIGINT screenrecord" || true
  sleep 3
  kill "$REC_PID" 2>/dev/null || true
  wait "$REC_PID" 2>/dev/null || true
}
trap cleanup EXIT

find_and_tap() {
  local mode="$1"
  local pattern="$2"
  local timeout_sec="${3:-15}"
  python3 - "$mode" "$pattern" "$timeout_sec" << 'PYEOF'
import re, subprocess, sys, time
import xml.etree.ElementTree as ET

mode, pattern, timeout_sec = sys.argv[1], sys.argv[2].lower(), int(sys.argv[3])
deadline = time.time() + timeout_sec

while time.time() < deadline:
    xml_bytes = subprocess.check_output(["adb", "exec-out", "uiautomator", "dump", "/dev/tty"], stderr=subprocess.DEVNULL)
    xml_text = xml_bytes.decode("utf-8", errors="ignore")
    start = xml_text.find("<?xml")
    if start == -1:
        time.sleep(0.8)
        continue
    xml_clean = xml_text[start:]
    end = xml_clean.rfind("</hierarchy>")
    if end != -1:
        xml_clean = xml_clean[:end + len("</hierarchy>")]
    try:
        root = ET.fromstring(xml_clean)
    except ET.ParseError:
        time.sleep(0.8)
        continue

    for node in root.iter("node"):
        txt = (node.attrib.get("text") or "").lower()
        desc = (node.attrib.get("content-desc") or "").lower()
        rid = (node.attrib.get("resource-id") or "").lower()
        matched = False
        if mode == "text":
            matched = pattern in txt or pattern in desc
        elif mode == "id_or_text":
            matched = (pattern in rid) or (pattern == txt) or (pattern in txt)
        if matched:
            bounds = node.attrib.get("bounds", "")
            m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", bounds)
            if m:
                x1, y1, x2, y2 = map(int, m.groups())
                cx, cy = (x1 + x2) // 2, (y1 + y2) // 2
                print(f"Tapping [{mode}:{pattern}] at ({cx},{cy}) text='{node.attrib.get('text','')}' rid='{node.attrib.get('resource-id','')}'")
                subprocess.check_call(["adb", "shell", "input", "tap", str(cx), str(cy)])
                sys.exit(0)
    time.sleep(0.8)

print(f"ERROR: Could not find UI element ({mode}:{pattern}) within {timeout_sec}s", file=sys.stderr)
sys.exit(1)
PYEOF
}

assert_ui_contains() {
  local needle="$1"
  local timeout_sec="${2:-15}"
  python3 - "$needle" "$timeout_sec" << 'PYEOF'
import subprocess, sys, time

needle = sys.argv[1].lower()
deadline = time.time() + int(sys.argv[2])
last_xml = ""

while time.time() < deadline:
    xml_bytes = subprocess.check_output(["adb", "exec-out", "uiautomator", "dump", "/dev/tty"], stderr=subprocess.DEVNULL)
    last_xml = xml_bytes.decode("utf-8", errors="ignore")
    if needle in last_xml.lower():
        print(f"VERIFIED UI contains: {sys.argv[1]}")
        sys.exit(0)
    time.sleep(1.0)

print(f"ASSERTION FAILED: UI missing '{sys.argv[1]}'", file=sys.stderr)
print(last_xml[:3000], file=sys.stderr)
sys.exit(1)
PYEOF
}

echo "=== Step 1: Launch SeekerPulse (Radar Tab) ==="
adb shell am start -W -n com.seekerpulse.app/.MainActivity
sleep 5
assert_ui_contains "SOLANA RISK RADAR" 20
adb exec-out screencap -p > "$OUT_DIR/01_radar_live.png"

echo "=== Step 2: Scroll Radar & Open Token Inspector ==="
adb shell input swipe 540 1500 540 900 400
sleep 2
find_and_tap text "Inspector" 15
sleep 4
assert_ui_contains "ON-CHAIN SPL AUTHORITY AUDIT" 15
adb exec-out screencap -p > "$OUT_DIR/02_inspector_onchain.png"

echo "=== Step 3: Switch to Wallet Tab & Select Devnet ==="
find_and_tap text "Wallet" 15
sleep 2
assert_ui_contains "Connect Mobile Wallet (MWA)" 15
find_and_tap text "Solana Devnet" 10 || true
sleep 1
adb exec-out screencap -p > "$OUT_DIR/03_wallet_ready.png"

echo "=== Step 4: Trigger Connect Mobile Wallet (MWA) & Authorize in FakeWallet ==="
find_and_tap text "Connect Mobile Wallet (MWA)" 15
sleep 3
assert_ui_contains "Authorize" 20
adb exec-out screencap -p > "$OUT_DIR/04_mwa_fakewallet_authorize.png"
find_and_tap id_or_text "btn_authorize" 15 || find_and_tap text "Authorize" 10

sleep 3
assert_ui_contains "MWA 2.0 Authorized" 20
adb exec-out screencap -p > "$OUT_DIR/05_wallet_connected.png"

echo "=== Step 5: Sign Verification Message (MWA) in FakeWallet ==="
find_and_tap text "Sign Verification Message (MWA)" 15
sleep 3
if python3 - << 'PYEOF'
import subprocess
xml_bytes = subprocess.check_output(["adb", "exec-out", "uiautomator", "dump", "/dev/tty"], stderr=subprocess.DEVNULL)
xml_text = xml_bytes.decode("utf-8", errors="ignore").lower()
raise SystemExit(0 if ("btn_authorize" in xml_text or "sign message" in xml_text or "authorize" in xml_text) else 1)
PYEOF
then
  adb exec-out screencap -p > "$OUT_DIR/06_mwa_fakewallet_sign.png"
  find_and_tap id_or_text "btn_authorize" 15 || find_and_tap text "Authorize" 10
fi

sleep 3
assert_ui_contains "MWA SIGNATURE RECEIPT VERIFIED" 20
adb exec-out screencap -p > "$OUT_DIR/07_wallet_signed_receipt.png"

echo "=== Step 6: Trigger Watchlist Sync (MWA) ==="
adb shell input swipe 540 1500 540 900 350
sleep 1
find_and_tap text "Watchlist Sync" 15 || true
sleep 2
if python3 - << 'PYEOF'
import subprocess
xml_bytes = subprocess.check_output(["adb", "exec-out", "uiautomator", "dump", "/dev/tty"], stderr=subprocess.DEVNULL)
xml_text = xml_bytes.decode("utf-8", errors="ignore").lower()
raise SystemExit(0 if ("btn_authorize" in xml_text or "sign message" in xml_text) else 1)
PYEOF
then
  find_and_tap id_or_text "btn_authorize" 10 || find_and_tap text "Authorize" 10
fi
sleep 2
adb exec-out screencap -p > "$OUT_DIR/08_watchlist_synced.png"

echo "=== Finalizing raw screenrecord MP4 ==="
adb shell "pkill -SIGINT screenrecord" || true
sleep 4
adb pull /sdcard/seekerpulse_raw.mp4 "$OUT_DIR/seekerpulse_raw.mp4"
ls -lh "$OUT_DIR"

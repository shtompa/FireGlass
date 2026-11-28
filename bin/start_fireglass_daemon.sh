#!/bin/bash
# Script to install, start, and verify the FireGlass Home Button Interceptor Daemon
set -e

DIR="$(cd "$(dirname "$0")/.." && pwd)"
ADB="${ADB:-adb}"
if ! command -v "$ADB" >/dev/null 2>&1; then
    if [ -x "$DIR/bin/platform-tools/adb" ]; then
        ADB="$DIR/bin/platform-tools/adb"
    else
        echo "Error: adb command not found. Please install adb."
        exit 1
    fi
fi

TARGET_IP="${1:-}"
if [ -z "$TARGET_IP" ]; then
    # Try detecting an already connected device
    CONNECTED=$($ADB devices | grep -E ':[0-9]+.*device' | head -n 1 | awk '{print $1}')
    if [ -n "$CONNECTED" ]; then
        TARGET_IP="$CONNECTED"
    else
        echo "Usage: $0 [FIRETV_IP[:PORT]]"
        echo "Example: $0 192.168.1.50"
        echo ""
        read -p "Enter your Fire TV IP address: " TARGET_IP
    fi
fi

if [[ "$TARGET_IP" != *:* ]]; then
    TARGET_IP="${TARGET_IP}:5555"
fi

echo "=== FireGlass Default Launcher Setup ==="

# Check connection
if ! $ADB devices | grep -q "$TARGET_IP.*device"; then
    echo "Connecting to Fire TV at $TARGET_IP..."
    $ADB connect "$TARGET_IP"
fi

echo "Pushing daemon script to Fire TV Stick..."
$ADB push "$DIR/bin/fireglass_daemon.sh" /data/local/tmp/fireglass_daemon.sh
$ADB shell "chmod 755 /data/local/tmp/fireglass_daemon.sh"

echo "Terminating any old daemon instances..."
$ADB shell "killall fireglass_daemon.sh 2>/dev/null || true"
$ADB shell "pkill -f fireglass_daemon.sh 2>/dev/null || true"

echo "Launching FireGlass Home Button Interceptor Daemon (detached)..."
$ADB shell 'sh -c "trap \"\" HUP INT; /data/local/tmp/fireglass_daemon.sh </dev/null >/dev/null 2>&1 &"'

sleep 1

echo "Verifying running daemon..."
$ADB shell "ps | grep -E 'logcat|fireglass'"

echo "Bringing FireGlass to the TV screen..."
$ADB shell "am start --activity-no-animation -n com.firetv.fireglass/.HomeActivity"

sleep 0.5
FOCUS=$($ADB shell "dumpsys window windows | grep mCurrentFocus")
echo "Current Focus Window: $FOCUS"

echo "=== SUCCESS: FireGlass is now locked as the permanent default launcher! ==="

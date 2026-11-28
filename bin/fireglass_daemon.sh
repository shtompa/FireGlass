#!/system/bin/sh
# FireGlass High-Speed System Daemon for Fire OS 5.2.9.5
# 1. Permanently keeps FireGlass as default launcher
# 2. Handles privileged actions (Reboot, Sleep) requested by FireGlass UI

export PATH=/sbin:/vendor/bin:/system/sbin:/system/bin:/system/xbin

# Clean old buffer
logcat -c 2>/dev/null

while true; do
  logcat -v brief -s ActivityManager:I FireGlass-Control:E | while read -r line; do
    case "$line" in
      *HomeActivity_vNext*)
        am start --activity-no-animation -n com.firetv.fireglass/.HomeActivity >/dev/null 2>&1
        am kill com.amazon.tv.launcher >/dev/null 2>&1
        ;;
      *ACTION_REBOOT*)
        reboot
        ;;
      *ACTION_SLEEP*)
        input keyevent 223
        ;;
    esac
  done
  sleep 1
done

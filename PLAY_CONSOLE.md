# Play Console checklist (Touch Lock 1.6.0+)

Use this when publishing. The app no longer uses AccessibilityService.

## Upload

- Upload **`releases/TouchLock-1.6.0.aab`** (not the APK) as the Play release artifact.
- APK remains for GitHub sideload only.

## App content declarations

### Data safety

- Fill out the form in Play Console → App content → Data safety
- Declare: **no data collected / shared**
- Privacy policy URL (paste this):  
  `https://github.com/vatz88/touch-lock-app/blob/main/PRIVACY.md`  
  Source file: [PRIVACY.md](./PRIVACY.md)

### Foreground service (`specialUse`)

- Feature: user-started touch-blocking overlay with persistent unlock notification
- If deferred/interrupted: lock overlay may stop; user re-enables from the app or QS tile
- Demo video should show: Enable → overlay active → hold-to-unlock → notification Unlock

### Sensitive permissions

- `SYSTEM_ALERT_WINDOW`: required for the core touch-lock overlay. In-app disclosure is shown before Settings.
- No Accessibility API declaration needed (service removed).

## Store listing notes

- Core purpose: prevent accidental pocket taps while media plays
- Do not claim the app fully blocks the notification shade
- Do not claim Accessibility or device-admin / kiosk capabilities

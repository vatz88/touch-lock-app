# Privacy Policy for Touch Lock

**Last updated:** December 15, 2026

Touch Lock (“the app”) is a local utility that blocks accidental touches while media plays.

## Data we collect

Touch Lock **does not collect, transmit, sell, or share** personal data.

- No accounts or sign-in
- No analytics or advertising SDKs
- No internet permission and no network requests from the app
- Preferences (hold duration, shade gap setting) stay in local SharedPreferences on your device

## Permissions

| Permission | Why |
| --- | --- |
| Display over other apps (`SYSTEM_ALERT_WINDOW`) | Draw a transparent overlay that absorbs touches while media keeps playing |
| Foreground service (special use) | Keep the lock overlay active with a persistent notification you can unlock from |
| Notifications | Show the “Touch locked” notification while the lock is on |
| Vibrate | Short haptic feedback during hold-to-unlock |

## Overlay disclosure

When enabled, Touch Lock places a full-screen overlay above other apps. The overlay exists only to block touches. It does **not** read the content of other apps, capture passwords, or record the screen.

## Children’s privacy

The app is not directed at children and does not knowingly collect children’s data.

## Changes

If this policy changes, we will update the date above in the public repository.

## Contact

Open an issue on the project repository: [vatz88/touch-lock-app](https://github.com/vatz88/touch-lock-app)

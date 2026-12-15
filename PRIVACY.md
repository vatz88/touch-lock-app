# Privacy Policy — Touch Lock

**Effective / last updated:** December 15, 2026  
**App:** Touch Lock (`com.pocketlock.app`)  
**Public URL (for Google Play):** https://github.com/vatz88/touch-lock-app/blob/main/PRIVACY.md

Touch Lock is a local Android utility that blocks accidental touches so media (for example YouTube) can keep playing in a pocket.

## Summary for Google Play Data safety

| Question | Answer |
| --- | --- |
| Does the app collect personal or sensitive user data? | **No** |
| Does the app share user data with third parties? | **No** |
| Does the app use data for advertising / analytics? | **No** |
| Data encrypted in transit? | Not applicable (no network data collection) |
| Users can request data deletion? | Not applicable (no account or cloud data) |

## Data we collect

Touch Lock **does not collect, transmit, sell, or share** personal data.

- No accounts or sign-in
- No analytics, crash, or advertising SDKs
- No `INTERNET` permission and no network requests from the app
- Preferences (hold duration, status-bar gap setting) stay only in local SharedPreferences on your device

## Permissions and why we use them

| Permission | Purpose |
| --- | --- |
| Display over other apps (`SYSTEM_ALERT_WINDOW`) | Draw a transparent overlay that absorbs touches while media keeps playing underneath |
| Foreground service (special use) | Keep the lock overlay active with a persistent notification you can unlock from |
| Notifications | Show the “Touch locked” notification while the lock is on |
| Vibrate | Short haptic feedback during hold-to-unlock |

## Overlay disclosure

When you enable Touch Lock, the app places a full-screen overlay above other apps. That overlay exists **only** to block touches. It does **not**:

- Read the content of other apps
- Capture passwords or form input
- Record the screen
- Access your photos, contacts, location, or files

## Children’s privacy

The app is not directed at children under 13 and does not knowingly collect children’s data.

## Changes to this policy

If this policy changes, we will update the date at the top of this file in the public repository.

## Contact

Questions or requests: open an issue at [vatz88/touch-lock-app](https://github.com/vatz88/touch-lock-app).

# Touch Lock

Android utility that locks the touchscreen so media like YouTube can keep playing in a pocket without accidental taps.

## Download

- **Play / install bundle:** [releases/TouchLock-1.6.0.aab](./releases/TouchLock-1.6.0.aab)
- **Sideload APK:** [releases/TouchLock-1.6.0.apk](./releases/TouchLock-1.6.0.apk)

## Use

1. Install and open **Touch Lock**
2. Tap **Enable** — read the overlay disclosure, then allow **Display over other apps** in Settings
3. Adjust options on the home screen (or use the Quick Settings tile)
4. Hold anywhere to unlock

## Options (on the home screen)

- **Hold to unlock** — default 3 seconds (1–5 s)
- **Leave status bar gap** — default on; leaves room to pull the shade (Android does not allow third-party apps to fully block it)
- **Add tile** — adds Touch Lock to Quick Settings

## Privacy

Touch Lock does not collect or transmit personal data.

- Policy: **[PRIVACY.md](./PRIVACY.md)**
- Play Console privacy URL: `https://github.com/vatz88/touch-lock-app/blob/main/PRIVACY.md`

## Play Console

See [PLAY_CONSOLE.md](./PLAY_CONSOLE.md) for Data safety / FGS declaration notes.

## Build

```bash
cp keystore.properties.example keystore.properties
./gradlew assembleRelease bundleRelease
```

Min SDK 26 / target SDK 36.

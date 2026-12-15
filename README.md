# Touch Lock

Android utility that locks the touchscreen so media like YouTube can keep playing in a pocket without accidental taps.

## Download

**[releases/TouchLock-1.5.1.apk](./releases/TouchLock-1.5.1.apk)**

## Use

1. Install and open **Touch Lock**
2. Grant overlay permission when Enable asks for it
3. Adjust options on the home screen, then tap **Enable** (or use the Quick Settings tile)
4. Hold anywhere to unlock

## Options (on the home screen)

- **Hold to unlock** — default 3 seconds (1–5 s)
- **Allow notification shade** — default on. Turn it off to block the shade; Touch Lock will ask you to enable its Accessibility service (the supported way on modern Android). Device-owner / kiosk mode is not required.
- **Add tile** — adds Touch Lock to Quick Settings

## Build

```bash
cp keystore.properties.example keystore.properties
./gradlew assembleRelease
```

Min SDK 26 / target SDK 34.

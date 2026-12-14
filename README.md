# Touch Lock

Android utility that locks the touchscreen so media like YouTube can keep playing in a pocket without accidental taps.

## Download

**[releases/TouchLock-1.4.0.apk](./releases/TouchLock-1.4.0.apk)**

## Use

1. Install and open **Touch Lock**
2. Grant overlay permission when Enable asks for it
3. Tap **Enable**, or use the Quick Settings tile (add it from Settings)
4. Hold anywhere to unlock (duration configurable in Settings)

## Settings

- **Hold to unlock** — default 3 seconds (1–5 s)
- **Allow notification shade** — default on; when off, the overlay covers the status bar so the shade can’t be pulled
- **Add tile** — adds Touch Lock to Quick Settings

## Build

```bash
cp keystore.properties.example keystore.properties
./gradlew assembleRelease
```

Min SDK 26 / target SDK 34.

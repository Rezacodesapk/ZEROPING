# ZEROPiNG

Android VPN client for ZERO VPN (bot + mini-app).

## Build (GitHub Actions)

`Actions` → **Build ZEROPiNG APK** → Run workflow.

Artifact: `ZEROPiNG-v1.2.7-debug`

libbox is downloaded in CI (not committed).

## Local

```bash
./scripts/fetch-libbox.sh
./gradlew assembleDebug
```

Package: `com.zeroping.app` · version `1.2.7`

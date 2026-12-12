# Build and Release Guide

## Debug APK (Automated CI)
1. Push to `main` or trigger **Actions → Buds Lab Android CI → Run workflow**.
2. Download `BudsLab-debug.apk` from the workflow artifacts.
3. On Nothing Phone 3a: enable *Install unknown apps* for your browser/file manager and install the APK.

## Optional Signed Release APK
Configure these GitHub Repository Secrets if you want signed release builds:
- `RELEASE_KEYSTORE_BASE64`
- `RELEASE_KEYSTORE_PASSWORD`
- `RELEASE_KEY_ALIAS`
- `RELEASE_KEY_PASSWORD`

Then run **Actions → Buds Lab Release APK**.

# KO Merchant Manager — 0.2 automation preview

This build adds a configurable, local-only automation engine, not a device-tested turnkey bot. No credentials are committed or stored; shared password is kept in RAM for the current run. ML Kit OCR runs locally. A visible stop overlay aborts the sequence. It uses Android Accessibility APIs and refuses to proceed when a screen/price/position cannot be verified. It does not bypass CAPTCHA or protected screens.

## First-run calibration (each device)
1. Confirm game operator allows automation. Test with one account only.
2. Open the existing screen probe with the game foreground, obtain its package name and verify screenshot support.
3. Open automatic mode, import package, enter IDs, unit-price list and password. Enroll icons from the actual selling inventory by normalized screen crop center and dimensions. Only enrolled unique matches can be listed (up to nine). Icon matching is heuristic; verify on a test account.
4. Edit the example JSON: actual login/server/character labels, coordinate OCR regex with exactly two capture groups, metres per coordinate unit, price input/confirmation labels, merchant success label, and calibrated inventory geometry. Example coordinates are estimates from the supplied video; they are not tested on either Samsung device. Validate movement pulses before enabling. The engine checks distance after movement; it cannot guarantee that no transient overshoot occurs. No automatic move if coordinates/scale unknown.
5. Set calibrated=true only after verifying these. Start. The engine loops accounts, performs active/expired branch, searches configured nearby candidate points, lists recognized items with verified unit prices, checks success, and uses the Android app-info UI to force stop the selected game. If an expected state is missing it stops instead of guessing; it may require manual recovery. No automatic recurring scheduler yet.

## Build
GitHub Actions produces the debug APK. No real game credentials, item samples or screenshots are in the repository. Device testing and calibration are still required. Disable accessibility permission when not in use.

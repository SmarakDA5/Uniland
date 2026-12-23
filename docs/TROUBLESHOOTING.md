# Troubleshooting — Uniland

## Overlay disappears in background on Vivo OriginOS
1. Open **Settings → Battery → Background power consumption management**.
2. Select **Uniland** → **Allow high background power usage**.
3. Open Recents, pull down on **Uniland**, and tap **Lock**.
4. Optionally enable **Autostart** inside **iManager**.

## Media controls do not appear
- Ensure **Notification Access** is enabled for **Uniland Origin Island**.
- Verify the media app exposes an active Android `MediaSession` (some browser tabs or custom players may not).

## Quick reply keyboard does not open
- Tap **Reply** on an expanded messaging notification; Uniland temporarily clears `FLAG_NOT_FOCUSABLE` while the reply field is active.

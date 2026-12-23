# Uniland Device Testing Checklist (Vivo V2338)

- [ ] Overlay aligns cleanly around centered punch-hole (`1080×2408`, `440 dpi`)
- [ ] Idle, Compact Pill, Split Dual-Island, and Expanded Card transitions feel smooth at 60/120 Hz
- [ ] Tap expands/collapses, long-press opens source app, swipe left/right switches activities
- [ ] Multiple simultaneous activities (e.g. Demo Timer + Demo Download, or Media + Charging)
- [ ] Third-party MediaSession controls (Spotify / YouTube / Watchkitty)
- [ ] Inline `RemoteInput` quick replies on supported messaging notifications
- [ ] Charging indicator on plug-in and sound mode indicator on silent/vibrate toggle
- [ ] Pull-to-Send Share Shelf receives `ACTION_SEND` & `ACTION_SEND_MULTIPLE`
- [ ] 6 pinned destinations, clipboard copy, quick notes, fuzzy search
- [ ] Calibration sliders persist across restart via DataStore
- [ ] All 4 themes render cleanly (Pure Black OLED, Retro Dark, Frosted Glass, Dynamic Material You)
- [ ] Quick Settings Tile toggles overlay service on/off
- [ ] Unicall live call & Unicam live recording broadcasts appear when installed

# AALUPAAT 0.12 master TODO

Release gate: build and lint are not device tests. No root, flash, forced default Home or MIUI changes. Keep previous APKs.

- [x] Audit existing source and verify previous cloud build 47780691943
- [ ] Clean desktop: remove remaining empty-state instructions, optional clock, wallpaper and floating dock
- [ ] Desktop / Mobile / Minimal responsive layout
- [ ] Original potato wallpaper and gallery selection
- [ ] Central settings: appearance, layout, dock, icons, language, permissions, performance
- [ ] Six palettes, icon treatment and custom accent
- [ ] Context menu: open, pin, dock pin, info, uninstall
- [ ] Real Android widget hosting, binding, resize and removal
- [ ] Opt-in notification listener and custom panel
- [ ] Files, camera shortcut, optional Termux
- [ ] Unit tests, lint, APK signature and checksum
- [ ] Emulator and Redmi 9i tests, including restore MIUI Home

Current baseline: 0.12 initial layout build successful, not master-plan complete. Existing build-time patches must be preserved until materialized into a maintainable source tree. System-wide MIUI SystemUI replacement is out of scope on locked stock firmware.

## Live development log

- 2026-12-07: Studio candidate added original vector wallpaper, three icon treatments and central settings links. First two builds failed during source transformation, before compilation (runs 47784139336 and 47784263790).
- 2026-12-07: Fixed nested icon expression, downloaded last successful build's source evidence, inspected actual layout and corrected wallpaper anchor and Home empty hint in commit `d94492785fed578316a16955c2e9d1893db3e004`. Retest pending. No new APK verified yet.

- 2026-12-07: Studio 0.12.1 workflow 47784614255 passed compilation, lint, and APK verification. Shell batch commit `dafa906611577bee91bfde9a7164264a1d040d14` adds independent dock pins, rounded dock, Android uninstall intent, appearance/dock headings and reset fixes. Build and physical testing pending. Widget hosting, notifications, full settings redesign still pending.

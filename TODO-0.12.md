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

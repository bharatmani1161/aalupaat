# Device acceptance record
Record date, build SHA-256, model, API, ABI, test case and observed pass/fail/blocked. Use a backed-up secondary device. Keep the current Home app installed.

1. Enable USB debugging, authorize the laptop, run toolkit 02. Verify exactly one authorized target, security patch, ABI, battery and available space.
2. Verify APK checksum, then run 03. Launch once from the stock launcher. Pin/unpin, search in English and Nepali, launch an app, return, try app info, choose AALUPAAT Home and restore the original Home.
3. Repeat at 100%, 130%, 150% and 200% fonts, both orientations and themes, phone and tablet, gesture and button navigation. Test TalkBack, long names, keyboard switch, selection, paste, cutouts and focus order. Capture screenshots with 05.
4. Pick and revoke a test folder, navigate nested folders, search, open and share a disposable file. Cancel picker and chooser. Try a missing viewer, offline provider and removed storage. Verify source files remain intact.
5. Start a custom timer. Rotate, background, kill/restart process, change wall clock and reboot. Expect same-boot elapsed-time restore and reset on reboot. Test reset cancellation and confirmation.
6. Observe battery and thermal readings during ordinary use. Record support, missing sensors, temperatures reported by hardware, frame timing, memory, ANRs and idle drain. Use controlled repeatable workloads for performance claims. Test notification/settings shortcuts, screenshot, screen recording, USB transfer, ordinary app installation and switching keyboards under device policy.
7. Test calls, cellular data, camera, biometrics and representative games only on a verified OS build. Collect local diagnostics, review for personal information, then revoke debugging. Verify stock Home before optional uninstall.
8. DSU trials require separate explicit authorization, compatible signed GSI, backed-up data, sufficient space, OEM support and a tested stock recovery path. Permanent dual boot requires a separate device-specific review. Leave A/B update slots under OTA control.

For the single widget slot, test picker cancellation, initial bind, provider configuration, removal, provider uninstall, rotation, process recreation and return from another launcher. For SAF mutation tests use disposable duplicate names. Compare hashes after copying, revoke access mid-copy, deny deletion, test rename conflict and ensure cancelling delete preserves the source.

# Phase gates

| Phase | Deliverable | Exit criterion |
|---|---|---|
| 0.1 | Foundation launcher + policy | Cloud build/lint/unit tests, emulator UI and physical smoke pass |
| 0.2 | Home, dock, widgets, gestures, personalization | Accessibility, memory, frame stability, fallback tests |
| 0.3 | Health, battery and thermal warnings, focus/screen time | Permission flows, no wakeup storms, reliable device readings |
| 0.4 | Files and optional cloud | Offline, interrupted transfer, quota, conflict, revocation, recovery tests |
| 0.5 | Store, Linux workspace, game mode | Signature and license checks, consent, sandbox, resource limits, game QA |
| 0.6 | AOSP virtual platform | Reproducible build and boot, SystemUI, SELinux, compatibility tests |
| 0.7 | Generic image and DSU trials | Virtual boot and compatible device preflight; no automatic flashing |
| 0.8 | Device support, dynamic allocation research | Verified hardware, encryption, recovery, backup and rollback |
| 0.9 | Signed updates, security and stability QA | No unresolved critical/high security or critical stability findings |
| 1.0 | Stable supported-device releases | Evidence for every supported target and documented limitations |

Do not begin a dependent milestone if the prior phase fails. All later items are plans, not code. Performance targets: 60 Hz frame stability on capable phones, <100 MB launcher PSS as a stretch goal, 99.9% crash-free active user days as a target, never a promise. Benchmark against stock OS under identical conditions. Track APK compatibility (social, games, banking), GMS and Play Integrity separately; never bypass checks.

# Release 3.2.0 — on-device acceptance checklist

- Install over signed 3.1.0 without removing the app. Existing preferences and launcher packs remain.
- Settings: test developer entry in dark and light, English, Persian and Russian; search by name.
- Dev Mode: enter `[developer passphrase]`, `[developer passphrase]`, uppercase and extra spaces with English keyboard; reject wrong key. Show/hide input. Submit via Done and button. Verify invalid input remains editable.
- Rotate or temporarily open Android's file picker; remain unlocked in the same activity session. Explicit lock or leaving Dev Mode relocks. Process recreation starts locked.
- Select signed delta ZIP built for installed base; reject wrong base or altered ZIP. Installer must verify owner package/signing certificate, not the public entry phrase.
- Move between all four tabs quickly; drag across all slots in LTR and RTL, cancel with second pointer, confirm no overshoot or stuck tab.
- Scroll settings/gallery; tap cards, switch Appearance tabs, view icon comparison, splash; confirm no blank frames, flashing, or clipping.
- Repeat on low-memory/power-save and animations-off devices. Confirm reduced motion still allows every action.
- Verify liquid dock renders normally with Prism enabled; verify appearance and styles across Retro/Hyper/Mono, and stock Xiaomi MTZ export/import. No automated device or launcher test ran in this environment.

# Test on real phones before release
1. Export a migration ZIP from 1.99 first; install the signed Compose Alpha as an update. Do not uninstall the old APK unless needed and a backup exists.
2. Verify favorites, collections, mappings, locale, custom font, launcher aliases and original icons; apply pack again if launcher has cached thumbnails.
3. On Android 13+, set performance Balanced or Ultra and prism Liquid Glass. Enter Prism Demo; scroll contrasting tiles underneath the dock. Verify true moving refraction, sharp navigation text, renderer GPU liquid. Compare Frosted Glass and Solid Dock. Try Arabic/Persian RTL, large system font, thermal/battery conditions, slow scroll and fast fling. Test on Nothing, ColorOS and another device; check frame stability and contrast.
4. Test Home Preview with wallpaper and different sizes; create/restore/delete a profile; enable scheduler, background and reopen; edit manual appearance (turns the schedule off). Export/import mapping bundle and undo. Confirm external launcher remains unaffected by local suggestions.
5. Export a PNG/WebP in Composer, inspect alpha and dimensions. Export a migration ZIP and encrypted vault; restore a valid file, reject a modified file/wrong password; check cancellation and storage errors.
6. Open About and tap version seven times. Confirm the Java Era animation, copyable component report and rescue action.
7. The real Compose APK has been built and verified; it still needs the real-phone checks above before public release.

## Alpha 02 readability regression
Run tools/test-compose-contrast.sh with ECJ_JAR pointed at the Eclipse compiler jar. This tests color math and source scope, not device rendering. On Nothing OS, verify Home title/hero at scroll start and after scrolling, Gallery search and icon labels, settings dropdowns/toggles/dialogs, installed app captions, light mode, language Persian and Russian, system font and custom font, font scales 1x / 1.3x / 2x, and dock on high-contrast content.

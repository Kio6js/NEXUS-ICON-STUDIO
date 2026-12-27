# Nexus migration schema 1
A portable ZIP, using UTF-8 filenames and JSON, independent of Android SharedPreferences layout.

Required entry: profile.json (max 1 MiB UTF-8). Root keys:
- format: "nexus-retro-migration"; schema: 1; release: source release string.
- appearance: AppearancePrefs schema 3 (same JSON as appearance profile).
- studio: dock, performance (lite/balanced/ultra/ninja), blur, refraction, opacity, icon_mode.
- favorites: array of stable drawable IDs.
- collections: map of collection names (1–48 chars) to arrays of drawable IDs.
- manual_mappings: map of component names (package/fully qualified activity) to drawable IDs. Advisory local choices, not launcher appfilter updates.
- workshop: tint (ARGB signed int), corner and gloss (0–100).
- fallback_preview, hide_duplicates: booleans.
Optional entries:
- workshop/source.png (up to 2 MiB, at most 1024x1024 pixels); draft.
- workshop/render.png (up to 2 MiB); last saved output.
- font/custom-ui-font (up to 8 MiB); validate as font before use. Included only for selected custom font.
Only these entry names are valid. No arbitrary path extraction, duplicates, unknown entries, directory entries or oversized entries allowed. Require profile entry and schema before apply. Discard unknown drawable IDs; do not make mappings authoritative based on the archive. Hidden launcher/recovery flags are intentionally excluded. Archive is not encrypted. User explicitly confirms restore.
2.0 Compose should implement this contract and retain stable IDs; schema version changes must support migration.

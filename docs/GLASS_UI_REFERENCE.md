# Glass UI reference — File Manager + Gallery

The approved visual reference is the four-device concept image supplied in the conversation (MJ Files + MJ Gallery).

## Visual direction
- One app with two first-class destinations: Files and Gallery.
- Full-bleed atmospheric background with frosted, translucent cards.
- Large rounded storage summary card; compact two-column category tiles.
- Gallery hero/featured media card, Photos / Albums / Favorites filters and three-column thumbnail grid.
- Bottom navigation: Home, Collections, Recent, More (adapted to the app's real navigation and accessibility needs).
- High contrast text and controls over translucent surfaces; do not sacrifice readability for blur.

## Appearance choices
1. Light
2. Dark
3. AMOLED Black
4. Dynamic Color (wallpaper-derived Material You palette on Android 12+)

The selected theme is an app preference and must not silently follow the device's dark-mode toggle. Dynamic Color derives its palette from Android wallpaper colors where the platform supports it. On older Android versions it uses a stable fallback palette.

## Fidelity note
The supplied concept is a rendered visual mockup, not an Android layout specification. Match its composition, spacing, colors, card translucency, corner radii, typography hierarchy and gallery density as closely as practical while preserving working file operations, gallery permissions, media access and responsive layouts. Real photo thumbnails and storage figures must come from the device, never from mock data.

## Implementation foundation
- `GlassDesign.kt` provides the four independent appearance modes, Material color schemes, a full-screen gradient backdrop and reusable frosted panel surface.
- This is a foundation only. The existing screen composables still need to be migrated to these components and verified on-device before claiming the full reference design is complete.

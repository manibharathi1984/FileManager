# Final Pending Report — File Manager + Photos

Updated: 2026-12-22

## Latest implementation update
- Implemented persistent System Default / Light / Dark theme selection in Settings; System Default follows Android system dark mode.
- Implemented MediaStore query for real image/video entries and thumbnail grid via Coil; this is an initial gallery foundation, not full Gallery completion.
- Added SAF folder-tree browsing, directory listing, folder creation, open-with-app, rename, delete and share actions for a user-selected tree. This is an initial usable file-browser layer; clipboard copy/cut/move, multi-select, search, sorting, storage analytics and Safe Folder remain pending.
- Photos still has only basic MediaStore loading and a thumbnail grid; albums, full-screen swipe/zoom, video playback, editing, favorites, batch actions and robust Android 13/14 permission handling remain pending.
- The app display name and launcher icon remain temporary as requested.

## Product direction
One Android app with two first-class sections:
- Files: a practical device file manager.
- Photos: a separate gallery experience for photos and videos.

Design: Concept A — Clean & Modern. Theme modes: System Default, Light, Dark. System Default follows Android's current appearance; Light and Dark are user-selectable and persist across launches. Every screen, dialog, menu, viewer and navigation surface must follow the selected theme.

## Comparison with Google's apps

### Files by Google
Google Files includes storage browsing and search, storage-space visibility, cleanup recommendations (including large/old/duplicate items and app/cache-related suggestions), offline Quick Share, cloud/Drive backup options, and a PIN/pattern-protected Safe Folder. It also provides media playback and storage-device awareness (phone, SD card and USB drive, depending on device/support).
Official feature reference: https://play.google.com/store/apps/details?id=com.google.android.apps.nbu.files

### Gallery by Google (Gallery Go)
Google Gallery provides offline photo/video browsing, automatic organization/grouping, folders and SD-card support, photo auto-enhance/editing, and video trimming/editing. Some automatic people grouping features vary by region.
Official feature reference: https://play.google.com/store/apps/details?id=com.google.android.apps.photosgo
Help reference: https://support.google.com/android/answer/9361143

### Our app — current verified implementation
- Android project scaffold, Compose app entry point and initial Concept A-inspired Home screen: present.
- Bottom navigation for Home / Files / Photos: present.
- Files screen: browses a user-granted SAF folder tree and lists child items; supports create folder, open, rename, delete and Android Sharesheet. It does not yet provide full internal-storage discovery, copy/cut/paste/move, multi-select, search or sorting.
- Photos screen: queries MediaStore for images/videos and renders a basic thumbnail grid with a simple image-opening view; advanced gallery features remain pending.
- Theme: System/Light/Dark choice is persisted and applied to the Material theme; full system-bar/dialog/viewer consistency and accessibility QA remain pending.
- CI: Android CI workflow exists; successful APK build has not yet been verified.

## Feature parity / scope checklist

### Files section — pending
- [ ] Browse internal shared storage with folder hierarchy and breadcrumbs.
- [ ] SD card and USB storage discovery/access where device and Android permissions allow.
- [ ] File/folder listing with real names, types, sizes, dates and thumbnails/icons.
- [ ] Open files with suitable installed apps; handle unsupported file types clearly.
- [ ] Create folder; multi-select; copy, cut, paste, move, rename, delete.
- [ ] Android SAF permission/persisted URI handling and scoped-storage-safe operations.
- [ ] Search by name/type and sort by name/date/size/type.
- [ ] Grid/list toggle and selection/action toolbar.
- [ ] Storage usage summary and large-file discovery.
- [ ] Cleanup suggestions for duplicates/large/old files, with explicit user confirmation before deletion.
- [ ] Safe/private folder protected by PIN or device authentication.
- [ ] Share through Android Sharesheet; Quick Share availability via Android system integration.
- [ ] Optional cloud backup/share via installed providers (no proprietary Google service assumed).

### Photos section — pending
- [x] Initial MediaStore query for real photos and videos; [ ] media-change observer and robust refresh.
- [x] Initial photo/video thumbnail grid; [ ] pagination, large-library performance and polish.
- [ ] Albums and folder-based browsing, including SD card media where accessible.
- [ ] Full-screen photo viewer with swipe navigation and pinch-to-zoom.
- [ ] Video playback and basic playback controls.
- [ ] Multi-select, share, favorite, delete and move/copy actions.
- [ ] Safe Android 13+ selected-photo access and Android 14+ partial visual media access handling.
- [ ] Photo editing: rotate, crop, filters and save-as-copy.
- [ ] Auto-enhance (optional; requires an image-processing implementation).
- [ ] Video trim/edit (optional; requires media editing implementation).
- [ ] Trash/recycle bin with restore and retention policy, if implemented safely.
- [ ] Date grouping and optional on-device smart categories; face/person grouping must be opt-in, private and evaluated separately.

### Shared app / quality — pending
- [x] System Default / Light / Dark theme setting and persisted preference (initial implementation).
- [ ] Apply theme consistently to all screens, dialogs, menus, status/navigation bars and viewer.
- [ ] Settings screen and app information.
- [ ] Accessibility, large text, touch targets, landscape and tablet layouts.
- [ ] Empty/loading/error states, permission-denied guidance and storage unavailable states.
- [ ] Performance tests with large folders and photo libraries.
- [ ] Verify delete/move/copy behavior, SAF edge cases and media refresh.
- [ ] Privacy review; no unnecessary network access or background upload.
- [ ] Build and install test on Android 8+ and current Android versions.
- [ ] Fix CI failures; confirm Debug APK artifact is generated and downloadable.

## Important implementation note
The goal is a unified app with the useful capabilities users expect from Files by Google and Gallery by Google, not a pixel-for-pixel copy. Google-only services (for example, Google's proprietary cloud backup or Quick Share internals) will be accessed only through supported Android/system integrations or compatible providers; do not claim exact parity until tested.

## Current status
The project is still in development. The file-browser foundation has advanced, but the checklist below is not complete. No final Debug APK or successful CI run has yet been verified for the latest commits. Do not describe this build as final.

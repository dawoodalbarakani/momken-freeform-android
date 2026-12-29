# Momken Freeform for Android

An independent Android-native infinite canvas for capturing, organizing, and collaborating on ideas. Inspired by collaborative whiteboard workflows; it does not use Apple's source code, branding, or proprietary assets.

## Product direction
- Infinite canvas with navigation, zoom, and object manipulation
- Sticky notes, rich text, freehand ink, shapes, connectors, tables, and media
- Boards, folders, templates, search, scenes, comments, and sharing
- Offline-first editing with durable local storage and synchronization
- Real-time collaboration, presence, invitations, and permissions
- Adaptive phone/tablet layouts, Arabic RTL and English, light and dark themes
- Export to common document and image formats; accessibility throughout

## Current implementation
The first vertical slice establishes a native Kotlin + Jetpack Compose app shell and an interactive board prototype with pan/zoom, draggable sticky notes, note creation, and a responsive tool rail. Persistence, media, collaboration, and export are planned follow-on milestones and are not complete yet.

## Build
Open in Android Studio with JDK 17, or run `./gradlew :app:assembleDebug`.

See [architecture](docs/architecture.md) and [roadmap](docs/roadmap.md).

## License
Apache-2.0

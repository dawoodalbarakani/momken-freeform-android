# Roadmap

## Foundation
- [x] Public Android repository and Compose application shell
- [x] Infinite-canvas pan and zoom
- [x] Typed canvas element model with stable IDs
- [x] Sticky-note selection and drag
- [x] Undo/redo history with gesture transactions
- [x] Unit tests for history behavior
- [x] Pin Gradle version in CI and publish debug APK artifact
- [x] Confirm green CI build

## Core canvas
- [x] Basic text blocks on the canvas
- [x] Rectangle shape elements
- [x] Tap-to-edit text blocks with a single undo/redo transaction
- [ ] Rich text editing
- [x] Basic z-order controls (bring selected to front / send selected to back)
- [ ] Additional shapes and connectors
- [ ] Ink drawing and eraser
- [x] Rectangle resize and rotate handles
- [x] Multi-select, group drag, and alignment controls

## Documents and media
- [x] Room persistence and debounced autosave for the default board
- [ ] Multiple boards and board management
- [ ] Image, video, audio, PDF, and file attachments
- [ ] Tables and link previews
- [ ] Import/export and board thumbnails

## Product
- [x] First-pass visual hierarchy, adaptive tool dock, and theme toggle
- [x] Arabic and English resources for core canvas actions
- [x] 48dp touch areas for shape transform handles
- [ ] Full accessibility audit and responsive device testing
- [ ] Board sharing and collaboration
- [ ] Search, folders, and templates

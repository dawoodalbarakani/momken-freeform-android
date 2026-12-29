# Architecture

## Android client
- Kotlin + Jetpack Compose for native Android.
- Board state is represented by immutable snapshots of typed canvas elements.
- Elements use stable string IDs and document-space coordinates; viewport pan/zoom remains separate.
- Pointer input is scoped to each element for selection and dragging.
- Undo/redo records discrete edits; a drag gesture is one transaction.

## Document model
Workspace → folders → boards. A board contains typed elements, scenes, comments, and collaborators.
Current element: sticky note. Planned types: text, ink path, shape, connector, table, image, video, audio, PDF, document, and link.
Each element has a stable ID, geometry, style, z-index, and typed payload.

## Persistence and sync
Next: persist snapshots with Room and autosave. Add sync after document schema and operation semantics stabilize. Collaboration will use authenticated sessions, ordered operations, presence channels, and explicit conflict handling. Avoid introducing a CRDT until concurrent-edit requirements justify it.

## Security
Treat imported files and shared content as untrusted. Enforce authorization server-side for every board operation. Store tokens using platform-backed secure storage. Share links need revocation and scoped permissions.

# Architecture

## Android client
- Kotlin + Jetpack Compose for a native Android experience.
- The board owns viewport transform state and typed canvas elements.
- Elements use stable IDs and document-space coordinates; viewport pan/zoom is separate.
- Pointer input is handled at the board viewport; object gestures are scoped to each element.
- Adaptive tool surfaces respond to compact and expanded window sizes.

## Planned document model
Workspace → folders → boards. A board contains elements, scenes, comments, and collaborators.
Element types: sticky note, text, ink path, shape, connector, table, image, video, audio, PDF, document, and link.
Each element has geometry, style, z-index, and typed payload.

## Persistence and sync
Start with Room for durable local state behind a repository boundary. Add sync after the document schema and operation semantics stabilize. Collaboration will use authenticated sessions, ordered operations, presence channels, and explicit conflict handling. Avoid introducing a CRDT until concurrent-edit requirements justify it.

## Security
Treat imported files and shared content as untrusted. Enforce authorization server-side for every board operation. Store tokens using platform-backed secure storage. Share links need revocation and scoped permissions.

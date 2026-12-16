---
name: kommon-tracking
description: Consume generic tracking scopes, taps, and lifecycle-aware Compose exposure.
---

# Generic tracking

- Depend on `tracking` for pure contracts and `tracking-compose` only when using Compose.
- Implement `TrackingID` with stable lowercase snake-case values of at most 24 characters.
  `TrackingScope` logs invalid identifiers and paths over three container segments; invalid
  snapshots never emit. Provide `LocalTrackingLogger` to observe misuse.
- Provide a `TrackingSink` through `LocalTrackingSink`. Keep provider mappings and event names in
  the consuming application. Use `RecordingTrackingSink` from `testing` in tests.
- Wrap each distinct screen in `TrackingScreen`. Set `exposurePaused` when covered; lifecycle
  below RESUMED also cancels dwell. A nested sheet representing another screen needs its own root.
- Use `TrackingContainer` for scope inheritance; it renders nothing. Apply `trackExposure` to the
  desired layout root and pass a stable identity. For container exposure use the tracker's
  `containerElement`. Build a child tracker by value for callbacks outside a container's content.
- Exposures default to 50% visibility for 500 ms continuously, once per location and identity
  during one composition appearance. Positions and attributes do not affect deduplication.
  Taps are explicit and never imply exposure.

# Changelog

## 2.30.0

Requires Navigine SDK 2.30.0.

### Breaking
- `DefaultTrackingNavigineLocation` (tracking artifact): new required parameter
  `liveNotificationsManager`. The live objects layer is bound once all three managers
  are non-null. Follows the SDK change in `TrackingSdk.getLiveObjectsLayer`.
- `NavCameraPositionState.position` is no longer updated optimistically by camera
  commands. It reflects only what the SDK reports; use `onFinished` to act after a
  movement completes.
- `LocationUiSettings`: new constructor parameters. Recompile code that depends on it.

### Added
- Scale bar: `LocationUiSettings.isScaleBarEnabled` and `scaleBarPlacement`.
- `NavCameraPositionState.isAttached`.
- `flyTo` / `animateTo` overloads with an `onFinished` lambda. The library keeps the
  callback alive; it is invoked exactly once.

### Changed
- Camera commands issued before the map is attached are deferred (the latest one wins)
  instead of being dropped. A replaced command receives `onFinished(false)`.
- The camera state is attached before `onWindowReady`, so camera commands can be
  issued from there.

### Deprecated
- `flyTo` / `animateTo` overloads taking `CameraCallback`.

### Fixed
- Live layer settings (mode, filter, tracks) were lost after the layer was rebound.
- `DefaultTrackingNavigineLocation` was annotated as map content and could not be
  called from regular UI code without warnings.

### Known issues
- Camera commands issued before the location content loads are cancelled by indoor
  auto-fit and finish with `onFinished(false)`. A fix is planned in the SDK.
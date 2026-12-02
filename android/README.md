# Campus Nav — Native Android Foundation

**Status:** source foundation only. No APK has been built or installed on this computer.  
**Scope:** Kotlin + Jetpack Compose UI foundation, shared journey state, and a Python Navigation Core adapter boundary.  
**Data:** existing synthetic M1 fixture only. No real campus data, paths, distances, entrances, or accessibility facts are included.

> **Historical snapshot:** this file records the initial Android foundation, not the current repository state. The active app now defaults to surveyed data; use the root [README](../README.md) and current workflow for present-day project/build details.

---

## 1. Audit summary

The existing Python Core is unchanged and remains the routing authority:

- `NavigationEngine` uses distance-only Dijkstra over the expanded state `(node_id, incoming_edge_id)`.
- The default cost model is `DistanceCostModel`.
- The public route result is `RouteResult.to_dict()`.
- Instructions are Vietnamese, with orientation first, one directed-edge step per edge, and an arrival cue last.
- The synthetic navigation fixture has 12 nodes, 28 directed edges, and 10 POIs.
- The Python package has no third-party runtime dependencies and requires Python `>= 3.10`.
- Existing Python tests remain untouched.

The Android layer must not reimplement Dijkstra or instruction generation. It calls the existing core through a narrow Kotlin interface.

## 2. Android project structure

```text
android/
  settings.gradle.kts
  build.gradle.kts
  gradle.properties
  gradle/libs.versions.toml
  app/
    build.gradle.kts
    proguard-rules.pro
    src/main/
      AndroidManifest.xml
      java/com/hcmus/campusnav/
        CampusNavApplication.kt
        MainActivity.kt
        AppContainer.kt
        data/
          CampusDataSource.kt
          SyntheticCampusDataSource.kt
        navigation/
          NavigationEngine.kt
          NavigationModels.kt
          PythonNavigationEngine.kt
        state/
          JourneyState.kt
          JourneyViewModel.kt
        ui/
          CampusNavApp.kt
          AccessibilityModeScreen.kt
          DemoModeScreen.kt
          Components.kt
          Theme.kt
      python/
        campus_nav_android_bridge.py
      res/values/
        strings.xml
        themes.xml
      res/values-night/
        themes.xml
    src/test/java/com/hcmus/campusnav/state/
      JourneyStateTest.kt
```

The existing synthetic JSON is not copied into the source tree. `app/build.gradle.kts` adds `../data/synthetic` as an assets directory, and `SyntheticCampusDataSource` copies the required files into app-private storage at runtime.

The existing Python package is copied at build time by `syncPythonCore` into `build/generated/python`, excluding `__pycache__`. The repository `src/campus_nav` remains the single source of truth.

## 3. Architecture

### UI

- `CampusNavApp` hosts one shared `JourneyViewModel`.
- `AccessibilityModeScreen` is intentionally large-text, explicit-control, and TalkBack-oriented.
- `DemoModeScreen` presents the same state in a denser observer layout.
- Switching mode changes only presentation and `JourneyMode`; it does not create a second engine, route, origin, destination, or step index.

### State

`JourneyState` contains:

- mode;
- engine status;
- synthetic/surveyed data label and provenance;
- current POIs;
- origin and destination;
- route result;
- current step index;
- loading/error state.

`JourneyViewModel` is the single owner of that state. Both screens receive the same state and callbacks.

### Navigation boundary

```text
Compose UI
  -> JourneyViewModel
    -> NavigationEngine (Kotlin interface)
      -> PythonNavigationEngine
        -> campus_nav_android_bridge.py
          -> unchanged campus_nav Python Core
```

No routing logic exists in Kotlin. If Python cannot start or the bridge fails, the UI shows an engine-unavailable/error state; it does **not** silently fall back to a Kotlin routing implementation.

## 4. Python-to-Android integration recommendation

**Recommended approach: Chaquopy 17.2.0.**

Reasons:

- The Python Core is pure standard-library Python and has no pip requirements.
- Chaquopy packages Python and the core inside the APK, preserving offline execution.
- Kotlin calls a small Python bridge that returns the existing JSON route contract.
- No remote backend, no network permission, and no algorithm duplication.

Selected configuration:

| Setting | Value |
|---|---|
| Chaquopy | `17.2.0` |
| Python | `3.13` |
| ABIs | `arm64-v8a`, `x86_64` |
| minSdk | 24 |
| compileSdk | 37 |
| targetSdk | 36 |
| JDK | 17 |
| AGP | 9.2.0 |
| Gradle | 9.4.1 |
| Compose BOM | 2026.09.00 |
| Kotlin | built-in Kotlin in AGP 9.2 (KGP 2.2.10); Compose compiler plugin 2.2.10 |

Chaquopy 17.2 documents support for AGP 7.3–9.5, Python 3.10–3.15, and minSdk 24. Python 3.12+ is 64-bit only, hence the two ABI filters.

### Alternatives considered

| Option | Decision |
|---|---|
| Pure Kotlin routing port | Rejected for this foundation. It would duplicate the required Python implementation and risk contract drift. |
| Remote Python backend | Rejected. It violates the offline/local constraint and introduces a backend. |
| Flet / BeeWare UI | Rejected for this app. The project target is native Kotlin + Compose and TalkBack semantics; those frameworks are not a substitute for the current Compose foundation. |
| Embedded Python via Chaquopy | Selected as the integration path, pending build/device verification. |

### Important status

The Chaquopy integration is **scaffolded but not verified** on this computer:

- no Android SDK or emulator was used;
- no APK was assembled;
- no Python runtime was started on a device;
- no TalkBack test was performed.

The UI can be developed against the `NavigationEngine` interface while this remains unresolved.

## 5. Data-source boundary and surveyed-data migration

`CampusDataSource` is the data boundary:

```text
CampusDataSource
  -> SyntheticCampusDataSource (implemented)
  -> future SurveyedCampusDataSource (not implemented)
```

`CampusDataFiles` carries the data path, config path, provenance, and a display label. A future surveyed source can copy a validated imported dataset into app-private storage and return `provenance = "surveyed"`.

No UI redesign is required to switch sources. The UI already displays data label and provenance, and the engine receives only file paths.

## 6. Build and verification required on another computer

The current developer computer is not suitable for Android Studio/emulator work. The following must be done elsewhere.

### Prerequisites

- Android Studio with AGP 9.2 support.
- JDK 17.
- Android SDK Platform 37.
- Android Build Tools 36.0.0.
- Gradle 9.4.1 (or generate the wrapper with that version).
- Python 3.13 on the build machine if bytecode compilation is enabled. The current build disables source pyc compilation for readable development tracebacks; if it is re-enabled, Python 3.13 is required.
- A physical Android device with TalkBack and Vietnamese TTS for accessibility checks.

### Commands

```text
cd android
gradle wrapper --gradle-version 9.4.1
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

On Windows:

```text
cd android
gradle wrapper --gradle-version 9.4.1
gradlew.bat :app:assembleDebug
gradlew.bat :app:testDebugUnitTest
```

Install on a device:

```text
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### Device checks still required

- App starts and Python initializes.
- Synthetic POI list loads.
- `N01 → N10` route loads from the existing synthetic fixture.
- Both modes show the same origin, destination, route, and current step after switching.
- TalkBack reads controls, headings, status messages, and step text.
- TalkBack can traverse the step list and controls without focus traps.
- No app-level TTS speaks over TalkBack.
- Error state appears if Python is unavailable; no Kotlin fallback routing occurs.
- Rotate/recreate the activity and confirm journey state survives via the ViewModel.
- Check APK size, startup time, and 16 KB page-size behavior on the target device.

## 7. Safety and scope limitations

- The app uses synthetic data only.
- The data-provenance banner and safety note are always visible; the current source displays the synthetic warning.
- No real campus paths, distances, entrances, accessibility conditions, or safety guarantees are claimed.
- No GPS, BLE, IMU, camera, SLAM, or live positioning is implemented.
- No accessibility-aware weighted routing is implemented.
- The app is not production-ready and is not safe for independent real-world walking.
- Surveyed data must not replace the synthetic source until the survey specification and validation gates are complete.

## 8. Migration plan from the web flow

| Stage | Work | Exit condition |
|---|---|---|
| 1. Android shell | Compose UI, shared state, mode switch, synthetic data source, engine interface. | UI source compiles on a machine with Android Studio; synthetic POIs load. |
| 2. Python integration | Validate Chaquopy startup, data packaging, bridge calls, and route/instruction DTO parsing on a physical device. | Synthetic route `N01 → N10` matches the existing Python output. |
| 3. Accessibility parity | TalkBack traversal, focus order, labels, live regions, step controls, error states. | TalkBack can complete the full flow without focus traps or app-level TTS conflicts. |
| 4. Surveyed data | Implement a `CampusDataSource` for validated survey data; keep the same UI and engine interface. | Surveyed fixture passes validation and route smoke tests; UI changes only labels/provenance. |
| 5. Future accessibility profile | Add a separate approved data/profile design only after the survey schema and policy are approved. | Out of scope for this foundation; no weighted routing is introduced here. |

The web prototype remains an untouched reference. It is not imported into the Android app, and no web files are modified.

## 9. Unresolved decisions

- Verify AGP 9.2 + Chaquopy 17.2 + Compose BOM 2026.09.00 on the actual build machine.
- Decide whether to commit a Gradle wrapper or rely on Android Studio-generated tooling.
- Verify Python 3.13 runtime startup and APK packaging on device.
- Confirm the 64-bit-only ABI choice is acceptable for the intended devices.
- Decide whether to enable Python bytecode compilation for release.
- Measure APK size and cold-start impact.
- Decide whether the accessibility mode uses only TalkBack traversal or a future controlled announcement strategy; no app TTS is implemented.
- Define the surveyed-data source adapter and import path after survey validation.
- Decide whether a future accessibility route profile is needed; it is out of scope here.
- Confirm TalkBack behavior on the target device and OS version.

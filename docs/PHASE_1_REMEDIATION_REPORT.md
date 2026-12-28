# Phase 1 VoiceNavigator Reliability Remediation Report

**Branch:** `feature/survey-map-scaling-integration`  
**HEAD:** `a1ee8bfe1f0bc7a4e0d4a93d4b124f98a0e2be35`  
**Date:** 2026-11-26  
**Audit source:** `docs/COMPREHENSIVE_UI_UX_ACCESSIBILITY_AUDIT.md` (findings VN-01 – VN-04)  
**Spec source:** `docs/ui-ux-design-specification-v1.3.1.md` (A8/N3/N4 wording)

## Scope

Implement Phase 1 core reliability remediation for the VoiceNavigator accessibility flow:

- VN-01 — Reliable step announcements
- VN-02 — Engine/route failure recovery
- VN-03 — Correct completion semantics
- VN-04 — Dataset provenance and safety disclosure

The implementation preserves all pre-existing working-tree changes (surveyed/synthetic map data, validation, documentation), keeps the native Kotlin/Compose architecture, `JourneyState`/`JourneyViewModel`, Python routing integration, and the default surveyed dataset. No GPS, app-owned TTS, backend, new screens, or unrelated reverts were introduced.

## Summary of changes

### VN-01 — Reliable step announcements

- `StepGuidanceScreen.kt`
  - Replaced the per-step pane-title mutation with a **static destination pane title** (`guidance_pane_title`).
  - Added a **single polite live-region node** that owns the changing step summary (step counter, instruction, distance, landmark, final-step notice).
  - Kept the visual instruction, progress headline, and landmark labels non-traversable so TalkBack users hear one concise announcement.
  - Preserved the "Đọc lại bước hiện tại" custom action; it now toggles a prefix on the live-region text so the same node is announced again.

- `strings.xml`
  - Kept `guidance_pane_title` as the static destination context.
  - Removed the now-unused `guidance_step_announcement` and old `journey_completed_title` wording.

### VN-02 — Engine failure recovery

- `JourneyViewModel.kt`
  - `findRoute()` exceptions (`NavigationEngineException` and generic) are now treated as **route failures only**.
  - They no longer overwrite `engineStatus`; campus-data readiness remains independent of a failed route calculation.
  - `loadCampus()` continues to report campus-data errors through `EngineStatus.ERROR` / `EngineStatus.UNAVAILABLE` and exposes a retry path.

- `VoiceLocationInputScreen.kt`
  - Added `onRetryEngine` parameter.
  - When campus data is loading, errored, or empty, the screen hides the microphone and list fallback and shows a clear status message plus a **Thử lại** button.
  - Static onboarding text appears only when usable POIs are available.
  - Disabled the mic button during the `PROCESSING` state.

- `LocationPickerScreen.kt`
  - Added `engineStatus` and `onRetryLoadCampus` parameters.
  - When `pois` is empty, the picker shows a loading/error/empty message and a retry action instead of an empty search field and list.

- `VoiceComponents.kt`
  - Added `enabled` parameter to `VoiceMicButton`.

- `CampusNavApp.kt`
  - Wired `viewModel::loadCampus` as the retry action for both voice input and list picker.

### VN-03 — Correct completion semantics

- `StepGuidanceScreen.kt`
  - Completion (`onCompleteJourney`) is now gated on `currentStep.isArrivalCue` when the user is on the final step.
  - A route that merely ends without an arrival cue cannot claim physical arrival; the forward action is disabled.

- `CampusNavApp.kt`
  - `onCompleteJourney` now checks `state.isJourneyCompleted` before entering `JourneyCompleteScreen`.

- `JourneyCompleteScreen.kt`
  - Rewrote with the approved A8 rehearsal-completion wording.
  - Pane title: "Bạn đã xem hết lộ trình đến &lt;đích&gt;".
  - Main title: "Bạn đã hoàn thành lộ trình".
  - Summary: "Bạn đã xem hết &lt;n&gt; bước hướng dẫn của hành trình."
  - Actions are composed after context so TalkBack traverses context first, while they remain visually anchored at the bottom.

### VN-04 — Provenance and safety disclosure

- `RouteConfirmationScreen.kt`
  - Added `dataLabel` and `provenance` parameters.
  - Reordered content so endpoints, provenance, safety note, and route readiness are read before the action buttons.
  - Endpoint names wrap with ellipsis and remain accessible through a single route-summary content-description.
  - Added polite live-region treatment for the ready status and assertive treatment for error statuses.

- `StepGuidanceScreen.kt`
  - Added `ProvenanceInfo` and `SafetyNote` above the live-region step announcement so the limitation is visible before guidance starts.

- `Components.kt`
  - Added `ProvenanceInfo` composable with distinct caution/info treatments for `surveyed`, `synthetic`, and unknown provenance.
  - Added `SafetyNote` composable for the no-live-position limitation.

- `strings.xml`
  - Added/kept provenance banners (`surveyed_banner`, `synthetic_banner`, `unknown_banner`) and `not_safe_note`.

## Files modified

### Production code

- `android/app/src/main/java/com/hcmus/campusnav/state/JourneyViewModel.kt`
- `android/app/src/main/java/com/hcmus/campusnav/ui/CampusNavApp.kt`
- `android/app/src/main/java/com/hcmus/campusnav/ui/Components.kt`
- `android/app/src/main/java/com/hcmus/campusnav/ui/JourneyCompleteScreen.kt`
- `android/app/src/main/java/com/hcmus/campusnav/ui/LocationPickerScreen.kt`
- `android/app/src/main/java/com/hcmus/campusnav/ui/RouteConfirmationScreen.kt`
- `android/app/src/main/java/com/hcmus/campusnav/ui/StepGuidanceScreen.kt`
- `android/app/src/main/java/com/hcmus/campusnav/ui/VoiceComponents.kt`
- `android/app/src/main/java/com/hcmus/campusnav/ui/VoiceLocationInputScreen.kt`
- `android/app/src/main/res/values/strings.xml`

### Tests

- `android/app/src/test/java/com/hcmus/campusnav/state/JourneyViewModelConcurrencyTest.kt` — updated to assert route exceptions do not poison `engineStatus`.
- `android/app/src/test/java/com/hcmus/campusnav/state/JourneyViewModelRecoveryTest.kt` — **new** focused recovery tests for campus-load retry and route exceptions.
- `android/app/src/test/java/com/hcmus/campusnav/ui/RouteConfirmationAccessibilityTest.kt` — **new** coverage for provenance/safety, action ordering, and readiness states.
- `android/app/src/test/java/com/hcmus/campusnav/ui/StepGuidanceAccessibilityTest.kt` — updated to assert static pane title + single live region, and added arrival-cue completion gate tests.
- `android/app/src/test/java/com/hcmus/campusnav/ui/VoiceNavigationFlowTest.kt` — updated to assert the new live-region baseline and A8 completion wording.
- `android/app/src/test/java/com/hcmus/campusnav/ui/VoiceScreenAccessibilityTest.kt` — updated to assert campus-data retry UI and conditional mic/list visibility.

## Build and test results

### Attempted command

```powershell
D:\Trong\2. My project\android-ui-ux\android> .\gradlew testDebugUnitTest --no-daemon
```

### Result

```
FAILURE: Build failed with an exception.

* What went wrong:
Could not determine the dependencies of task ':app:testDebugUnitTest'.
> SDK location not found. Define a valid SDK location with an ANDROID_HOME
  environment variable or by setting the sdk.dir path in your project's
  local.properties file at 'D:\Trong\2. My project\android-ui-ux\android\local.properties'.
```

### Environment verification

- Java 17 (Microsoft OpenJDK 17.0.21) is available.
- No Android SDK installation was found in the usual Windows locations:
  - `%LOCALAPPDATA%\Android\Sdk`
  - `C:\Program Files (x86)\Android`
  - `C:\Android`
- `ANDROID_HOME` / `ANDROID_SDK_ROOT` are not set.
- `ktlint` / `kotlinc` standalone are not installed.

### Impact

The missing Android SDK prevents any Gradle task from configuring, including unit tests, lint, and compilation. This is a **tooling gap**, not a code failure. All production and test code was reviewed statically for:

- missing imports (fixed missing `androidx.compose.ui.graphics.Color` import in `Components.kt`);
- missing string resources (verified every `R.string.*` reference in `main/` and `test/` exists in `strings.xml`);
- parameter compatibility (all new parameters have defaults; existing call sites remain valid);
- type compatibility with the existing `NavigationEngine`, `JourneyState`, and `RouteStepDto` contracts.

## Remaining unverified runtime behavior

The following should be verified on a machine with the Android SDK and on a physical device/emulator once the SDK is available:

1. **TalkBack announcement cadence** for the new live region in `StepGuidanceScreen` — confirm it announces once per step change and does not re-announce on configuration changes or recompositions.
2. **Repeat action** — confirm tapping "Đọc lại bước hiện tại" re-announces the live-region text immediately.
3. **Route failure recovery** — confirm that after a route exception the user can choose a different destination and retry without restarting the app.
4. **Campus-data retry** — confirm that tapping **Thử lại** after a campus-load error re-runs `loadCampus()` and refreshes both voice and list pickers.
5. **Completion gate** — confirm that a route whose final step lacks `isArrivalCue` cannot reach `JourneyCompleteScreen`.
6. **Provenance/safety visibility** — confirm that surveyed, synthetic, and unknown provenance labels render correctly with accessible contrast.
7. **No regression in Python routing integration** — run the full voice-flow end-to-end with the default surveyed dataset.
8. **N5 completion Back dialog** — confirm System Back on the completion screen opens the confirmation dialog, and that Cancel preserves the summary while Confirm resets to origin.
9. **Missing-arrival-cue explanation** — confirm TalkBack reads the static explanation when the final step lacks an arrival cue, and that it does not re-announce on recomposition.

## Addendum — Phase 1 final corrections (2026-11-26)

After the post-implementation verification review, the following two VN-03 issues were corrected:

### N5 completion Back confirmation dialog

- **File:** `android/app/src/main/java/com/hcmus/campusnav/ui/JourneyCompleteScreen.kt`
- **Change:** Added a local `showResetDialog` state and a `BackHandler` that opens an `AlertDialog` instead of resetting immediately. The dialog reuses the existing reset strings (`reset_route_dialog_title`, `reset_route_dialog_message`, `reset_route_confirm`, `reset_route_cancel`). Cancel/dismiss closes the dialog and preserves the completion screen; Confirm invokes `onBack()`.
- **Wiring:** `CampusNavApp.kt` no longer owns the completion-screen BackHandler or dialog state. It now passes `onBack = { viewModel.resetRoute(); currentScreen = VoiceNavScreen.ORIGIN_VOICE }` to `JourneyCompleteScreen`.

### Missing-arrival-cue explanation

- **File:** `android/app/src/main/java/com/hcmus/campusnav/ui/StepGuidanceScreen.kt`
- **Change:** When `isLastStep && !currentStep.isArrivalCue`, a static explanatory `Text` is shown above the navigation controls. The text is a normal traversal stop, not a live region, so it is discoverable without repeated announcements.
- **String:** Added `guidance_missing_arrival_cue` = "Lộ trình này chưa có thông tin xác nhận điểm đến. Bạn có thể quay lại hoặc đặt lại hành trình."

### Tests added/updated

- `android/app/src/test/java/com/hcmus/campusnav/ui/JourneyCompleteScreenTest.kt` — new tests for completion context, Back dialog open/cancel/confirm semantics, and dialog title/message/action readability.
- `android/app/src/test/java/com/hcmus/campusnav/ui/StepGuidanceAccessibilityTest.kt` — added tests asserting the missing-arrival-cue explanation is present for non-arrival final steps and absent for arrival-cue final steps.
- `android/app/src/test/java/com/hcmus\campusnav\ui\LocationPickerAccessibilityTest.kt` — added retry tests for empty/error picker state and loading state.
- Updated existing `JourneyCompleteScreen` call sites in tests to pass the new `onBack` parameter.

### Minor cleanup

- Replaced the redundant landmark fallback expression in `StepGuidanceScreen.kt` with `currentStep.landmarkTexts.firstOrNull().orEmpty()`.
- Removed the now-unused `guidance_step_pane_title` string resource.

### Verification results

- Static string-resource check passed: every `R.string.*` reference in `main/` and `test/` exists in `strings.xml`.
- Gradle unit tests could not be executed because the Android SDK is still unavailable (`ANDROID_HOME` not set, no SDK found in standard Windows locations).
- No compilation was performed due to the missing SDK.

### Remaining runtime checks

- Confirm the N5 dialog opens on System Back, focus lands on a dialog control, and Confirm/Cancel behave correctly with TalkBack.
- Confirm the missing-arrival-cue explanation is read once and does not interrupt the step announcement.

## Next steps

1. Provision the Android SDK and set `ANDROID_HOME` / `local.properties` so Gradle can configure the project.
2. Re-run `./gradlew testDebugUnitTest` and fix any test failures.
3. Run `./gradlew :app:lintDebug` to catch any accessibility or correctness warnings introduced by the new composables.
4. Deploy to a device with TalkBack enabled and verify the items in "Remaining unverified runtime behavior."
5. Update this report with the actual test/lint/device results.

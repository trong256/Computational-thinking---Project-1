# VoiceNavigator — Comprehensive Product UI/UX & Accessibility Audit

**Audit date:** 2026-11-26  
**Audit mode:** Read-only source, state, resource, test, and documentation review. This report is the sole intended addition.  
**Target:** `D:\Trong\2. My project\android-ui-ux`  
**Runtime evidence:** None; see §15.

## Evidence labels

- **Verified — source:** directly established by the current working-tree code, resources, build configuration, or tests.
- **Observed visually:** directly observed in a rendered application. None of the findings below use this label.
- **Inferred:** a likely user consequence of verified source behavior, not confirmed at runtime.
- **Unverified:** could not be established with the available device/emulator/runtime.

## 1. Executive summary

VoiceNavigator has a coherent native Compose flow: choose an origin by voice or list, choose a destination, review route readiness, step through instructions, and finish. The code contains meaningful accessibility work—named controls, explicit voice states, polite live regions for recognition, manual location selection, route-readiness gating, and no application-owned TTS. The Python routing boundary is also preserved.

The project is **not yet verifiably usable by blind users**. The most important guidance content is removed from the normal semantics tree and is conveyed only through a changing pane title. Existing tests check that the pane-title property changes; they do not test that TalkBack announces the new instruction. There are also incomplete recovery paths, a keyboard-only gap during guidance, and picker focus/state concerns.

The active UI also conflicts with the in-tree product definition of a stationary, pre-trip route rehearsal: completion currently says the user has reached the destination, and the active flow does not show the data-provenance/safety caveat present in resources. The application must not be presented as live-position or safety-verified campus navigation.

**Verdict:** A promising accessibility-first prototype, but **not ready for an unqualified accessibility claim, a field-use claim, or a demo that implies live navigation**. A controlled classroom demo may be possible after the P1 issues are addressed and the core flow is checked on a real TalkBack device.

| Dimension | Score | Confidence |
|---|---:|---|
| Blind-user accessibility | **4/10** | Low: no physical TalkBack test; a core announcement path is unverified |
| Sighted-user usability | **6/10** | Medium-low: static source review only |
| Visual design quality | **5/10** | Low: no current rendered screens available |
| Interaction consistency | **5/10** | Medium-low: state paths inspected, not run |
| Demo readiness | **4/10** | Low: no app runtime or audio demonstration |
| Technical UI quality | **6/10** | Medium: source and stored test artifacts inspected |
| Overall product experience | **5/10** | Low-medium; not an average of the category scores |

The overall score is not allowed to hide the accessibility and trust risks: strong tokens or a polished visual treatment would not compensate for unverified step announcements or misleading completion language.

## 2. Actual project state and audit scope

### Repository state

- **Repository root:** `D:/Trong/2. My project/android-ui-ux`
- **Branch:** `feature/survey-map-scaling-integration`
- **HEAD:** `a1ee8bfe1f0bc7a4e0d4a93d4b124f98a0e2be35`
- **Working tree at audit start:** dirty. Eleven tracked files were modified, with untracked surveyed/synthetic map files, data-validation files, and documentation. These are treated as existing user work and were not changed.
- No `AGENTS.md` was found in the repository or its checked parent directories.
- `docs/COMPREHENSIVE_UI_UX_ACCESSIBILITY_AUDIT.md` did not exist at audit start.

The current code, including uncommitted changes, is the audit target. The audit did not inspect or copy files from neighboring worktrees.

### Application and source structure

- Android project: `android/`; Gradle settings include a single `:app` module.
- Native UI: Kotlin and Jetpack Compose under `android/app/src/main/java/com/hcmus/campusnav`.
- State: `JourneyState` and `JourneyViewModel`.
- Navigation boundary: Kotlin `NavigationEngine` interface → `PythonNavigationEngine` → `campus_nav_android_bridge.py` → existing Python package under `src/campus_nav`.
- Active UI entry: `MainActivity` → `CampusNavApp`, which routes through six `VoiceNavScreen` values.
- `AccessibilityModeScreen`, `PoiPickerBottomSheet`, and several older `Components.kt` pieces are not called by the active `CampusNavApp`. They are not evidence of a second, currently usable user flow.

### Documentation and snapshot discrepancies

1. The one-line root `README.md`, `android/README.md`, `CampusDataSource.kt` comments, and the Python bridge module docstring describe an earlier synthetic-only foundation. The current uncommitted `CampusNavApplication.kt` instead selects `SurveyedCampusDataSource` by default and also constructs a separate synthetic engine.
2. The in-tree `docs/ui-ux-design-specification-v1.3.1.md` (untracked in the current worktree, dated 2026-11-23) defines the product as **stationary, pre-trip route rehearsal**, not live navigation. It also calls the dynamic pane-title step announcement unverified and records required recovery, focus, provenance, and completion corrections. Those statements were checked against the source; the document itself is not treated as runtime proof or independently confirmed product-owner approval.
3. `docs/talkback-phase-2-independent-review.md` is an older untracked review targeting `feature/android-ui-ux` / `e222eda`, not this branch/commit. Its TalkBack and APK claims are not current verification. It reports 138 tests; stored test XML in this worktree contains 156 test cases.
4. The workspace parent contains an overview image explicitly labeled as a flow/UI mockup with code last updated 2026-11-13. It is outside the repository and is not an app screenshot; it was not used as rendered-screen evidence.

## 3. Architecture and product constraints verified

| Constraint | Current evidence and audit conclusion |
|---|---|
| Native Android, Kotlin, Compose | **Verified.** `android/settings.gradle.kts` includes `:app`; `MainActivity` uses Compose. |
| Existing Python routing integration | **Verified.** The Android adapter serializes Python results; Kotlin does not reimplement routing. No architecture replacement is recommended. |
| TalkBack-native interaction; no competing app TTS | **Verified in source.** No `TextToSpeech` or `announceForAccessibility` call was found. Runtime TalkBack behavior remains unverified. |
| No assumed GPS, BLE, camera, SLAM, IMU, or backend | **Verified.** The manifest requests audio and vibration only; it has no location or Internet permission. No live-position implementation was found. |
| Synthetic data must not be represented as verified campus data | **Partly verified.** `CampusNavApplication` selects the surveyed source by default; the synthetic source is constructed separately and is not selected by `MainActivity`. No user-facing source switch or silent synthetic fallback was found. However, the active route screens show neither provenance nor the existing “not safety verified” caveat. The survey materials referenced from the dataset are outside this repository and were not independently verified. |
| Speech recognition is offline | **Unverified.** The app prefers offline recognition and uses on-device recognition when available, but `EXTRA_PREFER_OFFLINE` is a preference; the selected Android recognition service and its network behavior were not tested. |

Build configuration inspected: AGP 9.2.0, Kotlin 2.2.10, Compose BOM 2026.09.00, Chaquopy 17.2.0, Python 3.13, `compileSdk 37`, `targetSdk 36`, `minSdk 24`, Java 17. The app requests `RECORD_AUDIO` and `VIBRATE`; the manifest declares speech-recognition service package visibility.

## 4. Screen and state inventory

“TalkBack” entries below describe **Compose semantics configured in source**, not verified spoken output.

| Screen / state | User sees | Semantics configured / available action | Recovery and audit note |
|---|---|---|---|
| **Origin voice — idle/loading** | “Bạn đang ở đâu?”, voice hint, microphone, list fallback; a loading/error message is shown from engine state. | Question is both pane title and heading; status node is a polite live region. Mic and list are still rendered while engine data is loading or unavailable. | No active retry action. If POIs are absent, the list opens an empty picker. |
| **Origin/destination voice — listening** | “Đang lắng nghe…” and a pulsing microphone. | Mic name changes to a listening/cancel label; tapping while listening cancels. | Voice failure can be retried or bypassed with the list if data is available. |
| **Voice — processing** | “Đang xử lý giọng nói…”; microphone remains visually present. | Status is a polite live region. Mic remains an enabled button, but its handler returns without action while processing. | No explicit cancel, disabled/busy state, or app timeout. Manual list remains available. |
| **Voice — recognized** | Matched POI name and zone, plus “Dùng điểm này.” | Recognition result is announced by the status live region; the card is removed from semantics; confirmation is a separate named button. | User can confirm or retry voice. Raw speech transcript is not displayed. |
| **Voice — empty, unrecognized, ambiguous, conflict, permission, unavailable, network/service error** | Specific Vietnamese status copy; list fallback remains visible. | Status is a polite live region; mic content description distinguishes listening, but not every busy/error state. | Permission and recognition failures have a list alternative when POIs exist. Campus-data failure has no retry in the active flow. |
| **Destination voice** | Same voice interaction with a destination prompt; origin is retained in state but not repeated. | Same semantics as origin; system Back returns to origin through `BackHandler`. | No in-app visible Back control. |
| **Location list — picker** | Search field and POIs grouped by zone; other endpoint is disabled. | Rows use radio-button role and a composed content description. Search has a placeholder but no persistent label in this screen. | No-results text is also used when the POI set is empty; these causes are not distinguished and there is no retry. |
| **Location list — confirmation** | Selected-place card, “Dùng điểm này,” and “Chọn lại địa điểm.” | Card is removed from semantics; confirmation action includes the selected place. Pane title changes. | System Back returns to the list. No explicit focus request/restoration was found. |
| **Route confirmation — IDLE / LOADING / READY** | Origin and destination, explanatory copy, readiness status/spinner, Start and Choose again. | Endpoint summary is one accessible group; status is polite; Start is disabled until READY. | Route is calculated automatically after valid endpoints. Route context is composed after the actions in the semantics tree. |
| **Route confirmation — FAILED / EMPTY / INVALID** | Error/status copy; Start stays disabled; Choose again remains available. | Error status is assertive; route summary remains separate. | Normal “no route” results can recover by choosing a new destination. A Python exception changes `engineStatus` and can make that recovery path stop working (VN-02). |
| **Step guidance — valid steps** | Destination, step count/progress, direction symbol, large instruction, optional distance, landmark, navigation hint. | Controls appear when an accessibility service or touch exploration is detected; otherwise the app relies on left/right swipe. Step instruction/progress/landmark are cleared from the traversal tree; the pane title carries the changing summary. | Physical TalkBack announcement behavior is unverified. External keyboard alone does not enable the controls. |
| **Step guidance — empty/invalid steps** | “Không thể bắt đầu hướng dẫn,” explanation, Back to route confirmation. | Pane title and assertive live region are set. | A way back exists; this branch is not used as proof of valid guidance. |
| **Step guidance — reset dialog** | Confirmation and cancel actions. | Compose `AlertDialog`; reset is also exposed as a custom action on the forward control. | Dialog focus/return focus was not tested on TalkBack. |
| **Journey complete** | Completion seal, destination, summary, Finish and Start another. | Pane title and heading exist; actions are composed before the explanatory content. | Both actions reset to origin. System Back immediately resets without a confirmation dialog. Copy currently states physical arrival. |
| **Rotation/process recreation** | No explicit restoration UI. | `CampusNavApp` screen and picker state use plain `remember`; ViewModel state survives configuration changes but screen selection does not. | Rotation can return the UI to origin while route state remains. Process recreation is not persisted. |

## 5. Overall product experience

The happy path has a useful beginning, middle, and end, and each step has one main decision. The voice flow does not force speech: list selection remains available, a recognized location is shown before confirmation, and route guidance is gated on a usable route. The route summary intentionally avoids pretending to be a map; that restraint is appropriate to the stated scope.

The flow becomes less coherent at failure and completion:

- Campus-data loading failure does not offer the existing `loadCampus()` retry in the active voice-first flow.
- A route exception can change engine availability even though usable POIs remain, preventing the advertised “choose again” recovery.
- Route confirmation and completion put actions earlier than the information users are supposed to review.
- Completion language says “Bạn đã đến đích” even though the in-tree product definition says the app is a stationary rehearsal and has no live location.
- The active flow does not expose the selected dataset or the available “not safety verified” warning.

The existing six-screen architecture is not the problem. The highest-value work is to make the current states truthful, recoverable, and testable—not to redesign the navigation model.

## 6. Visual design and visual communication

**First impression, source-only:** a dark, voice-first location picker. The central microphone and bottom list alternative establish the immediate action. The first screen does not identify the app in its content and repeats the same question in the top header and center hero. A first-time observer can infer “speak a place,” but may not infer “campus route rehearsal” or the limits of the route data within a few seconds.

**What works**

- Screen tasks are distinct: voice input, manual POI selection, route review, one-step guidance, completion.
- The central mic, large direction symbol, route endpoint grouping, and persistent list alternative all have functional purpose.
- Main text uses high-contrast dark-theme tokens. Computed token ratios: `Text #F3F7FF` on `Background #071120` = **17.62:1**; `Muted #AEC1D6` on `Surface #112438` = **8.55:1**; `Accent #76DDF0` on `Surface #112438` = **10.03:1**; `OnAccent #062737` on `Accent #76DDF0` = **9.88:1**.
- Tap targets are generally generous in source: 112dp microphone, 60dp standard buttons, 72dp POI rows, and 48dp icon buttons.
- The active Compose UI uses vector icons, not emoji. Cards and rounded surfaces appear to group real content/actions rather than decorate every section. No active-screen gradient was found; the mic halo is tied to listening.

**What weakens communication**

- The same cyan accent is used for voice activity, selection, route readiness, progress, and success. This is not color-only communication, but it gives cyan several competing meanings and conflicts with the in-tree visual spec’s voice-active-only rule.
- Secondary button/search boundaries use `BorderDivider #354C65`: **1.78:1** against `Surface #112438` and **2.14:1** against `Background #071120`; the surface itself is only **1.20:1** against the background. These boundaries do not reach the 3:1 non-text contrast target when they are the visible control boundary.
- Several important labels have single-line ellipsis, including standard buttons and route endpoint names. The guidance controls are half-width, making long Vietnamese action labels especially vulnerable.
- Current active screens use a fixed dark `VoiceNavigatorPalette`, while `VoiceNavigatorTheme` selects light/dark Material color schemes. The active palette does not change with that selection. System-bar appearance may therefore conflict with the dark content when the device is in light mode; this is a source-level risk, not a runtime observation.
- There are uppercase micro-labels and repeated title treatment, but the card/radius pattern is not excessive enough to call a generic-card redesign issue. The dark navy/cyan palette is category-familiar; that alone is not a defect. The more important identity issue is missing product/purpose context and overloaded color roles.

No rendered application screen was available, so spacing, actual text wrapping, contrast in the rendered window, and balance are **not** scored as visually observed.

Contrast thresholds in this report are design checks referenced to WCAG 2.2 Success Criteria 1.4.3 and 1.4.11; this is not a formal WCAG conformance claim for the native Android application. Compose semantics, testing, and scalable-content checks use the corresponding Android developer guidance.

## 7. Blind-user accessibility evaluation

**Strengths in source**

- No app-owned TTS was found. TalkBack remains the intended audio channel.
- Voice input has a manually selectable alternative; speech matching distinguishes empty, unmatched, ambiguous, and conflicting endpoint results.
- The voice status is a stable polite live region; the recognition card is excluded from semantics to avoid a duplicate; the confirm action includes the matched POI.
- Route readiness gates Start; empty/invalid route guidance has a defensive unavailable screen.
- Controls, status, and POIs generally have accessible names/roles, and touch targets are mostly at least 48dp.

**High-risk gaps**

- Valid step guidance is the core task and its instruction is not a traversal stop. It is communicated only through a changing `paneTitle`, which has not been verified with TalkBack. If that update is not announced reliably, the next instruction is unavailable to a blind user.
- Route confirmation and completion put actionable controls ahead of the content the user is supposed to review.
- Picker selection encodes “Đã chọn” in a name, but does not set an explicit selected semantic state; focus movement after entering/leaving confirmation is not explicitly requested.
- With no accessibility service enabled, a keyboard-only user sees no Previous/Next controls; guidance relies on touch swipe.
- Processing still presents an enabled mic whose tap is a no-op.
- Engine failures do not have a complete recovery path.

**Conclusion:** the source shows substantial accessibility intent, but the key step-by-step experience cannot be called TalkBack-usable until its announcements, focus changes, and controls are verified on a running device.

## 8. Sighted-user usability evaluation

At default phone size, the broad action sequence is inferable: speak or select a location, confirm it, review endpoints, start the instructions, then finish. The recognized POI is visually shown before confirmation, and listening/processing/error status is also text—not color alone.

Sighted observers still lack three important pieces of context: the app’s identity/purpose on the first screen, an explicit indication that this is a rehearsal rather than live positioning, and visible data provenance/safety status. The route confirmation page identifies endpoints and readiness but does not identify the dataset. The completion page then contradicts the stationary-rehearsal scope with physical-arrival copy.

During guidance, the visible hint explains swipe navigation when controls are hidden, which partially supports a demo without presenter narration. It does not solve keyboard-only use or prove that the touch gesture is reliable across densities. Actual label truncation at common widths remains unverified, but the source explicitly forces one-line truncation.

## 9. Demo readiness

**Positive:** the app starts directly on an interactive screen; there is no second logo-only in-app splash. Voice recognition failures normally retain a list fallback. Route readiness gives the presenter a visible loading/ready/error state.

**Not demo-ready without conditions:**

- A Python/data initialization error cannot be recovered through the active UI.
- A route exception can strand the user after “choose again.”
- Dataset provenance and safety limitation are not shown in the active journey.
- The final screen can tell the audience the user has physically arrived even though there is no live positioning.
- No actual TalkBack audio, permission flow, or rendered screen was tested on this machine.

For a classroom demo, describe the current product as **pre-trip route rehearsal over the selected campus dataset**, not live navigation or safety-verified walking guidance. Do not claim TalkBack step announcements work until they pass on-device tests.

## 10. Technical implementation quality

**Good foundations:** `JourneyState` derives route readiness and rejects stale/empty routes; `JourneyViewModel` uses request IDs and cancellation to prevent stale route results; the Python adapter preserves the routing boundary; Compose tests cover voice matching, route gating, selection descriptions, and several semantic properties. The main flow is state-driven and does not introduce GPS or a competing TTS layer.

**Implementation risks:** `VoiceLocationInputScreen` owns Android speech-recognizer lifecycle, permission handling, matching, screen state, and substantial layout in one composable. `StepGuidanceScreen` owns service detection, gestures, haptics, dialog state, and semantics. This is not evidence that the architecture must be replaced, but it increases the cost of testing these edge cases. UI-local flow state is not saveable. Hardcoded Vietnamese strings remain alongside string resources. A set of legacy composables is not routed by the active app, which makes it easy to mistake their data/safety behavior for current behavior.

The Compose/Robolectric tests inspect semantics trees and callbacks; they are not a substitute for TalkBack, keyboard, audio, or window-size testing.

## 11. Responsive and readability findings

**Static inspection only; none of these configurations was run.**

- Text generally uses `sp`, and `LocationPickerScreen` uses a `LazyColumn`, which are good foundations.
- `VoiceNavButton` sets `maxLines = 1` with ellipsis. `RouteEndpointRow` and `VoiceNavHeader` also use single-line ellipsis. This is incompatible with long Vietnamese labels and 200% font scaling unless the strings happen to fit.
- `VoiceLocationInputScreen` uses a non-scrollable full-height `Column`; completion content is centered above fixed bottom actions; route confirmation positions content and buttons in a fixed-height box. Their behavior at 320dp, large font, and landscape is not established.
- Active screens use full-width layouts with 24dp margins but no maximum content width for medium/expanded windows.
- The manual picker keeps the search field above a weighted list, but keyboard/IME behavior and the focused field’s visibility were not tested.

**Not tested:** 320/360/393dp, larger widths, font scale 1.0/1.3/1.5/2.0, long POI names, multi-line buttons, landscape, keyboard open, gesture/three-button navigation, or tablet/multi-window layouts.

## 12. Evidence-based issue register

Severity mapping: **Critical = P0**, **High = P1**, **Medium = P2**, **Low = P3**. “Verified” below refers to source/test evidence; it does not imply device behavior was run.

### VN-01 — High / P1: Step guidance relies on an unverified pane-title announcement

- **Classification:** Verified source; TalkBack announcement behavior unverified.
- **Where/evidence:** `StepGuidanceScreen.kt:144–173, 266–272, 365–419` builds a step summary into `paneTitle`, then clears the visible instruction, progress, distance, and landmark semantics. No polite live region exists in valid guidance. `VoiceNavigationFlowTest.kt:297–322` explicitly requires pane-title-only announcement; `StepGuidanceAccessibilityTest.kt:481–523` checks that the property changes, not that TalkBack speaks it.
- **Audience/impact:** Blind users; potentially blocks following every step.
- **Why it matters:** The core instruction has no normal traversal fallback if a pane-title change is not announced.
- **Direction:** Use a stable, polite live-region node for the current step summary with a static destination pane title, or keep the current pane-title mechanism only after reliable physical-device proof. Never announce the same step through both.
- **Verify:** On physical TalkBack devices, test initial entry, Next, Previous, final step, and repeat. Confirm full progress/instruction/landmark/final notice is spoken exactly once and remains discoverable by traversal.

### VN-02 — High / P1: Engine failures can leave the active flow without recovery

- **Classification:** Verified source path; failure recovery not runtime-tested.
- **Where/evidence:** `CampusNavApp.kt:47–50, 70–109` passes engine state to voice input but no retry callback. `VoiceLocationInputScreen.kt:122–140, 432–441` displays an engine message but always shows the list action and has no retry. `JourneyViewModel.kt:42–89` has `loadCampus()`, but the active flow does not call it. Additionally, `JourneyViewModel.kt:181–197` sets `engineStatus` to ERROR/UNAVAILABLE on a route exception; `restartRouteSelection()` at `266–279` clears the route error but does not restore engine status. `JourneyState.kt:67–71, 127–130` requires READY before a new route can calculate.
- **Audience/impact:** Both; a data-load error blocks the primary task, and a route exception can make “choose again” lead to a route that never recalculates.
- **Why it matters:** A visible recovery action is either absent or ineffective. This is distinct from an ordinary `route.ok == false` response, which does not take the exception branch.
- **Direction:** Keep campus-data retry and route retry semantics separate. Wire the existing `loadCampus()` path to a user-initiated retry when campus data is unavailable; keep route exceptions in route-failure recovery so selecting a new destination can calculate again. Show the list only when usable POIs exist.
- **Verify:** Fake-engine tests for initial load failure/retry and route exception with non-empty POIs; then confirm a new destination reaches READY without restarting the app.

### VN-03 — High / P1: Completion claims physical arrival and is not gated by an arrival cue

- **Classification:** Verified source/document mismatch; non-arrival route reachability depends on returned route data.
- **Where/evidence:** `StepGuidanceScreen.kt:186–193` calls completion whenever the index is the last index; `CampusNavApp.kt:175–177` enters completion without checking `JourneyState.isJourneyCompleted`. That state property at `JourneyState.kt:76–82` requires the last step to be an arrival cue. `JourneyCompleteScreen.kt:53–60, 132–168` and `strings.xml:63, 126` use “Bạn đã đến đích.” In-tree product definition `docs/ui-ux-design-specification-v1.3.1.md:187–199, 1340–1357` says the app is a stationary rehearsal and explicitly prohibits that arrival claim.
- **Audience/impact:** Both, especially blind users relying on instructions; the interface can imply actual arrival despite having no location tracking.
- **Why it matters:** The state model, screen transition, and product language do not agree about what “complete” means.
- **Direction:** Use the approved rehearsal-completion wording already specified in the in-tree spec; gate completion on the existing completion/arrival-cue condition. Do not add GPS or live-tracking features.
- **Verify:** A route ending without an arrival cue must not enter completion; a valid arrival-cue route must; visible and TalkBack copy must describe completion of the rehearsal, not physical arrival.

### VN-04 — High / P1: Active route flow hides provenance and safety limitations

- **Classification:** Verified UI omission; actual survey authenticity not independently verified.
- **Where/evidence:** `CampusNavApplication.kt:27–43` selects `SurveyedCampusDataSource` as the active source and constructs a separate synthetic engine. `JourneyState` carries label/provenance (`JourneyState.kt:32–38`), but the active `CampusNavApp`/`RouteConfirmationScreen`/`StepGuidanceScreen` do not render them. The safety/provenance strings exist in `strings.xml:5–8`; `ProvenanceBanner` is not called by the active flow. The in-tree UI spec requires provenance and a safety note before guidance (`docs/ui-ux-design-specification-v1.3.1.md:1166–1174, 1218`).
- **Audience/impact:** Both; users and observers cannot tell which dataset produced instructions or whether it is safety-verified.
- **Why it matters:** “Surveyed” is not the same as safety-verified, and a source label hidden in state does not prevent a user from over-trusting a route.
- **Direction:** Surface the existing provenance and safety caveat in the active route-review flow, with distinct neutral/caution treatment and accessible text. Keep provenance separate from operational errors. Do not imply the current data was independently verified by this audit.
- **Verify:** Test the default surveyed source and any controlled synthetic fixture; confirm visible and TalkBack labels distinguish provenance from safety status before Start.

### VN-05 — High / P1: Guidance has no keyboard-only step control path

- **Classification:** Verified source; hardware-keyboard behavior not run.
- **Where/evidence:** `StepGuidanceScreen.kt:105–116` detects touch exploration and enabled accessibility services, but not an external keyboard. Bottom controls are composed only when `isAccessibilityActive` (`427–470`); otherwise the screen attaches swipe handling (`230–263`). No key-event handling was found.
- **Audience/impact:** Users navigating with an external keyboard while no accessibility service is enabled; they cannot advance or go back through steps using the keyboard.
- **Why it matters:** The only action path in that mode is a touch gesture, which keyboard-only users cannot perform.
- **Direction:** Preserve the intended TalkBack-off swipe behavior, but provide and expose step controls for an active external keyboard; disable the app swipe when keyboard controls are used.
- **Verify:** With TalkBack off, operate the full guidance flow using an external keyboard; separately test Switch Access and TalkBack to ensure controls and hints match each mode.

### VN-06 — Medium / P2: Route and completion actions precede the content users should review

- **Classification:** Verified Compose/test order; spoken sequence unverified.
- **Where/evidence:** `RouteConfirmationScreen.kt:113–160` composes Start/Choose again before the route summary; `RouteConfirmationAccessibilityTest.kt:86–104` asserts Start is the first action. `JourneyCompleteScreen.kt:63–83` composes Finish/Start another before heading and summary; `StepGuidanceAccessibilityTest.kt:401–422` asserts the actions come first.
- **Audience/impact:** Blind users reviewing the route or completion state.
- **Why it matters:** A user can encounter the action before traversing origin/destination or the completion summary. A pane title may provide context on entry, but that behavior was not verified.
- **Direction:** Put the semantic reading order in context-first sequence—heading, route/completion summary, then actions—while keeping buttons visually anchored at the bottom.
- **Verify:** Inspect Compose traversal order and confirm with TalkBack that endpoints/summary are available before Start/Finish.

### VN-07 — Medium / P2: Location-picker semantics and focus transitions are incomplete

- **Classification:** Verified source; TalkBack focus result unverified.
- **Where/evidence:** `LocationPickerScreen.kt:138–185` uses a placeholder without the available persistent `search_poi_label`. POI rows at `230–275` set `Role.RadioButton` and append “Đã chọn” to the content description, but do not set an explicit selected semantic state. Picker-to-confirmation changes state at `125–135` without a focus request or restoration. `LocationPickerAccessibilityTest.kt:85–109, 147–183` checks names/actions, not selected-state semantics or focus.
- **Audience/impact:** Blind and Switch Access users searching, identifying the selected row, or returning from confirmation.
- **Why it matters:** A state encoded only in a name is less reliable than a control role plus selected state; a placeholder disappears after typing, and removal of the focused row may leave focus uncertain.
- **Direction:** Add a persistent search label, expose radio selected state, and define focus movement to confirmation and back to the selected row/search field.
- **Verify:** Assert `SemanticsProperties.Selected`, label/value/clear action, then test real TalkBack focus after select, confirm, Back, and “Chọn lại địa điểm.”

### VN-08 — Medium / P2: The microphone remains an enabled no-op during processing

- **Classification:** Verified source; slow-service behavior not runtime-tested.
- **Where/evidence:** `VoiceLocationInputScreen.kt:277–284` returns from `handleMicClick()` in PROCESSING. `VoiceComponents.kt:135–198` keeps the mic `Surface` clickable and changes its description only when listening; it receives no processing/busy state.
- **Audience/impact:** Both; blind users may hear a generic mic button and activate it without feedback, while sighted users see a control that appears actionable.
- **Why it matters:** Status text says processing, but the control does not announce busy/disabled state and cannot cancel at this stage.
- **Direction:** Represent processing explicitly (busy/disabled semantics and visible progress) and decide whether cancellation is supported. Keep the manual list available; do not introduce app TTS.
- **Verify:** Simulate a delayed recognizer, double activation, and a service that does not return promptly; verify no misleading action and a usable alternative.

### VN-09 — Medium / P2: Rotation can desynchronize the visible screen from journey state

- **Classification:** Verified source; runtime rotation not tested.
- **Where/evidence:** `CampusNavApp.kt:41–42` stores `currentScreen` and `listPickerTarget` with plain `remember`. `LocationPickerScreen.kt:75–77` does the same for query, selection, and confirmation. The ViewModel survives configuration changes, so route/step state can remain while the UI returns to ORIGIN_VOICE.
- **Audience/impact:** Both; especially disruptive for a user partway through a route or list selection.
- **Why it matters:** The screen can no longer describe the state that the ViewModel retained, and the user may repeat earlier steps or lose their place.
- **Direction:** Save UI-local screen/target/search/selected IDs across configuration changes using saved instance state; keep route objects in the existing ViewModel and do not add a persistence layer.
- **Verify:** Rotate on destination, picker, confirmation, route review, guidance, and completion. Confirm screen and step remain coherent; separately test process recreation as best-effort.

### VN-10 — Medium / P2: Essential labels can truncate; large-text reflow is not established

- **Classification:** Verified layout constraints; actual clipping unverified.
- **Where/evidence:** `VoiceComponents.kt:113–122` forces one-line button labels with ellipsis; `VoiceComponents.kt:243–244` truncates header titles; `RouteConfirmationScreen.kt:289–298` truncates endpoint names. `VoiceLocationInputScreen.kt:317–325` has no scroll container; `JourneyCompleteScreen.kt:105–113` centers content above fixed actions.
- **Audience/impact:** Sighted users with low vision, users with large text, and observers on narrow phones.
- **Why it matters:** A clipped “Hoàn tất”/“Bước tiếp theo” or destination name weakens the action/context even when TalkBack has a longer description.
- **Direction:** Let essential labels wrap; allow content to scroll at large text/landscape; cap the content column on wider windows rather than stretching it.
- **Verify:** 320/360/393dp, 600/840dp, font scales 1.0/1.3/1.5/2.0, longest surveyed POI name, and landscape; confirm no hidden primary action or truncated instruction.

### VN-11 — Medium / P2: Active theme is fixed dark and secondary boundaries are low contrast

- **Classification:** Verified token/theme source; system-bar appearance unverified.
- **Where/evidence:** `Theme.kt:232–249` defines a fixed dark `VoiceNavigatorPalette`; `VoiceNavigatorTheme` selects light/dark `MaterialTheme.colorScheme` at `281–303`, but active screens use `MaterialTheme.voicePalette`. `values/themes.xml:3–8` sets `windowLightStatusBar=true` (dark status-bar icons) while active content remains dark. `VoiceComponents.kt:87–90` uses `BorderDivider` for secondary button borders.
- **Audience/impact:** Sighted users with low vision; possible status-bar legibility issue in light system mode.
- **Why it matters:** Light/dark selection does not change the active screen palette, and the secondary button boundary ratios are 1.78:1 on its surface / 2.14:1 against the canvas, below 3:1 for a meaningful non-text boundary. The canvas/surface contrast is 1.20:1.
- **Direction:** Resolve active colors consistently for the selected appearance, or deliberately keep a fixed dark appearance and match system-bar icons to it. Use a stronger semantic control outline (at least 3:1); dynamic color can remain off if that is the product choice.
- **Verify:** Capture light and dark system modes on device; inspect status/navigation icons and compute text/control contrast from rendered colors.

### VN-12 — Medium / P2: System Back on completion silently resets the journey

- **Classification:** Verified source; Back behavior not device-tested.
- **Where/evidence:** `CampusNavApp.kt:188–192` immediately calls `resetRoute()` on Back from JOURNEY_COMPLETE. The guidance reset action has a confirmation dialog in `StepGuidanceScreen.kt:488–529`; completion does not. The in-tree spec calls for a completion confirmation (`docs/ui-ux-design-specification-v1.3.1.md:860–890`).
- **Audience/impact:** Both; users who press Back expecting to leave or review the completion screen lose the current summary with no cancel path.
- **Why it matters:** Back has a more destructive outcome on completion than on guidance and cannot be undone.
- **Direction:** Align completion Back with the documented confirmation behavior, retaining the current completion state on Cancel.
- **Verify:** Back → dialog; Cancel keeps the completion summary and focus; Confirm resets and returns to origin.

### VN-13 — Low / P3: First-screen identity and in-flow back cues are understated

- **Classification:** Verified source; first-impression impact inferred.
- **Where/evidence:** `VoiceLocationInputScreen.kt:326–351` renders the same question in the top header and center hero. No in-content app name or purpose line is rendered; `CampusNavAppStartupTest.kt:55–73` explicitly asserts that “VoiceNavigator” is absent. Intermediate screens use Android system `BackHandler`s, but no visible app-owned Back button is present.
- **Audience/impact:** Sighted first-time users and demo observers; users may infer “voice input” without identifying the product or knowing how to go back.
- **Why it matters:** The repeated question uses space without adding product context. System Back works, so this is discoverability, not a broken navigation path.
- **Direction:** Use one screen question and a compact identity/purpose cue on the entry screen. Decide whether the intended contract is system-Back-only or a visible named Back action; do not add a new screen or navigation model.
- **Verify:** Five-second first-impression test with people unfamiliar with the app; separately test Android system Back and TalkBack.

### VN-14 — Medium / P2: Guidance swipe threshold is raw pixels on the full screen

- **Classification:** Verified source; accidental-gesture/system-Back interaction inferred.
- **Where/evidence:** `StepGuidanceScreen.kt:230–263` attaches horizontal drag detection to the screen and uses `96f` pixels as the threshold. At 3 px/dp density this is about 32dp; at 1 px/dp it is 96dp.
- **Audience/impact:** Users navigating with touch when TalkBack/other services are off.
- **Why it matters:** The same gesture requires different physical movement by density, and a short incidental horizontal movement may advance or complete the rehearsal. Edge interaction with gesture Back is unverified.
- **Direction:** Use a density-aware threshold and intent check (distance/velocity/angle) while preserving Android system Back and the existing swipe-only baseline if that remains approved.
- **Verify:** Test several densities, slow/short drags, edge-back gesture, and three-button navigation; confirm no accidental step advance/completion.

### VN-15 — Low / P3: Stale comments/docs and inactive UI variants obscure current behavior

- **Classification:** Verified source/document mismatch.
- **Where/evidence:** `CampusDataSource.kt:3–9` and `campus_nav_android_bridge.py:1–9` still say the current source is synthetic-only. `android/README.md:1–6, 157–169` describes surveyed data as future work. The active app now defaults to surveyed data. `AccessibilityModeScreen.kt`, `PoiPickerBottomSheet.kt`, and parts of `Components.kt` are not reached by `CampusNavApp`. User-facing Vietnamese copy is also hardcoded alongside resources in `StepGuidanceScreen.kt:136, 222, 224, 280, 315, 349`, `JourneyCompleteScreen.kt:162`, and `LocationPickerScreen.kt:234–238, 311`.
- **Audience/impact:** Maintainers, reviewers, and presenters; they may audit or demonstrate the wrong data/UI path.
- **Why it matters:** The code and operational documentation make conflicting claims about data provenance and which components are active.
- **Direction:** Once the map branch’s data status is confirmed by its owners, update the relevant source comments/docs, move user-facing copy into resources, and label inactive UI clearly or remove it only after confirming it is no longer needed. Keep this audit as the single current audit report.
- **Verify:** Compare documentation statements with `CampusNavApplication` and the active `CampusNavApp`; search for actual call sites and confirm the default data source before release.

## 13. Severity and priority ranking

| Priority | Count | IDs | Release interpretation |
|---|---:|---|---|
| **P0 / Critical** | **0 confirmed** | — | No universal blocker was verified in source across all successful paths. |
| **P1 / High** | **5** | VN-01–VN-05 | Resolve before claiming blind-user usability or presenting as trustworthy campus navigation. |
| **P2 / Medium** | **8** | VN-06–VN-12, VN-14 | Address in the next usability/accessibility pass; several affect recovery, scaling, and input-method access. |
| **P3 / Low** | **2** | VN-13, VN-15 | Improve demo clarity and reduce source/document confusion. |

The absence of a P0 does not mean “ready”: VN-01 is a high-impact unverified accessibility path, and the P1 items are important release/demo gates.

## 14. Recommended improvement roadmap

Complexity: **S** small, **M** medium, **L** large. “Architecture impact: none” means keep the current Compose/ViewModel/Python boundary.

### P0 — Critical

No P0 was confirmed. Do not begin with a redesign; first close the P1 verification and recovery gaps below.

### P1 — Important accessibility, recovery, and trust

| IDs | Recommendation | User impact | Complexity | Dependencies / architecture | Verification |
|---|---|---|---|---|---|
| VN-01 | Make step instructions reliably available through one announcement owner; verify the pane-title alternative or use a stable live region. | Very high for blind users | M | Physical TalkBack device access; Compose semantics only, no architecture change | Next/Previous/repeat/final tests on at least two Android device families; full instruction exactly once |
| VN-02 | Complete campus-data retry and keep route exceptions recoverable without poisoning engine readiness. | High for all users on failures | M | Existing `JourneyViewModel.loadCampus()` and route state; no architecture change | Fake-engine failure/retry tests and on-device recovery from a bridge exception |
| VN-03 | Align completion gating and wording with rehearsal semantics. | High trust/safety impact | S–M | Existing arrival-cue state and approved copy; no new feature or architecture | Non-arrival route cannot complete; visual/TalkBack copy says rehearsal completed |
| VN-04 | Surface dataset provenance and the “not safety verified” limitation before guidance. | High trust impact | S–M | Confirm data owners’ approved wording; reuse existing state/strings; no architecture change | Surveyed and controlled synthetic data both show truthful accessible labels |
| VN-05 | Provide keyboard-only guidance controls while preserving the approved touch-swipe mode. | High for keyboard-only users | M | Confirm N1 input policy; Compose controls only | Physical keyboard, Switch Access, and TalkBack matrix; no dead-end modality |

### P2 — Interaction, semantics, and visual reliability

| IDs | Recommendation | User impact | Complexity | Dependencies / architecture | Verification |
|---|---|---|---|---|---|
| VN-06 | Put route/completion context before actions in semantic traversal. | Medium-high for blind users | S | Layout/semantics ordering only | Semantics order plus device TalkBack traversal |
| VN-07 | Add persistent search label, selected radio state, and deterministic picker focus/return. | Medium for blind/Switch Access users | M | Existing picker state; no architecture change | Compose semantics assertions and physical TalkBack focus checks |
| VN-08 | Give PROCESSING a truthful busy state and decide whether the user can cancel it. | Medium for voice users | S–M | Recognition-service behavior decision; no architecture change | Delayed/stalled recognizer tests; no enabled no-op or duplicate action |
| VN-09 | Save UI-local route-screen and picker identifiers across rotation. | Medium for interrupted users | S–M | Existing ViewModel; `rememberSaveable`-style UI state only; no database | Rotate through all six screens and picker confirmation |
| VN-10 | Allow essential labels and route names to wrap; make content scroll at large text and cap wide layouts. | Medium for low-vision users | M | Layout only; no architecture change | 320–840dp, 1.0–2.0 font scale, landscape, longest POI |
| VN-11 | Make theme and system bars agree; strengthen meaningful secondary-control boundaries. | Medium for low-vision users | M | Confirm whether dark-only is intentional; no dynamic-color requirement | Device light/dark, status/navigation bars, rendered contrast ≥4.5:1 text / ≥3:1 meaningful boundaries |
| VN-12 | Confirm before completion Back resets the route. | Medium; prevents accidental loss of completion context | S | Existing dialog/state pattern; no architecture change | Cancel preserves completion; Confirm resets and focus returns correctly |
| VN-14 | Replace raw-pixel swipe threshold with density-aware intent and preserve system Back. | Medium for touch navigation | S–M | Gesture tuning only | Multiple densities, short drags, gesture Back, three-button navigation |

### P3 — Demo polish and maintenance clarity

| IDs | Recommendation | User impact | Complexity | Dependencies / architecture | Verification |
|---|---|---|---|---|---|
| VN-13 | Remove the repeated entry question and add a concise in-app purpose/identity cue; decide whether visible Back affordances are part of the current product contract. | Low-medium demo/first-use impact | S | Copy/design approval; no new screen or architecture | Five-second first-time test; verify Android system Back remains correct |
| VN-15 | Reconcile stale data-source documentation/comments and distinguish active from inactive UI code. | Low direct user impact; meaningful maintainer risk | S | Confirm surveyed-data status with project owners | Documentation/source cross-check and active-call-site search |

This roadmap intentionally preserves the current architecture and product scope. It does not recommend GPS, live tracking, application TTS, new screens, new routing logic, or replacing the Python integration.

## 15. Unverified items and testing limitations

- **No device or emulator:** `adb` is not on PATH; `ANDROID_HOME`/`ANDROID_SDK_ROOT` are unset; the standard local Android SDK path was absent. No APK or screenshot was found inside the target repository. The Gradle wrapper and JDK 17 exist, but the SDK required to build/run is unavailable. A build was not attempted.
- **No current runtime test:** the stored `android/app/build/test-results/testDebugUnitTest` XML files are dated 2026-11-13 and contain 156 tests, 0 failures, 0 errors, 0 skipped. This is historical output, not a test run against this audit’s current working tree. The older TalkBack review’s 138-test claim is also historical.
- **No instrumentation suite:** `android/app/src/androidTest` was not present. Existing Compose/Robolectric tests validate semantics properties and callbacks, not actual TalkBack speech, accessibility focus, keyboard focus, hardware speech recognition, or system gesture behavior.
- **No TalkBack verification:** pane-title updates, live-region timing, modal focus, selection focus restoration, enabled/disabled announcements, completion focus, and service detection remain unverified on a running device.
- **No audio/hardware verification:** microphone permission prompts, acoustic overlap between TalkBack and recognition, on-device versus provider recognition, vibration timing, and OEM differences were not tested.
- **No rendered visual evidence:** no in-repository screenshots were found. The workspace-level overview is a mockup, not a capture of the current app. All visual findings are source/token based; contrast ratios above are computed from source colors.
- **No responsive run:** width, font-scale, landscape, keyboard/IME, gesture navigation, three-button navigation, and expanded-window behavior were not executed.
- **No independent survey validation:** the active default is labeled surveyed, but the referenced source materials are outside this repository and were not opened. This audit makes no claim that the survey is real-world accurate or safe.
- **Reduced motion:** the active screens use Compose transitions and a listening pulse. No physical “Remove animations” setting was tested; the framework’s animation-scale behavior and the desired static listening treatment remain to verify.

### Guidance references

- [WCAG 2.2 — Contrast (Minimum), SC 1.4.3](https://www.w3.org/TR/WCAG22/#contrast-minimum)
- [WCAG 2.2 — Non-text Contrast, SC 1.4.11](https://www.w3.org/TR/WCAG22/#non-text-contrast)
- [WCAG 2.2 — Keyboard, SC 2.1.1](https://www.w3.org/TR/WCAG22/#keyboard)
- [Android Developers — Compose accessibility semantics](https://developer.android.com/develop/ui/compose/accessibility/semantics)
- [Android Developers — Compose scalable content](https://developer.android.com/develop/ui/compose/accessibility/scalable-content)
- [Android Developers — Compose accessibility testing](https://developer.android.com/develop/ui/compose/accessibility/testing)

## 16. Final verdict

**VoiceNavigator is a coherent native prototype with a promising voice-first entry and a real manual fallback, but it is not yet demonstrated to be genuinely usable by blind users.** The source-level TalkBack work is substantial; the central guidance announcement, focus transitions, keyboard-only guidance, and recovery behavior are not sufficiently verified or complete.

For sighted users, the main path is broadly understandable at a glance, but product identity, provenance/safety context, truncation at large text, and physical-arrival wording reduce trust and demo clarity. The app is internally a **stationary route-rehearsal experience**, not a live navigation system. It should not be presented as safe for independent real-world walking.

**Overall decision: Needs changes and physical-device verification before an accessibility or field-readiness claim.** The smallest highest-value next step is to close VN-01 through VN-05, then validate the entire flow on TalkBack and a sighted first-time observer. No source, UI, resource, asset, configuration, dependency, or existing documentation file was modified during this audit.

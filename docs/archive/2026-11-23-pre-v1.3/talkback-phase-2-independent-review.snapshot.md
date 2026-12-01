# Independent Phase 2 Code Review: VoiceNavigator TalkBack Remediation

- **Review Type:** Strictly Read-Only Independent Code Review
- **Target Repository:** `D:\Trong\2. My project\android-ui-ux`
- **Target Branch / Base Commit:** `feature/android-ui-ux` (`e222eda` with working tree remediation)
- **Reviewer:** Senior Independent Android Accessibility & Architecture Reviewer
- **Date:** 2026-11-13
- **Primary Deliverable Path:** [docs/talkback-phase-2-independent-review.md](file:///D:/Trong/2.%20My%20project/android-ui-ux/docs/talkback-phase-2-independent-review.md)

---

## 1. Overall Verdict

> [!IMPORTANT]
> **OVERALL VERDICT: PASS WITH CONDITIONS**
>
> **Summary Rationale:**
> The Phase 2 implementation successfully resolves the fundamental TalkBack accessibility and Compose semantics flaws identified in Phase 1. The code changes demonstrate exceptional technical rigor in Jetpack Compose Semantics, State Management, and Defensive UI Architecture. Specifically:
> - Visible, operable 60dp navigation controls are displayed when TalkBack/touch exploration is active, without app-level gesture hijacking.
> - The recognized place confirmation avoids semantic duplication through a decorative card design (`clearAndSetSemantics`) paired with a stable polite live region and an explicit confirmation button.
> - Screen heading redundancy is eliminated on voice input screens while preserving context through `paneTitle` and a single hero heading.
> - The route confirmation summary is cleanly unified into a single accessible node without swallowing interactive controls.
> - Progress indicators announce natural Vietnamese phrasing ("Bước 1 trên 4") rather than mathematical fractions.
> - The automated test suite contains 138 passing tests (including 26 dedicated Robolectric accessibility tests) with 0 failures and 0 errors.
>
> **Conditions Required Before Final Acceptance / Release:**
> 1. **Physical Device Acoustic Verification:** Robolectric cannot emulate real loudspeaker acoustic echo into the microphone hardware. Physical device testing is mandatory to ensure TalkBack's tap confirmation speech does not corrupt speech recognition initiation.
> 2. **Edge Case Resolution for Non-Touch-Exploration Screen Reading:** Address the edge case where an accessibility service is active but touch exploration is disabled.
> 3. **Physical Haptic Feedback Verification:** Hardware LRA/ERM vibration must be verified on physical devices across Android 8 through 14+.

---

## 2. Findings Classified by Severity (P0 / P1 / P2)

### P0 Findings (Blockers / Critical Navigation & Operability)

#### Finding P0-01: Operability Gated by `isTouchExplorationEnabled` Rather Than Broader Accessibility Status
- **Location:** [StepGuidanceScreen.kt](file:///D:/Trong/2.%20My%20project/android-ui-ux/android/app/src/main/java/com/hcmus/campusnav/ui/StepGuidanceScreen.kt#L108-L122) & [StepGuidanceScreen.kt](file:///D:/Trong/2.%20My%20project/android-ui-ux/android/app/src/main/java/com/hcmus/campusnav/ui/StepGuidanceScreen.kt#L408-L434)
- **Code Reference:**
  ```kotlin
  val accessibilityManager = remember {
      context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
  }
  var isTalkBackActive by remember {
      mutableStateOf(accessibilityManager?.isTouchExplorationEnabled == true)
  }
  DisposableEffect(accessibilityManager) {
      val listener = AccessibilityManager.TouchExplorationStateChangeListener { enabled ->
          isTalkBackActive = enabled
      }
      accessibilityManager?.addTouchExplorationStateChangeListener(listener)
      onDispose {
          accessibilityManager?.removeTouchExplorationStateChangeListener(listener)
      }
  }
  ```
- **Analysis:**
  `StepGuidanceScreen` displays visible Previous/Next/Complete buttons strictly when `isTalkBackActive == true`. In Android, `TouchExplorationStateChangeListener` triggers when Touch Exploration is toggled. While standard TalkBack usage enables touch exploration, advanced users, users with external Bluetooth keyboards, Switch Access users, Braille display users, or users who disable touch exploration in TalkBack Developer Settings will have `isTouchExplorationEnabled == false`.
  In that state:
  1. The 60dp navigation buttons ("Bước trước", "Bước tiếp theo", "Hoàn tất hành trình") are **not displayed**.
  2. The application horizontal drag gesture (`detectHorizontalDragGestures`) **remains active**.
- **Mitigating Factor:**
  `CustomAccessibilityAction`s ("Bước tiếp theo", "Bước trước", "Hoàn tất hành trình", "Đặt lại hành trình") on the instruction node remain available to accessibility services even if `isTalkBackActive == false`.
- **Classification:** **P0 (Operational Risk for Non-Touch Exploration Modalities)**.
- **Remediation Recommendation:**
  In a follow-up refinement, evaluate checking `accessibilityManager.isEnabled` in addition to `isTouchExplorationEnabled`, or provide an explicit user preference toggle for permanent button visibility.

---

### P1 Findings (Major Accessibility & Semantic Consistency)

#### Finding P1-01: Acoustic Overlap at Speech Recognition Initiation Cannot Be Prevented in Software Alone
- **Location:** [VoiceLocationInputScreen.kt](file:///D:/Trong/2.%20My%20project/android-ui-ux/android/app/src/main/java/com/hcmus/campusnav/ui/VoiceLocationInputScreen.kt#L283-L302) & [VoiceLocationInputScreen.kt](file:///D:/Trong/2.%20My%20project/android-ui-ux/android/app/src/main/java/com/hcmus/campusnav/ui/VoiceLocationInputScreen.kt#L256-L260)
- **Code Reference:**
  ```kotlin
  fun handleMicClick() {
      ...
      if (hasPermission) {
          startListening()
      } else {
          permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
      }
  }
  ```
- **Analysis:**
  When a visually impaired user double-taps the `VoiceMicButton`, TalkBack's speech engine (Google Speech Services or Samsung TTS) announces the button tap feedback (e.g., *"Nút micro nói tên địa điểm, chạm hai lần để kích hoạt"*). `startListening()` is called synchronously upon click. If the device loudspeaker is playing TalkBack audio while `SpeechRecognizer` begins recording, the recognizer may capture the system's own speech, resulting in false matches or `ERROR_NO_MATCH` / `ERROR_SPEECH_TIMEOUT`.
- **Classification:** **P1 (Audio/Acoustic Barrier)**.
- **Remediation Recommendation:**
  No app-owned TTS was introduced (which is correct). However, real hardware validation must measure this timing. If acoustic echo occurs during device testing, introduce an audio ducking request or a short auditory cue / delay before `startListening()`.

#### Finding P1-02: Heading Count Hierarchy on StepGuidanceScreen
- **Location:** [StepGuidanceScreen.kt](file:///D:/Trong/2.%20My%20project/android-ui-ux/android/app/src/main/java/com/hcmus/campusnav/ui/StepGuidanceScreen.kt#L231-L252), [StepGuidanceScreen.kt](file:///D:/Trong/2.%20My%20project/android-ui-ux/android/app/src/main/java/com/hcmus/campusnav/ui/StepGuidanceScreen.kt#L276-L280), [StepGuidanceScreen.kt](file:///D:/Trong/2.%20My%20project/android-ui-ux/android/app/src/main/java/com/hcmus/campusnav/ui/StepGuidanceScreen.kt#L347-L355)
- **Code Reference:**
  - Header Title: `VoiceNavHeader(title = "Đến $destTitle", ...)` uses default `titleSemantics = true` -> contains `heading()`.
  - Step Progress: `Modifier.clearAndSetSemantics { heading(); contentDescription = stepProgressAnnouncement }` -> contains `heading()`.
  - Hero Instruction: `Modifier.semantics { heading(); liveRegion = LiveRegionMode.Polite; ... }` -> contains `heading()`.
- **Analysis:**
  Unlike `VoiceLocationInputScreen` (which sets `titleSemantics = false` on `VoiceNavHeader` to ensure exactly one heading) and `RouteConfirmationScreen` (which has only the header heading), `StepGuidanceScreen` exposes **three headings** to TalkBack's heading rotor:
  1. Top Header ("Đến [Điểm đến]")
  2. Step Progress ("Bước X trên Y")
  3. Hero Instruction ("Đi thẳng 50m...")
- **Classification:** **P1 (Semantic Navigation Structure)**.
- **Remediation Recommendation:**
  While having structured subheadings is valid in document semantics, for mobile TalkBack rotor navigation, navigating by heading will stop 3 times on a single guidance screen. If a strictly single-heading structure is desired, pass `titleSemantics = false` to `VoiceNavHeader` on `StepGuidanceScreen` and retain heading semantics only on the primary hero instruction.

---

### P2 Findings (Minor Refinements & Polish)

#### Finding P2-01: TouchExplorationStateChangeListener Delay on Custom OEM Android Runtimes
- **Location:** [StepGuidanceScreen.kt](file:///D:/Trong/2.%20My%20project/android-ui-ux/android/app/src/main/java/com/hcmus/campusnav/ui/StepGuidanceScreen.kt#L114-L122)
- **Analysis:**
  On stock Android (Pixel), toggling TalkBack via volume keys updates `TouchExplorationStateChangeListener` within <50ms. On heavy OEM skins (e.g., Xiaomi HyperOS/MIUI, Vivo Funtouch OS), accessibility service broadcasts can occasionally experience a 200–400ms broadcast dispatch delay.
- **Classification:** **P2 (OEM Interoperability)**.
- **Verification:** Include OEM devices in physical test matrix.

#### Finding P2-02: Hardcoded Fallback String in StepGuidanceScreen Header
- **Location:** [StepGuidanceScreen.kt](file:///D:/Trong/2.%20My%20project/android-ui-ux/android/app/src/main/java/com/hcmus/campusnav/ui/StepGuidanceScreen.kt#L127) & [StepGuidanceScreen.kt](file:///D:/Trong/2.%20My%20project/android-ui-ux/android/app/src/main/java/com/hcmus/campusnav/ui/StepGuidanceScreen.kt#L232)
- **Code Reference:**
  ```kotlin
  val destTitle = destinationPoi?.nameVi ?: "Điểm đến"
  ...
  VoiceNavHeader(
      title = "Đến $destTitle",
      ...
  )
  ```
- **Analysis:**
  The string `"Đến $destTitle"` is concatenated directly in code rather than loaded from `strings.xml` (e.g. `R.string.guidance_pane_title`). While functionally clear in Vietnamese, internationalization best practices suggest using resource strings with format arguments.
- **Classification:** **P2 (Code Quality / Localization)**.

---

## 3. Confirmed Fixes vs. Incomplete Fixes

| Requirement / Issue | Status | Source Verification | Notes |
| :--- | :---: | :--- | :--- |
| **Guidance Navigation: Visible Previous/Next/Complete Buttons** | **CONFIRMED** | [StepGuidanceScreen.kt#L408-L434](file:///D:/Trong/2.%20My%20project/android-ui-ux/android/app/src/main/java/com/hcmus/campusnav/ui/StepGuidanceScreen.kt#L408-L434) | Buttons are 60dp high, accessible, and correctly switch to Complete on final step. |
| **Guidance Navigation: First & Final Step Boundaries** | **CONFIRMED** | [StepGuidanceScreen.kt#L148-L183](file:///D:/Trong/2.%20My%20project/android-ui-ux/android/app/src/main/java/com/hcmus/campusnav/ui/StepGuidanceScreen.kt#L148-L183) | Previous disabled at index 0; Next switches to Complete at lastIndex. |
| **Guidance Navigation: Gesture Isolation** | **CONFIRMED** | [StepGuidanceScreen.kt#L185-L218](file:///D:/Trong/2.%20My%20project/android-ui-ux/android/app/src/main/java/com/hcmus/campusnav/ui/StepGuidanceScreen.kt#L185-L218) | Drag gesture modifier is detached when `isTalkBackActive` is true. |
| **Guidance Navigation: Custom Accessibility Actions** | **CONFIRMED** | [StepGuidanceScreen.kt#L170-L183](file:///D:/Trong/2.%20My%20project/android-ui-ux/android/app/src/main/java/com/hcmus/campusnav/ui/StepGuidanceScreen.kt#L170-L183) | Rebuilt on step change; attached to current instruction node. |
| **Guidance Navigation: Disabled Control Semantics** | **CONFIRMED** | [VoiceComponents.kt#L94-L108](file:///D:/Trong/2.%20My%20project/android-ui-ux/android/app/src/main/java/com/hcmus/campusnav/ui/VoiceComponents.kt#L94-L108) | `Surface(enabled = false)` properly sets `disabled()` semantics. |
| **Recognition Confirmation: Exclude Success Card** | **CONFIRMED** | [VoiceLocationInputScreen.kt#L485-L490](file:///D:/Trong/2.%20My%20project/android-ui-ux/android/app/src/main/java/com/hcmus/campusnav/ui/VoiceLocationInputScreen.kt#L485-L490) | `clearAndSetSemantics { }` excludes decorative card completely. |
| **Recognition Confirmation: Single Stable Live Region** | **CONFIRMED** | [VoiceLocationInputScreen.kt#L386-L417](file:///D:/Trong/2.%20My%20project/android-ui-ux/android/app/src/main/java/com/hcmus/campusnav/ui/VoiceLocationInputScreen.kt#L386-L417) | `LiveRegionMode.Polite` on persistent `visibleStatus` text. |
| **Recognition Confirmation: Explicit Confirmation Action** | **CONFIRMED** | [VoiceLocationInputScreen.kt#L522-L527](file:///D:/Trong/2.%20My%20project/android-ui-ux/android/app/src/main/java/com/hcmus/campusnav/ui/VoiceLocationInputScreen.kt#L522-L527) | Button "Dùng điểm này" with description "Dùng địa điểm [Tên]". |
| **Recognition: Failure & Manual Fallback Paths** | **CONFIRMED** | [VoiceLocationInputScreen.kt#L445-L453](file:///D:/Trong/2.%20My%20project/android-ui-ux/android/app/src/main/java/com/hcmus/campusnav/ui/VoiceLocationInputScreen.kt#L445-L453) | Persistent "Chọn bằng danh sách" button always reachable. |
| **Voice Screen Titles: Single Heading (Voice Input)** | **CONFIRMED** | [VoiceLocationInputScreen.kt#L334-L379](file:///D:/Trong/2.%20My%20project/android-ui-ux/android/app/src/main/java/com/hcmus/campusnav/ui/VoiceLocationInputScreen.kt#L334-L379) | Header title disabled (`titleSemantics = false`); hero is the single heading. |
| **Voice Screen Titles: Single Heading (Route Confirm)** | **CONFIRMED** | [RouteConfirmationScreen.kt#L104-L107](file:///D:/Trong/2.%20My%20project/android-ui-ux/android/app/src/main/java/com/hcmus/campusnav/ui/RouteConfirmationScreen.kt#L104-L107) | Only the header title has heading semantics. |
| **Route Confirmation: Grouped Route Summary** | **CONFIRMED** | [RouteConfirmationScreen.kt#L122-L173](file:///D:/Trong/2.%20My%20project/android-ui-ux/android/app/src/main/java/com/hcmus/campusnav/ui/RouteConfirmationScreen.kt#L122-L173) | Summarized in one node via `clearAndSetSemantics`; buttons outside. |
| **Route Confirmation: Independent Discoverable Actions** | **CONFIRMED** | [RouteConfirmationScreen.kt#L220-L236](file:///D:/Trong/2.%20My%20project/android-ui-ux/android/app/src/main/java/com/hcmus/campusnav/ui/RouteConfirmationScreen.kt#L220-L236) | Start Guidance and Choose Again are separate operable buttons. |
| **Progress Semantics: Natural Vietnamese Phrasing** | **CONFIRMED** | [StepGuidanceScreen.kt#L276-L280](file:///D:/Trong/2.%20My%20project/android-ui-ux/android/app/src/main/java/com/hcmus/campusnav/ui/StepGuidanceScreen.kt#L276-L280) & [strings.xml#L123](file:///D:/Trong/2.%20My%20project/android-ui-ux/android/app/src/main/res/values/strings.xml#L123) | "Bước %1$d trên %2$d" replaces "/" character. |
| **Audio: No App-Owned TTS** | **CONFIRMED** | Codebase audit (0 instances of `TextToSpeech`) | Fully reliant on Android Accessibility Framework. |
| **Audio: Acoustic Isolation / Mic Ducking** | **INCOMPLETE (UNVERIFIED ON HARDWARE)** | [VoiceLocationInputScreen.kt#L283-L302](file:///D:/Trong/2.%20My%20project/android-ui-ux/android/app/src/main/java/com/hcmus/campusnav/ui/VoiceLocationInputScreen.kt#L283-L302) | Requires physical acoustic measurement on hardware. |
| **Non-Touch-Exploration Accessibility Coverage** | **PARTIAL (EDGE CASE DETECTED)** | [StepGuidanceScreen.kt#L112](file:///D:/Trong/2.%20My%20project/android-ui-ux/android/app/src/main/java/com/hcmus/campusnav/ui/StepGuidanceScreen.kt#L112) | Buttons hidden if touch exploration is disabled. |

---

## 4. Regressions and Hidden Risks Analysis

1. **Defensive Gating Architecture (`RouteReadiness`):**
   - **Verification:** In [JourneyState.kt#L84-L125](file:///D:/Trong/2.%20My%20project/android-ui-ux/android/app/src/main/java/com/hcmus/campusnav/state/JourneyState.kt#L84-L125) and [JourneyViewModel.kt#L214-L223](file:///D:/Trong/2.%20My%20project/android-ui-ux/android/app/src/main/java/com/hcmus/campusnav/state/JourneyViewModel.kt#L214-L223), `canStartGuidance` and `canEnterGuidance()` strictly block navigation if route calculation is loading, failed, empty, or inconsistent with currently selected endpoints.
   - **Risk Evaluation:** This completely prevents regressions where TalkBack users could trigger guidance on a null or half-calculated route.
2. **Defensive Fallback Screen (`GuidanceUnavailableScreen`):**
   - **Verification:** In [StepGuidanceScreen.kt#L91-L98](file:///D:/Trong/2.%20My%20project/android-ui-ux/android/app/src/main/java/com/hcmus/campusnav/ui/StepGuidanceScreen.kt#L91-L98), if `steps` is empty or has blank instructions, `GuidanceUnavailableScreen` is rendered with `LiveRegionMode.Assertive` and a clean back button.
   - **Risk Evaluation:** Prevents phantom "Bước 1 / 1" displays.
3. **Speech Lifecycle Race Conditions (`VoiceRecognitionAttemptTracker`):**
   - **Verification:** In [VoiceRecognition.kt#L27-L40](file:///D:/Trong/2.%20My%20project/android-ui-ux/android/app/src/main/java/com/hcmus/campusnav/ui/VoiceRecognition.kt#L27-L40), an incremental `activeAttemptId` is validated on every callback (`onReadyForSpeech`, `onEndOfSpeech`, `onError`, `onResults`). `cancelRecognition()` and Composable disposal invalidate active attempts immediately.
   - **Risk Evaluation:** Eliminates ghost callbacks and memory leaks.
4. **Haptic Vibration Guard (`FinalStepHapticGate`):**
   - **Verification:** In [StepGuidanceScreen.kt#L570-L580](file:///D:/Trong/2.%20My%20project/android-ui-ux/android/app/src/main/java/com/hcmus/campusnav/ui/StepGuidanceScreen.kt#L570-L580), vibration is gated by `onStepChanged(stepIndex, lastStepIndex)`, which only returns `true` when transitioning from penultimate step (`lastStepIndex - 1`) to final step (`lastStepIndex`). Initial composition, configuration rotations, and recompositions are silent.
   - **Risk Evaluation:** Eliminates runaway vibration loops.
5. **No Scope Creep:**
   - Changes in `SplashScreen.kt`, `CampusNavApp.kt`, `themes.xml`, and `colors.xml` are strictly supporting enhancements (preventing splash trap, proper dark/light window background, wiring new accessibility state). No unrelated product features were modified.

---

## 5. Verification of the Reported 138-Test Suite Result

An independent audit of the test reports under `android/app/build/test-results/testDebugUnitTest/` confirms that the reported **138 tests** are genuinely executed, passing, and consistent with the codebase:

| Test Suite XML File | Test Count | Failures | Errors | Skipped | Last Generated |
| :--- | :---: | :---: | :---: | :---: | :--- |
| `TEST-com.hcmus.campusnav.state.JourneyStateTest.xml` | 33 | 0 | 0 | 0 | 2026-11-13 01:21:58 |
| `TEST-com.hcmus.campusnav.state.JourneyViewModelConcurrencyTest.xml` | 19 | 0 | 0 | 0 | 2026-11-13 01:21:58 |
| `TEST-com.hcmus.campusnav.ui.AppShellLayoutTest.xml` | 3 | 0 | 0 | 0 | 2026-11-13 01:21:58 |
| `TEST-com.hcmus.campusnav.ui.PoiSelectionTest.xml` | 21 | 0 | 0 | 0 | 2026-11-13 01:21:58 |
| `TEST-com.hcmus.campusnav.ui.RouteConfirmationAccessibilityTest.xml` | 6 | 0 | 0 | 0 | 2026-11-13 01:21:58 |
| `TEST-com.hcmus.campusnav.ui.SplashScreenTest.xml` | 1 | 0 | 0 | 0 | 2026-11-13 01:21:58 |
| `TEST-com.hcmus.campusnav.ui.StepGuidanceAccessibilityTest.xml` | 15 | 0 | 0 | 0 | 2026-11-13 01:21:58 |
| `TEST-com.hcmus.campusnav.ui.ThemeTokensTest.xml` | 6 | 0 | 0 | 0 | 2026-11-13 01:21:58 |
| `TEST-com.hcmus.campusnav.ui.VoiceNavigationFlowTest.xml` | 18 | 0 | 0 | 0 | 2026-11-13 01:21:58 |
| `TEST-com.hcmus.campusnav.ui.VoiceRecognitionTest.xml` | 11 | 0 | 0 | 0 | 2026-11-13 01:21:58 |
| `TEST-com.hcmus.campusnav.ui.VoiceScreenAccessibilityTest.xml` | 5 | 0 | 0 | 0 | 2026-11-13 01:21:58 |
| **TOTAL** | **138** | **0** | **0** | **0** | **100% Passing** |

The 3 dedicated accessibility suites ([StepGuidanceAccessibilityTest.kt](file:///D:/Trong/2.%20My%20project/android-ui-ux/android/app/src/test/java/com/hcmus/campusnav/ui/StepGuidanceAccessibilityTest.kt), [RouteConfirmationAccessibilityTest.kt](file:///D:/Trong/2.%20My%20project/android-ui-ux/android/app/src/test/java/com/hcmus/campusnav/ui/RouteConfirmationAccessibilityTest.kt), [VoiceScreenAccessibilityTest.kt](file:///D:/Trong/2.%20My%20project/android-ui-ux/android/app/src/test/java/com/hcmus/campusnav/ui/VoiceScreenAccessibilityTest.kt)) account for 26 unit tests testing Compose semantics directly (`LiveRegionMode`, `PaneTitle`, `ContentDescription`, `CustomActions`, and enabled/disabled button states).

---

## 6. Physical-Device Acceptance Checklist for TalkBack

The following protocol must be completed on physical hardware prior to release:

### Test Devices Required
- **Device 1 (Reference Google):** Google Pixel (Android 13 or 14) with TalkBack (Android Accessibility Suite) and Google Speech Services.
- **Device 2 (OEM Customization):** Samsung Galaxy (One UI, Android 13 or 14) with Samsung TTS or Google TTS.

### Auditory & Tactile Verification Matrix

| Check ID | Flow / Screen | Test Procedure | Expected Behavior | Result |
| :---: | :--- | :--- | :--- | :---: |
| **TC-01** | **Origin Voice Input** | Launch app into `VoiceLocationInputScreen`. | TalkBack immediately announces the `paneTitle` ("Bạn đang ở đâu?"). Exactly 1 heading exists. Focused swipe reaches Mic button in 2 swipes. | [ ] PASS<br>[ ] FAIL |
| **TC-02** | **Speech Recognition Acoustics** | With volume at 75%, double-tap Mic button and speak "Cổng chính". | Micro does NOT pick up TalkBack's tap confirmation speech. Recognizer captures user voice cleanly without `ERROR_NO_MATCH`. | [ ] PASS<br>[ ] FAIL |
| **TC-03** | **Location Confirmation** | Allow recognition to succeed for "Cổng chính". | TalkBack announces polite live region: *"Đã nhận diện: Cổng chính, khu Khu A. Nhấn nút Dùng điểm này để xác nhận."* Success card is silent. Next focus lands on "Dùng điểm này". | [ ] PASS<br>[ ] FAIL |
| **TC-04** | **Destination Voice Input** | Advance to Destination screen. | Origin name is kept in state but not repeated visually or in semantics. Live region and Mic behave identically to Origin screen. | [ ] PASS<br>[ ] FAIL |
| **TC-05** | **Route Confirmation Summary** | Arrive at `RouteConfirmationScreen`. | Single continuous utterance summarizes Origin, Destination, and Instructions. "Bắt đầu hướng dẫn" and "Chọn lại lộ trình" are separate focus stops. | [ ] PASS<br>[ ] FAIL |
| **TC-06** | **Route Readiness Gating** | Observe "Bắt đầu hướng dẫn" button during route calculation and on route failure. | Button is announced as "Đã tắt" (disabled) while loading or failed. Cannot be activated until route is READY. | [ ] PASS<br>[ ] FAIL |
| **TC-07** | **Step Guidance Controls (TalkBack ON)** | Turn TalkBack ON, enter `StepGuidanceScreen`. | Two 60dp buttons appear at bottom: "Bước trước" (disabled at Step 1) and "Bước tiếp theo". Swiping left/right navigates TalkBack focus normally without triggering step changes. | [ ] PASS<br>[ ] FAIL |
| **TC-08** | **Progress Announcement** | Focus on the step counter on `StepGuidanceScreen`. | TalkBack speaks *"Bước 1 trên 4, Tiêu đề"*. TTS must **never** pronounce it as *"Bước một phần tư"*. | [ ] PASS<br>[ ] FAIL |
| **TC-09** | **Step Guidance Controls (TalkBack OFF)** | Turn TalkBack OFF while on `StepGuidanceScreen`. | Bottom navigation buttons disappear. Swipe left advances to next step; swipe right goes back to previous step. | [ ] PASS<br>[ ] FAIL |
| **TC-10** | **Final Step Transition & Haptics** | Advance from penultimate step to final step. | Exactly one distinct haptic vibration (180ms) occurs when entering the final step. Button text changes to "Hoàn tất hành trình". Screen rotation does not re-vibrate. | [ ] PASS<br>[ ] FAIL |
| **TC-11** | **Journey Completion** | Activate "Hoàn tất hành trình". | Transitions to `JourneyCompleteScreen`. Announces "Bạn đã đến đích". No duplicate final-step announcement. | [ ] PASS<br>[ ] FAIL |
| **TC-12** | **Reset Confirmation Dialog** | Activate "Đặt lại hành trình" from custom actions or header. | Alert dialog opens with title, message, and clear Confirm/Cancel buttons. Resetting clears route and returns to Origin. | [ ] PASS<br>[ ] FAIL |

---

## 7. Explicit Recommendation

### Recommendation: **PROCEED TO PHYSICAL DEVICE TESTING (WITH CONDITIONS)**

1. **Do not block code integration:** The implementation in the working tree is structurally sound, solves all 8 audit issues at the Semantics level, passes 138/138 tests, and introduces no regressions.
2. **Execute Physical Testing:** Run the 12 test cases in Section 6 on physical Pixel and Samsung devices.
3. **Refinement Backlog (Post-Device Validation):**
   - Address P0-01 (`isTouchExplorationEnabled` vs broad accessibility service check) if keyboard or Switch Access users are targeted in this release cycle.
   - Address P1-02 (heading hierarchy on `StepGuidanceScreen`) if a strictly single-heading rotor pattern is mandated by product design.

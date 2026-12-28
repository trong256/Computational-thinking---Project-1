# VoiceNavigator — Product Decision Brief

## 1. Executive summary

This brief converts the latest independent review into explicit product decisions for a consolidated v1.3. It is analysis only; no strings, source code, tests, specification, or project artifacts were modified.

**Bottom line:** the specification should **not** be approved as-is. The core architecture and safety constraints are preserved, and v1.2’s process-recreation reconciliation is a substantial improvement. However, five P1 issues remain, and six product decisions must be made before v1.3 can be coherent.

**Recommended decision package:**

| Decision | Recommendation |
|---|---|
| **A8 — Completion/arrival copy** | **Option B:** replace arrival/live-movement copy with rehearsal-completion wording, coordinated with a TC-11 update. |
| **N1 — TalkBack vs other services** | **Option C:** TC-09 remains TalkBack-specific; define separate behavior for Switch Access, keyboard, and other services. |
| **N2 — Process restoration depth** | **Option A:** restore UI-local state only; fall back safely when journey data is missing. |
| **N3 — Retry for UNAVAILABLE** | **Context-dependent:** retry campus-data failure; do not use `loadCampus()` as a route-failure retry. |
| **N4 — Test-only synthetic distance** | **Option B:** allow distance only in explicitly identified test/debug builds under strict conditions. |
| **N5 — Completion Back/reset** | **Option B:** show a confirmation dialog before resetting. |

**Most important constraint:** none of these recommendations should be applied automatically. A8, N1, N2, N3, N4, N5, and the P1-5/TC-11 change require explicit product-owner approval.

**Evidence limitation:** no current UI/UX specification file exists under `docs/`; the reviewed specification is v1.1 plus the v1.2 revision package. No device or TalkBack runtime test was performed. Implementation statements are code-derived and marked unverified where appropriate.

---

## 2. Decision matrix

| ID | Decision | Options | Recommended | Product-owner approval | Primary reason |
|---|---|---|---|---|---|
| **A8** | Completion/arrival copy | A keep; B rehearsal copy | **B** | **Yes** — changes strings and TC-11 | Prevents false physical-arrival implication in a stationary rehearsal app. |
| **N1** | Accessibility service policy | A TalkBack only; B all services; C service-specific | **C** | **Yes** — new policy | Preserves TC-09 exactly while giving Switch Access/keyboard users defined behavior. |
| **N2** | Process restoration depth | A UI-local only; B save extra journey state; C always origin | **A** | **Yes** — restoration promise | Simplest, safest, and compatible with the no-new-persistence constraint. |
| **N3** | Retry for UNAVAILABLE | Retryable; terminal; context-dependent | **Context-dependent** | **Yes** — recovery behavior | Avoids an endless retry loop and avoids using campus reload for route failure. |
| **N4** | Synthetic distance | A never; B debug/test only; C whenever synthetic | **B** | **Yes** — display policy | Preserves testability without exposing fabricated distance in production. |
| **N5** | Completion Back/reset | A immediate reset; B confirmation dialog; C previous screen | **B** | **Yes** — behavior change | Prevents accidental loss of the completion summary with low implementation cost. |

---

## 3. Detailed decision analysis

### A8 — Completion and arrival-related copy

#### Existing approved requirement

- The product is a **stationary pre-trip campus route rehearsal** application. The specification’s product definition (§0.1) explicitly says it is not live navigation, not current-location detection, and not in-motion guidance.
- TC-11 currently expects the completion screen to announce **“Bạn đã đến đích”** and transition to `JOURNEY_COMPLETE` without duplicate final-step announcements.
- Existing copy is approved only in the sense that it is in the current build and referenced by TC-11. It is **not** approved as consistent with the stationary-rehearsal definition; A8 remains pending in §12.3.

#### Current implementation behavior

- `JourneyCompleteScreen.kt:53-54` uses `journey_arrival_message` as the pane title.
- `strings.xml:63` defines `journey_arrival_message` as **“Bạn đã đến đích: %1$s”**.
- `strings.xml:126` defines `journey_completed_title` as **“Bạn đã đến đích”**.
- `strings.xml:140` defines the reset dialog message as **“Bạn có chắc chắn muốn dừng và hủy tuyến đường đang đi…”**.
- `strings.xml:142` defines the cancel action as **“Tiếp tục đi”**.
- The old `StepControls` component also uses `journey_arrival_heading`/`journey_arrival_message`, but the reachable Screen 6 uses `journey_arrival_message` directly. The specification’s note that these strings are only in an “unreachable `StepControls` path” is incorrect.
- **Unverified:** no user study or device test confirms how blind users interpret these strings.

#### Option A — Keep existing copy

**Semantic implications:**
- “Bạn đã đến đích” means “You have arrived.” In a product that does not track movement, this is a false claim about physical state.
- “Tuyến đường đang đi” and “Tiếp tục đi” imply the user is currently walking the route.

**Affected screens/strings:**
- Screen 6 `JOURNEY_COMPLETE`: `journey_completed_title`, `journey_arrival_message`, `journey_arrival_heading`.
- Reset dialog on Screen 5: `reset_route_dialog_message`, `reset_route_cancel`.
- Possibly old `StepControls` strings if that component is ever reused.

**TC-11 changes:** None. TC-11 remains compatible.

**Risks:**
- The copy contradicts the approved product definition and may cause a blind user to believe they are physically at the destination.
- It weakens the safety note that the app is not for real-world walking.
- It is the lowest-effort option but leaves a known semantic/safety debt.

#### Option B — Rehearsal-completion wording

**Semantic implications:**
- The screen would say the user has finished **reviewing the route**, not that they have physically arrived.
- It aligns with “rehearsal,” “các bước,” and “xem lại lộ trình.”

**Proposed strings (not applied):**

| Resource | Current | Proposed |
|---|---|---|
| `journey_completed_title` | Bạn đã đến đích | **Bạn đã hoàn thành lộ trình** |
| `journey_arrival_message` | Bạn đã đến đích: %1$s | **Bạn đã xem hết lộ trình đến %1$s** |
| `journey_arrival_heading` | Đã đến nơi | **Hoàn thành lộ trình** |
| `reset_route_dialog_message` | …hủy tuyến đường đang đi… | **…kết thúc buổi xem lại lộ trình…** |
| `reset_route_cancel` | Tiếp tục đi | **Tiếp tục xem** or **Ở lại** |

**Affected screens/strings:** same as Option A.

**TC-11 changes:** TC-11’s expected completion announcement must change from “Bạn đã đến đích” to the approved rehearsal string, likely the new pane title. The test procedure and expected behavior must be updated. This is a deliberate TC-11 change, not a silent edit.

**Risks:**
- Requires copy approval, translation review, and TC-11 update.
- Does not fix engine-generated instruction text. Surveyed orientation anchors can still say “Bạn đang đứng tại…” because they come from campus data. A8 is a UI-copy decision only; changing route data or the Python engine is out of scope.

#### Agent recommendation

**Recommend Option B.** Compatibility with old copy is not a sufficient reason to keep a false arrival claim in a stationary rehearsal product. Option B is a copy-only change, preserves the six-screen flow, and directly addresses the P1-5 contradiction.

If Option B is not approved, Option A is only acceptable if the specification explicitly records the arrival-language inconsistency as a known limitation and removes or qualifies the acceptance criterion that says the screen must not claim physical arrival. Do not leave both in place.

**Product-owner decision required:** **Yes.** A8 is a product copy decision and changes TC-11.

---

### N1 — TalkBack and other accessibility services

#### Existing approved requirement

- TC-09: **TalkBack ON** → Previous/Next controls available. **TalkBack OFF** → bottom controls hidden, swipe navigation and visible hint preserved.
- TC-09 is an approved baseline and must not be silently reinterpreted.
- The specification currently uses “accessibility active” in §6.5, §8.2, §8.4, and §12.3 A1, which is broader than TC-09.

#### Current implementation behavior

`StepGuidanceScreen.kt:110-116` computes:

```kotlin
val isAccessibilityActive =
    isTouchExplorationEnabled || isAccessibilityServiceEnabled
```

- `isAccessibilityActive` controls whether the bottom buttons are shown (`StepGuidanceScreen.kt:435`).
- The same value controls whether the app swipe gesture is attached (`StepGuidanceScreen.kt:232`).
- Therefore, **TalkBack OFF + Switch Access ON** currently shows buttons and removes swipe navigation. That is not the TC-09 baseline.
- **Unverified:** no runtime test with Switch Access, TalkBack with touch exploration off, or external keyboard.

#### Option A — TC-09 applies specifically to TalkBack; other services require separately defined behavior

- **Pros:** Preserves TC-09 exactly; avoids conflating TalkBack with “any accessibility service.”
- **Cons:** Does not define behavior for Switch Access or keyboard users, so the specification remains incomplete.
- **Compatibility:** Good, if TC-09 tests explicitly disable other services.

#### Option B — Extend the same policy to all accessibility services

- **Pros:** Simplest implementation; matches the current code’s broad flag.
- **Cons:** Silently changes TC-09 when TalkBack is off but another service is on. A user could turn TalkBack off, have Switch Access enabled, and still see controls, which violates the literal TC-09 expectation. Not acceptable without an explicit TC-09 change.

#### Option C — Define separate behavior for TalkBack, Switch Access, external keyboard, and other services

- **Pros:** Most accessible and precise. Each user group gets a usable policy. TC-09 remains intact for its actual condition.
- **Cons:** Larger test matrix and more implementation complexity. Requires detecting TalkBack specifically, not just “any accessibility service.”

#### Agent recommendation

**Recommend Option C**, with this decision table:

| Condition | Bottom controls | App swipe | Hint |
|---|---|---|---|
| TalkBack ON, touch exploration ON | Visible | Disabled | `talkback_navigation_hint` |
| TalkBack ON, touch exploration OFF | Visible | Disabled | TalkBack-appropriate hint |
| TalkBack OFF, no other accessibility service | Hidden | Enabled | `swipe_navigation_hint` |
| TalkBack OFF, Switch Access ON | Visible | Disabled | New explicit Switch Access hint/policy |
| TalkBack OFF, external keyboard only | Visible and focusable | Disabled | Keyboard-appropriate hint/policy |
| TalkBack OFF, other accessibility service | Defined explicitly by service capability | Do not silently assume TalkBack | Service-specific |

TC-09 remains the row for **TalkBack OFF with no other service**. The Switch Access/keyboard rows are a **new approved policy**, not a TC-09 change.

**Implementation note:** current `isTouchExplorationEnabled` is not a reliable definition of TalkBack ON, because TalkBack can be on with touch exploration off. The implementation should identify the enabled TalkBack service rather than using “any accessibility service” as a proxy. This is a code change, not a new architecture.

**Acceptance tests required:**

1. TalkBack ON / touch exploration ON → controls, no app swipe.
2. TalkBack ON / touch exploration OFF → controls, no app swipe.
3. TalkBack OFF / no other service → controls hidden, swipe works, hint visible. **TC-09.**
4. TalkBack OFF / Switch Access ON → per approved N1 policy.
5. TalkBack OFF / external keyboard only → per approved N1 policy.
6. No double navigation when controls are visible.

**Product-owner decision required:** **Yes.** This is a new accessibility policy and must be explicit.

---

### N2 — Process restoration depth

#### Existing approved requirement

- Six-screen flow, single `JourneyViewModel`, Compose UI, no new database, DataStore, Room, or persistence layer.
- v1.2 §5.3–5.4 permits only Android saved-state mechanisms and requires reconciliation when journey data is missing.

#### Current implementation behavior

- `CampusNavApp.kt:41-42`: `currentScreen` and `listPickerTarget` use plain `remember`, so they do not survive process recreation.
- `JourneyViewModel` is recreated after process death; origin/destination/route/steps are not restored.
- `LocationPickerScreen.kt:75-77`: search, selection, and confirmation are plain `remember`; `PoiSummary` is not `Parcelable`/`Serializable`.
- **Unverified:** actual process-death behavior on a physical device.

#### Option A — Restore only UI-local state; fall back safely when journey data is missing

- **UX:** Rotation preserves the journey because the ViewModel survives. Process death may restore the screen/picker/search, but journey data is absent, so the user returns to a valid earlier screen. The user may need to reselect endpoints.
- **Data integrity:** Safest. No stale route or endpoint IDs are trusted.
- **Implementation cost:** Low. It formalizes v1.2’s reconciliation and replaces a few `remember` calls with `rememberSaveable` for UI identifiers.
- **Constraint compatibility:** Fully compatible with no-new-persistence.

#### Option B — Preserve additional journey state using existing architecture

- **UX:** Better continuity after process death: endpoints and step index could be restored; route recalculated.
- **Data integrity:** Medium risk. Endpoint IDs may no longer resolve after campus data reload; step index may be invalid; stale state must be reconciled.
- **Implementation cost:** Medium. Requires `SavedStateHandle` or equivalent, factory changes, and more tests. No database, but still more machinery than v1.2 currently proposes.
- **Constraint compatibility:** Technically compatible if it uses Android saved state only, but it is a larger change than necessary for v1.3.

#### Option C — Always return to `ORIGIN_VOICE` after process death

- **UX:** Predictable but loses even the picker/search state that could safely survive.
- **Data integrity:** Safest.
- **Implementation cost:** Very low.
- **Constraint compatibility:** Fully compatible, but unnecessarily blunt.

#### Agent recommendation

**Recommend Option A.** For a stationary rehearsal app, process death is not a safety-critical event. Losing the journey is acceptable; inventing or trusting stale journey state is worse. Option A preserves the v1.2 reconciliation value without adding persistence or state machinery.

**Exact state policy:**

| Event | State that should survive | State that should not be promised |
|---|---|---|
| **Rotation** | ViewModel in-memory state: origin/destination IDs, route, steps, step index, loading state. UI: current screen, picker target, search query, selected POI IDs, confirmation POI ID. | Nothing beyond in-memory state; recognition card/status may reset to IDLE unless explicitly saved. |
| **Process recreation with saved instance state** | Best-effort only: screen identifier, picker target, search query, selected POI IDs, confirmation POI ID. ViewModel is recreated; `loadCampus()` runs again. | Origin/destination/route/steps/step index are not guaranteed. Any restored screen requiring missing journey data must fall back per v1.2 §5.4. |
| **Force-stop** | None. Start at `ORIGIN_VOICE`. | Any previous screen, search, route, or step. |
| **Clear app data** | None. Start at `ORIGIN_VOICE`; copied campus data is recreated; microphone permission is requested again. | Any previous screen, search, route, step, or permission grant. |

Do **not** save route objects or `PoiSummary` objects. Save identifiers and re-resolve from `pois`. If the product owner later wants Option B, it should be a separate approved enhancement, not assumed in v1.3.

**Product-owner decision required:** **Yes.** It defines the restoration promise.

---

### N3 — Retry behavior for UNAVAILABLE

#### Existing approved requirement

- Every error state must have a recovery action.
- The app must not silently fall back to synthetic data or a Kotlin routing implementation.
- Route calculation is automatic when endpoints are valid; the specification says not to show a “retry” that implies a new route is available.
- No new state machine or persistence layer.

#### Current implementation behavior

- `JourneyViewModel.loadCampus()` sets `STARTING`, then `READY`, `ERROR`, or `UNAVAILABLE`; it clears route/step/error on retry (`JourneyViewModel.kt:42-90`).
- `JourneyViewModel.findRoute()` can also set `engineStatus` to `ERROR` or `UNAVAILABLE` on engine exceptions (`JourneyViewModel.kt:181-198`). This conflates route failure with campus-data failure.
- `VoiceLocationInputScreen` shows the error text but has no retry button; the list fallback is always visible (`VoiceLocationInputScreen.kt:126-134, 433-439`).
- `LocationPickerScreen` receives only `pois`; it has no `engineStatus` or retry callback.
- **Unverified:** repeated failure behavior and runtime `UNAVAILABLE` handling.

#### Failure classes that must be separated

1. **Campus-data failure**
   - No POIs/campus snapshot; engine status `ERROR` or `UNAVAILABLE`.
   - Examples: Python core cannot start, data file invalid, campus load throws.
   - Recovery: retry `loadCampus()`.

2. **Route-calculation failure**
   - Campus data is loaded; endpoints are valid; route status `FAILED`, `EMPTY`, or `INVALID`.
   - Recovery: “Chọn lại lộ trình”; route calculation remains automatic for a new endpoint selection. Do not call `loadCampus()`.

3. **Engine runtime unavailable**
   - Python unavailable; no campus data.
   - Recovery: user-initiated retry is acceptable, but no automatic loop. If POIs exist, keep list fallback; otherwise system back/exit.

#### Recommended policy: context-dependent

| Failure | Retry action | State preserved | State cleared | Repeated failure |
|---|---|---|---|---|
| Campus-data failure | “Thử lại” → `loadCampus()` | Mode; origin/destination IDs if present (revalidate after load) | Route, steps, step index, route error | Same error state; no automatic retry loop. User may retry again or go back. |
| Route failure | No `loadCampus()` retry; “Chọn lại lộ trình” | Origin, destination, POIs, mode | Destination (if choose again), route, steps, index | User selects destination again; route effect recalculates. |
| Engine `UNAVAILABLE` | User-initiated “Thử lại” allowed | Mode; list fallback if POIs exist | Route/steps; no data mutation beyond load | Same error state; no automatic loop; back/exit remains possible. |

Do **not** show a route “Thử lại” button that implies a new route; route failure already has a legitimate recovery action (“Chọn lại lộ trình”).

**Product-owner decision required:** **Yes**, because it changes recovery behavior and where users land.

---

### N4 — Test-only synthetic distance

#### Existing approved requirement

- Production surveyed mode must not display unverified distance.
- `total_distance_m = 0.0` means **unmeasured**, not zero distance.
- Synthetic metric fixtures are test-only and must not be presented as product information.
- Never show route time, ETA, “safest route,” or fabricated geography.

#### Current implementation behavior

- `StepGuidanceScreen.kt:141-151` includes distance in the pane title when `distanceM > 0`.
- `StepGuidanceScreen.kt:382-395` renders a visual distance row when `distanceM > 0`.
- Surveyed data has `length_m: null` for all edges; synthetic data has positive distances. The app defaults to surveyed (`CampusNavApplication.kt:27-43`), but a synthetic engine is available for tests.
- There is no explicit debug/test gate in the UI. **Unverified:** whether any release build can be configured with synthetic data.

#### Option A — Never display distance

- **Pros:** Absolute safety; simplest production rule.
- **Cons:** Removes the ability to test distance rendering/announcement; may require deleting existing UI behavior; no production value lost, since surveyed data has no distances.

#### Option B — Allow distance only in explicitly identified test/debug builds

- **Pros:** Preserves testability; keeps production clean; makes the rule auditable.
- **Cons:** Requires a build/test flag and careful configuration; a misconfigured test build could still show distance.

#### Option C — Allow distance whenever synthetic data is loaded

- **Pros:** Simplest conditional based on provenance.
- **Cons:** A release build accidentally using synthetic data would expose fabricated distance. This is exactly the risk the constraints prohibit.

#### Agent recommendation

**Recommend Option B.** Exact conditions for rendering or announcing a distance:

1. `BuildConfig.DEBUG == true` **or** an explicitly approved test-only build flag is active; **and**
2. route provenance is `synthetic`; **and**
3. `step.distanceM` is finite and **greater than 0**; **and**
4. `total_distance_m` is finite and **greater than 0**; **and**
5. the app is not in a release build.

If any condition fails, omit the visual distance and the `step_distance_announcement`. In surveyed/production mode, never display or announce distance, even if a step value is positive. Treat `0.0`, `null`, `NaN`, and non-finite values as unmeasured. Never show “0 m.”

**Acceptance tests:**
- Release build with surveyed data: no distance text and no distance announcement.
- Release build with synthetic data (should not occur): no distance.
- Debug/test build with synthetic data and valid positive values: distance renders and is announced.
- Debug/test build with `total_distance_m == 0.0`: no distance even if a step is positive.
- TalkBack announcement matrix confirms no “0 mét” and no distance in production.

**Product-owner decision required:** **Yes.** It defines whether any distance is ever visible.

---

### N5 — Completion Back/reset behavior

#### Existing approved requirement

- The six-screen flow ends at `JOURNEY_COMPLETE`.
- Current behavior is part of the existing flow: system Back resets route and returns to origin.
- The reset confirmation dialog already exists for `STEP_GUIDANCE` (E9).

#### Current implementation behavior

- `CampusNavApp.kt:188-192`: Back on `JOURNEY_COMPLETE` calls `viewModel.resetRoute()` and returns to `ORIGIN_VOICE`.
- `JourneyCompleteScreen` has no top app bar and no visible back button.
- The reset dialog exists on `StepGuidanceScreen.kt:489-529` but not on completion.
- **Unverified:** TalkBack focus behavior on system Back and dialog focus.

#### Option A — Reset immediately

- **Pros:** Simple; current behavior; no new UI.
- **Cons:** Accidental Back erases the completion summary. For a blind user, a back gesture may be accidental; there is no confirmation and no way to return to the summary.
- **Accessibility:** TalkBack focus jumps to origin; no explanation of the reset.

#### Option B — Show a confirmation dialog

- **Pros:** Prevents accidental loss; consistent with the existing reset confirmation pattern; reuses `AlertDialog`; accessible focus management.
- **Cons:** Adds one step to leaving completion; requires copy/dialog decision.
- **Accessibility:** Focus enters dialog; TalkBack announces title/message; confirm/cancel are separate; focus returns to the trigger/cancel target.

#### Option C — Return to a previous screen without resetting

- **Pros:** Preserves the completed journey; no destructive action.
- **Cons:** Completion is a terminal moment; returning to guidance at the final step may be confusing; state/back semantics become more complex; inconsistent with the linear flow.

#### Agent recommendation

**Recommend Option B.** Use the existing reset dialog pattern:

- Title: `reset_route_dialog_title` (“Đặt lại hành trình?”).
- Message: the A8-approved rehearsal version of `reset_route_dialog_message`.
- Confirm: `reset_route_confirm` (“Đặt lại”).
- Cancel: the A8-approved `reset_route_cancel` (“Tiếp tục xem” or “Ở lại”; if A8 remains Option A, keep “Tiếp tục đi” only if that inconsistency is explicitly accepted).

On confirm: reset and return to origin. On cancel: remain on completion. Focus enters the dialog and returns to the invoking control on cancel. This adds no screen and no new architecture.

**Product-owner decision required:** **Yes.**

---

## 4. Recommended resolutions for P1-1 through P1-5

### P1-1 — TC-09 predicate

**Problem:** The specification mixes “TalkBack ON/OFF” with “accessibility active.” Current code broadens the condition to any accessibility service, so TalkBack OFF + Switch Access ON can show controls and remove swipe navigation.

**Feasible options:**
- **A:** TC-09 strictly TalkBack; other services undefined. Preserves TC-09 but incomplete.
- **B:** Same policy for all accessibility services. Simple but silently changes TC-09.
- **C:** Service-specific policy for TalkBack, Switch Access, keyboard, others. Preserves TC-09 and defines the rest.

**Recommendation:** **C**, as detailed in N1. Delete “accessibility active” from the normative sections. Define TalkBack ON as the TalkBack service being enabled, not merely touch exploration. Keep TC-09 unchanged for TalkBack OFF with no other service. Add separate approved policies for other services.

**Product-owner approval:** **Yes** for N1/new policy. TC-09 itself remains unchanged.

**Affected specification sections:** §6.5, §8.1, §8.2, §8.4, §10.3, §12.3 A1.

**Acceptance tests:** TalkBack ON/TE ON; TalkBack ON/TE OFF; TalkBack OFF/no service; TalkBack OFF/Switch Access; TalkBack OFF/keyboard; no double navigation. Also test that the visible hint matches the active policy.

---

### P1-2 — Screen 3 focus

**Problem:** One traversal order covers both picker mode and confirmation mode. In confirmation mode, search and POI rows no longer exist. Pane title text conflicts (“Chọn điểm đi/đến” vs “Xác nhận địa điểm”). Focus entry and restoration are unspecified.

**Feasible options:**
- **A:** Keep one order, rely on composition order. Ambiguous and unreliable.
- **B:** Define separate Picker and Confirmation modes with explicit focus request/restoration. Recommended.
- **C:** Make confirmation a separate `VoiceNavScreen`. Rejected: adds a seventh screen and changes the six-screen flow.

**Recommendation:** **B.**

- **Picker mode:** pane title “Chọn điểm đi/đến” → back → title → search → zone headings → POI rows.
- **Confirmation mode:** pane title “Xác nhận địa điểm” → “Dùng điểm này” (accessible name includes selected place/zone) → “Chọn lại địa điểm.”
- Confirmation card is decorative; no duplicate selected-place node.
- After row activation, request focus on the confirm button.
- On “Chọn lại địa điểm” or Back, return to picker and restore focus to the selected row, or to search if the query is active.
- Update §5.2 to distinguish list back from confirmation back.

**Product-owner approval:** No new product behavior; accessibility correction. Specification approval required.

**Affected sections:** §5.2, §6.3, §7, §8.2, §10.2.

**Acceptance tests:** Row selection moves TalkBack focus to confirm; no hidden list nodes; no duplicate selected-place announcement; Back/cancel restores focus; pane title changes correctly; system Back from confirmation goes to list, not previous screen.

---

### P1-3 — Screen 1/2 announcements

**Problem:** Pane title and heading use the same text on both voice screens. The specification lists both in the traversal order, so the same question can be announced twice. Status is also both a live region and a listed focus stop.

**Feasible options:**
- **A:** Keep both; accept duplicate. Rejected.
- **B:** Use distinct existing pane titles and keep the hero heading. Recommended.
- **C:** Remove the heading and keep only the pane title. Rejected because it conflicts with one-heading semantics.

**Recommendation:** **B.**

- Screen 1 pane title: `select_origin_title` (“Chọn điểm đi”).
- Screen 2 pane title: `select_destination_title` (“Chọn điểm đến”).
- Heading remains “Bạn đang ở đâu?” / “Bạn muốn đến đâu?”
- Remove the status live region from the traversal order; treat it as a live region only. If a visible status must be reachable, give it a deliberate focus stop and remove the live-region duplication.
- Add a cross-screen rule: pane title and heading must not be identical; a live region must not also be a focus stop unless explicitly justified.

**Product-owner approval:** No new visible copy; existing strings only. Specification approval required.

**Affected sections:** §6.1, §6.2, §8.1, §8.2, §10.1.

**Acceptance tests:** On entering each screen, the question is spoken once; pane title and heading differ; recognition status is announced once; confirm button is the next action when a place is recognized; no double status announcement.

---

### P1-4 — Campus-data failure versus route failure

**Problem:** v1.2 §5.4.2 sends any `engineStatus` `ERROR`/`UNAVAILABLE` to `ORIGIN_VOICE`, but §5.4.4/§5.4.5 require route failure to remain on `ROUTE_CONFIRMATION`. Current `engineStatus` is also set by route calculation exceptions, so the two concepts are conflated.

**Feasible options:**
- **A:** Keep one `engineStatus` for both. Contradictory and can send users to the wrong screen.
- **B:** Use existing `engineStatus` for campus-data failure and `routeReadiness`/`errorMessage` for route failure. Recommended; reuses existing state model.
- **C:** Introduce a new state enum/state machine. Rejected by constraints.

**Recommendation:** **B.**

- Campus-data failure: no POIs/campus snapshot; retry `loadCampus()`; origin/destination selection screen with error/retry.
- Route failure: campus data ready; `routeReadiness == FAILED/EMPTY/INVALID`; remain on confirmation with failure/recovery; do not call `loadCampus()`.
- Reconciliation: a restored confirmation with valid endpoints and a failed route stays on confirmation; a restored guidance with a failed route falls back to confirmation; only campus-data absence sends to origin.
- The implementation must not set `engineStatus` on route failure, or the UI must branch on a derived `campusDataUnavailable` predicate using existing fields (`pois.isEmpty()`, `engineStatus`).

**Product-owner approval:** **Yes** for recovery behavior. No new architecture.

**Affected sections:** v1.2 §5.4.2, §5.4.4, §5.4.5; v1.1 §6.1, §7, §10.1.

**Acceptance tests:** Route engine exception with valid endpoints → confirmation `FAILED`, not origin; retry absent on confirmation; campus failure → origin with retry; repeated campus failure stays stable; no automatic loop.

---

### P1-5 — Completion copy

**Problem:** The acceptance says the completion screen must not claim live physical arrival, but the baseline copy says “Bạn đã đến đích.” A8 is pending, so the criterion cannot pass.

**Feasible options:**
- **A:** Keep existing copy and relax/remove the no-arrival acceptance. Compatible with TC-11 but semantically inconsistent.
- **B:** Replace with rehearsal-completion copy and update TC-11. Recommended.
- **C:** Change only the pane title, keep the heading. Inconsistent; rejected.

**Recommendation:** **B**, coordinated with A8. Use the proposed strings in the A8 section. Update TC-11’s expected announcement and test procedure. If the product owner chooses A, the acceptance must explicitly state that legacy arrival copy is a known limitation and must not claim the screen is non-arrival.

**Product-owner approval:** **Yes** — copy and TC-11 change.

**Affected sections:** §0.1, §6.6, §8.3, §12.3 A8; TC-11.

**Acceptance tests:** Completion announcement uses the approved copy; no duplicate final-step announcement; pane title/heading/title are consistent; TalkBack announces the completion once; the screen’s copy does not imply live physical arrival (if B).

---

## 5. Cross-decision dependencies

| Dependency | Why it matters |
|---|---|
| **A8 ↔ P1-5 ↔ N5 ↔ TC-11** | Completion copy, completion Back dialog copy, and TC-11 expected announcement must change together. N5’s dialog should use the A8-approved reset-dialog strings. |
| **N1 ↔ P1-1 ↔ A1** | N1 defines the exact accessibility-service policy; P1-1 implements it; A1 (always-visible controls) must not be approved implicitly. If A1 is approved, it may conflict with TC-09 and requires a separate decision. |
| **N2 ↔ P1-4 ↔ N3** | The state model must distinguish campus-data failure from route failure; restoration depth determines which state can be reconciled; retry behavior depends on the same distinction. |
| **N4 ↔ Screen 5 ↔ test matrix** | The distance gate affects visual layout, TalkBack announcement, and the synthetic/surveyed test matrix. It must not be implemented independently of the test-build policy. |
| **P1-2 and P1-3** | Independent accessibility corrections; neither requires a new screen or product behavior. They can be implemented before copy decisions. |
| **A7/A5/A6/A4/A3** | Still pending and not resolved by this brief. A7 (light-default theme), A5 (font), A6 (step count), A4 (settings action), and A3 (completion action differentiation) remain recommendations, not approved requirements. Do not silently implement them as part of v1.3. |
| **TC-04 / TC-09** | TC-04 must remain unchanged: no origin repetition on the destination screen. TC-09 remains the baseline unless the product owner explicitly approves N1’s broader policy; even then, TC-09’s test must be redefined, not silently ignored. |

---

## 6. Decisions that must be explicitly approved by the product owner

### Required before v1.3 approval

| ID | Decision | Recommended | Notes |
|---|---|---|---|
| **A8** | Completion/arrival copy | **B — rehearsal copy** | Requires string changes and TC-11 update. |
| **N1** | Accessibility-service policy | **C — service-specific** | Preserves TC-09; defines Switch Access/keyboard behavior. |
| **N2** | Process restoration depth | **A — UI-local only** | Defines exactly what survives rotation vs process death. |
| **N3** | Retry policy | **Context-dependent** | Campus-data retry only; route failure remains choose-again. |
| **N4** | Synthetic distance | **B — debug/test only** | Exact conditions in N4. |
| **N5** | Completion Back/reset | **B — confirmation dialog** | Reuses existing reset dialog pattern. |
| **P1-5** | Completion copy acceptance | **B — rehearsal copy** | Must match A8 and TC-11. |
| **P1-4** | Recovery behavior | **B — separate campus vs route failure** | No new state machine. |

### Still pending, not approved by this brief

| ID | Item | Status |
|---|---|---|
| **A1** | Always-visible guidance controls | Pending. Conflicts with TC-09 baseline; do not approve silently. |
| **A3** | Differentiate completion actions | Pending. Baseline keeps both actions with current reset behavior unless N5 changes it. |
| **A4** | “Mở Cài đặt” on permission denial | Pending. Baseline keeps message + list fallback. |
| **A5** | Be Vietnam Pro font | Pending. Baseline uses system sans. |
| **A6** | Step count on route confirmation | Pending. Baseline omits it. |
| **A7** | Light-default vs dark-only | Pending. Do not change current default-theme behavior. |
| **A8b** | “Bạn đang ở đâu?” origin prompt | Adjacent copy issue; not part of completion copy. Requires separate approval if changed, because TC-01 references it. |

---

## 7. Recommended implementation order after approval

1. **Approve the decision package and consolidate v1.3.**
   - Record A8, N1, N2, N3, N4, N5, P1-4, and P1-5.
   - Update TC-11 and the TC-09 test matrix.
   - Do not start implementation from the unconsolidated v1.1 + v1.2 package.

2. **Accessibility semantics first (P1-1, P1-2, P1-3).**
   - TC-09 predicate and service policy.
   - Screen 3 picker/confirmation focus orders and focus restoration.
   - Screen 1/2 pane title/heading/status corrections.
   - Add Compose semantics tests and a TalkBack device matrix.

3. **State and error model (P1-4, N2, N3).**
   - Separate campus-data failure from route failure using existing state.
   - Implement the chosen restoration depth.
   - Add retry only for campus-data failure.
   - Test process recreation, force-stop, clear data, and repeated failure.

4. **Copy and strings (A8, P1-5, N5).**
   - Change only the approved strings.
   - Update TC-11.
   - Add the completion Back dialog using the approved reset-dialog copy.
   - Do not change copy silently.

5. **Data honesty and distance (N4).**
   - Add the debug/test-only distance gate.
   - Suppress distance in surveyed/production mode and when `total_distance_m == 0.0`.
   - Test both visual and TalkBack output.

6. **Visual/layout corrections (P2 items).**
   - Separate provenance tokens from operational error status.
   - Remove/assign the Selector row; standardize POI row semantics.
   - Add route-ribbon geometry constraints.
   - Resolve heading hierarchy and 560/640dp max width.
   - Fix large-font wrapping and bottom-inset spacing.

7. **Final verification.**
   - TalkBack ON/OFF, touch exploration ON/OFF, Switch Access, keyboard.
   - 200% font at 320dp.
   - Light/dark system bars.
   - Surveyed/synthetic/no-route/empty data.
   - Rotation, process recreation, force-stop, clear app data.
   - No app TTS, no GPS, no fabricated distance.

---

## 8. Final recommendation

**Do not approve the specification as-is. Approve a decision package first.**

The recommended package is:

- **A8 Option B** — rehearsal-completion copy, with a coordinated TC-11 update.
- **N1 Option C** — TC-09 remains TalkBack-specific; Switch Access, keyboard, and other services get explicitly defined behavior.
- **N2 Option A** — UI-local restoration only; safe fallback when journey data is missing.
- **N3 context-dependent retry** — campus-data retry only; route failure stays on confirmation with “Chọn lại lộ trình.”
- **N4 Option B** — distance only in explicitly identified test/debug builds, never in production.
- **N5 Option B** — confirmation dialog before completion reset.

This package is the simplest one that preserves accessibility, data integrity, and the existing six-screen architecture. It does not add a persistence layer, a new screen, a new state machine, app-level TTS, GPS, live tracking, or fabricated production data.

**If the product owner prefers a minimum-change package**, it would be A8-A, N1-A, N2-A, N3-context, N4-A, N5-A. That package is internally consistent only if the specification explicitly accepts the arrival-language inconsistency, removes or qualifies the no-arrival acceptance criterion, and documents the unresolved accessibility policy for non-TalkBack services. It is not recommended because it leaves known semantic and accessibility debt.

**Approval gate:** v1.3 should be approved only after A8, N1, N2, N3, N4, N5, P1-4, and P1-5 are recorded as explicit decisions, the consolidated document is version-controlled, and TC-11/TC-09 acceptance text is updated to match.

No files, strings, source code, tests, or project artifacts were modified.
# VoiceNavigator — UI/UX Design Specification v1.2

**Revision:** Process recreation — screen/state reconciliation

**Status:** Revision package for review. No implementation performed. No source-code, Python-engine, or campus-data changes.

**Authority:** v1.1 remains authoritative for every section not replaced below. This revision replaces Section 5.3, adds Section 5.4, and updates the affected screen preconditions, state rules, acceptance criteria, assumptions, and approval status.

**Core principle:** A restored screen identifier is a hint, not a guarantee that the journey can be restored. Process recreation remains best-effort.

---

## Revision summary — substantive correction C7

| ID | Correction | Sections affected |
|---|---|---|
| **C7** | **Process-recreation reconciliation.** Added a validation gate and reconciliation rules that reconcile the restored `VoiceNavScreen` with the actual `JourneyState` after initialization. Guidance is never rendered without valid, non-empty steps; route confirmation is never shown as READY without re-verification; missing state falls back to the nearest valid screen in the existing six-screen flow. No new state machine, persistence layer, or screen enum value. | 5.3, 5.4, 6.1–6.6, 7, 10, 11, 12 |

**Unchanged in v1.2:** TC-04, TC-09, no-TTS, no fabricated distance/route time/safety claims, six-screen scope, existing architecture, and all v1.1 design decisions not explicitly replaced here.

---

## 1. Replacement for Section 5.3 — State restoration boundaries

### 5.3 State restoration — clarified and bounded

State restoration is limited to what the existing `CampusNavApp` / `JourneyViewModel` architecture and Android saved-state mechanisms support. **No database, DataStore, Room, or custom persistence layer is introduced for UI state or journey state.**

| Situation | What is retained | What is not promised |
|---|---|---|
| **Configuration change** (rotation, window resize) | `JourneyViewModel` survives. Route, steps, step index, origin, destination, and loading state remain in memory. `rememberSaveable` restores `currentScreen`, `listPickerTarget`, picker search/selection, and confirmation state. | Nothing beyond the current in-memory state. |
| **Android process recreation with saved instance state** | Android may restore `rememberSaveable` UI state: the screen identifier, picker target, search, and confirmation selection. The ViewModel is recreated; `loadCampus()` runs again. | **Exact route/step/journey restoration is not promised.** The route may be absent, recalculated, or unavailable. A restored screen identifier does not guarantee a restored journey. |
| **Backgrounding without process death** | ViewModel and UI state remain in memory. | No guarantee if Android later kills the process. |
| **Force-stop or app-data clearing** | No restoration. The app starts at `ORIGIN_VOICE` with fresh state. | Any previous route, search, screen, or step is lost. This is expected, not a failure. |

### 5.3.1 Implementation boundary [U]

- Replace non-saveable `remember` for `currentScreen`, `listPickerTarget`, and picker search/selection with `rememberSaveable` or equivalent saved instance state.
- Keep `JourneyViewModel` as the source of route/step state for configuration changes.
- Do not persist route data solely to satisfy a restored screen.
- Do not add a database or persistence layer.
- If exact route restoration after process death becomes a product requirement later, that is a separate product decision, not part of this specification.

### 5.3.2 Acceptance distinction

- **Rotation:** must preserve the current screen and relevant in-memory state.
- **Process recreation with saved instance state:** must reconcile the restored screen with actual `JourneyState`; route/step restoration is best-effort.
- **Force-stop/app-data clearing:** must start fresh at origin; do not mark that as a defect.

---

## 2. New Section 5.4 — Process-recreation reconciliation

### 5.4.1 Non-negotiable rules

1. **Never render a guidance screen without valid, non-empty route steps.**
2. **Never render route confirmation as READY unless readiness is re-verified after initialization.**
3. **Reconcile the restored screen with the actual `JourneyState` after initialization.**
4. **If the required state cannot be reconstructed, return to the nearest valid screen in the existing six-screen flow.**
5. **Do not invent origin, destination, route, step, distance, or progress data to satisfy a restored screen.**
6. **Use only the existing `VoiceNavScreen` and `JourneyViewModel` architecture. No new state machine, no new persistence layer, no new screen enum value.**

### 5.4.2 Initialization gate

A restored non-origin screen must not be rendered before the journey state is initialized.

- While `JourneyState.engineStatus == STARTING`, show a transient **restoration surface**:
  - App background from the active theme.
  - Centered 20dp progress indicator.
  - Existing `loading` string: “Đang tải…”.
  - No guidance, no required-route content, no READY status.
  - Polite live region, announced once.
- The restoration surface is a UI branch inside `CampusNavApp`, **not** a seventh `VoiceNavScreen` value.
- If the restored screen is `ORIGIN_VOICE`, render origin directly; it already handles engine loading/error and is always valid.
- After `engineStatus` becomes `READY`, `ERROR`, or `UNAVAILABLE`, run reconciliation once.
- If engine status is `ERROR` or `UNAVAILABLE`, reconcile to `ORIGIN_VOICE` with the existing error/retry state. Do not render confirmation or guidance.
- System back during the restoration surface returns to `ORIGIN_VOICE`; never to an invalid screen.
- Do not wait indefinitely for a route calculation to restore guidance. Use the state available at reconciliation time.

### 5.4.3 Validity predicates from existing state

These are derived from existing `JourneyState` fields; no new data is introduced.

| Predicate | Definition |
|---|---|
| `hasOrigin` | `originId != null` and `originPoi != null` |
| `hasDestination` | `destinationId != null` and `destinationPoi != null` |
| `hasRoute` | `route != null`, `route.ok`, and route endpoints match current `originId` / `destinationId` |
| `hasSteps` | `hasRoute`, `route.steps.isNotEmpty()`, and every step has a non-blank `instructionVi` |
| `isReady` | `routeReadiness == RouteReadiness.READY` |
| `isCompleted` | existing `JourneyState.isJourneyCompleted` |

### 5.4.4 Screen preconditions and fallback

| Restored screen | Required state | If invalid or missing | Notes |
|---|---|---|---|
| **`ORIGIN_VOICE`** | None | — | Always structurally valid. Render its existing loading/error state if needed. |
| **`DESTINATION_VOICE`** | `hasOrigin` | `ORIGIN_VOICE` | Do not render destination selection without a valid origin. TC-04 still applies: origin is not displayed or announced. |
| **`LOCATION_LIST`** | Target `ORIGIN`: always structurally valid. Target `DESTINATION`: `hasOrigin`. | Target `DESTINATION` without origin → `ORIGIN_VOICE`. | For origin target, keep the picker and render loading/error/empty/retry. Do not fall back merely because POIs are still loading. |
| **`ROUTE_CONFIRMATION`** | `hasOrigin` and `hasDestination` | `DESTINATION_VOICE` if `hasOrigin`; otherwise `ORIGIN_VOICE` | Route readiness is **not** required to render, but must be re-verified. Render the actual `IDLE` / `LOADING` / `READY` / `FAILED` / `EMPTY` / `INVALID` state. Start is enabled only if `isReady && canEnterGuidance()`. |
| **`STEP_GUIDANCE`** | `hasSteps` and `isReady` | `ROUTE_CONFIRMATION` if `hasOrigin && hasDestination`; otherwise `DESTINATION_VOICE` if `hasOrigin`; otherwise `ORIGIN_VOICE` | Never render guidance with an empty, blank, stale, failed, or loading route. Do not auto-return to guidance after fallback. |
| **`JOURNEY_COMPLETE`** | `hasSteps`, `isReady`, `isCompleted`, and `destinationPoi != null` | `ROUTE_CONFIRMATION` if `hasOrigin && hasDestination`; otherwise `DESTINATION_VOICE` if `hasOrigin`; otherwise `ORIGIN_VOICE` | Never render completion with a placeholder destination, `totalSteps = 0`, or an uncompleted route. Do not auto-enter guidance. |
| **Unknown / null saved screen** | — | `ORIGIN_VOICE` | Fresh-start behavior. |

### 5.4.5 Fallback precedence

Reconciliation may keep the restored screen or move **backward** to the nearest valid screen. It must never move forward to a later screen.

```text
STEP_GUIDANCE invalid
  → ROUTE_CONFIRMATION (origin + destination exist)
  → DESTINATION_VOICE (origin exists)
  → ORIGIN_VOICE

JOURNEY_COMPLETE invalid
  → ROUTE_CONFIRMATION (origin + destination exist)
  → DESTINATION_VOICE (origin exists)
  → ORIGIN_VOICE

ROUTE_CONFIRMATION invalid
  → DESTINATION_VOICE (origin exists)
  → ORIGIN_VOICE

DESTINATION_VOICE invalid
  → ORIGIN_VOICE

LOCATION_LIST destination-target invalid
  → ORIGIN_VOICE

LOCATION_LIST origin-target
  → keep picker; show loading/error/empty/retry

Unknown / null
  → ORIGIN_VOICE
```

**Example outcomes**

- Restored to guidance, no route → route confirmation, not guidance.
- Restored to guidance, route still loading → route confirmation with its loading state.
- Restored to guidance, route failed/empty/invalid → route confirmation with failure/recovery.
- Restored to completion, route not completed → route confirmation.
- Restored to confirmation, destination missing → destination screen.
- Restored to destination, origin missing → origin screen.
- Restored to destination picker, origin missing → origin screen.
- Restored to origin picker with no data → picker loading/error/retry.
- Engine unavailable at initialization → origin screen with retry.

### 5.4.6 Route readiness re-verification

- **Do not restore a saved READY boolean.** There is no persisted readiness flag.
- On reconciliation, route confirmation reads the current `JourneyState.routeReadiness`.
- The START action is enabled only when:
  - `routeReadiness == READY`
  - `hasUsableRoute`
  - `canEnterGuidance()` returns true immediately before transition.
- If the route was READY before process death but is now `IDLE`, `LOADING`, `FAILED`, `EMPTY`, or `INVALID`, render that actual state.
- The existing route-calculation effect may recalculate when endpoints are valid. Do not force READY and do not fabricate a route.
- Do not auto-enter guidance from a restored confirmation. The user must press START after readiness is verified.

### 5.4.7 Step and step-index validation

- Guidance requires `hasSteps` and `isReady`.
- If `currentStepIndex` is outside `0..steps.lastIndex`, clamp it to a valid index; use `0` if the value is invalid or missing. Clamping is a safe correction, not invented data.
- If any step has a blank `instructionVi`, the guidance screen is invalid; fall back.
- If the route endpoints do not match the current origin/destination, the route is stale; fall back.
- Never render an empty step list, a placeholder step, or a fabricated progress fraction.
- `StepGuidanceScreen`’s existing defensive `GuidanceUnavailableScreen` remains a final safety net, but reconciliation should prevent reaching it.

### 5.4.8 Completion validation

- Completion requires `isCompleted` from existing `JourneyState`: valid route, non-empty steps, current step at the last index, and the last step is the arrival cue.
- `destinationPoi` must be non-null.
- `totalSteps` must be greater than zero.
- If any condition fails, fall back to route confirmation.
- Do not render `"Điểm đến"` as a placeholder destination.
- Do not render “Bạn đã xem hết 0 bước…”.
- Do not infer completion from a restored screen identifier alone.

### 5.4.9 No invented data — explicit prohibitions

- Do not auto-select an origin or destination.
- Do not create an empty `RouteResultDto`.
- Do not create blank steps or a synthetic step index.
- Do not set `routeReadiness = READY` locally.
- Do not use `"Điểm đến"` or any placeholder name to satisfy completion/guidance.
- Do not use `totalSteps = 0` as a valid completion summary.
- Do not restore route data from a database or file.
- Do not display distance, route time, ETA, or safety certification.

### 5.4.10 Architecture constraints

- Reconciliation lives inside the existing `CampusNavApp` flow, using the existing `VoiceNavScreen` values and `JourneyViewModel` / `JourneyState`.
- The transient restoration surface is a UI branch, **not** a new `VoiceNavScreen` value.
- No new state machine. Reconciliation is a validation rule applied after initialization.
- No new persistence layer. No database, DataStore, Room, or file cache for UI state.
- A one-time post-initialization reconciliation is sufficient. Subsequent navigation uses existing screen transitions and back behavior.
- If the user interacts after reconciliation, normal flow rules apply; do not continuously redirect the user.

### 5.4.11 User-visible restoration behavior

- No flash of guidance or READY confirmation before reconciliation.
- Restoration surface uses the existing loading string, not a new error message.
- If reconciliation falls back, the destination screen or origin screen appears with its normal state; do not announce “restoration failed” unless the underlying engine error requires it.
- System back on the restoration surface goes to origin.
- Force-stop/data clearing starts at origin without a restoration attempt.

### 5.4.12 Reconciliation acceptance summary

- [ ] A restored guidance screen is never shown unless `hasSteps && isReady`.
- [ ] A restored confirmation screen never shows READY unless readiness is re-verified.
- [ ] Reconciliation runs after initialization, not before.
- [ ] Invalid restored state falls back to the nearest valid screen.
- [ ] No origin/destination/route/step data is invented.
- [ ] No new `VoiceNavScreen` values, state machine, or persistence layer.
- [ ] Process recreation remains best-effort; a restored screen identifier is not a journey guarantee.

---

## 3. Screen-specific updates

These additions replace the corresponding “restoration” content in v1.1 Sections 6.1–6.6. All other screen content remains unchanged.

### 3.1 Origin voice input — `ORIGIN_VOICE`

**Restoration precondition:** None. Always valid.

**Behavior**
- Render origin directly after process recreation; it already handles engine loading/error/retry.
- If engine fails, keep origin with its existing error/retry state.
- Do not invent an origin.

**Added acceptance**
- [ ] Restored origin is always valid.
- [ ] Engine error on restore shows retry, not a blank or invalid screen.
- [ ] No placeholder origin is created.

### 3.2 Destination voice input — `DESTINATION_VOICE`

**Restoration precondition:** `hasOrigin`.

**Fallback:** `ORIGIN_VOICE` if origin is missing.

**Behavior**
- If origin exists, render destination normally.
- TC-04 remains unchanged: origin is not displayed or announced.
- If origin is missing, fall back to origin.

**Added acceptance**
- [ ] Restored destination without origin goes to origin.
- [ ] Origin remains unannounced on the destination screen. **[E]**
- [ ] No invented origin is used to satisfy the restored screen.

### 3.3 Location picker — `LOCATION_LIST`

**Restoration precondition:**
- Target `ORIGIN`: always structurally valid.
- Target `DESTINATION`: `hasOrigin`.

**Fallback:**
- Destination target without origin → `ORIGIN_VOICE`.
- Origin target → keep picker and render loading/error/empty/retry.

**Behavior**
- Do not flash an empty list before data initialization.
- If POIs are unavailable, show the picker’s existing loading/error/retry state.
- Do not invent a destination target or origin.

**Added acceptance**
- [ ] Restored origin picker is valid and shows loading/error/empty correctly.
- [ ] Restored destination picker without origin goes to origin.
- [ ] No empty-list flash before initialization completes.
- [ ] No placeholder POIs are created.

### 3.4 Route confirmation — `ROUTE_CONFIRMATION`

**Restoration precondition:** `hasOrigin && hasDestination`.

**Fallback:** `DESTINATION_VOICE` if origin exists; otherwise `ORIGIN_VOICE`.

**Behavior**
- Route readiness is re-read from `JourneyState`; no saved READY flag.
- Render the actual readiness state: `IDLE`, `LOADING`, `READY`, `FAILED`, `EMPTY`, `INVALID`.
- Start is enabled only when `isReady && canEnterGuidance()`.
- Do not auto-enter guidance.
- If the route is recalibrating, show loading; do not force ready.

**Added acceptance**
- [ ] Restored confirmation never shows READY without re-verification.
- [ ] Start is disabled unless readiness and `canEnterGuidance()` pass.
- [ ] Missing destination falls back to destination.
- [ ] Missing origin falls back to origin.
- [ ] No route data is invented to enable Start.

### 3.5 Step guidance — `STEP_GUIDANCE`

**Restoration precondition:** `hasSteps && isReady`.

**Fallback:** `ROUTE_CONFIRMATION` if origin+destination exist; otherwise `DESTINATION_VOICE` if origin exists; otherwise `ORIGIN_VOICE`.

**Behavior**
- Never render guidance with empty, blank, failed, stale, or loading steps.
- Do not wait for a route calculation to restore guidance; use the state at reconciliation time.
- If valid, clamp `currentStepIndex`; otherwise fall back.
- Do not auto-return to guidance after a fallback.
- Do not fabricate a step or progress fraction.

**Added acceptance**
- [ ] Guidance is never rendered without valid non-empty steps.
- [ ] Guidance is never rendered with a failed/empty/stale/loading route.
- [ ] Restored guidance with missing route goes to confirmation, not a fake 1/1.
- [ ] Invalid step index is clamped, not fabricated.
- [ ] No placeholder instruction or landmark is created.

### 3.6 Journey complete — `JOURNEY_COMPLETE`

**Restoration precondition:** `hasSteps && isReady && isCompleted && destinationPoi != null`.

**Fallback:** `ROUTE_CONFIRMATION` if origin+destination exist; otherwise `DESTINATION_VOICE` if origin exists; otherwise `ORIGIN_VOICE`.

**Behavior**
- Do not render completion from a screen identifier alone.
- Do not render with a placeholder destination or zero steps.
- If the route is valid but not completed, fall back to confirmation; do not auto-enter guidance.
- Completion copy remains the approved string unless A8 is approved.

**Added acceptance**
- [ ] Completion is never rendered with `totalSteps = 0`.
- [ ] Completion is never rendered with a placeholder destination.
- [ ] Completion requires `isCompleted` from actual state.
- [ ] Restored completion without a completed route goes to confirmation.
- [ ] No fabricated arrival or step count.

---

## 4. Updates to Section 7 — State table additions

Add these rows to the v1.1 state table:

| State | Trigger | Visual | Copy | TalkBack / action |
|---|---|---|---|---|
| **Restoration pending** | Saved screen restored; initialization still running | Neutral themed background; 20dp spinner | Existing `loading` (“Đang tải…”) | Polite live region once; system back → origin; no guidance/READY |
| **Restored screen invalid** | Reconciliation finds missing origin/destination/route/steps | Nearest valid screen with its normal state | Normal screen copy | No “restoration failed” announcement unless engine error requires it |
| **Restored confirmation, unverified route** | Confirmation restored; route not yet verified | Actual `IDLE`/`LOADING`/`FAILED`/`EMPTY`/`INVALID` state | Existing route status strings | Start disabled; no READY announcement |
| **Restored guidance, invalid steps** | Guidance restored; steps empty/blank/stale/loading | Route confirmation fallback | Normal confirmation state | User may start guidance only after readiness |
| **Restored completion, invalid state** | Completion restored; `isCompleted` false or destination missing | Route confirmation fallback | Normal confirmation state | No placeholder completion |

**State rules additions**
- A restored screen identifier is not proof of a valid journey.
- Never restore READY or completion as a boolean UI state.
- Reconciliation happens after initialization, not before.
- No state is invented to satisfy a restored screen.
- Process recreation is best-effort; force-stop starts fresh.

---

## 5. Updates to Section 10 — Acceptance criteria

Add these to the cross-screen release gates in v1.1 Section 10.1:

### 5.1 Process-recreation gates

- [ ] After process recreation, no guidance screen is rendered unless `hasSteps` and `isReady` are true.
- [ ] After process recreation, route confirmation never displays READY unless `routeReadiness == READY` and `canEnterGuidance()` passes.
- [ ] Reconciliation runs after initialization; the app does not render guidance or required-route content while initialization is pending.
- [ ] A restored screen with missing required state falls back to the nearest valid screen in the existing six-screen flow.
- [ ] No origin, destination, route, step, distance, or progress data is invented to satisfy a restored screen.
- [ ] No new `VoiceNavScreen` value is added for loading or reconciliation.
- [ ] No database, DataStore, Room, or new persistence layer is introduced.
- [ ] Process recreation remains best-effort; a restored screen identifier does not guarantee a restored journey.
- [ ] Force-stop/app-data clearing starts at origin; this is expected.
- [ ] System back during the restoration surface goes to origin, not an invalid screen.
- [ ] No flash of guidance, READY confirmation, or placeholder completion before reconciliation.

### 5.2 TC-09 remains unchanged

- [ ] TalkBack ON: Previous/Next controls are available.
- [ ] TalkBack OFF: bottom controls are hidden; swipe navigation and visible hint remain.
- [ ] Reconciliation does not change TC-09 behavior.
- [ ] A1 remains pending; always-visible controls are not baseline.

### 5.3 TC-04 remains unchanged

- [ ] The destination screen does not display or announce the origin.
- [ ] Reconciliation does not introduce an origin recap.

---

## 6. Updates to Section 11 — Assumptions and verification

Add these rows:

| Assumption | Risk | Verification |
|---|---|---|
| Saved instance state may or may not be delivered | Restoration may start fresh | Test rotation, background process death with saved state, and force-stop separately. |
| JourneyState may be recreated empty after process death | Restored guidance/completion may be invalid | Verify reconciliation for each screen with missing route/endpoints/steps. |
| Initial route calculation may still be running at reconciliation | Guidance could be restored too early | Reconcile once; if route not valid/ready, fall back to confirmation. Do not wait for guidance restoration. |
| Saved `currentStepIndex` may be out of bounds | Invalid step display | Clamp to `0..lastIndex`; if steps are empty, fall back. |
| User may press back during the restoration surface | Invalid screen exposure | Route back to origin; no invalid screen. |
| Engine error during restoration | Confirmation/guidance cannot be valid | Fall back to origin with existing retry. |
| Saved state bundle size | Large state may not restore | Save only screen/picker/search identifiers; do not persist route data. |
| Reconciliation flash | User may see an invalid screen briefly | Gate before first render; verify no guidance/READY flash. |

**Verification matrix**

1. Rotation on each screen: screen and in-memory state preserved.
2. Process recreation with saved instance state:
   - Restore to origin → valid.
   - Restore to destination without origin → origin.
   - Restore to destination picker without origin → origin.
   - Restore to confirmation without endpoints → destination/origin.
   - Restore to confirmation with endpoints but no route → loading/error, Start disabled.
   - Restore to guidance without route → confirmation.
   - Restore to guidance with route but blank steps → confirmation.
   - Restore to completion without completed route → confirmation.
3. Force-stop: fresh origin.
4. TalkBack ON/OFF: TC-09 preserved.
5. No new `VoiceNavScreen` values.
6. No persistence layer.

---

## 7. Updates to Section 12 — Approval status

### 7.1 New approved requirement

| ID | Requirement | Status |
|---|---|---|
| **E12** | Process recreation is best-effort; a restored screen identifier does not guarantee a restored journey. Reconciliation uses existing `VoiceNavScreen` and `JourneyViewModel` architecture; no new state machine or persistence layer. | **Approved requirement from this review** |

### 7.2 New required corrections

| ID | Correction | Status |
|---|---|---|
| **R11** | Process-recreation reconciliation validation: no guidance without valid steps; no READY without re-verification; nearest-valid-screen fallback; no invented data. | **Required correction** |
| **R12** | Restoration loading gate: no invalid guidance/READY screen before initialization; neutral loading surface; system back to origin. | **Required correction** |

### 7.3 Unchanged approval items

- **A1** always-visible guidance controls: still **pending**; TC-09 remains baseline.
- **A2** origin recap: still **rejected**; TC-04 remains unchanged.
- **A3** completion differentiation: still **pending**; baseline keeps both actions.
- **A4** settings action: still **pending**; baseline keeps message/list fallback.
- **A5** Be Vietnam Pro: still **pending**; baseline uses system sans.
- **A6** step count on confirmation: still **pending**; baseline omits it.
- **A7** light-default theme: still **pending**; baseline does not change current default-theme behavior.
- **A8** rehearsal copy alignment: still **pending**; baseline keeps approved strings.

---

## 8. Merge map for the full v1.2 document

| v1.1 section | v1.2 action |
|---|---|
| Header and revision summary | Replace with v1.2 header and C7 summary. |
| 0.1 Product definition | Unchanged. |
| 0.2 Mandatory constraints | Add E12 and the process-recreation restriction. |
| 0.3 Evidence/approval legend | Unchanged, except add E12/R11/R12 references. |
| 0.4 Documentation cross-check | Add the reconciliation cross-check rows. |
| 0.5 Out of scope | Add “no persistence layer for UI state.” |
| 1. Design rationale | Unchanged. |
| 2. Color tokens | Unchanged. |
| 3. Typography/spacing | Unchanged. |
| 4. Components | Add the restoration-loading surface as a UI branch, not a component. |
| 5.1–5.2 Navigation/back | Unchanged. |
| 5.3 State restoration | **Replace with Section 1 above.** |
| 5.4 Process-recreation reconciliation | **New; insert Section 2 above.** |
| 6.1–6.6 Screens | **Apply the restoration preconditions and added acceptance in Section 3 above.** All other screen content unchanged. |
| 7. States | **Add the rows/rules in Section 4 above.** |
| 8. TalkBack | Unchanged, except add restoration-surface announcement rules and TC-09 confirmation. |
| 9. Responsive/large font | Unchanged. |
| 10. Acceptance criteria | **Add the gates in Section 5 above.** |
| 11. Assumptions | **Add the rows/matrix in Section 6 above.** |
| 12. Approval status | **Add E12, R11, R12; keep A1–A8 statuses unchanged.** |
| 13. Final statement | Update to reference v1.2 and best-effort process recreation. |

---

**Final status:** This is the complete v1.2 revision package for process-recreation reconciliation. All v1.1 content not explicitly replaced remains in force. No implementation has been performed, and no source code, Python engine, or campus data has been modified.
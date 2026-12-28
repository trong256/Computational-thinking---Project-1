# VoiceNavigator — UI/UX Design Specification v1.1

**Status:** Revised for review and approval. No implementation performed. No source-code or data files modified.

**Supersedes:** v1.0.

**Product scope:** Stationary pre-trip campus route rehearsal. This is **not** live navigation, real-time location tracking, or in-motion guidance.

**Approved visual direction:** Campus Signage as the primary visual language, Night Navigator for the dark theme, and Landmark Companion for landmark-focused guidance cards.

**Approval note:** The visual direction is approved by the design review. Items A1 and A3–A8 remain **recommendations pending product-owner approval**. A2 is rejected because it conflicts with an approved requirement. TC-04 and TC-09 remain unchanged.

---

## Revision summary — substantive corrections in v1.1

| ID | Correction | Sections affected |
|---|---|---|
| **C1** | **Corrected the product definition.** Replaced the live-navigation thesis with the approved stationary pre-trip rehearsal definition. Removed “while walking,” “outdoor-readable” as a live-use claim, “glanceable in motion,” and other wording that implied real-time location or in-motion guidance. | Header, 0.1, 0.2, 0.5, 1.1, 1.2, 6.5, 7, 9, 10, 11 |
| **C2** | **Clarified state restoration.** Separated configuration changes, Android process recreation with saved instance state, and force-stop/app-data clearing. Removed the broad promise that all state survives backgrounding/process death. No database or persistence layer is proposed. | 5.3, 6.1, 6.2, 6.3, 6.4, 6.5, 7, 10.1, 11 |
| **C3** | **Resolved the TC-09 contradiction.** Preserved the approved behavior exactly: TalkBack ON → Previous/Next available; TalkBack OFF → bottom controls hidden, swipe navigation and visible hint preserved. Rewrote cross-screen acceptance so it no longer implies that swipe navigation must be removed. | 0.3, 8.1, 8.2, 10.1, 10.2, 12 |
| **C4** | **Clarified approval status.** A1 and A3–A7 are recommendations, not approved requirements. A4–A7 are not silently treated as approved. TC-04 and TC-09 remain unchanged. Added explicit status tables for existing requirements, approved direction, recommendations, required corrections, and rejected items. | 0.3, 6.1–6.6, 10, 12 |
| **C5** | **Removed production distance claims.** Production surveyed mode shows no distance. No “0 m,” no derived metric, no route time. Synthetic metric fixtures are test-only and must not be presented as product information. Step count remains a pending recommendation (A6), not baseline. | 1.4, 4.3, 6.4, 6.5, 7, 10.1, 11, 12 |
| **C6** | **Terminology and copy alignment.** Replaced “live flow/live screens” with “current/reachable flow.” Added a pending copy-alignment recommendation for existing strings that could imply live location or arrival (“Bạn đang ở đâu?”, “Bạn đã đến đích”). Baseline keeps approved strings because TC-01/TC-11 reference them. | 0.1, 0.3, 1.1, 6.1, 6.6, 11, 12 |

---

## 0. Guardrails, scope, and evidence

### 0.1 Product definition — critical correction

> **The product helps users rehearse a campus route before starting their journey, guiding them through a sequence of navigation instructions and recognizable landmarks from a known origin to a named destination.**

The application is used **while stationary, before travel**. It does not determine the user’s current location, track movement, or provide in-motion guidance.

Implications for the entire specification:

- **Origin is selected by the user**, not detected. “Known origin” means a user-chosen campus place.
- **Destination is selected by the user**, not inferred.
- **Guidance means rehearsal**: a sequence of instructions and landmarks the user can review before starting the journey.
- The app does not provide “you are here,” live progress, ETA, route time, turn-now prompts, GPS, compass tracking, or real-time rerouting.
- The step-progress indicator is a **rehearsal progress indicator**, not live positional progress.
- The route may later be walked by the user, but the rehearsal does not certify the route for real-world walking. The existing safety note remains relevant.
- All new copy must use rehearsal language: “xem lại lộ trình,” “các bước,” “mốc nhận diện,” “chuẩn bị trước khi đi.” Avoid “đang đi,” “tiếp tục đi,” “rẽ ngay,” “bạn đang ở đây,” and ETA language.

**Copy alignment — recommended, pending A8.** Several approved strings could imply live location or actual arrival:

| Existing string | Literal implication | Recommended rehearsal alternative | Status |
|---|---|---|---|
| `where_are_you` — “Bạn đang ở đâu?” | “Where are you now?” could imply location detection | “Bạn sẽ bắt đầu ở đâu?” | **Pending A8.** Baseline keeps the approved string because TC-01 references it. |
| `journey_completed_title` — “Bạn đã đến đích” | “You have arrived” implies actual arrival | “Bạn đã hoàn thành lộ trình” or “Bạn đã xem hết các bước” | **Pending A8.** Baseline keeps the approved string because TC-11 references it. |
| `journey_arrival_heading` / `journey_arrival_message` | Actual arrival | “Hoàn thành lộ trình” / “Bạn đã xem hết lộ trình đến %1$s” | **Pending A8.** Used in the unreachable `StepControls` path; do not silently change. |
| “Đang tìm tuyến đường…” | Fine; route calculation, not movement | Keep | Approved. |
| “Hướng dẫn” / “Bước tiếp theo” | Fine; rehearsal sequence | Keep | Approved. |
| “Không dùng cho đi bộ thực tế…” | Warns against treating rehearsal data as verified live guidance | Keep | Approved safety note. |

**Rule:** Do not change approved strings in the baseline. Copy changes are recommendations and must be approved because they affect TC-01, TC-11, or documented test expectations.

### 0.2 Mandatory constraints

| Constraint | Specification response |
|---|---|
| Preserve existing architecture | Keep `CampusNavApp`, the `VoiceNavScreen` enum, `JourneyViewModel`, `JourneyState`, Compose UI, and the Python engine. No Navigation Compose, no new modules, no new state machine, no database. |
| Preserve Screen-Reader-Native TalkBack | All changes remain in Compose semantics, pane titles, headings, live regions, and custom actions. |
| No application-level TTS | No spoken output is added. TalkBack remains the only audio channel. |
| No new product functionality | No map, GPS, live location, route preferences, accounts, notifications, analytics, offline downloads, or new screens. |
| No source-code modification | This document is a specification only. |
| No changes to Python engine or campus data | Routing, instructions, provenance, and surveyed/synthetic separation are untouched. |
| Preserve project scope and approved requirements | Six screens, TC-04, TC-09, no-TTS, no fabricated distances, and approved TalkBack behavior remain unchanged. |
| No invented distance, route time, safety claims, or geography | Production surveyed mode shows no distance. No ETA, route time, “safest route,” or geographic decoration. |
| Stationary pre-trip rehearsal only | No live-location or in-motion-guidance language or behavior. |

### 0.3 Evidence and approval legend

| Tag | Meaning |
|---|---|
| **[E]** | **Approved existing requirement** — already in code/docs; preserve. |
| **[V]** | **Approved visual direction** — appearance only; no behavior or data change. |
| **[U]** | **Required correction** — accessibility, consistency, or state handling; no new product capability. |
| **[R]** | **Recommendation pending product-owner approval** — not baseline until approved. |
| **[X]** | **Rejected/excluded** — conflicts with approved requirements or is out of scope. |
| **[A]** | **Unverified assumption** — requires rendering, device, or TalkBack verification. |

**TC-04 and TC-09 are unchanged in v1.1.** Any proposal that would change them is explicitly marked and is not part of the baseline.

### 0.4 Documentation cross-check

Authority used:

- `docs/talkback-phase-2-independent-review.md` — TC-01–TC-12, TalkBack behavior, no-TTS requirement.
- `docs/map-data-update-report.md` — surveyed data, zero fabricated distances, `total_distance_m = 0.0`.
- `docs/map-branch-validation-report.md` — READY/NEEDS_SURVEY/REJECTED branches, 18 nodes, 20 edges.
- `docs/map-data-schema.md` — provenance separation, `length_m: null`, no synthetic fallback.
- `android/README.md` and root `README.md` — architecture and scope.
- `0. Project 1/docs/branding/Main.dc.html` — cobalt/navy/ice-blue brand palette and Be Vietnam Pro.

| Proposed change | Cross-check result | Status |
|---|---|---|
| Stationary pre-trip rehearsal thesis | Aligns with product purpose; corrects v1.0’s live-navigation implication | **Required correction** |
| Campus Signage light visual language | Brand sheet is light; prior review mentions proper dark/light window background | **Approved visual direction** |
| Night Navigator dark theme | Preserves current dark palette and low-light intent | **Approved visual direction** |
| Landmark Companion cards | Uses existing `landmarkTexts`; no new data or imagery | **Approved visual direction** |
| TalkBack-native semantics | No TTS; existing live regions, pane titles, headings, custom actions remain | **Approved requirement** |
| Six screens only | No new destinations | **Approved requirement** |
| TC-04 origin not repeated | Approved | **Unchanged** |
| TC-09 TalkBack ON/OFF controls | Approved | **Unchanged** |
| No distance numbers in surveyed mode | Surveyed `total_distance_m = 0.0`; showing “0 m” would fabricate a measurement | **Required correction** |
| Step count on route confirmation | Uses `steps.size`; no metric fabrication | **Pending A6** |
| Provenance and safety banner | Existing strings and components; currently unused in the current flow | **Required correction** |
| Retry after data-load failure | `loadCampus()` and `EngineStatusCard` exist | **Required correction** |
| Visible back action | Same existing back behavior; new visual affordance | **Recommended correction** |
| State restoration via saved state | Android saved-state mechanisms only; no persistence layer | **Required correction** |
| Always-visible guidance controls | Conflicts with TC-09 | **Pending A1; baseline preserves TC-09** |
| Origin recap on destination screen | Conflicts with TC-04 | **Rejected A2** |
| App-level spoken guidance | Violates no-TTS constraint | **Rejected** |
| Route ribbon visual | Abstract progress only; not a geographic map | **Approved visual direction with constraint** |
| Completion action differentiation | Current actions have the same outcome | **Pending A3** |
| Header reset accessible | TC-12 expects reset from custom actions or header | **Required correction** |
| Radio-row selected state | Compose semantics correction | **Required correction** |
| Reduce Motion path | Accessibility correction | **Required correction** |
| Be Vietnam Pro font | Brand sheet uses it; asset approval needed | **Pending A5** |
| System-bar icon contrast | Current light-mode theme declares dark icons over a dark canvas | **Required correction** |
| Light-default behavior | Campus Signage direction is approved; default-theme decision is not | **Pending A7** |
| Rehearsal copy alignment | Existing strings imply location/arrival | **Pending A8** |

### 0.5 Out of scope

- Application-level TTS, recorded voice prompts, or spoken turn-by-turn.
- Live navigation, GPS, current-location detection, movement tracking, compass, live rerouting, ETA, or route time.
- New map view, map tiles, route geometry, or geographic decoration.
- New route preferences (avoid stairs, prefer ramps, shortest, etc.).
- New screens, tabs, drawer, onboarding, settings, accounts, notifications, analytics, or data switching.
- Changes to the Python routing engine, surveyed data, synthetic data, or route semantics.
- Full tablet/two-pane redesign. Compact phone is the supported baseline; medium and expanded widths must remain usable.
- iOS design. Android only.
- A persistence layer or database solely for UI state restoration.

---

## 1. Design rationale and visual identity

### 1.1 Rationale

The product’s one job is stated in Section 0.1: help the user **rehearse a campus route before starting their journey**, using a sequence of navigation instructions and recognizable landmarks from a user-selected origin to a user-selected destination.

The design must therefore be:

- **Rehearsable** — one instruction, one direction, one next action, reviewable at the user’s own pace.
- **Clear** — the user can understand the route sequence without needing to move, look up, or track a position.
- **Trustworthy** — provenance and safety are visible; the app never implies live verification.
- **TalkBack-native** — every visual decision has a semantic counterpart.
- **Legible** — high contrast, large type, restrained surfaces. This is legibility for review, not a claim of in-motion outdoor guidance.
- **Physically grounded** — the visual language comes from campus signage and landmarks, not from generic dark-tech UI.
- **Accessible** — text and meaning never depend on color; all states are labeled.

Campus Signage provides the daylight visual language. Night Navigator preserves the current low-light identity. Landmark Companion makes verified landmark text the anchor of the rehearsal rather than decoration.

### 1.2 Visual identity

| Attribute | Expression |
|---|---|
| **Clear** | One title per screen; one primary action; no competing accents. |
| **Calm** | Flat surfaces, strong typography, minimal shadows, no decorative gradients. |
| **Trustworthy** | Cobalt/navy brand, explicit origin/destination markers, visible provenance and safety. |
| **Local** | Vietnamese place names, campus zone names, building codes, verified landmark text. |
| **Tactile** | Large mic, 60dp controls, route ribbon, landmark card, restrained haptics. |
| **Accessible** | Text and meaning never depend on color; all states are labeled. |
| **Stationary-first** | No live-location, movement, ETA, or in-motion guidance cues. |

**Signature:** the **route ribbon** — a continuous cobalt line that starts at the origin marker, becomes the step-progress track, and ends at the destination pin. It is an abstract rehearsal-progress motif, not a map. It appears on route confirmation and guidance and resolves into the completion seal.

**Secondary signature:** the large central microphone, with a static ring in idle and a controlled halo only while listening.

**Voice color rule:** cyan is reserved for the **listening/voice-active** state in the dark theme. In the light theme, the voice-active fill is cobalt. Cyan is not used for success, progress, selection, or general decoration.

### 1.3 What changes visually

- **[V]** Campus Signage light visual language and Night Navigator dark theme.
- **[V]** Brand cobalt `#1160E8`, navy `#0A2463`, and ice `#EEF3FB` in light mode.
- **[V]** Be Vietnam Pro for display and headings; system sans fallback. **[Pending A5]**
- **[V]** Route ribbon, landmark card emphasis, and clearer origin/destination markers.
- **[V]** One title per screen; remove the duplicate visual title on the voice screens.
- **[V]** Stronger 1dp control boundaries; no low-contrast outlines.

**A7 status:** Campus Signage is the approved visual language, but whether the product defaults to light or remains dark-only is **pending product-owner approval**. Until A7 is approved, do not change the current default-theme behavior in implementation.

### 1.4 What does not change

- **[E]** Voice recognition, Vietnamese matching, permission flow, and list fallback.
- **[E]** Route calculation, readiness gating, step progression, reset confirmation, and completion.
- **[E]** Six-screen hierarchy and manual screen-state model.
- **[E]** TalkBack-native behavior; no TTS.
- **[E]** Surveyed-data provenance and the prohibition on fabricated distances.
- **[E]** TC-04 and TC-09.
- **[E]** No live navigation, GPS, or location tracking.

---

## 2. Semantic color tokens

Colors are **roles**, not per-screen values. Raw hex values must not be used in UI code. Dynamic color remains **off** to preserve the brand.

### 2.1 Light theme — Campus Signage

| Token | Value | Usage | Contrast |
|---|---|---|---|
| `color.bg.canvas` | `#F8FAFD` | App background | — |
| `color.bg.surface` | `#FFFFFF` | Cards, fields, sheets | — |
| `color.bg.raised` | `#EEF3FB` | Grouped sections, secondary surfaces | — |
| `color.bg.overlay` | `#FFFFFF` | Dialog/sheet surface | — |
| `color.text.primary` | `#0A2463` | Headings, primary content | **13.89:1** on canvas; **14.53:1** on surface |
| `color.text.secondary` | `#3B4A6B` | Supporting text | **8.45:1** on canvas; **8.83:1** on surface |
| `color.text.tertiary` | `#5B6B8C` | Metadata, hints | **5.11:1** on canvas |
| `color.text.onPrimary` | `#FFFFFF` | Text on primary | **5.44:1** on primary |
| `color.border.strong` | `#74777F` | Input outlines, meaningful dividers | **4.28:1** on canvas; **4.48:1** on surface |
| `color.border.divider` | `#C4C6D0` | Decorative separators only | Not for control boundaries |
| `color.action.primary` | `#1160E8` | Primary buttons, active progress | **5.44:1** on white |
| `color.action.primaryPressed` | `#0A35A8` | Pressed primary | **10.06:1** on white |
| `color.action.disabledContainer` | `#E2E7F1` | Disabled button fill | — |
| `color.action.disabledContent` | `#6B7A90` | Disabled label | **3.52:1**; disabled exempt |
| `color.state.success` | `#006C50` | Origin, completion, success | **6.44:1** on white |
| `color.state.successContainer` | `#A4F2CE` | Success banner | — |
| `color.state.onSuccessContainer` | `#002116` | Text on success banner | **13.16:1** |
| `color.state.error` | `#BA1A1A` | Errors, destructive | **6.46:1** on white |
| `color.state.errorContainer` | `#FFDAD6` | Error banner | — |
| `color.state.onErrorContainer` | `#410002` | Text on error banner | **13.26:1** |
| `color.state.info` | `#0A35A8` | Informational status | **10.06:1** on white |
| `color.state.infoContainer` | `#DCE8FD` | Info banner | — |
| `color.state.onInfoContainer` | `#0A2463` | Text on info banner | **11.76:1** |
| `color.state.caution` | `#8A4B00` | Survey/safety caution, destination marker | **6.26:1** on `#FFF4E5` |
| `color.state.cautionContainer` | `#FFF4E5` | Caution banner | — |
| `color.state.onCautionContainer` | `#8A4B00` | Text on caution banner | **6.26:1** |
| `color.voice.active` | `#1160E8` | Mic listening fill | **5.44:1** on white |
| `color.voice.onActive` | `#FFFFFF` | Mic icon while listening | **5.44:1** |
| `color.route.origin` | `#006C50` | Origin marker | **6.44:1** |
| `color.route.destination` | `#8A4B00` | Destination marker | **6.26:1** |
| `color.route.progress` | `#1160E8` | Route ribbon and step progress | **5.44:1** |
| `color.focus.ring` | `#0A35A8` | Keyboard/switch focus | **10.06:1** |
| `color.scrim` | `#0A2463` at 32% | Dialog/sheet scrim | — |

### 2.2 Dark theme — Night Navigator

| Token | Value | Usage | Contrast |
|---|---|---|---|
| `color.bg.canvas` | `#071120` | App background | — |
| `color.bg.surface` | `#112438` | Cards, fields, sheets | — |
| `color.bg.raised` | `#19324D` | Raised surfaces | — |
| `color.bg.overlay` | `#0B1B2E` | Dialog/sheet surface | — |
| `color.text.primary` | `#F3F7FF` | Headings, primary content | **17.62:1** on canvas; **14.67:1** on surface |
| `color.text.secondary` | `#AEC1D6` | Supporting text | **10.27:1** on canvas; **8.55:1** on surface |
| `color.text.tertiary` | `#8FA6C2` | Metadata, hints | **7.57:1** on canvas; **6.30:1** on surface |
| `color.text.onPrimary` | `#062737` | Text on primary | **9.88:1** on primary |
| `color.border.strong` | `#7A8FA6` | Input outlines, meaningful dividers | **5.68:1** on canvas; **4.73:1** on surface |
| `color.border.divider` | `#354C65` | Decorative separators only | Not for control boundaries |
| `color.action.primary` | `#76DDF0` | Primary buttons, active progress | **12.05:1** on canvas; **10.03:1** on surface |
| `color.action.primaryPressed` | `#9BE7F5` | Pressed primary | **13.64:1** on canvas |
| `color.action.disabledContainer` | `#19324D` | Disabled button fill | — |
| `color.action.disabledContent` | `#70839A` | Disabled label | **3.37:1**; disabled exempt |
| `color.state.success` | `#88D5B3` | Origin, completion, success | **11.00:1** on canvas; **9.16:1** on surface |
| `color.state.successContainer` | `#00513B` | Success banner | — |
| `color.state.onSuccessContainer` | `#A4F2CE` | Text on success banner | **~10.8:1** |
| `color.state.error` | `#FFB4AB` | Errors, destructive | **11.14:1** on canvas |
| `color.state.errorContainer` | `#93000A` | Error banner | — |
| `color.state.onErrorContainer` | `#FFDAD6` | Text on error banner | **7.24:1** |
| `color.state.info` | `#8DBBFF` | Informational status | **9.63:1** on canvas; **8.01:1** on surface |
| `color.state.infoContainer` | `#0A35A8` | Info banner | — |
| `color.state.onInfoContainer` | `#DCE8FD` | Text on info banner | **8.15:1** |
| `color.state.caution` | `#FFB95C` | Survey/safety caution, destination marker | **11.12:1** on canvas; **9.26:1** on surface |
| `color.state.cautionContainer` | `#4A3100` | Caution banner | — |
| `color.state.onCautionContainer` | `#FFDDB0` | Text on caution banner | **9.37:1** |
| `color.voice.active` | `#76DDF0` | Mic listening fill | **12.05:1** |
| `color.voice.onActive` | `#062737` | Mic icon while listening | **9.88:1** |
| `color.route.origin` | `#88D5B3` | Origin marker | **11.00:1** |
| `color.route.destination` | `#FFB95C` | Destination marker | **11.12:1** |
| `color.route.progress` | `#76DDF0` | Route ribbon and step progress | **12.05:1** |
| `color.focus.ring` | `#76DDF0` | Keyboard/switch focus | **12.05:1** |
| `color.scrim` | `#000000` at 48% | Dialog/sheet scrim | — |

### 2.3 Color rules

- **Do not use `border.divider` for input outlines, focus rings, selected states, or button boundaries.** It is decorative only.
- **Status is never color-only.** Pair every state with text and/or an icon.
- **Origin/destination** use green/amber plus distinct pin shapes and labels. Do not rely on color alone.
- **Selected rows** use a 2dp primary border, a check icon, and “Đã chọn”.
- **Cyan** in dark mode is reserved for voice-active. In light mode, cobalt is the voice-active fill.
- **One primary action per screen.** Secondary actions use outline or text treatment.
- **Dynamic color remains off.** The brand must be stable across devices.
- **No color-coded route safety or accessibility claims.** Color roles describe UI state, not route certification.

---

## 3. Typography and spacing scales

### 3.1 Type family

- **Primary:** Be Vietnam Pro, weights 400/500/600/700. It supports Vietnamese diacritics and is the brand face in `Main.dc.html`. **[Pending A5]**
- **Fallback:** Android system sans (Roboto) if the font asset is not approved or unavailable.
- **Rule:** Do not mix families within a single role. Display/headings use Be Vietnam Pro; body/labels may use the same family or the system sans, but not both within one text block.
- **Numbers:** Use tabular figures for step counts and any changing numbers.

**A5 status:** Bundling the font is a visual recommendation pending product-owner approval. Baseline uses system sans until approved.

### 3.2 Type scale

| Role | Size / line height | Weight | Use |
|---|---|---|---|
| `type.display` | 36 / 44sp | Bold | Hero instruction in guidance |
| `type.headline` | 28 / 36sp | Bold | Screen hero title |
| `type.titleLarge` | 22 / 28sp | Semibold | App bar title, dialog title |
| `type.titleMedium` | 17 / 24sp | Semibold | Buttons, row titles, selector values |
| `type.bodyLarge` | 16 / 24sp | Regular | Primary reading text |
| `type.bodyMedium` | 14 / 20sp | Regular | Supporting text, errors |
| `type.labelLarge` | 14 / 20sp | Semibold | Control labels, progress |
| `type.labelMedium` | 12 / 16sp | Medium | Metadata, chips, overlines |
| `type.labelSmall` | 11 / 16sp | Medium | Non-essential metadata only |

**Rules**
- Body text is 16sp; never place essential information at 11–12sp.
- No `maxLines = 1` on essential labels, buttons, headings, or POI names.
- Allow 2–3 lines for titles and buttons; rows grow vertically.
- All text uses `sp`; no fixed `dp` text sizes.
- Uppercase only for short overlines, never for instructions or errors. Prefer sentence case.
- At 200% font scale, all roles scale; layout reflows rather than truncates.

### 3.3 Spacing scale

Base: 4dp.

| Token | Value | Use |
|---|---|---|
| `space.xs` | 4dp | Icon/text micro-gap |
| `space.sm` | 8dp | Inline gap, related items |
| `space.md` | 12dp | Button gap, compact group |
| `space.lg` | 16dp | Card padding, field padding |
| `space.xl` | 20dp | Section inner spacing |
| `space.2xl` | 24dp | Screen horizontal margin, section gap |
| `space.3xl` | 32dp | Major section separation |
| `space.4xl` | 40dp | Empty-state / hero separation |
| `space.5xl` | 48dp | Large content separation |

**Rules**
- Phone screen margins: **24dp** start/end.
- Card padding: **16dp**; large cards may use **18–20dp**.
- Related items: 8dp; groups: 24–32dp.
- Bottom action area: use **16dp + navigation-bar inset**, not a fixed `132dp` spacer.
- Maximum content width: **560dp** on medium/expanded windows; full width on compact.

### 3.4 Shape, elevation, and motion

| Token | Value | Use |
|---|---|---|
| `radius.small` | 8dp | Chips, small tags |
| `radius.medium` | 10dp | Buttons, text fields |
| `radius.large` | 14dp | Cards, dialogs |
| `radius.xl` | 20dp | Bottom sheets, large dialogs |
| `radius.full` | 999dp | Pills, circular controls |
| `elevation.0` | none | Background |
| `elevation.1` | 1dp border + tonal surface | Cards, fields |
| `elevation.2` | soft shadow / overlay | Dialog, sheet |
| `motion.micro` | 120ms | Press/focus feedback |
| `motion.screen` | 180ms fade | Screen transition |
| `motion.ribbon` | 320ms, once | Route ribbon draw |
| `motion.mic` | 900ms loop, listening only | Mic halo |
| `motion.reduced` | 0–80ms crossfade or instant | Reduce Motion path |

**Rules**
- Cards use **1dp borders and flat surfaces**, not shadows. Shadows are reserved for overlays.
- No pulsing or glowing decoration outside the listening state.
- No confetti or celebration on routine completion; the seal is a quiet confirmation.
- Route ribbon draws once when entering guidance; it does not loop.
- Reduce Motion: mic halo becomes a static ring; screen transitions become instant or 80ms fade; ribbon appears without drawing.
- Motion communicates state or continuity only; it does not simulate movement or location.

---

## 4. Component specifications

| Component | Dimensions | States | Semantics |
|---|---|---|---|
| **App top bar** | 56dp + status inset; title 22sp; back/action 48dp | Default, scrolled, disabled action | Back button: role Button, name “Quay lại”; title heading; optional reset named “Đặt lại hành trình”. |
| **Primary button** | 56dp min height; 10dp radius; 16dp horizontal padding; 17sp | Default, pressed, focused, disabled, loading | Role Button; label names action; disabled state announced; loading label remains. |
| **Secondary button** | 56dp; surface fill; 1dp `border.strong` | Default, pressed, focused, disabled | Role Button; outline visible at 3:1; never ghost-only. |
| **Text button** | 48dp min | Default, pressed, focused | Role Button; used for low-emphasis actions. |
| **Mic button** | 112dp circle; 60dp icon; 140dp halo | Idle, listening, processing, recognized, error, disabled | Role Button; name “Nút micro nói tên địa điểm”; listening name “Đang nghe giọng nói, chạm để hủy nhận diện”; state announced. |
| **Provenance banner** | 48dp min; 12sp; 20dp icon | Surveyed, synthetic, unknown | Static text; not a live region; full string visible/wrapped; no color-only meaning. |
| **Status text** | 16sp; 44–56dp min height | Idle, listening, processing, success, error | Live region polite; assertive only for blocking errors; no duplicate announcement. |
| **Recognition card** | 14dp radius; raised surface; 2dp primary border | Hidden, visible | Decorative `clearAndSetSemantics`; status live region carries the result. |
| **Selector row** | 56dp min; 24dp marker; 12sp label; 17sp value; 24dp chevron | Default, selected, disabled | Role Button; name includes label and value; selected state exposed. |
| **Search field** | 56dp min; 10dp radius; 1dp `border.strong` | Empty, focused, filled, error, disabled | Persistent label; clear button 48dp named “Xóa nội dung tìm kiếm”; Search IME action. |
| **POI row** | 72dp min; 24dp marker; 17sp name; 14sp zone; 24dp check | Default, selected, disabled (other endpoint) | Role RadioButton; selected state; whole row tappable; disabled reason exposed. |
| **Progress** | 8dp track; full width; 14sp label | Loading/indeterminate, determinate | Visual only; step summary carried by pane title or a single grouped node. |
| **Direction disc** | 160dp circle; 72dp icon | Straight, left, right, arrive | Decorative `contentDescription = null`; instruction carries meaning. |
| **Landmark card** | 14dp radius; 16dp padding; 40dp pin circle; 12sp label; 16sp text | Present, absent | Grouped node; not a separate focus stop if already in pane title; otherwise a readable text node. |
| **Endpoint card** | 14dp radius; 18dp padding; 36dp marker; 18sp names; 2dp connector | Origin, destination | Grouped into one coherent summary node; full names, no truncation. |
| **Error card** | 14dp radius; errorContainer; 16sp title; 14sp body | Inline error, blocking error | Live region assertive for blocking; polite for inline; includes recovery action. |
| **Dialog** | 20dp radius; title 22sp; body 14sp; actions | Confirm/cancel, large text | Focus moves into dialog; returns to trigger on close; buttons name the outcome. |
| **Completion seal** | 128dp circle; 64dp check | Success | Decorative; pane title and heading carry meaning. |

### 4.1 Button rules

- Primary: cobalt fill, white text, 56dp minimum.
- Secondary: surface fill, 1dp `border.strong`, text primary. This replaces the current low-contrast secondary button border.
- Disabled: `action.disabledContainer` + `action.disabledContent`; no primary fill. It must look clearly different from a secondary button. The adjacent status text explains why.
- Loading: keep the label, show an inline 20dp spinner, block duplicate activation.
- Pressed: use a state layer or 8% darkening; no layout shift.
- Focus: 2dp `focus.ring` with 2dp offset.
- Labels use rehearsal verbs, not movement commands: “Bắt đầu hướng dẫn,” “Chọn lại lộ trình,” “Hoàn tất.”

### 4.2 Selection rules

- Whole row is tappable, not only the text or check icon.
- Selected: 2dp primary border, check icon, and “Đã chọn” in the accessible name.
- Disabled other endpoint: muted content, no check, disabled semantics, and the reason “Điểm đến hiện tại” or “Điểm xuất phát hiện tại”.
- Never rely on border color alone.

### 4.3 Data honesty rules

- **Baseline production surveyed mode shows no distance.** `total_distance_m` is `0.0` and means “not measured.” Omit the distance row entirely.
- **Never show “0 m.”**
- **Never show route time, ETA, or “safest route.”**
- Step count is a **pending recommendation (A6)**, not baseline. It uses `steps.size`; it is a unit count, not a distance.
- Synthetic metric fixtures are **test-only**. Do not present synthetic distance as product information.
- Do not invent accessibility ratings, route certification, or geographic facts.

---

## 5. Navigation and screen hierarchy

### 5.1 Hierarchy

```text
CampusNavApp
└── ORIGIN_VOICE
    ├── LOCATION_LIST (origin)
    │   └── back → ORIGIN_VOICE
    └── DESTINATION_VOICE
        ├── back → ORIGIN_VOICE
        ├── LOCATION_LIST (destination)
        │   └── back → DESTINATION_VOICE
        └── ROUTE_CONFIRMATION
            ├── back → DESTINATION_VOICE
            ├── choose again → DESTINATION_VOICE
            └── STEP_GUIDANCE
                ├── back → ROUTE_CONFIRMATION
                └── JOURNEY_COMPLETE
                    ├── finish → ORIGIN_VOICE
                    └── start another → ORIGIN_VOICE
```

**[E]** The `VoiceNavScreen` enum, `CampusNavApp`, and `JourneyViewModel` remain the architecture. Do not introduce Navigation Compose or a new route graph.

### 5.2 Back behavior

| Screen | Visible back | System back | State after back |
|---|---|---|---|
| Origin voice | none | exits app | — |
| Destination voice | top bar back | returns to origin | origin preserved |
| Location list | top bar back | returns to origin/destination picker | route state unchanged |
| Route confirmation | top bar back | returns to destination | destination preserved |
| Step guidance | top bar back | returns to route confirmation | current step preserved |
| Journey complete | none | resets route, returns to origin | **[E]** existing behavior; confirm if product wants a guard |

- **[U]** Add a visible 48dp back button on screens 2–5. It invokes the existing back behavior; no new navigation.
- **[E]** Preserve system back and predictive back. Do not trap the user.
- **[V]** Screen transition: 180ms crossfade. No slide/scale. Reduce Motion: instant or 80ms crossfade.

### 5.3 State restoration — clarified

State restoration is limited to what the existing architecture and Android saved-state mechanisms support. **No database, DataStore, Room, or custom persistence layer is introduced for UI state.**

| Situation | What is retained | What is not promised |
|---|---|---|
| **Configuration change (rotation, window resize)** | `JourneyViewModel` survives; route, steps, and step index remain in memory. `rememberSaveable` restores `currentScreen`, `listPickerTarget`, picker search/selection, and confirmation state. | Nothing beyond the current in-memory state. |
| **Android process recreation with saved instance state** | The system may restore `rememberSaveable` UI state (screen, picker target, search). The ViewModel is recreated; `loadCampus()` may run again. | Exact route/step restoration is **not promised** unless the existing architecture already stores it in `SavedStateHandle`. Do not add persistence solely for this. The app may reload and require route recalculation. |
| **Backgrounding without process death** | ViewModel and UI state remain in memory. | No guarantee if the system later kills the process. |
| **Force-stop or app-data clearing** | No restoration. App starts at `ORIGIN_VOICE` with fresh state. | Any previous route, search, or screen is lost. |

**Implementation guidance [U]**
- Replace non-saveable `remember` for `currentScreen`, `listPickerTarget`, and picker search/selection with `rememberSaveable` or equivalent saved instance state.
- Keep `JourneyViewModel` as the source of route/step state for configuration changes.
- Do not promise process-death restoration of the route or step index.
- Do not add a database or persistence layer solely for UI state.
- If exact route restoration after process death becomes a product requirement, that is a separate decision; it is not in this specification.

**Acceptance distinction**
- Rotation must preserve the current screen and relevant in-memory state.
- Process recreation must restore saved UI state **best-effort** when Android supplies saved instance state; route/step may reload.
- Force-stop/app-data clearing must start fresh; do not mark that as a failure.

---

## 6. Detailed screen specifications

### 6.1 Screen 1 — Origin voice input (`ORIGIN_VOICE`)

**Existing functionality [E]**
- Prompt “Bạn đang ở đâu?”
- Large mic, speech recognition, Vietnamese fuzzy matching.
- Idle, listening, processing, recognized, error states.
- Recognized-place card and “Dùng điểm này” confirmation.
- Always-available “Chọn bằng danh sách” fallback.
- Permission handling and recognition-error copy.
- No app TTS; TalkBack reads semantics.
- This screen selects the **starting point for rehearsal**; it does not detect the user’s location.

**Layout**
- Safe-area top; 24dp start/end; 16dp bottom.
- Top row: “VoiceNavigator” wordmark 14sp semibold at start; provenance banner/chip at end.
- Hero: 28/36sp bold, centered: “Bạn đang ở đâu?”
- Guide: 16/24sp, max 2 lines, centered; existing `tap_to_speak_origin` copy may be shortened to “Chạm micro và nói tên địa điểm. Nếu không nhận diện được, hãy chọn bằng danh sách.” **[R/A8 copy alignment pending; baseline keeps existing string]**
- Status: 56dp min, 16sp, live region.
- Mic: 112dp, 24dp above and below.
- Recognition card: 14dp radius, raised, 2dp primary border; name 18sp, zone 14sp; confirm button 56dp.
- Bottom: secondary “Chọn bằng danh sách” 56dp; 16dp above navigation inset.

**Visual changes [V]**
- Remove the duplicate header title; the hero is the only visible title.
- Campus Signage light / Night Navigator dark. **A7 pending for default theme.**
- Mic idle: raised surface + 2dp primary ring; listening: voice-active fill + on-active icon + controlled halo.
- Provenance banner: caution color for surveyed, error color for synthetic, neutral for unknown. Use existing strings.

**Required corrections [U]**
- Disable mic and list while engine status is `STARTING`; status explains loading.
- If engine status is `ERROR`/`UNAVAILABLE`, show an inline error card with “Thử lại” (calls existing `loadCampus()`) and keep the list fallback only if POIs exist.
- Save screen/state across rotation, per 5.3.
- Do not auto-focus the mic; let TalkBack land on the heading first.
- **[R/A4 pending]** Add a 48dp “Mở Cài đặt” action on permission denial. Baseline keeps the existing message and list fallback; the settings action is not baseline until A4 is approved.

**TalkBack order**
1. Pane title “Bạn đang ở đâu?”
2. Provenance banner (static text).
3. Heading “Bạn đang ở đâu?”
4. Guide text.
5. Status live region (polite).
6. Mic button.
7. “Dùng điểm này” when recognized.
8. “Chọn bằng danh sách”.

**Acceptance criteria**
- [ ] Exactly one visible title; no duplicate “Bạn đang ở đâu?”.
- [ ] The screen is presented as origin selection for rehearsal, not location detection.
- [ ] Mic is at least 112dp visible / 48dp touch target; list button at least 56dp.
- [ ] All body text ≥4.5:1; all controls ≥3:1.
- [ ] Engine loading disables mic/list and announces loading.
- [ ] Engine failure shows “Thử lại”; retry uses existing load path.
- [ ] Permission denial shows recovery copy; no dead end. If A4 is approved, “Mở Cài đặt” is present; if not, baseline message/list fallback remains.
- [ ] At 320dp width and 200% font, no essential text clips; screen can scroll if needed.
- [ ] TalkBack order matches the list above; status is not announced twice.
- [ ] No app TTS is triggered.
- [ ] Rotation preserves the current screen and states. **[A]**
- [ ] Process recreation restores saved UI best-effort; no promise of exact route/step. **[A]**
- [ ] Force-stop starts fresh at origin. **[E/A]**

---

### 6.2 Screen 2 — Destination voice input (`DESTINATION_VOICE`)

**Existing functionality [E]**
- Prompt “Bạn muốn đến đâu?”
- Same recognition, confirmation, fallback, and error behavior as origin.
- **TC-04:** the previously selected origin is kept in state but **not repeated visually or in semantics**. Preserve this.
- Back returns to origin.

**Layout**
- Same as origin, with top bar back button.
- Title “Bạn muốn đến đâu?”
- No origin chip, origin summary, or origin announcement. **[E]** This is an approved requirement.
- Same mic, status, recognition card, confirm, list fallback.

**Visual changes [V]**
- Same Campus Signage/Night Navigator treatment.
- Top bar back arrow 48dp, named “Quay lại”.
- No other structural change.

**Required corrections [U]**
- Same loading/error/permission/state-saving corrections as origin.
- **[X]** Do **not** add an origin recap chip. The audit recommendation conflicts with TC-04 and is rejected unless the product owner explicitly changes the approved requirement.

**TalkBack order**
1. Pane title “Bạn muốn đến đâu?”
2. Back button.
3. Heading.
4. Guide text.
5. Status live region.
6. Mic.
7. Confirm button when recognized.
8. List fallback.

**Acceptance criteria**
- [ ] Origin is not displayed and not announced. **[E]**
- [ ] Back button returns to origin.
- [ ] Mic/status/confirmation behavior matches origin.
- [ ] Loading/error/permission states match origin.
- [ ] At 200% font, title and guide wrap without clipping.
- [ ] TalkBack order matches the list.
- [ ] No duplicate announcement of the recognized place.
- [ ] No TTS.
- [ ] Rotation preserves destination-screen state. **[A]**
- [ ] Process recreation is best-effort; force-stop starts fresh. **[A]**

---

### 6.3 Screen 3 — Location picker (`LOCATION_LIST`)

**Existing functionality [E]**
- Full-screen POI search and grouped list.
- Search matches Vietnamese with/without diacritics.
- Selecting a row enters a confirmation pane with “Dùng điểm này” and “Chọn lại địa điểm”.
- Back from confirmation returns to the list; back from the list returns to origin/destination.
- Other endpoint is disabled with a label.
- No bottom sheet in the current flow; full-screen picker is the current behavior.

**Layout**
- Top app bar: 56dp, back 48dp, title “Chọn điểm đi” / “Chọn điểm đến”.
- Search field: 56dp, persistent label “Tìm kiếm địa điểm”, placeholder example.
- List: 72dp rows, grouped by zone; sentence-case zone headings; 24dp marker; 17sp name; 14sp zone; check icon for selected.
- Confirmation pane: 14dp card, 18dp padding, selected name 22sp, zone 14sp; primary “Dùng điểm này”; secondary “Chọn lại địa điểm”.
- Bottom safe inset.

**Visual changes [V]**
- Light/dark system; strong 1dp field and card borders.
- Zone headings sentence case, not all caps.
- Selected row: 2dp primary border + check + “Đã chọn”.
- Confirmation card uses raised surface, not a second nested card.

**Required corrections [U]**
- Distinguish **no data** from **no search results**:
  - `pois.isEmpty()`: “Chưa tải được danh sách địa điểm.” + retry.
  - Non-empty query and no matches: existing `no_matching_pois`.
  - Empty query and no matches: no-data state, not “Không tìm thấy … ""”.
- Add persistent search label; clear button 48dp.
- Expose selected state on radio rows; whole row tappable.
- When confirmation opens, move accessibility focus to “Dùng điểm này”.
- Preserve search/selection across rotation. **[A]** Process recreation is best-effort per 5.3.

**TalkBack order**
1. Pane title “Chọn điểm đi/đến”.
2. Back button.
3. Title.
4. Search field (label, value, clear action).
5. Zone heading.
6. POI rows (name, zone, selected/disabled state).
7. Confirmation pane: selected name/zone, “Dùng điểm này”, “Chọn lại địa điểm”.

**Acceptance criteria**
- [ ] Back from picker returns to the correct previous screen.
- [ ] Search works with and without Vietnamese diacritics.
- [ ] No-data and no-results states are distinct and actionable.
- [ ] Selected row exposes radio role and selected state.
- [ ] Other endpoint is disabled with a spoken reason.
- [ ] Confirmation action is reachable without traversing the remaining list.
- [ ] At 200% font, rows grow; names wrap to at least 2 lines; no essential truncation.
- [ ] TalkBack order matches; no duplicate selected-place announcement.
- [ ] 48dp targets; 3:1 field boundary.
- [ ] Rotation preserves search and selection. **[A]**
- [ ] Process recreation restores saved UI best-effort; force-stop starts fresh. **[A]**

---

### 6.4 Screen 4 — Route confirmation (`ROUTE_CONFIRMATION`)

**Existing functionality [E]**
- Shows origin, destination, route readiness, instructions.
- Start is enabled only when the route is READY.
- Choose again clears destination and returns to destination screen.
- Back returns to destination.
- Route readiness prevents loading/failed/empty/stale routes from entering guidance.

**Layout**
- Top app bar: back, title “Xác nhận hành trình”.
- Endpoint card: 14dp radius, 18dp padding; origin/destination rows with 36dp markers and 2dp connector; names 18sp, up to 2 lines.
- Summary line: **A6 pending** — if approved, “Số bước di chuyển: N bước” using existing `route_step_count`. Baseline omits the step count to preserve the current minimal confirmation screen.
- Safety/provenance banner: `surveyed_banner` or `synthetic_banner`; `not_safe_note` below it.
- Status row: 18dp spinner + message; live region.
- Bottom actions: primary “Bắt đầu hướng dẫn” 56dp; secondary “Chọn lại lộ trình” 56dp; 12dp gap; bottom inset.
- **[V]** Route ribbon preview: a thin cobalt line connecting origin and destination markers; decorative, not a map.

**Visual changes [V]**
- Campus Signage surface; endpoint card is the visual anchor.
- Start button disabled state is clearly outlined/muted, not a primary fill.
- Route ribbon preview; no fake map tiles or geography.
- Safety banner uses caution color, not error red, unless provenance is synthetic.

**Required corrections [U]**
- **No distance text** when `total_distance_m == 0.0`. Do not use `route_distance` with “0 m”.
- **No route time, ETA, or safety certification.**
- Reorder accessibility composition: context before action. The current screen composes actions first; change to summary → status → actions.
- Show “Đang tìm tuyến đường…” in the status row while loading; keep Start disabled.
- On failure, show the engine’s explanatory message (e.g., no surveyed route) and keep “Chọn lại lộ trình”.
- Do not show a “retry” that implies a new route is available; route calculation is automatic.
- Start button label remains “Bắt đầu hướng dẫn”; loading state uses status text, not a label swap that loses the action name.
- **A6 pending:** if approved, step count appears; otherwise baseline stays minimal.

**TalkBack order**
1. Pane title “Xác nhận hành trình từ [origin] đến [destination]”.
2. Back button.
3. Title.
4. Endpoint summary (origin, destination, instructions).
5. Step count — **only if A6 approved**.
6. Safety/provenance note.
7. Status live region.
8. “Bắt đầu hướng dẫn”.
9. “Chọn lại lộ trình”.

**Acceptance criteria**
- [ ] No “0 m” or fabricated distance anywhere.
- [ ] No route time, ETA, or live-navigation claim.
- [ ] If A6 is not approved, no step-count row is present; if approved, it uses existing `steps.size`.
- [ ] Start is enabled only for READY; disabled state is visibly distinct and announced.
- [ ] Loading, failed, empty, and invalid states show correct copy and recovery.
- [ ] Safety/provenance is visible before guidance.
- [ ] TalkBack hears context before actions.
- [ ] At 200% font, endpoint names wrap; content scrolls; actions remain reachable.
- [ ] Back and Choose again return to destination.
- [ ] No new route data or map is introduced.
- [ ] Route ribbon is decorative and not announced.

---

### 6.5 Screen 5 — Step guidance (`STEP_GUIDANCE`)

**Existing functionality [E]**
- Destination header, step progress, direction symbol, 36sp instruction, distance if >0, final-step message, landmark card, reset.
- TalkBack ON: Previous/Next/Complete visible; Next is first accessible control, Previous second.
- TalkBack OFF: navigation buttons hidden; swipe left/right changes steps; a hint explains the gesture. **TC-09.**
- Reset confirmation dialog; one 180ms haptic when entering the final step.
- Invalid/empty steps show `GuidanceUnavailableScreen`.
- Pane title carries step summary; instruction is not a separate traversal stop.
- Guidance is for **rehearsing the sequence**, not for live in-motion navigation.

**Layout**
- Top app bar: back 48dp; title “Đến [destination]” 22sp; reset 48dp.
- Progress row: “Bước X trên Y” 14sp; 8dp continuous track; current fill primary.
- Direction disc: 160dp/72dp arrow.
- Instruction: 36/44sp bold, centered, wrapping.
- Distance: only if `distanceM > 0`; 24sp; omit entirely when 0. In production surveyed mode, this row is omitted.
- Final-step message: 14sp, primary.
- Landmark card: 14dp radius, 16dp padding, 40dp pin, label “Mốc nhận diện”, text 16sp; wrap; no photo requirement.
- Hint: 14sp, centered, high contrast; “Vuốt trái để sang bước tiếp · Vuốt phải để quay lại” when TalkBack OFF.
- Bottom controls: when accessibility is active, Next/Complete 60dp primary and Previous 60dp secondary; 12dp gap; Next first in semantics, visually end-aligned.
- Scrollable content area; actions outside the scroll.

**Visual changes [V]**
- Campus Signage light / Night Navigator dark.
- Route ribbon becomes the progress track; each step fills a segment; no more than 7 visible segments; for more steps, use a continuous track.
- Direction disc uses primary; no glow.
- Landmark card is visually elevated through border/surface, not shadow.
- Reset icon gets a 48dp accessible name; no visual text needed.
- Sentence-case “Bước X trên Y”; avoid all-caps.

**Required corrections [U]**
- Make the reset icon accessible: remove `clearAndSetSemantics` and give it the name “Đặt lại hành trình”. This aligns with TC-12.
- Keep the approved conditional controls: TalkBack OFF → no bottom buttons, swipe + hint. **TC-09 unchanged.**
- Improve the OFF-state hint: 14sp, high contrast, with a small gesture glyph; it must be visible without scrolling.
- Use a dp/velocity-based swipe threshold, not a raw 96px threshold. **[A]** This reduces accidental step changes on high-density screens.
- Make the content scrollable at large text; actions remain fixed.
- Keep one 180ms haptic on final step; no other haptics.
- Reduce Motion: stop the mic/motion halo; no other looping motion on this screen.
- **[X]** Do not add app-level spoken guidance.
- **[R/A1 pending]** Always-visible controls are **not baseline**. If approved, they would change TC-09; do not implement without product-owner approval.

**TalkBack order (accessibility active)**
1. Pane title: step summary (progress, instruction, distance if any, landmark, final-step notice).
2. “Bước tiếp theo” / “Hoàn tất hành trình” (primary; first control).
3. “Bước trước” (disabled at step 1).
4. Back button.
5. “Đặt lại hành trình”.
6. Hint text (static; not a control).

**TalkBack OFF — approved behavior**
- No bottom buttons.
- Swipe left/right changes step; visible hint remains.
- System back still returns to confirmation.
- Header reset remains visible and tappable.
- **This is approved behavior; it is not a defect and must not be removed without a product-owner decision.**

**Acceptance criteria**
- [ ] Progress reads “Bước X trên Y”; never a fraction such as “một phần tư”.
- [ ] Instruction is 36sp and wraps; no clipping at 200% font.
- [ ] Distance row is absent when `distanceM <= 0`; never “0 mét”.
- [ ] Landmark card uses existing verified landmark text only.
- [ ] TalkBack ON shows Next/Previous; Next is first accessible control.
- [ ] TalkBack OFF hides bottom controls and preserves swipe + visible hint. **[E]**
- [ ] Reset is accessible from the header and custom action; dialog is reachable.
- [ ] Exactly one 180ms haptic on entering the final step; none on rotation.
- [ ] Content scrolls at large font; actions remain reachable.
- [ ] No TTS; pane title is the announcement mechanism.
- [ ] Empty/invalid steps show the unavailable screen, not a fake “1/1”.
- [ ] The screen presents a rehearsal sequence, not live in-motion guidance.

---

### 6.6 Screen 6 — Journey complete (`JOURNEY_COMPLETE`)

**Existing functionality [E]**
- Completion announcement, success seal, title, destination, step summary, “Hoàn tất”, “Bắt đầu hành trình khác”.
- Both actions currently reset and return to origin.
- Pane title carries the arrival/completion message.
- In the corrected product definition, this screen marks the **end of the rehearsal**, not actual physical arrival.

**Layout**
- No top app bar; completion is a terminal moment.
- 24dp margins; 24dp top/bottom.
- Overline: “HOÀN THÀNH HÀNH TRÌNH” → **[V]** sentence case “Hoàn thành hành trình” 12sp, primary.
- Seal: 128dp circle, 64dp check, success container.
- Title: “Bạn đã đến đích” 32sp bold. **[A8 pending]** Recommended rehearsal alternative: “Bạn đã hoàn thành lộ trình.”
- Destination: 24sp semibold, primary.
- Summary: “Bạn đã xem hết N bước hướng dẫn của hành trình.” 16sp, secondary; move to `strings.xml`.
- Actions bottom: primary “Hoàn tất” 56dp; secondary “Bắt đầu hành trình khác” 56dp; 12dp gap.

**Visual changes [V]**
- Campus Signage success treatment; no confetti.
- Seal uses success container and check; title hierarchy.
- Sentence-case overline; no all-caps body.
- Actions have distinct emphasis.

**Required corrections [U]**
- Reorder semantics: context first (title, destination, summary), then actions. The current actions are composed first.
- Move hardcoded completion copy into resources.
- Keep both actions for now. Their current outcomes are identical; this is an open product decision.
- **[R/A3 pending]** Differentiate behavior without new functionality:
  - “Hoàn tất” returns to origin and clears state.
  - “Bắt đầu hành trình khác” returns to origin with accessibility focus on the mic.
  This is a focus/UX difference, not a new feature. Baseline keeps both actions with current behavior until A3 is approved.
- **[R/A8 pending]** Rehearsal copy alternative for “Bạn đã đến đích.” Baseline keeps the approved string because TC-11 references it.

**TalkBack order**
1. Pane title “Bạn đã đến đích: [destination]”.
2. Heading “Bạn đã đến đích”.
3. Destination name.
4. Summary.
5. “Hoàn tất”.
6. “Bắt đầu hành trình khác”.

**Acceptance criteria**
- [ ] Completion is announced once; no duplicate final-step announcement.
- [ ] Seal is decorative; title and pane title carry meaning.
- [ ] Context is read before actions.
- [ ] Both actions are reachable; their labels match their outcomes.
- [ ] At 200% font, title/destination/summary wrap; actions remain reachable.
- [ ] No confetti or looping celebration.
- [ ] Back behavior remains explicit; if it resets, the consequence is clear.
- [ ] No TTS.
- [ ] The screen presents completion of rehearsal, not a claim of live physical arrival. **[A8 pending for copy]**

---

## 7. Loading, error, empty, listening, and confirmation states

| State | Trigger | Visual | Copy | TalkBack / action |
|---|---|---|---|---|
| **App/data loading** | `EngineStatus.STARTING` | Status text + inline spinner; mic/list disabled | “Đang tải dữ liệu khuôn viên…” | Polite live region; no action until ready |
| **Data error** | `ERROR` / `UNAVAILABLE` | Inline error card, caution/error surface | Existing engine message or “Chưa tải được dữ liệu khuôn viên. Vui lòng thử lại sau.” | Assertive for blocking; “Thử lại” visible |
| **No POIs** | Ready but list empty | Empty state with icon, explanation, retry | “Chưa tải được danh sách địa điểm.” | Polite; retry action |
| **No search results** | Query has no matches | Empty state echoing query | `no_matching_pois` | Polite; clear search action |
| **Voice idle** | No recognition active | Mic idle ring; hint | Existing guide hint | Name: “Nút micro nói tên địa điểm” |
| **Listening** | Mic activated | Voice-active fill; controlled halo | “Đang lắng nghe…” | Live region polite; mic name changes to “Đang nghe giọng nói, chạm để hủy nhận diện” |
| **Processing** | Speech ended | Status text; mic disabled | “Đang xử lý giọng nói…” | Polite; do not duplicate |
| **Recognized** | Exactly one match | Recognition card + confirm | “Đã nhận diện: [name]. Nhấn nút Dùng điểm này để xác nhận.” | Card silent; confirm button next; no auto-focus jump |
| **Recognition error** | No match, ambiguous, timeout, network, service | Status text; list fallback | Existing specific error string | Polite/assertive as appropriate; list fallback always available |
| **Permission denied** | Mic permission denied | Error card + list fallback; A4 settings action only if approved | Existing `voice_permission_denied` | Explain; list fallback; “Mở Cài đặt” only if A4 approved |
| **Picker confirmation** | POI row selected | Confirmation pane; pane title change | “Xác nhận địa điểm” | Focus moves to “Dùng điểm này” |
| **Route loading** | Calculation running | Spinner + status; Start disabled | “Đang tìm tuyến đường…” | Polite; Start announced disabled |
| **Route ready** | Valid route | Endpoint card + safety; Start enabled | “Tuyến đường đã sẵn sàng.” | Polite; Start enabled |
| **Route failed / no route** | Engine error or NO_ROUTE | Error state; no Start | Engine message or `route_status_failed` | Assertive; “Chọn lại lộ trình” |
| **Route empty/invalid** | No steps or stale/invalid | Error/unavailable state; no guidance entry | `route_status_empty` / `route_status_invalid` | Assertive; choose again |
| **Guidance unavailable** | Empty/blank steps | Defensive screen; no fake step counter | Existing `guidance_unavailable_*` | Assertive; back to confirmation |
| **Final step** | Last step | “Đây là bước cuối cùng.”; button becomes Complete when TalkBack ON | `final_step_message` | Single 180ms haptic; no repeat on rotation |
| **Reset confirmation** | Reset tapped | Dialog with title/body/actions | Existing reset strings | Focus enters dialog; returns to trigger |
| **Completion** | Rehearsal finished | Seal, title, destination, summary | Existing completion strings | Pane title announced; context before actions |

**State rules**
- No impossible combinations: loading and error never appear together; success is never shown while pending.
- Every error state has a way out: retry, choose again, list fallback, or back.
- State retention follows Section 5.3 exactly:
  - Configuration change: current screen and in-memory state preserved.
  - Process recreation with saved instance state: UI state restored best-effort; route/step may reload.
  - Force-stop/app-data clearing: fresh start.
- Do not claim that entered/search state survives process death.
- Pending is never shown as success.
- No live-location or in-motion state exists.

---

## 8. TalkBack semantics and focus-order specification

### 8.1 Global rules

- **One pane title per screen.** It names the screen and, where useful, the current context (e.g., route endpoints, current step).
- **One heading per screen.** The hero title or app-bar title is the heading; never both. Route confirmation and guidance currently have no heading due to `titleSemantics = false`; restore one heading. **[U]**
- **Decorative elements are hidden** with `clearAndSetSemantics` or `contentDescription = null`: direction disc, seal, decorative pin/check icons, recognition card.
- **Interactive elements are never cleared from semantics.** The header reset icon is currently cleared; fix it. **[U]**
- **Live regions:** polite for status, listening, processing, recognition, route readiness; assertive only for blocking errors and invalid guidance.
- **Do not duplicate announcements** between a live region, a pane title, and a focused card. The recognized-place card is silent; the status carries the result.
- **No auto-focus jumps on async updates.** Let the user’s focus stay; announce politely.
- **Buttons expose role, name, and state.** Selected rows expose radio role + selected state.
- **Touch targets:** 48dp minimum; adjacent targets 8dp apart.
- **Custom actions** remain on the primary guidance control: repeat current step, previous, reset. Do not duplicate forward navigation as a custom action.
- **No app TTS.** Do not call `TextToSpeech`, `announceForAccessibility`, or play recorded prompts.
- **TC-09 rule:** TalkBack ON → Previous/Next controls available. TalkBack OFF → bottom controls hidden; swipe navigation and its visible hint preserved. This is an approved exception to the general “no gesture-only” rule for non-TalkBack users. Do not remove the swipe or add always-visible buttons without approval (A1).

### 8.2 Focus order by screen

| Screen | Order | Notes |
|---|---|---|
| **Origin voice** | Pane title → provenance → heading → guide → status → mic → confirm (if visible) → list | Status is not a focus stop if it is a live region; it is announced on change. |
| **Destination voice** | Pane title → back → heading → guide → status → mic → confirm → list | Origin is not announced. **[E]** |
| **Location picker** | Pane title → back → title → search → zone heading → POI rows → confirm/choose again | Confirmation pane changes the pane title and moves focus to confirm. |
| **Route confirmation** | Pane title → back → title → endpoint summary → safety → status → Start → Choose again | Context before action. Step count is inserted only if A6 approved. |
| **Step guidance (TalkBack ON)** | Pane title → Next/Complete → Previous → back → reset → hint | Next remains the first control per approved TC-07. Header controls follow. |
| **Step guidance (TalkBack OFF)** | Visual only; system back and reset remain | No bottom buttons; swipe + visible hint. **[E]** |
| **Journey complete** | Pane title → heading → destination → summary → Finish → Start another | Context before action. |

### 8.3 Announcement copy

- Use existing strings wherever possible.
- Route confirmation pane title: `route_confirmation_pane_title` with origin/destination.
- Guidance pane title: `guidance_step_pane_title` with destination and step summary.
- Step summary: `step_announcement` + instruction + `step_distance_announcement` only when distance > 0 + `landmarks_label` + `final_step_message`.
- Completion pane title: existing arrival/completion message.
- Progress: “Bước X trên Y”, never “X/Y” read as a fraction.
- Errors: existing specific strings; do not replace with “Đã xảy ra lỗi”.
- No invented route, proximity, movement, or safety claims.
- No TTS or synthesized speech.

### 8.4 TalkBack test matrix

- TalkBack ON, touch exploration ON.
- TalkBack ON, touch exploration OFF.
- Switch Access / external keyboard.
- TalkBack OFF — verify TC-09: buttons hidden, swipe + hint present.
- 200% font with TalkBack.
- Rotation mid-flow.
- Dark and light themes.
- Headset and speaker for speech-recognition acoustic overlap. **[A]**
- Process recreation with saved instance state, best-effort. **[A]**
- Force-stop fresh start. **[A]**

---

## 9. Responsive layout and large-font behavior

### 9.1 Window classes

| Window | Width | Layout |
|---|---|---|
| **Compact** | <600dp | One column; 24dp margins; full-width actions; bottom action area; content scrolls. Primary target. |
| **Medium** | 600–840dp | Centered content column max 560dp; same hierarchy; no navigation rail (no top-level sections). |
| **Expanded** | >840dp | Centered content max 640dp; no two-pane redesign; full tablet optimization is out of scope. |

- Do not stretch text lines or buttons across a tablet. Constrain the content column.
- Do not hide core functionality on smaller windows.
- No new navigation pattern for wider windows; the flow is linear.
- Landscape: allow vertical scrolling; bottom actions remain reachable; no fixed 132dp spacer.

### 9.2 Large-font rules

- Test at **200% font scale** on **320dp** width.
- No `maxLines = 1` on essential labels.
- Headers wrap to 2 lines; buttons grow vertically; rows grow.
- Icon-only controls remain 48dp; icons may stay fixed while labels wrap.
- Progress text and step instructions wrap; no ellipsis on instructions.
- Search field and list scroll above the keyboard; focused field remains visible.
- Dialogs stack actions vertically when text wraps; no horizontal clipping.
- Bottom actions remain visible; content scrolls behind/above them.
- Reflow, do not truncate. If a non-essential zone name must truncate, keep the full value in the accessible name.
- The layout must remain usable while stationary at a desk, on transit, or before travel; no live-motion assumptions.

### 9.3 System surfaces

- Edge-to-edge with safe-area insets.
- Status/navigation bar icon appearance follows the actual theme: light icons on Night Navigator, dark icons on Campus Signage.
- Bottom actions sit above gesture navigation and three-button navigation.
- Keyboard: search field uses `imePadding`; focused field and primary action remain visible.
- RTL: use start/end. Mirror back arrows; **do not mirror physical direction arrows** (`ic_direction_left/right`), because left/right are physical directions in the route instruction.
- Locale: Vietnamese only for this release; all new copy must be in `strings.xml`. Do not concatenate sentences.
- No live-location, compass, map, or geospatial system surface is used.

### 9.4 Test matrix

| Check | Minimum |
|---|---|
| Widths | 320, 360, 412, 600, 840dp |
| Font scale | 100%, 150%, 200% |
| Themes | Campus Signage light, Night Navigator dark — subject to A7 |
| Orientation | Portrait and landscape |
| Navigation | Gesture and three-button |
| Keyboard | Open on picker search |
| TalkBack | ON/OFF; touch exploration ON/OFF |
| Data | Surveyed, synthetic test fixture, no-route, empty |
| State | Rotation; process recreation best-effort; force-stop fresh |

---

## 10. Consolidated acceptance criteria

### 10.1 Cross-screen release gates

- [ ] All six screens use semantic tokens; no raw hex in UI.
- [ ] All body text ≥4.5:1; all meaningful icons/control boundaries ≥3:1.
- [ ] All touch targets ≥48dp; adjacent targets ≥8dp apart.
- [ ] No essential text uses `maxLines = 1`; 200% font at 320dp does not clip.
- [ ] No “0 m,” fake distance, route time, ETA, or fabricated safety/geographic claim.
- [ ] Provenance and safety note are visible before guidance.
- [ ] **TalkBack ON:** a user can complete the flow using visible Previous/Next controls; no step navigation requires the swipe gesture.
- [ ] **TalkBack OFF:** bottom guidance controls remain hidden; swipe left/right and the visible hint are present. This is approved TC-09 behavior, not a defect.
- [ ] No app TTS; TalkBack is the only audio channel.
- [ ] System back and predictive back work on every screen.
- [ ] Light and dark system-bar icons are legible.
- [ ] Configuration change preserves the current screen and relevant in-memory state.
- [ ] Process recreation restores saved UI state **best-effort**; route/step restoration is not promised.
- [ ] Force-stop/app-data clearing starts fresh at origin; this is not a failure.
- [ ] Every error state has a recovery action.
- [ ] Every empty state distinguishes no data from no results.
- [ ] One title per screen; one heading per screen.
- [ ] No new screens, map, GPS, live location, route preferences, or data switching.
- [ ] No architecture changes; no database or persistence layer.
- [ ] No changes to the Python engine or campus data.

### 10.2 Per-screen acceptance

The per-screen acceptance criteria in Section 6 are the implementation checklist. A screen is not accepted until all its criteria and the cross-screen gates pass.

### 10.3 TC-09-specific acceptance

- [ ] TalkBack ON: Previous/Next controls are available; Next is the first guidance control; Previous is second.
- [ ] TalkBack OFF: bottom Previous/Next controls are hidden.
- [ ] TalkBack OFF: swipe left advances; swipe right goes back.
- [ ] TalkBack OFF: the visible swipe hint is present and readable at 200% font.
- [ ] System back and header reset remain available in both modes.
- [ ] No implementation removes swipe navigation or treats TC-09 as a bug.

---

## 11. Unverified assumptions and verification plan

| Assumption | Risk | Verification |
|---|---|---|
| `android-ui-ux` is the current app | Wrong target | Confirm with product owner; other trees are older snapshots. |
| No screenshots/rendering were available | Visual judgments are inferred | Render light/dark at 360dp and 320dp; compare against this spec. |
| TalkBack focus order follows composition order | Actual order may differ | Test with TalkBack on Pixel and Samsung; verify every screen. |
| System-bar icon appearance in light mode | Dark icons on dark canvas | Test light/dark on API 24–36; inspect status/nav icons. |
| Be Vietnam Pro metrics | Line breaks and truncation differ | Render at 200% with Vietnamese diacritics; test long POI names. **[A5 pending]** |
| Surveyed route step counts | 6–7 steps; progress layout | Test all READY branches and the longest route. |
| No-route combinations | Engine message length/quality | Test all NEEDS_SURVEY/REJECTED endpoint pairs. |
| “Bắt đầu hành trình khác” intended behavior | Same outcome as “Hoàn tất” | Product decision required (A3). |
| Saved-state process recreation | Exact route/step may not restore | Test rotation, process recreation with saved state, force-stop. Do not promise persistence. **[A]** |
| Tablet/landscape usability | Content may stretch | Test 600/840dp; full tablet redesign out of scope. |
| Speech recognition acoustics with TalkBack | Recognizer may capture TalkBack audio | Physical-device test with speaker at 75%; no app TTS. |
| Haptic behavior across OEMs | Vibration may differ | Test Pixel and Samsung; preserve one 180ms final-step haptic. |
| Product-owner approval of A1, A3–A8 | Recommendations may be mistaken for approved requirements | Explicit approval gate; do not implement as baseline until approved. |
| Rehearsal copy changes | Existing strings imply live location/arrival | Product-owner approval required (A8); baseline keeps approved strings. |
| PRD PDF readability | Older PRD in `opencode-wt` was not machine-readable in this session | Current `android-ui-ux` docs and code used as authority. |

**Verification plan:** design review → implementation → Compose semantics tests → TalkBack device matrix → 200% font/320dp → light/dark system bars → surveyed route/no-route matrix → safety/provenance review → state-restoration matrix.

---

## 12. Approval status and change classification

### 12.1 Approved existing requirements — unchanged

| ID | Requirement | Status |
|---|---|---|
| **E1** | Six screens only | **Approved** |
| **E2** | TC-04: origin not repeated visually or in semantics on destination screen | **Approved; unchanged** |
| **E3** | TC-09: TalkBack ON controls; TalkBack OFF hidden buttons + swipe + hint | **Approved; unchanged** |
| **E4** | No application-level TTS | **Approved** |
| **E5** | No fabricated distance, route time, or safety/geographic claims | **Approved** |
| **E6** | TalkBack-native semantics, pane titles, live regions, custom actions | **Approved** |
| **E7** | Existing architecture: `CampusNavApp`, `VoiceNavScreen`, `JourneyViewModel`, `JourneyState`, Python engine | **Approved** |
| **E8** | Route readiness gating; no guidance from loading/failed/empty/stale routes | **Approved** |
| **E9** | Reset confirmation dialog | **Approved** |
| **E10** | One 180ms haptic on entering final step; no repeat on rotation | **Approved** |
| **E11** | Surveyed data default; synthetic data test-only; no silent fallback | **Approved** |

### 12.2 Approved design direction — visual language

| ID | Direction | Status |
|---|---|---|
| **D1** | Campus Signage visual language | **Approved by design review** |
| **D2** | Night Navigator dark theme | **Approved by design review** |
| **D3** | Landmark Companion guidance cards | **Approved by design review** |

### 12.3 Recommendations pending product-owner approval

| ID | Recommendation | Status | Baseline until approved |
|---|---|---|---|
| **A1** | Always-visible Previous/Next controls in guidance | **Pending** | Preserve TC-09: buttons only when TalkBack/accessibility active; swipe + hint when OFF. |
| **A3** | Differentiate “Hoàn tất” vs “Bắt đầu hành trình khác” by focus/outcome | **Pending** | Keep both actions with current reset-to-origin behavior. |
| **A4** | “Mở Cài đặt” action on permission denial | **Pending** | Keep existing message + list fallback; no settings intent. |
| **A5** | Bundle Be Vietnam Pro | **Pending** | Use system sans. |
| **A6** | Show step count on route confirmation | **Pending** | Keep the current minimal confirmation; omit step count. |
| **A7** | Light-default Campus Signage vs dark-only default | **Pending** | Do not change current default-theme behavior; implement both token sets only when approved. |
| **A8** | Rehearsal copy alignment for “Bạn đang ở đâu?” and “Bạn đã đến đích” | **Pending** | Keep approved strings because TC-01/TC-11 reference them. |

### 12.4 Rejected or excluded

| ID | Proposal | Reason |
|---|---|---|
| **A2** | Origin recap on destination screen | Conflicts with TC-04; rejected. |
| **X1** | App-level TTS / spoken guidance | Violates no-TTS constraint. |
| **X2** | GPS, live location, map, ETA, route time | Out of scope and contradicts stationary rehearsal definition. |
| **X3** | Database/DataStore for UI state | Not permitted; use Android saved state only. |
| **X4** | Remove swipe navigation | Violates TC-09. |
| **X5** | Show “0 m” or synthetic distance in production | Fabricates measurement. |

### 12.5 Required corrections — not new product functionality

| ID | Correction | Reason |
|---|---|---|
| **R1** | System-bar icon contrast follows actual theme | Accessibility/visual correctness. |
| **R2** | Header reset becomes accessible | Aligns with TC-12. |
| **R3** | Radio rows expose selected state | Compose semantics correctness. |
| **R4** | `rememberSaveable` for screen/picker/search | State restoration within existing architecture. |
| **R5** | Visible back button on screens 2–5 | Same existing back behavior; improves discoverability. |
| **R6** | Provenance/safety banner in current flow | Uses existing strings; data honesty and safety. |
| **R7** | No `maxLines = 1` on essential text; 200% reflow | Accessibility. |
| **R8** | Reduce Motion path for mic/screen transitions | Accessibility. |
| **R9** | No production distance / no “0 m” | Data honesty. |
| **R10** | Reset dialog and action labels in resources | Localization/consistency. |

---

## 13. Final statement

This v1.1 specification preserves all valid design decisions and implementation details from v1.0 while correcting the product definition, state-restoration claims, TC-09 acceptance language, and approval-status ambiguity.

**Baseline behavior is defined by the approved existing requirements in Section 12.1 and the preserved TC-04/TC-09 behavior.** Recommendations A1 and A3–A8 remain pending product-owner approval and must not be implemented as if approved.

No implementation has been performed. No source code, Python engine, or campus data has been modified.
# VoiceNavigator — UI/UX Design Specification v1.3.1

**Document type:** Consolidated UI/UX specification and product-decision record  
**Status:** Revised specification synchronized with PO-approved product decisions (`2026-12-02`, see `docs/review-remediation-decisions.md`).
**Supersedes:** v1.3. v1.3 remains unchanged as a historical version.  
**Date:** 2026-11-23 (PO decision sync: 2026-12-02)
**Product scope:** Stationary pre-trip campus route rehearsal for blind and low-vision users (including static campus diagram preview and rehearsal-only simulated blockage rerouting; no GPS, no real-world obstacle detection, no app-level TTS).
**Platform:** Native Android, Kotlin, Jetpack Compose, screen-reader-native TalkBack.  
**Revision basis:** v1.3 plus the Independent Critical Review of v1.3, the v1.3.1 corrections in §0.8, and the PO-approved product decisions of 2026-12-02 (`docs/review-remediation-decisions.md`).

---

## 0. Document control

### 0.1 Authority and status

This document consolidates v1.3 with the findings of the Independent Critical Review of v1.3. It preserves the approved product-owner decisions A8 and N1–N5, the pending decisions, the six-screen architecture, and all existing constraints.

v1.3.1 is the single current authority for the UI/UX specification. v1.3 remains unchanged as the prior consolidated version. Where v1.3 contains a statement that conflicts with this document, v1.3.1 controls.

No source code, tests, build configuration, Python engine, campus data, string resources, or application behavior were modified in producing this document. Proposed strings and implementation contracts in this document are normative for implementation, but they have not been applied to the project.

### 0.2 Revision history

| Version | Change |
|---|---|
| **v1.0** | Initial UI/UX design specification. |
| **v1.1** | Corrected the product definition; clarified state restoration; resolved TC-09 acceptance wording; separated approved requirements from recommendations; removed production distance claims; added copy-alignment review. Corrections C1–C6. |
| **v1.2** | Added process-recreation reconciliation, restoration gate, screen preconditions, state rows, acceptance gates, assumptions, and historical v1.2 IDs **v1.2-E12**, **v1.2-R11**, **v1.2-R12**. Correction C7. These historical IDs are not reused for v1.3.1 decisions or findings. |
| **v1.3** | Consolidated v1.1 and v1.2 into one authoritative document. Incorporated approved decisions A8 (rehearsal completion copy), N1 (service-specific accessibility policy), N2 (UI-local restoration with safe fallback), N3 (context-dependent retry), N4 (controlled test-only synthetic distance), and N5 (completion Back confirmation). Resolved the five P1 findings and direct contradictions. Removed superseded v1.1/v1.2 statements. Updated TC-09 and TC-11 expectations. Pending A1, A3–A7, and A8b remain pending. |
| **v1.3.1** | Revision after independent critical review. Added explicit forward transitions; fixed Screen 2 title/heading; defined the N4 test-mode contract; specified N5 focus and dialog lifecycle; made dynamic step announcements testable with a stable live-region baseline; resolved A8 terminology proposals, completion announcement sequence, multiple-input policy, TalkBack detection limits, live-region ownership, Screen 3 confirmation Back, campus-empty state, route-exception tests, conditional list fallback, and traceability IDs. P1 items with runtime dependencies remain explicitly unverified. |
| **v1.3.1 (2026-12-02 PO sync)** | Synchronized official PO approval (`docs/review-remediation-decisions.md`) promoting **A1** (always-visible Next/Previous alongside swipe in touch-only mode), **A3** (independent “Bắt đầu hành trình khác” + “Thoát ứng dụng” completion actions), **A8b** (“Bạn muốn xuất phát từ đâu?”), **POD-CTA-REHEARSAL** (“Tập trước lộ trình”), and **POD-REHEARSAL-EXT** (static campus diagram preview and rehearsal-only simulated blockage reporting/rerouting), while explicitly reaffirming no GPS, no app-level TTS, and N3 route-failure recovery via “Chọn lại lộ trình”. Unapproved pending items (`A4–A7`, `POD-A8-related`, `POD-CAMPUS-EMPTY-EXIT`) remain pending. |

### 0.3 Approved product-owner decisions in v1.3.1

These are normative requirements, not recommendations.

| ID | Approved decision | v1.3.1 effect |
|---|---|---|
| **A1 (`POD-A1`)** | Always-visible Next/Previous step controls across all modes while retaining swipe in touch-only mode (approved 2026-12-02). | `STEP_GUIDANCE` shows Next/Previous in all modes during normal guidance; app swipe remains enabled when no accessibility service, touch exploration, or external keyboard is active, and disabled whenever any of those mechanisms is active. Amends E3/TC-09 touch-only button hiding. |
| **A3 (`POD-A3`)** | Independent completion actions: “Bắt đầu hành trình khác” and “Thoát ứng dụng” (approved 2026-12-02). | Screen 6 exposes “Bắt đầu hành trình khác” (resets journey to `ORIGIN_VOICE`) and “Thoát ứng dụng” (exits app via `finishAffinity()`), preserves the step summary (`totalSteps > 0`), and retains N5 Back confirmation dialog. Updates TC-11. |
| **A8 (`POD-A8`)** | Option B: rehearsal-completion wording instead of physical-arrival wording. | Screen 6, completion pane title, completion heading, reset-dialog message/cancel, and TC-11 are updated. Reset-dialog title and other non-A8 terminology remain pending. No Python/data changes. |
| **A8b (`POD-A8b`)** | Origin prompt “Bạn muốn xuất phát từ đâu?” (approved 2026-12-02). | Screen 1 hero heading uses `where_are_you` = “Bạn muốn xuất phát từ đâu?” to reflect pre-trip rehearsal rather than live location detection. Pane title remains “Chọn điểm đi.” |
| **POD-CTA-REHEARSAL** | Route confirmation primary CTA “Tập trước lộ trình” (approved 2026-12-02). | Screen 4 primary action uses `start_navigation_action` = “Tập trước lộ trình.” |
| **POD-REHEARSAL-EXT** | Rehearsal-only blockage simulation, rerouting, and static campus diagram preview (approved 2026-12-02). | Retains static campus diagram preview (“Xem sơ đồ”) and simulated blockage reporting/rerouting/undo with explicit landmark confirmation in `STEP_GUIDANCE`. Blockage reporting is explicitly a pre-trip rehearsal simulation, not real-world obstacle detection; GPS and live tracking remain prohibited; reset remains available across all reroute paused phases. |
| **N1 (`POD-N1`)** | Option C: separate behavior for TalkBack, Switch Access, external keyboard, and other accessibility services (combined with `POD-A1`). | Controls are visible and focusable in all modes; app swipe is disabled and mode-appropriate hints apply whenever TalkBack, Switch Access, external keyboard, or another accessibility service is active. “Accessibility active” is removed as normative wording. |
| **N2 (`POD-N2`)** | Option A: UI-local restoration with safe fallback. | Rotation preserves the ViewModel journey; process recreation restores UI-local identifiers only; route/steps/endpoints are not promised. |
| **N3 (`POD-N3`)** | Context-dependent retry (reaffirmed 2026-12-02). | Campus-data failure may retry `loadCampus()`; route failure stays on confirmation and recovers via “Chọn lại lộ trình” with no same-route retry button and no automatic retry loop. |
| **N4 (`POD-N4`)** | Option B, adjusted: distance only in an explicitly controlled test mode. | Production and release modes show no distance, including synthetic data. Controlled test mode may show valid positive distance under strict conditions. |
| **N5 (`POD-N5`)** | Option B, adjusted: confirmation dialog before completion reset. | System Back on `JOURNEY_COMPLETE` opens a dialog; confirm resets, cancel stays. No seventh screen. |

### 0.4 Pending decisions — not approved

These remain pending and must not be promoted to requirements by this document.

| ID | Pending item | Baseline behavior in v1.3.1 |
|---|---|---|
| **A4** | “Mở Cài đặt” action on permission denial | Baseline keeps the existing message and list fallback; no settings intent. |
| **A5** | Be Vietnam Pro font | Baseline uses Android system sans. Do not bundle the font until approved. |
| **A6** | Step count on route confirmation | Baseline omits the step-count row. |
| **A7** | Light-default theme | Both token sets are documented, but the current default-theme behavior must not change until A7 is approved. |
| **POD-A8-related** | Standardizing non-A8 “hành trình” strings to “lộ trình” | Baseline keeps current non-A8 strings; only the approved A8 table is normative. |
| **POD-CAMPUS-EMPTY-EXIT** | Visible back/exit action for campus-data-empty beyond system Back | Baseline uses system Back and a retry action; no new exit control. |

### 0.5 Evidence and approval legend

| Tag | Meaning |
|---|---|
| **[E]** | Existing approved requirement; preserve. |
| **[P]** | Approved product-owner decision in v1.3.1. |
| **[V]** | Approved visual direction; appearance only. |
| **[U]** | Required correction; accessibility, consistency, or state handling. No new product capability. |
| **[R]** | Recommendation pending product-owner approval; not baseline. |
| **[X]** | Rejected or excluded; conflicts with approved requirements or scope. |
| **[A]** | Unverified assumption; requires rendering, device, or TalkBack verification. |
| **[O]** | Current implementation observation; evidence only, not product authority. |

### 0.6 Source documents and cross-check

Authority used for v1.3.1:

- v1.3 consolidated specification: current prior authority and source of unchanged sections.
- Independent Critical Review of v1.3: P1/P2/P3 findings and correction requirements.
- v1.1 specification: product definition, visual direction, screen specifications, state model, accessibility rules, approval status.
- v1.2 revision package: process-recreation reconciliation.
- Product Decision Brief and approved decisions A8/N1–N5.
- `docs/talkback-phase-2-independent-review.md`: TC-01–TC-12, TalkBack behavior, no-TTS.
- `docs/map-data-update-report.md`: surveyed data, zero fabricated distances, `total_distance_m = 0.0`.
- `docs/map-branch-validation-report.md`: READY/NEEDS_SURVEY/REJECTED branches, campus graph scale.
- `docs/map-data-schema.md`: provenance separation, `length_m: null`, no synthetic fallback.
- `android/README.md` and root `README.md`: architecture and scope.
- `0. Project 1/docs/branding/Main.dc.html`: cobalt/navy/ice-blue palette and Be Vietnam Pro.
- Current Kotlin/Compose implementation and build configuration: evidence of existing behavior only.

**Documentation limitation and authenticity:** v1.1/v1.2/Product Decision Brief archive copies were reconstructed from prior session output. Their checksums prove the archived files are intact; they do not prove byte-for-byte identity with the original session output. v1.3 is the prior consolidated version and remains unchanged. v1.3.1 is current. The historical TalkBack review is preserved and is not overwritten.

### 0.7 Decision traceability

| Decision / correction | v1.3.1 sections | Status |
|---|---|---|
| **POD-A1** always-visible guidance controls + swipe | 7.5, 9.2, 9.5, 11.1, 11.4, 13.1, 13.2 | Approved (2026-12-02) |
| **POD-A3** independent completion actions (start another / exit) | 5.1.1, 7.6, 9.6, 11.1, 11.5, 13.2 | Approved (2026-12-02) |
| **POD-A8** rehearsal completion copy | 7.6, 9.6, 11.5, 13.2 | Approved |
| **POD-A8b** origin prompt “Bạn muốn xuất phát từ đâu?” | 6.8, 7.1, 9.3, 11.9, 13.2 | Approved (2026-12-02) |
| **POD-CTA-REHEARSAL** primary CTA “Tập trước lộ trình” | 4.1, 7.4, 13.2 | Approved (2026-12-02) |
| **POD-REHEARSAL-EXT** simulated blockage reroute & static campus map preview | 1.1–1.3, 7.1, 7.5, 11.1, 13.2, 13.6 | Approved (2026-12-02) |
| **POD-N1** accessibility-service policy | 9.2, 9.5, 11.4, 13.2 | Approved |
| **POD-N2** UI-local restoration | 6.2–6.5, 11.6, 13.2 | Approved |
| **POD-N3** context-dependent retry | 6.6, 8.4, 11.7, 13.2 | Approved |
| **POD-N4** controlled test-only distance | 6.7, 8.3, 10.4, 11.8, 13.2 | Approved |
| **POD-N5** completion Back dialog | 5.2, 6.8, 7.6, 9.3, 11.9, 13.2 | Approved |
| **F-P1-01** forward transitions | 5.1.1, 5.2, 11.1 | Resolved |
| **F-P1-02** Screen 2 title/heading | 4, 7.2, 9.3, 11.2 | Resolved |
| **F-P1-03** N4 test contract | 6.7.1, 10.4, 11.8, 12.2 | Contract resolved; implementation/verification pending |
| **F-P1-04** N5 focus | 6.8, 7.6, 9.3, 11.9 | Resolved |
| **F-P1-05** dynamic step announcement | 7.5, 9.4, 9.5, 11.4, 12.2 | Specification resolved; device verification pending |
| **F-P2-01** A8 terminology | 7.6, 9.6, 11.5, 13.5 | A8 baseline fixed; related copy pending |
| **F-P2-02** completion sequence | 7.6, 9.3, 9.6, 11.5 | Resolved |
| **F-P2-03** multiple mechanisms | 9.2, 9.5, 11.4 | Resolved at specification level |
| **F-P2-04** TalkBack detection | 9.2, 9.5, 12.2 | Requirement resolved; implementation verification pending |
| **F-P2-05** live-region ownership | 4, 8.1, 9.1, 11.1 | Resolved |
| **F-P2-06** Screen 3 confirmation Back | 5.2, 7.3.2, 9.3, 11.2 | Resolved |
| **F-P2-07** campus data empty | 6.6, 7.1–7.3, 8.1, 11.7 | Proposed recovery; exit behavior pending |
| **F-P2-08** route exception test | 6.1, 6.6, 11.7, 12.2 | Resolved |
| **F-P2-09** conditional list fallback | 7.1, 7.2, 9.3, 11.2 | Resolved |
| **F-P2-10** dialog lifecycle | 6.8, 9.5, 11.9 | Resolved |
| **F-P2-11** ID collisions | 0.9, 13.2, 13.4 | Resolved |
| **REV-05** completion copy/TC-11 | 7.6, 9.6, 11.5 | Approved via POD-A8; related copy pending |
| **POD-A8-related** non-A8 terminology | 7.6, 13.5 | Pending product-owner approval |
| **POD-CAMPUS-EMPTY-EXIT** visible exit | 6.6, 7.1–7.3, 13.5 | Pending product-owner approval |

### 0.8 v1.3.1 revision ledger and change classification

Classification keys:

- **SC** — specification correction; resolves a contradiction or makes existing behavior explicit.
- **ADC** — approved-decision clarification; defines how an approved decision is expressed and tested.
- **POD** — pending product-owner decision; cannot be resolved without approval.
- **IG** — implementation gap; specification defines expected behavior, current code does not yet implement it.
- **URB** — unverified runtime behavior; requires physical-device or TalkBack testing.

| Finding | Classification | v1.3.1 status | Primary sections |
|---|---|---|---|
| **F-P1-01** Forward transitions | SC | Resolved; explicit transition table added. | 5.1.1, 5.2, 11.1 |
| **F-P1-02** Screen 2 title/heading | SC | Resolved; back-only top bar, one hero heading. | 4, 7.2, 9.3, 11.2 |
| **F-P1-03** N4 test mode | ADC + IG + URB | Contract defined; build/harness implementation and release verification are implementation tasks. | 6.7.1, 10.4, 11.8, 12.2 |
| **F-P1-04** N5 focus | ADC | Resolved; exact open/cancel/confirm focus and fallback defined. | 6.8, 7.6, 9.3, 11.9 |
| **F-P1-05** Dynamic step announcement | SC + IG + URB | Stable polite live-region baseline defined; device verification pending. | 7.5, 9.4, 9.5, 11.4, 12.2 |
| **F-P2-01** A8 terminology | SC + POD | A8 baseline unchanged; non-A8 copy changes proposed and marked pending approval. | 7.6, 9.6, 11.5, 13.5 |
| **F-P2-02** Completion sequence | SC | Resolved; expected sequence and duplicate definition added. | 7.6, 9.3, 9.6, 11.5 |
| **F-P2-03** Multiple mechanisms | ADC | Resolved with deterministic mechanism precedence and hint ownership; device tests added. | 9.2, 9.5, 11.4 |
| **F-P2-04** TalkBack detection | IG + URB | Specification distinguishes detection targets; exact service detection remains implementation-verified. | 9.2, 9.5, 12.2 |
| **F-P2-05** Live-region ownership | SC | Resolved; one announcement owner per event. | 4, 8.1, 9.1, 11.1 |
| **F-P2-06** Screen 3 confirmation Back | SC | Resolved; Back is included in confirmation traversal. | 5.2, 7.3.2, 9.3, 11.2 |
| **F-P2-07** Campus data empty | SC + POD | Empty-success state defined with proposed retry/back recovery; new exit behavior is pending owner approval. | 6.6, 7.1–7.3, 8.1, 11.7 |
| **F-P2-08** Route exception test | SC | Resolved; explicit acceptance case added. | 6.1, 6.6, 11.7, 12.2 |
| **F-P2-09** Conditional list fallback | SC | Resolved; visual, traversal, and acceptance are conditional. | 7.1, 7.2, 9.3, 11.2 |
| **F-P2-10** Dialog lifecycle | ADC | Resolved; rotation, process recreation, system Back, and predictive Back defined. | 6.8, 9.5, 11.9 |
| **F-P2-11** ID collisions | SC | Resolved; v1.3.1 uses unique POD/REV IDs and historical mapping. | 0.9, 13.2, 13.4 |
| **F-P3-01** Archive authenticity | Documentation note | Preserved; integrity vs authenticity distinction stated. | 0.6, 12.2 |
| **F-P3-02** Traceability references | SC | Resolved; traceability table completed. | 0.7 |
| **F-P3-03** A8 naturalness | POD | Proposed alternative only; no copy change applied. | 13.5 |
| **F-P3-04** Arrival cue label | SC | Clarified as a destination landmark cue. | 7.5, 9.4 |
| **F-P3-05** Distance rounding | IG | Deferred as an implementation detail; does not affect N4 safety contract. | 6.7 |
| **F-P3-06** Typo | SC | Corrected: “Substate.” | 1.4 |
| **F-P3-07** TC-11 procedure | SC | Full acceptance procedure added by reference and summarized. | 9.6, 11.5 |
| **POD-A8-related** non-A8 terminology | POD | Proposed consistent wording; current strings retained until approved. | 7.6, 13.5 |
| **POD-CAMPUS-EMPTY-EXIT** visible exit | POD | Retry + system Back baseline; visible exit control pending approval. | 6.6, 7.1–7.3, 13.5 |

### 0.9 Historical ID reconciliation

v1.2 and v1.3 used overlapping IDs. v1.3.1 does not reuse them.

| Historical ID | Historical meaning | v1.3.1 handling |
|---|---|---|
| **v1.2-E12** | v1.2 process-recreation requirement | Historical only; not reused. |
| **v1.2-R11** | v1.2 process-recreation reconciliation correction | Historical only; not reused. |
| **v1.2-R12** | v1.2 restoration loading gate | Historical only; not reused. |
| **v1.3-E12** | v1.3 A8 approved decision | Renamed **POD-A8**. |
| **v1.3-E13** | v1.3 N1 approved decision | Renamed **POD-N1**. |
| **v1.3-E14** | v1.3 N2 approved decision | Renamed **POD-N2**. |
| **v1.3-E15** | v1.3 N3 approved decision | Renamed **POD-N3**. |
| **v1.3-E16** | v1.3 N4 approved decision | Renamed **POD-N4**. |
| **v1.3-E17** | v1.3 N5 approved decision | Renamed **POD-N5**. |
| **v1.3-R11–R22** | v1.3 required corrections | Renamed **REV-01–REV-12** in §13.4. |

Decision labels **A8, N1, N2, N3, N4, N5** remain human-readable names and are not versioned IDs. The unique IDs in this section are used for approval and traceability.

---

## 1. Product definition and guardrails

### 1.1 Product definition

> **The product helps users rehearse a campus route before starting their journey, guiding them through a sequence of navigation instructions and recognizable landmarks from a known origin to a named destination.**

The application is used **while stationary, before travel**. It does not determine the user’s current location, track movement, or provide in-motion guidance.

Implications:

- Origin is selected by the user, not detected. “Known origin” means a user-chosen campus place.
- Destination is selected by the user, not inferred.
- Guidance means rehearsal: a sequence of instructions and landmarks the user can review before starting the journey.
- The app does not provide “you are here,” live progress, ETA, route time, turn-now prompts, GPS, compass tracking, real-world obstacle detection, or live in-motion rerouting. Under `POD-REHEARSAL-EXT`, blockage reporting and rerouting during guidance are explicitly **rehearsal-only simulations** (with user-confirmed landmark anchor) to practice alternative paths before travel, and the optional campus diagram preview (“Xem sơ đồ”) is a static reference image rather than live map tracking.
- The step-progress indicator is a **rehearsal progress indicator**, not live positional progress.
- The route may later be walked by the user, but rehearsal does not certify the route for real-world walking. The existing safety note remains relevant.
- All new copy must use rehearsal language: “xem lại lộ trình,” “các bước,” “mốc nhận diện,” “chuẩn bị trước khi đi.” Avoid “đang đi,” “tiếp tục đi,” “rẽ ngay,” “bạn đang ở đây,” and ETA language.

### 1.2 Mandatory constraints

| Constraint | Specification response |
|---|---|
| Preserve existing architecture | Keep `CampusNavApp`, `VoiceNavScreen`, `JourneyViewModel`, `JourneyState`, Compose UI, and the Python engine. No Navigation Compose, new modules, new state machine, database, or persistence layer. |
| Preserve screen-reader-native TalkBack | All changes remain in Compose semantics, pane titles, headings, live regions, and custom actions. |
| No application-level TTS | No spoken output is added. TalkBack remains the only audio channel. Do not call `TextToSpeech`, `announceForAccessibility`, or play recorded prompts. |
| No live tracking or external platform expansion | No GPS, live location, real-world obstacle sensing, route preferences, accounts, notifications, analytics, offline downloads, or new screens. Static campus diagram preview (“Xem sơ đồ”) and rehearsal-only blockage simulation/rerouting are approved under `POD-REHEARSAL-EXT`. |
| No source-code modification by this document | This document is a specification only. |
| No changes to Python engine or campus data | Routing, instructions, provenance, and surveyed/synthetic separation are untouched. |
| Preserve six screens | `ORIGIN_VOICE`, `DESTINATION_VOICE`, `LOCATION_LIST`, `ROUTE_CONFIRMATION`, `STEP_GUIDANCE`, `JOURNEY_COMPLETE`. |
| Preserve TC-04 | Origin is not repeated visually or in semantics on the destination screen. |
| Preserve TC-09 / POD-A1 | Under `POD-A1` (2026-12-02), Next/Previous controls remain visible in all modes during normal guidance, swipe remains enabled in touch-only mode, and N1 disables app swipe when TalkBack, Switch Access, external keyboard, or another accessibility service is active. |
| No invented distance, route time, safety claims, or geography | Production surveyed mode shows no distance. No ETA, route time, “safest route,” or geographic decoration. |
| No silent synthetic fallback | Surveyed data is the default production source; synthetic data is test-only. |
| `total_distance_m = 0.0` | Means unmeasured, not zero distance. |
| Stationary pre-trip rehearsal only | No live-location or in-motion-guidance language or behavior. |

### 1.3 Out of scope

- Application-level TTS, recorded voice prompts, or spoken turn-by-turn.
- Live navigation, GPS, current-location detection, movement tracking, compass, real-world obstacle detection, live in-motion rerouting, ETA, or route time.
- Interactive map tiles, live route geometry overlay, or geographic decoration (a static campus diagram preview modal “Xem sơ đồ” is approved under `POD-REHEARSAL-EXT`).
- New route preferences (avoid stairs, prefer ramps, shortest, etc.).
- New screens, tabs, drawer, onboarding, settings, accounts, notifications, analytics, or data switching.
- Changes to the Python routing engine, surveyed data, synthetic data, or route semantics.
- Full tablet/two-pane redesign. Compact phone is the supported baseline; medium and expanded widths must remain usable.
- iOS design. Android only.
- A persistence layer or database solely for UI state restoration.

### 1.4 Terminology

| Term | Meaning |
|---|---|
| **Rehearsal** | Reviewing a route sequence while stationary before travel. Not live guidance. |
| **Origin** | User-selected starting place; not detected. |
| **Destination** | User-selected target place; not inferred. |
| **Picker mode** | `LOCATION_LIST` state showing search and POI rows. |
| **Confirmation mode** | Substate of `LOCATION_LIST` after a POI row is selected, showing the confirm action. |
| **Campus-data failure** | No usable campus snapshot/POI collection; `engineStatus` is `ERROR`/`UNAVAILABLE`. |
| **Route failure** | Campus data available; route readiness is `FAILED`, `EMPTY`, or `INVALID`. |
| **Test mode** | An explicitly controlled, non-production mode for synthetic fixture testing. |

### 1.5 What changes and what does not

**Changes:**

- [P] A8 rehearsal-completion copy.
- [P] N1 service-specific guidance controls and hints.
- [P] N2 restoration boundaries.
- [P] N3 campus-data vs route-failure recovery.
- [P] N4 controlled test-only distance.
- [P] N5 completion Back confirmation.
- [U] P1-1 through P1-5 corrections.
- [V] Campus Signage light visual language and Night Navigator dark theme, subject to A7.
- [V] Route ribbon, landmark card emphasis, clearer endpoint markers.
- [U] Provenance/status separation, heading hierarchy, picker/confirmation focus, placeholder guards.

**Does not change:**

- [E] Voice recognition, Vietnamese matching, permission flow, list fallback.
- [E] Route calculation, readiness gating, step progression, reset confirmation, completion.
- [E] Six-screen hierarchy and manual screen-state model.
- [E] TalkBack-native behavior; no TTS.
- [E] Surveyed-data provenance and prohibition on fabricated distances.
- [E] TC-04 and TC-09 baseline.
- [E] No live navigation, GPS, or location tracking.

---

## 2. Visual identity and rationale

### 2.1 Rationale

The product’s one job is to help the user **rehearse a campus route before starting their journey**, using a sequence of navigation instructions and recognizable landmarks from a user-selected origin to a user-selected destination.

The design must be:

- **Rehearsable** — one instruction, one direction, one next action, reviewable at the user’s own pace.
- **Clear** — the user can understand the route sequence without moving, looking up, or tracking a position.
- **Trustworthy** — provenance and safety are visible; the app never implies live verification.
- **TalkBack-native** — every visual decision has a semantic counterpart.
- **Legible** — high contrast, large type, restrained surfaces. This is legibility for review, not a claim of in-motion outdoor guidance.
- **Physically grounded** — the visual language comes from campus signage and landmarks, not generic dark-tech UI.
- **Accessible** — text and meaning never depend on color; all states are labeled.

Campus Signage provides the daylight visual language. Night Navigator preserves the current low-light identity. Landmark Companion makes verified landmark text the anchor of the rehearsal rather than decoration.

### 2.2 Visual identity

| Attribute | Expression |
|---|---|
| **Clear** | One top-level title per screen mode; one primary action; no competing accents. |
| **Calm** | Flat surfaces, strong typography, minimal shadows, no decorative gradients. |
| **Trustworthy** | Cobalt/navy brand, explicit origin/destination markers, visible provenance and safety. |
| **Local** | Vietnamese place names, campus zone names, building codes, verified landmark text. |
| **Tactile** | Large mic, 60dp controls, route ribbon, landmark card, restrained haptics. |
| **Accessible** | Text and meaning never depend on color; all states are labeled. |
| **Stationary-first** | No live-location, movement, ETA, or in-motion guidance cues. |

**Signature:** the **route ribbon** — an abstract rehearsal-progress motif, not a map. It may appear on route confirmation and guidance and resolve into the completion seal.

**Secondary signature:** the large central microphone, with a static ring in idle and a controlled halo only while listening.

**Voice color rule:** cyan is reserved for the listening/voice-active state in the dark theme. In the light theme, the voice-active fill is cobalt. Cyan is not used for success, progress, selection, or general decoration.

### 2.3 Route ribbon constraint

The route ribbon must not imply geographic accuracy, real-world distance, actual building layout, or a navigable path.

- [V] It is abstract and non-representational.
- [V] It is not derived from coordinates, route geometry, map tiles, or building outlines.
- [V] It is not proportional to distance. Segment count represents step index, not meters.
- [V] No turns, bends, compass directions, distance labels, or “you are here” markers.
- [V] It is decorative and hidden from accessibility semantics.
- [V] If a visible label is used, call it “tiến trình xem lại,” not a map or route geometry.
- [V] The route ribbon draws once when entering guidance; it does not loop.

### 2.4 Motion and haptics

| Token | Value | Use |
|---|---|---|
| `motion.micro` | 120ms | Press/focus feedback |
| `motion.screen` | 180ms fade | Screen transition |
| `motion.ribbon` | 320ms, once | Route ribbon draw |
| `motion.mic` | 900ms loop, listening only | Mic halo |
| `motion.reduced` | 0–80ms crossfade or instant | Reduce Motion path |

Rules:

- No pulsing or glowing decoration outside the listening state.
- No confetti or celebration on routine completion; the seal is a quiet confirmation.
- Reduce Motion: mic halo becomes a static ring; screen transitions become instant or 80ms fade; ribbon appears without drawing.
- Motion communicates state or continuity only; it does not simulate movement or location.
- Preserve exactly one distinct 180ms haptic when entering the final step; no haptic on rotation or recomposition, and no other haptics. Treat 180ms as nominal; device verification is required.

---

## 3. Design tokens

### 3.1 Light theme — Campus Signage

| Token | Value | Usage | Contrast |
|---|---|---|---|
| `color.bg.canvas` | `#F8FAFD` | App background | — |
| `color.bg.surface` | `#FFFFFF` | Cards, fields, sheets | — |
| `color.bg.raised` | `#EEF3FB` | Grouped sections, secondary surfaces | — |
| `color.bg.overlay` | `#FFFFFF` | Dialog/sheet surface | — |
| `color.text.primary` | `#0A2463` | Headings, primary content | 13.89:1 on canvas; 14.53:1 on surface |
| `color.text.secondary` | `#3B4A6B` | Supporting text | 8.45:1 on canvas; 8.83:1 on surface |
| `color.text.tertiary` | `#5B6B8C` | Metadata, hints | 5.11:1 on canvas |
| `color.text.onPrimary` | `#FFFFFF` | Text on primary | 5.44:1 on primary |
| `color.border.strong` | `#74777F` | Input outlines, meaningful dividers | 4.28:1 on canvas; 4.48:1 on surface |
| `color.border.divider` | `#C4C6D0` | Decorative separators only | Not for control boundaries |
| `color.action.primary` | `#1160E8` | Primary buttons, active progress | 5.44:1 on white |
| `color.action.primaryPressed` | `#0A35A8` | Pressed primary | 10.06:1 on white |
| `color.action.disabledContainer` | `#E2E7F1` | Disabled button fill | — |
| `color.action.disabledContent` | `#6B7A90` | Disabled label | 3.52:1; disabled exempt |
| `color.state.success` | `#006C50` | Origin, completion, success | 6.44:1 on white |
| `color.state.successContainer` | `#A4F2CE` | Success banner | — |
| `color.state.onSuccessContainer` | `#002116` | Text on success banner | 13.16:1 |
| `color.state.error` | `#BA1A1A` | Errors, destructive | 6.46:1 on white |
| `color.state.errorContainer` | `#FFDAD6` | Error banner | — |
| `color.state.onErrorContainer` | `#410002` | Text on error banner | 13.26:1 |
| `color.state.info` | `#0A35A8` | Informational status | 10.06:1 on white |
| `color.state.infoContainer` | `#DCE8FD` | Info banner | — |
| `color.state.onInfoContainer` | `#0A2463` | Text on info banner | 11.76:1 |
| `color.state.caution` | `#8A4B00` | Survey/safety caution, destination marker | 6.26:1 on `#FFF4E5` |
| `color.state.cautionContainer` | `#FFF4E5` | Caution banner | — |
| `color.state.onCautionContainer` | `#8A4B00` | Text on caution banner | 6.26:1 |
| `color.voice.active` | `#1160E8` | Mic listening fill | 5.44:1 on white |
| `color.voice.onActive` | `#FFFFFF` | Mic icon while listening | 5.44:1 |
| `color.route.origin` | `#006C50` | Origin marker | 6.44:1 |
| `color.route.destination` | `#8A4B00` | Destination marker | 6.26:1 |
| `color.route.progress` | `#1160E8` | Route ribbon and step progress | 5.44:1 |
| `color.focus.ring` | `#0A35A8` | Keyboard/switch focus | 10.06:1 |
| `color.scrim` | `#0A2463` at 32% | Dialog/sheet scrim | — |

### 3.2 Dark theme — Night Navigator

| Token | Value | Usage | Contrast |
|---|---|---|---|
| `color.bg.canvas` | `#071120` | App background | — |
| `color.bg.surface` | `#112438` | Cards, fields, sheets | — |
| `color.bg.raised` | `#19324D` | Raised surfaces | — |
| `color.bg.overlay` | `#0B1B2E` | Dialog/sheet surface | — |
| `color.text.primary` | `#F3F7FF` | Headings, primary content | 17.62:1 on canvas; 14.67:1 on surface |
| `color.text.secondary` | `#AEC1D6` | Supporting text | 10.27:1 on canvas; 8.55:1 on surface |
| `color.text.tertiary` | `#8FA6C2` | Metadata, hints | 7.57:1 on canvas; 6.30:1 on surface |
| `color.text.onPrimary` | `#062737` | Text on primary | 9.88:1 on primary |
| `color.border.strong` | `#7A8FA6` | Input outlines, meaningful dividers | 5.68:1 on canvas; 4.73:1 on surface |
| `color.border.divider` | `#354C65` | Decorative separators only | Not for control boundaries |
| `color.action.primary` | `#76DDF0` | Primary buttons, active progress | 12.05:1 on canvas; 10.03:1 on surface |
| `color.action.primaryPressed` | `#9BE7F5` | Pressed primary | 13.64:1 on canvas |
| `color.action.disabledContainer` | `#19324D` | Disabled button fill | — |
| `color.action.disabledContent` | `#70839A` | Disabled label | 3.37:1; disabled exempt |
| `color.state.success` | `#88D5B3` | Origin, completion, success | 11.00:1 on canvas; 9.16:1 on surface |
| `color.state.successContainer` | `#00513B` | Success banner | — |
| `color.state.onSuccessContainer` | `#A4F2CE` | Text on success banner | 7.22:1 |
| `color.state.error` | `#FFB4AB` | Errors, destructive | 11.14:1 on canvas |
| `color.state.errorContainer` | `#93000A` | Error banner | — |
| `color.state.onErrorContainer` | `#FFDAD6` | Text on error banner | 7.24:1 |
| `color.state.info` | `#8DBBFF` | Informational status | 9.63:1 on canvas; 8.01:1 on surface |
| `color.state.infoContainer` | `#0A35A8` | Info banner | — |
| `color.state.onInfoContainer` | `#DCE8FD` | Text on info banner | 8.15:1 |
| `color.state.caution` | `#FFB95C` | Survey/safety caution, destination marker | 11.12:1 on canvas; 9.26:1 on surface |
| `color.state.cautionContainer` | `#4A3100` | Caution banner | — |
| `color.state.onCautionContainer` | `#FFDDB0` | Text on caution banner | 9.37:1 |
| `color.voice.active` | `#76DDF0` | Mic listening fill | 12.05:1 |
| `color.voice.onActive` | `#062737` | Mic icon while listening | 9.88:1 |
| `color.route.origin` | `#88D5B3` | Origin marker | 11.00:1 |
| `color.route.destination` | `#FFB95C` | Destination marker | 11.12:1 |
| `color.route.progress` | `#76DDF0` | Route ribbon and step progress | 12.05:1 |
| `color.focus.ring` | `#76DDF0` | Keyboard/switch focus | 12.05:1 |
| `color.scrim` | `#000000` at 48% | Dialog/sheet scrim | — |

### 3.3 Color rules

- **Do not use `border.divider` for input outlines, focus rings, selected states, or button boundaries.** It is decorative only.
- **Status is never color-only.** Pair every state with text and/or an icon.
- **Origin/destination** use green/amber plus distinct pin shapes and labels. Do not rely on color alone.
- **Selected rows** use a 2dp primary border, a check icon, and “Đã chọn.”
- **Cyan** in dark mode is reserved for voice-active. In light mode, cobalt is the voice-active fill.
- **One primary action per screen.**
- **Dynamic color remains off.** The brand must be stable across devices.
- **No color-coded route safety or accessibility claims.** Color roles describe UI state, not route certification.

### 3.4 Provenance tokens versus operational status

Provenance is not an error state. Do not use an error color merely because data is synthetic.

| Token | Light | Dark | Usage |
|---|---|---|---|
| `color.provenance.surveyed.container` | `#FFF4E5` | `#4A3100` | Surveyed but not safety-verified; caution, not error |
| `color.provenance.surveyed.content` | `#8A4B00` | `#FFDDB0` | Text on surveyed banner |
| `color.provenance.synthetic.container` | `#DCE8FD` | `#0A35A8` | Test-only synthetic data; informational/neutral |
| `color.provenance.synthetic.content` | `#0A2463` | `#DCE8FD` | Text on synthetic banner |
| `color.provenance.unknown.container` | `#EEF3FB` | `#19324D` | Unknown/loading provenance; neutral |
| `color.provenance.unknown.content` | `#3B4A6B` | `#AEC1D6` | Text on unknown banner |

Rules:

- Provenance is a static text label; it is not a live region.
- Do not use `state.error.*` for provenance.
- Operational failures use `state.error.*` and the error-card component.
- Provenance and operational status must not be combined into one banner with one color meaning.
- Do not show “unknown provenance” as an error during normal loading. Either hide the banner until provenance is known or use the neutral unknown treatment.

### 3.5 Typography

- **Primary:** Be Vietnam Pro, weights 400/500/600/700. It supports Vietnamese diacritics and is the brand face. **[A5 pending]** Baseline uses Android system sans.
- **Fallback:** Android system sans (Roboto) if the font asset is not approved or unavailable.
- **Rule:** Do not mix families within a single role. Display/headings use the primary family; body/labels may use the same family or the system sans, but not both within one text block.
- **Numbers:** Use tabular figures for step counts and any changing numbers.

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

Rules:

- Body text is 16sp; never place essential information at 11–12sp.
- No `maxLines = 1` on essential labels, buttons, headings, POI names, endpoint names, or instructions.
- Allow 2–3 lines for titles and buttons; rows grow vertically.
- All text uses `sp`; no fixed `dp` text sizes.
- Uppercase only for short overlines, never for instructions or errors. Prefer sentence case.
- At 200% font scale, all roles scale; layout reflows rather than truncates.

### 3.6 Spacing and content width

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

Rules:

- Phone screen margins: 24dp start/end.
- Card padding: 16dp; large cards may use 18–20dp.
- Related items: 8dp; groups: 24–32dp.
- Bottom action area: 16dp + navigation-bar inset, not a fixed 132dp spacer.
- Compact (<600dp): full width within 24dp margins.
- Medium (600–840dp): content column max **560dp**.
- Expanded (>840dp): content column max **640dp**.
- Do not stretch text lines or buttons across a tablet.

### 3.7 Shape and elevation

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

Rules:

- Cards use 1dp borders and flat surfaces, not shadows. Shadows are reserved for overlays.
- No pulsing or glowing decoration outside the listening state.
- No confetti or celebration on routine completion; the seal is a quiet confirmation.
- Motion communicates state or continuity only; it does not simulate movement or location.

---

## 4. Components

| Component | Dimensions | States | Semantics |
|---|---|---|---|
| **App top bar** | 56dp minimum + status inset; title 22sp; back/action 48dp; height grows for wrapped title | Default, scrolled, disabled action | Back button: role Button, name “Quay lại”; title is the top-level heading on Screens 4–5 and in Screen 3 picker mode only. Screen 3 confirmation mode has no top-level heading and its visual header title is decorative. Screen 1 uses the wordmark + hero heading; Screen 2 uses a back-only bar + hero heading. Optional reset named “Đặt lại hành trình.” |
| **Primary button** | 56dp min height; 10dp radius; 16dp horizontal padding; 17sp; wraps | Default, pressed, focused, disabled, loading | Role Button; label names action; disabled state announced; loading label remains. |
| **Secondary button** | 56dp; surface fill; 1dp `border.strong`; wraps | Default, pressed, focused, disabled | Role Button; outline visible at 3:1; never ghost-only. |
| **Text button** | 48dp min | Default, pressed, focused | Role Button; low-emphasis action. |
| **Mic button** | 112dp circle; 60dp icon; 140dp halo | Idle, listening, processing, recognized, error, disabled | Role Button; name “Nút micro nói tên địa điểm”; listening name “Đang nghe giọng nói, chạm để hủy nhận diện”; state announced. |
| **Provenance banner** | 48dp min; 12sp; 20dp icon; wraps | Surveyed, synthetic test, unknown/loading | Static text; not a live region; full string visible; provenance colors only; no color-only meaning. |
| **Status text** | 16sp; 44–56dp min height; stable node | Idle, listening, processing, success, error, route status | Single live region and single announcement owner for dynamic status; polite normally, assertive only for blocking errors; not a required focus stop; no duplicate announcement. |
| **Recognition card** | 14dp radius; raised surface; 2dp primary border | Hidden, visible | Decorative `clearAndSetSemantics`; status live region carries the result; confirm button is the action. |
| **POI row** | 72dp min; 24dp marker; 17sp name; 14sp zone; 24dp check; grows vertically | Default, selected, disabled (other endpoint) | Role RadioButton; selected state exposed; whole row tappable; disabled reason exposed; single merged accessible name. |
| **Search field** | 56dp min; 10dp radius; 1dp `border.strong` | Empty, focused, filled, error, disabled | Persistent label “Tìm kiếm địa điểm”; clear button 48dp named “Xóa nội dung tìm kiếm”; Search IME action. |
| **Progress** | 8dp track; full width; 14sp label | Loading/indeterminate, determinate | Visual only; step summary carried by the single step-announcement live region or one grouped node; not a separate focus stop. |
| **Direction disc** | 160dp circle; 72dp icon | Straight, left, right, arrive | Decorative `contentDescription = null`; instruction carries meaning. |
| **Landmark card** | 14dp radius; 16dp padding; 40dp pin circle; 12sp label; 16sp text | Present, absent | Grouped node; not a separate focus stop if already in the step-announcement summary; otherwise readable text. |
| **Endpoint card** | 14dp radius; 18dp padding; 36dp marker; 18sp names; 2dp connector | Origin, destination | Grouped into one coherent summary node; full names wrap; no truncation. |
| **Error card** | 14dp radius; errorContainer; 16sp title; 14sp body | Inline error, blocking error | Visual + recovery action; not a separate live region when the status node owns the event. If used without a status live region, it may own one assertive announcement. Separate from provenance. |
| **Dialog** | 20dp radius; title 22sp; body 14sp; actions stack when needed | Confirm/cancel, large text | Focus enters the dialog title; on cancel returns to the invoking control or the specified screen heading; on confirm follows the specified destination focus; buttons name the outcome. |
| **Completion seal** | 128dp circle; 64dp check | Success | Decorative; pane title and heading carry meaning. |

### 4.1 Button rules

- Primary: cobalt fill, white text, 56dp minimum.
- Secondary: surface fill, 1dp `border.strong`, text primary.
- Disabled: `action.disabledContainer` + `action.disabledContent`; no primary fill. It must look clearly different from a secondary button. Adjacent status text explains why.
- Loading: keep the label, show an inline 20dp spinner, block duplicate activation.
- Pressed: state layer or 8% darkening; no layout shift.
- Focus: 2dp `focus.ring` with 2dp offset.
- Labels use rehearsal verbs, not movement commands: “Tập trước lộ trình,” “Chọn lại lộ trình,” “Bắt đầu hành trình khác,” “Thoát ứng dụng.”
- Buttons wrap; no `maxLines = 1` on essential labels.

### 4.2 Selection rules

- Whole row is tappable, not only the text or check icon.
- Selected: 2dp primary border, check icon, and “Đã chọn” in the accessible name.
- Disabled other endpoint: muted content, no check, disabled semantics, and the reason “Điểm đến hiện tại” or “Điểm xuất phát hiện tại.”
- Never rely on border color alone.
- Build one accessible name per row; do not expose both a manual `contentDescription` and the child text if that would duplicate the name. The visible child text may remain for layout, but the row must expose one coherent merged name.

### 4.3 Component usage rules

- **Use POI row for POI selection.** Do not use a button/chevron “selector row” for POI selection.
- The former generic “Selector row” component is not part of v1.3.1. Endpoint summaries use the Endpoint card; POI selection uses POI rows; search uses the Search field.
- Use the Dialog component for reset and completion Back confirmation.
- Use the Error card only for operational errors, never for provenance.
- Use the Provenance banner only for data-source provenance, never for load/route status.
- **One announcement owner per status/error event.** The stable Status text is the default owner for dynamic status, recognition, campus-data, and route-readiness changes. An Error card is visual + recovery unless it is the only live-region owner on that screen. The Guidance-unavailable message is the single assertive owner for that defensive state. Never let Status text, an Error card, and a Guidance-unavailable message all announce the same event.

### 4.4 Data honesty rules

- **Baseline production surveyed mode shows no distance.** `total_distance_m` is `0.0` and means “not measured.” Omit the distance row entirely.
- **Never show “0 m.”**
- **Never show route time, ETA, “safest route,” or proximity claims.**
- **Step count is pending A6**, not baseline. It uses `steps.size`; it is a unit count, not a distance.
- **N4 controlled test mode:** distance may appear only under the conditions in §6.7 and §11.8.
- Synthetic metric fixtures are test-only. Do not present synthetic distance as product information.
- Do not invent accessibility ratings, route certification, or geographic facts.

---

## 5. Navigation and screen hierarchy

### 5.1 Six screens

| Number | `VoiceNavScreen` | Purpose |
|---|---|---|
| 1 | `ORIGIN_VOICE` | Select the rehearsal starting point by voice or list. |
| 2 | `DESTINATION_VOICE` | Select the destination by voice or list. |
| 3 | `LOCATION_LIST` | Full-screen POI picker with picker and confirmation modes. |
| 4 | `ROUTE_CONFIRMATION` | Review endpoints and route readiness. |
| 5 | `STEP_GUIDANCE` | Rehearse the route step sequence. |
| 6 | `JOURNEY_COMPLETE` | Review the completion summary. |

The enum order in code may differ from this flow order; this table is the specification’s logical screen order.

### 5.1.1 Normative forward transitions

These transitions are mandatory. They preserve the current product flow; no new action or screen is introduced.

| Current screen / mode | Action | Destination | Preconditions / notes |
|---|---|---|---|
| `ORIGIN_VOICE` | Confirm recognized origin | `DESTINATION_VOICE` | Valid origin selected; `selectOrigin` completes. |
| `ORIGIN_VOICE` | Open list | `LOCATION_LIST` picker mode, origin target | List fallback available; no new screen. |
| `ORIGIN_VOICE` | Select origin from list and confirm | `DESTINATION_VOICE` | Confirmation action “Dùng điểm này”; origin selected. |
| `DESTINATION_VOICE` | Confirm recognized destination | `ROUTE_CONFIRMATION` | Valid destination selected; `selectDestination` completes. |
| `DESTINATION_VOICE` | Open list | `LOCATION_LIST` picker mode, destination target | List fallback available. |
| `DESTINATION_VOICE` | Select destination from list and confirm | `ROUTE_CONFIRMATION` | Confirmation action “Dùng điểm này”; destination selected. |
| `LOCATION_LIST` picker mode | Select POI row | `LOCATION_LIST` confirmation mode | Row not the other endpoint; focus moves to confirm action. |
| `LOCATION_LIST` confirmation mode | Change selection / Back | `LOCATION_LIST` picker mode | Preserve search and selected row; restore focus. |
| `LOCATION_LIST` confirmation mode | Confirm origin | `DESTINATION_VOICE` | Origin selected; `selectOrigin` completes. |
| `LOCATION_LIST` confirmation mode | Confirm destination | `ROUTE_CONFIRMATION` | Destination selected; `selectDestination` completes. |
| `ROUTE_CONFIRMATION` | Start | `STEP_GUIDANCE` | Only when `routeReadiness == READY` and `canEnterGuidance()` is true. |
| `ROUTE_CONFIRMATION` | Choose again | `DESTINATION_VOICE` | Clears destination and route; origin preserved. |
| `STEP_GUIDANCE` | Complete final step | `JOURNEY_COMPLETE` | Only from the final step; existing completion action. |
| `JOURNEY_COMPLETE` | Start another journey (“Bắt đầu hành trình khác”) | `ORIGIN_VOICE` | Reset route (`POD-A3` approved 2026-12-02). |
| `JOURNEY_COMPLETE` | Exit app (“Thoát ứng dụng”) | Exits application (`finishAffinity()`) | Independent exit callback; does not invoke reset (`POD-A3` approved 2026-12-02). |
| `JOURNEY_COMPLETE` | System Back | Completion reset dialog (N5) | No transition until Confirm; Cancel stays on completion. |

Rules:

- No implicit or inferred transitions. The table above is authoritative.
- No transition may bypass route readiness: `ROUTE_CONFIRMATION` → `STEP_GUIDANCE` requires `READY` and `canEnterGuidance()`.
- No transition may fabricate journey data.
- `POD-A3` (approved 2026-12-02): “Bắt đầu hành trình khác” resets the journey to `ORIGIN_VOICE`; “Thoát ứng dụng” exits the app independently; step summary remains visible when `totalSteps > 0`.
- The `LOCATION_LIST` modes are substates of the existing screen; they are not new `VoiceNavScreen` values.

### 5.2 Back behavior

| Screen | Visible back | System back | State after back |
|---|---|---|---|
| Origin voice | none | exits app | — |
| Destination voice | top bar back | returns to origin | origin preserved |
| Location list — picker mode | top bar back | returns to origin/destination picker | route state unchanged |
| Location list — confirmation mode | top bar back | returns to picker mode | selected row preserved; no navigation to previous screen |
| Route confirmation | top bar back | returns to destination | destination preserved |
| Step guidance | top bar back | returns to route confirmation | current step preserved |
| Journey complete | none | opens completion reset confirmation dialog (N5) | stays on completion until confirmed |

- [U] Add a visible 48dp back button on Screens 2–5. It invokes existing back behavior; no new navigation. In `LOCATION_LIST` confirmation mode, the visible Back button is included in the accessibility traversal order.
- [E] Preserve system back and predictive back. Do not trap the user.
- [P] N5: System Back on `JOURNEY_COMPLETE` must not reset immediately. Show a confirmation dialog. Confirm resets to `ORIGIN_VOICE` and focuses the origin heading; Cancel stays on completion and returns focus to the completion heading. Exact focus behavior is in §6.8.
- [V] Screen transition: 180ms crossfade. No slide/scale. Reduce Motion: instant or 80ms crossfade.

### 5.3 No new screens

- Do not add a seventh `VoiceNavScreen` value.
- Picker confirmation is a substate of `LOCATION_LIST`, not a new screen.
- The restoration/loading surface is a UI branch inside `CampusNavApp`, not a seventh screen.
- The completion reset dialog is a Dialog, not a screen.

---

## 6. State model, restoration, and recovery

### 6.1 Existing state model

`JourneyState` remains the source of truth. Key fields:

- `mode`
- `engineStatus` (`STARTING`, `READY`, `UNAVAILABLE`, `ERROR`)
- `dataLabel`, `provenance`, `costPolicy`
- `pois`, `originId`, `destinationId`
- `route`, `currentStepIndex`
- `isLoading`, `errorMessage`, `journeyId`

Derived state:

- `hasOrigin`: `originId != null` and `originPoi != null`.
- `hasDestination`: `destinationId != null` and `destinationPoi != null`.
- `hasRoute`: `route != null`, `route.ok`, and route endpoints match current IDs.
- `hasSteps`: `hasRoute`, `route.steps` is non-empty, and every step has a non-blank `instructionVi`.
- `routeReadiness`: `IDLE`, `LOADING`, `READY`, `FAILED`, `EMPTY`, `INVALID`.
- `isReady`: `routeReadiness == READY`.
- `isCompleted`: existing `JourneyState.isJourneyCompleted`.

`engineStatus` represents campus-data/engine availability. `routeReadiness` and route error information represent route calculation. Do not use `engineStatus` as a route-failure signal.

If route calculation throws an exception while usable campus data and valid endpoints are present, the UI must classify the event as a **route failure**, keep the user on `ROUTE_CONFIRMATION` with a failed/error state, and must not call `loadCampus()` as a route retry. The current implementation’s behavior of setting `engineStatus` from `findRoute()` is an implementation gap, not the v1.3.1 contract. No new state field is introduced; use `pois`, `routeReadiness`, and existing error information.

### 6.2 Rotation (N2)

- `JourneyViewModel` survives configuration changes. Preserve the current journey: origin, destination, route, steps, step index, loading state.
- Preserve UI-local state with `rememberSaveable` or equivalent: `currentScreen`, `listPickerTarget`, picker search, selected POI IDs, confirmation POI ID.
- Do not save `PoiSummary` objects or route objects. Save identifiers; re-resolve against `pois`.
- Transient recognition state (mic state, recognized card) may reset to IDLE on rotation. Do not promise recognition-card persistence unless a POI ID is explicitly saved and re-resolved.
- Rotation must not reset the journey or return to origin.

### 6.3 Process recreation (N2)

- Android may restore UI-local identifiers from saved instance state: screen identifier, picker target, search query, selected POI IDs, confirmation POI ID.
- `JourneyViewModel` is recreated. `loadCampus()` runs again.
- Do not promise restoration of origin, destination, route, steps, or step index.
- Re-resolve restored POI identifiers against the currently loaded POI collection. If a POI ID no longer exists, discard it and fall back.
- Reconcile the restored screen against actual available journey data after initialization.
- A saved N5 dialog-open flag may be restored only if `currentScreen == JOURNEY_COMPLETE` and the completion state is valid after reconciliation. If the completion state is not valid, dismiss the dialog and fall back per §6.5. Do not promise durable dialog restoration.
- Process recreation remains best-effort. A restored screen identifier is a hint, not a guarantee.

### 6.4 Force-stop and clear app data (N2)

- No restoration. Start at `ORIGIN_VOICE` with fresh state.
- Force-stop: process/task state is gone; copied campus files remain; permissions remain.
- Clear app data: app-private campus files are gone; the data source recreates them; microphone permission may be requested again.
- Both must start at origin and must not be reported as restoration failures.

### 6.5 Reconciliation gate and fallback

Non-negotiable rules:

1. Never render `STEP_GUIDANCE` without valid, non-empty route steps.
2. Never render route confirmation as READY unless readiness is re-verified after initialization.
3. Reconcile the restored screen with actual `JourneyState` after initialization.
4. If required state is unavailable, return to the nearest valid screen in the existing six-screen flow.
5. Do not invent origin, destination, route, step, distance, or progress data.
6. Use only existing `VoiceNavScreen` and `JourneyViewModel`/`JourneyState`. No new state machine, persistence layer, or screen value.

Initialization behavior:

- While `JourneyState.engineStatus == STARTING`, a restored non-origin screen may show a transient restoration surface:
  - active theme background;
  - centered 20dp progress indicator;
  - existing “Đang tải…” string;
  - no guidance, no required-route content, no READY status;
  - polite live region, announced once.
- If the restored screen is `ORIGIN_VOICE`, render origin directly; it already handles engine loading/error and is always valid.
- After `engineStatus` becomes `READY`, `ERROR`, or `UNAVAILABLE`, run reconciliation once.
- If campus data is unavailable (`pois.isEmpty()` and `engineStatus` is `ERROR`/`UNAVAILABLE`), reconcile to `ORIGIN_VOICE` with error/retry. Do not render confirmation or guidance.
- If campus data loaded successfully but `pois.isEmpty()` and `engineStatus == READY`, treat this as **campus data empty**, not as a loading failure. Do not render confirmation or guidance. Show the no-data state with the recovery in §6.6 and the relevant screen specification.
- If campus data is ready:
  - `ORIGIN_VOICE`: always valid.
  - `DESTINATION_VOICE`: requires `hasOrigin`; otherwise `ORIGIN_VOICE`.
  - `LOCATION_LIST`, origin target: always structurally valid; restore picker, show loading/error/empty/retry.
  - `LOCATION_LIST`, destination target: requires `hasOrigin`; otherwise `ORIGIN_VOICE`.
  - `ROUTE_CONFIRMATION`: requires `hasOrigin && hasDestination`; otherwise `DESTINATION_VOICE` if origin exists, else `ORIGIN_VOICE`. Render actual `IDLE`/`LOADING`/`READY`/`FAILED`/`EMPTY`/`INVALID`. Start enabled only when `isReady && canEnterGuidance()`.
  - `STEP_GUIDANCE`: requires `hasSteps && hasDestination && isReady`; otherwise `ROUTE_CONFIRMATION` if origin+destination exist, else `DESTINATION_VOICE` if origin exists, else `ORIGIN_VOICE`. Never render guidance with empty, blank, stale, failed, or loading steps.
  - `JOURNEY_COMPLETE`: requires `hasSteps && hasDestination && isReady && isCompleted`; otherwise `ROUTE_CONFIRMATION` if origin+destination exist, else `DESTINATION_VOICE` if origin exists, else `ORIGIN_VOICE`. Never render completion with a placeholder destination, `totalSteps = 0`, or an uncompleted route.
  - Unknown/null saved screen: `ORIGIN_VOICE`.

Fallback precedence:

```text
STEP_GUIDANCE invalid
  -> ROUTE_CONFIRMATION (origin + destination exist)
  -> DESTINATION_VOICE (origin exists)
  -> ORIGIN_VOICE

JOURNEY_COMPLETE invalid
  -> ROUTE_CONFIRMATION (origin + destination exist)
  -> DESTINATION_VOICE (origin exists)
  -> ORIGIN_VOICE

ROUTE_CONFIRMATION invalid
  -> DESTINATION_VOICE (origin exists)
  -> ORIGIN_VOICE

DESTINATION_VOICE invalid
  -> ORIGIN_VOICE

LOCATION_LIST destination-target invalid
  -> ORIGIN_VOICE

LOCATION_LIST origin-target
  -> keep picker; show loading/error/empty/retry
```

Rules:

- Reconciliation may keep the restored screen or move backward. It must never move forward to a later screen.
- Do not auto-enter guidance from a restored confirmation.
- Do not auto-return to guidance after a fallback.
- Do not restore a saved READY boolean. Read current `routeReadiness`.
- If `currentStepIndex` is outside `0..steps.lastIndex`, clamp it; use `0` if missing or invalid. Clamping is a safe correction, not invented data.
- If any step has a blank instruction, fall back.
- If route endpoints do not match current endpoints, the route is stale; fall back.
- Do not fabricate progress or a completion summary.
- The existing defensive `GuidanceUnavailableScreen` remains a final safety net.

### 6.6 Error model and retry (N3)

| Failure | Definition | Recovery | State preserved | State cleared |
|---|---|---|---|---|
| **Campus-data loading failure** | No usable campus snapshot/POI collection; `engineStatus` is `ERROR`/`UNAVAILABLE` | User-initiated “Thử lại” calls existing `loadCampus()` where appropriate; list fallback only if usable POIs exist | Mode; origin/destination IDs may be preserved but must be revalidated against reloaded POIs | Route, steps, step index, route error |
| **Campus data empty** | Campus load succeeds (`engineStatus == READY`) but `pois.isEmpty()`; no usable POIs | Show the no-data state with a user-initiated “Thử lại” that calls `loadCampus()`; system Back remains available. No automatic retry. A visible back/exit action beyond system Back is a **pending product-owner decision**. | Mode; no invented POIs | Route, steps, index, route error; no synthetic fallback |
| **Route failure** | Campus data available and POIs non-empty; endpoints selected; `routeReadiness` is `FAILED`/`EMPTY`/`INVALID`, including route-calculation exceptions | Stay on route confirmation; “Chọn lại lộ trình”; route calculation remains automatic when a valid new destination is selected. Do not call `loadCampus()` as route retry. | Origin, destination, POIs, mode | Route, steps, index; destination may be cleared by choose-again |
| **Engine UNAVAILABLE** | Python/campus data unavailable | Classify by campus-data vs route source. Retry `loadCampus()` only for campus-data loading failure or campus-empty recovery. Do not use it as a route retry. | As above | As above |

Rules:

- No automatic retry loop.
- Repeated failures remain in a stable error state; retry remains user-initiated.
- Campus data empty is not a loading failure. Do not retry indefinitely; retry is user-initiated and may be repeated only by explicit user action.
- Do not present `loadCampus()` as route retry.
- Do not silently fall back to synthetic data or a Kotlin routing implementation.
- Do not send every `ERROR`/`UNAVAILABLE` state to `ORIGIN_VOICE` indiscriminately.
- If campus data is ready (POIs non-empty) and endpoints are valid, a route failure remains on confirmation with the appropriate failure state. This includes route-calculation exceptions.
- If route calculation throws while POIs are non-empty and endpoints are valid, `engineStatus` may be `ERROR`/`UNAVAILABLE`, but the UI must still remain on confirmation and must not call `loadCampus()`.
- Preserve list fallback where usable POIs are already available.

### 6.7 Distance and data honesty (N4)

Production and release rules:

- Surveyed production mode must never display or announce distance, even if a positive value unexpectedly exists.
- Synthetic data must not be presented as production information.
- `total_distance_m = 0.0` means unmeasured. Treat `0.0`, `null`, `NaN`, infinity, and invalid values as unmeasured/unavailable, not zero distance.
- Never display or announce “0 m.”
- Never show route time, ETA, proximity, or safety certification.

Controlled test mode:

Distance may be displayed or announced **only** when all of the following are true:

1. The application is in an explicitly identified and controlled test mode.
2. The route is positively identified as synthetic/test data.
3. The relevant distance value is finite and greater than zero.
4. The total route distance is finite and greater than zero.
5. The test-mode mechanism is not accidentally enabled in production or release distribution.

#### 6.7.1 Test-mode contract

The current project does not contain a verified test-only distance flag. `android/app/build.gradle.kts` defines only `debug` and `release` build types in the inspected configuration. v1.3.1 therefore defines a **required contract**, not an existing flag.

Required contract:

| Requirement | Normative behavior |
|---|---|
| Configuration | A build-time test-only configuration value, proposed name `testModeSyntheticDistance`, defaults to **false**. The exact implementation name may change, but it must be explicit and documented. |
| Activation | May be enabled only by a dedicated test build configuration or instrumentation/test harness. It must not be a user-facing setting, developer toggle, or ordinary production interaction. |
| Debug | A Debug build alone must not enable distance. Debug is not equivalent to test mode. |
| Provenance | `route.dataProvenance` (or equivalent existing route provenance) must be positively `synthetic`; missing/unknown/surveyed provenance disables distance. |
| Step value | The per-step distance must be finite and greater than zero. |
| Total value | The total route distance must be finite and greater than zero. |
| Failed values | `0.0`, `null`, `NaN`, infinity, negative values, and missing values are unmeasured/unavailable and must not render or announce distance. |
| Production/release | Production and release distribution must have the test-only configuration false/absent. Distance must never display or announce, including if synthetic data is unexpectedly loaded. |
| User interaction | No production UI path may activate test mode. |
| Fallback | If the test mechanism is not implemented, distance remains absent. Do not silently switch to N4-A without product-owner approval. |

**Implementation status:** This contract is a required implementation task. The mechanism has **not** been built or verified. Release safety must be proven by inspecting the merged build configuration/release artifact and by automated tests. Do not claim release verification from the mere presence of this specification.

Required tests:

- Production/release + surveyed data → no distance.
- Production/release + synthetic data → no distance.
- Controlled test mode + synthetic + finite positive step and total → distance may display and announce.
- Controlled test mode + surveyed/unknown provenance → no distance.
- Controlled test mode + synthetic + zero total → no distance.
- Controlled test mode + synthetic + zero step → no distance.
- Controlled test mode + synthetic + null/NaN/infinity/negative values → no distance.
- Release-build audit: test-only flag false/absent.
- TalkBack output follows the same pass/fail rules as visual output.

If any condition fails, omit both the visual distance and the `step_distance_announcement`. TalkBack output must follow the same rules as visual output.

### 6.8 Completion Back confirmation (N5)

When the user invokes system Back on `JOURNEY_COMPLETE`:

- Show a confirmation dialog before resetting.
- Title: existing `reset_route_dialog_title` (“Đặt lại hành trình?”); the title wording is part of the pending A8 terminology decision in §7.6.
- Message: approved A8 rehearsal wording.
- Confirm: existing `reset_route_confirm` (“Đặt lại”). Reset the journey and return to `ORIGIN_VOICE`.
- Cancel: approved A8 cancel wording (“Tiếp tục xem”). Remain on `JOURNEY_COMPLETE`.
- TalkBack must announce the dialog title and message.
- Dialog actions must be independently accessible.

Deterministic focus contract:

| Event | Focus/announcement target |
|---|---|
| Dialog opens via system Back | Dialog title, then message. Announce the title once; do not move focus to origin. |
| Cancel | Remain on `JOURNEY_COMPLETE`; return focus to the completion heading “Bạn đã hoàn thành lộ trình.” |
| Confirm | Reset the journey, enter `ORIGIN_VOICE`, then move focus to the origin heading “Bạn muốn xuất phát từ đâu?”. |
| System Back while dialog is open | Treat as Cancel; dismiss the dialog and stay on completion. |
| Focus restoration failure | Fall back to the completion heading; if the completion screen is no longer valid, fall back to the origin heading. |
| Configuration change while dialog is open | Keep the dialog open when the completion state remains valid; restore focus to the dialog title. The dialog-open flag is UI-local `rememberSaveable`. |
| Process recreation while dialog is open | Best-effort only. Restore the dialog only if `JOURNEY_COMPLETE` and a valid completed journey are reconstructed; otherwise dismiss it and fall back per §6.5. Do not promise durable dialog restoration. |
| Predictive Back | Do not preview or commit `ORIGIN_VOICE`. The back outcome is the confirmation dialog; no reset occurs before Confirm. |

Rules:

- Do not reset before confirmation.
- Do not add a seventh screen or new navigation architecture.
- Do not change Back behavior on unrelated screens.
- Use the existing reset-dialog pattern; no new dialog architecture.

---

## 7. Screen specifications

### 7.1 Screen 1 — Origin voice input (`ORIGIN_VOICE`)

**Existing functionality [E][P]**

- Prompt “Bạn muốn xuất phát từ đâu?” (`POD-A8b` approved 2026-12-02).
- Optional static campus diagram preview (“Xem sơ đồ”, `POD-REHEARSAL-EXT` approved 2026-12-02); reference image only, no GPS or live tracking.
- Large mic, speech recognition, Vietnamese fuzzy matching.
- Idle, listening, processing, recognized, error states.
- Recognized-place card and “Dùng điểm này” confirmation.
- “Chọn bằng danh sách” fallback when usable POIs exist; the button is not rendered when POIs are unavailable.
- Permission handling and recognition-error copy.
- No app TTS; TalkBack reads semantics.
- Selects the starting point for rehearsal; does not detect location.
- Confirming a valid origin advances to `DESTINATION_VOICE` per §5.1.1.

**Layout**

- Safe-area top; 24dp start/end; 16dp bottom.
- Top row: “VoiceNavigator” wordmark 14sp semibold at start; provenance banner/chip and optional “Xem sơ đồ” trigger at end.
- Hero: 28/36sp bold, centered: “Bạn muốn xuất phát từ đâu?”
- Guide: 16/24sp, wrapping, centered; existing `tap_to_speak_origin` copy. No 2-line cap. Screen scrolls if needed.
- Status: 56dp min, 16sp, one stable live region.
- Mic: 112dp, 24dp above and below.
- Recognition card: 14dp radius, raised, 2dp primary border; name 18sp, zone 14sp; confirm button 56dp.
- Bottom: secondary “Chọn bằng danh sách” 56dp when usable POIs exist; 16dp above navigation inset.
- Campus-data-empty state (`engineStatus == READY`, `pois.isEmpty()`): hide mic/list fallback; show “Chưa tải được danh sách địa điểm.” with a user-initiated “Thử lại” bound to existing `loadCampus()`. Do not show a list button that opens an empty picker. System Back exits origin.

**Visual changes [V]**

- No duplicate header title; the hero is the only visible title.
- Campus Signage light / Night Navigator dark. **A7 pending for default theme.**
- Mic idle: raised surface + 2dp primary ring; listening: voice-active fill + on-active icon + controlled halo.
- Provenance banner: surveyed caution; synthetic test info/neutral; unknown neutral. Never error color. Use existing strings.
- Avoid duplicate visible title text: top row is a wordmark, not a second screen title.

**Accessibility [P][U]**

- Pane title: `select_origin_title` — “Chọn điểm đi.”
- Heading: `where_are_you` — “Bạn muốn xuất phát từ đâu?”
- Pane title and heading must not be identical.
- Status is the single live-region owner for recognition, campus-data, and route-readiness status on this screen. It is not a required traversal stop. If TalkBack exposes it, it must not repeat the heading or guide. Error cards on this screen are visual + recovery and must not announce the same event again.
- Recognition card is decorative; status carries the recognized place; confirm button is a separate action.
- Do not auto-focus the mic; let TalkBack land on the heading first.

**Required corrections [U]**

- Disable mic and list while `engineStatus == STARTING`; status explains loading.
- On campus-data ERROR/UNAVAILABLE, show an inline error card with “Thử lại” that calls existing `loadCampus()`; keep list fallback only if usable POIs exist. Do not show route-failure retry here.
- On campus data empty (`engineStatus == READY`, `pois.isEmpty()`), show the no-data state and one user-initiated retry; do not render an empty list button. This is a campus-empty recovery, not a loading failure; a visible back/exit action beyond system Back is pending product-owner approval.
- Save screen/UI-local state across rotation per §6.2.
- No placeholder origin; no invented recognition match.
- Permission denial keeps existing message and list fallback when list is available. **A4 pending:** do not add “Mở Cài đặt.”
- No app TTS.

**TalkBack order**

1. Pane title “Chọn điểm đi.”
2. Provenance banner.
3. Heading “Bạn muốn xuất phát từ đâu?”
4. Guide text.
5. Mic button.
6. “Dùng điểm này” when recognized.
7. “Chọn bằng danh sách” only when usable POIs exist; when campus data is empty, “Thử lại” replaces it.

Status is announced on change; it is not a required stop. The order must not reference a list button that is not rendered.

**Acceptance criteria**

- [ ] Exactly one visible screen title; hero is the only visible question.
- [ ] Pane title and heading differ; the question is announced once on entry.
- [ ] Status is announced once per change and is not duplicated by heading/guide.
- [ ] Screen presents origin selection for rehearsal, not location detection.
- [ ] Mic ≥112dp; list button ≥56dp; touch targets ≥48dp.
- [ ] All body text ≥4.5:1; controls ≥3:1.
- [ ] Campus loading disables mic/list and announces loading.
- [ ] Campus-data loading failure shows “Thử lại”; retry uses existing load path; no route retry here.
- [ ] Campus data empty hides the list button and shows the no-data state with one user-initiated retry; no fake POIs.
- [ ] Permission denial has recovery copy and a list fallback only when the list is available; no dead end.
- [ ] At 320dp width and 200% font, no essential text clips; screen scrolls if needed.
- [ ] TalkBack order matches; status is not announced twice; recognition card is silent.
- [ ] Confirming a valid origin advances to `DESTINATION_VOICE` per §5.1.1.
- [ ] No app TTS.
- [ ] Rotation preserves the journey and current screen; process recreation is best-effort per §6.3; force-stop/clear data starts fresh.

---

### 7.2 Screen 2 — Destination voice input (`DESTINATION_VOICE`)

**Existing functionality [E]**

- Prompt “Bạn muốn đến đâu?”
- Same recognition, confirmation, fallback, and error behavior as origin.
- **TC-04:** previously selected origin is kept in state but **not repeated visually or in semantics**. Preserve.
- Back returns to origin.
- Confirming a valid destination advances to `ROUTE_CONFIRMATION` per §5.1.1.
- The list fallback advances to `ROUTE_CONFIRMATION` after confirmation; the button is not rendered when POIs are unavailable.

**Layout**

- Same as origin, with a top-bar back button only.
- Top bar: back arrow 48dp, named “Quay lại”; no screen-question title in the bar.
- Hero: “Bạn muốn đến đâu?” is the only visible question title.
- No origin chip, origin summary, or origin announcement. **[E]**
- Same mic, status, recognition card, confirm, list fallback.
- Campus-data-empty state: hide mic/list fallback; show “Chưa tải được danh sách địa điểm.” with a user-initiated “Thử lại”; no empty list button.
- No 2-line cap; scrolls at large font.

**Visual changes [V]**

- Same Campus Signage/Night Navigator treatment.
- Top bar back arrow 48dp, named “Quay lại.”
- **No app-bar title and no duplicate question title.** The hero is the only visible question.
- No other structural change.

**Accessibility [P][U]**

- Pane title: `select_destination_title` — “Chọn điểm đến.”
- Heading: `where_do_you_want_to_go` — “Bạn muốn đến đâu?”
- Pane title and heading must not be identical.
- Exactly one semantic heading for the question: the hero. The top bar has no title and no heading semantics.
- Status is the single live-region owner for recognition, campus-data, and route-readiness status on this screen; it is not a required traversal stop. Error cards do not duplicate the same announcement.
- Do not add an origin recap. A2 remains rejected.

**Required corrections [U]**

- Same loading/error/permission/state-saving corrections as origin.
- Resolve the current app-bar/header title + hero duplicate: remove or clear the app-bar question title so only the hero heading remains.
- On campus data empty, show the no-data state and one user-initiated retry; do not render an empty list button.
- Do not add an origin recap chip.
- No app TTS.

**TalkBack order**

1. Pane title “Chọn điểm đến.”
2. Back button.
3. Hero heading “Bạn muốn đến đâu?”
4. Guide text.
5. Mic.
6. “Dùng điểm này” when recognized.
7. “Chọn bằng danh sách” only when usable POIs exist; when campus data is empty, “Thử lại” replaces it.

Status is announced on change; not a required stop. The order must not reference a list button that is not rendered.

**Acceptance criteria**

- [ ] Origin is not displayed and not announced. **[E]**
- [ ] Exactly one visible question title: the hero.
- [ ] Exactly one semantic heading for the question: the hero; the top bar has no title/heading.
- [ ] Pane title and heading differ; the question is announced once on entry.
- [ ] Back button returns to origin.
- [ ] Confirming a valid destination advances to `ROUTE_CONFIRMATION` per §5.1.1.
- [ ] List fallback is rendered only when usable POIs exist; campus-empty state shows retry, not an empty list button.
- [ ] Mic/status/confirmation behavior matches origin.
- [ ] Loading/error/permission states match origin.
- [ ] At 200% font, title and guide wrap without clipping.
- [ ] TalkBack order matches; no duplicate recognition or title announcement.
- [ ] No TTS.
- [ ] Rotation preserves destination-screen journey state; process recreation best-effort; force-stop starts fresh.

---

### 7.3 Screen 3 — Location picker (`LOCATION_LIST`)

`LOCATION_LIST` has two accessibility modes but remains one `VoiceNavScreen`.

#### 7.3.1 Picker mode

**Existing functionality [E]**

- Full-screen POI search and grouped list.
- Search matches Vietnamese with/without diacritics.
- Selecting a row enters confirmation mode.
- Back from picker returns to origin/destination.
- Other endpoint disabled with a label.
- No bottom sheet in current flow; full-screen picker is current behavior.

**Layout**

- Top app bar: 56dp, back 48dp, heading “Chọn điểm đi” / “Chọn điểm đến.”
- Search field: 56dp, persistent label “Tìm kiếm địa điểm,” placeholder example.
- List: 72dp rows, grouped by zone; sentence-case zone headings; 24dp marker; 17sp name; 14sp zone; check icon for selected.
- Bottom safe inset.

**Accessibility order — picker mode**

1. Pane title `choose_poi` — “Chọn địa điểm.”
2. Back button.
3. Heading “Chọn điểm đi” / “Chọn điểm đến.”
4. Search field (label, value, clear action).
5. Zone section headings.
6. POI rows.

- Pane title and heading must differ.
- Zone headings are section headings, not top-level headings.
- Selecting a POI moves accessibility focus to the confirmation action.
- Do not leave hidden picker rows in the active traversal.

**Required corrections [U]**

- Distinguish no data from no search results:
  - Campus-data loading failure (`pois.isEmpty()`, `engineStatus` `ERROR`/`UNAVAILABLE`): “Chưa tải được danh sách địa điểm.” + one user-initiated retry via existing `loadCampus()`.
  - Campus data empty (`pois.isEmpty()`, `engineStatus == READY`): same no-data message + one user-initiated retry; system Back remains available. Do not render an empty search/list. A visible back/exit action beyond system Back is pending product-owner approval.
  - Non-empty query and no matches: existing `no_matching_pois`.
  - Empty query and no matches: no-data state, not “Không tìm thấy … "".”
- Add persistent search label; clear button 48dp.
- Expose selected state on radio rows; whole row tappable; one merged accessible name.
- Preserve search/selection across rotation. Process recreation best-effort per §6.3.

#### 7.3.2 Confirmation mode

**Behavior**

- Selecting a row transitions to confirmation within `LOCATION_LIST`.
- Pane title: `poi_confirmation_pane_title` — “Xác nhận địa điểm.”
- Confirm action: “Dùng điểm này,” accessible name includes selected place/zone.
- Change-selection action: “Chọn lại địa điểm.”
- Selected-place card is decorative; do not expose it as a duplicate accessibility node.
- No top-level heading in confirmation mode; the pane title and confirm action carry context.
- Visual header title, if shown, is decorative and must not become a second heading (`clearAndSetSemantics`).
- System Back and the visible Back button return to picker mode, not the previous application screen.
- Back/“Chọn lại địa điểm” returns to picker and restores focus to the selected row when possible, or search when appropriate.
- Confirm origin → `DESTINATION_VOICE`; confirm destination → `ROUTE_CONFIRMATION` per §5.1.1.

**Accessibility order — confirmation mode**

1. Pane title “Xác nhận địa điểm.”
2. Back button (visible top-bar Back; included in traversal).
3. “Dùng điểm này” (accessible name includes selected place/zone).
4. “Chọn lại địa điểm.”

Initial focus after row activation is the confirm action. The Back button remains reachable by backward traversal. No hidden search/zone/POI rows are in the active traversal.

**Required corrections [U]**

- Request focus on the confirm action after row activation. Use a deliberate focus request, not an async auto-focus.
- Do not duplicate selected-place name/zone in the card and the confirm action.
- Do not add another `VoiceNavScreen`.
- Preserve picker search/selection across rotation; confirmation POI ID may be restored best-effort and re-resolved.
- Add the visible Back button to the confirmation traversal order; do not leave it as a system-Back-only action.

**Acceptance criteria**

- [ ] Picker mode pane title and heading differ.
- [ ] Confirmation mode pane title is “Xác nhận địa điểm.”
- [ ] Selecting a row moves TalkBack focus to “Dùng điểm này.”
- [ ] Confirmation traversal includes the visible Back button.
- [ ] No hidden picker rows are in the active traversal.
- [ ] Selected-place card is not a duplicate node.
- [ ] Back/change selection returns to picker and restores focus to the selected row or search.
- [ ] System Back from confirmation returns to picker, not the previous screen.
- [ ] Confirm origin returns to `DESTINATION_VOICE`; confirm destination returns to `ROUTE_CONFIRMATION`.
- [ ] Campus-data loading failure and campus-data-empty each show no-data + one user-initiated retry; no empty list.
- [ ] No-data and no-results states are distinct and actionable.
- [ ] Selected row exposes radio role and selected state; disabled reason is spoken.
- [ ] At 200% font, rows grow; names wrap; no essential truncation.
- [ ] 48dp targets; 3:1 field boundary.
- [ ] No duplicate selected-place announcement.
- [ ] Rotation preserves search/selection; process recreation best-effort; force-stop starts fresh.

---

### 7.4 Screen 4 — Route confirmation (`ROUTE_CONFIRMATION`)

**Existing functionality [E]**

- Shows origin, destination, route readiness, instructions.
- Start enabled only when route is READY; activating Start enters `STEP_GUIDANCE` only when `canEnterGuidance()` is true (§5.1.1).
- Choose again clears destination and returns to destination screen.
- Back returns to destination.
- Route readiness prevents loading/failed/empty/stale routes from entering guidance.

**Layout**

- Top app bar: back, heading “Xác nhận hành trình.”
- Pane title: “Xác nhận hành trình từ [origin] đến [destination].”
- Endpoint card: 14dp radius, 18dp padding; origin/destination rows with 36dp markers and 2dp connector; names 18sp, wrapping, no truncation.
- Summary line: **A6 pending.** Baseline omits the step count.
- Safety/provenance banner: `surveyed_banner` or `synthetic_banner`; `not_safe_note` below it. Unknown provenance uses the neutral unknown banner. Provenance is static, not a live region.
- Status row: 18dp spinner + message; live region; render actual `IDLE`/`LOADING`/`READY`/`FAILED`/`EMPTY`/`INVALID`.
- Bottom actions: primary “Tập trước lộ trình” (`POD-CTA-REHEARSAL` approved 2026-12-02) 56dp; secondary “Chọn lại lộ trình” 56dp; 12dp gap; 16dp + navigation inset, no fixed 132dp spacer.
- Route ribbon preview: abstract, decorative, not a map; see §2.3.

**Visual changes [V]**

- Campus Signage surface; endpoint card is the visual anchor.
- Start disabled state clearly outlined/muted, not primary fill.
- Route ribbon preview; no fake map tiles or geography.
- Provenance uses provenance colors, never error red for synthetic. Operational errors use error colors.

**Required corrections [U]**

- Reorder accessibility composition: context before action. The current screen composes actions first; change to summary → safety/provenance → actions. Status is a live region, not a required focus stop.
- Show “Đang tìm tuyến đường…” while loading; keep Start disabled.
- On route failure, show the engine’s explanatory message and keep “Chọn lại lộ trình.”
- Route-calculation exceptions with usable campus data and valid endpoints are route failures: remain on confirmation, show failed/error state, keep Start disabled, do not call `loadCampus()`.
- Do not show a “retry” that implies a new route is available; route calculation is automatic (`POD-N3` reaffirmed 2026-12-02).
- Start label remains “Tập trước lộ trình”; loading state uses status text, not a label swap that loses the action name.
- No distance; no “0 m”; no route time/ETA/safety certification.
- Do not send a route failure to origin; stay on confirmation/recovery.
- Endpoint names wrap; no `maxLines = 1`.

**TalkBack order**

1. Pane title with origin/destination.
2. Back button.
3. Heading “Xác nhận hành trình.”
4. Endpoint summary (origin, destination, instructions).
5. Step count only if A6 approved.
6. Safety/provenance note.
7. “Tập trước lộ trình.”
8. “Chọn lại lộ trình.”

Status is announced on change; not a required focus stop.

**Acceptance criteria**

- [ ] Pane title and heading differ.
- [ ] No “0 m” or fabricated distance anywhere.
- [ ] No route time, ETA, or live-navigation claim.
- [ ] If A6 is not approved, no step-count row; if approved, uses `steps.size`.
- [ ] Start enabled only for READY; disabled state visibly distinct and announced.
- [ ] Start enters `STEP_GUIDANCE` only when READY and `canEnterGuidance()` is true.
- [ ] `IDLE`, `LOADING`, `READY`, `FAILED`, `EMPTY`, `INVALID` show correct copy/recovery.
- [ ] Provenance and safety note visible before guidance; provenance is not an error state.
- [ ] TalkBack hears context before actions; no duplicate status.
- [ ] At 200% font, endpoint names wrap; content scrolls; actions reachable.
- [ ] Back and Choose again return to destination.
- [ ] Route ribbon decorative and not announced.
- [ ] No new route data or map.
- [ ] Route failure with valid endpoints stays on confirmation, not origin.
- [ ] Route-calculation exception with non-empty POIs and valid endpoints stays on confirmation; no `loadCampus()` retry.

---

### 7.5 Screen 5 — Step guidance (`STEP_GUIDANCE`)

**Existing functionality [E][P]**

- Destination header, step progress, direction symbol, 36sp instruction, distance only under N4, final-step message, landmark card, header reset button (`48.dp`, always accessible in normal and all reroute paused states), repeat button, and simulated blockage reporting/rerouting (`POD-REHEARSAL-EXT` approved 2026-12-02).
- **All modes (`POD-A1` approved 2026-12-02):** Previous/Next/Complete remain visible during normal guidance; Next is the first accessible control.
- **Touch-only mode (TalkBack OFF, no other accessibility service / touch exploration / external keyboard):** swipe left/right changes steps alongside visible Next/Previous controls, with `swipe_navigation_hint`.
- **TalkBack / Switch Access / external keyboard / other accessibility service (`POD-N1`):** app horizontal swipe is disabled to prevent gesture conflicts; mode-appropriate hint applies.
- **Simulated blockage & reroute (`POD-REHEARSAL-EXT`):** user can simulate a blocked segment (“Báo đoạn bị chặn”), compute an alternative route from the nearest confirmed landmark, confirm the anchor landmark (“Tôi đang ở mốc này”) before resuming, or undo (“Hoàn tác báo chặn”). This is strictly a pre-trip rehearsal simulation, not real-world obstacle detection or live GPS tracking. While rerouting pauses guidance (`SEARCHING`, `CONFIRM_LOCATION`, `NO_ROUTE`, `ERROR`), step controls yield to confirmation/undo actions while the header reset button stays available.
- Reset confirmation dialog; one 180ms haptic when entering final step.
- Invalid/empty steps show `GuidanceUnavailableScreen`.
- **Step summary announcement contract:** the current implementation relies on a dynamic pane title. That mechanism is unverified on physical TalkBack. v1.3.1 baseline is one stable polite live region on a fixed semantic node for the step summary; the pane title remains static destination context. If device testing proves dynamic pane-title changes are reliably announced, the live region may be removed and the pane title may carry the summary instead — never both.
- Instruction is not a separate traversal stop; the step live region carries progress, instruction, optional test distance, landmark, and final-step notice.
- Guidance is for rehearsing the sequence, not live in-motion navigation.

**Layout**

- Top app bar: back 48dp; heading “Đến [destination]” 22sp; reset 48dp.
- Pane title: static “Hướng dẫn đến [destination]” (no step summary). Use a required static resource such as proposed `guidance_pane_title` = “Hướng dẫn đến %1$s”; do not use `guidance_step_pane_title` with a step summary while the live region is active. The dynamic step summary is in the stable polite live region.
- Progress row: “Bước X trên Y” 14sp; 8dp continuous track; current fill primary. Visual only; step summary carried by the step live region.
- Direction disc: 160dp/72dp arrow.
- Instruction: 36/44sp bold, centered, wrapping.
- Distance: only under N4 controlled test mode; 24sp; omit entirely otherwise; never “0 m.”
- Final-step message: 14sp, primary.
- Landmark card: 14dp radius, 16dp padding, 40dp pin, label “Mốc nhận diện,” text 16sp; wraps; no photo requirement.
- Hint: 14sp, centered, high contrast; depends on N1 service policy.
- Bottom controls: per N1; Next/Complete 60dp primary and Previous 60dp secondary; 12dp gap; Next first in semantics, visually end-aligned.
- Scrollable content area; actions outside the scroll.

**Visual changes [V]**

- Campus Signage light / Night Navigator dark.
- Route ribbon becomes the progress track; each step fills a segment; segment count represents step index, not distance; no more than 7 visible segments; for more steps, continuous track.
- Direction disc uses primary; no glow.
- Landmark card visually elevated through border/surface, not shadow.
- Reset icon gets a 48dp accessible name; no visual text needed.
- Sentence-case “Bước X trên Y”; avoid all-caps.
- No fixed 132dp spacer.

**Required corrections [U][P]**

- Make reset icon accessible: remove `clearAndSetSemantics`; name “Đặt lại hành trình.” Aligns with TC-12.
- Apply N1 service policy for controls, swipe, and hint; see §9.2.
- Improve the hint: 14sp, high contrast; visible without scrolling.
- Use a dp/velocity-based swipe threshold, not a raw 96px threshold. **[A]**
- Content scrolls at large text; actions remain fixed.
- Keep one 180ms haptic on final step; no other haptics.
- Reduce Motion: no looping motion; mic-halo rules apply to Screens 1/2, not this screen.
- Use the stable step live region as the baseline announcement owner. Do not rely on dynamic pane-title changes unless physical-device verification proves they are reliably announced and the live region is removed to avoid duplication.
- Mark the automatic step-change announcement as **pending physical-device verification** until tested.
- [X] Do not add app-level spoken guidance.
- [P] `POD-A1` (approved 2026-12-02): keep Next/Previous controls visible in all modes during normal guidance while keeping swipe enabled in touch-only mode and disabled when accessibility/keyboard is active.
- [P] `POD-REHEARSAL-EXT` (approved 2026-12-02): keep header reset (`IconButton`, `48.dp`, `traversalIndex = 1f` inside `isTraversalGroup = true`) reachable across normal guidance and all reroute paused phases (`SEARCHING`, `CONFIRM_LOCATION`, `NO_ROUTE`, `ERROR`) for TalkBack, Switch Access, and external keyboard users.

**TalkBack order — TalkBack enabled**

1. Pane title: static “Hướng dẫn đến [destination].”
2. Heading “Đến [destination].”
3. “Bước tiếp theo” / “Hoàn tất hành trình” (first control).
4. “Bước trước” (disabled at step 1).
5. Back button.
6. “Đặt lại hành trình.”
7. Hint text (static; not a control).

The step live region is announced on step change; it is not a required traversal stop and must not be duplicated by the pane title.

**Step-change announcement test (pending physical-device verification)**

1. Enable TalkBack.
2. Enter `STEP_GUIDANCE`.
3. Activate “Bước tiếp theo.”
4. Verify the next step is announced.
5. Verify the announcement communicates progress and the full instruction.
6. Verify optional test-only distance and landmark information follow N4 and §6.7.
7. Verify the final-step notice is announced when entering the final step.
8. Verify no duplicate announcement from the pane title, heading, instruction, or another live region.
9. Repeat with Previous and with the initial entry; record whether the announcement is reliable.
10. If the live-region mechanism is unreliable, do not claim success; document the device failure and keep the acceptance open.

**TalkBack OFF — no other relevant accessibility service (`TC-09` amended by `POD-A1`, 2026-12-02)**

- Next/Previous controls remain visible during normal guidance (`POD-A1`).
- Swipe left/right changes step; visible `swipe_navigation_hint` remains.
- System back returns to confirmation.
- Header reset remains visible and tappable in normal guidance and all reroute paused phases.
- Swipe navigation remains approved (`X4` rejected); do not remove without a product-owner decision.

**Switch Access, external keyboard, other services**

- Controls visible and focusable (including header reset `IconButton`); app swipe disabled; hint per N1 policy. See §9.2.
- Do not treat these as TalkBack for TC-09 acceptance.

**Acceptance criteria**

- [ ] Progress reads “Bước X trên Y”; never a fraction such as “một phần tư.”
- [ ] Instruction is 36sp and wraps; no clipping at 200% font.
- [ ] Distance absent unless N4 controlled test conditions pass; never “0 mét.”
- [ ] Landmark card uses existing verified landmark text only; “Dấu hiệu đích đến” is a destination landmark cue, not a physical-arrival claim.
- [ ] TalkBack ON shows Next/Previous; Next first accessible control; no app swipe conflict.
- [ ] TalkBack OFF with no other service keeps Next/Previous visible (`POD-A1`) alongside swipe + hint. **[P]**
- [ ] Switch Access/keyboard follow N1 separate policy; controls and header reset usable and focusable; no competing swipe.
- [ ] Header reset (`48.dp`, `traversalIndex = 1f`) stays accessible in normal guidance and across all reroute paused phases (`SEARCHING`, `CONFIRM_LOCATION`, `NO_ROUTE`, `ERROR`); confirmation dialog reachable.
- [ ] Simulated blockage reporting, rerouting, landmark confirmation, and undo behave strictly as pre-trip rehearsal simulations without GPS or obstacle-sensing claims (`POD-REHEARSAL-EXT`).
- [ ] Exactly one 180ms haptic on entering final step; none on rotation.
- [ ] Content scrolls at large font; actions reachable.
- [ ] No TTS; the single polite step live region is the announcement owner, with static pane title and no duplicate.
- [ ] Activating Next announces the next step summary exactly once; progress, instruction, optional test distance, landmark, and final-step notice are communicated. **Pending physical-device verification.**
- [ ] Empty/invalid steps show unavailable screen, not a fake “1/1.”
- [ ] Screen presents a rehearsal sequence, not live in-motion guidance.
- [ ] Completing the final step advances to `JOURNEY_COMPLETE` per §5.1.1.

---

### 7.6 Screen 6 — Journey complete (`JOURNEY_COMPLETE`)

**A8 approved copy [P]**

| Resource | Approved wording |
|---|---|
| `journey_completed_title` | **Bạn đã hoàn thành lộ trình** |
| `journey_arrival_message` | **Bạn đã xem hết lộ trình đến %1$s** |
| `journey_arrival_heading` | **Hoàn thành lộ trình** |
| `reset_route_dialog_message` | **Bạn có chắc muốn kết thúc buổi xem lại lộ trình và chọn lại từ đầu không?** |
| `reset_route_cancel` | **Tiếp tục xem** |

Rules:

- Do not use “Bạn đã đến đích” as the completion message.
- Do not imply the user is currently walking.
- Keep terminology consistent across Screen 5, Screen 6, dialogs, and accessibility announcements.
- Preserve the six-screen flow.
- Do not modify Python-generated route instructions or campus data.
- The completion screen marks the end of the rehearsal, not physical arrival.
- Existing hardcoded completion summary copy (“Bạn đã xem hết N bước hướng dẫn của hành trình.”) is already rehearsal-completion language and remains; move it to `strings.xml` if not already.
- The old `journey_arrival_heading`/`journey_arrival_message` are not unreachable: `JourneyCompleteScreen` uses the message as its pane title. Do not repeat the old “unreachable `StepControls`” claim.

**Related copy proposal — PENDING PRODUCT-OWNER APPROVAL**

The approved A8 strings above are fixed. The following related strings still mix “hành trình” and “lộ trình.” They are proposals only; do not apply them without approval.

| Resource | Current / proposed | Status |
|---|---|---|
| Completion overline | Current “Hoàn thành hành trình” → proposed “Hoàn thành lộ trình” | **Pending approval** |
| Completion summary | Current “Bạn đã xem hết N bước hướng dẫn của hành trình.” → proposed “…của lộ trình.” | **Pending approval** |
| `reset_route_dialog_title` | Current “Đặt lại hành trình?” → proposed “Kết thúc buổi xem lại lộ trình?” | **Pending approval** |
| `reset_route_confirm` | Current “Đặt lại” (no term) | Keep; no change needed |
| `reset_route_cancel` | Approved “Tiếp tục xem” | Approved via A8 |
| `guidance_complete_action` | Current “Hoàn tất hành trình” → proposed “Hoàn tất lộ trình” or “Hoàn tất buổi xem lại” | **Pending approval** |
| `start_another_journey_action` | Current “Bắt đầu hành trình khác” → proposed “Bắt đầu lộ trình khác”; `POD-A3` independent reset behavior approved | **Pending approval** (copy only) |
| `exit_app_action` | Approved “Thoát ứng dụng” (`POD-A3`, 2026-12-02) | **Approved via POD-A3** |

If the pending proposals are not approved, keep the current strings and record the mixed terminology as an accepted limitation; do not silently change A8. Under `POD-A3` (approved 2026-12-02), Screen 6 exposes two independent actions: “Bắt đầu hành trình khác” (resets to `ORIGIN_VOICE`) and “Thoát ứng dụng” (exits the app via `finishAffinity()`). Until the remaining related-copy proposals are approved, the approved A8 and A3 strings above are authoritative, and the remaining strings are explicitly pending rather than silently changed.

**Optional naturalness note (not approved):** “Bạn đã xem hết các bước của lộ trình đến %1$s” may be more natural Vietnamese than “Bạn đã xem hết lộ trình đến %1$s.” This is an optional copy-review note only; do not apply it without product-owner approval.

**Layout**

- No top app bar; completion is a terminal moment.
- 24dp margins; 24dp top/bottom.
- Overline: “Hoàn thành hành trình” 12sp, primary (sentence case; no all-caps body). **Proposed “Hoàn thành lộ trình” pending approval; see related copy table.**
- Seal: 128dp circle, 64dp check, success container.
- Heading: “Bạn đã hoàn thành lộ trình” 32sp bold.
- Destination: 24sp semibold, primary.
- Summary: “Bạn đã xem hết N bước hướng dẫn của hành trình.” 16sp, secondary; from `strings.xml` when `totalSteps > 0`. **Proposed “của lộ trình” pending approval.**
- Actions bottom (`POD-A3` approved 2026-12-02): primary “Bắt đầu hành trình khác” (`leadingIcon = ic_refresh`) 56dp; secondary “Thoát ứng dụng” 56dp; 12dp gap; 16dp + navigation inset.

**Visual changes [V]**

- Campus Signage success treatment; no confetti.
- Seal uses success container and check; title hierarchy.
- Sentence-case overline; no all-caps body.
- Actions have distinct emphasis.

**Required corrections [U][P]**

- Reorder semantics: context first (heading, destination, summary), then actions. Current actions are composed first.
- Move hardcoded completion copy into resources.
- **A3 approved (`POD-A3`, 2026-12-02):** “Bắt đầu hành trình khác” invokes `onStartNewJourney()` (resets route and returns to `ORIGIN_VOICE`); “Thoát ứng dụng” invokes `onExitApp()` (`finishAffinity()`) independently without calling reset.
- **A8 approved:** update completion title, pane title, heading, reset-dialog message, cancel string, and TC-11.
- **N5 approved:** system Back opens confirmation dialog; confirm resets to origin and focuses the origin heading, cancel stays and focuses the completion heading; exact behavior in §6.8.
- No placeholder destination; if `destinationPoi` is null or `totalSteps == 0`, do not render completion; fall back per §6.5.
- No app TTS.

**TalkBack order and announcement sequence**

1. Pane title “Bạn đã xem hết lộ trình đến [destination].”
2. Heading “Bạn đã hoàn thành lộ trình.”
3. Destination name.
4. Summary.
5. “Bắt đầu hành trình khác.”
6. “Thoát ứng dụng.”

“Announced once” means each semantic node is announced once when it becomes the focus/context; it does not mean the pane title and heading collapse into one utterance. The expected sequence is:

1. Screen/pane context: pane title, once.
2. Heading focus: heading, once.
3. User traversal: destination, summary, then actions, each once.

An unwanted duplicate is a second announcement of the same completion message through an additional live region, `announceForAccessibility`, or a repeated pane-title change. The pane title + heading sequence is expected context, not a duplicate.

System Back opens the reset confirmation dialog per §6.8. Cancel returns focus to the completion heading; Confirm resets and focuses the origin heading.

**Forward actions:**

- “Bắt đầu hành trình khác” → `ORIGIN_VOICE`, reset route (`POD-A3`).
- “Thoát ứng dụng” → exits application via `finishAffinity()` independently without calling reset (`POD-A3`).
- System Back → completion reset dialog; no transition until Confirm.

**Acceptance criteria**

- [ ] Completion uses approved rehearsal-completion copy; no physical-arrival claim.
- [ ] Pane title and heading use A8 wording.
- [ ] The expected sequence is pane title once, heading once, then user-traversed destination/summary/actions.
- [ ] No additional completion live region, `announceForAccessibility`, or duplicate pane-title change repeats the completion message.
- [ ] Seal decorative; heading and pane title carry meaning.
- [ ] Context is read before actions.
- [ ] Both actions reachable with independent callbacks (`POD-A3`): “Bắt đầu hành trình khác” resets and returns to `ORIGIN_VOICE`; “Thoát ứng dụng” invokes only the exit callback (`finishAffinity()`).
- [ ] Step summary (`totalSteps > 0`) remains visible and readable above the actions.
- [ ] At 200% font, title/destination/summary wrap; actions reachable.
- [ ] No confetti or looping celebration.
- [ ] System Back opens confirmation dialog; Confirm resets to origin and focuses the origin heading; Cancel stays and focuses the completion heading; no reset before confirmation.
- [ ] No placeholder destination or zero-step summary.
- [ ] No TTS.
- [ ] TC-11 procedure in §9.6 passes with the approved rehearsal-completion sequence.

---

## 8. Loading, error, empty, listening, and confirmation states

### 8.1 State table

| State | Trigger | Visual | Copy | TalkBack / action |
|---|---|---|---|---|
| **App/data loading** | `EngineStatus.STARTING` | Status text + inline spinner; mic/list disabled | “Đang tải dữ liệu khuôn viên…” | Polite live region; no action until ready |
| **Campus-data loading error** | `ERROR`/`UNAVAILABLE` with no usable POIs | Inline error card; error surface; retry | Existing engine message or “Chưa tải được dữ liệu khuôn viên. Vui lòng thử lại sau.” | Status live region owns the announcement; error card is visual/recovery; “Thử lại” visible; no route retry |
| **Campus data empty** | Campus load succeeds (`READY`) but `pois.isEmpty()` | No-data state with explanation and one user-initiated retry | “Chưa tải được danh sách địa điểm.” | Status/no-data node announces once; retry action; no empty list; no automatic loop |
| **No search results** | Query has no matches | Empty state echoing query | `no_matching_pois` | Polite; clear search action |
| **Provenance unknown/loading** | Provenance not yet known | Neutral provenance label or hidden | Existing unknown/loading treatment | Static; not an error; no live region |
| **Provenance surveyed** | Surveyed data | Caution provenance banner | `surveyed_banner` | Static; not an error |
| **Provenance synthetic test** | Synthetic test data | Info/neutral test banner | `synthetic_banner` | Static; not an error; production must not use synthetic |
| **Voice idle** | No recognition active | Mic idle ring; hint | Existing guide hint | Name: “Nút micro nói tên địa điểm” |
| **Listening** | Mic activated | Voice-active fill; controlled halo | “Đang lắng nghe…” | Live region polite; mic name changes to “Đang nghe giọng nói, chạm để hủy nhận diện” |
| **Processing** | Speech ended | Status text; mic disabled | “Đang xử lý giọng nói…” | Polite; do not duplicate |
| **Recognized** | Exactly one match | Recognition card + confirm | “Đã nhận diện: [name]. Nhấn nút Dùng điểm này để xác nhận.” | Card silent; confirm next; no auto-focus jump |
| **Recognition error** | No match, ambiguous, timeout, network, service | Status text; list fallback | Existing specific error string | Status live region owns the announcement; list fallback available; no second error-card announcement |
| **Permission denied** | Mic permission denied | Error card + list fallback | Existing `voice_permission_denied` | Status live region owns the announcement; error card visual/recovery; list fallback only when POIs exist; no A4 settings action |
| **Picker confirmation** | POI row selected | Confirmation mode; pane title change | “Xác nhận địa điểm” | Focus moves to “Dùng điểm này” |
| **Route IDLE** | Endpoints valid; calculation not started | Endpoint card; Start disabled | “Chưa có tuyến đường. Vui lòng chờ trong giây lát hoặc chọn lại lộ trình.” | Polite; Start disabled |
| **Route loading** | Calculation running | Spinner + status; Start disabled | “Đang tìm tuyến đường…” | Polite; Start announced disabled |
| **Route ready** | Valid route | Endpoint card + safety; Start enabled | “Tuyến đường đã sẵn sàng.” | Polite; Start enabled |
| **Route failed / no route** | Campus data ready; route failure | Confirmation error state; no Start | Engine message or `route_status_failed` | Assertive; “Chọn lại lộ trình”; no `loadCampus()` retry |
| **Route empty/invalid** | No steps or stale/invalid | Confirmation error state; no guidance entry | `route_status_empty` / `route_status_invalid` | Assertive; choose again |
| **Guidance unavailable** | Empty/blank steps | Defensive screen; no fake step counter | Existing `guidance_unavailable_*` | The defensive message is the single assertive announcement owner; pane title/heading are not live; back to confirmation |
| **Step change** | Next/Previous or initial step | Visual step update | Step summary live region | Single polite live region announces once; no dynamic pane-title duplicate; pending physical-device verification |
| **Final step** | Last step | “Đây là bước cuối cùng.”; button becomes Complete when controls visible | `final_step_message` | Included in the step live region; single 180ms haptic; no repeat on rotation |
| **Reset confirmation** | Reset tapped | Dialog with title/body/actions | Existing reset title (pending A8-related copy) + A8 message/cancel | Focus enters dialog title; Cancel returns to trigger; no reset before confirmation |
| **Restoration pending** | Saved screen restored; initialization running | Neutral themed background; 20dp spinner | “Đang tải…” | Polite once; back → origin; no guidance/READY |
| **Restored screen invalid** | Reconciliation finds missing state | Nearest valid screen | Normal screen copy | No “restoration failed” announcement unless engine error requires it |
| **Completion** | Rehearsal finished | Seal, heading, destination, summary | A8 strings | Pane title once, heading once, then user traversal; no separate completion live region |
| **Completion reset confirmation** | System Back on completion | Dialog | A8 message/cancel; reset title pending the A8-related copy decision | Focus enters dialog title; Cancel returns to completion heading; Confirm resets and focuses origin heading |

### 8.2 State rules

- No impossible combinations: loading and error never appear together; success is never shown while pending.
- Every error state has a way out: retry, choose again, list fallback, or back.
- State retention follows §6.2–6.4.
- Do not claim entered/search state survives process death beyond best-effort UI-local restoration.
- Pending is never shown as success.
- No live-location or in-motion state exists.
- Provenance is not an error state.
- Campus data empty (`READY` + no POIs) is not a loading failure; it has its own no-data recovery.
- A route failure with usable campus data and valid endpoints stays on confirmation; do not send it to origin. This includes route-calculation exceptions.
- A campus-data loading failure may fall back to origin with retry; do not render confirmation or guidance.
- **One announcement owner per event.** Status text owns dynamic status/recognition/campus/route status by default. Error cards are visual/recovery unless they are the only live-region owner. Guidance-unavailable owns one assertive message. Completion uses pane title + heading sequence, not an extra live region.
- No silent synthetic fallback.

### 8.3 Provenance and status rules

- Provenance banner is static; not a live region.
- Operational errors use the Error card, not the provenance banner.
- Unknown/loading provenance is neutral, not error.
- Synthetic provenance is test-only and informational; production must not load synthetic data. If synthetic data is somehow present in production, show a test-data warning and do not show distance; do not present it as production data.
- Never use color alone to communicate provenance.

### 8.4 Retry and recovery rules

- Campus-data loading failure: user-initiated retry via existing `loadCampus()`; no automatic loop; preserve list fallback if usable POIs exist.
- Campus data empty: no-data state with one user-initiated retry; no automatic loop; no synthetic fallback. A visible back/exit beyond system Back is pending product-owner approval.
- Route failure: stay on confirmation; “Chọn lại lộ trình”; no `loadCampus()` retry; automatic route calculation on valid new destination. Route-calculation exceptions follow this rule.
- Engine `UNAVAILABLE`: classify by campus-data vs route source; retry only campus-data loading/empty; no synthetic fallback.
- Repeated failure: stable error; no automatic retries.

---

## 9. TalkBack semantics and focus orders

### 9.1 Global rules

- **One pane title per screen state.** It names the screen or current context.
- **At most one top-level heading per screen mode.** Section headings are allowed on the picker. Confirmation mode has no top-level heading; the pane title and confirm action carry context.
- **Pane title and heading must not be identical.**
- **Decorative elements are hidden** with `clearAndSetSemantics` or `contentDescription = null`: direction disc, seal, decorative pin/check icons, recognition card, selected-place card.
- **Interactive elements are never cleared from semantics.** The header reset icon is currently cleared; fix it.
- **One announcement owner per event.** Status text owns dynamic status/recognition/campus/route status by default. Error cards are visual/recovery unless they are the only live-region owner. Guidance-unavailable owns one assertive message. Completion uses the pane-title + heading sequence, not an extra live region. Screen 5 uses one stable polite live region for the step summary; the pane title is static.
- **Live regions:** polite for status, listening, processing, recognition, route readiness, and step changes; assertive only for blocking errors and invalid guidance. A live region is announced on change and is not a required traversal stop.
- **Do not duplicate announcements** between a live region, a pane title, a heading, and a focused card. Recognition card is silent; status carries the result. Step pane title and step live region must never both carry the same step summary. Completion pane title and heading are sequential context, not duplicate live-region events.
- **No auto-focus jumps on async updates.** The picker confirmation focus move is a user-triggered action, not an async auto-focus.
- **Buttons expose role, name, and state.** Selected rows expose radio role + selected state.
- **Touch targets:** 48dp minimum; adjacent targets 8dp apart.
- **Custom actions** remain on the primary guidance control: repeat current step, previous, reset. Do not duplicate forward navigation as a custom action.
- **No app TTS.** Do not call `TextToSpeech`, `announceForAccessibility`, or play recorded prompts.
- **No vague “accessibility active” normative rule.** Use N1’s service-specific policy.

### 9.2 N1 accessibility-service policy

Definitions:

- **TalkBack enabled:** the TalkBack accessibility service is enabled. Touch exploration is a separate input mode. Do not use touch exploration alone as proof that TalkBack is enabled.
- **Other relevant accessibility service:** Switch Access, another accessibility service that provides navigation, or an external keyboard.
- **No relevant service:** TalkBack is off and no other navigation accessibility service or keyboard is active.

Policy:

| Active mechanism | Bottom controls | App swipe | Hint |
|---|---|---|---|
| **TalkBack ON**, touch exploration ON | Visible | Disabled | `talkback_navigation_hint` |
| **TalkBack ON**, touch exploration OFF | Visible | Disabled | Existing generic accessibility hint; do not claim horizontal swipe is available |
| **TalkBack OFF, no other relevant service** | Visible (`POD-A1`) | Enabled | `swipe_navigation_hint` — **TC-09 / POD-A1** |
| **Switch Access ON, TalkBack OFF** | Visible and focusable | Disabled | Existing generic accessibility hint; do not imply TalkBack |
| **External keyboard, TalkBack OFF** | Visible and keyboard-focusable | Disabled | Existing generic accessibility hint |
| **Other accessibility service, TalkBack OFF** | Visible and focusable | Disabled | Existing generic accessibility hint |
| **Multiple mechanisms** | Visible | Disabled | Deterministic hint precedence: TalkBack > keyboard > Switch Access > other |

**Multiple-mechanism focus contract:**

- TalkBack + external keyboard: TalkBack owns screen-reader announcement and accessibility focus; the keyboard may separately focus controls. Controls remain reachable by both. The app must not move accessibility focus on keyboard input or move keyboard focus on TalkBack traversal. Hint uses TalkBack.
- TalkBack + Switch Access: TalkBack owns announcement; Switch Access may use accessibility focus. Controls remain reachable. Hint uses TalkBack.
- Keyboard + Switch Access, TalkBack off: both may focus controls; keyboard focus and accessibility focus are separate. Hint uses keyboard (precedence).
- All three: hint uses TalkBack; no app-owned focus stealing; app swipe disabled.
- If a platform cannot expose separate keyboard and accessibility focus, the implementation must not fabricate a second focus system; use the existing Compose/Android focus behavior and document the limitation.

**Detection contract:**

| Signal | Spec meaning | Implementation status |
|---|---|---|
| TalkBack enabled | TalkBack accessibility service is active | Requires implementation; current code does not distinguish TalkBack from other services. |
| Touch exploration | Input mode; not proof of TalkBack | Existing `AccessibilityManager` signal; treat separately. |
| Switch Access enabled | Accessibility service providing switch scanning | Requires implementation/test; exact service detection is implementation-verified. |
| External keyboard | Keyboard input available/active | Requires implementation/test; no current explicit detection. |
| Other screen reader/service | Other accessibility service | Treat as its own policy, not TalkBack. |

Detection requirements:

- The implementation must not use `isTouchExplorationEnabled` as the sole TalkBack predicate.
- `AccessibilityManager` can expose enabled services; exact service identity/package names are OEM-dependent. Do not claim a universal package identifier is reliable without evidence.
- If exact detection is not reliable, use the closest available signal and mark the limitation as unverified; do not silently broaden TC-09.
- Do not introduce a new accessibility architecture or dependency.

Rules:

- TC-09 applies to the row “TalkBack OFF, no other relevant service” (amended by `POD-A1` on 2026-12-02: Next/Previous remain visible alongside swipe + hint). TC-09 test execution must disable other accessibility services.
- N1 rows for Switch Access/keyboard/other services are separately approved policy, not a silent redefinition of TC-09.
- Whenever TalkBack, Switch Access, external keyboard, or another accessibility service is active, app swipe must be disabled to avoid competing navigation.
- Controls must be reachable by the active service; custom accessibility actions remain available where applicable.
- No gesture-only dead end for a service that cannot perform the swipe.
- A generic accessibility hint must not claim TalkBack when TalkBack is off. If a keyboard-specific hint is needed, propose it as a copy addition; do not silently change existing copy.

**Implementation note [O]:** current `StepGuidanceScreen` uses `isAccessibilityActive = isTouchExplorationEnabled || isAccessibilityServiceEnabled`, which is broader than N1. This is evidence of current behavior, not product authority. Service-specific detection remains unverified on physical devices (`docs/review-remediation-decisions.md`).

### 9.3 Focus order table

| Screen / mode | Required order | Notes |
|---|---|---|
| **Origin voice** | Pane “Chọn điểm đi” → provenance → heading “Bạn muốn xuất phát từ đâu?” → guide → mic → confirm (if visible) → list (only when usable POIs; otherwise “Thử lại”) | Status is live; not a required stop. Static “Xem sơ đồ” trigger available per `POD-REHEARSAL-EXT`. |
| **Destination voice** | Pane “Chọn điểm đến” → back → heading “Bạn muốn đến đâu?” → guide → mic → confirm → list (only when usable POIs) | Back-only top bar; origin not announced. |
| **Picker mode** | Pane “Chọn địa điểm” → back → heading “Chọn điểm đi/đến” → search → zone section headings → POI rows | Selecting a row moves focus to confirmation. |
| **Confirmation mode** | Pane “Xác nhận địa điểm” → back → “Dùng điểm này” (name includes selected place) → “Chọn lại địa điểm” | No heading; hidden picker rows not in traversal; initial focus after row selection is confirm. |
| **Route confirmation** | Pane route summary → back → heading “Xác nhận hành trình” → endpoint summary → safety/provenance → “Tập trước lộ trình” → “Chọn lại lộ trình” | Context before action; status live. Step count only A6. |
| **Guidance — TalkBack ON** | Pane static “Hướng dẫn đến [destination]” → Next/Complete → Previous → Repeat → Report blocked → step live region/hint → header reset (`traversalIndex = 1f`) | Next is first control. Step live region announces on change; no app swipe; pane does not carry step summary; reset stays available in all reroute paused phases. |
| **Guidance — Switch Access/keyboard/other** | Pane static → Next/Complete → Previous → Repeat → Report blocked → header reset (`IconButton` focusable) → hint | N1 controls; no app swipe; no TalkBack claim; step live region; reset reachable via Switch Access and keyboard Tab. |
| **Guidance — TalkBack OFF/no service** | Visual touch mode with visible Next/Previous/Repeat/Report blocked controls + swipe left/right + header reset + swipe hint | `POD-A1` (approved 2026-12-02): controls and swipe coexist in touch-only mode. |
| **Completion** | Pane “Bạn đã xem hết lộ trình đến X” → heading “Bạn đã hoàn thành lộ trình” → destination → summary → “Bắt đầu hành trình khác” → “Thoát ứng dụng” | Pane once, heading once, then user traversal; no extra live region; independent callbacks (`POD-A3`). |
| **Completion reset dialog** | Dialog title → message → Confirm → Cancel | Focus enters title; Cancel returns to completion heading; Confirm resets and focuses origin heading. |

### 9.4 Announcement copy

- Use existing strings wherever possible.
- Route confirmation pane title: `route_confirmation_pane_title` with origin/destination.
- Guidance pane title: **static** “Hướng dẫn đến [destination]” via a required static resource (proposed `guidance_pane_title` = “Hướng dẫn đến %1$s”); do not use `guidance_step_pane_title` with the step summary while the step live region is active.
- Step summary (single polite live region): `step_announcement` + instruction + `step_distance_announcement` **only under N4** + `landmarks_label` + `final_step_message`.
- “Dấu hiệu đích đến” is a destination landmark cue, not a physical-arrival claim.
- Completion pane title: approved A8 `journey_arrival_message` — “Bạn đã xem hết lộ trình đến %1$s.”
- Completion heading: “Bạn đã hoàn thành lộ trình.”
- Completion sequence: pane title once, heading once, then user-traversed destination/summary/actions. No extra completion live region.
- Progress: “Bước X trên Y,” never “X/Y” read as a fraction.
- Errors: existing specific strings; do not replace with “Đã xảy ra lỗi.”
- No invented route, proximity, movement, arrival, or safety claims.
- No TTS or synthesized speech.

### 9.5 TC-09 and N1 test matrix

| Test | Condition | Expected |
|---|---|---|
| **TC-09 baseline (`POD-A1`)** | TalkBack OFF; no other relevant accessibility service | Next/Previous controls visible; swipe left/right works; visible swipe hint |
| **TC-09 guarded** | TalkBack ON; touch exploration ON | Controls visible; app swipe disabled; Next first control |
| **TC-09 guarded** | TalkBack ON; touch exploration OFF | Controls visible; app swipe disabled; generic hint does not claim horizontal swipe |
| **N1 Switch Access** | TalkBack OFF; Switch Access ON | Controls visible/focusable; app swipe disabled; generic accessibility hint |
| **N1 keyboard** | TalkBack OFF; external keyboard active | Controls visible/keyboard-focusable; app swipe disabled; generic hint |
| **N1 other service** | TalkBack OFF; other accessible service | Controls visible/focusable; app swipe disabled; generic hint |
| **N1 multiple** | TalkBack + keyboard/Switch Access | Controls visible; app swipe disabled; hint precedence documented |
| **N1 TalkBack + keyboard focus** | TalkBack ON + external keyboard | TalkBack announcement/focus and keyboard focus remain separate; no app focus stealing; hint TalkBack |
| **N1 keyboard + Switch Access** | TalkBack OFF + keyboard + Switch Access | Controls visible; both can focus; hint keyboard; app swipe disabled |
| **N1 detection** | Enable/disable TalkBack, Switch Access, keyboard, other service | Each modality matches its row; no touch-exploration-only misclassification |
| **Step announcement** | TalkBack ON; step change | One polite live region announces new step once; no dynamic pane-title duplicate; pending device verification |
| **Completion sequence** | Enter `JOURNEY_COMPLETE` | Pane title once, heading once, then user traversal; no extra completion live region |
| **N5 dialog focus** | System Back on completion; Cancel/Confirm | Dialog title; Cancel completion heading; Confirm origin heading; no reset before confirm |
| **No double navigation** | Controls visible | App swipe does not change steps |
| **200% font with TalkBack** | Any service policy | Controls remain reachable; labels wrap |
| **Rotation mid-flow** | Any policy | Journey preserved; controls policy recomputed |
| **Process recreation** | Any policy | UI-local best-effort; journey fallback per §6.3 |
| **Force-stop** | Any policy | Fresh origin |
| **Clear app data** | Any policy | Fresh origin; permissions/data reinitialized |

### 9.6 TC-11 completion announcement

TC-11 must expect:

- Pane title: “Bạn đã xem hết lộ trình đến [destination].”
- Heading: “Bạn đã hoàn thành lộ trình.”
- No duplicate final-step announcement.
- No physical-arrival claim.
- No app TTS.

Updated TC-11 procedure:

1. Prepare a valid route and advance to the final guidance step.
2. Activate “Hoàn tất hành trình.”
3. Verify the app enters `JOURNEY_COMPLETE` without an intervening screen.
4. Verify TalkBack announces the pane title “Bạn đã xem hết lộ trình đến [destination]” once.
5. Verify focus lands on the heading “Bạn đã hoàn thành lộ trình” and it is announced once.
6. Traverse destination, summary, “Bắt đầu hành trình khác,” and “Thoát ứng dụng” in that order (`POD-A3`).
7. Verify no additional live region, `announceForAccessibility`, or repeated pane-title change announces completion again.
8. Verify no “Bạn đã đến đích” or other physical-arrival completion claim is spoken.
9. Verify no app-level TTS.
10. Verify completion summary (`totalSteps > 0`) remains visible and both actions keep independent callbacks (“Bắt đầu hành trình khác” resets to origin; “Thoát ứng dụng” exits app via `finishAffinity()`; system Back opens N5 confirmation dialog).

The test procedure must be updated together with A8. If the approved A8 strings are not implemented, TC-11 fails.

---

## 10. Responsive layout, large font, and system surfaces

### 10.1 Window classes

| Window | Width | Layout |
|---|---|---|
| **Compact** | <600dp | One column; 24dp margins; full-width actions; bottom action area; content scrolls. Primary target. |
| **Medium** | 600–840dp | Centered content column max **560dp**; same hierarchy; no navigation rail. |
| **Expanded** | >840dp | Centered content max **640dp**; no two-pane redesign; full tablet optimization out of scope. |

- Do not stretch text lines or buttons across a tablet.
- Do not hide core functionality on smaller windows.
- No new navigation pattern for wider windows; the flow is linear.
- Landscape: allow vertical scrolling; bottom actions remain reachable; no fixed 132dp spacer.

### 10.2 Large-font rules

- Test at **200% font scale** on **320dp** width.
- No `maxLines = 1` on essential labels, buttons, headings, POI names, endpoint names, or instructions.
- Headers wrap to 2 lines; buttons grow vertically; rows grow.
- Icon-only controls remain 48dp; icons may stay fixed while labels wrap.
- Progress text and step instructions wrap; no ellipsis on instructions.
- Search field and list scroll above the keyboard; focused field remains visible.
- Dialogs stack actions vertically when text wraps; no horizontal clipping.
- Bottom actions remain visible; content scrolls behind/above them.
- Reflow, do not truncate. If a non-essential zone name must truncate, keep the full value in the accessible name.
- Screen 1/2 guide copy wraps; do not cap at 2 lines. The screen scrolls if needed.
- Endpoint names wrap; no truncation.

### 10.3 System surfaces

- Edge-to-edge with safe-area insets.
- Status/navigation bar icon appearance follows the actual theme: light icons on Night Navigator, dark icons on Campus Signage.
- Bottom actions sit above gesture navigation and three-button navigation.
- Keyboard: search field uses `imePadding`; focused field and primary action remain visible.
- RTL: use start/end. Mirror back arrows; **do not mirror physical direction arrows** (`ic_direction_left/right`), because left/right are physical directions in the route instruction.
- Locale: Vietnamese only for this release; all new copy must be in `strings.xml`. Do not concatenate sentences.
- No live-location, compass, map, or geospatial system surface.

### 10.4 Test matrix

| Check | Minimum |
|---|---|
| Widths | 320, 360, 412, 600, 840dp |
| Font scale | 100%, 150%, 200% |
| Themes | Campus Signage light, Night Navigator dark — subject to A7 |
| Orientation | Portrait and landscape |
| Navigation | Gesture and three-button |
| Keyboard | Open on picker search |
| TalkBack | ON/OFF; touch exploration ON/OFF; TalkBack + keyboard; TalkBack + Switch Access |
| Other services | Switch Access; external keyboard; other accessible service; keyboard + Switch Access |
| Data | Surveyed, synthetic test fixture, no-route, empty (loading failure and successful-empty) |
| Distance | Production surveyed; production synthetic; test mode disabled; controlled test surveyed/unknown; controlled test valid positive; controlled test zero total; controlled test zero step; controlled test invalid/non-finite; release flag false/absent |
| State | Rotation; process recreation best-effort; force-stop; clear app data; N5 dialog open across rotation/process |
| Dynamic step announcement | Next/Previous/final step with TalkBack; pending physical-device verification |
| Completion | TC-11 sequence; N5 Cancel/Confirm focus |

---

## 11. Consolidated acceptance criteria

### 11.1 Cross-screen release gates

- [ ] All six screens use semantic tokens; no raw hex in UI code.
- [ ] All body text ≥4.5:1; all meaningful icons/control boundaries ≥3:1.
- [ ] All touch targets ≥48dp; adjacent targets ≥8dp apart.
- [ ] No essential text uses `maxLines = 1`; 200% font at 320dp does not clip.
- [ ] No “0 m,” fake distance, route time, ETA, or fabricated safety/geographic claim.
- [ ] Production surveyed mode shows no distance; production synthetic mode also shows no distance.
- [ ] Controlled test mode follows N4 exactly, including the default-false test-only flag and release audit; TalkBack and visual output agree.
- [ ] No Debug build alone enables distance; no production user interaction enables test mode.
- [ ] Provenance and safety note visible before guidance; provenance is not an error state.
- [ ] **TalkBack ON:** user can complete flow using visible Previous/Next controls; no step navigation requires swipe; app swipe is disabled.
- [ ] **TalkBack OFF, no other relevant service (`POD-A1`):** Next/Previous controls remain visible alongside swipe left/right and visible `swipe_navigation_hint`. **TC-09 / POD-A1.**
- [ ] **Switch Access/keyboard/other services:** N1 controls and header reset (`IconButton`) visible/focusable; app swipe disabled; generic accessibility hint.
- [ ] **Multiple mechanisms:** TalkBack/keyboard/Switch Access follow the deterministic hint and focus contract; no app focus stealing; no double navigation.
- [ ] **One announcement owner per event:** status/error/guidance/completion/step events do not double-announce.
- [ ] No app TTS; TalkBack is the only audio channel.
- [ ] System back and predictive back work on every screen; completion Back opens N5 dialog and does not preview/commit origin.
- [ ] N5: dialog title initial; Cancel returns completion heading; Confirm resets and focuses origin heading; no reset before confirm.
- [ ] Light and dark system-bar icons are legible.
- [ ] Configuration change preserves the current journey and current screen.
- [ ] Process recreation restores UI-local state best-effort; origin, destination, route, steps, and step index are not promised.
- [ ] Force-stop and clear app data start fresh at origin; distinct test steps.
- [ ] Every error state has a recovery action.
- [ ] Campus-data loading failure and campus-data-empty are distinct; neither uses synthetic fallback.
- [ ] Every empty state distinguishes no data from no results.
- [ ] At most one top-level heading per screen mode; pane title and heading differ.
- [ ] Screen 2 has exactly one visible question title and one semantic heading (hero); top bar is back-only.
- [ ] Recognition status is not announced twice; recognition card is silent.
- [ ] Picker/confirmation modes have separate focus orders; confirmation includes Back and initial focus moves to “Dùng điểm này.”
- [ ] Forward transitions follow §5.1.1 exactly, including picker confirmation and completion actions.
- [ ] Completion copy uses A8 rehearsal wording; TC-11 updated; related copy decisions remain pending if not approved.
- [ ] Step change announces once through the single polite live region; pane title is static. Pending physical-device verification.
- [ ] No new screens, GPS, live location, real-world obstacle detection, route preferences, or data switching. Static campus diagram preview (“Xem sơ đồ”) and rehearsal-only simulated blockage rerouting follow `POD-REHEARSAL-EXT`.
- [ ] No architecture changes; no database or persistence layer.
- [ ] No changes to the Python engine or campus data.
- [ ] TC-04 preserved.
- [ ] `A1`, `A3`, `A8b`, `POD-CTA-REHEARSAL`, and `POD-REHEARSAL-EXT` are approved (2026-12-02); `A4–A7`, `POD-A8-related`, and `POD-CAMPUS-EMPTY-EXIT` remain pending.

### 11.2 Per-screen acceptance

The per-screen acceptance criteria in §7 are the implementation checklist. A screen is not accepted until all its criteria and the cross-screen gates pass.

### 11.3 TC-04

- [ ] Destination screen does not display the origin.
- [ ] Destination screen does not announce the origin.
- [ ] Pane title/heading changes do not introduce an origin recap.

### 11.4 TC-09 and N1

- [ ] TalkBack ON: Previous/Next controls available; Next first control; Previous second; app swipe disabled.
- [ ] TalkBack ON, touch exploration OFF: controls visible; app swipe disabled; hint does not claim horizontal swipe is available.
- [ ] TalkBack OFF, no other relevant service (`POD-A1`): Next/Previous remain visible; swipe left/right works; visible swipe hint.
- [ ] Switch Access: controls and header reset visible/focusable; app swipe disabled; generic hint.
- [ ] External keyboard: controls and header reset visible/focusable; app swipe disabled; generic hint.
- [ ] Other accessibility service: controls and header reset visible/focusable; app swipe disabled; generic hint.
- [ ] Multiple services: controls visible; app swipe disabled; deterministic hint precedence.
- [ ] TalkBack + keyboard: TalkBack and keyboard focus remain separate; no app focus stealing; hint TalkBack.
- [ ] Keyboard + Switch Access: both can focus controls; hint keyboard; app swipe disabled.
- [ ] Detection: touch exploration alone is not treated as TalkBack; Switch Access/keyboard/other service each match their policy.
- [ ] No double navigation when accessibility/keyboard disables app swipe.
- [ ] TC-09 test environment disables other accessibility services.

### 11.5 TC-11 and A8

- [ ] Completion pane title: “Bạn đã xem hết lộ trình đến [destination].”
- [ ] Completion heading: “Bạn đã hoàn thành lộ trình.”
- [ ] Expected sequence: pane title once, heading once, then user-traversed destination/summary/actions.
- [ ] No extra completion live region, `announceForAccessibility`, or duplicate pane-title change.
- [ ] No physical-arrival claim.
- [ ] No duplicate final-step announcement.
- [ ] Reset dialog uses approved A8 message/cancel; reset title is either approved and applied or explicitly pending.
- [ ] Related overline/summary/reset-title/action copy is either approved and applied or explicitly pending; no silent change.
- [ ] TC-11 procedure in §9.6 passes.
- [ ] No Python/data changes.

### 11.6 N2 restoration

- [ ] Rotation preserves ViewModel journey and current screen.
- [ ] Rotation preserves UI-local screen/picker/search/selection IDs.
- [ ] Process recreation restores UI-local IDs best-effort, not journey.
- [ ] Restored POI IDs re-resolve against current POIs.
- [ ] Missing journey data falls back to nearest valid screen.
- [ ] No route/steps/endpoints invented.
- [ ] Force-stop starts at origin.
- [ ] Clear app data starts at origin; data/permissions reinitialized.
- [ ] No new persistence layer.

### 11.7 N3 retry

- [ ] Campus-data loading failure: “Thử lại” calls existing `loadCampus()`; stable state on repeat.
- [ ] Campus data empty (`READY` + no POIs): distinct no-data state with one user-initiated retry; not classified as loading failure; no empty list.
- [ ] Campus data empty: no automatic retry; system Back available; visible back/exit beyond system Back is pending owner approval.
- [ ] Route failure: stays on confirmation; “Chọn lại lộ trình”; no `loadCampus()` retry.
- [ ] Route calculation exception with non-empty POIs and valid endpoints: stays on confirmation; no `loadCampus()` retry; no origin fallback.
- [ ] Engine `UNAVAILABLE`: classified by source; retry only campus-data loading/empty.
- [ ] No automatic retry loop.
- [ ] No synthetic fallback or Kotlin routing fallback.

### 11.8 N4 distance

- [ ] Test-only configuration defaults to false; Debug alone does not enable distance.
- [ ] Test mode disabled + synthetic → no distance.
- [ ] Production + surveyed → no distance.
- [ ] Production + synthetic → no distance.
- [ ] Controlled test mode + surveyed → no distance.
- [ ] Controlled test mode + unknown/missing provenance → no distance.
- [ ] Controlled test mode + synthetic + finite positive step and total → distance may display/announce.
- [ ] Controlled test mode + synthetic + zero total → no distance.
- [ ] Controlled test mode + synthetic + zero step → no distance.
- [ ] Controlled test mode + synthetic + null/NaN/infinity/negative → no distance.
- [ ] Release/distribution audit: test-only flag false/absent.
- [ ] Never “0 m.”
- [ ] TalkBack output matches visual output.
- [ ] No route time/ETA.

### 11.9 N5 completion Back

- [ ] System Back opens confirmation dialog.
- [ ] Dialog title is the initial focus/announcement target; message follows.
- [ ] Confirm resets journey, returns to `ORIGIN_VOICE`, and focuses origin heading “Bạn muốn xuất phát từ đâu?”.
- [ ] Cancel remains on completion and returns focus to completion heading “Bạn đã hoàn thành lộ trình.”
- [ ] System Back while dialog is open acts as Cancel; no reset.
- [ ] No reset before confirmation.
- [ ] Focus fallback: completion heading, then origin heading if completion invalid.
- [ ] Rotation while dialog open: dialog remains and focus returns to title when completion valid.
- [ ] Process recreation while dialog open: best-effort only; dismiss/fallback if completion invalid; no durable promise.
- [ ] Predictive Back does not preview/commit `ORIGIN_VOICE`; dialog is the back outcome.
- [ ] No seventh screen or new navigation architecture.

### 11.10 Dynamic step announcement

- [ ] Step summary is owned by one stable polite live region; the pane title is static and does not duplicate the summary.
- [ ] Activating Next announces the next step exactly once; progress and full instruction are communicated.
- [ ] Optional test-only distance and landmark follow N4 and §6.7.
- [ ] The final-step notice is announced when entering the final step.
- [ ] No duplicate announcement from pane title, heading, instruction, or another live region.
- [ ] **Pending physical-device verification:** the live-region mechanism is not claimed as verified until the procedure in §7.5 passes on a target device. If it fails, keep the acceptance open and document the failure; do not claim success.

---

## 12. Assumptions and verification

### 12.1 Current implementation observations

These are evidence, not product authority.

- `CampusNavApp` uses plain `remember` for `currentScreen`/`listPickerTarget`; v1.3.1 requires `rememberSaveable` or equivalent.
- `VoiceLocationInputScreen` uses the screen question as both pane title and heading; v1.3.1 requires distinct pane title/heading. Screen 2 also renders an app-bar title plus hero title; v1.3.1 requires a back-only bar and one hero heading.
- `LocationPickerScreen` replaces the list with confirmation but has no explicit focus request/restoration; v1.3.1 requires it. Its confirmation mode also lacks a visible Back in the header.
- `StepGuidanceScreen` uses `isTouchExplorationEnabled || isAccessibilityServiceEnabled` for controls/swipe; v1.3.1 requires N1 service-specific policy.
- `StepGuidanceScreen` currently puts the step summary in a dynamic pane title; v1.3.1 baseline uses a stable polite live region and a static pane title. The dynamic pane-title mechanism is unverified.
- `JourneyViewModel.findRoute()` sets `engineStatus` on route exceptions; v1.3.1 requires campus-data vs route-failure separation.
- `JourneyCompleteScreen` uses `journey_arrival_message` as pane title; A8 changes the wording and TC-11.
- `ProvenanceBanner` is a live region and maps synthetic to error colors; v1.3.1 requires static provenance and separate operational error styling.
- `VoiceLocationInputScreen` has no retry action; N3 requires campus-data retry only. It has no no-POIs state.
- Screens 2–5 lack a visible back button; v1.3.1 requires one.
- Completion Back currently resets immediately; v1.3.1 requires an N5 dialog.
- No N4 test-only distance gate or configuration flag exists.
- No device/TalkBack/rendering verification was performed for v1.3.1.

### 12.2 Unverified assumptions

| Assumption | Risk | Verification |
|---|---|---|
| `android-ui-ux` is the current app | Wrong target | Confirm with product owner; other trees are older snapshots. |
| No screenshots/rendering were available | Visual judgments are code/spec-derived | Render light/dark at 360dp and 320dp. |
| TalkBack focus follows composition order | Actual order may differ | Test on Pixel and Samsung with TalkBack. |
| TalkBack service detection can distinguish TalkBack from other services | Wrong policy/hint | Test TalkBack, Switch Access, keyboard, other services. Exact service detection remains implementation-verified; do not assume a universal package ID. |
| System-bar icon appearance | Dark icons on dark canvas | Test light/dark on API 24–36. |
| Be Vietnam Pro metrics | A5 pending | Test at 200% with Vietnamese diacritics. |
| Surveyed route step counts | 6–7 steps; progress layout | Test all READY branches and longest route. |
| No-route combinations | Engine message length/quality | Test NEEDS_SURVEY/REJECTED pairs. |
| Completion actions A3 | Same outcome | Product decision pending. |
| Saved-state process recreation | Journey may not restore | Test rotation, process recreation, force-stop, clear data. |
| Tablet/landscape | Content may stretch | Test 600/840dp. |
| Speech recognition acoustics | TalkBack audio may overlap | Physical device with speaker at 75%. |
| Haptic behavior | OEM variation | Test Pixel/Samsung; 180ms nominal. |
| A8 copy comprehension | Users may still infer arrival | Copy review/usability test; non-A8 terminology changes pending. |
| N4 controlled test mechanism | Accidental production enablement | Build/test audit; release flag false/absent; production/release tests. |
| Test-only synthetic data path | No user-facing switch | Verify test harness and release configuration. |
| Dynamic step announcement | Live region may not announce reliably | Physical-device TalkBack test in §7.5/§11.10; pending until passed. |
| N5 dialog focus | Focus may not restore predictably | Physical-device TalkBack test for open/Cancel/Confirm; no claim until passed. |
| Campus data empty | Recovery path may be unclear | Test `READY` + empty POIs on Screens 1–3; retry/back behavior. |
| Multiple mechanisms | TalkBack/keyboard/Switch Access may compete | Test combinations in §9.5; no app focus stealing. |
| Archive authenticity | Checksums do not prove original session identity | Treat v1.1/v1.2/decision brief as reconstructed copies; verify content provenance. |

### 12.3 Verification plan

1. Design review of v1.3.1.
2. Implementation of approved corrections.
3. Compose semantics tests: pane titles, headings, live regions, custom actions, row roles/selected states, focus, forward transitions.
4. TalkBack device matrix: Pixel/Samsung; TalkBack ON/OFF; touch exploration ON/OFF; Switch Access; keyboard; multiple mechanisms; 200% font.
5. Process/state matrix: rotation; process recreation; force-stop; clear app data; N5 dialog open.
6. Data matrix: surveyed; synthetic test; no-route; campus-data loading failure; campus-data empty; route failure; route exception with non-empty POIs.
7. N4 distance matrix: production surveyed; production synthetic; controlled test valid positive; zero total; zero step; invalid values; release flag audit.
8. A8/TC-11 copy verification and completion sequence.
9. N5 completion dialog focus and predictive Back verification.
10. Step-change announcement verification (pending physical device).
11. Safety/provenance review.
12. Final acceptance against §11.

---

## 13. Approval status

### 13.1 Approved existing requirements — unchanged

| ID | Requirement | Status |
|---|---|---|
| **E1** | Six screens only | Approved |
| **E2** | TC-04: origin not repeated visually or semantically on destination screen | Approved; unchanged |
| **E3** | TC-09 (amended by `POD-A1`, 2026-12-02): Next/Previous controls visible in all modes during normal guidance; swipe + hint retained in touch-only mode; app swipe disabled when TalkBack/Switch Access/keyboard/other service active | Approved (amended by `POD-A1`) |
| **E4** | No application-level TTS | Approved |
| **E5** | No fabricated distance, route time, or safety/geographic claims | Approved |
| **E6** | TalkBack-native semantics, pane titles, live regions, custom actions | Approved |
| **E7** | Existing architecture: `CampusNavApp`, `VoiceNavScreen`, `JourneyViewModel`, `JourneyState`, Python engine | Approved |
| **E8** | Route readiness gating; no guidance from loading/failed/empty/stale routes | Approved |
| **E9** | Reset confirmation dialog | Approved |
| **E10** | One 180ms haptic on entering final step; no repeat on rotation | Approved |
| **E11** | Surveyed data default; synthetic test-only; no silent fallback | Approved |

### 13.2 Approved product-owner decisions

| ID | Decision | Status |
|---|---|---|
| **POD-A1** | Always-visible Next/Previous controls across all modes while retaining swipe in touch-only mode | Approved (2026-12-02) |
| **POD-A3** | Independent completion actions: “Bắt đầu hành trình khác” (reset) and “Thoát ứng dụng” (exit), retaining step summary and N5 Back dialog | Approved (2026-12-02) |
| **POD-A8** | A8 Option B: rehearsal-completion copy; TC-11 updated | Approved |
| **POD-A8b** | Origin prompt “Bạn muốn xuất phát từ đâu?” (`where_are_you`) | Approved (2026-12-02) |
| **POD-CTA-REHEARSAL** | Route confirmation primary CTA “Tập trước lộ trình” (`start_navigation_action`) | Approved (2026-12-02) |
| **POD-REHEARSAL-EXT** | Rehearsal-only simulated blockage reporting/rerouting (with user-confirmed landmark anchor and always-accessible reset across paused phases) and static campus diagram preview (“Xem sơ đồ”); no GPS and no real-world obstacle detection | Approved (2026-12-02) |
| **POD-N1** | N1 Option C: service-specific accessibility policy (combined with `POD-A1`) | Approved |
| **POD-N2** | N2 Option A: UI-local restoration with safe fallback | Approved |
| **POD-N3** | N3 context-dependent retry: campus-data retry via `loadCampus()`, route-failure recovery via “Chọn lại lộ trình” | Approved (reaffirmed 2026-12-02) |
| **POD-N4** | N4 Option B: controlled test-only synthetic distance | Approved |
| **POD-N5** | N5 Option B: completion Back confirmation dialog | Approved |

Historical v1.3 IDs **v1.3-E12–E17** map to these POD IDs; historical v1.2 IDs **v1.2-E12/R11/R12** are not reused. See §0.9.

### 13.3 Approved visual direction

| ID | Direction | Status |
|---|---|---|
| **D1** | Campus Signage visual language | Approved by design review |
| **D2** | Night Navigator dark theme | Approved by design review |
| **D3** | Landmark Companion guidance cards | Approved by design review |

**A7 remains pending:** whether light becomes the default is not approved. Do not change the current default-theme behavior until A7 is approved.

### 13.4 Required corrections

| ID | Correction | Status |
|---|---|---|
| **REV-01** | P1-1: TalkBack-specific predicate; N1 service policies; remove “accessibility active” | Resolved in §9.2; detection implementation pending |
| **REV-02** | P1-2: separate picker/confirmation focus orders and focus restoration | Resolved in §7.3/§9.3; Back included |
| **REV-03** | P1-3: distinct pane titles/headings on Screens 1/2; no duplicate status | Resolved in §7.1/§7.2/§9.1 |
| **REV-04** | P1-4: campus-data failure vs route failure; existing state model | Resolved in §6.1/§6.6; implementation gap |
| **REV-05** | P1-5/A8: completion copy and TC-11 | Approved via POD-A8; related copy pending |
| **REV-06** | Provenance/status separation; provenance static, not error-colored | Resolved in §3.4/§8.3 |
| **REV-07** | Heading hierarchy: one top-level heading per screen mode; section headings allowed | Resolved in §9.1/§9.3 |
| **REV-08** | Remove orphan “Selector row”; use POI row for POI selection | Resolved in §4.3 |
| **REV-09** | Endpoint/guide/button wrapping; no `maxLines = 1` on essential text | Resolved in §3.5/§10.2 |
| **REV-10** | Route ribbon abstraction constraints; no geography/distance | Resolved in §2.3 |
| **REV-11** | Max width: 560dp medium, 640dp expanded | Resolved in §3.6/§10.1 |
| **REV-12** | Placeholder guards for route/guidance/completion | Resolved in §6.5/§7.4–7.6 |

Historical v1.3 correction IDs **v1.3-R11–R22** map to REV-01–REV-12; see §0.9.

### 13.5 Pending recommendations

| ID | Recommendation | Status | Baseline until approved |
|---|---|---|---|
| **A4** | “Mở Cài đặt” on permission denial | Pending | Existing message + list fallback |
| **A5** | Bundle Be Vietnam Pro | Pending | System sans |
| **A6** | Step count on route confirmation | Pending | Omit step count |
| **A7** | Light-default theme | Pending | Do not change current default behavior |
| **POD-A8-related** | Standardize “hành trình” → “lộ trình” in overline, summary, reset title, guidance-complete action, and “Bắt đầu hành trình khác” | Pending | Keep current strings; A8 approved strings only |
| **POD-CAMPUS-EMPTY-EXIT** | Visible back/exit action for campus-data-empty state beyond system Back | Pending | System Back only; retry button |

### 13.6 Rejected or excluded

| ID | Proposal | Reason |
|---|---|---|
| **A2** | Origin recap on destination screen | Conflicts with TC-04; rejected. |
| **X1** | App-level TTS / spoken guidance | Violates no-TTS constraint (reaffirmed 2026-12-02). |
| **X2** | GPS, live location, real-world obstacle detection, live turn-by-turn tracking, ETA, route time | Out of scope and contradicts stationary rehearsal definition (reaffirmed 2026-12-02; static campus diagram preview and rehearsal-only blockage simulation are separately approved under `POD-REHEARSAL-EXT`). |
| **X3** | Database/DataStore for UI state | Not permitted; use Android saved state only. |
| **X4** | Remove swipe navigation | Violates TC-09 / `POD-A1` swipe retention (reaffirmed 2026-12-02). |
| **X5** | Show “0 m” or synthetic distance in production | Fabricates measurement. |

---

## 14. Final statement

v1.3.1 (synchronized with the 2026-12-02 PO product-decision record in `docs/review-remediation-decisions.md`) is the current consolidated UI/UX specification for VoiceNavigator. It preserves the six-screen stationary rehearsal product, the existing Kotlin/Compose architecture, TalkBack-native accessibility, no app TTS, no live GPS/tracking, no real-world obstacle detection, no new persistence, and no fabricated distance or geography.

The document incorporates the approved A8 and N1–N5 decisions together with the 2026-12-02 PO approvals (`POD-A1`, `POD-A3`, `POD-A8b`, `POD-CTA-REHEARSAL`, and `POD-REHEARSAL-EXT`), defines the N4 test-mode contract, specifies N5 focus and dialog lifecycle, replaces the unverified dynamic pane title baseline with a single polite step live region pending physical-device verification, addresses the P2 state/accessibility issues, and fixes the P3 editorial defects. `A4–A7`, the A8 related-copy proposals, and the campus-empty visible-exit decision remain explicitly pending.

v1.3 and the archive remain unchanged as historical versions. Physical-device acceptance (TalkBack, Switch Access, external keyboard, Chaquopy startup retry, and speech recognition) remains required before claiming device-level verification.

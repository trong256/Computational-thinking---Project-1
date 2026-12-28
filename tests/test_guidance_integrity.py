"""Phase 3A regression tests for routing guidance integrity and step splitting."""

from __future__ import annotations

import copy
from dataclasses import replace
from datetime import date
import hashlib
import json
import math
import re
from pathlib import Path
import sys
import subprocess
import tempfile
import unittest
from unittest.mock import patch

REPO_ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(REPO_ROOT / "data"))
sys.path.insert(0, str(REPO_ROOT / "src"))
sys.path.insert(0, str(REPO_ROOT / "android" / "app" / "src" / "main" / "python"))

import campus_nav_android_bridge as bridge  # noqa: E402
from validate_map_data import validate_draft_dataset  # noqa: E402
from campus_nav import (  # noqa: E402
    CampusData,
    Edge,
    EdgeAction,
    GraphIntegrityError,
    InstructionGenerationError,
    InstructionLimits,
    Landmark,
    LandmarkType,
    NavigationEngine,
    Node,
    OrphanPolicy,
    Provenance,
    RouteInstructionGenerator,
    RouteStatus,
    TopologicalCostModel,
    WayType,
    ValidationOptions,
    count_sentences,
    count_words,
    load_routing_config,
    validate_campus_file,
)
from campus_nav.errors import NonPositiveEdgeCostError  # noqa: E402
from campus_nav.loader import _build_edge, _build_node  # noqa: E402
from campus_nav.validator import validate_campus_data  # noqa: E402

SURVEYED_DATA = REPO_ROOT / "data" / "surveyed" / "campus.surveyed.json"
SURVEYED_DATA_MIRROR = REPO_ROOT / "data" / "campus.surveyed.json"
SURVEYED_CONFIG = REPO_ROOT / "data" / "surveyed" / "routing_config.surveyed.json"
DRAFT_DATA = REPO_ROOT / "data" / "campus.draft.json"
DRAFT_DATA_MIRROR = REPO_ROOT / "data" / "synthetic" / "campus.draft.json"
SYNTHETIC_DATA = REPO_ROOT / "data" / "synthetic" / "campus.navigation.synthetic.json"
SYNTHETIC_CONFIG = REPO_ROOT / "data" / "synthetic" / "routing_config.synthetic.json"


class SurveyedDatasetGuidanceTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls) -> None:
        directory = tempfile.TemporaryDirectory()
        cls.addClassCleanup(directory.cleanup)
        cls.baseline_data = Path(directory.name) / "campus.surveyed.json"
        baseline = json.loads(SURVEYED_DATA.read_text(encoding="utf-8"))
        baseline.pop("surveyed_routes")
        baseline["edges"] = [
            edge for edge in baseline["edges"]
            if not edge["metadata"].get("surveyed_route_only")
        ]
        cls.baseline_data.write_text(json.dumps(baseline, ensure_ascii=False), encoding="utf-8")


    def setUp(self) -> None:
        bridge.clear_cache()
        self.raw = json.loads(SURVEYED_DATA.read_text(encoding="utf-8"))
        self.config = load_routing_config(SURVEYED_CONFIG)
        self.limits = InstructionLimits.from_config(self.config)

    def tearDown(self) -> None:
        bridge.clear_cache()

    def test_dataset_mirrors_and_counts_match_surveyed_data(self) -> None:
        self.assertEqual(
            hashlib.sha256(SURVEYED_DATA.read_bytes()).hexdigest(),
            hashlib.sha256(SURVEYED_DATA_MIRROR.read_bytes()).hexdigest(),
        )
        self.assertEqual(
            hashlib.sha256(DRAFT_DATA.read_bytes()).hexdigest(),
            hashlib.sha256(DRAFT_DATA_MIRROR.read_bytes()).hexdigest(),
        )

        nodes = self.raw["nodes"]
        edges = self.raw["edges"]
        pois = [n["id"] for n in nodes if n["is_poi"]]
        statuses: dict[str, int] = {}
        for edge in edges:
            st = edge["routing_status"]
            statuses[st] = statuses.get(st, 0) + 1
            self.assertIsNone(edge["length_m"])

        self.assertEqual(len(nodes), 19)
        self.assertEqual(len(edges), 51)
        self.assertEqual(pois, ["N01", "N02", "N10", "N11", "N12", "N13", "N18"])
        self.assertEqual(statuses, {"READY": 44, "NEEDS_SURVEY": 4, "REJECTED": 3})

    def test_validators_pass_surveyed_and_synthetic_datasets(self) -> None:
        surveyed_opts = ValidationOptions(
            enforce_node_count=False,
            enforce_edge_count=False,
            orphan_policy=OrphanPolicy.DEGREE_ZERO,
            allow_null_length=True,
        )
        for path in (SURVEYED_DATA, SURVEYED_DATA_MIRROR):
            res = validate_campus_file(
                path,
                config_path=SURVEYED_CONFIG,
                provenance=Provenance.SURVEYED,
                options=surveyed_opts,
            )
            self.assertEqual(res.errors, [])
            self.assertEqual(res.warnings, [])

        syn_res = validate_campus_file(
            SYNTHETIC_DATA,
            config_path=SYNTHETIC_CONFIG,
            provenance=Provenance.SYNTHETIC,
        )
        self.assertEqual(syn_res.errors, [])

    def test_bridge_routes_all_visible_endpoint_pairs(self) -> None:
        pois_payload = json.loads(
            bridge.list_pois(str(self.baseline_data), str(SURVEYED_CONFIG), "surveyed")
        )
        poi_ids = [p["id"] for p in pois_payload["pois"]]
        self.assertEqual(len(poi_ids), 7)

        ok_routes: dict[tuple[str, str], dict] = {}
        no_route_count = 0
        for u in poi_ids:
            for v in poi_ids:
                if u == v:
                    continue
                res = json.loads(
                    bridge.route(str(self.baseline_data), str(SURVEYED_CONFIG), u, v, "surveyed")
                )
                if res["ok"]:
                    ok_routes[(u, v)] = res
                else:
                    self.assertEqual(res["status"], "NO_ROUTE")
                    no_route_count += 1

        self.assertEqual(len(ok_routes), 42)
        self.assertEqual(no_route_count, 0)
        self.assertEqual(ok_routes[("N01", "N11")]["edge_ids"], ["E01", "E02", "E05", "E13"])
        self.assertEqual(ok_routes[("N01", "N12")]["edge_ids"], ["E01", "E02", "E05", "E13", "E14"])
        self.assertIn(ok_routes[("N02", "N13")]["edge_ids"], (["E03", "E04", "E08", "E40", "E10"], ["E03", "E04", "E18", "E07", "E10"]))
        self.assertEqual(ok_routes[("N02", "N18")]["edge_ids"], ["E03", "E04", "E08", "E42"])
        self.assertFalse(any(e["from_id"] == "N08" and e["to_id"] == "N12" for e in self.raw["edges"]))
        self.assertIn("E45", ok_routes[("N12", "N02")]["edge_ids"])
        self.assertIn("E46", ok_routes[("N02", "N12")]["edge_ids"])
        for (origin, dest), route in ok_routes.items():
            if origin == "N12":
                self.assertEqual(route["edge_ids"][0], "E37" if dest == "N11" else "E44")
            if dest == "N18":
                self.assertEqual(route["edge_ids"][-1], "E42")
            if origin == "N18":
                self.assertEqual(route["edge_ids"][0], "E43")
        self.assertEqual(ok_routes[("N11", "N12")]["edge_ids"], ["E14"])

        for route in ok_routes.values():
            for step in route["steps"]:
                self.assertLessEqual(count_words(step["instruction_vi"]), self.limits.max_words)
                self.assertLessEqual(
                    count_sentences(step["instruction_vi"]), self.limits.max_sentences
                )

    def test_e13_turn_direction_and_outer_branch_cue_have_no_contradiction(self) -> None:
        res = json.loads(
            bridge.route(str(self.baseline_data), str(SURVEYED_CONFIG), "N01", "N11", "surveyed")
        )
        e13_steps = [s for s in res["steps"] if s["edge_id"] == "E13"]
        self.assertFalse(any(s["action"] == "confirm_direction" for s in e13_steps))
        text = " ".join(s["instruction_vi"] for s in e13_steps)
        self.assertIn("rẽ trái", text.lower())
        self.assertNotIn("rẽ phải", text.lower())
        self.assertIn("ghế đá ở bên trái", text)
        self.assertIn("dùng gậy dò mép vỉa hè", text.lower())
        self.assertNotIn("N08", text)

        from_b = json.loads(
            bridge.route(str(self.baseline_data), str(SURVEYED_CONFIG), "N10", "N11", "surveyed")
        )
        e13_from_b = " ".join(s["instruction_vi"] for s in from_b["steps"] if s["edge_id"] == "E13")
        self.assertIn("rẽ phải", e13_from_b.lower())
        self.assertNotIn("rẽ trái", e13_from_b.lower())

    def test_all_directed_steps_keep_notes_landmarks_and_entry_checks(self) -> None:
        edges = {edge["id"]: edge for edge in self.raw["edges"]}
        pois = [node["id"] for node in self.raw["nodes"] if node["is_poi"]]
        for start in pois:
            for end in pois:
                if start == end:
                    continue
                route = json.loads(bridge.route(str(self.baseline_data), str(SURVEYED_CONFIG),
                                                start, end, "surveyed"))
                previous = "origin"
                for index, edge_id in enumerate(route["edge_ids"]):
                    edge = edges[edge_id]
                    self.assertEqual([edge["from_id"], edge["to_id"]], route["node_ids"][index:index + 2])
                    steps = [s for s in route["steps"] if s["edge_id"] == edge_id]
                    text = " ".join(s["instruction_vi"] for s in steps)
                    meta = edge["metadata"]
                    self.assertIn(edge["accessibility_note"] or "", text)
                    self.assertIn(meta["walking_landmark_vi"], [lm for s in steps for lm in s["landmark_texts"]])
                    cue = meta.get("approach_instructions_vi", {}).get(previous)
                    self.assertIn(cue or meta["walking_instruction_vi"], text)
                    expected = bool(meta.get("entry_check_vi") and not cue
                                    and previous not in meta.get("confirmed_approaches", []))
                    self.assertEqual(steps[0]["action"] == "confirm_direction", expected)
                    self.assertEqual(edge["routing_status"], "READY")
                    previous = edge_id

    def test_same_crossing_depends_on_entry_heading(self) -> None:
        def crossing(origin):
            result = json.loads(bridge.route(str(self.baseline_data), str(SURVEYED_CONFIG),
                                             origin, "N12", "surveyed"))
            return " ".join(s["instruction_vi"] for s in result["steps"] if s["edge_id"] == "E14")

        self.assertNotIn("quay lưng", crossing("N11").lower())
        self.assertIn("quay lưng về cửa", crossing("N01"))

    def test_reported_routes_name_the_approach_and_stopping_landmarks(self) -> None:
        def steps_for(start: str, end: str) -> list[dict]:
            return json.loads(bridge.route(str(self.baseline_data), str(SURVEYED_CONFIG),
                                          start, end, "surveyed"))["steps"]

        lecture_steps = steps_for("N11", "N18")
        self.assertEqual(lecture_steps[4]["edge_id"], "E41")
        self.assertIn("men theo mép bồn cây", lecture_steps[4]["instruction_vi"])
        self.assertIn("rẽ phải", lecture_steps[3]["instruction_vi"].lower())

        gate_steps = steps_for("N11", "N01")
        crossing = " ".join(step["instruction_vi"] for step in gate_steps if step["edge_id"] == "E28")
        self.assertIn("Từ đầu dãy bồn cây dài phía cổng", crossing)
        self.assertTrue(any(
            "băng qua sân và dừng ở gờ vỉa hè" in step["instruction_vi"]
            for step in gate_steps if step["edge_id"] == "E28"
        ))

        building_steps = steps_for("N13", "N11")
        text = " ".join(step["instruction_vi"] for step in building_steps)
        for landmark in ("cao hơn lòng đường", "Rẽ phải", "Từ bồn cây tròn",
                         "dựa vào mép bồn", "Bước lên vỉa hè bên trái",
                         "Quay lưng về bồn cây", "Men tường đến hết", "và thấy trống"):
            self.assertIn(landmark, text)

        # Continuity from E35 (ends at round planter / sidewalk curb), tactile E44, and sidewalk step-downs.
        for dest in ("N02", "N18"):
            from_a = " ".join(step["instruction_vi"] for step in steps_for("N13", dest))
            self.assertNotIn("Từ phía hàng cột chắn", from_a)

        from_c = " ".join(step["instruction_vi"] for step in steps_for("N12", "N01"))
        self.assertNotIn("nhánh một chiều", from_c.lower())
        self.assertIn("Rẽ trái", from_c)

        gd1_to_right_gate = " ".join(step["instruction_vi"] for step in steps_for("N18", "N02") if step["edge_id"] == "E30")
        self.assertIn("bước xuống lòng đường", gd1_to_right_gate)

        right_gate_to_i = " ".join(step["instruction_vi"] for step in steps_for("N02", "N11") if step["edge_id"] == "E46")
        self.assertIn("rẽ trái xuống đường", right_gate_to_i)

        from_b = " ".join(step["instruction_vi"] for step in steps_for("N10", "N01") if step["edge_id"] == "E26")
        self.assertIn("góc cuối dãy bồn cây dài", from_b)

        # No route step should ever contain only a standalone accessibility note without movement.
        edges_by_id = {edge["id"]: edge for edge in self.raw["edges"]}
        pois = [node["id"] for node in self.raw["nodes"] if node["is_poi"]]
        for start in pois:
            for end in pois:
                if start == end:
                    continue
                for step in steps_for(start, end):
                    edge_id = step.get("edge_id")
                    if not edge_id:
                        continue
                    note = (edges_by_id[edge_id].get("accessibility_note") or "").strip()
                    if note:
                        self.assertNotEqual(
                            step["instruction_vi"].strip(),
                            note,
                            f"{start}->{end} step {step['step_number']} ({edge_id}) is a bare note",
                        )

    def test_planter_role_on_wall_routes_and_turns_match_heading(self) -> None:
        turns = set()
        for origin in self.raw["nodes"]:
            for dest in self.raw["nodes"]:
                if not origin["is_poi"] or not dest["is_poi"] or origin == dest:
                    continue
                route = json.loads(bridge.route(str(self.baseline_data), str(SURVEYED_CONFIG),
                                                origin["id"], dest["id"], "surveyed"))
                path = route["edge_ids"]
                for index, edge in enumerate(path):
                    steps = [s for s in route["steps"] if s["edge_id"] == edge]
                    spoken = " ".join(s["instruction_vi"] for s in steps).lower()
                    cards = " ".join(lm for s in steps for lm in s["landmark_texts"]).lower()
                    if edge in {"E08", "E14", "E37", "E42", "E43"} or (
                        edge == "E41" and (not index or path[index - 1] != "E45")
                    ):
                        self.assertNotIn("bồn cây", spoken + cards)
                    if edge in {"E34", "E40"}:
                        self.assertNotIn("bồn cây", cards)
                        self.assertIn("vỉa hè sát tường", spoken)
                        self.assertIn("ngang", spoken)
                    pair = (path[index - 1], edge) if index else None
                    expected = {("E43", "E34"): "trái", ("E43", "E40"): "phải",
                                ("E08", "E42"): "phải", ("E41", "E42"): "trái"}
                    if pair in expected:
                        self.assertIn("rẽ " + expected[pair], spoken)
                        turns.add(pair)
        self.assertEqual(len(turns), 4)

    def test_e10_preserves_bollard_sequence_without_silent_landmark_drop(self) -> None:
        res = json.loads(
            bridge.route(str(self.baseline_data), str(SURVEYED_CONFIG), "N02", "N13", "surveyed")
        )
        e10_steps = [s for s in res["steps"] if s["edge_id"] == "E10"]
        self.assertGreaterEqual(len(e10_steps), 1)
        combined_text = " ".join(s["instruction_vi"] for s in e10_steps)
        all_landmarks = [lm for s in e10_steps for lm in s["landmark_texts"]]

        self.assertIn("Từ vỉa hè, rẽ phải", combined_text)
        self.assertFalse(any(s["action"] == "confirm_direction" for s in e10_steps))
        self.assertIn("xe máy đậu bên phải", combined_text)
        self.assertTrue(all_landmarks, "E10 landmark_texts must not be dropped")
        self.assertIn("cột chắn kim loại", combined_text)
        self.assertIn("rẽ phải giữ cột bên phải", combined_text)
        self.assertIn("hành lang mái vòm", combined_text)

    def test_newbie_friendly_guidance_avoids_unrelated_buildings_and_internal_ids(self) -> None:
        pois_payload = json.loads(
            bridge.list_pois(str(self.baseline_data), str(SURVEYED_CONFIG), "surveyed")
        )
        poi_ids = [p["id"] for p in pois_payload["pois"]]

        # Navigating from Cổng phụ trái to Tòa C must not rely on knowing Tòa I.
        n01_to_n12 = json.loads(
            bridge.route(str(self.baseline_data), str(SURVEYED_CONFIG), "N01", "N12", "surveyed")
        )
        full_n01_n12 = " ".join(s["instruction_vi"] for s in n01_to_n12["steps"])
        self.assertNotIn("Tòa I", full_n01_n12)
        self.assertIn("Tòa C", full_n01_n12)

        # Navigating from Cổng phụ phải to Tòa C must not rely on knowing unrelated buildings.
        n02_to_n12 = json.loads(
            bridge.route(str(self.baseline_data), str(SURVEYED_CONFIG), "N02", "N12", "surveyed")
        )
        full_n02_n12 = " ".join(s["instruction_vi"] for s in n02_to_n12["steps"])
        for unrelated in ("Tòa I", "Tòa A", "Tòa B", "Giảng đường 1"):
            self.assertNotIn(unrelated, full_n02_n12)

        # No route may leak internal node/edge IDs, awkward prefixes, or TTS-hostile loanwords/abbreviations.
        forbidden_tokens = ("N08", "N09", "N17", "E06", "GD1", "dọc theo Dọc", "dọc theo Từ", "inox", "15-20", " cm")
        for u in poi_ids:
            for v in poi_ids:
                if u == v:
                    continue
                route = json.loads(
                    bridge.route(str(self.baseline_data), str(SURVEYED_CONFIG), u, v, "surveyed")
                )
                for step in route["steps"]:
                    for token in forbidden_tokens:
                        self.assertNotIn(
                            token,
                            step["instruction_vi"],
                            f"Route {u}->{v} step {step['step_number']} leaked {token!r}: {step['instruction_vi']!r}",
                        )

    def test_n10_and_n14_anchors_fit_limits_and_route_cleanly_when_enabled_in_memory(self) -> None:
        for node_raw in self.raw["nodes"]:
            if node_raw["is_poi"]:
                self.assertLessEqual(
                    count_words(node_raw["orientation_anchor"]), self.limits.max_words
                )
                self.assertLessEqual(
                    count_sentences(node_raw["orientation_anchor"]), self.limits.max_sentences
                )
                self.assertLessEqual(
                    count_words(node_raw["arrival_cue"]), self.limits.max_words
                )

        mod = copy.deepcopy(self.raw)
        next(n for n in mod["nodes"] if n["id"] == "N14")["is_poi"] = True
        for edge in mod["edges"]:
            if edge["id"] in ("E11", "E22", "E23"):
                edge["routing_status"] = "READY"
                edge["unit_cost"] = 1.0
        campus = CampusData(
            nodes=tuple(_build_node(n) for n in mod["nodes"]),
            edges=tuple(_build_edge(e) for e in mod["edges"]),
            provenance=Provenance.SURVEYED,
        )
        engine = NavigationEngine(
            campus, cost_model=TopologicalCostModel(), instruction_limits=self.limits
        )
        r_n10_n14 = engine.find_route("N10", "N14")
        r_n10_n13 = engine.find_route("N10", "N13")
        self.assertEqual(r_n10_n14.status, RouteStatus.OK)
        self.assertEqual(r_n10_n13.status, RouteStatus.OK)
        self.assertIn("bồn cây trước Tòa B", r_n10_n14.steps[0].instruction_vi)
        self.assertIn("chậu cây", r_n10_n14.steps[0].instruction_vi.lower())
        self.assertNotIn("để vào hành lang", r_n10_n13.steps[0].instruction_vi)



    def test_second_survey_replaces_guidance_by_directed_pair(self) -> None:
        authored = {
            (route["origin_id"], route["destination_id"]): route
            for route in self.raw["surveyed_routes"]
        }
        self.assertEqual(len(authored), 35)
        self.assertEqual(len(self.raw["surveyed_routes"]), len(authored))
        pois = [n["id"] for n in self.raw["nodes"] if n["is_poi"]]
        legacy_pairs = {
            ("N01", "N02"), ("N02", "N01"), ("N10", "N02"), ("N11", "N02"),
            ("N12", "N02"), ("N13", "N01"), ("N18", "N01"),
        }
        gate_two_building_a_paths = {
            ("N02", "N13"): ["N02", "N05", "N06", "N17", "N09", "N13"],
            ("N13", "N02"): ["N13", "N09", "N17", "N06", "N05", "N02"],
        }

        def words(text: str) -> list[str]:
            return re.findall(r"\w+", text.casefold())

        seen_legacy = set()
        for origin in pois:
            for destination in pois:
                if origin == destination:
                    continue
                with self.subTest(origin=origin, destination=destination):
                    result = json.loads(bridge.route(
                        str(SURVEYED_DATA), str(SURVEYED_CONFIG), origin, destination, "surveyed"
                    ))
                    self.assertTrue(result["ok"])
                    expected_path = gate_two_building_a_paths.get((origin, destination))
                    if expected_path is not None:
                        self.assertEqual(result["node_ids"], expected_path)
                    route = authored.get((origin, destination))
                    if route is None:
                        seen_legacy.add((origin, destination))
                        baseline = json.loads(bridge.route(
                            str(self.baseline_data), str(SURVEYED_CONFIG), origin, destination, "surveyed"
                        ))
                        self.assertEqual(result, baseline)
                        continue

                    steps = result["steps"]
                    self.assertTrue(steps[0]["is_orientation_anchor"])
                    self.assertEqual([s["is_arrival_cue"] for s in steps], [False] * (len(steps) - 1) + [True])
                    source = [*route["orientation_vi"]]
                    for leg in route["legs"]:
                        source.extend(leg["instructions_vi"])
                    self.assertEqual(
                        words(" ".join(s["instruction_vi"] for s in steps)),
                        words(" ".join(source)),
                    )
                    self.assertEqual(result["edge_ids"], [leg["edge_id"] for leg in route["legs"]])
                    self.assertEqual(len(result["node_ids"]), len(result["edge_ids"]) + 1)
                    for index, step in enumerate(steps, start=1):
                        self.assertEqual(step["step_number"], index)
                        self.assertLessEqual(count_words(step["instruction_vi"]), self.limits.max_words)
                        self.assertLessEqual(count_sentences(step["instruction_vi"]), self.limits.max_sentences)
        self.assertEqual(seen_legacy, legacy_pairs)

    def test_b_to_i_uses_bench_and_finishes_on_sixth_instruction(self) -> None:
        result = json.loads(bridge.route(
            str(SURVEYED_DATA), str(SURVEYED_CONFIG), "N10", "N11", "surveyed"
        ))
        steps = result["steps"]
        self.assertEqual(len(steps), 6)
        self.assertIn("ghế đá phía sau", steps[2]["instruction_vi"])
        self.assertFalse(any(step["is_arrival_cue"] for step in steps[:-1]))
        self.assertTrue(steps[-1]["is_arrival_cue"])
        self.assertEqual(steps[-1]["edge_id"], "E13")
        self.assertIn("quẹo trái", steps[-1]["instruction_vi"])
        self.assertIn("đã tới lối vào tòa I", steps[-1]["instruction_vi"])
        self.assertTrue(all("đã hoàn tất" not in step["instruction_vi"] for step in steps))

    def test_surveyed_gate_names_and_lecture_hall_cue(self) -> None:
        engine = bridge._engine(str(SURVEYED_DATA), str(SURVEYED_CONFIG), "surveyed")
        for origin in engine.campus.poi_ids():
            for destination in engine.campus.poi_ids():
                if origin == destination:
                    continue
                for step in engine.find_route(origin, destination).steps:
                    self.assertNotRegex(step.instruction_vi.lower(), r"cổng (?:phụ )?(?:số )?[12]\b")
        cues = engine.find_route("N18", "N02").steps
        self.assertEqual(len(cues), 7)
        self.assertIn("ghế đá nằm bên phải", cues[1].instruction_vi)
        self.assertTrue(cues[-1].is_arrival_cue)
        self.assertIn("cổng phụ phải", cues[-1].instruction_vi.lower())

    def test_v017_surveyed_routes_include_step_count_guidance(self) -> None:
        engine = bridge._engine(str(SURVEYED_DATA), str(SURVEYED_CONFIG), "surveyed")
        self.assertEqual(len(self.raw["surveyed_routes"]), 35)
        for route in self.raw["surveyed_routes"]:
            origin = route["origin_id"]
            destination = route["destination_id"]
            with self.subTest(origin=origin, destination=destination):
                result = engine.find_route(origin, destination)
                self.assertEqual(result.status, RouteStatus.OK)
                combined = " ".join(step.instruction_vi for step in result.steps)
                self.assertRegex(combined, r"\d+\s+bước")

    def test_second_survey_reroute_respects_grouped_segments_and_keeps_walked_guidance(self) -> None:
        engine = bridge._engine(str(SURVEYED_DATA), str(SURVEYED_CONFIG), "surveyed")
        original = engine.find_route("N01", "N13")
        self.assertEqual(original.edge_ids, ("E47", "E03", "E04", "E18", "E07", "E10"))

        detour = engine.reroute("N06", "N13", ["E47", "E03", "E04"], ["E18"])
        self.assertEqual(detour.status, RouteStatus.OK)
        self.assertEqual(detour.edge_ids, ("E47", "E03", "E04", "E08", "E40", "E10"))
        prefix = {None, "E47", "E03", "E04"}
        self.assertEqual(
            [s for s in detour.steps if s.edge_id in prefix and not s.is_arrival_cue],
            [s for s in original.steps if s.edge_id in prefix and not s.is_arrival_cue],
        )

        # E49 includes the common approach to the lecture hall door (E42).
        blocked = engine.reroute("N17", "N18", ["E03", "E04", "E18"], ["E49"])
        self.assertEqual(blocked.status, RouteStatus.NO_ROUTE)

class InvalidEdgeDataValidationTest(unittest.TestCase):
    def setUp(self) -> None:
        self.raw = json.loads(SURVEYED_DATA.read_text(encoding="utf-8"))
        self.surveyed_options = ValidationOptions(
            enforce_node_count=False,
            enforce_edge_count=False,
            orphan_policy=OrphanPolicy.DEGREE_ZERO,
            allow_null_length=True,
        )

    def _core_validation(self, raw: dict) -> object:
        return validate_campus_data(
            raw,
            provenance=Provenance.SURVEYED,
            options=self.surveyed_options,
        )

    def _standalone_validation(self, raw: dict) -> dict:
        with tempfile.TemporaryDirectory() as tmp:
            data_path = Path(tmp) / "campus.json"
            data_path.write_text(json.dumps(raw, ensure_ascii=False), encoding="utf-8")
            return validate_draft_dataset(
                data_path,
            )

    def test_core_validator_rejects_invalid_topological_unit_costs(self) -> None:
        ready_edge = next(edge for edge in self.raw["edges"] if edge["routing_status"] == "READY")
        for value in (math.nan, math.inf, -math.inf, True, 0.0, -1.0):
            with self.subTest(unit_cost=value):
                raw = copy.deepcopy(self.raw)
                edge = next(item for item in raw["edges"] if item["id"] == ready_edge["id"])
                edge["unit_cost"] = value
                result = self._core_validation(raw)
                self.assertTrue(
                    any(issue.path.endswith(".unit_cost") for issue in result.errors),
                    f"accepted invalid unit_cost {value!r}",
                )

    def test_core_validator_rejects_invalid_measured_distances(self) -> None:
        ready_edge = next(edge for edge in self.raw["edges"] if edge["routing_status"] == "READY")
        for value in (math.nan, math.inf, -math.inf, True, -5.0):
            with self.subTest(length_m=value):
                raw = copy.deepcopy(self.raw)
                edge = next(item for item in raw["edges"] if item["id"] == ready_edge["id"])
                edge["length_m"] = value
                result = self._core_validation(raw)
                self.assertTrue(
                    any(issue.path.endswith(".length_m") for issue in result.errors),
                    f"accepted non-finite length_m {value!r}",
                )

    def test_surveyed_core_requires_explicit_edge_eligibility_and_ready_cost(self) -> None:
        ready_edge = next(edge for edge in self.raw["edges"] if edge["routing_status"] == "READY")
        for field in ("routing_status", "unit_cost"):
            with self.subTest(missing_field=field):
                raw = copy.deepcopy(self.raw)
                edge = next(item for item in raw["edges"] if item["id"] == ready_edge["id"])
                edge.pop(field)
                result = self._core_validation(raw)
                self.assertTrue(
                    any(issue.path.endswith(f".{field}") for issue in result.errors),
                    f"accepted missing surveyed {field}",
                )

    def test_topological_cost_model_does_not_replace_invalid_explicit_costs(self) -> None:
        ready_raw = copy.deepcopy(
            next(edge for edge in self.raw["edges"] if edge["routing_status"] == "READY")
        )
        edge = _build_edge(ready_raw)
        model = TopologicalCostModel()
        for value in (None, math.nan, math.inf, -math.inf, True, 0.0, -1.0):
            with self.subTest(unit_cost=value):
                with self.assertRaises(NonPositiveEdgeCostError):
                    model.cost(replace(edge, unit_cost=value), None)

    def test_standalone_map_validator_rejects_nonfinite_and_nonpositive_lengths(self) -> None:
        ready_edge = next(edge for edge in self.raw["edges"] if edge["routing_status"] == "READY")
        for value in (math.nan, math.inf, -math.inf, -1.0):
            with self.subTest(length_m=value):
                raw = copy.deepcopy(self.raw)
                edge = next(item for item in raw["edges"] if item["id"] == ready_edge["id"])
                edge["length_m"] = value
                result = self._standalone_validation(raw)
                self.assertTrue(
                    any("length_m" in message for message in result["errors"]),
                    f"accepted invalid length_m {value!r}",
                )

    def test_standalone_map_validator_rejects_nonfinite_or_missing_ready_costs(self) -> None:
        ready_edge = next(edge for edge in self.raw["edges"] if edge["routing_status"] == "READY")
        for value in (math.nan, math.inf, -math.inf):
            with self.subTest(unit_cost=value):
                raw = copy.deepcopy(self.raw)
                edge = next(item for item in raw["edges"] if item["id"] == ready_edge["id"])
                edge["unit_cost"] = value
                result = self._standalone_validation(raw)
                self.assertTrue(
                    any("unit_cost" in message for message in result["errors"]),
                    f"accepted invalid unit_cost {value!r}",
                )

        raw = copy.deepcopy(self.raw)
        edge = next(item for item in raw["edges"] if item["id"] == ready_edge["id"])
        edge.pop("unit_cost")
        result = self._standalone_validation(raw)
        self.assertTrue(
            any("unit_cost" in message for message in result["errors"]),
            "accepted a READY surveyed edge with no unit_cost",
        )

    def test_metric_ready_edge_uses_length_without_unit_cost(self) -> None:
        raw = json.loads(SYNTHETIC_DATA.read_text(encoding="utf-8"))
        edge = raw["edges"][0]
        edge["routing_status"] = "READY"
        edge.pop("unit_cost", None)
        self.assertFalse(validate_campus_data(raw, provenance=Provenance.SYNTHETIC).errors)

        edge["unit_cost"] = True
        result = validate_campus_data(raw, provenance=Provenance.SYNTHETIC)
        self.assertTrue(any(issue.path == "edges[0].unit_cost" for issue in result.errors))

        edge.pop("unit_cost")
        edge["length_m"] = None
        result = validate_campus_data(
            raw, provenance=Provenance.SYNTHETIC, options=ValidationOptions(allow_null_length=True)
        )
        self.assertTrue(any(issue.path == "edges[0].length_m" for issue in result.errors))

    def test_surveyed_non_routable_edge_does_not_require_unit_cost(self) -> None:
        for status in ("NEEDS_SURVEY", "REJECTED"):
            with self.subTest(status=status):
                raw = copy.deepcopy(self.raw)
                edge = raw["edges"][0]
                edge["routing_status"] = status
                edge.pop("unit_cost", None)
                self.assertFalse(self._core_validation(raw).errors)

    def test_standalone_cli_photo_root_contract(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            base = Path(tmp)
            data_path = base / "campus.json"
            raw = copy.deepcopy(self.raw)
            for node in raw["nodes"]:
                node.get("metadata", {}).pop("photo_file_disk", None)
            raw["nodes"][0].setdefault("metadata", {})["photo_file_disk"] = "fixture.heic"
            data_path.write_text(json.dumps(raw), encoding="utf-8")
            photos = base / "photos"
            photos.mkdir()
            photo = photos / "fixture.heic"
            photo.touch()
            command = [sys.executable, str(REPO_ROOT / "data" / "validate_map_data.py"), str(data_path)]
            cases = (
                ([], 0, "audit skipped"),
                ([str(photos)], 0, "audit performed"),
                ([str(base / "missing")], 1, "does not exist"),
                ([str(photo)], 1, "is not a directory"),
            )
            for args, expected_exit, expected_output in cases:
                with self.subTest(args=args):
                    run = subprocess.run(command + args, capture_output=True, encoding="utf-8")
                    self.assertEqual(expected_exit, run.returncode, run.stdout + run.stderr)
                    self.assertIn(expected_output, run.stdout)
                    self.assertEqual(expected_exit == 0, "CHECKS PASSED" in run.stdout)

            photo.unlink()
            run = subprocess.run(command + [str(photos)], capture_output=True, encoding="utf-8")
            self.assertEqual(1, run.returncode, run.stdout + run.stderr)
            self.assertIn("Referenced photo file not found", run.stdout)
            self.assertNotIn("CHECKS PASSED", run.stdout)

    def test_standalone_validator_never_probes_an_implicit_external_photo_path(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            data_path = Path(tmp) / "campus.json"
            data_path.write_text(json.dumps(self.raw, ensure_ascii=False), encoding="utf-8")
            probed_paths: list[Path] = []

            def only_allow_dataset_path(path: Path) -> bool:
                probed_paths.append(path)
                if path == data_path:
                    return True
                raise AssertionError(f"validator probed an unrequested path: {path}")

            with patch.object(Path, "exists", new=only_allow_dataset_path):
                result = validate_draft_dataset(data_path)

            self.assertEqual(probed_paths, [data_path])
            self.assertEqual(result["photo_audit"]["verified_on_disk"], [])
            self.assertEqual(result["photo_audit"]["duplicate_pairs_verified"], [])


class InstructionRobustnessTest(unittest.TestCase):
    def setUp(self) -> None:
        self.limits = InstructionLimits(max_words=30, max_sentences=2)
        self.generator = RouteInstructionGenerator(self.limits)

    @staticmethod
    def _make_poi(
        node_id: str,
        anchor: str = "Bạn đứng tại điểm xuất phát.",
        arrival: str = "Bạn đã đến điểm đích.",
    ) -> Node:
        return Node(
            id=node_id,
            name_vi=f"Điểm {node_id}",
            aliases=(node_id.lower(),),
            zone="Khu thử nghiệm",
            is_poi=True,
            orientation_anchor=anchor,
            arrival_cue=arrival,
            surveyed_at=date(2026, 11, 12),
        )

    def test_overlong_orientation_anchor_splits_sequentially_without_error(self) -> None:
        legacy_n14_anchor = (
            "Bạn đang đứng tại điểm giao Tòa B và Tòa F, trong hành lang Tòa F. "
            "Có thể đến đây bằng đường hành lang Tòa B thẳng hoặc đường ngoài rẽ trái vào hành lang."
        )
        self.assertEqual(count_words(legacy_n14_anchor), 35)
        n_start = self._make_poi("N14", anchor=legacy_n14_anchor)
        n_end = self._make_poi("N16")
        edge = Edge(
            id="E_TEST",
            from_id="N14",
            to_id="N16",
            length_m=None,
            action=EdgeAction.GO_STRAIGHT,
            way_type=_build_edge(
                {
                    "id": "E_TMP",
                    "from_id": "N14",
                    "to_id": "N16",
                    "length_m": None,
                    "action": "go_straight",
                    "way_type": "corridor_wall",
                    "landmarks": [{"type": "structural", "text_vi": "hành lang Tòa F"}],
                    "surveyed_at": "2026-11-12",
                }
            ).way_type,
            landmarks=(Landmark(LandmarkType.STRUCTURAL, "hành lang Tòa F"),),
            accessibility_note=None,
            surveyed_at=date(2026, 11, 12),
        )
        campus = CampusData(nodes=(n_start, n_end), edges=(edge,), provenance=Provenance.SURVEYED)

        steps = self.generator.generate(campus, ("N14", "N16"), (edge,))
        orientation_steps = [s for s in steps if s.is_orientation_anchor]
        self.assertEqual(len(orientation_steps), 2)
        for step in steps:
            self.assertLessEqual(count_words(step.instruction_vi), 30)
            self.assertLessEqual(count_sentences(step.instruction_vi), 2)
        self.assertEqual([s.step_number for s in steps], list(range(1, len(steps) + 1)))
        self.assertTrue(steps[-1].is_arrival_cue)
        self.assertFalse(any(s.is_arrival_cue for s in steps[:-1]))

    def test_overlong_single_landmark_is_split_never_silently_dropped(self) -> None:
        legacy_e10_landmark = (
            "Từ N09 rẽ phải về hàng cột chắn inox, đi thẳng đến cột chắn, "
            "sau đó rẽ phải giữ cột chắn bên phải để đến lối vào hành lang Tòa A"
        )
        n_start = self._make_poi("N09")
        n_end = self._make_poi("N13")
        edge = _build_edge(
            {
                "id": "E10",
                "from_id": "N09",
                "to_id": "N13",
                "length_m": None,
                "action": "go_straight",
                "way_type": "sidewalk_curb",
                "landmarks": [{"type": "structural", "text_vi": legacy_e10_landmark}],
                "accessibility_note": "Mặt đường bằng phẳng, chú ý xe máy đậu bên phải.",
                "surveyed_at": "2026-11-12",
            }
        )
        campus = CampusData(nodes=(n_start, n_end), edges=(edge,), provenance=Provenance.SURVEYED)

        steps = self.generator.generate(campus, ("N09", "N13"), (edge,))
        edge_steps = [s for s in steps if s.edge_id == "E10"]
        self.assertGreaterEqual(len(edge_steps), 2)
        combined = " ".join(s.instruction_vi for s in edge_steps)
        self.assertIn("cột chắn inox", combined)
        self.assertIn("rẽ phải giữ cột chắn bên phải", combined)
        self.assertIn("lối vào hành lang Tòa A", combined)
        self.assertEqual(edge_steps[0].instruction_vi, edge.accessibility_note)
        self.assertEqual(edge_steps[1].landmark_texts, (legacy_e10_landmark,))
        for step in edge_steps:
            self.assertLessEqual(count_words(step.instruction_vi), 30)

    def test_multiple_long_landmarks_preserve_all_cues_across_steps(self) -> None:
        n_start = self._make_poi("N01")
        n_end = self._make_poi("N02")
        lm1 = "dãy bồn cây bê tông chạy dọc bên tay trái gần khu vực cổng phụ thứ nhất"
        lm2 = "hàng ghế đá sát vách tường hành lang dẫn thẳng tới cửa kính lớn phía trước"
        edge = _build_edge(
            {
                "id": "E_MULTI",
                "from_id": "N01",
                "to_id": "N02",
                "length_m": 25.0,
                "action": "go_straight",
                "way_type": "sidewalk_curb",
                "landmarks": [
                    {"type": "structural", "text_vi": lm1},
                    {"type": "structural", "text_vi": lm2},
                ],
                "surveyed_at": None,
            }
        )
        campus = CampusData(nodes=(n_start, n_end), edges=(edge,), provenance=Provenance.SYNTHETIC)

        steps = self.generator.generate(campus, ("N01", "N02"), (edge,))
        edge_steps = [s for s in steps if s.edge_id == "E_MULTI"]
        self.assertEqual(len(edge_steps), 2)
        self.assertEqual(edge_steps[0].distance_m, 25.0)
        self.assertEqual(edge_steps[1].distance_m, 0.0)
        self.assertEqual(edge_steps[0].landmark_texts, (lm1,))
        self.assertEqual(edge_steps[1].landmark_texts, (lm2,))

    def test_overlong_arrival_cue_marks_only_final_step_as_arrival_cue(self) -> None:
        long_arrival = (
            "Bạn đã tới trước cửa chính của tòa nhà nghiên cứu trung tâm với hai cột đá lớn hai bên. "
            "Bậc thềm thấp nằm ngay phía trước mặt, tay vịn kim loại nằm sát bên phải lối vào."
        )
        n_start = self._make_poi("N01")
        n_end = self._make_poi("N02", arrival=long_arrival)
        edge = _build_edge(
            {
                "id": "E01",
                "from_id": "N01",
                "to_id": "N02",
                "length_m": None,
                "action": "go_straight",
                "way_type": "corridor_wall",
                "landmarks": [{"type": "structural", "text_vi": "tường hành lang bên trái"}],
                "surveyed_at": "2026-11-12",
            }
        )
        campus = CampusData(nodes=(n_start, n_end), edges=(edge,), provenance=Provenance.SURVEYED)

        steps = self.generator.generate(campus, ("N01", "N02"), (edge,))
        arrival_steps = [s for s in steps if s.action == "arrival"]
        self.assertEqual(len(arrival_steps), 2)
        self.assertFalse(arrival_steps[0].is_arrival_cue)
        self.assertTrue(arrival_steps[1].is_arrival_cue)
        self.assertTrue(steps[-1].is_arrival_cue)

    def test_unsplittable_unpunctuated_clause_raises_instruction_error(self) -> None:
        tight_gen = RouteInstructionGenerator(InstructionLimits(max_words=4, max_sentences=1))
        bad_node = self._make_poi(
            "N01",
            anchor="Một câu dài liên tục không có dấu phẩy để tách thành phần nhỏ.",
        )
        end_node = self._make_poi("N02", arrival="Đích đến.")
        edge = _build_edge(
            {
                "id": "E01",
                "from_id": "N01",
                "to_id": "N02",
                "length_m": None,
                "action": "go_straight",
                "way_type": "corridor_wall",
                "landmarks": [{"type": "structural", "text_vi": "tường"}],
                "surveyed_at": "2026-11-12",
            }
        )
        campus = CampusData(nodes=(bad_node, end_node), edges=(edge,), provenance=Provenance.SURVEYED)
        with self.assertRaises(InstructionGenerationError):
            tight_gen.generate(campus, ("N01", "N02"), (edge,))

    def test_parallel_equal_cost_edges_currently_tie_break_by_edge_id(self) -> None:
        raw = json.loads(SURVEYED_DATA.read_text(encoding="utf-8"))
        next(n for n in raw["nodes"] if n["id"] == "N14")["is_poi"] = True
        for edge in raw["edges"]:
            if edge["id"] in ("E11", "E12"):
                edge["routing_status"] = "READY"
                edge["unit_cost"] = 1.0
        campus = CampusData(
            nodes=tuple(_build_node(n) for n in raw["nodes"]),
            edges=tuple(_build_edge(e) for e in raw["edges"]),
            provenance=Provenance.SURVEYED,
        )
        engine = NavigationEngine(
            campus, cost_model=TopologicalCostModel(), instruction_limits=self.limits
        )
        res = engine.find_route("N10", "N14")
        self.assertEqual(res.status, RouteStatus.OK)
        self.assertEqual(res.edge_ids, ("E11",))
        self.assertIn("stable_edge_id_tie_break_provisional", res.provisional)

    def test_dijkstra_keeps_separate_states_for_incoming_edges(self) -> None:
        nodes = (
            self._make_poi("S", anchor="Bạn đứng tại điểm S."),
            Node("A", "A", (), "Khu thử nghiệm", False, None, None, None),
            Node("B", "B", (), "Khu thử nghiệm", False, None, None, None),
            Node("X", "X", (), "Khu thử nghiệm", False, None, None, None),
            self._make_poi("T", arrival="Bạn đã đến điểm T."),
        )

        def edge(edge_id: str, from_id: str, to_id: str) -> Edge:
            return Edge(
                id=edge_id,
                from_id=from_id,
                to_id=to_id,
                length_m=None,
                action=EdgeAction.GO_STRAIGHT,
                way_type=WayType.OPEN_YARD,
                landmarks=(),
                accessibility_note=None,
                surveyed_at=None,
            )

        class IncomingSensitiveCost:
            name = "incoming_sensitive_test"
            provisional_notes: tuple[str, ...] = ()

            def cost(self, current: Edge, previous: Edge | None) -> float:
                if current.id == "E_XT" and previous is not None and previous.id == "E_AX":
                    return 100.0
                return 1.0

        edges = (
            edge("E_SA", "S", "A"),
            edge("E_AX", "A", "X"),
            edge("E_SB", "S", "B"),
            edge("E_BX", "B", "X"),
            edge("E_XT", "X", "T"),
        )
        engine = NavigationEngine(
            CampusData(nodes=nodes, edges=edges, provenance=Provenance.SYNTHETIC),
            cost_model=IncomingSensitiveCost(),
        )

        result = engine.find_route("S", "T")

        self.assertEqual(result.status, RouteStatus.OK)
        self.assertEqual(result.edge_ids, ("E_SB", "E_BX", "E_XT"))
        self.assertEqual(result.total_cost, 3.0)


class RerouteBlockageTest(unittest.TestCase):
    """Blocked-segment rerouting on the surveyed map used by Android.

    Covers the walked prefix, the parallel path, direction pairs, the
    incoming-direction sentence, and the rejoin point after a detour.
    """

    def setUp(self) -> None:
        bridge.clear_cache()
        self.engine = bridge._engine(str(SURVEYED_DATA), str(SURVEYED_CONFIG), "surveyed")

    def tearDown(self) -> None:
        bridge.clear_cache()

    def test_block_e05_at_n04_keeps_prefix_and_uses_parallel_e06(self) -> None:
        result = self.engine.reroute("N04", "N10", ["E01", "E02"], ["E05"])
        self.assertEqual(result.status, RouteStatus.OK)
        self.assertEqual(result.node_ids, ("N01", "N03", "N04", "N08", "N10"))
        self.assertEqual(result.edge_ids, ("E01", "E02", "E06", "E09"))
        # The walked prefix is glued back before the new continuation.
        e06_steps = [s for s in result.steps if s.edge_id == "E06"]
        e06_text = " ".join(s.instruction_vi for s in e06_steps)
        self.assertIn("vỉa hè sát tường", e06_text)
        # The sentence follows the incoming direction from E02.
        self.assertIn("Bồn cây ở bên phải", e06_text)
        # The rejoin point keeps its entry check because E06 is not a
        # confirmed approach for E09.
        e09_steps = [s for s in result.steps if s.edge_id == "E09"]
        self.assertEqual(e09_steps[0].action, "confirm_direction")

    def test_block_e05_also_blocks_its_reverse_e31(self) -> None:
        result = self.engine.reroute("N08", "N01", ["E26"], ["E05"])
        self.assertEqual(result.status, RouteStatus.OK)
        self.assertEqual(result.edge_ids, ("E26", "E32", "E28", "E27"))
        self.assertNotIn("E31", result.edge_ids)

    def test_blocking_both_parallels_returns_no_route(self) -> None:
        result = self.engine.reroute("N04", "N10", ["E01", "E02"], ["E05", "E06"])
        self.assertFalse(result.ok)
        self.assertEqual(result.status, RouteStatus.NO_ROUTE)

    def test_completed_prefix_must_end_at_the_reported_junction(self) -> None:
        with self.assertRaises(GraphIntegrityError):
            self.engine.reroute("N04", "N10", ["E01"], ["E05"])


class AndroidBridgeSyncAndReachabilityTest(unittest.TestCase):
    def setUp(self) -> None:
        bridge.clear_cache()

    def tearDown(self) -> None:
        bridge.clear_cache()

    def test_bridge_cache_reloads_when_same_path_file_changes(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            tmp_dir = Path(tmp)
            data_path = tmp_dir / "campus.surveyed.json"
            config_path = tmp_dir / "routing_config.surveyed.json"
            config_path.write_bytes(SURVEYED_CONFIG.read_bytes())

            # Simulate an older 6-POI cached extraction at the exact same private path.
            legacy_doc = json.loads(SURVEYED_DATA.read_text(encoding="utf-8"))
            legacy_doc.pop("surveyed_routes")
            legacy_ids = {"N01", "N02", "N11", "N12", "N13", "N16"}
            for node in legacy_doc["nodes"]:
                node["is_poi"] = node["id"] in legacy_ids
                if node["id"] == "N17":
                    node["is_poi"] = False
            data_path.write_text(json.dumps(legacy_doc, ensure_ascii=False), encoding="utf-8")

            first = json.loads(bridge.list_pois(str(data_path), str(config_path), "surveyed"))
            self.assertEqual([poi["id"] for poi in first["pois"]], sorted(legacy_ids))
            first_sha = first["data_sha256"]

            # Overwrite the same file path with finalized 7-POI surveyed data without clear_cache().
            data_path.write_bytes(SURVEYED_DATA.read_bytes())
            second = json.loads(bridge.list_pois(str(data_path), str(config_path), "surveyed"))
            self.assertNotEqual(first_sha, second["data_sha256"])
            self.assertEqual(
                second["data_sha256"],
                hashlib.sha256(SURVEYED_DATA.read_bytes()).hexdigest(),
            )
            self.assertEqual(
                [poi["id"] for poi in second["pois"]],
                ["N01", "N02", "N10", "N11", "N12", "N13", "N18"],
            )
            n18 = next(poi for poi in second["pois"] if poi["id"] == "N18")
            self.assertEqual(n18["name_vi"], "Giảng đường 1")

    def test_reachable_destinations_matches_visible_endpoint_routes_and_stays_isolated(self) -> None:
        # Warm synthetic engine alongside surveyed engine to confirm isolation.
        syn_pois = json.loads(bridge.list_pois(str(SYNTHETIC_DATA), str(SYNTHETIC_CONFIG), "synthetic"))
        self.assertEqual(syn_pois["provenance"], "synthetic")
        self.assertEqual(len(syn_pois["pois"]), 10)
        self.assertEqual(syn_pois["cost_policy"], "distance_only_zero_coefficient_invariant")

        surveyed_pois = json.loads(bridge.list_pois(str(SURVEYED_DATA), str(SURVEYED_CONFIG), "surveyed"))
        self.assertEqual(surveyed_pois["provenance"], "surveyed")
        self.assertEqual(surveyed_pois["cost_policy"], "topological_unit_step_count")
        poi_ids = [poi["id"] for poi in surveyed_pois["pois"]]
        self.assertEqual(len(poi_ids), 7)
        self.assertNotIn("N17", poi_ids)

        ok_pairs: set[tuple[str, str]] = set()
        no_route_pairs: set[tuple[str, str]] = set()
        n02_n18_entry: dict[str, object] | None = None

        for origin_id in poi_ids:
            payload = json.loads(
                bridge.reachable_destinations(
                    str(SURVEYED_DATA),
                    str(SURVEYED_CONFIG),
                    origin_id,
                    "surveyed",
                )
            )
            destinations = payload["destinations"]
            self.assertEqual(len(destinations), 6)
            dest_ids = [item["id"] for item in destinations]
            self.assertNotIn(origin_id, dest_ids)
            self.assertNotIn("N17", dest_ids)
            for item in destinations:
                pair = (origin_id, item["id"])
                if item["reachable"]:
                    self.assertEqual(item["status"], "OK")
                    self.assertGreater(item["step_count"], 0)
                    ok_pairs.add(pair)
                else:
                    self.assertEqual(item["status"], "NO_ROUTE")
                    self.assertEqual(item["step_count"], 0)
                    no_route_pairs.add(pair)
                if pair == ("N02", "N18"):
                    n02_n18_entry = item

        self.assertEqual(
            ok_pairs,
            {(origin, dest) for origin in poi_ids for dest in poi_ids if origin != dest},
        )
        self.assertEqual(len(no_route_pairs), 0)
        self.assertIsNotNone(n02_n18_entry)
        self.assertTrue(n02_n18_entry["reachable"])  # type: ignore[index]


if __name__ == "__main__":
    unittest.main()

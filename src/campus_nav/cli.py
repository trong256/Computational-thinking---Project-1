"""Command-line validator and navigation runner for the Python Core."""

from __future__ import annotations

import argparse
import json
import sys
from pathlib import Path

from .errors import (
    DataLoadError,
    DataValidationError,
    NavigationError,
)
from .instructions import InstructionLimits
from .loader import load_campus_data, load_routing_config, validate_campus_file
from .models import Provenance
from .routing import NavigationEngine
from .server import (
    DEFAULT_CONFIG_PATH,
    DEFAULT_DATA_PATH,
    DEFAULT_PORT,
    create_server,
)
from .validator import OrphanPolicy, ValidationOptions


def _provenance(value: str) -> Provenance:
    try:
        return Provenance(value)
    except ValueError as exc:
        raise argparse.ArgumentTypeError(
            "provenance phải là synthetic, surveyed hoặc unknown"
        ) from exc


def _orphan_policy(value: str) -> OrphanPolicy:
    try:
        return OrphanPolicy(value)
    except ValueError as exc:
        raise argparse.ArgumentTypeError(
            "orphan policy phải là skip hoặc degree_zero"
        ) from exc


def build_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(
        prog="python -m campus_nav",
        description="Validate Voice-First Campus Map data and run the distance-only navigation core.",
    )
    subparsers = parser.add_subparsers(dest="command", required=True)

    validate = subparsers.add_parser("validate", help="Validate a campus JSON file.")
    validate.add_argument("data", type=Path, help="Path to campus JSON.")
    validate.add_argument("--config", type=Path, default=None, help="Path to routing config JSON.")
    validate.add_argument(
        "--provenance",
        type=_provenance,
        default=Provenance.UNKNOWN,
        help="synthetic, surveyed, or unknown (default: unknown).",
    )
    validate.add_argument(
        "--orphan-policy",
        type=_orphan_policy,
        default=OrphanPolicy.SKIP,
        help="skip or degree_zero (default: skip; unresolved PRD rule).",
    )
    validate.add_argument(
        "--require-reverse-edges",
        action="store_true",
        help="Require a reverse edge for every edge (provisional all-two-way check).",
    )
    validate.add_argument(
        "--enforce-poi-count",
        action="store_true",
        help="Enforce 10-15 POIs in addition to 10-15 nodes.",
    )

    route = subparsers.add_parser(
        "route",
        help="Find a route with the approved distance-only cost model.",
    )
    route.add_argument("data", type=Path, help="Path to campus JSON.")
    route.add_argument("--origin", required=True, help="Origin POI id.")
    route.add_argument("--destination", required=True, help="Destination POI id.")
    route.add_argument("--config", type=Path, default=None, help="Path to routing config JSON.")
    route.add_argument(
        "--provenance",
        type=_provenance,
        default=Provenance.UNKNOWN,
        help="synthetic, surveyed, or unknown (default: unknown).",
    )

    serve = subparsers.add_parser(
        "serve",
        help="Run the local HTTP adapter on 127.0.0.1.",
    )
    serve.add_argument(
        "--data",
        type=Path,
        default=DEFAULT_DATA_PATH,
        help=f"Campus JSON (default: {DEFAULT_DATA_PATH}).",
    )
    serve.add_argument(
        "--config",
        type=Path,
        default=DEFAULT_CONFIG_PATH,
        help=f"Routing config JSON (default: {DEFAULT_CONFIG_PATH}).",
    )
    serve.add_argument(
        "--port",
        type=int,
        default=DEFAULT_PORT,
        help=f"Loopback port (default: {DEFAULT_PORT}).",
    )
    serve.add_argument(
        "--provenance",
        type=_provenance,
        default=Provenance.SYNTHETIC,
        help="synthetic, surveyed, or unknown (default: synthetic).",
    )
    return parser


def main(argv: list[str] | None = None) -> int:
    parser = build_parser()
    args = parser.parse_args(argv)

    if args.command == "serve":
        try:
            campus = load_campus_data(
                args.data,
                config_path=args.config,
                provenance=args.provenance,
            )
            config = load_routing_config(args.config)
        except DataLoadError as exc:
            print(f"ERROR {exc}", file=sys.stderr)
            return 2
        except DataValidationError as exc:
            print(exc.result.format(), file=sys.stderr)
            return 1
        try:
            httpd = create_server(campus, config=config, port=args.port)
        except (OSError, ValueError) as exc:
            print(f"ERROR Không thể khởi động máy chủ: {exc}", file=sys.stderr)
            return 2
        port = httpd.server_address[1]
        print(f"Campus Navigation adapter listening on http://127.0.0.1:{port}", flush=True)
        print("Press Ctrl+C to stop.", flush=True)
        try:
            httpd.serve_forever()
        except KeyboardInterrupt:
            print("\nĐang dừng máy chủ...", file=sys.stderr)
        finally:
            httpd.server_close()
        return 0

    if args.command == "route":
        try:
            campus = load_campus_data(
                args.data,
                config_path=args.config,
                provenance=args.provenance,
            )
            config = load_routing_config(args.config) if args.config is not None else None
        except DataLoadError as exc:
            print(f"ERROR {exc}", file=sys.stderr)
            return 2
        except DataValidationError as exc:
            print(exc.result.format(), file=sys.stderr)
            return 1
        try:
            result = NavigationEngine(
                campus,
                instruction_limits=InstructionLimits.from_config(config),
            ).find_route(args.origin, args.destination)
        except NavigationError as exc:
            print(f"ERROR {exc}", file=sys.stderr)
            return 1
        print(json.dumps(result.to_dict(), ensure_ascii=False, indent=2))
        return 0 if result.ok else 1

    options = ValidationOptions(
        orphan_policy=args.orphan_policy,
        require_reverse_edges=args.require_reverse_edges,
        enforce_poi_count=args.enforce_poi_count,
    )
    try:
        result = validate_campus_file(
            args.data,
            config_path=args.config,
            provenance=args.provenance,
            options=options,
        )
    except DataLoadError as exc:
        print(f"ERROR {exc}", file=sys.stderr)
        return 2

    print(result.format())
    return 0 if result.is_valid else 1

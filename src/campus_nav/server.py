"""Minimal local HTTP adapter for the Voice-First Campus Map navigation core.

The adapter uses only the Python standard library. It binds exclusively to
127.0.0.1, serves a fixed-origin CORS policy, and delegates all navigation and
instruction work to the existing Python Core.

This is an M1C adapter foundation. It does not activate WeightedCostModel,
does not add a production backend, and does not change the PRD or web UI.
"""

from __future__ import annotations

import json
import sys
from http import HTTPStatus
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from typing import Any
from urllib.parse import urlparse

from .instructions import InstructionLimits
from .models import CampusData, Provenance, RoutingConfig
from .routing import DistanceCostModel, NavigationEngine, RouteStatus

ALLOWED_ORIGIN = "http://127.0.0.1:3000"
DEFAULT_HOST = "127.0.0.1"
DEFAULT_PORT = 8000
MAX_BODY_BYTES = 16 * 1024
ADAPTER_VERSION = "0.1.0"
COST_POLICY = "distance_only_zero_coefficient_invariant"

PROJECT_ROOT = Path(__file__).resolve().parents[2]
DEFAULT_DATA_PATH = PROJECT_ROOT / "data" / "synthetic" / "campus.navigation.synthetic.json"
DEFAULT_CONFIG_PATH = PROJECT_ROOT / "data" / "synthetic" / "routing_config.synthetic.json"

DATA_STATUS_BY_PROVENANCE = {
    Provenance.SYNTHETIC: "SYNTHETIC_MOCKUP",
    Provenance.SURVEYED: "SURVEYED_VERIFIED",
    Provenance.UNKNOWN: "UNKNOWN",
}

ROUTE_HTTP_STATUS = {
    RouteStatus.OK: HTTPStatus.OK,
    RouteStatus.SAME_ENDPOINT: HTTPStatus.BAD_REQUEST,
    RouteStatus.ORIGIN_NOT_FOUND: HTTPStatus.NOT_FOUND,
    RouteStatus.DESTINATION_NOT_FOUND: HTTPStatus.NOT_FOUND,
    RouteStatus.ORIGIN_NOT_POI: HTTPStatus.UNPROCESSABLE_ENTITY,
    RouteStatus.DESTINATION_NOT_POI: HTTPStatus.UNPROCESSABLE_ENTITY,
    RouteStatus.NO_ROUTE: HTTPStatus.UNPROCESSABLE_ENTITY,
    RouteStatus.INSTRUCTION_ERROR: HTTPStatus.INTERNAL_SERVER_ERROR,
}


def data_status(provenance: Provenance) -> str:
    return DATA_STATUS_BY_PROVENANCE.get(provenance, "UNKNOWN")


def error_payload(
    code: str,
    message_vi: str,
    *,
    origin_id: str = "",
    destination_id: str = "",
) -> dict[str, Any]:
    return {
        "status": code,
        "ok": False,
        "error_code": code,
        "message_vi": message_vi,
        "origin_id": origin_id,
        "destination_id": destination_id,
        "steps": [],
    }


def _zone_groups(campus: CampusData) -> list[dict[str, Any]]:
    """Group POIs by zone with deterministic adapter-generated zone IDs."""

    nodes = campus.node_by_id()
    by_zone: dict[str, list[dict[str, Any]]] = {}
    for node_id in campus.poi_ids():
        node = nodes[node_id]
        by_zone.setdefault(node.zone, []).append(node.to_dict())

    zones: list[dict[str, Any]] = []
    for index, zone_name in enumerate(sorted(by_zone), start=1):
        zones.append(
            {
                "id": f"Z{index:02d}",
                "name_vi": zone_name,
                "pois": by_zone[zone_name],
            }
        )
    return zones


def _pois_payload(campus: CampusData) -> dict[str, Any]:
    nodes = campus.node_by_id()
    pois = [nodes[node_id].to_dict() for node_id in campus.poi_ids()]
    return {
        "provenance": campus.provenance.value,
        "data_status": data_status(campus.provenance),
        "pois": pois,
        "zones": _zone_groups(campus),
    }


class CampusNavHTTPServer(ThreadingHTTPServer):
    """Loopback-only server carrying the campus and navigation engine."""

    daemon_threads = True
    allow_reuse_address = True

    campus: CampusData
    engine: NavigationEngine

    def handle_error(self, request: Any, client_address: Any) -> None:
        """Avoid noisy tracebacks for ordinary client disconnects."""

        exc = sys.exc_info()[1]
        if isinstance(
            exc,
            (ConnectionResetError, ConnectionAbortedError, BrokenPipeError),
        ):
            return
        print(f"adapter server error: {type(exc).__name__}", file=sys.stderr)


class NavigationAdapterHandler(BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"
    server_version = "CampusNavAdapter/0.1"
    sys_version = ""

    # ------------------------------------------------------------------ HTTP
    def do_OPTIONS(self) -> None:
        if self._reject_unexpected_origin():
            return
        self.send_response(HTTPStatus.NO_CONTENT)
        self._send_cors_headers()
        self.send_header("Access-Control-Allow-Methods", "GET, POST, OPTIONS")
        self.send_header("Access-Control-Allow-Headers", "Content-Type, Accept")
        self.send_header("Access-Control-Max-Age", "86400")
        self.send_header("Cache-Control", "no-store")
        self.send_header("Vary", "Origin")
        self.send_header("Content-Length", "0")
        self.end_headers()

    def do_GET(self) -> None:
        if self._reject_unexpected_origin():
            return
        path = urlparse(self.path).path
        try:
            if path == "/api/v1/health":
                self._send_json(HTTPStatus.OK, self._health_payload())
            elif path == "/api/v1/pois":
                self._send_json(HTTPStatus.OK, _pois_payload(self.server.campus))
            else:
                self._send_json(
                    HTTPStatus.NOT_FOUND,
                    error_payload("NOT_FOUND", "Không tìm thấy tài nguyên."),
                )
        except Exception as exc:  # noqa: BLE001 - fail closed without leaking details
            self._internal_error(exc)

    def do_POST(self) -> None:
        if self._reject_unexpected_origin():
            return
        path = urlparse(self.path).path
        if path != "/api/v1/routes":
            self._send_json(
                HTTPStatus.NOT_FOUND,
                error_payload("NOT_FOUND", "Không tìm thấy tài nguyên."),
            )
            return
        try:
            payload = self._read_json_body()
            if payload is None:
                return
            origin_id, destination_id = self._validate_route_fields(payload)
            if origin_id is None:
                return
            self._handle_route(origin_id, destination_id)
        except Exception as exc:  # noqa: BLE001 - fail closed without leaking details
            self._internal_error(exc)

    def do_PUT(self) -> None:
        self._method_not_allowed()

    def do_PATCH(self) -> None:
        self._method_not_allowed()

    def do_DELETE(self) -> None:
        self._method_not_allowed()

    # --------------------------------------------------------------- handlers
    def _health_payload(self) -> dict[str, Any]:
        campus = self.server.campus
        engine = self.server.engine
        return {
            "status": "ok",
            "component": "campus-nav-adapter",
            "version": ADAPTER_VERSION,
            "provenance": campus.provenance.value,
            "data_status": data_status(campus.provenance),
            "node_count": len(campus.nodes),
            "poi_count": len(campus.poi_ids()),
            "cost_policy": engine.cost_model.name,
        }

    def _handle_route(self, origin_id: str, destination_id: str) -> None:
        result = self.server.engine.find_route(origin_id, destination_id)
        dto = result.to_dict()
        nodes = self.server.campus.node_by_id()

        dto["route_id"] = f"R_{origin_id}_{destination_id}"
        dto["origin_name_vi"] = nodes[origin_id].name_vi if origin_id in nodes else ""
        dto["destination_name_vi"] = (
            nodes[destination_id].name_vi if destination_id in nodes else ""
        )
        dto["data_status"] = data_status(result.data_provenance)
        for step in dto.get("steps", []):
            step["landmark_vi"] = ", ".join(step.get("landmark_texts", []))
        if not result.ok:
            dto["error_code"] = result.status.value

        status = ROUTE_HTTP_STATUS.get(result.status, HTTPStatus.INTERNAL_SERVER_ERROR)
        self._send_json(status, dto)

    def _read_json_body(self) -> dict[str, Any] | None:
        content_type = (self.headers.get("Content-Type") or "").split(";", 1)[0].strip().lower()
        if content_type != "application/json":
            self.close_connection = True
            self._send_json(
                HTTPStatus.UNSUPPORTED_MEDIA_TYPE,
                error_payload(
                    "INVALID_REQUEST",
                    "Yêu cầu phải dùng Content-Type application/json.",
                ),
            )
            return None

        raw_length = self.headers.get("Content-Length")
        if raw_length is None:
            self.close_connection = True
            self._send_json(
                HTTPStatus.BAD_REQUEST,
                error_payload("INVALID_REQUEST", "Thiếu Content-Length của yêu cầu."),
            )
            return None
        try:
            length = int(raw_length)
        except (TypeError, ValueError):
            self.close_connection = True
            self._send_json(
                HTTPStatus.BAD_REQUEST,
                error_payload("INVALID_REQUEST", "Content-Length không hợp lệ."),
            )
            return None
        if length <= 0:
            self.close_connection = True
            self._send_json(
                HTTPStatus.BAD_REQUEST,
                error_payload("INVALID_JSON", "Yêu cầu không hợp lệ. Dữ liệu JSON bị lỗi."),
            )
            return None
        if length > MAX_BODY_BYTES:
            self.close_connection = True
            self._send_json(
                HTTPStatus.REQUEST_ENTITY_TOO_LARGE,
                error_payload("INVALID_REQUEST", "Yêu cầu quá lớn."),
            )
            return None

        raw_body = self.rfile.read(length)
        try:
            payload = json.loads(raw_body.decode("utf-8"))
        except (UnicodeDecodeError, json.JSONDecodeError):
            self._send_json(
                HTTPStatus.BAD_REQUEST,
                error_payload("INVALID_JSON", "Yêu cầu không hợp lệ. Dữ liệu JSON bị lỗi."),
            )
            return None
        if not isinstance(payload, dict):
            self._send_json(
                HTTPStatus.BAD_REQUEST,
                error_payload("INVALID_REQUEST", "Dữ liệu phải là một đối tượng JSON."),
            )
            return None
        return payload

    def _validate_route_fields(
        self, payload: dict[str, Any]
    ) -> tuple[str | None, str | None]:
        missing: list[str] = []
        for field in ("origin_id", "destination_id"):
            value = payload.get(field)
            if not isinstance(value, str) or not value.strip():
                missing.append(field)
        if missing:
            self._send_json(
                HTTPStatus.BAD_REQUEST,
                error_payload(
                    "INVALID_REQUEST",
                    "Thiếu hoặc sai kiểu trường: " + ", ".join(missing) + ".",
                ),
            )
            return None, None
        return payload["origin_id"], payload["destination_id"]

    # --------------------------------------------------------------- responses
    def _send_json(
        self,
        status: HTTPStatus | int,
        payload: dict[str, Any],
        *,
        extra_headers: dict[str, str] | None = None,
    ) -> None:
        body = json.dumps(payload, ensure_ascii=False).encode("utf-8")
        self.send_response(int(status))
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.send_header("Cache-Control", "no-store")
        self.send_header("X-Content-Type-Options", "nosniff")
        self.send_header("Vary", "Origin")
        self._send_cors_headers()
        if extra_headers:
            for name, value in extra_headers.items():
                self.send_header(name, value)
        self.end_headers()
        self.wfile.write(body)

    def _send_cors_headers(self) -> None:
        origin = self.headers.get("Origin")
        if origin == ALLOWED_ORIGIN:
            self.send_header("Access-Control-Allow-Origin", ALLOWED_ORIGIN)

    def _reject_unexpected_origin(self) -> bool:
        origin = self.headers.get("Origin")
        if origin is not None and origin != ALLOWED_ORIGIN:
            self.close_connection = True
            self._send_json(
                HTTPStatus.FORBIDDEN,
                error_payload(
                    "ORIGIN_NOT_ALLOWED",
                    "Nguồn yêu cầu không được phép.",
                ),
            )
            return True
        return False

    def _method_not_allowed(self) -> None:
        if self._reject_unexpected_origin():
            return
        self.close_connection = True
        self._send_json(
            HTTPStatus.METHOD_NOT_ALLOWED,
            error_payload("METHOD_NOT_ALLOWED", "Phương thức HTTP không được hỗ trợ."),
            extra_headers={"Allow": "GET, POST, OPTIONS"},
        )

    def _internal_error(self, exc: Exception) -> None:
        # Server-side diagnostics only; never send a traceback or path to the client.
        print(f"adapter internal error: {type(exc).__name__}", file=sys.stderr)
        self._send_json(
            HTTPStatus.INTERNAL_SERVER_ERROR,
            error_payload(
                "INTERNAL_ERROR",
                "Đã xảy ra lỗi máy chủ. Vui lòng thử lại.",
            ),
        )

    def log_message(self, format: str, *args: Any) -> None:
        # Keep the adapter quiet; operational startup/shutdown is printed by the CLI.
        return


def create_server(
    campus: CampusData,
    *,
    config: RoutingConfig | None = None,
    port: int = DEFAULT_PORT,
) -> CampusNavHTTPServer:
    """Create a loopback-only adapter server. Use port 0 for an ephemeral port."""

    if not 0 <= int(port) <= 65535:
        raise ValueError("port must be between 0 and 65535")
    engine = NavigationEngine(
        campus,
        cost_model=DistanceCostModel(),
        instruction_limits=InstructionLimits.from_config(config),
    )
    server = CampusNavHTTPServer((DEFAULT_HOST, int(port)), NavigationAdapterHandler)
    server.campus = campus
    server.engine = engine
    return server


__all__ = [
    "ADAPTER_VERSION",
    "ALLOWED_ORIGIN",
    "COST_POLICY",
    "CampusNavHTTPServer",
    "DEFAULT_CONFIG_PATH",
    "DEFAULT_DATA_PATH",
    "DEFAULT_HOST",
    "DEFAULT_PORT",
    "MAX_BODY_BYTES",
    "NavigationAdapterHandler",
    "ROUTE_HTTP_STATUS",
    "create_server",
    "data_status",
    "error_payload",
]

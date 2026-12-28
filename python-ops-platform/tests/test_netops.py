"""Unit tests for NetOps Insight (stdlib unittest, no network required
except loopback servers started by the tests themselves)."""

from __future__ import annotations

import asyncio
import json
import sys
import tempfile
import threading
import unittest
from datetime import datetime, timedelta
from http.server import BaseHTTPRequestHandler, HTTPServer
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

from netops.analyzer import analyze, percentile, zscores
from netops.config import Config, Target, Thresholds, load_config
from netops.demo_data import generate_lines
from netops.inspector import inspect, registered_kinds
from netops.models import LogEntry
from netops.parser import iter_entries, parse_line
from netops.report import ascii_bar, render_html, render_markdown, svg_bar_chart


class ParserTest(unittest.TestCase):
    def test_parse_app_log(self) -> None:
        entry = parse_line("2026-12-28T09:00:01 INFO  api.gateway request handled "
                           "path=/api/devices status=200 latency_ms=42 ip=10.0.0.8")
        self.assertIsNotNone(entry)
        assert entry is not None
        self.assertEqual(entry.level, "INFO")
        self.assertEqual(entry.status, 200)
        self.assertEqual(entry.latency_ms, 42.0)
        self.assertEqual(entry.ip, "10.0.0.8")
        self.assertFalse(entry.is_error)

    def test_parse_access_log_error(self) -> None:
        entry = parse_line('10.0.0.9 - - [28/Dec/2026:09:01:02 +0800] '
                           '"GET /api/borrows HTTP/1.1" 503 128 1.250')
        assert entry is not None
        self.assertEqual(entry.level, "ERROR")
        self.assertTrue(entry.is_error)
        self.assertEqual(entry.latency_ms, 1250.0)
        self.assertEqual(entry.method, "GET")

    def test_level_aliases(self) -> None:
        entry = parse_line("2026-12-28 09:00:01 WARNING worker slow query")
        assert entry is not None
        self.assertEqual(entry.level, "WARN")

    def test_unparsable_and_blank(self) -> None:
        self.assertIsNone(parse_line("not a log line"))
        self.assertIsNone(parse_line("   "))

    def test_streaming_iter(self) -> None:
        results = list(iter_entries([
            "2026-12-28T09:00:01 INFO boot ok", "garbage",
            "2026-12-28T09:00:02 ERROR boom"]))
        self.assertEqual([r is None for r in results], [False, True, False])


def _entries(errors: int, total: int, start: datetime) -> list[LogEntry]:
    return [LogEntry(timestamp=start + timedelta(seconds=i * 5),
                     level="ERROR" if i < errors else "INFO",
                     message="x", status=500 if i < errors else 200,
                     latency_ms=100.0, ip="10.0.0.1", path="/api/x")
            for i in range(total)]


class AnalyzerTest(unittest.TestCase):
    def test_percentile(self) -> None:
        self.assertEqual(percentile(list(range(1, 101)), 95), 95)
        self.assertIsNone(percentile([], 95))

    def test_zscores(self) -> None:
        scores = zscores([1.0, 1.0, 1.0, 10.0])
        self.assertGreater(scores[-1], 1.5)
        self.assertEqual(zscores([2.0, 2.0]), [0.0, 0.0])

    def test_counts_and_error_rate(self) -> None:
        summary = analyze(iter(_entries(10, 100, datetime(2026, 12, 28, 9))),
                          Thresholds())
        self.assertEqual(summary.parsed, 100)
        self.assertEqual(summary.errors, 10)
        self.assertAlmostEqual(summary.error_rate, 0.10)
        self.assertEqual(summary.top_ips[0], ("10.0.0.1", 100))

    def test_sliding_window_critical_alert(self) -> None:
        burst = _entries(60, 100, datetime(2026, 12, 28, 9))
        summary = analyze(iter(burst), Thresholds())
        rules = {a.rule: a for a in summary.alerts}
        self.assertIn("sliding_window_error_rate", rules)
        self.assertEqual(rules["sliding_window_error_rate"].severity.value,
                         "critical")

    def test_healthy_log_no_alerts(self) -> None:
        summary = analyze(iter(_entries(0, 200, datetime(2026, 12, 28, 9))),
                          Thresholds())
        self.assertEqual(summary.alerts, [])

    def test_latency_alert(self) -> None:
        slow = _entries(0, 50, datetime(2026, 12, 28, 9))
        for entry in slow:
            entry.latency_ms = 2500.0
        summary = analyze(iter(slow), Thresholds())
        self.assertIn("latency_p95", {a.rule for a in summary.alerts})


class ConfigTest(unittest.TestCase):
    def test_defaults_valid(self) -> None:
        load_config(None).validate()

    def test_load_json(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / "config.json"
            path.write_text(json.dumps({
                "thresholds": {"window_minutes": 10},
                "targets": [{"name": "db", "kind": "tcp",
                             "address": "127.0.0.1", "port": 3306}],
            }), encoding="utf-8")
            config = load_config(path)
        self.assertEqual(config.thresholds.window_minutes, 10)
        self.assertEqual(config.targets[0].port, 3306)

    def test_invalid_thresholds_rejected(self) -> None:
        with self.assertRaises(ValueError):
            Thresholds(error_rate_warning=0.5,
                       error_rate_critical=0.1).validate()

    def test_tcp_target_requires_port(self) -> None:
        with self.assertRaises(ValueError):
            Target(name="x", kind="tcp", address="127.0.0.1").validate()

    def test_unknown_kind_rejected(self) -> None:
        with self.assertRaises(ValueError):
            Config(targets=[Target(name="x", kind="snmp",
                                   address="127.0.0.1")]).validate()


class _Handler(BaseHTTPRequestHandler):
    def do_GET(self) -> None:  # noqa: N802 - stdlib naming
        self.send_response(200)
        self.end_headers()
        self.wfile.write(b"ok")

    def log_message(self, *args: object) -> None:
        pass


class InspectorTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls) -> None:
        cls.server = HTTPServer(("127.0.0.1", 0), _Handler)
        cls.port = cls.server.server_address[1]
        cls.thread = threading.Thread(target=cls.server.serve_forever,
                                      daemon=True)
        cls.thread.start()

    @classmethod
    def tearDownClass(cls) -> None:
        cls.server.shutdown()

    def test_registry_has_builtin_checkers(self) -> None:
        self.assertEqual(registered_kinds(), ["dns", "http", "tcp"])

    def test_tcp_and_http_and_dns_ok(self) -> None:
        targets = [
            Target(name="web-tcp", kind="tcp", address="127.0.0.1",
                   port=self.port),
            Target(name="web-http", kind="http",
                   address=f"http://127.0.0.1:{self.port}/health"),
            Target(name="dns", kind="dns", address="localhost"),
        ]
        results = asyncio.run(inspect(targets))
        self.assertTrue(all(r.ok for r in results), results)

    def test_closed_port_fails_gracefully(self) -> None:
        targets = [Target(name="down", kind="tcp", address="127.0.0.1",
                          port=1, timeout_seconds=1.0)]
        (result,) = asyncio.run(inspect(targets))
        self.assertFalse(result.ok)


class ReportAndDemoTest(unittest.TestCase):
    def test_demo_deterministic_and_alerts(self) -> None:
        self.assertEqual(generate_lines(7), generate_lines(7))
        entries = list(iter_entries(generate_lines()))
        summary = analyze(iter(entries), Thresholds())
        self.assertGreater(summary.parsed, 3000)
        self.assertTrue(summary.alerts)  # injected incident must be caught

    def test_markdown_and_html_render(self) -> None:
        summary = analyze(iter(_entries(5, 50, datetime(2026, 12, 28, 9))),
                          Thresholds())
        md = render_markdown(summary)
        self.assertIn("NetOps Insight", md)
        self.assertIn("Top 来源 IP", md)
        page = render_html(summary)
        self.assertIn("<svg", page)
        self.assertIn("错误率", page)

    def test_ascii_and_svg_helpers(self) -> None:
        self.assertEqual(len(ascii_bar(5, 10)), 24)
        self.assertIn("<rect", svg_bar_chart({"INFO": 3}, "t"))
        self.assertIn("无数据", svg_bar_chart({}, "t"))


if __name__ == "__main__":
    unittest.main()

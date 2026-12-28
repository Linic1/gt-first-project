"""Deterministic demo-data generator.

Produces a realistic day of mixed application + access logs with an
injected incident window (error burst + latency spike), so the full
parse -> analyze -> alert -> report pipeline can be demonstrated
with one command and no external data. A fixed seed keeps output
reproducible for tests and screenshots.
"""

from __future__ import annotations

import random
from datetime import datetime, timedelta
from pathlib import Path

_PATHS = ["/api/devices", "/api/borrows", "/api/labs", "/api/users",
          "/api/consumables", "/api/stats", "/health"]
_IPS = [f"10.0.{i // 16}.{i % 16 + 2}" for i in range(24)]


def generate_lines(seed: int = 42, hours: int = 8) -> list[str]:
    """Generate one synthetic day of logs (incident at hour 5)."""
    rng = random.Random(seed)
    start = datetime(2026, 12, 28, 0, 0, 0)
    lines: list[str] = []
    for minute in range(hours * 60):
        now = start + timedelta(minutes=minute)
        incident = 5 * 60 <= minute < 5 * 60 + 12  # 12-minute outage window
        for _ in range(rng.randint(6, 14)):
            ts = now + timedelta(seconds=rng.randint(0, 59))
            path = rng.choice(_PATHS)
            ip = rng.choice(_IPS)
            if incident and rng.random() < 0.55:
                status = rng.choice([500, 502, 503])
                latency = rng.randint(900, 3200)
                level = "ERROR"
            elif rng.random() < 0.02:
                status, latency, level = 404, rng.randint(5, 60), "WARN"
            else:
                status = rng.choice([200, 200, 200, 201, 204])
                latency, level = rng.randint(8, 240), "INFO"
            if rng.random() < 0.5:
                lines.append(
                    f"{ts:%Y-%m-%dT%H:%M:%S} {level:<5} api.gateway "
                    f"request handled path={path} status={status} "
                    f"latency_ms={latency} ip={ip}")
            else:
                lines.append(
                    f'{ip} - - [{ts:%d/%b/%Y:%H:%M:%S} +0800] '
                    f'"GET {path} HTTP/1.1" {status} {rng.randint(128, 8192)} '
                    f"{latency / 1000:.3f}")
    lines.sort()
    return lines


def write_demo_log(path: str | Path, seed: int = 42) -> Path:
    """Write generated demo logs to ``path`` and return it."""
    target = Path(path)
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text("\n".join(generate_lines(seed)) + "\n", encoding="utf-8")
    return target

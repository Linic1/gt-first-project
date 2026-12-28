"""Streaming log parser.

Supports two formats out of the box and normalizes both into
:class:`~netops.models.LogEntry`:

1. Application logs::

       2026-12-28T09:00:01 INFO  api.gateway request handled path=/api/devices status=200 latency_ms=42 ip=10.0.0.8

2. HTTP access logs (Nginx/Apache combined-ish)::

       10.0.0.8 - - [28/Dec/2026:09:00:01 +0800] "GET /api/devices HTTP/1.1" 200 512 0.042

Parsing is *streaming*: :func:`iter_entries` yields one entry at a
time, so multi-gigabyte files never need to fit in memory.
"""

from __future__ import annotations

import logging
import re
from collections.abc import Iterable, Iterator
from datetime import datetime
from pathlib import Path

from .models import LogEntry

logger = logging.getLogger(__name__)

_LEVEL_ALIASES = {"WARNING": "WARN", "ERR": "ERROR", "FATAL": "CRITICAL"}

_APP_RE = re.compile(
    r"^(?P<ts>\d{4}-\d{2}-\d{2}[T ]\d{2}:\d{2}:\d{2}(?:\.\d+)?)\s+"
    r"(?P<level>DEBUG|INFO|WARN|WARNING|ERROR|ERR|CRITICAL|FATAL)\s+"
    r"(?P<msg>.*)$"
)
_ACCESS_RE = re.compile(
    r'^(?P<ip>\d{1,3}(?:\.\d{1,3}){3})\s+\S+\s+\S+\s+'
    r"\[(?P<ts>[^\]]+)\]\s+"
    r'"(?P<method>[A-Z]+)\s+(?P<path>\S+)(?:\s+HTTP/[\d.]+)?"\s+'
    r"(?P<status>\d{3})\s+(?P<size>\d+|-)"
    r"(?:\s+(?P<seconds>\d+(?:\.\d+)?))?"
)
_KV_RE = re.compile(r"(\w+)=([^\s]+)")


def _parse_ts(value: str) -> datetime | None:
    for fmt in ("%Y-%m-%dT%H:%M:%S.%f", "%Y-%m-%dT%H:%M:%S",
                "%Y-%m-%d %H:%M:%S.%f", "%Y-%m-%d %H:%M:%S",
                "%d/%b/%Y:%H:%M:%S %z"):
        try:
            parsed = datetime.strptime(value, fmt)
            return parsed.replace(tzinfo=None)
        except ValueError:
            continue
    return None


def _level_for_status(status: int) -> str:
    if status >= 500:
        return "ERROR"
    if status >= 400:
        return "WARN"
    return "INFO"


def parse_line(line: str) -> LogEntry | None:
    """Parse one log line; return ``None`` when it matches no format."""
    line = line.rstrip("\n")
    if not line.strip():
        return None

    match = _ACCESS_RE.match(line)
    if match:
        status = int(match["status"])
        seconds = match["seconds"]
        return LogEntry(
            timestamp=_parse_ts(match["ts"]),
            level=_level_for_status(status),
            message=f'{match["method"]} {match["path"]} -> {status}',
            source="access",
            ip=match["ip"],
            method=match["method"],
            path=match["path"],
            status=status,
            latency_ms=float(seconds) * 1000 if seconds else None,
            raw=line,
        )

    match = _APP_RE.match(line)
    if match:
        kv = dict(_KV_RE.findall(match["msg"]))
        status = int(kv["status"]) if kv.get("status", "").isdigit() else None
        latency = None
        if "latency_ms" in kv:
            try:
                latency = float(kv["latency_ms"])
            except ValueError:
                latency = None
        return LogEntry(
            timestamp=_parse_ts(match["ts"]),
            level=_LEVEL_ALIASES.get(match["level"], match["level"]),
            message=match["msg"],
            source="app",
            ip=kv.get("ip"),
            path=kv.get("path"),
            status=status,
            latency_ms=latency,
            raw=line,
        )

    logger.debug("unparsed line: %.120s", line)
    return None


def iter_entries(lines: Iterable[str]) -> Iterator[LogEntry | None]:
    """Yield parsed entries (or ``None`` for unparsable lines), streaming."""
    for line in lines:
        yield parse_line(line)


def iter_file(path: str | Path) -> Iterator[LogEntry | None]:
    """Stream-parse a log file without loading it into memory."""
    with Path(path).open("r", encoding="utf-8", errors="replace") as handle:
        yield from iter_entries(handle)

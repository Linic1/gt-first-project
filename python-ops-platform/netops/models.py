"""Core data models for NetOps Insight.

All models are immutable-by-convention dataclasses with full type
annotations, so every pipeline stage (parse -> analyze -> report)
speaks the same typed language.
"""

from __future__ import annotations

from dataclasses import dataclass, field
from datetime import datetime
from enum import Enum


class Severity(str, Enum):
    """Alert severity levels, ordered from informational to critical."""

    INFO = "info"
    WARNING = "warning"
    CRITICAL = "critical"


@dataclass(slots=True)
class LogEntry:
    """One normalized log record, regardless of the source format."""

    timestamp: datetime | None
    level: str  # DEBUG / INFO / WARN / ERROR / CRITICAL
    message: str
    source: str = "app"  # "app" (application log) or "access" (HTTP access log)
    ip: str | None = None
    method: str | None = None
    path: str | None = None
    status: int | None = None
    latency_ms: float | None = None
    raw: str = ""

    @property
    def is_error(self) -> bool:
        """True for ERROR/CRITICAL levels or HTTP 5xx responses."""
        if self.level in {"ERROR", "CRITICAL"}:
            return True
        return self.status is not None and self.status >= 500


@dataclass(slots=True)
class Alert:
    """An anomaly finding produced by the analyzer."""

    rule: str
    severity: Severity
    title: str
    detail: str
    window_start: datetime | None = None
    window_end: datetime | None = None
    metric: float | None = None


@dataclass(slots=True)
class CheckResult:
    """Outcome of one inspection probe (HTTP / TCP / DNS)."""

    target: str
    kind: str  # "http" | "tcp" | "dns"
    ok: bool
    latency_ms: float
    detail: str


@dataclass(slots=True)
class AnalysisSummary:
    """Aggregated statistics over a parsed log stream."""

    total: int = 0
    parsed: int = 0
    unparsed: int = 0
    errors: int = 0
    level_counts: dict[str, int] = field(default_factory=dict)
    status_counts: dict[int, int] = field(default_factory=dict)
    top_ips: list[tuple[str, int]] = field(default_factory=list)
    top_paths: list[tuple[str, int]] = field(default_factory=list)
    hourly_errors: dict[str, int] = field(default_factory=dict)
    latency_p50_ms: float | None = None
    latency_p95_ms: float | None = None
    latency_max_ms: float | None = None
    first_seen: datetime | None = None
    last_seen: datetime | None = None
    alerts: list[Alert] = field(default_factory=list)

    @property
    def error_rate(self) -> float:
        """Fraction of parsed entries classified as errors (0.0-1.0)."""
        return self.errors / self.parsed if self.parsed else 0.0

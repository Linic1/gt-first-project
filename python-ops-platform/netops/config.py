"""Typed configuration management.

Configuration is a validated dataclass loaded from JSON (a YAML
subset is intentionally *not* re-implemented -- JSON keeps the
zero-dependency promise while staying diff-friendly in Git).
"""

from __future__ import annotations

import json
from dataclasses import dataclass, field
from pathlib import Path


@dataclass(slots=True)
class Thresholds:
    """Alert thresholds used by the analyzer."""

    error_rate_warning: float = 0.05   # 5% errors in a window -> warning
    error_rate_critical: float = 0.20  # 20% -> critical
    window_minutes: int = 5            # sliding-window width
    zscore_limit: float = 2.5          # hourly error-volume outlier limit
    latency_p95_warning_ms: float = 1000.0

    def validate(self) -> None:
        if not 0 <= self.error_rate_warning < self.error_rate_critical <= 1:
            raise ValueError("require 0 <= error_rate_warning < error_rate_critical <= 1")
        if self.window_minutes <= 0:
            raise ValueError("window_minutes must be positive")
        if self.zscore_limit <= 0:
            raise ValueError("zscore_limit must be positive")


@dataclass(slots=True)
class Target:
    """One inspection target. ``kind`` selects the checker plugin."""

    name: str
    kind: str  # "http" | "tcp" | "dns"
    address: str
    port: int | None = None
    timeout_seconds: float = 3.0
    expect_status: int = 200

    def validate(self) -> None:
        if self.kind not in {"http", "tcp", "dns"}:
            raise ValueError(f"unknown target kind: {self.kind!r}")
        if self.kind == "tcp" and not self.port:
            raise ValueError(f"tcp target {self.name!r} requires a port")
        if self.timeout_seconds <= 0:
            raise ValueError("timeout_seconds must be positive")


@dataclass(slots=True)
class Config:
    """Root configuration object."""

    thresholds: Thresholds = field(default_factory=Thresholds)
    targets: list[Target] = field(default_factory=list)
    top_n: int = 10

    def validate(self) -> None:
        self.thresholds.validate()
        for target in self.targets:
            target.validate()
        if self.top_n <= 0:
            raise ValueError("top_n must be positive")


def load_config(path: str | Path | None) -> Config:
    """Load and validate configuration; defaults when ``path`` is None."""
    if path is None:
        config = Config()
        config.validate()
        return config
    data = json.loads(Path(path).read_text(encoding="utf-8"))
    config = Config(
        thresholds=Thresholds(**data.get("thresholds", {})),
        targets=[Target(**item) for item in data.get("targets", [])],
        top_n=int(data.get("top_n", 10)),
    )
    config.validate()
    return config

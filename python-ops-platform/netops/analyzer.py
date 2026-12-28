"""Statistical analysis and anomaly detection over log entries.

Three complementary detectors run over the same single pass:

* **Sliding-window error rate** -- catches short error bursts that a
  daily average would hide.
* **Hourly-volume Z-score** -- flags hours whose error count is a
  statistical outlier versus the rest of the day.
* **Latency percentile (p95)** -- surfaces slow-tail regressions.
"""

from __future__ import annotations

import logging
import math
import statistics
from collections import Counter, deque
from collections.abc import Iterable
from datetime import timedelta

from .config import Thresholds
from .models import Alert, AnalysisSummary, LogEntry, Severity

logger = logging.getLogger(__name__)


def percentile(values: list[float], pct: float) -> float | None:
    """Nearest-rank percentile; ``None`` for empty input."""
    if not values:
        return None
    ordered = sorted(values)
    rank = max(1, math.ceil(pct / 100 * len(ordered)))
    return ordered[rank - 1]


def zscores(values: list[float]) -> list[float]:
    """Population Z-scores; all zeros when variance is zero."""
    if len(values) < 2:
        return [0.0] * len(values)
    mean = statistics.fmean(values)
    stdev = statistics.pstdev(values)
    if stdev == 0:
        return [0.0] * len(values)
    return [(value - mean) / stdev for value in values]


def _window_alerts(entries: list[LogEntry], thresholds: Thresholds) -> list[Alert]:
    """Sliding-window error-rate detector (two-pointer, O(n))."""
    timed = sorted((e for e in entries if e.timestamp), key=lambda e: e.timestamp)
    if not timed:
        return []
    width = timedelta(minutes=thresholds.window_minutes)
    window: deque[LogEntry] = deque()
    errors = 0
    worst: tuple[float, LogEntry, LogEntry, int] | None = None
    for entry in timed:
        window.append(entry)
        errors += int(entry.is_error)
        while window and entry.timestamp - window[0].timestamp > width:  # type: ignore[operator]
            errors -= int(window.popleft().is_error)
        if len(window) >= 20:  # ignore statistically meaningless windows
            rate = errors / len(window)
            if worst is None or rate > worst[0]:
                worst = (rate, window[0], entry, len(window))
    if worst is None:
        return []
    rate, start, end, size = worst
    if rate >= thresholds.error_rate_critical:
        severity = Severity.CRITICAL
    elif rate >= thresholds.error_rate_warning:
        severity = Severity.WARNING
    else:
        return []
    return [Alert(
        rule="sliding_window_error_rate",
        severity=severity,
        title=f"错误率突增：{thresholds.window_minutes} 分钟窗口达 {rate:.1%}",
        detail=f"窗口内 {size} 条日志，错误率 {rate:.1%}，"
               f"超过{'严重' if severity is Severity.CRITICAL else '警告'}阈值。",
        window_start=start.timestamp,
        window_end=end.timestamp,
        metric=rate,
    )]


def _hourly_alerts(summary: AnalysisSummary, thresholds: Thresholds) -> list[Alert]:
    hours = sorted(summary.hourly_errors)
    if len(hours) < 4:
        return []
    counts = [float(summary.hourly_errors[h]) for h in hours]
    alerts = []
    for hour, count, score in zip(hours, counts, zscores(counts), strict=True):
        if score >= thresholds.zscore_limit and count > 0:
            alerts.append(Alert(
                rule="hourly_error_zscore",
                severity=Severity.WARNING,
                title=f"{hour} 时段错误量异常（Z-score {score:.2f}）",
                detail=f"该小时 {int(count)} 条错误，显著高于全天均值，建议回溯该时段变更与流量。",
                metric=score,
            ))
    return alerts


def analyze(entries: Iterable[LogEntry | None], thresholds: Thresholds,
            top_n: int = 10) -> AnalysisSummary:
    """Consume a (possibly streaming) entry iterator into a summary."""
    summary = AnalysisSummary()
    levels: Counter[str] = Counter()
    statuses: Counter[int] = Counter()
    ips: Counter[str] = Counter()
    paths: Counter[str] = Counter()
    latencies: list[float] = []
    kept: list[LogEntry] = []

    for entry in entries:
        summary.total += 1
        if entry is None:
            summary.unparsed += 1
            continue
        summary.parsed += 1
        kept.append(entry)
        levels[entry.level] += 1
        summary.errors += int(entry.is_error)
        if entry.status is not None:
            statuses[entry.status] += 1
        if entry.ip:
            ips[entry.ip] += 1
        if entry.path:
            paths[entry.path.split("?")[0]] += 1
        if entry.latency_ms is not None:
            latencies.append(entry.latency_ms)
        if entry.timestamp:
            if summary.first_seen is None or entry.timestamp < summary.first_seen:
                summary.first_seen = entry.timestamp
            if summary.last_seen is None or entry.timestamp > summary.last_seen:
                summary.last_seen = entry.timestamp
            if entry.is_error:
                key = entry.timestamp.strftime("%Y-%m-%d %H:00")
                summary.hourly_errors[key] = summary.hourly_errors.get(key, 0) + 1

    # Zero-fill silent hours so the Z-score detector sees the full day,
    # not only the hours that happened to contain errors.
    if summary.first_seen and summary.last_seen:
        cursor = summary.first_seen.replace(minute=0, second=0, microsecond=0)
        end = summary.last_seen.replace(minute=0, second=0, microsecond=0)
        while cursor <= end:
            summary.hourly_errors.setdefault(cursor.strftime("%Y-%m-%d %H:00"), 0)
            cursor += timedelta(hours=1)
        summary.hourly_errors = dict(sorted(summary.hourly_errors.items()))

    summary.level_counts = dict(levels.most_common())
    summary.status_counts = dict(sorted(statuses.items()))
    summary.top_ips = ips.most_common(top_n)
    summary.top_paths = paths.most_common(top_n)
    summary.latency_p50_ms = percentile(latencies, 50)
    summary.latency_p95_ms = percentile(latencies, 95)
    summary.latency_max_ms = max(latencies) if latencies else None

    summary.alerts.extend(_window_alerts(kept, thresholds))
    summary.alerts.extend(_hourly_alerts(summary, thresholds))
    if (summary.latency_p95_ms is not None
            and summary.latency_p95_ms > thresholds.latency_p95_warning_ms):
        summary.alerts.append(Alert(
            rule="latency_p95",
            severity=Severity.WARNING,
            title=f"延迟 p95 达 {summary.latency_p95_ms:.0f} ms",
            detail=f"超过阈值 {thresholds.latency_p95_warning_ms:.0f} ms，"
                   "建议排查慢接口与下游依赖。",
            metric=summary.latency_p95_ms,
        ))
    logger.info("analyzed %d lines, %d parsed, %d alerts",
                summary.total, summary.parsed, len(summary.alerts))
    return summary

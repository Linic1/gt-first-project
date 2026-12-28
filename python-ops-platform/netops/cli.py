"""Command-line interface: ``analyze`` / ``inspect`` / ``report`` / ``demo``.

Examples::

    python -m netops demo
    python -m netops analyze /var/log/app.log --config examples/config.json
    python -m netops inspect --config examples/config.json
    python -m netops report app.log --html report.html --md report.md
"""

from __future__ import annotations

import argparse
import asyncio
import logging
import sys
from pathlib import Path

from . import __version__
from .analyzer import analyze
from .config import load_config
from .demo_data import write_demo_log
from .inspector import inspect
from .models import AnalysisSummary, CheckResult
from .parser import iter_file
from .report import render_html, render_markdown


def _print_summary(summary: AnalysisSummary) -> None:
    print(f"解析 {summary.parsed}/{summary.total} 行 | 错误 {summary.errors} "
          f"({summary.error_rate:.2%}) | p95 "
          f"{summary.latency_p95_ms:.0f} ms" if summary.latency_p95_ms
          else f"解析 {summary.parsed}/{summary.total} 行 | 错误 {summary.errors}")
    for alert in summary.alerts:
        print(f"  [{alert.severity.value.upper()}] {alert.title}")
    if not summary.alerts:
        print("  ✅ 未触发告警")


def _print_checks(checks: list[CheckResult]) -> None:
    for check in checks:
        mark = "✅" if check.ok else "❌"
        print(f"{mark} [{check.kind}] {check.target} "
              f"{check.latency_ms:.0f} ms — {check.detail}")
    healthy = sum(c.ok for c in checks)
    print(f"巡检完成：{healthy}/{len(checks)} 正常")


def _run_analyze(args: argparse.Namespace) -> int:
    config = load_config(args.config)
    summary = analyze(iter_file(args.logfile), config.thresholds, config.top_n)
    _print_summary(summary)
    return 1 if any(a.severity.value == "critical" for a in summary.alerts) else 0


def _run_inspect(args: argparse.Namespace) -> int:
    config = load_config(args.config)
    if not config.targets:
        print("配置中没有巡检目标，请参考 examples/config.json", file=sys.stderr)
        return 2
    checks = asyncio.run(inspect(config.targets, concurrency=args.concurrency))
    _print_checks(checks)
    return 0 if all(c.ok for c in checks) else 1


def _run_report(args: argparse.Namespace) -> int:
    config = load_config(args.config)
    summary = analyze(iter_file(args.logfile), config.thresholds, config.top_n)
    checks = (asyncio.run(inspect(config.targets))
              if args.with_inspect and config.targets else None)
    if args.md:
        Path(args.md).write_text(render_markdown(summary, checks), encoding="utf-8")
        print(f"Markdown 报告已写入 {args.md}")
    if args.html:
        Path(args.html).write_text(render_html(summary, checks), encoding="utf-8")
        print(f"HTML 报告已写入 {args.html}")
    _print_summary(summary)
    return 0


def _run_demo(args: argparse.Namespace) -> int:
    out = Path(args.output_dir)
    log_path = write_demo_log(out / "demo.log")
    config = load_config(None)
    summary = analyze(iter_file(log_path), config.thresholds, config.top_n)
    (out / "report.md").write_text(render_markdown(summary), encoding="utf-8")
    (out / "report.html").write_text(render_html(summary), encoding="utf-8")
    print(f"演示日志：{log_path}（含注入的故障窗口）")
    _print_summary(summary)
    print(f"报告已生成：{out / 'report.md'} / {out / 'report.html'}")
    return 0


def build_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(
        prog="netops", description="NetOps Insight — 智能运维日志分析与巡检平台")
    parser.add_argument("--version", action="version",
                        version=f"netops {__version__}")
    parser.add_argument("-v", "--verbose", action="store_true", help="调试日志")
    sub = parser.add_subparsers(dest="command", required=True)

    p = sub.add_parser("analyze", help="分析日志文件并输出告警")
    p.add_argument("logfile")
    p.add_argument("--config")
    p.set_defaults(func=_run_analyze)

    p = sub.add_parser("inspect", help="并发巡检配置中的目标")
    p.add_argument("--config", required=True)
    p.add_argument("--concurrency", type=int, default=20)
    p.set_defaults(func=_run_inspect)

    p = sub.add_parser("report", help="生成 Markdown / HTML 报告")
    p.add_argument("logfile")
    p.add_argument("--config")
    p.add_argument("--md", default="report.md")
    p.add_argument("--html", default="report.html")
    p.add_argument("--with-inspect", action="store_true", help="报告中附带巡检结果")
    p.set_defaults(func=_run_report)

    p = sub.add_parser("demo", help="一键生成演示数据并跑通全流程")
    p.add_argument("--output-dir", default="output")
    p.set_defaults(func=_run_demo)
    return parser


def main(argv: list[str] | None = None) -> int:
    args = build_parser().parse_args(argv)
    logging.basicConfig(level=logging.DEBUG if args.verbose else logging.WARNING,
                        format="%(levelname)s %(name)s: %(message)s")
    return int(args.func(args))


if __name__ == "__main__":
    raise SystemExit(main())

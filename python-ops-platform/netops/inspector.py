"""Asyncio inspection engine with a plugin-style checker registry.

Each checker is an async callable registered under a ``kind`` name;
adding a new probe type (e.g. TLS certificate expiry) is one
decorated function -- the engine, concurrency control and reporting
need no changes.

All probes run concurrently with a bounded semaphore, so inspecting
100 targets costs roughly the slowest single timeout, not the sum.
"""

from __future__ import annotations

import asyncio
import logging
import socket
import time
import urllib.error
import urllib.request
from collections.abc import Awaitable, Callable

from .config import Target
from .models import CheckResult

logger = logging.getLogger(__name__)

Checker = Callable[[Target], Awaitable[CheckResult]]
_REGISTRY: dict[str, Checker] = {}


def checker(kind: str) -> Callable[[Checker], Checker]:
    """Register an async checker function under ``kind``."""
    def decorator(func: Checker) -> Checker:
        _REGISTRY[kind] = func
        return func
    return decorator


def registered_kinds() -> list[str]:
    """Names of all currently registered checker plugins."""
    return sorted(_REGISTRY)


def _elapsed_ms(start: float) -> float:
    return (time.perf_counter() - start) * 1000


@checker("tcp")
async def check_tcp(target: Target) -> CheckResult:
    """TCP connect probe: is the port accepting connections?"""
    start = time.perf_counter()
    try:
        _, writer = await asyncio.wait_for(
            asyncio.open_connection(target.address, target.port),
            timeout=target.timeout_seconds,
        )
        writer.close()
        await writer.wait_closed()
        return CheckResult(target.name, "tcp", True, _elapsed_ms(start),
                           f"{target.address}:{target.port} 可连接")
    except (OSError, TimeoutError) as exc:
        return CheckResult(target.name, "tcp", False, _elapsed_ms(start),
                           f"{target.address}:{target.port} 不可达：{exc}")


@checker("dns")
async def check_dns(target: Target) -> CheckResult:
    """DNS resolution probe (blocking resolver offloaded to a thread)."""
    start = time.perf_counter()
    try:
        infos = await asyncio.wait_for(
            asyncio.to_thread(socket.getaddrinfo, target.address, None),
            timeout=target.timeout_seconds,
        )
        addresses = sorted({info[4][0] for info in infos})
        return CheckResult(target.name, "dns", bool(addresses), _elapsed_ms(start),
                           f"{target.address} -> {', '.join(addresses[:4])}")
    except (OSError, TimeoutError) as exc:
        return CheckResult(target.name, "dns", False, _elapsed_ms(start),
                           f"{target.address} 解析失败：{exc}")


def _http_probe(target: Target) -> tuple[int, str]:
    request = urllib.request.Request(
        target.address, headers={"User-Agent": "NetOpsInsight/1.0"})
    try:
        with urllib.request.urlopen(request, timeout=target.timeout_seconds) as resp:
            return resp.status, resp.reason or ""
    except urllib.error.HTTPError as exc:  # non-2xx still proves liveness
        return exc.code, exc.reason or ""


@checker("http")
async def check_http(target: Target) -> CheckResult:
    """HTTP health probe with expected-status assertion."""
    start = time.perf_counter()
    try:
        status, reason = await asyncio.wait_for(
            asyncio.to_thread(_http_probe, target),
            timeout=target.timeout_seconds + 1,
        )
        ok = status == target.expect_status
        return CheckResult(target.name, "http", ok, _elapsed_ms(start),
                           f"{target.address} 返回 {status} {reason}".strip())
    except (OSError, TimeoutError, ValueError) as exc:
        return CheckResult(target.name, "http", False, _elapsed_ms(start),
                           f"{target.address} 请求失败：{exc}")


async def inspect(targets: list[Target], concurrency: int = 20) -> list[CheckResult]:
    """Run all targets concurrently, preserving input order."""
    semaphore = asyncio.Semaphore(concurrency)

    async def run(target: Target) -> CheckResult:
        async with semaphore:
            func = _REGISTRY.get(target.kind)
            if func is None:
                return CheckResult(target.name, target.kind, False, 0.0,
                                   f"未注册的检查器类型：{target.kind}")
            result = await func(target)
            logger.info("[%s] %s %.0fms %s", target.kind, target.name,
                        result.latency_ms, "OK" if result.ok else "FAIL")
            return result

    return list(await asyncio.gather(*(run(t) for t in targets)))

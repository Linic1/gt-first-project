<div align="center">

# NetOps Insight

**智能运维日志分析与巡检平台 · Zero-Dependency Python**

日志解析 · 异常检测 · 并发巡检 · 报告生成

[![Python](https://img.shields.io/badge/Python-3.11%2B-3776AB?logo=python&logoColor=white)](https://www.python.org/)
[![Dependencies](https://img.shields.io/badge/dependencies-zero-brightgreen)](#设计亮点)
[![Tests](https://img.shields.io/badge/tests-22%20passed-success)](#测试)
[![Asyncio](https://img.shields.io/badge/asyncio-concurrent-4f7cff)](#架构)
[![Docker](https://img.shields.io/badge/Docker-ready-2496ED?logo=docker&logoColor=white)](Dockerfile)
[![License](https://img.shields.io/badge/license-MIT-blue)](#作者)

面向实施 / 运维 / 网络场景：把「翻日志找故障、逐个 ping 服务」变成一条命令。

</div>

---

## 一键演示（30 秒）

无需安装任何依赖，Python 3.11+ 即可：

```bash
cd python-ops-platform
python -m netops demo
```

实跑输出（演示数据内置一段注入的故障窗口，平台自动检出）：

```text
演示日志：output/demo.log（含注入的故障窗口）
解析 4765/4765 行 | 错误 68 (1.43%) | p95 232 ms
  [CRITICAL] 错误率突增：5 分钟窗口达 64.6%
  [WARNING] 2026-12-28 05:00 时段错误量异常（Z-score 2.65）
报告已生成：output/report.md / output/report.html
```

打开 `output/report.html` 即可看到带 SVG 图表的完整报告（自包含单文件，可直接发工单/邮件）。

## 功能一览

| 模块 | 能力 |
| --- | --- |
| 日志解析 `parser` | 双格式自动识别：应用日志（`时间 级别 消息 k=v`）+ Nginx/Apache 访问日志；正则提取级别 / IP / 方法 / 路径 / 状态码 / 延迟；**流式解析**，大文件不占内存 |
| 异常检测 `analyzer` | 三重检测：**滑动窗口错误率**（双指针 O(n)，抓短时故障爆发）、**小时级 Z-score**（统计离群）、**延迟 p95**（长尾回归）；Top IP / 路径、状态码与级别分布 |
| 并发巡检 `inspector` | asyncio 并发探活：HTTP 健康检查（期望状态码断言）、TCP 端口、DNS 解析；信号量限流、超时控制；**插件式检查器注册表**，新增探针类型只需一个装饰器 |
| 报告生成 `report` | Markdown + HTML 双格式；ASCII 条形图与**内嵌 SVG 图表**（零 JS、零外链）；告警分级 🚨/⚠️/ℹ️ |
| 配置管理 `config` | dataclass 强类型配置 + JSON 加载 + 启动即校验（阈值关系、目标合法性），配错直接报错不带病运行 |
| 演示数据 `demo_data` | 固定种子可复现的合成日志，注入 12 分钟故障窗口，验证检测链路真实有效 |

## 架构

```mermaid
flowchart LR
    subgraph 输入
        A[应用日志] --> P
        B[访问日志] --> P
        C[demo 合成日志] --> P
    end
    P[parser<br/>流式解析 · 双格式归一化] --> M[(LogEntry<br/>类型化模型)]
    M --> AN[analyzer<br/>滑动窗口 / Z-score / p95]
    AN --> AL[Alert 告警分级]
    CFG[config<br/>dataclass + 校验] --> AN
    CFG --> INS[inspector<br/>asyncio 并发巡检]
    INS --> CR[CheckResult]
    AL --> R[report<br/>Markdown / HTML / SVG]
    CR --> R
    CLI[CLI<br/>analyze · inspect · report · demo] -.-> P
    CLI -.-> INS
    CLI -.-> R
```

## CLI 用法

```bash
# 分析真实日志（严重告警时退出码为 1，可直接接 CI / 定时任务）
python -m netops analyze /var/log/app.log --config examples/config.json

# 并发巡检：HTTP / TCP / DNS 目标（任一异常退出码为 1）
python -m netops inspect --config examples/config.json

# 生成报告，并把巡检结果一并写入
python -m netops report app.log --config examples/config.json --with-inspect

# Docker 运行
docker build -t netops-insight . && docker run --rm netops-insight
```

配置文件见 [`examples/config.json`](examples/config.json)：告警阈值（错误率警告/严重线、窗口分钟数、Z-score 上限、p95 阈值）+ 巡检目标列表。示例日志见 [`examples/sample.log`](examples/sample.log)。

## 设计亮点

- **零第三方依赖**：纯标准库实现，拷到任何一台装了 Python 的服务器就能跑——运维现场最需要的就是这个。
- **流式单遍处理**：解析器是生成器，分析器单遍聚合；滑动窗口用双指针 + deque，整体 O(n)。
- **统计方法而非拍脑袋阈值**：全天错误率 1.43% 看着健康，但 5 分钟窗口 64.6% 才是事故——窗口检测 + Z-score 专门抓这种「被平均掩盖的故障」。
- **插件式巡检**：`@checker("tls")` 注册新探针，引擎/并发/报告零改动。
- **工程规范**：全量类型注解、dataclass 模型、docstring、logging 分级日志、退出码语义（接 CI）、`pyproject.toml` 打包、非 root Docker 镜像。

## 项目结构

```text
python-ops-platform/
├── netops/
│   ├── models.py      # 类型化数据模型（LogEntry / Alert / CheckResult）
│   ├── parser.py      # 流式双格式日志解析
│   ├── analyzer.py    # 滑动窗口 / Z-score / p95 异常检测
│   ├── inspector.py   # asyncio 并发巡检 + 检查器注册表
│   ├── report.py      # Markdown / HTML / SVG 报告
│   ├── config.py      # dataclass 配置与校验
│   ├── demo_data.py   # 可复现演示数据生成器
│   └── cli.py         # argparse 子命令入口
├── tests/test_netops.py   # 22 个单元测试
├── examples/              # 示例配置与日志
├── pyproject.toml
└── Dockerfile
```

## 测试

```bash
python -m unittest discover -s tests -v
# Ran 22 tests in 0.8s — OK
```

覆盖：双格式解析与级别归一化、流式迭代、百分位与 Z-score、窗口告警分级、健康日志零误报、配置校验拒绝非法值、TCP/HTTP/DNS 真实回环探活、故障端口优雅失败、演示数据确定性与故障检出、报告渲染。

## 作者

**农林** · 2027 届应届本科 · 云南工商学院 计算机科学与技术

技能方向：Python、Java / Spring Boot / Vue、Linux 运维与部署、路由交换与计算机网络、数据库。
求职方向：软件实施 / 运维 / 网络工程师 / Java 开发（实习）。

GitHub：[@Linic1](https://github.com/Linic1) · 同仓库另有 [实验室设备管理系统（SpringBoot + Vue）](../README.md)

"""
niuma.tech 并发压测脚本
用法: python loadtest.py [并发数] [持续秒数]
示例: python loadtest.py 50 30
"""

import json
import statistics
import sys
import threading
import time
from concurrent.futures import ThreadPoolExecutor, as_completed
from dataclasses import dataclass, field
from urllib.request import Request, urlopen
from urllib.error import HTTPError, URLError

BASE_URL = "https://niuma.tech"
AUTH_TOKEN = "db9a31cc8e9e467cbbcb347ca53e5e95"

# ── 接口定义 ──────────────────────────────────────────────────

# (method, path, need_auth, description)
ENDPOINTS = [
    # === 公开接口 (无需登录) ===
    ("GET",  "/api/health",                                  False, "健康检查"),
    ("GET",  "/api/public/content/serviceAgreement",         False, "服务协议"),
    ("GET",  "/api/public/content/privacyPolicy",            False, "隐私政策"),
    ("GET",  "/api/public/content/userNotice",               False, "用户须知"),
    ("GET",  "/api/public/content/config/chat",              False, "聊天配置"),
    ("GET",  "/api/public/content/config/content",           False, "内容配置"),
    ("GET",  "/api/public/content/config/sticker",           False, "贴纸配置"),
    ("GET",  "/api/public/content/customer-service",         False, "客服信息"),
    ("GET",  "/api/public/content/home-cards",               False, "首页卡片"),
    ("GET",  "/api/public/captcha",                          False, "验证码"),
    ("GET",  "/api/public/stickers/packs",                   False, "公开贴纸包"),
    ("GET",  "/api/announcements/active",                    False, "公告"),
    ("GET",  "/api/user/subscriptions/plans",                False, "订阅套餐列表"),
    ("GET",  "/api/user/subscriptions/monthly-refresh-info", False, "月度刷新信息"),
    ("GET",  "/api/user/subscriptions/purchase-notice",      False, "购买须知"),

    # === 用户接口 (需要登录) ===
    ("GET",  "/api/user/auth/me",                            True,  "当前用户信息"),
    ("GET",  "/api/user/roles",                              True,  "角色列表"),
    ("GET",  "/api/user/roles/my",                           True,  "我的角色"),
    ("GET",  "/api/user/bind/status",                        True,  "绑定状态"),
    ("GET",  "/api/user/quota",                              True,  "用户额度"),
    ("GET",  "/api/user/quota/deduct-logs",                  True,  "扣减日志"),
    ("GET",  "/api/user/subscriptions/orders",               True,  "订单列表"),
    ("GET",  "/api/user/payment/methods",                    True,  "支付方式"),
    ("GET",  "/api/user/announcements",                      True,  "用户公告"),
    ("GET",  "/api/user/announcements/active",               True,  "当前有效公告"),
    ("GET",  "/api/user/invitations/summary",                True,  "邀请摘要"),
    ("GET",  "/api/user/invitations/records",                True,  "邀请记录"),
    ("GET",  "/api/user/stickers/packs",                     True,  "用户贴纸包"),
    ("GET",  "/api/user/stickers/my-pack",                   True,  "我的贴纸包"),
    ("GET",  "/api/user/stickers/active-pack",               True,  "当前活跃贴纸包"),
]


# ── 统计结构 ──────────────────────────────────────────────────

@dataclass
class Result:
    path: str
    status: int
    latency_ms: float
    error: str = ""


@dataclass
class Stats:
    name: str
    path: str
    total: int = 0
    ok: int = 0
    fail: int = 0
    latencies: list = field(default_factory=list)
    errors: list = field(default_factory=list)

    def add(self, r: Result):
        self.total += 1
        if 200 <= r.status < 400:
            self.ok += 1
            self.latencies.append(r.latency_ms)
        else:
            self.fail += 1
            if len(self.errors) < 3:
                self.errors.append(f"HTTP {r.status} | {r.error[:80]}")

    def report(self):
        if self.total == 0:
            return f"  {self.name:<20s}  无请求"
        rate = self.ok / self.total * 100
        lines = [f"  {self.name:<20s}  {self.total:>5d}次  成功{self.ok:>5d}  失败{self.fail:>4d}  成功率{rate:5.1f}%"]
        if self.latencies:
            s = sorted(self.latencies)
            avg = statistics.mean(s)
            p50 = s[int(len(s)*0.5)] if s else 0
            p95 = s[int(len(s)*0.95)] if s else 0
            p99 = s[min(int(len(s)*0.99), len(s)-1)] if s else 0
            lines.append(f"         延迟(ms): avg={avg:.0f}  p50={p50:.0f}  p95={p95:.0f}  p99={p99:.0f}  min={s[0]:.0f}  max={s[-1]:.0f}")
        for e in self.errors:
            lines.append(f"         错误: {e}")
        return "\n".join(lines)


# ── 请求工具 ──────────────────────────────────────────────────

def request(method, url, token=""):
    headers = {"Accept": "application/json"}
    if token:
        headers["Authorization"] = f"Bearer {token}"
    req = Request(url, method=method, headers=headers)
    t0 = time.perf_counter()
    try:
        with urlopen(req, timeout=10) as r:
            r.read()
            return r.status, (time.perf_counter()-t0)*1000
    except HTTPError as e:
        body = ""
        try:
            body = e.read().decode("utf-8", errors="replace")[:200]
        except Exception:
            pass
        return e.code, (time.perf_counter()-t0)*1000, body
    except URLError as e:
        return 0, (time.perf_counter()-t0)*1000, str(e.reason)
    except Exception as e:
        return 0, (time.perf_counter()-t0)*1000, str(e)


def single_request(method, path, token):
    url = BASE_URL.rstrip("/") + path
    resp = request(method, url, token)
    if isinstance(resp, tuple) and len(resp) == 3:
        status, latency, err = resp
        return Result(path, status, latency, err)
    status, latency = resp
    return Result(path, status, latency)


# ── Worker ────────────────────────────────────────────────────

def worker(ep, token, stop_at, bucket):
    method, path, need_auth, _ = ep
    tk = token if need_auth else ""
    while time.time() < stop_at:
        r = single_request(method, path, tk)
        bucket.append(r)


# ── 主函数 ────────────────────────────────────────────────────

def main():
    concurrent = int(sys.argv[1]) if len(sys.argv) > 1 else 50
    duration  = int(sys.argv[2]) if len(sys.argv) > 2 else 30

    print(f"\n{'='*60}")
    print(f"  niuma.tech 并发压力测试")
    print(f"  目标:     {BASE_URL}")
    print(f"  并发:     {concurrent} 线程")
    print(f"  持续:     {duration} 秒")
    print(f"  接口:     {len(ENDPOINTS)} 个 (公开{sum(1 for e in ENDPOINTS if not e[2])} + 需认证{sum(1 for e in ENDPOINTS if e[2])})")
    print(f"{'='*60}")

    # 预检
    print("\n  预检连接...")
    try:
        status, latency = request("GET", BASE_URL + "/api/health")[:2]
        print(f"  /api/health -> HTTP {status}, {latency:.0f}ms")
    except Exception as e:
        print(f"  预检失败: {e}")
        print("  继续测试...\n")

    # 分配线程
    bucket = []
    stop_at = time.time() + duration
    threads = []

    print(f"\n  启动 {concurrent} 个并发线程...")
    for i in range(concurrent):
        ep = ENDPOINTS[i % len(ENDPOINTS)]
        t = threading.Thread(target=worker, args=(ep, AUTH_TOKEN, stop_at, bucket), daemon=True)
        t.start()
        threads.append(t)

    # 进度
    start = time.time()
    while time.time() < stop_at:
        time.sleep(1)
        elapsed = int(time.time() - start)
        done = sum(1 for t in threads if not t.is_alive())
        rps = len(bucket) / max(1, elapsed)
        sys.stdout.write(f"\r  [{elapsed:>3d}s] 已请求 {len(bucket):>6d} 次  {rps:>6.0f} req/s  线程完成 {done}/{concurrent}")
        sys.stdout.flush()

    for t in threads:
        t.join(timeout=5)

    # 汇总
    stats_map = {}
    for _, path, _, desc in ENDPOINTS:
        stats_map[path] = Stats(name=desc, path=path)
    for r in bucket:
        if r.path in stats_map:
            stats_map[r.path].add(r)

    total = len(bucket)
    ok = sum(s.ok for s in stats_map.values())
    fail = sum(s.fail for s in stats_map.values())
    all_lat = [r.latency_ms for r in bucket if 200 <= r.status < 400]

    print(f"\n\n{'='*60}")
    print(f"  测试结果")
    print(f"{'='*60}")
    print(f"  总请求:   {total}")
    print(f"  成功:     {ok}    失败: {fail}    成功率: {ok/max(1,total)*100:.1f}%")
    print(f"  吞吐量:   {total/max(1,duration):.1f} req/s")
    if all_lat:
        s = sorted(all_lat)
        print(f"  全局延迟: avg={statistics.mean(s):.0f}ms  p50={s[int(len(s)*0.5)]:.0f}ms  p95={s[int(len(s)*0.95)]:.0f}ms  p99={s[min(int(len(s)*0.99),len(s)-1)]:.0f}ms")

    print(f"\n{'─'*60}")
    print(f"  各接口详情")
    print(f"{'─'*60}\n")

    # 按成功率排序
    for s in sorted(stats_map.values(), key=lambda x: x.ok/max(1,x.total), reverse=True):
        if s.total > 0:
            print(s.report())
            print()


if __name__ == "__main__":
    main()

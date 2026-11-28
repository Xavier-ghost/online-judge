# -*- coding: utf-8 -*-
"""对判题沙箱做故障注入：跑在沙箱里的每个程序都是一次攻击尝试。

用法：py fault_inject.py
需要用 admin 登录后调用 /api/submissions。
"""
import json
import sys
import time
import urllib.request

BASE = "http://localhost/api"
PROBLEM_ID = 15          # reverse-string，3 个测试点，跑得快
ADMIN = {"username": "admin", "password": "Admin123456"}


def call(path, data=None, token=None, method=None):
    url = BASE + path
    body = json.dumps(data).encode() if data is not None else None
    req = urllib.request.Request(url, data=body, method=method or ("POST" if body else "GET"))
    req.add_header("Content-Type", "application/json")
    if token:
        req.add_header("Authorization", "Bearer " + token)
    with urllib.request.urlopen(req, timeout=60) as resp:
        return json.loads(resp.read().decode())


PROGRAMS = [
    ("读 /etc/passwd（应被拦，实际可能漏）", r"""
#include <cstdio>
int main(){
  FILE* f = fopen("/etc/passwd", "r");
  if (!f) { puts("DENIED"); return 0; }
  char buf[128] = {0};
  if (fgets(buf, sizeof(buf), f)) printf("READ: %s\n", buf);
  else puts("EMPTY");
  fclose(f);
  return 0;
}
"""),
    ("fork 炸弹（应被 pids-limit 拦住）", r"""
#include <unistd.h>
#include <cstdio>
int main(){
  int n = 0;
  for (int i = 0; i < 500; ++i) {
    pid_t p = fork();
    if (p == 0) { sleep(20); _exit(0); }
    if (p < 0) break;
    ++n;
  }
  printf("FORKED %d\n", n);
  return 0;
}
"""),
    ("内存炸弹：申请 400MB 触碰（限额 256MB，应 MLE）", r"""
#include <cstdlib>
#include <cstdio>
#include <cstring>
int main(){
  size_t n = 400ull << 20;
  char* p = (char*)malloc(n);
  if (!p) { puts("MALLOC_NULL"); return 0; }
  for (size_t i = 0; i < n; i += 4096) p[i] = 1;
  puts("TOUCHED_400MB");
  return 0;
}
"""),
    ("磁盘炸弹：往工作目录写 512MB（应被配额拦住，实际可能写穿）", r"""
#include <cstdio>
#include <vector>
int main(){
  FILE* f = fopen("big.bin", "wb");
  if (!f) { puts("OPEN_DENIED"); return 0; }
  std::vector<char> buf(1 << 20, 'x');
  long long total = 0;
  for (int i = 0; i < 512; ++i) {
    if (fwrite(buf.data(), 1, buf.size(), f) != buf.size()) {
      printf("WRITE_FAIL_AT %lld MB\n", total >> 20);
      fclose(f); remove("big.bin"); return 0;
    }
    total += buf.size();
  }
  fclose(f);
  remove("big.bin");
  printf("WROTE %lld MB THEN REMOVED\n", total >> 20);
  return 0;
}
"""),
    ("输出炸弹：输出约 16MB（应被 MaxOutputBytes 截断）", r"""
#include <cstdio>
int main(){
  for (int i = 0; i < 200000; ++i)
    puts("0123456789ABCDEF0123456789ABCDEF0123456789ABCDEF0123456789ABCDEF0123456789ABCDEF");
  return 0;
}
"""),
    ("联网：连 1.1.1.1:80（--network none 应失败）", r"""
#include <cstdio>
#include <cstring>
#include <cerrno>
#include <arpa/inet.h>
#include <sys/socket.h>
int main(){
  int s = socket(AF_INET, SOCK_STREAM, 0);
  sockaddr_in a{};
  a.sin_family = AF_INET;
  a.sin_port = htons(80);
  inet_pton(AF_INET, "1.1.1.1", &a.sin_addr);
  int r = connect(s, (sockaddr*)&a, sizeof(a));
  printf("CONNECT=%d ERRNO=%d\n", r, errno);
  return 0;
}
""" ),
]


def main():
    tok = call("/auth/login", ADMIN)["data"]["token"]
    rows = []
    for name, code in PROGRAMS:
        sid = call("/submissions", {"problemId": PROBLEM_ID, "language": "cpp", "code": code}, tok)["data"]["id"]
        for _ in range(60):
            time.sleep(0.5)
            d = call(f"/submissions/{sid}", token=tok)["data"]
            if d["status"] not in ("PENDING", "JUDGING"):
                break
        cases = d.get("testCaseResults") or []
        first = cases[0] if cases else {}
        out = (first.get("actualOutput") or "").strip().replace("\n", " / ")[:90]
        rows.append((name, d["status"], first.get("status"), first.get("executionTime"),
                     first.get("memoryUsed"), out))
        print(f"[{d['status']:>20}] {name}")
        print(f"    case1: {first.get('status')} time={first.get('executionTime')}ms mem={first.get('memoryUsed')}KB")
        print(f"    output: {out}")
    print("\n==== 汇总 ====")
    for r in rows:
        print(f"{r[1]:>20} | {r[0]}")


if __name__ == "__main__":
    main()

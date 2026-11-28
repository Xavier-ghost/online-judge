# -*- coding: utf-8 -*-
"""生成演示题库 SQL（10 道题，每题 3 个测试点，期望输出由参考实现现算，不手写）。

用法：
    py seed_problems.py            # 生成 deploy/seed/seed_problems.sql
"""

import json
import os
import subprocess
import sys

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "seed_problems.sql")


# ---------- 参考实现：期望输出由它们算出来 ----------

def ref_a_plus_b(inp):
    a, b = inp.split()
    return str(int(a) + int(b))


def ref_trailing_zeros(inp):
    n = int(inp)
    count = 0
    while n >= 5:
        n //= 5
        count += n
    return str(count)


def ref_fib(inp):
    n = int(inp)
    a, b = 0, 1
    for _ in range(n):
        a, b = b, a + b
    return str(a)


def ref_brackets(inp):
    pairs = {")": "(", "]": "[", "}": "{"}
    stack = []
    for ch in inp.strip():
        if ch in "([{":
            stack.append(ch)
        elif ch in pairs:
            if not stack or stack.pop() != pairs[ch]:
                return "NO"
        else:
            return "NO"
    return "YES" if not stack else "NO"


def ref_binary_search(inp):
    lines = inp.strip().split("\n")
    n, k = map(int, lines[0].split())
    arr = list(map(int, lines[1].split()))[:n]
    lo, hi = 0, n - 1
    while lo <= hi:
        mid = (lo + hi) // 2
        if arr[mid] == k:
            return str(mid + 1)
        if arr[mid] < k:
            lo = mid + 1
        else:
            hi = mid - 1
    return "-1"


def ref_kth_smallest(inp):
    lines = inp.strip().split("\n")
    n, k = map(int, lines[0].split())
    arr = sorted(map(int, lines[1].split()))[:n]
    return str(arr[k - 1])


def ref_knapsack(inp):
    lines = inp.strip().split("\n")
    n, w = map(int, lines[0].split())
    dp = [0] * (w + 1)
    for i in range(n):
        wi, vi = map(int, lines[1 + i].split())
        for j in range(w, wi - 1, -1):
            dp[j] = max(dp[j], dp[j - wi] + vi)
    return str(dp[w])


def ref_prime_count(inp):
    n = int(inp)
    if n < 2:
        return "0"
    sieve = bytearray([1]) * (n + 1)
    sieve[0:2] = b"\x00\x00"
    for i in range(2, int(n ** 0.5) + 1):
        if sieve[i]:
            sieve[i * i::i] = bytearray(len(sieve[i * i::i]))
    return str(sum(sieve))


def ref_lis(inp):
    lines = inp.strip().split("\n")
    n = int(lines[0])
    arr = list(map(int, lines[1].split()))[:n]
    tails = []
    for x in arr:
        import bisect
        pos = bisect.bisect_left(tails, x)
        if pos == len(tails):
            tails.append(x)
        else:
            tails[pos] = x
    return str(len(tails))


def ref_reverse(inp):
    return inp.strip()[::-1]


# ---------- 题目定义 ----------

PROBLEMS = [
    dict(
        code="a-plus-b", title="A + B Problem", difficulty="BEGINNER",
        time_limit=1000, memory_limit=256, tags=["入门", "数学"],
        desc="输入两个整数 $a$ 和 $b$，输出它们的和。\n\n这是一道用来熟悉判题系统的题目："
             "提交后可以观察判题状态、执行耗时与内存占用的变化。",
        input_desc="一行两个整数 $a$、$b$（$-10^9 \\le a, b \\le 10^9$），用空格分隔。",
        output_desc="一行一个整数，表示 $a + b$。",
        hint="注意数据范围，`int` 在 32 位下可能溢出，建议用 64 位整数。",
        samples=[("1 2", "3")],
        cases=[("1 2", "3"), ("100 -50", "50"), ("1000000000 1000000000", "2000000000")],
        ref=ref_a_plus_b,
    ),
    dict(
        code="trailing-zeros", title="阶乘末尾零的个数", difficulty="BEGINNER",
        time_limit=1000, memory_limit=256, tags=["数学", "数论"],
        desc="给定整数 $n$，求 $n!$ 的十进制表示末尾有多少个连续的零。\n\n"
             "例如 $10! = 3628800$，末尾有两个零。直接算阶乘会溢出，需要换个角度。",
        input_desc="一行一个整数 $n$（$1 \\le n \\le 10^9$）。",
        output_desc="一行一个整数，表示 $n!$ 末尾零的个数。",
        hint="末尾的零来自因子 $10 = 2 \\times 5$，而阶乘里因子 2 远比 5 多，所以答案取决于 5 的个数。",
        samples=[("10", "2")],
        cases=[("10", "2"), ("25", "6"), ("1000000000", "249999998")],
        ref=ref_trailing_zeros,
    ),
    dict(
        code="fibonacci", title="斐波那契数列第 n 项", difficulty="BEGINNER",
        time_limit=1000, memory_limit=256, tags=["动态规划", "递推"],
        desc="斐波那契数列定义为 $F_0 = 0$，$F_1 = 1$，$F_n = F_{n-1} + F_{n-2}$（$n \\ge 2$）。\n\n"
             "给定 $n$，输出 $F_n$。",
        input_desc="一行一个整数 $n$（$0 \\le n \\le 90$）。",
        output_desc="一行一个整数，表示 $F_n$。",
        hint="$F_{90}$ 已经超过 32 位整数范围，答案需要用 64 位整数保存。",
        samples=[("10", "55")],
        cases=[("10", "55"), ("50", "12586269025"), ("90", "2880067194370816120")],
        ref=ref_fib,
    ),
    dict(
        code="bracket-match", title="括号匹配", difficulty="MEDIUM",
        time_limit=1000, memory_limit=256, tags=["栈", "字符串"],
        desc="给定一个只包含 `(` `)` `[` `]` `{` `}` 的字符串，判断括号是否合法配对。\n\n"
             "合法的定义是：左括号必须以正确的顺序闭合，且不允许交叉嵌套。",
        input_desc="一行一个字符串 $s$（长度 $1 \\le |s| \\le 1000$），不含空格。",
        output_desc="合法输出 `YES`，否则输出 `NO`。",
        hint="用一个栈：遇到左括号入栈，遇到右括号检查栈顶是否配对。",
        samples=[("()[]{}", "YES")],
        cases=[("()[]{}", "YES"), ("([)]", "NO"), ("{[()()]}", "YES")],
        ref=ref_brackets,
    ),
    dict(
        code="binary-search", title="二分查找", difficulty="BEGINNER",
        time_limit=1000, memory_limit=256, tags=["二分", "数组"],
        desc="给定一个长度为 $n$ 的升序数组和要查找的数 $k$，返回 $k$ 在数组中的位置（从 1 开始计数）；"
             "若不存在则输出 `-1`。\n\n要求时间复杂度 $O(\\log n)$。",
        input_desc="第一行两个整数 $n$、$k$（$1 \\le n \\le 10^5$）。\n"
                   "第二行 $n$ 个升序排列的整数（$-10^9 \\le a_i \\le 10^9$）。",
        output_desc="一行一个整数，表示位置或 `-1`。",
        hint="注意区间取闭区间还是半开区间，写错边界是这道题最常见的错误。",
        samples=[("5 7\n1 3 5 7 9", "4")],
        cases=[("5 7\n1 3 5 7 9", "4"), ("4 2\n2 4 6 8", "-1"), ("1 5\n5", "1")],
        ref=ref_binary_search,
    ),
    dict(
        code="kth-smallest", title="第 k 小的数", difficulty="BEGINNER",
        time_limit=1000, memory_limit=256, tags=["排序"],
        desc="给定 $n$ 个整数，输出其中第 $k$ 小的数（相同的数各算一个，从 1 开始计数）。",
        input_desc="第一行两个整数 $n$、$k$（$1 \\le k \\le n \\le 10^5$）。\n"
                   "第二行 $n$ 个整数（$-10^9 \\le a_i \\le 10^9$）。",
        output_desc="一行一个整数。",
        hint="排完序取第 $k-1$ 个元素即可；进阶可以用快速选择做到 $O(n)$。",
        samples=[("5 2\n5 1 4 2 3", "2")],
        cases=[("5 2\n5 1 4 2 3", "2"), ("3 3\n9 8 7", "9"), ("6 1\n3 3 1 1 2 2", "1")],
        ref=ref_kth_smallest,
    ),
    dict(
        code="knapsack-01", title="0-1 背包", difficulty="MEDIUM",
        time_limit=1000, memory_limit=256, tags=["动态规划", "背包"],
        desc="有 $n$ 件物品和一个容量为 $W$ 的背包。第 $i$ 件物品的重量是 $w_i$，价值是 $v_i$，"
             "每件物品只能选一次。求在不超过背包容量的前提下能获得的最大总价值。",
        input_desc="第一行两个整数 $n$、$W$（$1 \\le n \\le 100$，$1 \\le W \\le 10^4$）。\n"
                   "接下来 $n$ 行，每行两个整数 $w_i$、$v_i$（$1 \\le w_i \\le W$，$1 \\le v_i \\le 10^4$）。",
        output_desc="一行一个整数，表示最大总价值。",
        hint="一维滚动数组时，内层循环必须**从大到小**遍历容量，否则每件物品会被重复选取。",
        samples=[("4 10\n2 3\n3 4\n4 5\n5 6", "13")],
        cases=[("4 10\n2 3\n3 4\n4 5\n5 6", "13"),
               ("3 5\n5 10\n4 7\n3 4", "11"),
               ("1 1\n1 1", "1")],
        ref=ref_knapsack,
    ),
    dict(
        code="prime-count", title="质数计数", difficulty="MEDIUM",
        time_limit=1000, memory_limit=256, tags=["数论", "筛法"],
        desc="给定整数 $n$，统计不超过 $n$ 的质数个数。",
        input_desc="一行一个整数 $n$（$1 \\le n \\le 10^7$）。",
        output_desc="一行一个整数，表示质数的个数。",
        hint="朴素判素数会超时，用埃氏筛或线性筛。",
        samples=[("10", "4")],
        cases=[("10", "4"), ("100", "25"), ("1000", "168")],
        ref=ref_prime_count,
    ),
    dict(
        code="lis", title="最长上升子序列", difficulty="MEDIUM",
        time_limit=1000, memory_limit=256, tags=["动态规划", "二分"],
        desc="给定一个长度为 $n$ 的序列，求最长严格上升子序列的长度。\n\n"
             "子序列不要求连续，但必须保持原有顺序。",
        input_desc="第一行一个整数 $n$（$1 \\le n \\le 10^5$）。\n"
                   "第二行 $n$ 个整数（$-10^9 \\le a_i \\le 10^9$）。",
        output_desc="一行一个整数，表示最长上升子序列的长度。",
        hint="维护一个数组 `tails`，`tails[i]` 表示长度为 $i+1$ 的上升子序列的最小结尾，"
             "每次二分查找替换位置，复杂度 $O(n \\log n)$。",
        samples=[("6\n10 9 2 5 3 7", "3")],
        cases=[("6\n10 9 2 5 3 7", "3"), ("8\n1 3 2 4 3 5 4 6", "5"), ("3\n3 2 1", "1")],
        ref=ref_lis,
    ),
    dict(
        code="reverse-string", title="字符串反转", difficulty="BEGINNER",
        time_limit=1000, memory_limit=256, tags=["字符串", "入门"],
        desc="给定一个不含空格的字符串，输出它反转后的结果。",
        input_desc="一行一个字符串 $s$（长度 $1 \\le |s| \\le 10^5$），只包含可见字符且不含空格。",
        output_desc="一行一个字符串，表示反转结果。",
        hint="可以直接用库函数，也可以双指针原地交换。注意输入可能很长，别用递归。",
        samples=[("hello", "olleh")],
        cases=[("hello", "olleh"), ("abcba", "abcba"), ("OI2026", "6202IO")],
        ref=ref_reverse,
    ),
]


def esc(text):
    return text.replace("\\", "\\\\").replace("'", "''")


def sql_str(text):
    return "'" + esc(text) + "'"


def build_sql():
    lines = []
    lines.append("SET NAMES utf8mb4;")
    lines.append("START TRANSACTION;")
    # 清掉早期测试残留题目（先删依赖行，避免外键报错）
    lines.append(
        "DELETE FROM oj_submission WHERE problem_id IN "
        "(SELECT id FROM oj_problem WHERE problem_code LIKE 'test-%' OR title LIKE '%Test%');"
    )
    for table in ("oj_problem_sample", "oj_problem_testcase", "oj_problem_solution",
                  "oj_problem_favorite", "oj_contest_problem"):
        lines.append(
            f"DELETE FROM {table} WHERE problem_id IN "
            "(SELECT id FROM oj_problem WHERE problem_code LIKE 'test-%' OR title LIKE '%Test%');"
        )
    lines.append(
        "DELETE FROM oj_problem WHERE problem_code LIKE 'test-%' OR title LIKE '%Test%';"
    )

    for p in PROBLEMS:
        # 幂等：先按 problem_code 删除旧数据
        lines.append(f"DELETE FROM oj_problem_sample WHERE problem_id IN "
                     f"(SELECT id FROM oj_problem WHERE problem_code = {sql_str(p['code'])});")
        lines.append(f"DELETE FROM oj_problem_testcase WHERE problem_id IN "
                     f"(SELECT id FROM oj_problem WHERE problem_code = {sql_str(p['code'])});")
        lines.append(f"DELETE FROM oj_problem WHERE problem_code = {sql_str(p['code'])};")
        lines.append(
            "INSERT INTO oj_problem (problem_code, title, source_type, difficulty, "
            "time_limit_ms, memory_limit_mb, cpu_quota, description_md, input_desc, "
            "output_desc, hint_md, tags_json, visible) VALUES ("
            f"{sql_str(p['code'])}, {sql_str(p['title'])}, 'PUBLIC', {sql_str(p['difficulty'])}, "
            f"{p['time_limit']}, {p['memory_limit']}, 1.00, {sql_str(p['desc'])}, "
            f"{sql_str(p['input_desc'])}, {sql_str(p['output_desc'])}, "
            f"{sql_str(p['hint'])}, {sql_str(json.dumps(p['tags'], ensure_ascii=False))}, 1);"
        )
        lines.append("SET @pid = LAST_INSERT_ID();")
        for order, (sample_in, sample_out) in enumerate(p["samples"], start=1):
            lines.append(
                "INSERT INTO oj_problem_sample (problem_id, sample_order, input_text, output_text) "
                f"VALUES (@pid, {order}, {sql_str(sample_in)}, {sql_str(sample_out)});"
            )
        for order, (case_in, _) in enumerate(p["cases"], start=1):
            expected = p["ref"](case_in)
            hidden = 0 if order == 1 else 1
            lines.append(
                "INSERT INTO oj_problem_testcase (problem_id, case_order, input_text, "
                f"output_text, is_hidden) VALUES (@pid, {order}, {sql_str(case_in)}, "
                f"{sql_str(expected)}, {hidden});"
            )
    lines.append("COMMIT;")
    return "\n".join(lines) + "\n"


def main():
    sql = build_sql()
    with open(OUT, "w", encoding="utf-8", newline="\n") as f:
        f.write(sql)
    # 自检：每题的三组期望输出都算出来了
    for p in PROBLEMS:
        outs = [p["ref"](c[0]) for c in p["cases"]]
        assert all(o.strip() != "" for o in outs), p["code"]
    print(f"wrote {OUT} ({len(sql)} bytes, {len(PROBLEMS)} problems)")
    for p in PROBLEMS:
        print(" ", p["code"], "|", p["title"], "|", [p["ref"](c[0]) for c in p["cases"]])


if __name__ == "__main__":
    main()

SET NAMES utf8mb4;
START TRANSACTION;
DELETE FROM oj_submission WHERE problem_id IN (SELECT id FROM oj_problem WHERE problem_code LIKE 'test-%' OR title LIKE '%Test%');
DELETE FROM oj_problem_sample WHERE problem_id IN (SELECT id FROM oj_problem WHERE problem_code LIKE 'test-%' OR title LIKE '%Test%');
DELETE FROM oj_problem_testcase WHERE problem_id IN (SELECT id FROM oj_problem WHERE problem_code LIKE 'test-%' OR title LIKE '%Test%');
DELETE FROM oj_problem_solution WHERE problem_id IN (SELECT id FROM oj_problem WHERE problem_code LIKE 'test-%' OR title LIKE '%Test%');
DELETE FROM oj_problem_favorite WHERE problem_id IN (SELECT id FROM oj_problem WHERE problem_code LIKE 'test-%' OR title LIKE '%Test%');
DELETE FROM oj_contest_problem WHERE problem_id IN (SELECT id FROM oj_problem WHERE problem_code LIKE 'test-%' OR title LIKE '%Test%');
DELETE FROM oj_problem WHERE problem_code LIKE 'test-%' OR title LIKE '%Test%';
DELETE FROM oj_problem_sample WHERE problem_id IN (SELECT id FROM oj_problem WHERE problem_code = 'a-plus-b');
DELETE FROM oj_problem_testcase WHERE problem_id IN (SELECT id FROM oj_problem WHERE problem_code = 'a-plus-b');
DELETE FROM oj_problem WHERE problem_code = 'a-plus-b';
INSERT INTO oj_problem (problem_code, title, source_type, difficulty, time_limit_ms, memory_limit_mb, cpu_quota, description_md, input_desc, output_desc, hint_md, tags_json, visible) VALUES ('a-plus-b', 'A + B Problem', 'PUBLIC', 'BEGINNER', 1000, 256, 1.00, '输入两个整数 $a$ 和 $b$，输出它们的和。

这是一道用来熟悉判题系统的题目：提交后可以观察判题状态、执行耗时与内存占用的变化。', '一行两个整数 $a$、$b$（$-10^9 \\le a, b \\le 10^9$），用空格分隔。', '一行一个整数，表示 $a + b$。', '注意数据范围，`int` 在 32 位下可能溢出，建议用 64 位整数。', '["入门", "数学"]', 1);
SET @pid = LAST_INSERT_ID();
INSERT INTO oj_problem_sample (problem_id, sample_order, input_text, output_text) VALUES (@pid, 1, '1 2', '3');
INSERT INTO oj_problem_testcase (problem_id, case_order, input_text, output_text, is_hidden) VALUES (@pid, 1, '1 2', '3', 0);
INSERT INTO oj_problem_testcase (problem_id, case_order, input_text, output_text, is_hidden) VALUES (@pid, 2, '100 -50', '50', 1);
INSERT INTO oj_problem_testcase (problem_id, case_order, input_text, output_text, is_hidden) VALUES (@pid, 3, '1000000000 1000000000', '2000000000', 1);
DELETE FROM oj_problem_sample WHERE problem_id IN (SELECT id FROM oj_problem WHERE problem_code = 'trailing-zeros');
DELETE FROM oj_problem_testcase WHERE problem_id IN (SELECT id FROM oj_problem WHERE problem_code = 'trailing-zeros');
DELETE FROM oj_problem WHERE problem_code = 'trailing-zeros';
INSERT INTO oj_problem (problem_code, title, source_type, difficulty, time_limit_ms, memory_limit_mb, cpu_quota, description_md, input_desc, output_desc, hint_md, tags_json, visible) VALUES ('trailing-zeros', '阶乘末尾零的个数', 'PUBLIC', 'BEGINNER', 1000, 256, 1.00, '给定整数 $n$，求 $n!$ 的十进制表示末尾有多少个连续的零。

例如 $10! = 3628800$，末尾有两个零。直接算阶乘会溢出，需要换个角度。', '一行一个整数 $n$（$1 \\le n \\le 10^9$）。', '一行一个整数，表示 $n!$ 末尾零的个数。', '末尾的零来自因子 $10 = 2 \\times 5$，而阶乘里因子 2 远比 5 多，所以答案取决于 5 的个数。', '["数学", "数论"]', 1);
SET @pid = LAST_INSERT_ID();
INSERT INTO oj_problem_sample (problem_id, sample_order, input_text, output_text) VALUES (@pid, 1, '10', '2');
INSERT INTO oj_problem_testcase (problem_id, case_order, input_text, output_text, is_hidden) VALUES (@pid, 1, '10', '2', 0);
INSERT INTO oj_problem_testcase (problem_id, case_order, input_text, output_text, is_hidden) VALUES (@pid, 2, '25', '6', 1);
INSERT INTO oj_problem_testcase (problem_id, case_order, input_text, output_text, is_hidden) VALUES (@pid, 3, '1000000000', '249999998', 1);
DELETE FROM oj_problem_sample WHERE problem_id IN (SELECT id FROM oj_problem WHERE problem_code = 'fibonacci');
DELETE FROM oj_problem_testcase WHERE problem_id IN (SELECT id FROM oj_problem WHERE problem_code = 'fibonacci');
DELETE FROM oj_problem WHERE problem_code = 'fibonacci';
INSERT INTO oj_problem (problem_code, title, source_type, difficulty, time_limit_ms, memory_limit_mb, cpu_quota, description_md, input_desc, output_desc, hint_md, tags_json, visible) VALUES ('fibonacci', '斐波那契数列第 n 项', 'PUBLIC', 'BEGINNER', 1000, 256, 1.00, '斐波那契数列定义为 $F_0 = 0$，$F_1 = 1$，$F_n = F_{n-1} + F_{n-2}$（$n \\ge 2$）。

给定 $n$，输出 $F_n$。', '一行一个整数 $n$（$0 \\le n \\le 90$）。', '一行一个整数，表示 $F_n$。', '$F_{90}$ 已经超过 32 位整数范围，答案需要用 64 位整数保存。', '["动态规划", "递推"]', 1);
SET @pid = LAST_INSERT_ID();
INSERT INTO oj_problem_sample (problem_id, sample_order, input_text, output_text) VALUES (@pid, 1, '10', '55');
INSERT INTO oj_problem_testcase (problem_id, case_order, input_text, output_text, is_hidden) VALUES (@pid, 1, '10', '55', 0);
INSERT INTO oj_problem_testcase (problem_id, case_order, input_text, output_text, is_hidden) VALUES (@pid, 2, '50', '12586269025', 1);
INSERT INTO oj_problem_testcase (problem_id, case_order, input_text, output_text, is_hidden) VALUES (@pid, 3, '90', '2880067194370816120', 1);
DELETE FROM oj_problem_sample WHERE problem_id IN (SELECT id FROM oj_problem WHERE problem_code = 'bracket-match');
DELETE FROM oj_problem_testcase WHERE problem_id IN (SELECT id FROM oj_problem WHERE problem_code = 'bracket-match');
DELETE FROM oj_problem WHERE problem_code = 'bracket-match';
INSERT INTO oj_problem (problem_code, title, source_type, difficulty, time_limit_ms, memory_limit_mb, cpu_quota, description_md, input_desc, output_desc, hint_md, tags_json, visible) VALUES ('bracket-match', '括号匹配', 'PUBLIC', 'MEDIUM', 1000, 256, 1.00, '给定一个只包含 `(` `)` `[` `]` `{` `}` 的字符串，判断括号是否合法配对。

合法的定义是：左括号必须以正确的顺序闭合，且不允许交叉嵌套。', '一行一个字符串 $s$（长度 $1 \\le |s| \\le 1000$），不含空格。', '合法输出 `YES`，否则输出 `NO`。', '用一个栈：遇到左括号入栈，遇到右括号检查栈顶是否配对。', '["栈", "字符串"]', 1);
SET @pid = LAST_INSERT_ID();
INSERT INTO oj_problem_sample (problem_id, sample_order, input_text, output_text) VALUES (@pid, 1, '()[]{}', 'YES');
INSERT INTO oj_problem_testcase (problem_id, case_order, input_text, output_text, is_hidden) VALUES (@pid, 1, '()[]{}', 'YES', 0);
INSERT INTO oj_problem_testcase (problem_id, case_order, input_text, output_text, is_hidden) VALUES (@pid, 2, '([)]', 'NO', 1);
INSERT INTO oj_problem_testcase (problem_id, case_order, input_text, output_text, is_hidden) VALUES (@pid, 3, '{[()()]}', 'YES', 1);
DELETE FROM oj_problem_sample WHERE problem_id IN (SELECT id FROM oj_problem WHERE problem_code = 'binary-search');
DELETE FROM oj_problem_testcase WHERE problem_id IN (SELECT id FROM oj_problem WHERE problem_code = 'binary-search');
DELETE FROM oj_problem WHERE problem_code = 'binary-search';
INSERT INTO oj_problem (problem_code, title, source_type, difficulty, time_limit_ms, memory_limit_mb, cpu_quota, description_md, input_desc, output_desc, hint_md, tags_json, visible) VALUES ('binary-search', '二分查找', 'PUBLIC', 'BEGINNER', 1000, 256, 1.00, '给定一个长度为 $n$ 的升序数组和要查找的数 $k$，返回 $k$ 在数组中的位置（从 1 开始计数）；若不存在则输出 `-1`。

要求时间复杂度 $O(\\log n)$。', '第一行两个整数 $n$、$k$（$1 \\le n \\le 10^5$）。
第二行 $n$ 个升序排列的整数（$-10^9 \\le a_i \\le 10^9$）。', '一行一个整数，表示位置或 `-1`。', '注意区间取闭区间还是半开区间，写错边界是这道题最常见的错误。', '["二分", "数组"]', 1);
SET @pid = LAST_INSERT_ID();
INSERT INTO oj_problem_sample (problem_id, sample_order, input_text, output_text) VALUES (@pid, 1, '5 7
1 3 5 7 9', '4');
INSERT INTO oj_problem_testcase (problem_id, case_order, input_text, output_text, is_hidden) VALUES (@pid, 1, '5 7
1 3 5 7 9', '4', 0);
INSERT INTO oj_problem_testcase (problem_id, case_order, input_text, output_text, is_hidden) VALUES (@pid, 2, '4 2
2 4 6 8', '1', 1);
INSERT INTO oj_problem_testcase (problem_id, case_order, input_text, output_text, is_hidden) VALUES (@pid, 3, '1 5
5', '1', 1);
DELETE FROM oj_problem_sample WHERE problem_id IN (SELECT id FROM oj_problem WHERE problem_code = 'kth-smallest');
DELETE FROM oj_problem_testcase WHERE problem_id IN (SELECT id FROM oj_problem WHERE problem_code = 'kth-smallest');
DELETE FROM oj_problem WHERE problem_code = 'kth-smallest';
INSERT INTO oj_problem (problem_code, title, source_type, difficulty, time_limit_ms, memory_limit_mb, cpu_quota, description_md, input_desc, output_desc, hint_md, tags_json, visible) VALUES ('kth-smallest', '第 k 小的数', 'PUBLIC', 'BEGINNER', 1000, 256, 1.00, '给定 $n$ 个整数，输出其中第 $k$ 小的数（相同的数各算一个，从 1 开始计数）。', '第一行两个整数 $n$、$k$（$1 \\le k \\le n \\le 10^5$）。
第二行 $n$ 个整数（$-10^9 \\le a_i \\le 10^9$）。', '一行一个整数。', '排完序取第 $k-1$ 个元素即可；进阶可以用快速选择做到 $O(n)$。', '["排序"]', 1);
SET @pid = LAST_INSERT_ID();
INSERT INTO oj_problem_sample (problem_id, sample_order, input_text, output_text) VALUES (@pid, 1, '5 2
5 1 4 2 3', '2');
INSERT INTO oj_problem_testcase (problem_id, case_order, input_text, output_text, is_hidden) VALUES (@pid, 1, '5 2
5 1 4 2 3', '2', 0);
INSERT INTO oj_problem_testcase (problem_id, case_order, input_text, output_text, is_hidden) VALUES (@pid, 2, '3 3
9 8 7', '9', 1);
INSERT INTO oj_problem_testcase (problem_id, case_order, input_text, output_text, is_hidden) VALUES (@pid, 3, '6 1
3 3 1 1 2 2', '1', 1);
DELETE FROM oj_problem_sample WHERE problem_id IN (SELECT id FROM oj_problem WHERE problem_code = 'knapsack-01');
DELETE FROM oj_problem_testcase WHERE problem_id IN (SELECT id FROM oj_problem WHERE problem_code = 'knapsack-01');
DELETE FROM oj_problem WHERE problem_code = 'knapsack-01';
INSERT INTO oj_problem (problem_code, title, source_type, difficulty, time_limit_ms, memory_limit_mb, cpu_quota, description_md, input_desc, output_desc, hint_md, tags_json, visible) VALUES ('knapsack-01', '0-1 背包', 'PUBLIC', 'MEDIUM', 1000, 256, 1.00, '有 $n$ 件物品和一个容量为 $W$ 的背包。第 $i$ 件物品的重量是 $w_i$，价值是 $v_i$，每件物品只能选一次。求在不超过背包容量的前提下能获得的最大总价值。', '第一行两个整数 $n$、$W$（$1 \\le n \\le 100$，$1 \\le W \\le 10^4$）。
接下来 $n$ 行，每行两个整数 $w_i$、$v_i$（$1 \\le w_i \\le W$，$1 \\le v_i \\le 10^4$）。', '一行一个整数，表示最大总价值。', '一维滚动数组时，内层循环必须**从大到小**遍历容量，否则每件物品会被重复选取。', '["动态规划", "背包"]', 1);
SET @pid = LAST_INSERT_ID();
INSERT INTO oj_problem_sample (problem_id, sample_order, input_text, output_text) VALUES (@pid, 1, '4 10
2 3
3 4
4 5
5 6', '13');
INSERT INTO oj_problem_testcase (problem_id, case_order, input_text, output_text, is_hidden) VALUES (@pid, 1, '4 10
2 3
3 4
4 5
5 6', '13', 0);
INSERT INTO oj_problem_testcase (problem_id, case_order, input_text, output_text, is_hidden) VALUES (@pid, 2, '3 5
5 10
4 7
3 4', '10', 1);
INSERT INTO oj_problem_testcase (problem_id, case_order, input_text, output_text, is_hidden) VALUES (@pid, 3, '1 1
1 1', '1', 1);
DELETE FROM oj_problem_sample WHERE problem_id IN (SELECT id FROM oj_problem WHERE problem_code = 'prime-count');
DELETE FROM oj_problem_testcase WHERE problem_id IN (SELECT id FROM oj_problem WHERE problem_code = 'prime-count');
DELETE FROM oj_problem WHERE problem_code = 'prime-count';
INSERT INTO oj_problem (problem_code, title, source_type, difficulty, time_limit_ms, memory_limit_mb, cpu_quota, description_md, input_desc, output_desc, hint_md, tags_json, visible) VALUES ('prime-count', '质数计数', 'PUBLIC', 'MEDIUM', 1000, 256, 1.00, '给定整数 $n$，统计不超过 $n$ 的质数个数。', '一行一个整数 $n$（$1 \\le n \\le 10^7$）。', '一行一个整数，表示质数的个数。', '朴素判素数会超时，用埃氏筛或线性筛。', '["数论", "筛法"]', 1);
SET @pid = LAST_INSERT_ID();
INSERT INTO oj_problem_sample (problem_id, sample_order, input_text, output_text) VALUES (@pid, 1, '10', '4');
INSERT INTO oj_problem_testcase (problem_id, case_order, input_text, output_text, is_hidden) VALUES (@pid, 1, '10', '4', 0);
INSERT INTO oj_problem_testcase (problem_id, case_order, input_text, output_text, is_hidden) VALUES (@pid, 2, '100', '25', 1);
INSERT INTO oj_problem_testcase (problem_id, case_order, input_text, output_text, is_hidden) VALUES (@pid, 3, '1000', '168', 1);
DELETE FROM oj_problem_sample WHERE problem_id IN (SELECT id FROM oj_problem WHERE problem_code = 'lis');
DELETE FROM oj_problem_testcase WHERE problem_id IN (SELECT id FROM oj_problem WHERE problem_code = 'lis');
DELETE FROM oj_problem WHERE problem_code = 'lis';
INSERT INTO oj_problem (problem_code, title, source_type, difficulty, time_limit_ms, memory_limit_mb, cpu_quota, description_md, input_desc, output_desc, hint_md, tags_json, visible) VALUES ('lis', '最长上升子序列', 'PUBLIC', 'MEDIUM', 1000, 256, 1.00, '给定一个长度为 $n$ 的序列，求最长严格上升子序列的长度。

子序列不要求连续，但必须保持原有顺序。', '第一行一个整数 $n$（$1 \\le n \\le 10^5$）。
第二行 $n$ 个整数（$-10^9 \\le a_i \\le 10^9$）。', '一行一个整数，表示最长上升子序列的长度。', '维护一个数组 `tails`，`tails[i]` 表示长度为 $i+1$ 的上升子序列的最小结尾，每次二分查找替换位置，复杂度 $O(n \\log n)$。', '["动态规划", "二分"]', 1);
SET @pid = LAST_INSERT_ID();
INSERT INTO oj_problem_sample (problem_id, sample_order, input_text, output_text) VALUES (@pid, 1, '6
10 9 2 5 3 7', '3');
INSERT INTO oj_problem_testcase (problem_id, case_order, input_text, output_text, is_hidden) VALUES (@pid, 1, '6
10 9 2 5 3 7', '3', 0);
INSERT INTO oj_problem_testcase (problem_id, case_order, input_text, output_text, is_hidden) VALUES (@pid, 2, '8
1 3 2 4 3 5 4 6', '5', 1);
INSERT INTO oj_problem_testcase (problem_id, case_order, input_text, output_text, is_hidden) VALUES (@pid, 3, '3
3 2 1', '1', 1);
DELETE FROM oj_problem_sample WHERE problem_id IN (SELECT id FROM oj_problem WHERE problem_code = 'reverse-string');
DELETE FROM oj_problem_testcase WHERE problem_id IN (SELECT id FROM oj_problem WHERE problem_code = 'reverse-string');
DELETE FROM oj_problem WHERE problem_code = 'reverse-string';
INSERT INTO oj_problem (problem_code, title, source_type, difficulty, time_limit_ms, memory_limit_mb, cpu_quota, description_md, input_desc, output_desc, hint_md, tags_json, visible) VALUES ('reverse-string', '字符串反转', 'PUBLIC', 'BEGINNER', 1000, 256, 1.00, '给定一个不含空格的字符串，输出它反转后的结果。', '一行一个字符串 $s$（长度 $1 \\le |s| \\le 10^5$），只包含可见字符且不含空格。', '一行一个字符串，表示反转结果。', '可以直接用库函数，也可以双指针原地交换。注意输入可能很长，别用递归。', '["字符串", "入门"]', 1);
SET @pid = LAST_INSERT_ID();
INSERT INTO oj_problem_sample (problem_id, sample_order, input_text, output_text) VALUES (@pid, 1, 'hello', 'olleh');
INSERT INTO oj_problem_testcase (problem_id, case_order, input_text, output_text, is_hidden) VALUES (@pid, 1, 'hello', 'olleh', 0);
INSERT INTO oj_problem_testcase (problem_id, case_order, input_text, output_text, is_hidden) VALUES (@pid, 2, 'abcba', 'abcba', 1);
INSERT INTO oj_problem_testcase (problem_id, case_order, input_text, output_text, is_hidden) VALUES (@pid, 3, 'OI2026', '6202IO', 1);
COMMIT;

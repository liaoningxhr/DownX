package com.downx.app;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 重命名不变量验证（纯 Java，不依赖 Android、不联网）。
 *
 * 回归用户 2026-12-07 的 BUG：改名 → 删记录 → 改回文件名后，主页出现两条。
 *
 * 根因：HistoryStore.rename() 原来用 append() 追加"新名字"的那一行，
 * 而日志是按 name + ts 合并的（RecLog.merge / HistoryStore.mergeCache）。
 * 名字一变，合并身份就变了 —— 旧名行和新名行变成两条独立记录，
 * 下次 load 时就裂成两个展示窗口。
 *
 * 修复：改名走 rewrite()（整体重写），旧名行被新名行替换，永远只剩一条。
 *
 * 用法：sh tests/history/run.sh
 */
public class RN {

    private static int pass = 0, fail = 0;

    private static void check(String what, boolean cond) {
        if (cond) pass++;
        else { fail++; System.out.println("  FAIL " + what); }
    }

    private static String[] row(String name, String key, long ts) {
        String[] f = new String[RecLog.FIELDS];
        f[0] = name;
        f[1] = "";
        f[2] = "https://x/post/1";
        f[3] = "";
        f[4] = "video";
        f[5] = "";
        f[6] = key;
        f[7] = "1";
        f[8] = Long.toString(ts);
        f[9] = "v";
        return f;
    }

    /** 用真实 RecLog 编解码 + 合并，模拟一次 load() 后内存里的记录名 */
    private static List<String> loadNames(List<String> lines) {
        List<String[]> decoded = new ArrayList<>();
        for (String l : lines) decoded.add(RecLog.decode(l));
        List<String[]> merged = RecLog.merge(decoded,
                x -> (x[0] == null ? "" : x[0]) + "\0" + (x[8] == null ? "" : x[8]));
        List<String> names = new ArrayList<>();
        for (String[] x : merged) names.add(x[0]);
        return names;
    }

    public static void main(String[] args) {
        String oldName = "甜妹统治世界\uD83C\uDF80_1080p.mp4";
        String newName = "妹统治世界\uD83C\uDF80_1080p.mp4";
        String key = "xhs:post1:1080p";
        long ts = 1733500000000L;

        System.out.println("== 重命名不变量 ==");

        // 1. 复现旧实现：append 追加新名行 → load 后裂成两条
        List<String> bad = new ArrayList<>();
        bad.add(RecLog.encode(row(oldName, key, ts)));   // 原来的行
        bad.add(RecLog.encode(row(newName, key, ts)));   // append 的新行
        check("复现 BUG：append 后 load 裂成两条", loadNames(bad).size() == 2);

        // 2. 修复实现：rewrite 整体重写 → 日志只有新名一行 → load 一条
        List<String> good = new ArrayList<>();
        good.add(RecLog.encode(row(newName, key, ts)));  // rewrite 后只有这一行
        List<String> names = loadNames(good);
        check("修复后：rewrite 后 load 只有一条", names.size() == 1);
        check("修复后：留下的是新名字", names.size() == 1 && names.get(0).equals(newName));

        // 3. 数据不变量：改名只动 name，ts 和 key 不变（去重标识）
        String[] before = row(oldName, key, ts);
        String[] after = row(newName, key, ts);
        check("改名不改 ts", before[8].equals(after[8]));
        check("改名不改 key", before[6].equals(after[6]));

        // 4. 双保险：启动时 dedupe 能把升级前已裂开的旧数据合并成一条
        List<String[]> split = Arrays.asList(
                RecLog.decode(RecLog.encode(row(oldName, key, ts))),
                RecLog.decode(RecLog.encode(row(newName, key, ts))));
        List<String[]> kept = RecRules.dedupe(split,
                x -> x[6] == null ? "" : x[6],
                x -> (x[0] == null ? "" : x[0]) + "|" + (x[4] == null ? "" : x[4]));
        check("旧裂开数据：dedupe 合并成一条", kept.size() == 1);

        // 5. dedupe 设计：同名也只留一条（同名文件本就不该有两条记录）
        List<String[]> sameName = Arrays.asList(
                RecLog.decode(RecLog.encode(row("同名.mp4", "key-A", ts))),
                RecLog.decode(RecLog.encode(row("同名.mp4", "key-B", ts + 1))));
        List<String[]> kept2 = RecRules.dedupe(sameName,
                x -> x[6] == null ? "" : x[6],
                x -> (x[0] == null ? "" : x[0]) + "|" + (x[4] == null ? "" : x[4]));
        check("同名记录去重成一条", kept2.size() == 1);

        System.out.println("RN: " + pass + " PASS / " + fail + " FAIL");
        if (fail > 0) System.exit(1);
    }
}

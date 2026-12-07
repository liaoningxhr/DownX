package com.downx.app;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 重命名的数据不变量验证台（纯 Java，不依赖 Android）。
 * 跑的是 app 源码里真实的 RenameRules / PhotoNaming，不是在测试里复刻一套。
 *
 * 跑法：sh tests/rename/run.sh
 */
public class RenameTest {

    static int pass = 0, fail = 0;

    static void eq(String what, String got, String want) {
        if (want.equals(got)) pass++;
        else { fail++; System.out.println("FAIL " + what + "\n  期望: " + want + "\n  实际: " + got); }
    }

    static void ok(String what, boolean cond) {
        if (cond) pass++;
        else { fail++; System.out.println("FAIL " + what); }
    }

    public static void main(String[] a) {
        // ---------- 1. 单条改名：扩展名/目录保留 ----------
        eq("单条改主名保留扩展名",
                RenameRules.single("甜妹统治世界_1080p.mp4", "旅游"), "旅游.mp4");
        eq("多图目录前缀保留",
                RenameRules.single("多图/小明_旅行vlog_photo3.jpg", "旅游"), "多图/旅游.jpg");
        eq("带点号的文件名只切最后一个点",
                RenameRules.single("v1.2.3_视频.mp4", "新名"), "新名.mp4");

        // ---------- 2. 非法字符清洗 ----------
        eq("斜杠冒号星号变下划线", RenameRules.clean("a/b:c*d?e\"f<g>h|i"), "a_b_c_d_e_f_g_h_i");
        eq("首尾下划线/点去掉", RenameRules.clean("__..名字..__"), "名字");
        eq("纯非法字符返回空", RenameRules.clean("///"), "");
        eq("空白名返回空", RenameRules.clean("   "), "");

        // ---------- 3. 多图组整组改名：后缀/目录/扩展名保留 ----------
        List<String> group = Arrays.asList(
                "多图/甜妹统治世界_photo1.jpg",
                "多图/甜妹统治世界_photo2.jpg",
                "多图/甜妹统治世界_photo12.jpg");
        List<String> renamed = new ArrayList<>();
        for (String n : group) renamed.add(RenameRules.group(n, "旅游"));
        eq("组内图1", renamed.get(0), "多图/旅游_photo1.jpg");
        eq("组内图2", renamed.get(1), "多图/旅游_photo2.jpg");
        eq("组内图12后缀完整", renamed.get(2), "多图/旅游_photo12.jpg");

        // 数据不变量：组内文件名各不相同（不能互相覆盖）
        ok("组内改名后无重名", renamed.get(0).equals(renamed.get(1)) == false
                && renamed.get(1).equals(renamed.get(2)) == false);

        // ---------- 4. 组不散：改完仍归为同一组 ----------
        // 情况A：有原帖链接（groupKey 走 url）—— 改名不影响
        List<String> urls = Arrays.asList("https://x/post/1", "https://x/post/1", "https://x/post/1");
        ok("有原帖链接：改名后仍同组", RenameRules.sameGroupAfter(renamed, urls));

        // 情况B：无链接老记录（groupKey 走文件名前缀）—— 前缀全改成一样才不散
        List<String> noUrl = Arrays.asList("", "", "");
        ok("无链接：整组同前缀仍同组", RenameRules.sameGroupAfter(renamed, noUrl));
        List<String> mixed = new ArrayList<>(renamed);
        mixed.set(1, RenameRules.group(group.get(1), "别的名字")); // 单张改了不同名
        ok("无链接：组内一张改不同名会散组（所以必须整组改）",
                !RenameRules.sameGroupAfter(mixed, noUrl));

        // ---------- 5. 预填值 ----------
        eq("预填组前缀", RenameRules.groupPreset("多图/甜妹统治世界_photo3.jpg"), "甜妹统治世界");

        // ---------- 6. key 不受影响（改名只动 name，key 是独立字段）----------
        // RenameRules.single 只返回新文件名，不产出/改动 key；key 由 HistoryStore.rename 原样保留。
        // 这里断言：改名输出里不含 key 成分（url、清晰度标签都不该混进去）。
        String newName = RenameRules.single("甜妹统治世界_1080p.mp4", "旅游");
        ok("改名结果不含原帖链接", !newName.contains("url:") && !newName.contains("https"));
        eq("改后文件名", newName, "旅游.mp4");

        System.out.println();
        System.out.println("结果: " + pass + " PASS, " + fail + " FAIL");
        if (fail > 0) System.exit(1);
    }
}

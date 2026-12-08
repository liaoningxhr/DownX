import java.util.*;

/**
 * 键盘遮挡补偿算法的纯逻辑验证台（对应 MainActivity.askRename 里的 kbFix）。
 *
 * 真机上的实现：
 *   naturalBottom = sheet.getLocationOnScreen().y + sheet.getHeight() + kbOffset[0]
 *   beyond        = naturalBottom - vis.bottom
 *   want          = beyond > dp(4) ? beyond : 0
 *   if (want != kbOffset[0]) { kbOffset[0] = want; sheet.setTranslationY(-want); }
 *
 * 这里把 Android 的坐标系换成普通整数，验证三个不变量：
 *   1) 键盘弹出后不再遮挡：补偿后 sheet 底边 <= 可见区底边；
 *   2) 多帧收敛不抖动：连续帧 want 稳定，不会 0/键盘高度 来回跳；
 *   3) 键盘收起后归零：want 回到 0。
 * 另验证：系统自己已 ADJUST_RESIZE 好时不要重复补偿（want 保持 0）。
 */
public class KBFix {
    static int pass = 0, fail = 0;

    static void ok(boolean cond, String msg) {
        if (cond) { pass++; System.out.println("PASS " + msg); }
        else { fail++; System.out.println("FAIL " + msg); }
    }

    static final int DP4 = 4; // 对应 dp(4) 阈值

    /** 复刻真机算法：返回新的偏移量（>=0，代表向上抬的像素） */
    static int step(int sheetTop, int sheetH, int visBottom, int curOffset) {
        int naturalBottom = sheetTop + sheetH + curOffset; // loc 已含平移，加回已补偿量
        int beyond = naturalBottom - visBottom;
        return beyond > DP4 ? beyond : 0;
    }

    /** 模拟屏幕：sheet 贴底 = visBottom 无键盘时的底边；键盘弹出后 visBottom 上移 kbH */
    static class Screen {
        int screenBottom = 1400;   // 无键盘时可见区底边
        int sheetH = 260;          // sheet 高度
        int kbH = 0;               // 当前键盘高度
        int offset = 0;            // 已应用的补偿

        int visBottom() { return screenBottom - kbH; }
        int sheetTopRendered() { return screenBottom - sheetH - offset; } // 实际渲染 top（已含平移）

        /** 跑一帧，返回新的 offset */
        int frame() {
            int want = step(sheetTopRendered(), sheetH, visBottom(), offset);
            offset = want;
            return want;
        }
    }

    public static void main(String[] args) {
        System.out.println("=== kbfix 键盘遮挡补偿验证台 ===");

        // 不变量 1：键盘弹出 560px，补偿后不再遮挡
        Screen s = new Screen();
        s.kbH = 560;
        s.frame();
        ok(s.offset == 560, "键盘高 560 → 补偿 560（实测 " + s.offset + "）");
        int renderedBottom = s.sheetTopRendered() + s.sheetH;
        ok(renderedBottom <= s.visBottom(), "补偿后 sheet 底边 " + renderedBottom
                + " <= 可见区底边 " + s.visBottom() + "（不遮挡）");

        // 不变量 2：连续 20 帧稳定，不抖动（关键：loc 已含平移，必须加回 offset）
        Set<Integer> seen = new LinkedHashSet<>();
        for (int i = 0; i < 20; i++) seen.add(s.frame());
        ok(seen.size() == 1 && seen.contains(560),
                "连续 20 帧 offset 恒为 560，无 0/560 抖动（观测到 " + seen + "）");

        // 不变量 3：键盘收起 → 归零，sheet 回到底部
        s.kbH = 0;
        s.frame();
        ok(s.offset == 0, "键盘收起 → offset 归零（" + s.offset + "）");
        ok(s.sheetTopRendered() + s.sheetH == s.screenBottom, "sheet 回到屏幕底部");

        // 边界：系统已自行 adjustResize（键盘弹起但 visBottom 未变）→ 不重复补偿
        Screen t = new Screen();
        t.kbH = 560;
        // 模拟系统把可见区底边保持在原处（已适配，键盘不遮挡内容）
        int wantSystem = step(t.screenBottom - t.sheetH, t.sheetH, t.screenBottom, 0);
        ok(wantSystem == 0, "系统已适配时不重复补偿（want=" + wantSystem + "）");

        // 边界：键盘高度在阈值内（<=4dp）不补偿，避免软抖动
        int tiny = step(new Screen().screenBottom - 260, 260, new Screen().screenBottom - 3, 0);
        ok(tiny == 0, "3px 微小变化不触发补偿（want=" + tiny + "）");

        // 边界：键盘高度变化（输入法切换导致变高/变矮）能跟随
        s.kbH = 400;
        s.frame();
        ok(s.offset == 400, "键盘从 0 变 400 → offset 跟随到 400（" + s.offset + "）");
        s.kbH = 700;
        s.frame();
        ok(s.offset == 700, "键盘从 400 变 700 → offset 跟随到 700（" + s.offset + "）");

        System.out.println("=== 结果: " + pass + " PASS / " + fail + " FAIL ===");
        if (fail > 0) System.exit(1);
    }
}

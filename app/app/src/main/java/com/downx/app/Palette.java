package com.downx.app;

import android.content.Context;
import android.content.res.Resources;

/**
 * 当前主题下的语义色表。每次 Activity onCreate 调一次 refresh()，
 * 之后各处直接用静态字段，不用到处传 Context。
 *
 * 与 colors.xml / values-notnight/colors.xml 一一对应：
 * 暗色命中 values，浅色命中 values-notnight，媒体页（播放器/图片查看器）
 * 刻意保持黑底，不走这里。
 */
final class Palette {
    static int bg, card, card2, stroke;
    static int text, textDim, textFaint;
    static int accent, accentDeep;
    static int skeleton, ig, ok, warn;
    /** 图表/错误等固定色，浅色下也保持 */
    static final int WHITE = 0xFFFFFFFF;
    static final int BLACK = 0xFF000000;
    static final int TRANS = 0x00000000;
    static final int ERROR = 0xFFFF6B6B;
    static final int WARN_AMBER = 0xFFFFC86B;

    private Palette() { }

    static void refresh(Context c) {
        Resources r = c.getResources();
        bg = r.getColor(R.color.bg);
        card = r.getColor(R.color.card);
        card2 = r.getColor(R.color.card2);
        stroke = r.getColor(R.color.stroke);
        text = r.getColor(R.color.text);
        textDim = r.getColor(R.color.text_dim);
        textFaint = r.getColor(R.color.text_faint);
        accent = r.getColor(R.color.accent);
        accentDeep = r.getColor(R.color.accent_deep);
        skeleton = r.getColor(R.color.skeleton);
        ig = r.getColor(R.color.ig);
        ok = r.getColor(R.color.ok);
        warn = r.getColor(R.color.warn);
    }

    /** 带 alpha 的强调色（选中态半透明底） */
    static int accentAlpha(int alpha) {
        return (alpha << 24) | (accent & 0xFFFFFF);
    }

    /** 带 alpha 的前景文字色 */
    static int withAlpha(int color, int alpha) {
        return (alpha << 24) | (color & 0xFFFFFF);
    }
}

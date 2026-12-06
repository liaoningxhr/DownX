package com.downx.app;

import android.app.Application;
import android.content.res.Configuration;
import android.content.res.Resources;

/**
 * 全局主题注入：在 Application 层按用户档位覆盖 uiMode，
 * 让所有 Activity 的资源都走同一套明暗配色，不用改每个页面的 onCreate。
 *
 * 不用 AppCompat：项目是纯 Java 零依赖，平台自带的 uiMode + 资源限定符足够。
 * 双保险：整段 try-catch，任何异常都回落到原始配置（等于 1.1.2 的暗色现状）。
 */
public class App extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        applyTheme(this);
    }

    /** 切换主题后由 MainActivity 调用，立即重设全局配置再 recreate */
    static void applyTheme(android.content.Context c) {
        try {
            int mode = Prefs.themeMode(c);
            int ui;
            switch (mode) {
                case Prefs.THEME_LIGHT:
                    ui = Configuration.UI_MODE_NIGHT_NO;
                    break;
                case Prefs.THEME_DARK:
                    ui = Configuration.UI_MODE_NIGHT_YES;
                    break;
                default:
                    ui = 0; // 跟随系统：下面取系统当前 nightMask
                    break;
            }
            Resources res = c.getResources();
            if (mode == Prefs.THEME_FOLLOW) {
                // 从手动档切回跟随：把 uiMode 恢复成系统当前值，否则本次会话会停在旧档位
                ui = Resources.getSystem().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
                int cur = res.getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
                if (cur == ui) return;
            }
            Configuration cfg = new Configuration(res.getConfiguration());
            cfg.uiMode = (cfg.uiMode & ~Configuration.UI_MODE_NIGHT_MASK) | ui;
            res.updateConfiguration(cfg, res.getDisplayMetrics());
        } catch (Throwable ignored) {
            // 回落：原始配置就是暗色，不会比旧版更差
        }
    }

    /** 当前实际是否浅色（供按钮图标与状态栏判断） */
    static boolean isLight(android.content.Context c) {
        int mode = Prefs.themeMode(c);
        if (mode == Prefs.THEME_LIGHT) return true;
        if (mode == Prefs.THEME_DARK) return false;
        int mask = c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return mask == Configuration.UI_MODE_NIGHT_NO;
    }
}

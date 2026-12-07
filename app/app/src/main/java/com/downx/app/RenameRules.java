package com.downx.app;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 重命名的纯文件名变换规则（不碰 Android、不碰磁盘）。
 * 抽出来是为了让主机验证台能跑"真实代码"，而不是在测试里复刻一套规则。
 */
final class RenameRules {

    private static final Pattern PHOTO_TAIL = Pattern.compile("(?i)(_photo\\d+)$");
    private static final Pattern ILLEGAL = Pattern.compile("[\\\\/:*?\"<>|\r\n\t]");

    private RenameRules() { }

    /** 非法字符清洗，和 MainActivity.safeName 一套规矩 */
    static String clean(String s) {
        if (s == null) return "";
        String t = ILLEGAL.matcher(s.trim()).replaceAll("_");
        while (t.startsWith("_") || t.startsWith(".")) t = t.substring(1);
        while (t.endsWith("_") || t.endsWith(".")) t = t.substring(0, t.length() - 1);
        return t;
    }

    /** 拆文件名成 目录前缀 / 主名 / 扩展名 */
    static final class Parts {
        String dir = "";
        String base = "";
        String ext = "";
    }

    static Parts split(String name) {
        Parts p = new Parts();
        String s = name == null ? "" : name.trim();
        int slash = s.lastIndexOf('/');
        if (slash >= 0) {
            p.dir = s.substring(0, slash + 1);
            s = s.substring(slash + 1);
        }
        int dot = s.lastIndexOf('.');
        if (dot > 0) {
            p.ext = s.substring(dot);
            p.base = s.substring(0, dot);
        } else {
            p.base = s;
        }
        return p;
    }

    /** 单条改名：只换主名，目录/扩展名保留 */
    static String single(String oldName, String typed) {
        Parts p = split(oldName);
        String clean = clean(typed);
        if (clean.isEmpty()) return "";
        return p.dir + clean + p.ext;
    }

    /**
     * 多图组改名：换掉 _photoN 之前的前缀，保留 _photoN 后缀、目录、扩展名。
     * 组内每张都调一次，typed 相同 → 改完前缀一致，组不会散。
     */
    static String group(String oldName, String typed) {
        Parts p = split(oldName);
        String clean = clean(typed);
        if (clean.isEmpty()) return "";
        String tail = "";
        Matcher m = PHOTO_TAIL.matcher(p.base);
        if (m.find()) tail = m.group(1);
        return p.dir + clean + tail + p.ext;
    }

    /** 取组内当前前缀（给输入框预填） */
    static String groupPreset(String name) {
        return PhotoNaming.base(name);
    }

    /** 改名后是否仍归为同一组：按 PhotoNaming.groupKey 判定 */
    static boolean sameGroupAfter(List<String> newNames, List<String> pageUrls) {
        if (newNames.isEmpty()) return true;
        String key = PhotoNaming.groupKey(
                pageUrls == null || pageUrls.isEmpty() ? "" : pageUrls.get(0), newNames.get(0));
        for (int i = 1; i < newNames.size(); i++) {
            String u = pageUrls == null ? "" : (i < pageUrls.size() ? pageUrls.get(i) : "");
            if (!key.equals(PhotoNaming.groupKey(u, newNames.get(i)))) return false;
        }
        return true;
    }
}

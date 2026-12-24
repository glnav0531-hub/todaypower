package com.todaypower.widget;

/** 小组件的 6 套配色。 */
public final class Themes {
    private Themes() {}

    public static final String[] NAMES = {
            "深蓝（默认）", "墨黑", "浅白", "森林绿", "暗夜紫", "暖阳橙"
    };

    static final int[] BG = {
            R.drawable.widget_bg,
            R.drawable.widget_bg_black,
            R.drawable.widget_bg_light,
            R.drawable.widget_bg_green,
            R.drawable.widget_bg_purple,
            R.drawable.widget_bg_orange
    };

    /** 主文字（大数字、标题） */
    static final int[] PRIMARY = {
            0xFFF8FAFC, 0xFFFFFFFF, 0xFF0F172A, 0xFFF0FDF4, 0xFFF5F3FF, 0xFFFFF7ED
    };

    /** 次要文字（单位、月累计、日期） */
    static final int[] SECONDARY = {
            0xFF94A3B8, 0xFFA3A3A3, 0xFF64748B, 0xFFA7F3D0, 0xFFC4B5FD, 0xFFFDBA74
    };

    /** 更淡的辅助文字（更新时间、失败提示） */
    static final int[] DIM = {
            0xFF64748B, 0xFF737373, 0xFF94A3B8, 0xFF6EE7B7, 0xFFA78BFA, 0xFFFB923C
    };

    /** 强调色（位置、刷新按钮） */
    static final int[] ACCENT = {
            0xFF38BDF8, 0xFF22D3EE, 0xFF0284C7, 0xFFFDE68A, 0xFFF0ABFC, 0xFFFDE68A
    };

    /** 余额文字色（偏暖，和强调色区分） */
    static final int[] MONEY = {
            0xFFFBBF24, 0xFFFACC15, 0xFFB45309, 0xFFFDE68A, 0xFFF0ABFC, 0xFFFDE68A
    };

    public static int normalize(int idx) {
        return (idx < 0 || idx >= NAMES.length) ? 0 : idx;
    }

    static int bg(int idx) { return BG[normalize(idx)]; }
    static int primary(int idx) { return PRIMARY[normalize(idx)]; }
    static int secondary(int idx) { return SECONDARY[normalize(idx)]; }
    static int dim(int idx) { return DIM[normalize(idx)]; }
    static int accent(int idx) { return ACCENT[normalize(idx)]; }
    static int money(int idx) { return MONEY[normalize(idx)]; }
}

package com.wakeforge.alarm;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.os.Build;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Small dependency-free view kit for WakeForge's dark user interface. */
public final class Ui {
    public static final int BG = Color.rgb(8, 14, 25);
    public static final int CARD = Color.rgb(19, 28, 44);
    public static final int CARD_LIGHT = Color.rgb(29, 41, 60);
    public static final int LIME = Color.rgb(185, 248, 121);
    public static final int TEXT = Color.rgb(244, 248, 255);
    public static final int MUTED = Color.rgb(151, 166, 186);
    public static final int EDGE = Color.rgb(46, 61, 79);
    private Ui() {}

    public static int dp(Context ctx, float px) {
        return Math.round(px * ctx.getResources().getDisplayMetrics().density);
    }

    public static GradientDrawable shape(Context c, int fill, int radius) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fill);
        gd.setCornerRadius(dp(c, radius));
        return gd;
    }

    public static GradientDrawable outlined(Context c, int fill, int radius, int stroke) {
        GradientDrawable gd = shape(c, fill, radius);
        gd.setStroke(dp(c, 1), stroke);
        return gd;
    }

    public static GradientDrawable hero(Context c) {
        GradientDrawable gd = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{Color.rgb(40, 58, 69), Color.rgb(30, 53, 58), Color.rgb(29, 39, 63)});
        gd.setCornerRadius(dp(c, 26));
        gd.setStroke(dp(c, 1), Color.rgb(66, 93, 91));
        return gd;
    }

    public static TextView text(Context c, String s, int size, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextColor(color);
        t.setTextSize(size);
        t.setFontFeatureSettings("kern");
        t.setTypeface(Typeface.create(bold ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setIncludeFontPadding(false);
        return t;
    }

    public static LinearLayout column(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static LinearLayout.LayoutParams lp(Context c, int w, int h, int top, int bottom) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                w < 0 ? w : dp(c, w), h < 0 ? h : dp(c, h));
        p.topMargin = dp(c, top);
        p.bottomMargin = dp(c, bottom);
        return p;
    }

    public static LinearLayout.LayoutParams weight(Context c, float weight) {
        return new LinearLayout.LayoutParams(0, -2, weight);
    }

    public static TextView pill(Context c, String value, boolean active) {
        TextView view = text(c, value, 13, active ? BG : TEXT, true);
        view.setGravity(Gravity.CENTER);
        view.setPadding(dp(c, 13), dp(c, 11), dp(c, 13), dp(c, 11));
        view.setBackground(outlined(c, active ? LIME : CARD_LIGHT, 14,
                active ? LIME : EDGE));
        view.setClickable(true);
        return view;
    }

    public static TextView button(Context c, String value, boolean primary) {
        TextView view = text(c, value, 15, primary ? BG : TEXT, true);
        view.setGravity(Gravity.CENTER);
        view.setPadding(dp(c, 16), dp(c, 17), dp(c, 16), dp(c, 17));
        view.setBackground(outlined(c, primary ? LIME : CARD_LIGHT, 16,
            primary ? LIME : EDGE));
        view.setClickable(true);
        view.setElevation(dp(c, 2));
        return view;
    }

    /** Android 15+ enforces edge-to-edge; keep controls clear of system bars. */
    public static void applyInsets(View root) {
        if (Build.VERSION.SDK_INT >= 35) {
            root.setOnApplyWindowInsetsListener((v, insets) -> {
                android.graphics.Insets sys = insets.getInsets(WindowInsets.Type.systemBars());
                v.setPadding(sys.left, sys.top, sys.right, sys.bottom);
                return insets;
            });
        }
    }

    public static View space(Context c, int height) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(c, height)));
        return v;
    }

    public static String time(Context c, int hour, int minute) {
        java.util.Calendar cal = java.util.Calendar.getInstance();
        cal.set(java.util.Calendar.HOUR_OF_DAY, hour);
        cal.set(java.util.Calendar.MINUTE, minute);
        return new java.text.SimpleDateFormat("hh:mm", java.util.Locale.getDefault())
            .format(cal.getTime());
    }

    public static String ampm(int hour) { return hour < 12 ? "AM" : "PM"; }

    public static String days(int mask) {
        if (mask == 0) return "One time";
        if (mask == 127) return "Every day";
        int weekdays = (1<<1)|(1<<2)|(1<<3)|(1<<4)|(1<<5);
        if (mask == weekdays) return "Weekdays";
        if (mask == ((1<<0)|(1<<6))) return "Weekends";
        String[] names = {"Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"};
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < names.length; i++) {
            if ((mask & (1 << i)) == 0) continue;
            if (b.length() > 0) b.append(" · ");
            b.append(names[i]);
        }
        return b.toString();
    }
}

package com.tabadel.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.View;

final class Ui {

    static final int BG = Color.parseColor("#05070E");
    static final int SURFACE = Color.parseColor("#0B1222");
    static final int SURFACE_2 = Color.parseColor("#101A31");
    static final int HAIRLINE = Color.parseColor("#1A2338");
    static final int TEXT = Color.parseColor("#EDF1FB");
    static final int DIM = Color.parseColor("#8B94A9");
    static final int BLUE = Color.parseColor("#3F6BFF");
    static final int VIOLET = Color.parseColor("#7C5BFF");
    static final int GOLD = Color.parseColor("#FFC24B");

    private static Typeface regular;
    private static Typeface bold;

    private Ui() { }

    static Typeface regular(Context c) {
        if (regular == null) {
            try { regular = Typeface.createFromAsset(c.getAssets(), "alexandria.ttf"); }
            catch (Exception e) { regular = Typeface.SANS_SERIF; }
        }
        return regular;
    }

    static Typeface bold(Context c) {
        if (bold == null) bold = Typeface.create(regular(c), Typeface.BOLD);
        return bold;
    }


    /** Arabic-Indic digits, as he writes numbers in the interface. */
    static String digits(String value) {
        StringBuilder b = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            b.append(ch >= '0' && ch <= '9' ? (char) ('\u0660' + (ch - '0')) : ch);
        }
        return b.toString();
    }

    static String digits(int n) { return digits(String.valueOf(n)); }

    /** A rating with the Arabic decimal separator, so 5.0 never collapses to 50. */
    static String rating(double value) {
        String s = String.format(java.util.Locale.US, "%.1f", value);
        return digits(s.replace('.', '\u066B'));
    }

    /** Arabic agreement for a count: one, two, three-to-ten, eleven and up. */
    static String count(int n, String one, String two, String few, String many) {
        if (n == 0) return "مفيش";
        if (n == 1) return one;
        if (n == 2) return two;
        if (n >= 3 && n <= 10) return digits(n) + " " + few;
        return digits(n) + " " + many;
    }

    static int dp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics()));
    }

    static GradientDrawable card(Context c, float radius, int top, int bottom) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{ top, bottom });
        g.setCornerRadius(dp(c, radius));
        g.setStroke(Math.max(1, dp(c, 1)), HAIRLINE);
        return g;
    }

    static GradientDrawable solid(Context c, int color, float radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(c, radius));
        return g;
    }

    static GradientDrawable accent(Context c, float radius) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{ BLUE, VIOLET });
        g.setCornerRadius(dp(c, radius));
        return g;
    }

    /** The TABADEL mark: two arcs chasing each other around a still centre. */
    static class Mark extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        Mark(Context c) { super(c); p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND); }

        @Override protected void onDraw(Canvas canvas) {
            float w = getWidth(), h = getHeight();
            float size = Math.min(w, h);
            float cx = w / 2f, cy = h / 2f;
            float r = size * 0.36f;
            p.setStrokeWidth(size * 0.155f);
            RectF box = new RectF(cx - r, cy - r, cx + r, cy + r);

            p.setShader(null);
            p.setColor(BLUE);
            canvas.drawArc(box, 96f, 148f, false, p);
            p.setColor(VIOLET);
            canvas.drawArc(box, 276f, 148f, false, p);

            p.setStyle(Paint.Style.FILL);
            p.setColor(BLUE);
            Path head = new Path();
            head.moveTo(cx - r * 0.06f, cy + r * 1.02f);
            head.lineTo(cx - r * 0.30f, cy + r * 0.86f);
            head.lineTo(cx - r * 0.02f, cy + r * 0.74f);
            head.close();
            canvas.drawPath(head, p);
            p.setColor(VIOLET);
            Path head2 = new Path();
            head2.moveTo(cx + r * 0.06f, cy - r * 1.02f);
            head2.lineTo(cx + r * 0.30f, cy - r * 0.86f);
            head2.lineTo(cx + r * 0.02f, cy - r * 0.74f);
            head2.close();
            canvas.drawPath(head2, p);

            p.setColor(TEXT);
            canvas.drawCircle(cx, cy, size * 0.085f, p);
            p.setStyle(Paint.Style.STROKE);
        }
    }

    /** Small line icons for the tab bar. */
    static class Icon extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int kind = 0;
        private int color = DIM;

        Icon(Context c) { super(c); p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND); }

        void set(int kind, int color) { this.kind = kind; this.color = color; invalidate(); }

        @Override protected void onDraw(Canvas canvas) {
            float w = getWidth(), h = getHeight();
            float s = Math.min(w, h);
            float cx = w / 2f, cy = h / 2f;
            p.setColor(color);
            p.setStrokeWidth(s * 0.085f);
            Path path = new Path();
            if (kind == 0) {
                path.moveTo(cx - s * 0.26f, cy + s * 0.02f);
                path.lineTo(cx, cy - s * 0.24f);
                path.lineTo(cx + s * 0.26f, cy + s * 0.02f);
                path.moveTo(cx - s * 0.19f, cy + s * 0.03f);
                path.lineTo(cx - s * 0.19f, cy + s * 0.25f);
                path.lineTo(cx + s * 0.19f, cy + s * 0.25f);
                path.lineTo(cx + s * 0.19f, cy + s * 0.03f);
                canvas.drawPath(path, p);
            } else if (kind == 1) {
                canvas.drawCircle(cx, cy, s * 0.26f, p);
                path.moveTo(cx - s * 0.06f, cy - s * 0.09f);
                path.lineTo(cx + s * 0.11f, cy + s * 0.11f);
                path.moveTo(cx + s * 0.11f, cy + s * 0.11f);
                path.lineTo(cx - s * 0.02f, cy - s * 0.02f);
                canvas.drawPath(path, p);
            } else {
                canvas.drawCircle(cx, cy - s * 0.12f, s * 0.11f, p);
                RectF body = new RectF(cx - s * 0.2f, cy - s * 0.02f, cx + s * 0.2f, cy + s * 0.3f);
                canvas.drawArc(body, 180f, 180f, false, p);
            }
        }
    }

    static Shader glow(Context c, int width) {
        return new LinearGradient(0, 0, width, Ui.dp(c, 220), new int[]{ Color.parseColor("#14203C"), BG }, new float[]{ 0f, 1f }, Shader.TileMode.CLAMP);
    }
}

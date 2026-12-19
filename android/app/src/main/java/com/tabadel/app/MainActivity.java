package com.tabadel.app;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {

    private static final int BG = Color.parseColor("#05070E");
    private static final int CARD = Color.parseColor("#0E1424");
    private static final int LINE = Color.parseColor("#1B2338");
    private static final int TEXT = Color.parseColor("#EDF1FB");
    private static final int DIM = Color.parseColor("#8A93A8");

    private final ExecutorService pool = Executors.newSingleThreadExecutor();
    private FrameLayout body;
    private LinearLayout nav;
    private String tab = "home";
    private JSONObject profile;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Window w = getWindow();
        w.setStatusBarColor(BG);
        w.setNavigationBarColor(BG);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);

        body = new FrameLayout(this);
        root.addView(body, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setBackgroundColor(Color.parseColor("#0A0F1F"));
        nav.setPadding(dp(6), dp(8), dp(6), dp(10));
        root.addView(nav, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        setContentView(root);

        if (Api.token(this) == null) {
            nav.setVisibility(View.GONE);
            showAuth();
        } else {
            loadProfile();
        }
    }

    private int dp(int v) { return Math.round(getResources().getDisplayMetrics().density * v); }

    private TextView label(String text, float size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setLineSpacing(dp(3), 1f);
        return t;
    }

    private LinearLayout card() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable g = new GradientDrawable();
        g.setColor(CARD);
        g.setCornerRadius(dp(18));
        g.setStroke(dp(1), LINE);
        l.setBackground(g);
        l.setPadding(dp(16), dp(16), dp(16), dp(16));
        return l;
    }

    private LinearLayout.LayoutParams gap(int top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(top);
        return p;
    }

    private ScrollView page() {
        ScrollView s = new ScrollView(this);
        s.setFillViewport(true);
        LinearLayout inner = new LinearLayout(this);
        inner.setOrientation(LinearLayout.VERTICAL);
        inner.setPadding(dp(16), dp(20), dp(16), dp(24));
        s.addView(inner);
        return s;
    }

    private LinearLayout innerOf(ScrollView s) { return (LinearLayout) s.getChildAt(0); }

    private void setPage(View v) {
        body.removeAllViews();
        body.addView(v, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private void toast(String msg) {
        android.widget.Toast.makeText(this, msg, android.widget.Toast.LENGTH_LONG).show();
    }

    private void showAuth() {
        ScrollView s = page();
        LinearLayout l = innerOf(s);

        TextView mark = label("تبادل", 34, TEXT, true);
        mark.setGravity(Gravity.CENTER);
        l.addView(mark);
        TextView sub = label("تعلّم حاجة. علّم حاجة.", 14, DIM, false);
        sub.setGravity(Gravity.CENTER);
        l.addView(sub, gap(6));

        LinearLayout box = card();
        box.addView(label("تسجيل الدخول", 17, TEXT, true));
        box.addView(label("أهلاً بيك تاني.", 13, DIM, false), gap(4));

        final EditText email = new EditText(this);
        email.setHint("البريد الإلكتروني");
        email.setInputType(InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        email.setTextColor(TEXT);
        email.setHintTextColor(DIM);
        box.addView(email, gap(14));

        final EditText pass = new EditText(this);
        pass.setHint("كلمة المرور");
        pass.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        pass.setTextColor(TEXT);
        pass.setHintTextColor(DIM);
        box.addView(pass, gap(8));

        final TextView err = label("", 12.5f, Color.parseColor("#FF7B7B"), false);
        box.addView(err, gap(6));

        final Button go = new Button(this);
        go.setText("دخول");
        go.setTextColor(Color.WHITE);
        go.setAllCaps(false);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{ Color.parseColor("#3F6BFF"), Color.parseColor("#7C5BFF") });
        bg.setCornerRadius(dp(14));
        go.setBackground(bg);
        box.addView(go, gap(10));

        go.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                final String e = email.getText().toString().trim();
                final String p = pass.getText().toString();
                if (e.length() < 3 || p.length() < 6) { err.setText("اكتب البريد وكلمة المرور."); return; }
                go.setEnabled(false);
                go.setText("لحظة…");
                pool.execute(new Runnable() {
                    @Override public void run() {
                        try {
                            final JSONObject session = Api.signIn(e, p);
                            Api.saveSession(MainActivity.this, session);
                            runOnUiThread(new Runnable() {
                                @Override public void run() { loadProfile(); }
                            });
                        } catch (final Exception ex) {
                            runOnUiThread(new Runnable() {
                                @Override public void run() {
                                    go.setEnabled(true);
                                    go.setText("دخول");
                                    err.setText("البريد أو كلمة المرور مش صح.");
                                }
                            });
                        }
                    }
                });
            }
        });

        l.addView(box, gap(22));
        TextView foot = label("لما تدخل، الإشعارات والتبادلات كلها في مكان واحد.", 12, DIM, false);
        foot.setGravity(Gravity.CENTER);
        l.addView(foot, gap(18));

        setPage(s);
    }

    private void loadProfile() {
        final String uid = Api.userId(this);
        pool.execute(new Runnable() {
            @Override public void run() {
                try {
                    String raw = Api.get(MainActivity.this, "/rest/v1/profiles?select=full_name,bio,city,rating_avg,rating_count,completed_exchanges,is_admin&id=eq." + uid);
                    JSONArray arr = new JSONArray(raw);
                    profile = arr.length() > 0 ? arr.getJSONObject(0) : new JSONObject();
                    runOnUiThread(new Runnable() {
                        @Override public void run() { buildNav(); showTab("home"); }
                    });
                } catch (final Exception ex) {
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            Api.clear(MainActivity.this);
                            showAuth();
                            toast("انتهت الجلسة، سجّل الدخول تاني.");
                        }
                    });
                }
            }
        });
    }

    private void buildNav() {
        nav.removeAllViews();
        nav.setVisibility(View.VISIBLE);
        String[][] items = { { "home", "الرئيسية" }, { "browse", "استكشف" }, { "me", "حسابي" } };
        for (final String[] it : items) {
            final TextView t = label(it[1], 13, DIM, false);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, dp(10), 0, dp(10));
            t.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { showTab(it[0]); }
            });
            nav.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
    }

    private void showTab(String which) {
        tab = which;
        for (int i = 0; i < nav.getChildCount(); i++) {
            TextView t = (TextView) nav.getChildAt(i);
            boolean on = (i == 0 && "home".equals(which)) || (i == 1 && "browse".equals(which)) || (i == 2 && "me".equals(which));
            t.setTextColor(on ? TEXT : DIM);
            t.setTypeface(on ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        }
        if ("home".equals(which)) showHome();
        else if ("browse".equals(which)) showBrowse();
        else showMe();
    }

    private String name() {
        String n = profile == null ? null : profile.optString("full_name", null);
        return (n == null || n.length() == 0) ? "صاحبك" : n;
    }

    private void showHome() {
        ScrollView s = page();
        LinearLayout l = innerOf(s);

        l.addView(label("أهلاً " + name(), 22, TEXT, true));
        l.addView(label("تعلّم حاجة. علّم حاجة.", 13, DIM, false), gap(4));

        final LinearLayout stats = new LinearLayout(this);
        stats.setOrientation(LinearLayout.HORIZONTAL);
        l.addView(stats, gap(16));
        stats.addView(statBox("عروضي", "…"), weightParams());
        stats.addView(statBox("طلباتي", "…"), weightParams());
        stats.addView(statBox("تبادلات", "…"), weightParams());

        l.addView(label("أحدث العروض", 16, TEXT, true), gap(24));
        final LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        l.addView(list, gap(10));
        list.addView(label("بنجيب اللي متاح…", 13, DIM, false));

        setPage(s);

        final String uid = Api.userId(this);
        pool.execute(new Runnable() {
            @Override public void run() {
                int offers = 0, requests = 0, exchanges = 0;
                JSONArray feed = new JSONArray();
                try { offers = new JSONArray(Api.get(MainActivity.this, "/rest/v1/offers?select=id&user_id=eq." + uid + "&is_active=is.true")).length(); } catch (Exception ignored) { }
                try { requests = new JSONArray(Api.get(MainActivity.this, "/rest/v1/learning_requests?select=id&user_id=eq." + uid + "&is_active=is.true")).length(); } catch (Exception ignored) { }
                try { exchanges = new JSONArray(Api.get(MainActivity.this, "/rest/v1/exchange_participants?select=exchange_id&user_id=eq." + uid)).length(); } catch (Exception ignored) { }
                try {
                    feed = new JSONArray(Api.get(MainActivity.this, "/rest/v1/offers?select=subject_label,topic_label,profiles!offers_user_id_fkey(full_name,rating_avg)&is_active=is.true&user_id=neq." + uid + "&order=created_at.desc&limit=4"));
                } catch (Exception ignored) { }

                final int fo = offers, fr = requests, fe = exchanges;
                final JSONArray ff = feed;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        setStat(stats, 0, String.valueOf(fo));
                        setStat(stats, 1, String.valueOf(fr));
                        setStat(stats, 2, String.valueOf(fe));
                        list.removeAllViews();
                        if (ff.length() == 0) {
                            list.addView(label("مفيش عروض من حد تاني لسه.", 13, DIM, false));
                            return;
                        }
                        for (int i = 0; i < ff.length(); i++) {
                            try {
                                JSONObject o = ff.getJSONObject(i);
                                LinearLayout row = card();
                                row.addView(label(o.optString("subject_label", "عرض"), 15, TEXT, true));
                                String topic = o.optString("topic_label", "");
                                if (topic.length() > 0) row.addView(label(topic, 13, DIM, false), gap(4));
                                JSONObject p = o.optJSONObject("profiles");
                                String who = p == null ? "" : p.optString("full_name", "");
                                double rating = p == null ? 0 : p.optDouble("rating_avg", 0);
                                String meta = who + (rating > 0 ? "  ·  " + String.format(java.util.Locale.US, "%.1f", rating) : "");
                                row.addView(label(meta, 12, DIM, false), gap(8));
                                list.addView(row, gap(10));
                            } catch (Exception ignored) { }
                        }
                    }
                });
            }
        });
    }

    private LinearLayout.LayoutParams weightParams() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        p.setMarginEnd(dp(6));
        p.setMarginStart(dp(6));
        return p;
    }

    private LinearLayout statBox(String title, String value) {
        LinearLayout l = card();
        l.addView(label(value, 20, TEXT, true));
        l.addView(label(title, 12, DIM, false), gap(2));
        return l;
    }

    private void setStat(LinearLayout stats, int index, String value) {
        LinearLayout box = (LinearLayout) stats.getChildAt(index);
        ((TextView) box.getChildAt(0)).setText(value);
    }

    private void showBrowse() {
        ScrollView s = page();
        LinearLayout l = innerOf(s);
        l.addView(label("استكشف", 22, TEXT, true));
        l.addView(label("كل العروض المفتوحة على المنصة.", 13, DIM, false), gap(4));
        final LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        l.addView(list, gap(16));
        list.addView(label("بنجيب العروض…", 13, DIM, false));
        setPage(s);

        final String uid = Api.userId(this);
        pool.execute(new Runnable() {
            @Override public void run() {
                JSONArray arr = new JSONArray();
                String error = null;
                try {
                    arr = new JSONArray(Api.get(MainActivity.this, "/rest/v1/offers?select=subject_label,topic_label,profiles!offers_user_id_fkey(full_name,rating_avg,rating_count)&is_active=is.true&user_id=neq." + uid + "&order=created_at.desc&limit=30"));
                } catch (Exception e) { error = e.getMessage(); }
                final JSONArray fa = arr;
                final String fe = error;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        list.removeAllViews();
                        if (fe != null) { list.addView(label("مش قادرين نجيب العروض دلوقتي.", 13, DIM, false)); return; }
                        if (fa.length() == 0) { list.addView(label("مفيش عروض لسه.", 13, DIM, false)); return; }
                        for (int i = 0; i < fa.length(); i++) {
                            try {
                                JSONObject o = fa.getJSONObject(i);
                                LinearLayout row = card();
                                row.addView(label(o.optString("subject_label", "عرض"), 15, TEXT, true));
                                String topic = o.optString("topic_label", "");
                                if (topic.length() > 0) row.addView(label(topic, 13, DIM, false), gap(4));
                                JSONObject p = o.optJSONObject("profiles");
                                String who = p == null ? "" : p.optString("full_name", "");
                                int rc = p == null ? 0 : p.optInt("rating_count", 0);
                                double rating = p == null ? 0 : p.optDouble("rating_avg", 0);
                                String meta = who + (rc > 0 ? "  ·  " + String.format(java.util.Locale.US, "%.1f", rating) + " (" + rc + ")" : "  ·  جديد");
                                row.addView(label(meta, 12, DIM, false), gap(8));
                                list.addView(row, gap(10));
                            } catch (Exception ignored) { }
                        }
                    }
                });
            }
        });
    }

    private void showMe() {
        ScrollView s = page();
        LinearLayout l = innerOf(s);
        l.addView(label("حسابي", 22, TEXT, true));

        LinearLayout box = card();
        box.addView(label(name(), 18, TEXT, true), gap(6));
        String city = profile == null ? "" : profile.optString("city", "");
        if (city.length() > 0) box.addView(label(city, 12.5f, DIM, false), gap(2));
        int rc = profile == null ? 0 : profile.optInt("rating_count", 0);
        double rating = profile == null ? 0 : profile.optDouble("rating_avg", 0);
        String ratingText = rc > 0 ? String.format(java.util.Locale.US, "%.1f", rating) + " من 5  ·  " + rc + " تقييم" : "لسه مفيش تقييمات";
        box.addView(label(ratingText, 13, DIM, false), gap(8));
        box.addView(label("تبادلات مكتملة: " + (profile == null ? 0 : profile.optInt("completed_exchanges", 0)), 13, DIM, false), gap(4));
        String bio = profile == null ? "" : profile.optString("bio", "");
        if (bio.length() > 0) box.addView(label(bio, 13, TEXT, false), gap(10));
        l.addView(box, gap(16));

        Button out = new Button(this);
        out.setText("خروج");
        out.setAllCaps(false);
        out.setTextColor(TEXT);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#131A2B"));
        bg.setCornerRadius(dp(14));
        bg.setStroke(dp(1), LINE);
        out.setBackground(bg);
        out.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Api.clear(MainActivity.this);
                nav.setVisibility(View.GONE);
                showAuth();
            }
        });
        l.addView(out, gap(18));

        TextView foot = label("تبادل — منصة تبادل المعرفة بين الطلاب.", 11.5f, DIM, false);
        foot.setGravity(Gravity.CENTER);
        l.addView(foot, gap(22));

        setPage(s);
    }

    @Override
    public void onBackPressed() {
        if (!"home".equals(tab) && Api.token(this) != null) { showTab("home"); return; }
        super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        pool.shutdownNow();
        super.onDestroy();
    }
}

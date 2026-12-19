package com.tabadel.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.view.inputmethod.EditorInfo;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {

    private final ExecutorService pool = Executors.newSingleThreadExecutor();
    private FrameLayout body;
    private LinearLayout nav;
    private String tab = "home";
    private JSONObject profile;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Window w = getWindow();
        w.setStatusBarColor(Ui.BG);
        w.setNavigationBarColor(Color.parseColor("#070C18"));
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.BG);

        body = new FrameLayout(this);
        body.setBackgroundColor(Ui.BG);
        root.addView(body, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setBackgroundColor(Color.parseColor("#070C18"));
        nav.setPadding(dp(10), dp(8), dp(10), dp(10));
        root.addView(nav, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        setContentView(root);

        if (Api.token(this) == null) {
            nav.setVisibility(View.GONE);
            showAuth();
        } else {
            loadProfile();
        }
    }

    // ---------------------------------------------------------------- helpers

    private int dp(float v) { return Ui.dp(this, v); }

    private TextView t(String text, float sp, int color, boolean bold) {
        TextView v = new TextView(this);
        v.setText(text);
        v.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        v.setTextColor(color);
        v.setTypeface(bold ? Ui.bold(this) : Ui.regular(this));
        v.setLineSpacing(dp(4), 1f);
        return v;
    }

    private LinearLayout card(float radius) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackground(Ui.card(this, radius, Ui.SURFACE_2, Ui.SURFACE));
        l.setPadding(dp(18), dp(18), dp(18), dp(18));
        return l;
    }

    private LinearLayout.LayoutParams top(int v) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(v);
        return p;
    }

    private LinearLayout.LayoutParams topWeight(int v, float weight) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, weight);
        p.topMargin = dp(v);
        return p;
    }

    private LinearLayout page(FrameLayout holder) {
        ScrollView s = new ScrollView(this);
        s.setFillViewport(true);
        s.setVerticalScrollBarEnabled(false);
        LinearLayout inner = new LinearLayout(this);
        inner.setOrientation(LinearLayout.VERTICAL);
        inner.setPadding(dp(20), dp(26), dp(20), dp(28));
        s.addView(inner);
        holder.addView(s, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return inner;
    }

    private void setPage(View v) {
        body.removeAllViews();
        body.addView(v, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private void toast(String msg) { android.widget.Toast.makeText(this, msg, android.widget.Toast.LENGTH_LONG).show(); }

    private LinearLayout brandRow(int size) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        Ui.Mark mark = new Ui.Mark(this);
        row.addView(mark, new LinearLayout.LayoutParams(dp(size), dp(size)));
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView name = t("تبادل", 15, Ui.TEXT, true);
        TextView latin = t("TABADEL", 7.5f, Ui.DIM, false);
        latin.setLetterSpacing(0.32f);
        col.addView(name);
        col.addView(latin);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMarginStart(dp(10));
        row.addView(col, lp);
        return row;
    }

    private View divider(int heightDp) {
        View v = new View(this);
        v.setBackgroundColor(Ui.HAIRLINE);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(heightDp)));
        p.topMargin = dp(14);
        p.bottomMargin = dp(14);
        v.setLayoutParams(p);
        return v;
    }

    private TextView pill(String text) {
        TextView v = t(text, 11.5f, Color.parseColor("#9DB4FF"), false);
        v.setBackground(Ui.solid(this, Color.parseColor("#141F3C"), 9));
        v.setPadding(dp(10), dp(5), dp(10), dp(5));
        return v;
    }

    private View avatar(String name, int size) {
        String initial = "؟";
        if (name != null) {
            for (int i = 0; i < name.length(); i++) {
                char ch = name.charAt(i);
                if (Character.isLetter(ch)) { initial = String.valueOf(ch); break; }
            }
        }
        TextView v = t(initial, size * 0.42f, Ui.TEXT, true);
        v.setGravity(Gravity.CENTER);
        v.setBackground(Ui.accent(this, size));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(size), dp(size));
        v.setLayoutParams(p);
        return v;
    }

    // ------------------------------------------------------------------- auth

    private static final String[] COUNTRIES = {
            "مصر", "السعودية", "الإمارات", "الأردن", "الكويت", "قطر", "عمان", "البحرين", "العراق",
            "سوريا", "لبنان", "فلسطين", "السودان", "ليبيا", "تونس", "الجزائر", "المغرب", "اليمن", "تركيا", "أخرى"
    };

    private void authHeader(LinearLayout l) {
        Ui.Mark mark = new Ui.Mark(this);
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(dp(78), dp(78));
        mp.gravity = Gravity.CENTER_HORIZONTAL;
        l.addView(mark, mp);

        TextView name = t("تبادل", 29, Ui.TEXT, true);
        name.setGravity(Gravity.CENTER);
        l.addView(name, top(12));

        TextView latin = t("TABADEL", 9, Ui.DIM, false);
        latin.setGravity(Gravity.CENTER);
        latin.setLetterSpacing(0.34f);
        l.addView(latin, top(4));
    }

    private TextView linkLine(String prefix, String link, View.OnClickListener onClick) {
        TextView v = new TextView(this);
        android.text.SpannableString text = new android.text.SpannableString(prefix + " " + link);
        int start = prefix.length() + 1;
        text.setSpan(new android.text.style.ForegroundColorSpan(Ui.BLUE), start, text.length(), 0);
        text.setSpan(new android.text.style.StyleSpan(Typeface.BOLD), start, text.length(), 0);
        v.setText(text);
        v.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        v.setTextColor(Ui.DIM);
        v.setTypeface(Ui.regular(this));
        v.setGravity(Gravity.CENTER);
        v.setPadding(dp(8), dp(8), dp(8), dp(8));
        v.setOnClickListener(onClick);
        return v;
    }

    private void showAuth() {
        FrameLayout holder = new FrameLayout(this);
        LinearLayout l = page(holder);
        authHeader(l);

        LinearLayout box = card(24);
        box.addView(t("تسجيل الدخول", 17, Ui.TEXT, true));
        box.addView(t("ادخل بحسابك، أو اعمل حساب جديد.", 12.5f, Ui.DIM, false), top(4));

        box.addView(t("البريد الإلكتروني", 11.5f, Ui.DIM, false), top(18));
        final EditText email = field("name@example.com", false);
        box.addView(email, top(6));

        box.addView(t("كلمة المرور", 11.5f, Ui.DIM, false), top(14));
        final EditText pass = field("••••••••", true);
        box.addView(pass, top(6));

        final TextView err = t("", 12, Color.parseColor("#FF8080"), false);
        err.setHeight(dp(20));
        err.setGravity(Gravity.CENTER_VERTICAL);
        box.addView(err, top(8));

        final Button go = new Button(this);
        go.setText("دخول");
        go.setAllCaps(false);
        go.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        go.setTextColor(Color.WHITE);
        go.setTypeface(Ui.bold(this));
        go.setBackground(Ui.accent(this, 16));
        box.addView(go, top(12));

        l.addView(box, top(26));
        l.addView(linkLine("معندكش حساب؟", "حساب جديد", new View.OnClickListener() {
            @Override public void onClick(View v) { showSignup(); }
        }), top(14));

        TextView foot = t("منصة تبادل المعرفة بين الطلاب", 11, Ui.DIM, false);
        foot.setGravity(Gravity.CENTER);
        l.addView(foot, top(18));

        pass.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override public boolean onEditorAction(TextView v, int actionId, android.view.KeyEvent event) {
                if (actionId == EditorInfo.IME_ACTION_DONE || actionId == EditorInfo.IME_ACTION_GO) {
                    go.performClick();
                    return true;
                }
                return false;
            }
        });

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
                            Api.saveSession(MainActivity.this, Api.signIn(e, p));
                            runOnUiThread(new Runnable() { @Override public void run() { loadProfile(); } });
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

        setPage(holder);
        email.requestFocus();
        email.post(new Runnable() {
            @Override public void run() { email.requestFocus(); }
        });
    }

    private void showSignup() {
        FrameLayout holder = new FrameLayout(this);
        LinearLayout l = page(holder);
        authHeader(l);

        LinearLayout box = card(24);
        box.addView(t("حساب جديد", 17, Ui.TEXT, true));
        box.addView(t("دقيقة واحدة وتكون جوّه.", 12.5f, Ui.DIM, false), top(4));

        box.addView(t("الاسم", 11.5f, Ui.DIM, false), top(18));
        final EditText name = field("اسمك زي ما تحب يظهر", false);
        box.addView(name, top(6));

        box.addView(t("البريد الإلكتروني", 11.5f, Ui.DIM, false), top(14));
        final EditText email = field("name@example.com", false);
        box.addView(email, top(6));

        box.addView(t("كلمة المرور", 11.5f, Ui.DIM, false), top(14));
        final EditText pass = field("٨ حروف على الأقل", true);
        box.addView(pass, top(6));

        box.addView(t("البلد", 11.5f, Ui.DIM, false), top(14));
        final String[] chosen = { COUNTRIES[0] };
        final TextView country = t(chosen[0], 14.5f, Ui.TEXT, false);
        country.setBackground(Ui.solid(this, Color.parseColor("#080E1C"), 14));
        country.setPadding(dp(14), dp(13), dp(14), dp(13));
        country.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle("البلد")
                        .setSingleChoiceItems(COUNTRIES, 0, new android.content.DialogInterface.OnClickListener() {
                            @Override public void onClick(android.content.DialogInterface d, int which) {
                                chosen[0] = COUNTRIES[which];
                                country.setText(chosen[0]);
                                d.dismiss();
                            }
                        })
                        .show();
            }
        });
        box.addView(country, top(6));

        final CheckBox agree = new CheckBox(this);
        agree.setText("أوافق على شروط الاستخدام");
        agree.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        agree.setTextColor(Ui.DIM);
        agree.setTypeface(Ui.regular(this));
        agree.setButtonTintList(ColorStateList.valueOf(Ui.BLUE));
        box.addView(agree, top(12));

        final TextView err = t("", 12, Color.parseColor("#FF8080"), false);
        err.setHeight(dp(20));
        err.setGravity(Gravity.CENTER_VERTICAL);
        box.addView(err, top(6));

        final Button create = new Button(this);
        create.setText("إنشاء الحساب");
        create.setAllCaps(false);
        create.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        create.setTextColor(Color.WHITE);
        create.setTypeface(Ui.bold(this));
        create.setBackground(Ui.accent(this, 16));
        box.addView(create, top(8));

        l.addView(box, top(26));
        l.addView(linkLine("عندك حساب؟", "ادخل", new View.OnClickListener() {
            @Override public void onClick(View v) { showAuth(); }
        }), top(14));

        create.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                final String n = name.getText().toString().trim();
                final String e = email.getText().toString().trim();
                final String p = pass.getText().toString();
                if (n.length() < 2) { err.setText("اكتب اسمك."); return; }
                if (e.length() < 5 || e.indexOf('@') < 0) { err.setText("اكتب بريد صحيح."); return; }
                if (p.length() < 8) { err.setText("كلمة المرور لازم ٨ حروف على الأقل."); return; }
                if (!agree.isChecked()) { err.setText("لازم توافق على الشروط الأول."); return; }
                create.setEnabled(false);
                create.setText("بنعمل الحساب…");
                pool.execute(new Runnable() {
                    @Override public void run() {
                        try {
                            final JSONObject res = Api.signUp(e, p, n, chosen[0]);
                            if (res.has("access_token") && !res.isNull("access_token")) {
                                Api.saveSession(MainActivity.this, res);
                                runOnUiThread(new Runnable() { @Override public void run() { loadProfile(); } });
                            } else {
                                runOnUiThread(new Runnable() {
                                    @Override public void run() {
                                        create.setEnabled(true);
                                        create.setText("إنشاء الحساب");
                                        err.setText("الحساب اتعمل. محتاج تأكيد البريد.");
                                    }
                                });
                            }
                        } catch (final Exception ex) {
                            final String msg = String.valueOf(ex.getMessage());
                            runOnUiThread(new Runnable() {
                                @Override public void run() {
                                    create.setEnabled(true);
                                    create.setText("إنشاء الحساب");
                                    if (msg.indexOf("already") >= 0 || msg.indexOf("registered") >= 0) {
                                        err.setText("البريد ده متسجل قبل كده. ادخل بحسابك.");
                                    } else {
                                        err.setText("مش قادرين نعمل الحساب دلوقتي.");
                                    }
                                }
                            });
                        }
                    }
                });
            }
        });

        setPage(holder);
        name.requestFocus();
    }

    private EditText field(String hint, boolean password) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        e.setTextColor(Ui.TEXT);
        e.setHintTextColor(Color.parseColor("#4E5772"));
        e.setTypeface(Ui.regular(this));
        e.setBackground(Ui.solid(this, Color.parseColor("#080E1C"), 14));
        e.setPadding(dp(14), dp(13), dp(14), dp(13));
        e.setSingleLine(true);
        // the class bits matter: a bare variation constant leaves TYPE_NULL and the
        // keyboard never types into the field
        e.setInputType(password
                ? InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD
                : InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        e.setImeOptions(password ? EditorInfo.IME_ACTION_DONE : EditorInfo.IME_ACTION_NEXT);
        e.setFocusableInTouchMode(true);
        e.setSelectAllOnFocus(false);
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            e.setAutofillHints(password ? View.AUTOFILL_HINT_PASSWORD : View.AUTOFILL_HINT_EMAIL_ADDRESS);
        }
        return e;
    }

    // ------------------------------------------------------------------- data

    private void loadProfile() {
        final String uid = Api.userId(this);
        pool.execute(new Runnable() {
            @Override public void run() {
                try {
                    JSONArray arr = new JSONArray(Api.get(MainActivity.this,
                            "/rest/v1/profiles?select=full_name,bio,country,rating_avg,rating_count,completed_exchanges,is_admin&id=eq." + uid));
                    profile = arr.length() > 0 ? arr.getJSONObject(0) : new JSONObject();
                    runOnUiThread(new Runnable() { @Override public void run() { buildNav(); showTab("home"); } });
                } catch (final Exception ex) {
                    final boolean expired = ex instanceof Api.ApiException && ((Api.ApiException) ex).code == 401;
                    final String detail = ex instanceof Api.ApiException
                            ? "HTTP " + ((Api.ApiException) ex).code + " · " + String.valueOf(ex.getMessage())
                            : String.valueOf(ex.getMessage());
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            if (expired) {
                                Api.clear(MainActivity.this);
                                showAuth();
                                toast("انتهت الجلسة، سجّل الدخول تاني.");
                            } else {
                                showLoadError(detail);
                            }
                        }
                    });
                }
            }
        });
    }

    private void showLoadError(String detail) {
        FrameLayout holder = new FrameLayout(this);
        LinearLayout l = page(holder);
        authHeader(l);
        LinearLayout box = card(24);
        box.addView(t("مش قادرين نحمّل حسابك", 17, Ui.TEXT, true));
        box.addView(t("الجلسة شغالة، بس الطلب رجع بخطأ من الخادم.", 12.5f, Ui.DIM, false), top(6));
        TextView d = t(detail, 11, Color.parseColor("#FF8080"), false);
        d.setTextDirection(View.TEXT_DIRECTION_LTR);
        box.addView(d, top(10));
        final Button retry = new Button(this);
        retry.setText("حاول تاني");
        retry.setAllCaps(false);
        retry.setTextColor(Color.WHITE);
        retry.setTypeface(Ui.bold(this));
        retry.setBackground(Ui.accent(this, 16));
        retry.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { loadProfile(); }
        });
        box.addView(retry, top(14));
        l.addView(box, top(26));
        setPage(holder);
    }

    private void buildNav() {
        nav.removeAllViews();
        nav.setVisibility(View.VISIBLE);
        String[] labels = { "الرئيسية", "استكشف", "حسابي" };
        for (int i = 0; i < 3; i++) {
            final int index = i;
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER);
            Ui.Icon icon = new Ui.Icon(this);
            item.addView(icon, new LinearLayout.LayoutParams(dp(22), dp(22)));
            TextView label = t(labels[i], 10.5f, Ui.DIM, false);
            label.setGravity(Gravity.CENTER);
            item.addView(label, top(5));
            item.setTag(new Object[]{ icon, label });
            item.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { showTab(index == 0 ? "home" : index == 1 ? "browse" : "me"); }
            });
            nav.addView(item, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
    }

    private void showTab(String which) {
        tab = which;
        for (int i = 0; i < nav.getChildCount(); i++) {
            LinearLayout item = (LinearLayout) nav.getChildAt(i);
            Object[] tags = (Object[]) item.getTag();
            boolean on = (i == 0 && "home".equals(which)) || (i == 1 && "browse".equals(which)) || (i == 2 && "me".equals(which));
            ((Ui.Icon) tags[0]).set(i, on ? Ui.BLUE : Ui.DIM);
            ((TextView) tags[1]).setTextColor(on ? Ui.TEXT : Ui.DIM);
            ((TextView) tags[1]).setTypeface(on ? Ui.bold(this) : Ui.regular(this));
        }
        if ("home".equals(which)) showHome();
        else if ("browse".equals(which)) showBrowse();
        else showMe();
    }

    private String fullName() {
        String n = profile == null ? null : profile.optString("full_name", null);
        return (n == null || n.trim().isEmpty()) ? "صاحبك" : n.trim();
    }

    private String firstName() { return fullName().split(" ")[0]; }

    // ------------------------------------------------------------------- home

    private void showHome() {
        FrameLayout holder = new FrameLayout(this);
        LinearLayout l = page(holder);

        l.addView(brandRow(30));
        l.addView(t("أهلاً، " + firstName(), 24, Ui.TEXT, true), top(22));
        l.addView(t("تعلّم حاجة. علّم حاجة.", 13, Ui.DIM, false), top(4));

        final LinearLayout stats = card(20);
        stats.setOrientation(LinearLayout.HORIZONTAL);
        stats.addView(statTile("عروضي", "…"), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        stats.addView(statTile("طلباتي", "…"), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        stats.addView(statTile("تبادلات", "…"), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        l.addView(stats, top(20));

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(t("أحدث العروض", 15.5f, Ui.TEXT, true), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView more = t("استكشف", 12, Ui.BLUE, true);
        more.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { showTab("browse"); } });
        head.addView(more);
        l.addView(head, top(26));

        final LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        l.addView(list, top(12));
        list.addView(t("بنجيب اللي متاح…", 13, Ui.DIM, false));

        setPage(holder);

        final String uid = Api.userId(this);
        pool.execute(new Runnable() {
            @Override public void run() {
                int offers = 0, requests = 0, exchanges = 0;
                JSONArray feed = new JSONArray();
                try { offers = new JSONArray(Api.get(MainActivity.this, "/rest/v1/offers?select=id&user_id=eq." + uid + "&is_active=is.true")).length(); } catch (Exception ignored) { }
                try { requests = new JSONArray(Api.get(MainActivity.this, "/rest/v1/learning_requests?select=id&user_id=eq." + uid + "&is_active=is.true")).length(); } catch (Exception ignored) { }
                try { exchanges = new JSONArray(Api.get(MainActivity.this, "/rest/v1/exchange_participants?select=exchange_id&user_id=eq." + uid)).length(); } catch (Exception ignored) { }
                try { feed = new JSONArray(Api.get(MainActivity.this, "/rest/v1/offers?select=subject_label,topic_label,profiles!offers_user_id_fkey(full_name,rating_avg,rating_count)&is_active=is.true&user_id=neq." + uid + "&order=created_at.desc&limit=4")); } catch (Exception ignored) { }

                final int fo = offers, fr = requests, fe = exchanges;
                final JSONArray ff = feed;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        setStat(stats, 0, Ui.digits(fo));
                        setStat(stats, 1, Ui.digits(fr));
                        setStat(stats, 2, Ui.digits(fe));
                        list.removeAllViews();
                        if (ff.length() == 0) {
                            list.addView(t("مفيش عروض من حد تاني لسه.", 13, Ui.DIM, false));
                            return;
                        }
                        for (int i = 0; i < ff.length(); i++) {
                            try { list.addView(offerCard(ff.getJSONObject(i)), top(i == 0 ? 0 : 10)); } catch (Exception ignored) { }
                        }
                    }
                });
            }
        });
    }

    private LinearLayout statTile(String label, String value) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER);
        TextView v = t(value, 21, Ui.TEXT, true);
        v.setGravity(Gravity.CENTER);
        TextView k = t(label, 11, Ui.DIM, false);
        k.setGravity(Gravity.CENTER);
        l.addView(v);
        l.addView(k, top(3));
        return l;
    }


    private LinearLayout statTileLtr(String label, String value) {
        LinearLayout tile = statTile(label, value);
        ((TextView) tile.getChildAt(0)).setTextDirection(View.TEXT_DIRECTION_LTR);
        return tile;
    }

    private void setStat(LinearLayout stats, int index, String value) {
        LinearLayout tile = (LinearLayout) stats.getChildAt(index);
        ((TextView) tile.getChildAt(0)).setText(value);
    }

    private LinearLayout offerCard(JSONObject o) {
        LinearLayout row = card(18);
        String subject = o.optString("subject_label", "عرض");
        LinearLayout chipRow = new LinearLayout(this);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        chipRow.addView(pill(subject));
        row.addView(chipRow);

        String topic = o.optString("topic_label", "");
        row.addView(t(topic.isEmpty() ? subject : topic, 15, Ui.TEXT, true), top(10));

        JSONObject p = o.optJSONObject("profiles");
        String who = p == null ? "طالب" : p.optString("full_name", "طالب");
        int rc = p == null ? 0 : p.optInt("rating_count", 0);
        double rating = p == null ? 0 : p.optDouble("rating_avg", 0);

        LinearLayout teacher = new LinearLayout(this);
        teacher.setOrientation(LinearLayout.HORIZONTAL);
        teacher.setGravity(Gravity.CENTER_VERTICAL);
        teacher.addView(avatar(who, 26));
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        np.setMarginStart(dp(9));
        teacher.addView(t(who, 12.5f, Ui.DIM, false), np);
        String score = rc > 0 ? Ui.rating(rating) + "  ★" : "جديد";
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sp.setMarginStart(dp(10));
        TextView scoreView = t(score, 11.5f, rc > 0 ? Ui.GOLD : Ui.DIM, false);
        // a number keeps its own order inside Arabic text: ٥٫٠, never ٠٫٥
        scoreView.setTextDirection(View.TEXT_DIRECTION_LTR);
        teacher.addView(scoreView, sp);
        row.addView(teacher, top(12));
        return row;
    }

    // ----------------------------------------------------------------- browse

    private void showBrowse() {
        FrameLayout holder = new FrameLayout(this);
        LinearLayout l = page(holder);
        l.addView(t("استكشف", 24, Ui.TEXT, true));
        final TextView count = t("بنجيب العروض…", 12.5f, Ui.DIM, false);
        l.addView(count, top(5));
        final LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        l.addView(list, top(18));
        setPage(holder);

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
                        if (fe != null) { count.setText("تعذّر التحميل"); list.addView(t("مش قادرين نجيب العروض دلوقتي.", 13, Ui.DIM, false)); return; }
                        if (fa.length() == 0) { count.setText("مفيش عروض"); list.addView(t("مفيش عروض لسه.", 13, Ui.DIM, false)); return; }
                        count.setText(Ui.count(fa.length(), "عرض واحد متاح", "عرضان متاحان", "عروض متاحة", "عرضًا متاحًا"));
                        for (int i = 0; i < fa.length(); i++) {
                            try { list.addView(offerCard(fa.getJSONObject(i)), top(i == 0 ? 0 : 10)); } catch (Exception ignored) { }
                        }
                    }
                });
            }
        });
    }

    // --------------------------------------------------------------------- me

    private void showMe() {
        FrameLayout holder = new FrameLayout(this);
        LinearLayout l = page(holder);
        l.addView(t("حسابي", 24, Ui.TEXT, true));

        LinearLayout box = card(22);
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(avatar(fullName(), 56));
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(t(fullName(), 18, Ui.TEXT, true));
        String city = profile == null ? "" : profile.optString("country", "");
        col.addView(t(city.isEmpty() ? "طالب على تبادل" : city, 12, Ui.DIM, false), top(3));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cp.setMarginStart(dp(14));
        head.addView(col, cp);
        box.addView(head);

        int rc = profile == null ? 0 : profile.optInt("rating_count", 0);
        double rating = profile == null ? 0 : profile.optDouble("rating_avg", 0);
        box.addView(divider(1));
        LinearLayout numbers = new LinearLayout(this);
        numbers.setOrientation(LinearLayout.HORIZONTAL);
        numbers.addView(statTileLtr("التقييم", rc > 0 ? Ui.rating(rating) : "—"), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        numbers.addView(statTile("تقييمات", Ui.digits(rc)), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        numbers.addView(statTile("تبادلات مكتملة", Ui.digits(profile == null ? 0 : profile.optInt("completed_exchanges", 0))), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        box.addView(numbers);

        String bio = profile == null ? "" : profile.optString("bio", "");
        if (!bio.trim().isEmpty()) {
            box.addView(divider(1));
            box.addView(t(bio, 13, Ui.TEXT, false));
        }
        l.addView(box, top(18));

        Button out = new Button(this);
        out.setText("خروج");
        out.setAllCaps(false);
        out.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        out.setTextColor(Ui.TEXT);
        out.setTypeface(Ui.regular(this));
        out.setBackground(Ui.solid(this, Color.parseColor("#101828"), 16));
        out.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Api.clear(MainActivity.this);
                nav.setVisibility(View.GONE);
                showAuth();
            }
        });
        l.addView(out, top(20));

        TextView foot = t("تبادل — منصة تبادل المعرفة بين الطلاب", 11, Ui.DIM, false);
        foot.setGravity(Gravity.CENTER);
        l.addView(foot, top(22));

        setPage(holder);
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

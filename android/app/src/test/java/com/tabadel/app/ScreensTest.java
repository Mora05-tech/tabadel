package com.tabadel.app;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.text.InputType;
import android.widget.EditText;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w393dp-h852dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ScreensTest {

    private static final int W = 1080;
    private static final int H = 2340;

    private void shoot(Activity a, String name) throws Exception {
        View root = a.getWindow().getDecorView();
        root.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, W, H);
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        root.draw(c);
        File dir = new File("build/screens");
        dir.mkdirs();
        FileOutputStream out = new FileOutputStream(new File(dir, name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        System.out.println("wrote build/screens/" + name + ".png");
    }

    private void pump() {
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
        try { Thread.sleep(400); } catch (Exception ignored) { }
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
    }

    @Test
    public void rendersScreens() throws Exception {
        Api.transport = new Api.Transport() {
            @Override public String send(String method, String path, String body, String bearer) {
                if (path.startsWith("/auth/v1/token")) {
                    return "{\"access_token\":\"t\",\"refresh_token\":\"r\",\"user\":{\"id\":\"u-1\"}}";
                }
                if (path.contains("/rest/v1/domains")) {
                    return "[{\"id\":\"d1\",\"name_ar\":\"الذكاء الاصطناعي وتحليل البيانات\"},{\"id\":\"d2\",\"name_ar\":\"البرمجة والتقنية\"},{\"id\":\"d3\",\"name_ar\":\"اللغات\"},{\"id\":\"d4\",\"name_ar\":\"التصميم والجرافيك\"},{\"id\":\"d5\",\"name_ar\":\"الأعمال والتسويق\"}]";
                }
                if (path.contains("/rest/v1/profiles")) {
                    return "[{\"full_name\":\"سارة أحمد\",\"bio\":\"طالبة صيدلة، بشرح كيمياء عضوية بهدوء وبالرسم.\",\"country\":\"أسيوط\",\"rating_avg\":4.8,\"rating_count\":6,\"completed_exchanges\":9,\"is_admin\":false}]";
                }
                if (path.contains("/rest/v1/exchange_participants")) return "[{\"exchange_id\":\"e1\"},{\"exchange_id\":\"e2\"}]";
                if (path.contains("/rest/v1/learning_requests")) return "[{\"id\":\"r1\"}]";
                if (path.contains("/rest/v1/offers") && path.contains("select=id")) return "[{\"id\":\"o1\"},{\"id\":\"o2\"}]";
                if (path.contains("/rest/v1/offers")) {
                    return "[{\"subject_label\":\"كيمياء عضوية\",\"topic_label\":\"الألكينات والتفاعلات\",\"profiles\":{\"full_name\":\"محمد عبد الله\",\"rating_avg\":4.6,\"rating_count\":11}},"
                         + "{\"subject_label\":\"فيزياء\",\"topic_label\":\"الكهرباء الساكنة\",\"profiles\":{\"full_name\":\"ندى سامي\",\"rating_avg\":0,\"rating_count\":0}},"
                         + "{\"subject_label\":\"إنجليزي\",\"topic_label\":\"محادثة وطلاقة\",\"profiles\":{\"full_name\":\"يوسف حسن\",\"rating_avg\":5.0,\"rating_count\":3}}]";
                }
                return "[]";
            }
        };

        ActivityController<MainActivity> c1 = Robolectric.buildActivity(MainActivity.class).setup();
        pump();
        shoot(c1.get(), "01-auth");
        clickText(c1.get(), "حساب جديد");
        pump();
        shoot(c1.get(), "02-signup");
        c1.pause().stop().destroy();

        Api.prefs(org.robolectric.RuntimeEnvironment.getApplication()).edit()
                .putString("token", "t").putString("refresh", "r").putString("uid", "u-1").apply();
        ActivityController<MainActivity> c2 = Robolectric.buildActivity(MainActivity.class).setup();
        pump();
        shoot(c2.get(), "03-home");

        Activity a = c2.get();
        clickText(a, "اعرض مهارة");
        pump();
        shoot(a, "06-post-offer");
        clickText(a, "رجوع");
        pump();
        clickText(a, "اطلب مهارة");
        pump();
        shoot(a, "07-post-request");
        clickText(a, "رجوع");
        pump();
        tapTab(a, 1);
        pump();
        shoot(a, "04-browse");
        tapTab(a, 2);
        pump();
        shoot(a, "05-me");
    }


    @Test
    public void emailFieldAcceptsTypedText() throws Exception {
        ActivityController<MainActivity> c = Robolectric.buildActivity(MainActivity.class).setup();
        pump();
        List<EditText> fields = new ArrayList<>();
        collect(c.get().getWindow().getDecorView(), fields);
        org.junit.Assert.assertEquals("two fields on the sign-in screen", 2, fields.size());
        EditText email = fields.get(0);
        EditText pass = fields.get(1);
        int emailType = email.getInputType();
        int passType = pass.getInputType();
        System.out.println("email inputType=" + emailType + " class=" + (emailType & InputType.TYPE_MASK_CLASS)
                + " variation=" + (emailType & InputType.TYPE_MASK_VARIATION));
        System.out.println("pass inputType=" + passType);
        org.junit.Assert.assertEquals("email field must be a text class",
                InputType.TYPE_CLASS_TEXT, emailType & InputType.TYPE_MASK_CLASS);
        org.junit.Assert.assertEquals("email field must use the email keyboard",
                InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS, emailType & InputType.TYPE_MASK_VARIATION);
        email.setText("student@example.com");
        pass.setText("secret123");
        org.junit.Assert.assertEquals("student@example.com", email.getText().toString());
        pass.clearFocus();
        email.requestFocus();
        org.junit.Assert.assertEquals("typed email survives a focus change", "student@example.com", email.getText().toString());
        c.pause().stop().destroy();
    }

    private void collect(View v, List<EditText> out) {
        if (v instanceof EditText) { out.add((EditText) v); return; }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }



    @org.junit.After
    public void clearTransport() { Api.transport = null; }

    @Test
    public void serverErrorDoesNotKillTheSession() {
        Api.transport = new Api.Transport() {
            @Override public String send(String method, String path, String body, String bearer) throws Exception {
                if (path.contains("/rest/v1/profiles")) {
                    throw new Api.ApiException(400, "{\"message\":\"column profiles.city does not exist\"}");
                }
                return "[]";
            }
        };
        android.content.Context app = org.robolectric.RuntimeEnvironment.getApplication();
        Api.prefs(app).edit().putString("token", "t").putString("refresh", "r").putString("uid", "u-1").apply();
        ActivityController<MainActivity> c = Robolectric.buildActivity(MainActivity.class).setup();
        pump();
        org.junit.Assert.assertEquals("a 400 must not wipe the session", "t", Api.token(app));
        org.junit.Assert.assertTrue("the real error is shown", hasText(c.get(), "مش قادرين نحمّل حسابك"));
        org.junit.Assert.assertFalse("not treated as a signed-out state", hasText(c.get(), "تسجيل الدخول"));
        c.pause().stop().destroy();
    }

    @Test
    public void expiredTokenRefreshesInsteadOfSigningOut() {
        final int[] profileCalls = { 0 };
        Api.transport = new Api.Transport() {
            @Override public String send(String method, String path, String body, String bearer) throws Exception {
                if (path.startsWith("/auth/v1/token?grant_type=refresh_token")) {
                    return "{\"access_token\":\"fresh\",\"refresh_token\":\"fresh-r\",\"user\":{\"id\":\"u-1\"}}";
                }
                if (path.contains("/rest/v1/profiles")) {
                    profileCalls[0]++;
                    if (profileCalls[0] == 1) throw new Api.ApiException(401, "{\"message\":\"JWT expired\"}");
                    return "[{\"full_name\":\"سارة أحمد\",\"bio\":\"مدرّسة كيمياء\",\"country\":\"أسيوط\",\"rating_avg\":4.8,\"rating_count\":6,\"completed_exchanges\":9,\"is_admin\":false}]";
                }
                return "[]";
            }
        };
        android.content.Context app = org.robolectric.RuntimeEnvironment.getApplication();
        Api.prefs(app).edit().putString("token", "stale").putString("refresh", "r").putString("uid", "u-1").apply();
        ActivityController<MainActivity> c = Robolectric.buildActivity(MainActivity.class).setup();
        pump();
        org.junit.Assert.assertEquals("the token was refreshed", "fresh", Api.token(app));
        org.junit.Assert.assertTrue("the dashboard loaded after the refresh", hasText(c.get(), "سارة"));
        org.junit.Assert.assertFalse("no sign-out message", hasText(c.get(), "تسجيل الدخول"));
        c.pause().stop().destroy();
    }

    private boolean hasText(Activity a, String needle) {
        return hasText(a.getWindow().getDecorView(), needle);
    }

    private boolean hasText(View v, String needle) {
        if (v instanceof android.widget.TextView) {
            CharSequence t = ((android.widget.TextView) v).getText();
            if (t != null && t.toString().contains(needle)) return true;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) if (hasText(g.getChildAt(i), needle)) return true;
        }
        return false;
    }

    private boolean clickText(Activity a, String needle) {
        return clickText(a.getWindow().getDecorView(), needle);
    }

    private boolean clickText(View v, String needle) {
        if (v instanceof android.widget.TextView && v.hasOnClickListeners()) {
            CharSequence t = ((android.widget.TextView) v).getText();
            if (t != null && t.toString().contains(needle)) { v.performClick(); return true; }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                if (clickText(g.getChildAt(i), needle)) return true;
            }
        }
        return false;
    }

    private void tapTab(Activity a, int index) {
        ViewGroup root = (ViewGroup) a.findViewById(android.R.id.content);
        ViewGroup found = findNav(root);
        if (found != null && found.getChildCount() > index) found.getChildAt(index).performClick();
    }

    private ViewGroup findNav(ViewGroup root) {
        for (int i = root.getChildCount() - 1; i >= 0; i--) {
            View v = root.getChildAt(i);
            if (v instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) v;
                if (g.getChildCount() == 3 && g.getChildAt(0).hasOnClickListeners()) return g;
                ViewGroup deep = findNav(g);
                if (deep != null) return deep;
            }
        }
        return null;
    }
}

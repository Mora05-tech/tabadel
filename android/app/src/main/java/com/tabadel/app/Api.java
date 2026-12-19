package com.tabadel.app;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

final class Api {

    static final String BASE = "https://oyfyuqdcjvqqrxangfga.supabase.co";
    static final String KEY = "sb_publishable_9zEx1EhmfP6gA9_GbRClqA_A6D7uMHw";

    private Api() { }

    /** Test seam: when set, every request goes through it instead of the network. */
    interface Transport { String send(String method, String path, String body, String bearer) throws Exception; }
    static Transport transport;

    static class ApiException extends Exception {
        final int code;
        ApiException(int code, String body) { super(body); this.code = code; }
    }

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("tabadel", Context.MODE_PRIVATE);
    }

    static String token(Context c) { return prefs(c).getString("token", null); }
    static String refresh(Context c) { return prefs(c).getString("refresh", null); }
    static String userId(Context c) { return prefs(c).getString("uid", null); }

    static void saveSession(Context c, JSONObject s) throws Exception {
        prefs(c).edit()
                .putString("token", s.getString("access_token"))
                .putString("refresh", s.optString("refresh_token", null))
                .putString("uid", s.getJSONObject("user").getString("id"))
                .apply();
    }

    static void clear(Context c) { prefs(c).edit().clear().apply(); }

    static JSONObject signIn(String email, String password) throws Exception {
        JSONObject body = new JSONObject().put("email", email).put("password", password);
        return new JSONObject(send("POST", "/auth/v1/token?grant_type=password", body.toString(), null));
    }

    static JSONObject signUp(String email, String password, String fullName, String country) throws Exception {
        JSONObject data = new JSONObject()
                .put("full_name", fullName)
                .put("country", country);
        JSONObject body = new JSONObject()
                .put("email", email)
                .put("password", password)
                .put("data", data);
        return new JSONObject(send("POST", "/auth/v1/signup", body.toString(), null));
    }

    static String post(Context c, String path, String body) throws Exception {
        return withAuth(c, "POST", path, body);
    }

    static String patch(Context c, String path, String body) throws Exception {
        return withAuth(c, "PATCH", path, body);
    }

    static String get(Context c, String path) throws Exception {
        return withAuth(c, "GET", path, null);
    }

    private static String withAuth(Context c, String method, String path, String body) throws Exception {
        try {
            return send(method, path, body, token(c));
        } catch (ApiException e) {
            // only a real 401 is an expired token; a 400/403/404 is a different problem
            if (e.code != 401 || refresh(c) == null) throw e;
            try {
                JSONObject refreshBody = new JSONObject().put("refresh_token", refresh(c));
                JSONObject r = new JSONObject(send("POST", "/auth/v1/token?grant_type=refresh_token", refreshBody.toString(), null));
                saveSession(c, r);
            } catch (Exception refreshFailed) {
                throw e;   // the refresh itself was refused: the session really is gone
            }
            return send(method, path, body, token(c));
        }
    }

    private static String send(String method, String path, String body, String bearer) throws Exception {
        if (transport != null) return transport.send(method, path, body, bearer);
        HttpURLConnection con = (HttpURLConnection) new URL(BASE + path).openConnection();
        con.setRequestMethod(method);
        con.setConnectTimeout(15000);
        con.setReadTimeout(20000);
        con.setRequestProperty("apikey", KEY);
        con.setRequestProperty("Accept", "application/json");
        if (bearer != null) con.setRequestProperty("Authorization", "Bearer " + bearer);
        if (body != null) {
            con.setDoOutput(true);
            con.setRequestProperty("Content-Type", "application/json");
            OutputStream os = con.getOutputStream();
            os.write(body.getBytes("UTF-8"));
            os.close();
        }
        int code = con.getResponseCode();
        InputStream is = code >= 400 ? con.getErrorStream() : con.getInputStream();
        StringBuilder sb = new StringBuilder();
        if (is != null) {
            BufferedReader br = new BufferedReader(new InputStreamReader(is, "UTF-8"));
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
            br.close();
        }
        if (code >= 400) throw new ApiException(code, sb.toString());
        return sb.toString();
    }
}

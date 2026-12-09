package com.app.damnvulnerablebank;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.widget.Toast;

import com.android.volley.DefaultRetryPolicy;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.HurlStack;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Map;

final class BankApi {
    private static RequestQueue queue;
    private static String token;
    private static boolean admin;

    private BankApi() {}

    static void removeLegacySession(Context context) {
        context.deleteSharedPreferences("jwt");
    }

    static boolean hasSession() {
        return token != null;
    }

    static boolean isAdmin() {
        return admin;
    }

    static void clearSession() {
        token = null;
        admin = false;
    }

    static void acceptSession(JSONObject response) throws JSONException {
        JSONObject data = response.getJSONObject("data");
        token = data.getString("accessToken");
        admin = data.getBoolean("isAdmin");
    }

    static String origin(Context context) {
        return settings(context).getString("apiurl", "");
    }

    static boolean configure(Context context, String input) {
        String origin = secureOrigin(input);
        if (origin == null) return false;
        if (!origin.equals(origin(context))) clearSession();
        settings(context).edit().putString("apiurl", origin).apply();
        return true;
    }

    static String secureOrigin(String input) {
        try {
            URI uri = new URI(input.trim());
            String path = uri.getRawPath();
            if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null ||
                    uri.getRawUserInfo() != null || uri.getRawQuery() != null ||
                    uri.getRawFragment() != null || (!path.isEmpty() && !"/".equals(path)) ||
                    uri.getPort() == 0 || uri.getPort() > 65535) return null;
            return "https://" + uri.getHost() + (uri.getPort() == -1 ? "" : ":" + uri.getPort());
        } catch (URISyntaxException error) {
            return null;
        }
    }

    private static SharedPreferences settings(Context context) {
        return context.getSharedPreferences("apiurl", Context.MODE_PRIVATE);
    }

    static void post(Activity activity, String path, JSONObject body, boolean authenticated,
                     Response.Listener<JSONObject> listener) {
        request(activity, Request.Method.POST, path, body, authenticated, listener,
                error -> showError(activity, error));
    }

    static void request(Activity activity, int method, String path, JSONObject body, boolean authenticated,
                        Response.Listener<JSONObject> listener, Response.ErrorListener failure) {
        String base = secureOrigin(origin(activity));
        if (base == null) {
            message(activity, "Configure an HTTPS API first");
            return;
        }

        final String sessionToken = authenticated ? token : null;
        if (authenticated && sessionToken == null) {
            returnToLogin(activity);
            return;
        }

        if (queue == null) {
            queue = Volley.newRequestQueue(activity.getApplicationContext(), new HurlStack() {
                @Override
                protected HttpURLConnection createConnection(URL url) throws IOException {
                    HttpURLConnection connection = super.createConnection(url);
                    connection.setInstanceFollowRedirects(false);
                    return connection;
                }
            });
        }

        JsonObjectRequest request = new JsonObjectRequest(method, base + path, body,
                response -> {
                    if (!activity.isFinishing() && !activity.isDestroyed() &&
                            base.equals(origin(activity)) && (!authenticated || sessionToken.equals(token))) {
                        listener.onResponse(response);
                    }
                }, error -> {
                    if (activity.isFinishing() || activity.isDestroyed() || !base.equals(origin(activity))) return;
                    if (authenticated && !sessionToken.equals(token)) return;
                    if (authenticated && error.networkResponse != null && error.networkResponse.statusCode == 401) {
                        clearSession();
                        returnToLogin(activity);
                        return;
                    }
                    failure.onErrorResponse(error);
                }) {
            @Override
            public Map<String, String> getHeaders() {
                return sessionToken == null ? Collections.emptyMap() :
                        Collections.singletonMap("Authorization", "Bearer " + sessionToken);
            }
        };
        request.setTag(activity);
        request.setShouldCache(false);
        request.setRetryPolicy(new DefaultRetryPolicy(10000, 0, 1));
        queue.add(request);
    }

    static void cancel(Activity activity) {
        if (queue != null) queue.cancelAll(activity);
    }

    static void returnToLogin(Activity activity) {
        Intent login = new Intent(activity, BankLogin.class);
        login.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        activity.startActivity(login);
    }

    static void showError(Activity activity, VolleyError error) {
        String message = "Could not complete the request";
        if (error.networkResponse != null && error.networkResponse.data != null) {
            try {
                JSONObject response = new JSONObject(new String(error.networkResponse.data, StandardCharsets.UTF_8));
                message = response.getJSONObject("data").optString("message", message);
            } catch (JSONException ignored) {
                // A network intermediary may return a response outside the API format.
            }
        }
        message(activity, message);
    }

    static void message(Activity activity, String message) {
        Toast.makeText(activity, message, Toast.LENGTH_SHORT).show();
    }
}

package com.app.damnvulnerablebank;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;

import org.json.JSONException;
import org.json.JSONObject;

public class BankLogin extends BankActivity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_login);
    }

    public void backToMain(View view) {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    public void bankLogin(View view) {
        JSONObject body = new JSONObject();
        try {
            body.put("username", input(R.id.loginemail_editText).trim());
            body.put("password", input(R.id.login_password_editText));
        } catch (JSONException error) {
            BankApi.message(this, "Could not prepare login");
            return;
        }
        ((EditText) findViewById(R.id.login_password_editText)).setText("");
        BankApi.post(this, "/api/user/login", body, false, response -> {
            try {
                BankApi.acceptSession(response);
                Intent dashboard = new Intent(this, Dashboard.class);
                dashboard.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(dashboard);
            } catch (JSONException error) {
                BankApi.message(this, "Unexpected login response");
            }
        });
    }
}

package com.app.damnvulnerablebank;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;

import org.json.JSONException;
import org.json.JSONObject;

public class RegisterBank extends BankActivity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_signup);
    }

    public void backToMain(View view) {
        finish();
    }

    public void register(View view) {
        JSONObject body = new JSONObject();
        try {
            body.put("username", input(R.id.signupemail_editText).trim());
            body.put("password", input(R.id.signup_password_editText));
        } catch (JSONException error) {
            BankApi.message(this, "Could not prepare registration");
            return;
        }
        ((EditText) findViewById(R.id.signup_password_editText)).setText("");
        BankApi.post(this, "/api/user/register", body, false, response -> {
            BankApi.message(this, "User created");
            startActivity(new Intent(this, BankLogin.class));
            finish();
        });
    }
}

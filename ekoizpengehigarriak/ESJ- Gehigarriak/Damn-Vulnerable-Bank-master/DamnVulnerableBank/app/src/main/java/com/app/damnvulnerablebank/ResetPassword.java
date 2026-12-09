package com.app.damnvulnerablebank;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;

import org.json.JSONException;
import org.json.JSONObject;

public class ResetPassword extends BankActivity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_passreset);
    }

    public void resetPassword(View view) {
        String password = input(R.id.newlogin_password_editText);
        if (!password.equals(input(R.id.new1login_password_editText))) {
            BankApi.message(this, "The new passwords do not match");
            return;
        }
        JSONObject body = new JSONObject();
        try {
            body.put("password", input(R.id.oldlogin_password_editText));
            body.put("new_password", password);
        } catch (JSONException error) {
            BankApi.message(this, "Could not prepare password change");
            return;
        }
        for (int id : new int[] {R.id.oldlogin_password_editText, R.id.newlogin_password_editText,
                R.id.new1login_password_editText}) {
            ((EditText) findViewById(id)).setText("");
        }
        BankApi.post(this, "/api/user/change-password", body, true, response -> {
            BankApi.clearSession();
            BankApi.message(this, "Password changed");
            BankApi.returnToLogin(this);
        });
    }
}

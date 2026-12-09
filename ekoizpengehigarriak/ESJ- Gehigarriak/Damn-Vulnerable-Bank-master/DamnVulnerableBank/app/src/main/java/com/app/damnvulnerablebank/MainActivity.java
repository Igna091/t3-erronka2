package com.app.damnvulnerablebank;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;

import com.android.volley.Request;

public class MainActivity extends BankActivity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        BankApi.removeLegacySession(this);
        if (BankApi.hasSession()) {
            startActivity(new Intent(this, Dashboard.class));
            finish();
            return;
        }
        setContentView(R.layout.activity_banklogin);
        ((EditText) findViewById(R.id.apiurl)).setText(BankApi.origin(this));
    }

    public void loginPage(View view) {
        if (saveOrigin()) startActivity(new Intent(this, BankLogin.class));
    }

    public void signupPage(View view) {
        if (saveOrigin()) startActivity(new Intent(this, RegisterBank.class));
    }

    public void healthCheck(View view) {
        if (!saveOrigin()) return;
        Button button = (Button) view;
        BankApi.request(this, Request.Method.GET, "/api/health/check", null, false,
                response -> button.setText("API is up"),
                error -> button.setText("API is unavailable"));
    }

    private boolean saveOrigin() {
        if (BankApi.configure(this, input(R.id.apiurl))) return true;
        BankApi.message(this, "Enter an HTTPS origin, for example https://bank.example:3000");
        return false;
    }
}

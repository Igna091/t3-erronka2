package com.app.damnvulnerablebank;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import org.json.JSONException;
import org.json.JSONObject;

public class ApproveBeneficiary extends BankActivity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_approvebenificiary);
        ((TextView) findViewById(R.id.accountid)).setText(getIntent().getStringExtra("id"));
    }

    public void approveBeneficiary(View view) {
        JSONObject body = new JSONObject();
        try {
            body.put("id", input(R.id.accountid1).trim());
        } catch (JSONException error) {
            BankApi.message(this, "Could not prepare beneficiary approval");
            return;
        }
        BankApi.post(this, "/api/beneficiary/approve", body, true, response -> {
            BankApi.message(this, "Beneficiary approved");
            finish();
        });
    }
}

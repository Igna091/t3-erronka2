package com.app.damnvulnerablebank;

import android.os.Bundle;
import android.view.View;

import org.json.JSONException;
import org.json.JSONObject;

public class AddBeneficiary extends BankActivity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_addbenif);
    }

    public void addBeneficiary(View view) {
        JSONObject body = new JSONObject();
        try {
            body.put("account_number", input(R.id.edt).trim());
        } catch (JSONException error) {
            BankApi.message(this, "Could not prepare beneficiary request");
            return;
        }
        BankApi.post(this, "/api/beneficiary/add", body, true, response -> {
            BankApi.message(this, "Beneficiary request submitted");
            finish();
        });
    }
}

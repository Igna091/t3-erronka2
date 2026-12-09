package com.app.damnvulnerablebank;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import org.json.JSONException;
import org.json.JSONObject;

import static androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG;
import static androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL;
import static com.app.damnvulnerablebank.ViewBeneficiaryAdmin.beneficiary_account_number;

public class SendMoney extends BankActivity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_sendmoney);
        ((TextView) findViewById(R.id.actid)).setText(getIntent().getStringExtra(beneficiary_account_number));
    }

    public void Biometrics(View view) {
        String recipient = getIntent().getStringExtra(beneficiary_account_number);
        String account = input(R.id.edact).trim();
        String amount = input(R.id.edamt).trim();
        if (!account.equals(recipient) || !amount.matches("[1-9][0-9]{0,9}")) {
            BankApi.message(this, "Confirm the beneficiary account and enter a positive whole amount");
            return;
        }
        int authenticators = android.os.Build.VERSION.SDK_INT >= 30
                ? BIOMETRIC_STRONG | DEVICE_CREDENTIAL : BIOMETRIC_STRONG;
        if (BiometricManager.from(this).canAuthenticate(authenticators) != BiometricManager.BIOMETRIC_SUCCESS) {
            BankApi.message(this, "Set up device authentication before transferring money");
            return;
        }

        BiometricPrompt prompt = new BiometricPrompt(this, ContextCompat.getMainExecutor(this),
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                        if (!isFinishing() && !isDestroyed()) sendMoney(view, account, amount);
                    }
                });
        BiometricPrompt.PromptInfo.Builder info = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Confirm transfer")
                .setDescription("Send " + amount + " to account " + account)
                .setAllowedAuthenticators(authenticators);
        if (authenticators == BIOMETRIC_STRONG) info.setNegativeButtonText("Cancel");
        prompt.authenticate(info.build());
    }

    private void sendMoney(View button, String account, String amount) {
        JSONObject body = new JSONObject();
        try {
            body.put("to_account", account);
            body.put("amount", amount);
        } catch (JSONException error) {
            BankApi.message(this, "Could not prepare transfer");
            return;
        }
        button.setEnabled(false);
        BankApi.request(this, com.android.volley.Request.Method.POST, "/api/balance/transfer", body, true,
                response -> {
                    BankApi.message(this, "Transfer successful");
                    finish();
                }, error -> {
                    button.setEnabled(true);
                    BankApi.showError(this, error);
                });
    }
}

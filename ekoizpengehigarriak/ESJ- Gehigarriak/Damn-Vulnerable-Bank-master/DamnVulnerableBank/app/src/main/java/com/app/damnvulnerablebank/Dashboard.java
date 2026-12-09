package com.app.damnvulnerablebank;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AlertDialog;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

public class Dashboard extends BankActivity {

    public void logout(View view){
        BankApi.clearSession();
        Intent main = new Intent(this, MainActivity.class);
        main.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(main);
    }
    public void addBeneficiary(View v){
        startActivity(new Intent(getApplicationContext(), AddBeneficiary.class));
    }
    public void myprofile(View V){
        startActivity(new Intent(getApplicationContext(), Myprofile.class));
    }
    public void viewbalance(View V){
        startActivity(new Intent(getApplicationContext(), ViewBalance.class));
    }
    public void viewTransactions(View V){
        startActivity(new Intent(getApplicationContext(), GetTransactions.class));
    }
    public void viewBeneficiaryAdmin(View V){
        startActivity(new Intent(getApplicationContext(), ViewBeneficiaryAdmin.class));
    }
    public void getPendingBeneficiaries(View V){
        startActivity(new Intent(getApplicationContext(), PendingBeneficiary.class));
    }
    public void viewMyBeneficiaries(View V){
        startActivity(new Intent(getApplicationContext(), ViewBeneficiary.class));
    }
    public void resetPassword(View v){
        startActivity(new Intent(getApplicationContext(), ResetPassword.class));
    }
    public void getCurrencyRates(View v){
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://www.xe.com/")));
        } catch (android.content.ActivityNotFoundException error) {
            BankApi.message(this, "No web browser is available");
        }
    }


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);
        if (!BankApi.hasSession()) {
            BankApi.returnToLogin(this);
            return;
        }
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                new AlertDialog.Builder(Dashboard.this)
                        .setMessage("Close the banking session?")
                        .setNegativeButton(android.R.string.cancel, null)
                        .setPositiveButton(android.R.string.ok, (dialog, choice) -> {
                            BankApi.clearSession();
                            finish();
                        }).show();
            }
        });
        findViewById(R.id.pendingBeneficiaries).setVisibility(BankApi.isAdmin() ? View.VISIBLE : View.GONE);
    }
}

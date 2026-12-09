package com.app.damnvulnerablebank;

import android.os.Bundle;
import android.view.WindowManager;
import android.widget.EditText;

import androidx.appcompat.app.AppCompatActivity;

public abstract class BankActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
    }

    @Override
    protected void onDestroy() {
        BankApi.cancel(this);
        super.onDestroy();
    }

    final String input(int id) {
        return ((EditText) findViewById(id)).getText().toString();
    }
}

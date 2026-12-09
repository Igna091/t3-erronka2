package com.app.damnvulnerablebank;


import android.os.Bundle;
import android.widget.TextView;


import org.json.JSONException;
import org.json.JSONObject;


public class ViewBalance extends BankActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_balanceview);
        final TextView tv=findViewById(R.id.textView);
        BankApi.post(this, "/api/balance/view", null, true, response -> {
            try {
                JSONObject obj = response.getJSONObject("data");
                String balance =obj.getString("balance");
                tv.setText("Your Balance is $" + balance);
            } catch (JSONException e) {
                BankApi.message(this, "Unexpected API response");
                return;
            }
        });
    }
}

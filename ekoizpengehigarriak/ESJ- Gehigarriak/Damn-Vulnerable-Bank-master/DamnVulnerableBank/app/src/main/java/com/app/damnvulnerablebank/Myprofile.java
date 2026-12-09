package com.app.damnvulnerablebank;


import android.os.Bundle;
import android.widget.TextView;


import org.json.JSONException;
import org.json.JSONObject;


public class Myprofile extends BankActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_myprofile);
        final TextView tv1=findViewById(R.id.textView1);

        final TextView tv2=findViewById(R.id.textView2);
        final TextView tv3=findViewById(R.id.textView3);
        final TextView tv4=findViewById(R.id.textView4);
        BankApi.post(this, "/api/user/profile", null, true, response -> {
            try {
                JSONObject obj = response.getJSONObject("data");
                String balance=obj.getString("balance");
                String account_number =obj.getString("account_number");
                String username =obj.getString("username");
                boolean isAdmin = obj.getBoolean("is_admin");
                tv1.setText("Name:\t\t" + username);
                tv2.setText("Account Number:\t\t" + account_number);
                tv3.setText("Balance:\t\t$" +balance);
                if (isAdmin) {
                    tv4.setText("Admin:\t\tYes");
                } else {
                    tv4.setText("Admin:\t\tNo");
                }
            } catch (JSONException e) {
                BankApi.message(this, "Unexpected API response");
                return;
            }
        });
    }
}

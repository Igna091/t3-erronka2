package com.app.damnvulnerablebank;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;


import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class GetTransactions extends BankActivity {

        RecyclerView recyclerView;
        List<TransactionRecords> trecords;
        private TextView emptyView;


    Adapter adapter;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_transactions);

        recyclerView=findViewById(R.id.transt);
        trecords=new ArrayList<>();
        emptyView = findViewById(R.id.empty_view);
        extractRecords();

    }

    private void extractRecords() {
        BankApi.post(this, "/api/transactions/view", null, true, response -> {
            try {
                JSONArray jsonArray = response.getJSONArray("data");
                for(int i = 0; i < jsonArray.length(); i++) {
                    JSONObject transrecobject = jsonArray.getJSONObject(i);
                    TransactionRecords trecorder = new TransactionRecords();
                    trecorder.setFromaccnt(transrecobject.getString("from_account").toString());
                    trecorder.setToaccnt(transrecobject.getString("to_account").toString());
                    trecorder.setAmount(transrecobject.getString("amount").toString());
                    trecords.add(trecorder);
                }
            } catch (JSONException e) {
                BankApi.message(this, "Unexpected API response");
                return;
            }
            recyclerView.setLayoutManager(new LinearLayoutManager(getApplicationContext()));
            adapter=new Adapter(getApplicationContext(),trecords);
            recyclerView.setAdapter(adapter);
            Integer count=adapter.getItemCount();
            if (count == 0) {
                recyclerView.setVisibility(View.GONE);
                emptyView.setVisibility(View.VISIBLE);
            }
            else {
                recyclerView.setVisibility(View.VISIBLE);
                emptyView.setVisibility(View.GONE);
            }
        });
    }
}

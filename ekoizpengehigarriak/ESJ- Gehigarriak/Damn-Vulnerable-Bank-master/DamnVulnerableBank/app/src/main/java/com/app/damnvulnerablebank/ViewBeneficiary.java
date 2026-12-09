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

public class ViewBeneficiary extends BankActivity  implements Badapter.OnItemClickListener {
    public static final String beneficiary_account_number="beneficiary_account_number";
    RecyclerView recyclerView;
    List<BeneficiaryRecords> brecords;
    Badapter badapter;
    private TextView emptyView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_viewbenif);
        recyclerView=findViewById(R.id.benif);
        emptyView = findViewById(R.id.empty_view);
        brecords=new ArrayList<>();
        viewBeneficiaries();
    }
    public void viewBeneficiaries(){
        BankApi.post(this, "/api/beneficiary/view", null, true, response -> {
            try {
                JSONArray jsonArray = response.getJSONArray("data");
                for(int i=0; i < jsonArray.length(); i++) {
                    JSONObject transrecobject = jsonArray.getJSONObject(i);
                    BeneficiaryRecords brecorder = new BeneficiaryRecords();
                    brecorder.setBeneficiaryAccount(transrecobject.getString("beneficiary_account_number").toString());
                    brecorder.setIsApproved(transrecobject.getString("approved").toString());
                    brecords.add(brecorder);
                }
            } catch (JSONException e) {
                BankApi.message(this, "Unexpected API response");
                return;
            }
            recyclerView.setLayoutManager(new LinearLayoutManager(getApplicationContext()));
            badapter=new Badapter(getApplicationContext(),brecords);
            recyclerView.setAdapter(badapter);
            Integer count=badapter.getItemCount();
            if (count == 0) {
                recyclerView.setVisibility(View.GONE);
                emptyView.setVisibility(View.VISIBLE);
            }
            else {
                recyclerView.setVisibility(View.VISIBLE);
                emptyView.setVisibility(View.GONE);
            }
            badapter.setOnItemClickListener(ViewBeneficiary.this);
        });
    }

    @Override
    public void onItemClick(int position) {

    }
}
package com.app.damnvulnerablebank;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.content.Intent;
import android.os.Bundle;

import android.view.View;
import android.widget.TextView;


import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class PendingBeneficiary extends BankActivity implements Padapter.OnItemClickListener{
    public static final String id="id";
    RecyclerView recyclerView;
    List<PendingBeneficiaryRecords> precords;
    private TextView emptyView;
    Padapter padapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pendingbenificiary);
        recyclerView=findViewById(R.id.pendb);
        precords=new ArrayList<>();
        emptyView = findViewById(R.id.empty_view);
        getPendingBeneficiaries();
    }

    public void getPendingBeneficiaries(){
        BankApi.post(this, "/api/beneficiary/pending", null, true, response -> {
            try {
                JSONArray jsonArray = response .getJSONArray("data");
                for(int i=0; i < jsonArray.length(); i++) {
                    JSONObject transrecobject = jsonArray.getJSONObject(i);
                    PendingBeneficiaryRecords precorder = new PendingBeneficiaryRecords();
                    precorder.setAccountNumber(transrecobject.getString("account_number").toString());
                    precorder.setBeneficiaryAccountNumber(transrecobject.getString("beneficiary_account_number").toString());
                    precorder.setId(transrecobject.getString("id").toString());
                    precords.add(precorder);
                }
            } catch (JSONException e) {
                BankApi.message(this, "Unexpected API response");
                return;
            }
            recyclerView.setLayoutManager(new LinearLayoutManager(getApplicationContext()));
            padapter = new Padapter(getApplicationContext(),precords);
            recyclerView.setAdapter(padapter);
            padapter.setOnItemClickListener(PendingBeneficiary.this);
            Integer count=padapter.getItemCount();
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

    @Override
    public void onItemClick(int position) {
        Intent de=new Intent(this, ApproveBeneficiary.class);
        PendingBeneficiaryRecords cf =precords.get(position);
        de.putExtra(id,cf.getId());
        startActivity(de);
    }
}
package com.example.dayflow;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class LeaderboardActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private LeaderboardAdapter adapter;
    private List<UserScore> userList;
    private DatabaseReference dbRef;
    private TextView loadingText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_leaderboard);

        // 1. Initialize UI
        recyclerView = findViewById(R.id.leaderboardRecyclerView);
        loadingText = findViewById(R.id.loadingText); // Ensure this ID exists in activity_leaderboard.xml
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        userList = new ArrayList<>();
        adapter = new LeaderboardAdapter(userList);
        recyclerView.setAdapter(adapter);

        if (loadingText != null) {
            loadingText.setVisibility(View.VISIBLE);
            loadingText.setText("Loading Heroes...");
        }

        // 2. Initialize Firebase Reference
        dbRef = FirebaseDatabase.getInstance().getReference("Leaderboard");

        // 3. Fetch Data
        fetchLeaderboardData();
    }

    private void fetchLeaderboardData() {
        dbRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                userList.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    UserScore user = ds.getValue(UserScore.class);
                    if (user != null) {
                        userList.add(user);
                    }
                }

                // Programmatically sort by totalXP descending
                Collections.sort(userList, (o1, o2) -> Integer.compare(o2.totalXP, o1.totalXP));

                if (loadingText != null) {
                    loadingText.setVisibility(userList.isEmpty() ? View.VISIBLE : View.GONE);
                    if (userList.isEmpty()) loadingText.setText("No Heroes Found");
                }

                // Update the UI
                adapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (loadingText != null) loadingText.setVisibility(View.GONE);
                Toast.makeText(LeaderboardActivity.this, "Database Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
}
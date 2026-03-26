package com.example.dayflow;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;

public class RewardsActivity extends AppCompatActivity {

    private int userTotalXP; // We now use the Total XP
    private SharedPreferences prefs;
    private TextView txtCurrentXP;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_rewards);

        // 1. Initialize SharedPreferences
        prefs = getSharedPreferences("FocusQuestData", MODE_PRIVATE);

        // 2. LOAD TOTAL XP (This matches the 'totalXP' saved in MainActivity)
        userTotalXP = prefs.getInt("totalXP", 0);

        // 3. UI Binding
        txtCurrentXP = findViewById(R.id.txtAvailableXP);
        updateXPDisplay();

        RecyclerView rv = findViewById(R.id.rewardsRecyclerView);
        rv.setLayoutManager(new LinearLayoutManager(this));

        // 4. Define Rewards
        List<Reward> list = new ArrayList<>();
        list.add(new Reward("Coffee Break", 50, "Common", "#4ADE80"));
        list.add(new Reward("1 Hour Gaming", 150, "Rare", "#A855F7"));
        list.add(new Reward("Cheat Meal", 300, "Epic", "#F87171"));
        list.add(new Reward("New Game", 1000, "Legendary", "#EAB308"));

        // 5. Setup Adapter with the Shake Animation logic
        RewardAdapter adapter = new RewardAdapter(list, (reward, cardView) -> {
            if (userTotalXP >= reward.getCost()) {
                // SUCCESS: Subtract from Total XP
                userTotalXP -= reward.getCost();
                saveXP();
                updateXPDisplay();
                Toast.makeText(this, "🎁 Unlocked: " + reward.getName(), Toast.LENGTH_LONG).show();
            } else {
                // FAILURE: Shake the card
                Animation shake = AnimationUtils.loadAnimation(this, R.anim.shake);
                cardView.startAnimation(shake);
                Toast.makeText(this, "⚠️ Need " + (reward.getCost() - userTotalXP) + " more XP!", Toast.LENGTH_SHORT).show();
            }
        });

        rv.setAdapter(adapter);
    }

    private void updateXPDisplay() {
        txtCurrentXP.setText("Total XP: " + userTotalXP);
    }

    private void saveXP() {
        // Save back to the same key used by MainActivity
        prefs.edit().putInt("totalXP", userTotalXP).apply();
    }
}
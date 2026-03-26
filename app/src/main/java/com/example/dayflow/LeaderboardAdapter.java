package com.example.dayflow;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class LeaderboardAdapter extends RecyclerView.Adapter<LeaderboardAdapter.ViewHolder> {
    private List<UserScore> list;

    public LeaderboardAdapter(List<UserScore> list) { this.list = list; }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_leaderboard, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        UserScore user = list.get(position);

        holder.rank.setText(String.valueOf(position + 1));
        holder.name.setText(user.name);
        holder.score.setText(user.totalXP + " Total XP");
        holder.streak.setText("🔥 " + user.streak);

        // --- VISUAL POLISH: Highlight Top 3 ---
        if (position == 0) {
            holder.rank.setTextColor(Color.parseColor("#FFD700")); // Gold
            holder.rank.setTextSize(22);
        } else if (position == 1) {
            holder.rank.setTextColor(Color.parseColor("#C0C0C0")); // Silver
        } else if (position == 2) {
            holder.rank.setTextColor(Color.parseColor("#CD7F32")); // Bronze
        } else {
            holder.rank.setTextColor(Color.WHITE);
            holder.rank.setTextSize(18);
        }
    }

    @Override
    public int getItemCount() { return list.size(); }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView rank, name, score, streak;
        public ViewHolder(View itemView) {
            super(itemView);
            rank = itemView.findViewById(R.id.txtRank);
            name = itemView.findViewById(R.id.txtUserName);
            score = itemView.findViewById(R.id.txtUserScore);
            streak = itemView.findViewById(R.id.txtUserStreak);
        }
    }
}

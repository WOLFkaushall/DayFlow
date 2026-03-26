package com.example.dayflow;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.card.MaterialCardView;
import java.util.List;

public class HabitAdapter extends RecyclerView.Adapter<HabitAdapter.HabitViewHolder> {
    private List<Quest> habits;
    private OnQuestCompleteListener listener;

    public interface OnQuestCompleteListener {
        void onQuestComplete(int position);
    }

    public HabitAdapter(List<Quest> habits, OnQuestCompleteListener listener) {
        this.habits = habits;
        this.listener = listener;
    }

    @NonNull
    @Override
    public HabitViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_habit, parent, false);
        return new HabitViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull HabitViewHolder holder, int position) {
        Quest quest = habits.get(position);
        holder.title.setText(quest.title);

        int reward = quest.isHard ? 50 : 25;
        holder.xpReward.setText("+" + reward + " XP");

        // Dynamic Color Styling
        int questColor = Color.parseColor(quest.taskColor != null ? quest.taskColor : "#64FFDA");
        holder.card.setStrokeColor(questColor);
        holder.locationText.setTextColor(questColor);
        holder.xpReward.setTextColor(questColor);
        holder.btnDone.setImageTintList(ColorStateList.valueOf(questColor));

        if (quest.lat != 0 && quest.lon != 0) {
            holder.locationText.setText("📍 Active Zone");
        } else {
            holder.locationText.setText("No Location Set");
            holder.locationText.setTextColor(Color.GRAY);
        }

        holder.btnDone.setOnClickListener(v -> {
            if (listener != null) {
                listener.onQuestComplete(position);
            }
        });
    }

    @Override
    public int getItemCount() { return habits != null ? habits.size() : 0; }

    static class HabitViewHolder extends RecyclerView.ViewHolder {
        TextView title, locationText, xpReward;
        ImageButton btnDone;
        MaterialCardView card;

        HabitViewHolder(View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.habitTitle);
            locationText = itemView.findViewById(R.id.txtQuestLocation);
            xpReward = itemView.findViewById(R.id.habitXP);
            btnDone = itemView.findViewById(R.id.btnDone);
            card = (MaterialCardView) itemView;
        }
    }
}

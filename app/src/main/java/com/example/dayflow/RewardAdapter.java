package com.example.dayflow;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class RewardAdapter extends RecyclerView.Adapter<RewardAdapter.ViewHolder> {
    private List<Reward> rewards;
    private OnClaimListener listener;

    // MODIFIED: Added View to the interface parameters
    public interface OnClaimListener {
        void onClaim(Reward reward, View cardView);
    }

    public RewardAdapter(List<Reward> rewards, OnClaimListener listener) {
        this.rewards = rewards;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_reward, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Reward r = rewards.get(position);
        holder.name.setText(r.getName());
        holder.cost.setText("Cost: " + r.getCost() + " XP");
        holder.rarity.setText(r.getRarity().toUpperCase());

        int color = Color.parseColor(r.getHexColor());
        holder.rarity.setTextColor(color);
        holder.indicator.setBackgroundColor(color);

        // MODIFIED: Passing holder.itemView (the whole card) to the listener
        holder.btn.setOnClickListener(v -> listener.onClaim(r, holder.itemView));
    }

    @Override
    public int getItemCount() { return rewards.size(); }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView name, cost, rarity;
        View indicator;
        Button btn;
        public ViewHolder(View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.txtRewardName);
            cost = itemView.findViewById(R.id.txtRewardCost);
            rarity = itemView.findViewById(R.id.txtRarity);
            indicator = itemView.findViewById(R.id.rarityIndicator);
            btn = itemView.findViewById(R.id.btnClaim);
        }
    }
}
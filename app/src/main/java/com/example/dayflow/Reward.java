package com.example.dayflow;

public class Reward {
    private String name;
    private int cost;
    private String rarity; // Common, Rare, Legendary
    private String hexColor;

    public Reward(String name, int cost, String rarity, String hexColor) {
        this.name = name;
        this.cost = cost;
        this.rarity = rarity;
        this.hexColor = hexColor;
    }

    public String getName() { return name; }
    public int getCost() { return cost; }
    public String getRarity() { return rarity; }
    public String getHexColor() { return hexColor; }
}
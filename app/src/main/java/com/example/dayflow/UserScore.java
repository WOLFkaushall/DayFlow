package com.example.dayflow;

public class UserScore {
    public String name;
    public int totalXP;
    public int level;
    public int streak;

    // Required empty constructor for Firebase
    public UserScore() {}

    public UserScore(String name, int totalXP, int level, int streak) {
        this.name = name;
        this.totalXP = totalXP;
        this.level = level;
        this.streak = streak;
    }
}
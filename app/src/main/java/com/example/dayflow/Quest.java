package com.example.dayflow;

public class Quest {
    public String title;
    public double lat;
    public double lon;
    public String locationNickname;
    public boolean isHard;
    public String taskColor;

    public Quest(String title, double lat, double lon) {
        this(title, lat, lon, false, "#64FFDA");
    }

    public Quest(String title, double lat, double lon, boolean isHard, String taskColor) {
        this.title = title;
        this.lat = lat;
        this.lon = lon;
        this.isHard = isHard;
        this.taskColor = taskColor != null ? taskColor : "#64FFDA";
        this.locationNickname = "📍 Location Locked";
    }
}
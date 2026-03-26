package com.example.dayflow;

import android.Manifest;
import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.preference.PreferenceManager;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import org.osmdroid.config.Configuration;
import org.osmdroid.events.MapEventsReceiver;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.MapEventsOverlay;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider;
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class MainActivity extends AppCompatActivity implements HabitAdapter.OnQuestCompleteListener {

    private List<Quest> questList;
    private HabitAdapter adapter;
    private int currentXP, currentLevel, totalXP, currentStreak;
    private SharedPreferences prefs;
    private ProgressBar progressBar;
    private TextView levelText, xpText, streakText, helperHint;
    private ImageButton btnProfile;
    private MaterialButton btnHomePin, btnWorkPin, btnFavPin;
    private FirebaseAuth mAuth;
    private GoogleSignInClient mGoogleSignInClient;
    private ActivityResultLauncher<Intent> galleryLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Configuration.getInstance().setUserAgentValue(getPackageName());
        Configuration.getInstance().load(this, PreferenceManager.getDefaultSharedPreferences(this));

        setContentView(R.layout.activity_main);

        mAuth = FirebaseAuth.getInstance();
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            goToLogin();
            return;
        }

        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail()
                .build();
        mGoogleSignInClient = GoogleSignIn.getClient(this, gso);

        prefs = getSharedPreferences("DayFlowData", MODE_PRIVATE);
        loadData();
        initializeUserIdentity();

        progressBar = findViewById(R.id.levelProgress);
        levelText = findViewById(R.id.levelTitle);
        xpText = findViewById(R.id.xpText);
        streakText = findViewById(R.id.streakText);
        btnProfile = findViewById(R.id.btnProfile);
        btnHomePin = findViewById(R.id.btnHomePin);
        btnWorkPin = findViewById(R.id.btnWorkPin);
        btnFavPin = findViewById(R.id.btnFavPin);
        helperHint = findViewById(R.id.helperHint);

        loadProfileImage();

        galleryLauncher = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
            if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                Uri imageUri = result.getData().getData();
                try {
                    getContentResolver().takePersistableUriPermission(imageUri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    btnProfile.setImageURI(imageUri);
                    String uid = mAuth.getCurrentUser().getUid();
                    prefs.edit().putString(uid + "_profile_uri", imageUri.toString()).apply();
                } catch (Exception e) {
                    Toast.makeText(this, "Error saving image", Toast.LENGTH_SHORT).show();
                }
            }
        });

        btnProfile.setOnClickListener(v -> showProfileOptions());

        RecyclerView recyclerView = findViewById(R.id.recyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new HabitAdapter(questList, this);
        recyclerView.setAdapter(adapter);

        btnHomePin.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.CONFIRM);
            useQuickPin("Home");
        });
        btnHomePin.setOnLongClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            saveCurrentLocationAsPin("Home");
            showSaveFeedback();
            return true;
        });

        btnWorkPin.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.CONFIRM);
            useQuickPin("Work");
        });
        btnWorkPin.setOnLongClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            saveCurrentLocationAsPin("Work");
            showSaveFeedback();
            return true;
        });

        btnFavPin.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.CONFIRM);
            useQuickPin("Fav");
        });
        btnFavPin.setOnLongClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            saveCurrentLocationAsPin("Fav");
            showSaveFeedback();
            return true;
        });

        findViewById(R.id.btnLeaderboard).setOnClickListener(v -> startActivity(new Intent(this, LeaderboardActivity.class)));
        findViewById(R.id.btnSetHabit).setOnClickListener(v -> showOSMDialog());

        checkPermissionsAndStartLocation();
        updateUI();
    }

    private void showSaveFeedback() {
        if (helperHint == null) return;
        helperHint.setText("Location Saved!");
        helperHint.setTextColor(Color.WHITE);
        helperHint.setAlpha(1.0f);

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            helperHint.setText("Long-press a tile to save your current location.");
            helperHint.setTextColor(Color.parseColor("#B364FFDA"));
        }, 2000);
    }

    private void initializeUserIdentity() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        String uid = user.getUid();
        if (!prefs.contains(uid + "_userName")) {
            String name = user.getDisplayName();
            if (name == null || name.isEmpty()) {
                if (user.getEmail() != null) {
                    name = user.getEmail().split("@")[0];
                } else {
                    name = "Explorer";
                }
            }
            prefs.edit().putString(uid + "_userName", name).apply();
            syncToFirebase();
        }
    }

    private void useQuickPin(String type) {
        String uid = mAuth.getCurrentUser().getUid();
        double lat = Double.longBitsToDouble(prefs.getLong(uid + "_" + type + "_lat", Double.doubleToRawLongBits(-1.0)));
        double lon = Double.longBitsToDouble(prefs.getLong(uid + "_" + type + "_lon", Double.doubleToRawLongBits(-1.0)));

        if (lat != -1.0 && lon != -1.0) {
            String title = type.equalsIgnoreCase("Fav") ? "FAVORITE QUEST" : type.toUpperCase() + " TASK";
            questList.add(new Quest(title, lat, lon, false, "#64FFDA"));
            adapter.notifyDataSetChanged();
            saveData();
            Toast.makeText(this, "⚡ Quick-Quest Activated: " + type, Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "Long-press to set your " + type + " location!", Toast.LENGTH_LONG).show();
        }
    }

    private void saveCurrentLocationAsPin(String type) {
        LocationManager lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, 101);
            return;
        }
        Location loc = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER);
        if (loc == null) loc = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);

        if (loc != null) {
            String uid = mAuth.getCurrentUser().getUid();
            prefs.edit()
                    .putLong(uid + "_" + type + "_lat", Double.doubleToRawLongBits(loc.getLatitude()))
                    .putLong(uid + "_" + type + "_lon", Double.doubleToRawLongBits(loc.getLongitude()))
                    .apply();
        } else {
            Toast.makeText(this, "Searching for GPS signal...", Toast.LENGTH_SHORT).show();
        }
    }

    private void showOSMDialog() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Please enable GPS to pin location.", Toast.LENGTH_SHORT).show();
            return;
        }

        FusedLocationProviderClient fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        fusedLocationClient.getLastLocation().addOnSuccessListener(this, location -> {
            GeoPoint userPoint;
            if (location != null) {
                userPoint = new GeoPoint(location.getLatitude(), location.getLongitude());
            } else {
                LocationManager lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
                Location lastLoc = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER);
                if (lastLoc == null) lastLoc = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
                userPoint = (lastLoc != null) ? new GeoPoint(lastLoc.getLatitude(), lastLoc.getLongitude()) : new GeoPoint(0.0, 0.0);
            }
            renderMapDialog(userPoint);
        });
    }

    private void renderMapDialog(GeoPoint userPoint) {
        float density = getResources().getDisplayMetrics().density;
        int p20 = (int) (20 * density);
        int m16 = (int) (16 * density);
        int r8 = (int) (8 * density);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#0A192F"));
        root.setPadding(p20, p20, p20, p20);

        // 1. Search Bar Section
        LinearLayout searchRow = new LinearLayout(this);
        searchRow.setOrientation(LinearLayout.HORIZONTAL);
        searchRow.setGravity(Gravity.CENTER_VERTICAL);

        EditText searchIn = new EditText(this);
        searchIn.setHint("Search Location...");
        searchIn.setHintTextColor(Color.GRAY);
        searchIn.setTextColor(Color.WHITE);
        GradientDrawable inputBg = new GradientDrawable();
        inputBg.setColor(Color.parseColor("#112240"));
        inputBg.setCornerRadius(r8);
        searchIn.setBackground(inputBg);
        searchIn.setPadding(p20/2, p20/2, p20/2, p20/2);
        searchRow.addView(searchIn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f));

        ImageButton btnSearch = new ImageButton(this);
        btnSearch.setImageResource(android.R.drawable.ic_menu_search);
        btnSearch.setBackground(null);
        btnSearch.setColorFilter(Color.parseColor("#64FFDA"));
        btnSearch.setPadding(p20/2, 0, 0, 0);
        searchRow.addView(btnSearch);
        root.addView(searchRow);

        // Spacer 16dp
        View s1 = new View(this);
        root.addView(s1, new LinearLayout.LayoutParams(1, m16));

        // 2. Task Name Section
        EditText titleIn = new EditText(this);
        titleIn.setHint("Quest Name (e.g., Grocery Run)");
        titleIn.setHintTextColor(Color.GRAY);
        titleIn.setTextColor(Color.WHITE);
        GradientDrawable titleBg = new GradientDrawable();
        titleBg.setColor(Color.parseColor("#112240"));
        titleBg.setCornerRadius(r8);
        titleIn.setBackground(titleBg);
        titleIn.setPadding(p20/2, p20/2, p20/2, p20/2);
        root.addView(titleIn);

        // Spacer 16dp
        View s2 = new View(this);
        root.addView(s2, new LinearLayout.LayoutParams(1, m16));

        // 3. Color Selection Section
        TextView colorLabel = new TextView(this);
        colorLabel.setText("Identify with Color:");
        colorLabel.setTextColor(Color.parseColor("#64FFDA"));
        colorLabel.setTextSize(12);
        colorLabel.setGravity(Gravity.CENTER);
        root.addView(colorLabel);

        LinearLayout colorRow = new LinearLayout(this);
        colorRow.setOrientation(LinearLayout.HORIZONTAL);
        colorRow.setGravity(Gravity.CENTER);
        colorRow.setPadding(0, (int)(8*density), 0, (int)(8*density));

        final String[] selectedColor = {"#64FFDA"};
        String[] colors = {"#FF5252", "#4CAF50", "#2196F3", "#FFEB3B", "#64FFDA"};
        final View[] colorViews = new View[colors.length];

        for (int i = 0; i < colors.length; i++) {
            final String colorHex = colors[i];
            final View colorTile = new View(this);
            int size = (int) (32 * density);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
            lp.setMargins((int)(6*density), 0, (int)(6*density), 0);
            colorTile.setLayoutParams(lp);

            GradientDrawable gd = new GradientDrawable();
            gd.setShape(GradientDrawable.OVAL);
            gd.setColor(Color.parseColor(colorHex));
            if (colorHex.equals("#64FFDA")) gd.setStroke((int)(3*density), Color.WHITE);
            colorTile.setBackground(gd);

            colorTile.setOnClickListener(v -> {
                selectedColor[0] = colorHex;
                for (View cv : colorViews) {
                    ((GradientDrawable)cv.getBackground()).setStroke(0, Color.TRANSPARENT);
                }
                ((GradientDrawable)colorTile.getBackground()).setStroke((int)(3*density), Color.WHITE);
            });
            colorViews[i] = colorTile;
            colorRow.addView(colorTile);
        }
        root.addView(colorRow);

        // Spacer 16dp
        View s3 = new View(this);
        root.addView(s3, new LinearLayout.LayoutParams(1, m16));

        // 4. Map View Section (Weighted)
        final MapView map = new MapView(this);
        map.setMultiTouchControls(true);
        ColorMatrix matrix = new ColorMatrix();
        matrix.setSaturation(0);
        map.getOverlayManager().getTilesOverlay().setColorFilter(new ColorMatrixColorFilter(matrix));
        root.addView(map, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1.0f));

        final MyLocationNewOverlay locationOverlay = new MyLocationNewOverlay(new GpsMyLocationProvider(this), map);
        locationOverlay.enableMyLocation();
        map.getOverlays().add(locationOverlay);
        
        // Fix: Set Initial Center and Zoom
        map.getController().setZoom(18.0);
        map.getController().setCenter(userPoint);

        // 5. Quick Pins Row
        LinearLayout pinButtons = new LinearLayout(this);
        pinButtons.setOrientation(LinearLayout.HORIZONTAL);
        pinButtons.setPadding(0, (int)(12*density), 0, (int)(12*density));

        final GeoPoint[] pickedPoint = new GeoPoint[1];
        String uid = mAuth.getCurrentUser().getUid();

        View.OnClickListener pinClick = v -> {
            String tag = (String) v.getTag();
            double lat = Double.longBitsToDouble(prefs.getLong(uid + "_" + tag + "_lat", Double.doubleToRawLongBits(-1.0)));
            double lon = Double.longBitsToDouble(prefs.getLong(uid + "_" + tag + "_lon", Double.doubleToRawLongBits(-1.0)));
            if (lat != -1.0) {
                GeoPoint gp = new GeoPoint(lat, lon);
                map.getController().animateTo(gp);
                dropMarker(map, gp, pickedPoint);
            } else {
                Toast.makeText(this, tag + " location not set!", Toast.LENGTH_SHORT).show();
            }
        };

        String[] pinTypes = {"Home", "Work", "Fav"};
        for (String type : pinTypes) {
            MaterialButton b = new MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
            b.setText(type.toUpperCase());
            b.setTag(type);
            b.setTextColor(Color.WHITE);
            b.setTextSize(10);
            b.setStrokeColor(android.content.res.ColorStateList.valueOf(Color.WHITE));
            b.setOnClickListener(pinClick);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f);
            if (!type.equals("Home")) lp.setMarginStart((int)(4*density));
            pinButtons.addView(b, lp);
        }
        root.addView(pinButtons);

        // 6. Confirm Button (Bottom)
        MaterialButton btnSave = new MaterialButton(this);
        btnSave.setText("SAVE TASK");
        btnSave.setTypeface(null, Typeface.BOLD);
        btnSave.setTextColor(Color.parseColor("#0A192F"));
        btnSave.setBackgroundColor(Color.parseColor("#64FFDA"));
        btnSave.setCornerRadius(r8);
        root.addView(btnSave, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int)(55*density)));

        // --- Interaction Logic ---
        map.getOverlays().add(new MapEventsOverlay(new MapEventsReceiver() {
            @Override public boolean singleTapConfirmedHelper(GeoPoint p) { dropMarker(map, p, pickedPoint); return true; }
            @Override public boolean longPressHelper(GeoPoint p) { return false; }
        }));

        btnSearch.setOnClickListener(v -> {
            String locationName = searchIn.getText().toString().trim();
            if (!locationName.isEmpty()) {
                Geocoder geocoder = new Geocoder(this, Locale.getDefault());
                try {
                    List<Address> addresses = geocoder.getFromLocationName(locationName, 1);
                    if (addresses != null && !addresses.isEmpty()) {
                        Address address = addresses.get(0);
                        GeoPoint gp = new GeoPoint(address.getLatitude(), address.getLongitude());
                        map.getController().animateTo(gp);
                        dropMarker(map, gp, pickedPoint);
                    } else {
                        Toast.makeText(this, "Location not found", Toast.LENGTH_SHORT).show();
                    }
                } catch (IOException e) {
                    Toast.makeText(this, "Search error", Toast.LENGTH_SHORT).show();
                }
            }
        });

        AlertDialog dialog = new MaterialAlertDialogBuilder(this, com.google.android.material.R.style.Theme_Material3_DayNight_NoActionBar)
                .setView(root)
                .create();

        btnSave.setOnClickListener(v -> {
            if (pickedPoint[0] != null) {
                String name = titleIn.getText().toString().trim();
                if (name.isEmpty()) name = "Midnight Quest";
                questList.add(new Quest(name, pickedPoint[0].getLatitude(), pickedPoint[0].getLongitude(), false, selectedColor[0]));
                adapter.notifyDataSetChanged();
                saveData();
                dialog.dismiss();
                Toast.makeText(this, "Quest Live!", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Please select a location first!", Toast.LENGTH_SHORT).show();
            }
        });

        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
    }

    private void dropMarker(MapView map, GeoPoint p, GeoPoint[] pickedPoint) {
        map.getOverlays().removeIf(o -> o instanceof Marker);
        Marker m = new Marker(map);
        m.setPosition(p);
        m.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        m.setIcon(getResources().getDrawable(R.drawable.ic_trophy));
        map.getOverlays().add(m);
        pickedPoint[0] = p;
        map.invalidate();
    }

    private void checkPermissionsAndStartLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.POST_NOTIFICATIONS
            }, 101);
        } else {
            startLocationTracking();
        }
    }

    private void startLocationTracking() {
        LocationManager lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        try {
            lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 30000, 10, new LocationListener() {
                @Override
                public void onLocationChanged(@NonNull Location location) {
                    new Thread(() -> {
                        for (Quest q : questList) {
                            float[] dist = new float[1];
                            Location.distanceBetween(location.getLatitude(), location.getLongitude(), q.lat, q.lon, dist);
                            if (dist[0] < 50) {
                                new Handler(Looper.getMainLooper()).post(() -> triggerNotification(q.title));
                            }
                        }
                    }).start();
                }
            });
        } catch (SecurityException e) { e.printStackTrace(); }
    }

    private void triggerNotification(String name) {
        String channelId = "quest_notif";
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            android.app.NotificationManager nm = getSystemService(android.app.NotificationManager.class);
            if (nm.getNotificationChannel(channelId) == null) {
                android.app.NotificationChannel channel = new android.app.NotificationChannel(channelId, "Quests", android.app.NotificationManager.IMPORTANCE_HIGH);
                nm.createNotificationChannel(channel);
            }
        }

        NotificationCompat.Builder b = new NotificationCompat.Builder(this, channelId)
                .setSmallIcon(R.drawable.ic_trophy)
                .setContentTitle("Zone Breached!")
                .setContentText("Target: " + name)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true);

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
            NotificationManagerCompat.from(this).notify((int)System.currentTimeMillis(), b.build());
        }
    }

    @Override
    public void onQuestComplete(int position) {
        Quest completed = questList.get(position);
        int reward = completed.isHard ? 50 : 25;
        
        questList.remove(position);
        adapter.notifyDataSetChanged();
        
        currentXP += reward;
        totalXP += reward;
        updateStreakOnCompletion();

        if (currentXP >= 100) {
            currentLevel++;
            currentXP -= 100;
        }

        updateUI();
        saveData();
        syncToFirebase();
        showCelebration(reward);
    }

    private void showCelebration(int xpEarned) {
        View root = findViewById(android.R.id.content);
        root.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        new Handler(Looper.getMainLooper()).postDelayed(() -> 
            root.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS), 150);

        MediaPlayer mp = MediaPlayer.create(this, R.raw.level_up);
        if (mp != null) {
            mp.setOnCompletionListener(MediaPlayer::release);
            mp.start();
        }

        final FrameLayout overlay = new FrameLayout(this);
        addContentView(overlay, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        
        Random random = new Random();
        int particleCount = 20;
        for (int i = 0; i < particleCount; i++) {
            ImageView particle = new ImageView(this);
            particle.setImageResource(R.drawable.ic_trophy);
            particle.setColorFilter(Color.parseColor("#64FFDA"));
            int size = 40 + random.nextInt(60);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(size, size);
            lp.gravity = Gravity.CENTER;
            particle.setLayoutParams(lp);
            overlay.addView(particle);

            float angle = (float) (random.nextDouble() * 2 * Math.PI);
            float distance = 300 + random.nextInt(500);
            float targetX = (float) (Math.cos(angle) * distance);
            float targetY = (float) (Math.sin(angle) * distance);

            PropertyValuesHolder pvhX = PropertyValuesHolder.ofFloat(View.TRANSLATION_X, targetX);
            PropertyValuesHolder pvhY = PropertyValuesHolder.ofFloat(View.TRANSLATION_Y, targetY);
            PropertyValuesHolder pvhAlpha = PropertyValuesHolder.ofFloat(View.ALPHA, 1f, 0f);
            PropertyValuesHolder pvhScaleX = PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 2f);
            PropertyValuesHolder pvhScaleY = PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 2f);
            PropertyValuesHolder pvhRotation = PropertyValuesHolder.ofFloat(View.ROTATION, 0f, 360f);

            ObjectAnimator animator = ObjectAnimator.ofPropertyValuesHolder(particle, pvhX, pvhY, pvhAlpha, pvhScaleX, pvhScaleY, pvhRotation);
            animator.setDuration(1000 + random.nextInt(500));
            animator.setInterpolator(new AccelerateDecelerateInterpolator());
            animator.start();
        }

        new Handler(Looper.getMainLooper()).postDelayed(() -> ((ViewGroup)overlay.getParent()).removeView(overlay), 2000);

        View dialogView = getLayoutInflater().inflate(R.layout.dialog_celebration, null);
        TextView tvMsg = dialogView.findViewById(R.id.tvCelebrationMsg);
        tvMsg.setText("You earned " + xpEarned + " XP! Keep the flow going!");

        AlertDialog dialog = new MaterialAlertDialogBuilder(this, com.google.android.material.R.style.Theme_Material3_DayNight_NoActionBar)
                .setView(dialogView)
                .setCancelable(false)
                .create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }
        
        dialog.show();

        new Handler(Looper.getMainLooper()).postDelayed(dialog::dismiss, 3000);
    }

    private void updateStreakOnCompletion() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;
        String uid = user.getUid();
        long lastTime = prefs.getLong(uid + "_last_quest_time", 0);
        long currentTime = System.currentTimeMillis();
        long diff = currentTime - lastTime;
        long oneDayMillis = 24 * 60 * 60 * 1000;

        if (diff >= oneDayMillis && diff < (oneDayMillis * 2)) {
            currentStreak++;
        } else if (diff >= (oneDayMillis * 2)) {
            currentStreak = 1;
        } else if (lastTime == 0) {
            currentStreak = 1;
        }
        prefs.edit().putLong(uid + "_last_quest_time", currentTime).apply();
    }

    private void syncToFirebase() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user != null) {
            String uid = user.getUid();
            String name = prefs.getString(uid + "_userName", user.getDisplayName());
            if (name == null || name.isEmpty()) {
                if (user.getEmail() != null) {
                    name = user.getEmail().split("@")[0];
                } else {
                    name = "Explorer";
                }
            }
            DatabaseReference ref = FirebaseDatabase.getInstance().getReference("Leaderboard");
            ref.child(uid).setValue(new UserScore(name, totalXP, currentLevel, currentStreak));
        }
    }

    private void updateUI() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;
        String uid = user.getUid();
        String name = prefs.getString(uid + "_userName", "New User");
        levelText.setText(name + " | LVL " + currentLevel);
        xpText.setText(currentXP + " / 100 XP");
        progressBar.setProgress(currentXP);
        if (streakText != null) streakText.setText("🔥 " + currentStreak);
    }

    private void loadProfileImage() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user != null) {
            String uriStr = prefs.getString(user.getUid() + "_profile_uri", null);
            if (uriStr != null) {
                try {
                    btnProfile.setImageURI(Uri.parse(uriStr));
                } catch (Exception e) {
                    btnProfile.setImageResource(R.drawable.ic_person);
                }
            }
        }
    }

    private void showProfileOptions() {
        String[] options = {"Edit Name", "Change Profile Picture", "Logout"};
        new MaterialAlertDialogBuilder(this)
                .setTitle("Profile Identity")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) showEditNameDialog();
                    else if (which == 1) openGallery();
                    else logout();
                }).show();
    }

    private void showEditNameDialog() {
        final EditText input = new EditText(this);
        String uid = mAuth.getCurrentUser().getUid();
        input.setText(prefs.getString(uid + "_userName", ""));
        
        new MaterialAlertDialogBuilder(this)
                .setTitle("Edit Name")
                .setView(input)
                .setPositiveButton("Save", (dialog, which) -> {
                    String newName = input.getText().toString().trim();
                    if (!newName.isEmpty()) {
                        prefs.edit().putString(uid + "_userName", newName).apply();
                        updateUI();
                        syncToFirebase();
                        Toast.makeText(this, "Name updated!", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        galleryLauncher.launch(intent);
    }

    private void logout() {
        saveData();
        syncToFirebase();
        mAuth.signOut();
        mGoogleSignInClient.signOut().addOnCompleteListener(this, task -> goToLogin());
    }

    private void goToLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void saveData() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;
        String uid = user.getUid();
        prefs.edit()
                .putInt(uid + "_xp", currentXP)
                .putInt(uid + "_level", currentLevel)
                .putInt(uid + "_totalXP", totalXP)
                .putInt(uid + "_streak", currentStreak)
                .putString(uid + "_quests", new Gson().toJson(questList))
                .apply();
    }

    private void loadData() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            questList = new ArrayList<>();
            return;
        }
        String uid = user.getUid();
        currentXP = prefs.getInt(uid + "_xp", 0);
        currentLevel = prefs.getInt(uid + "_level", 1);
        totalXP = prefs.getInt(uid + "_totalXP", 0);
        currentStreak = prefs.getInt(uid + "_streak", 0);
        String json = prefs.getString(uid + "_quests", null);
        if (json == null) {
            questList = new ArrayList<>();
        } else {
            questList = new Gson().fromJson(json, new TypeToken<List<Quest>>(){}.getType());
        }
    }
}

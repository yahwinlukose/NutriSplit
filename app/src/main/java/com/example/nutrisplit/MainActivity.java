package com.example.nutrisplit;

import android.Manifest;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.Calendar;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Intent;

public class MainActivity extends AppCompatActivity {

    // UI Elements
    private TextView tvEggCount, tvProtein, tvWeeklyStats, tvMonthlyStats;
    private Button btnAddEgg, btnReset, btnUndo;

    // Preferences
    private SharedPreferences prefs;
    private static final String PREF_NAME = "NutriSplitPrefs";

    // Keys
    private static final String KEY_EGG_COUNT = "eggCount";
    private static final String KEY_WEEKLY_EGGS = "weeklyEggs";
    private static final String KEY_MONTHLY_EGGS = "monthlyEggs";
    private static final String KEY_LAST_DATE = "lastDate";
    private static final String KEY_LAST_WEEK = "lastWeek";
    private static final String KEY_LAST_MONTH = "lastMonth";

    // Constants
    private static final int PROTEIN_PER_EGG = 6;

    // State
    private int eggCount = 0;

    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    scheduleDailyReminder();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        bindViews();
        prefs = getSharedPreferences(PREF_NAME, MODE_PRIVATE);

        handleAutoResets();
        loadEggCount();
        checkNotificationPermission();

        updateUI();

        btnAddEgg.setOnClickListener(v -> addEgg());
        btnReset.setOnClickListener(v -> resetAll());
        btnUndo.setOnClickListener(v -> undoLast());

        handleInsets();
    }

    private void checkNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED) {
                scheduleDailyReminder();
            } else {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        } else {
            scheduleDailyReminder();
        }
    }

    /* ----------------------- CORE LOGIC ----------------------- */

    private void addEgg() {
        eggCount++;

        int weeklyEggs = prefs.getInt(KEY_WEEKLY_EGGS, 0) + 1;
        int monthlyEggs = prefs.getInt(KEY_MONTHLY_EGGS, 0) + 1;

        prefs.edit()
                .putInt(KEY_EGG_COUNT, eggCount)
                .putInt(KEY_WEEKLY_EGGS, weeklyEggs)
                .putInt(KEY_MONTHLY_EGGS, monthlyEggs)
                .putString(KEY_LAST_DATE, getToday())
                .apply();

        updateUI();
    }

    private void undoLast() {
        if (eggCount > 0) {
            eggCount--;
            int weeklyEggs = Math.max(0, prefs.getInt(KEY_WEEKLY_EGGS, 0) - 1);
            int monthlyEggs = Math.max(0, prefs.getInt(KEY_MONTHLY_EGGS, 0) - 1);

            prefs.edit()
                    .putInt(KEY_EGG_COUNT, eggCount)
                    .putInt(KEY_WEEKLY_EGGS, weeklyEggs)
                    .putInt(KEY_MONTHLY_EGGS, monthlyEggs)
                    .apply();

            updateUI();
        }
    }

    private void resetAll() {
        eggCount = 0;

        prefs.edit()
                .putInt(KEY_EGG_COUNT, 0)
                .putInt(KEY_WEEKLY_EGGS, 0)
                .putInt(KEY_MONTHLY_EGGS, 0)
                .putString(KEY_LAST_DATE, getToday())
                .putString(KEY_LAST_WEEK, getCurrentWeek())
                .putString(KEY_LAST_MONTH, getCurrentMonth())
                .apply();

        updateUI();
    }

    private void scheduleDailyReminder() {
        AlarmManager alarmManager = (AlarmManager) getSystemService(ALARM_SERVICE);
        Intent intent = new Intent(this, ReminderReceiver.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                this,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, 21); // 7 PM
        calendar.set(Calendar.MINUTE, 49);
        calendar.set(Calendar.SECOND, 0);

        if (calendar.getTimeInMillis() < System.currentTimeMillis()) {
            calendar.add(Calendar.DAY_OF_YEAR, 1);
        }

        if (alarmManager != null) {
            alarmManager.setRepeating(
                    AlarmManager.RTC_WAKEUP,
                    calendar.getTimeInMillis(),
                    AlarmManager.INTERVAL_DAY,
                    pendingIntent
            );
        }
    }

    private void loadEggCount() {
        eggCount = prefs.getInt(KEY_EGG_COUNT, 0);
    }

    /* ----------------------- AUTO RESET ----------------------- */

    private void handleAutoResets() {
        String today = getToday();
        String currentWeek = getCurrentWeek();
        String currentMonth = getCurrentMonth();

        SharedPreferences.Editor editor = prefs.edit();

        if (!today.equals(prefs.getString(KEY_LAST_DATE, ""))) {
            editor.putInt(KEY_EGG_COUNT, 0);
            editor.putString(KEY_LAST_DATE, today);
        }

        if (!currentWeek.equals(prefs.getString(KEY_LAST_WEEK, ""))) {
            editor.putInt(KEY_WEEKLY_EGGS, 0);
            editor.putString(KEY_LAST_WEEK, currentWeek);
        }

        if (!currentMonth.equals(prefs.getString(KEY_LAST_MONTH, ""))) {
            editor.putInt(KEY_MONTHLY_EGGS, 0);
            editor.putString(KEY_LAST_MONTH, currentMonth);
        }

        editor.apply();
    }

    /* ----------------------- UI ----------------------- */

    private void updateUI() {
        int weeklyEggs = prefs.getInt(KEY_WEEKLY_EGGS, 0);
        int monthlyEggs = prefs.getInt(KEY_MONTHLY_EGGS, 0);

        tvEggCount.setText(getString(R.string.egg_count_display, eggCount));
        tvProtein.setText(getString(R.string.protein_suffix, eggCount * PROTEIN_PER_EGG));

        tvWeeklyStats.setText(getString(R.string.stats_format, weeklyEggs, weeklyEggs * PROTEIN_PER_EGG));
        tvMonthlyStats.setText(getString(R.string.stats_format, monthlyEggs, monthlyEggs * PROTEIN_PER_EGG));
    }

    private void bindViews() {
        tvEggCount = findViewById(R.id.tvEggCount);
        tvProtein = findViewById(R.id.tvProtein);
        tvWeeklyStats = findViewById(R.id.tvWeeklyStats);
        tvMonthlyStats = findViewById(R.id.tvMonthlyStats);
        btnAddEgg = findViewById(R.id.btnAddEgg);
        btnReset = findViewById(R.id.btnReset);
        btnUndo = findViewById(R.id.btnUndo);
    }

    private void handleInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
    }

    /* ----------------------- DATE HELPERS (API 24 SAFE) ----------------------- */

    private String getToday() {
        Calendar cal = Calendar.getInstance();
        int year = cal.get(Calendar.YEAR);
        int month = cal.get(Calendar.MONTH) + 1; // 0-based
        int day = cal.get(Calendar.DAY_OF_MONTH);

        return year + "-" + month + "-" + day;
    }

    private String getCurrentWeek() {
        Calendar cal = Calendar.getInstance();
        int year = cal.get(Calendar.YEAR);
        int week = cal.get(Calendar.WEEK_OF_YEAR);

        return year + "-W" + week;
    }

    private String getCurrentMonth() {
        Calendar cal = Calendar.getInstance();
        int year = cal.get(Calendar.YEAR);
        int month = cal.get(Calendar.MONTH) + 1;

        return year + "-" + month;
    }
}

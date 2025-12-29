package com.example.nutrisplit;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import android.content.SharedPreferences;

public class MainActivity extends AppCompatActivity {

    // UI elements
    private TextView tvEggCount;
    private TextView tvProtein;
    private Button btnAddEgg;
    private Button btnreset;

    // Data
    private int eggCount = 0;
    private SharedPreferences sharedPreferences;
    private static final String PREF_NAME = "NutriSplitPrefs";
    private static final String KEY_EGG_COUNT = "eggCount";

    private static final int PROTEIN_PER_EGG = 6;
    private static final String KEY_LAST_DATE="lastDate";
    private String getTodayDate(){
        return java.time.LocalDate.now().toString();
    }
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        // Bind UI
        tvEggCount = findViewById(R.id.tvEggCount);
        tvProtein = findViewById(R.id.tvProtein);
        btnAddEgg = findViewById(R.id.btnAddEgg);
        btnreset=findViewById(R.id.btnreset);
        sharedPreferences = getSharedPreferences(PREF_NAME, MODE_PRIVATE);


        String today = getTodayDate();
        String lastDate = sharedPreferences.getString(KEY_LAST_DATE, "");

// If new day → reset
        if (!today.equals(lastDate)) {
            eggCount = 0;

            sharedPreferences.edit()
                    .putInt(KEY_EGG_COUNT, eggCount)
                    .putString(KEY_LAST_DATE, today)
                    .apply();
        } else {
            eggCount = sharedPreferences.getInt(KEY_EGG_COUNT, 0);
        }

        updateUI();



        // Button click logic
        btnAddEgg.setOnClickListener(v -> {
            eggCount++;

            sharedPreferences.edit()
                    .putInt(KEY_EGG_COUNT, eggCount)
                    .putString(KEY_LAST_DATE, getTodayDate())
                    .apply();

            updateUI();
        });

        btnreset.setOnClickListener(v -> {
            eggCount=0;
            sharedPreferences.edit()
                    .putInt(KEY_EGG_COUNT,eggCount)
                    .apply();
            updateUI();
        });

        // Handle system insets
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }

    // Updates all UI values in one place
    private void updateUI() {
        int proteinIntake = eggCount * PROTEIN_PER_EGG;

        tvEggCount.setText("Total Eggs: " + eggCount);
        tvProtein.setText("Protein Intake: " + proteinIntake + " g");
    }
}

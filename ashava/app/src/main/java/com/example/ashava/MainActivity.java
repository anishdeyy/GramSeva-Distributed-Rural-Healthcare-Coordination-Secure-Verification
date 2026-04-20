package com.example.ashava;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import com.example.ashava.asha_worker.AshaSignin;
import com.example.ashava.villager_user.UserSignin;
import com.google.android.material.card.MaterialCardView;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // SAFE INSET HANDLING
        View mainView = findViewById(R.id.main);
        if (mainView != null) {
            ViewCompat.setOnApplyWindowInsetsListener(mainView, (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                return insets;
            });
        }

        // NAVIGATION LOGIC
        MaterialCardView cardUser = findViewById(R.id.card_user);
        MaterialCardView cardAsha = findViewById(R.id.card_asha);

        if (cardUser != null) {
            cardUser.setOnClickListener(v -> {
                startActivity(new Intent(MainActivity.this, UserSignin.class));
            });
        }

        if (cardAsha != null) {
            cardAsha.setOnClickListener(v -> {
                // Ensure this path matches your AshaSignin.java package
                startActivity(new Intent(MainActivity.this, AshaSignin.class));
            });
        }
    }
}
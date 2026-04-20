package com.example.ashava.asha_worker;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.ashava.MainActivity;
import com.example.ashava.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class ProfileActivity extends AppCompatActivity {

    private TextInputEditText etName, etPhone, etExtra;
    private TextView tvFixedInfo, tvRole;
    private TextInputLayout tilExtra;
    private MaterialButton btnSave, btnLogout;
    private ProgressBar progressBar;

    private FirebaseFirestore db;
    private String uid;
    private boolean isAshaWorker = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        db = FirebaseFirestore.getInstance();
        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        } else {
            finish();
            return;
        }

        // Initialize UI
        etName = findViewById(R.id.etProfileName);
        etPhone = findViewById(R.id.etProfilePhone);
        etExtra = findViewById(R.id.etProfileExtra);
        tilExtra = findViewById(R.id.tilExtra);
        tvFixedInfo = findViewById(R.id.tvFixedInfo);
        tvRole = findViewById(R.id.tvUserRole);
        btnSave = findViewById(R.id.btnSaveProfile);
        btnLogout = findViewById(R.id.btnLogout);
        progressBar = findViewById(R.id.progressBar);

        // Start role detection
        identifyUserRoleAndLoad();

        btnSave.setOnClickListener(v -> updateProfileData());
        btnLogout.setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            Intent intent = new Intent(this, MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }

    private void identifyUserRoleAndLoad() {
        if (progressBar != null) progressBar.setVisibility(View.VISIBLE);

        // STEP 1: Check if the user exists in the Villagers (users) collection FIRST
        db.collection("users").document(uid).get().addOnSuccessListener(doc -> {
            if (doc.exists()) {
                isAshaWorker = false;
                setupVillagerUI(doc);
                if (progressBar != null) progressBar.setVisibility(View.GONE);
            } else {
                // STEP 2: If not found in villagers, check ASHA workers
                checkAshaWorkerProfile();
            }
        }).addOnFailureListener(e -> checkAshaWorkerProfile());
    }

    private void checkAshaWorkerProfile() {
        db.collection("asha_workers").document(uid).get().addOnSuccessListener(doc -> {
            if (progressBar != null) progressBar.setVisibility(View.GONE);
            if (doc.exists()) {
                isAshaWorker = true;
                setupAshaUI(doc);
            } else {
                Toast.makeText(this, "Profile data not found", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setupVillagerUI(DocumentSnapshot doc) {
        // Change Badge to Blue for Villagers
        tvRole.setText("VILLAGER / CITIZEN");
        tvRole.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#E3F2FD")));
        tvRole.setTextColor(Color.parseColor("#1565C0"));

        // Load Data
        tvFixedInfo.setText("Email: " + doc.getString("email"));
        etName.setText(doc.getString("name"));
        etPhone.setText(doc.getString("phone"));
        etExtra.setText(doc.getString("wardNo"));

        // Configure Extra Field
        tilExtra.setVisibility(View.VISIBLE);
        tilExtra.setHint("Village Ward / Address");
    }

    private void setupAshaUI(DocumentSnapshot doc) {
        // Keep Badge Orange for ASHA
        tvRole.setText("ASHA HEALTH WORKER");
        tvRole.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#FBE9E7")));
        tvRole.setTextColor(Color.parseColor("#E65100"));

        // Load Data
        tvFixedInfo.setText("Worker ID: " + doc.getString("ashaID"));
        etName.setText(doc.getString("workerName"));
        etPhone.setText(doc.getString("phone"));

        // ASHA ID is fixed, so we hide the extra editing field or use it for specialization
        tilExtra.setVisibility(View.GONE);
    }

    private void updateProfileData() {
        String name = etName.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();

        if (name.isEmpty() || phone.isEmpty()) {
            Toast.makeText(this, "Name and Phone are required", Toast.LENGTH_SHORT).show();
            return;
        }

        if (progressBar != null) progressBar.setVisibility(View.VISIBLE);
        Map<String, Object> updates = new HashMap<>();

        if (isAshaWorker) {
            updates.put("workerName", name);
            updates.put("phone", phone);
            db.collection("asha_workers").document(uid).update(updates).addOnSuccessListener(aVoid -> onUpdateSuccess());
        } else {
            updates.put("name", name);
            updates.put("phone", phone);
            updates.put("wardNo", etExtra.getText().toString().trim());
            db.collection("users").document(uid).update(updates).addOnSuccessListener(aVoid -> onUpdateSuccess());
        }
    }

    private void onUpdateSuccess() {
        if (progressBar != null) progressBar.setVisibility(View.GONE);
        Toast.makeText(this, "Profile Updated!", Toast.LENGTH_SHORT).show();
    }
}
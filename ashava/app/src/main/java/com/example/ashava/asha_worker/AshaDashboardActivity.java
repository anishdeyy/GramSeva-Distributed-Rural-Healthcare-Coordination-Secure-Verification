package com.example.ashava.asha_worker;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.telephony.SmsManager;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ashava.MainActivity;
import com.example.ashava.R;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreSettings;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

public class AshaDashboardActivity extends AppCompatActivity {

    private static final int SMS_PERMISSION_CODE = 101;
    private RecyclerView rvTasks;
    private FirebaseFirestore db;
    private List<HealthRequest> taskList;
    private TaskAdapter adapter;
    private String currentAshaId;

    private DrawerLayout drawerLayout;
    private TextView navName, navId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_asha_dashboard);

        // 1. Setup Firebase
        db = FirebaseFirestore.getInstance();
        FirebaseFirestoreSettings settings = new FirebaseFirestoreSettings.Builder()
                .setPersistenceEnabled(true)
                .build();
        db.setFirestoreSettings(settings);

        currentAshaId = FirebaseAuth.getInstance().getCurrentUser().getUid();

        // 2. Setup UI Components
        drawerLayout = findViewById(R.id.drawer_layout);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        NavigationView navigationView = findViewById(R.id.nav_view);
        toolbar.setNavigationOnClickListener(v -> drawerLayout.openDrawer(GravityCompat.START));

        navName = navigationView.findViewById(R.id.nav_name);
        navId = navigationView.findViewById(R.id.nav_id);
        ImageView navProfilePic = navigationView.findViewById(R.id.nav_profile_image);
        MaterialButton btnLogout = findViewById(R.id.btnNavLogout);

        if (navProfilePic != null) {
            navProfilePic.setOnClickListener(v -> startActivity(new Intent(this, ProfileActivity.class)));
        }

        // 3. Setup RecyclerView
        rvTasks = findViewById(R.id.rvTasks);
        rvTasks.setLayoutManager(new LinearLayoutManager(this));
        taskList = new ArrayList<>();
        adapter = new TaskAdapter(taskList, true, this::handleTaskAction);
        rvTasks.setAdapter(adapter);

        // 4. Chip Filters
        findViewById(R.id.chipPending).setOnClickListener(v -> loadTasks("pending"));
        findViewById(R.id.chipInProgress).setOnClickListener(v -> loadTasks("in_progress"));
        findViewById(R.id.chipCompleted).setOnClickListener(v -> loadTasks("completed"));

        loadSidebarData();
        loadTasks("pending");

        btnLogout.setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            Intent intent = new Intent(this, MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });
    }

    private void loadTasks(String status) {
        Query query = "pending".equals(status) ?
                db.collection("requests").whereEqualTo("status", "pending") :
                db.collection("requests").whereEqualTo("status", status).whereEqualTo("ashaId", currentAshaId);

        query.addSnapshotListener((value, error) -> {
            if (error != null) return;
            taskList.clear();
            if (value != null) {
                for (DocumentSnapshot doc : value.getDocuments()) {
                    HealthRequest req = doc.toObject(HealthRequest.class);
                    if (req != null) {
                        req.setRequestId(doc.getId());
                        taskList.add(req);
                    }
                }
            }
            adapter.notifyDataSetChanged();
        });
    }

    // --- CRITICAL FIX: FETCH LATEST STATUS FROM DB TO PREVENT AUTO-COMPLETE ---
    private void handleTaskAction(HealthRequest request) {
        String docId = request.getRequestId();
        if (docId == null) return;

        db.collection("requests").document(docId).get().addOnSuccessListener(doc -> {
            if (doc.exists()) {
                String currentStatus = doc.getString("status");

                if ("pending".equals(currentStatus)) {
                    // Step 1: Accept the task
                    db.collection("requests").document(docId)
                            .update("status", "in_progress", "ashaId", currentAshaId)
                            .addOnSuccessListener(aVoid -> Toast.makeText(this, "Task Accepted!", Toast.LENGTH_SHORT).show());
                }
                else if ("in_progress".equals(currentStatus)) {
                    // Step 2: Trigger OTP System (Permission check first)
                    checkSmsPermissionAndInitiate(request);
                }
            }
        });
    }

    private void checkSmsPermissionAndInitiate(HealthRequest request) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.SEND_SMS}, SMS_PERMISSION_CODE);
        } else {
            initiateOtpVerification(request);
        }
    }

    private void initiateOtpVerification(HealthRequest request) {
        // Generate random OTP
        String generatedOtp = String.valueOf((int) (Math.random() * 900000) + 100000);

        // Save OTP to Firestore so Villager can see it
        db.collection("requests").document(request.getRequestId())
                .update("verificationOtp", generatedOtp)
                .addOnSuccessListener(aVoid -> {

                    // Send SMS to Villager
                    sendSms(request.getPhone(), generatedOtp);

                    // Show Popup Dialog
                    AlertDialog.Builder builder = new AlertDialog.Builder(this);
                    builder.setTitle("Verify Completion");
                    builder.setMessage("Ask the Villager for the OTP sent to their phone.");
                    builder.setCancelable(false); // User must enter OTP or cancel manually

                    final EditText input = new EditText(this);
                    input.setHint("6-digit Code");
                    input.setPadding(50, 40, 50, 40);
                    input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
                    builder.setView(input);

                    builder.setPositiveButton("Verify", (dialog, which) -> {
                        String enteredOtp = input.getText().toString().trim();
                        if (enteredOtp.equals(generatedOtp)) {
                            finalizeTaskCompletion(request.getRequestId());
                        } else {
                            Toast.makeText(this, "Incorrect OTP! Verification failed.", Toast.LENGTH_SHORT).show();
                        }
                    });

                    builder.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());
                    builder.show();
                });
    }

    private void sendSms(String phoneNumber, String otp) {
        if (phoneNumber == null || phoneNumber.isEmpty()) {
            Toast.makeText(this, "No phone number found for Villager!", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            SmsManager smsManager = SmsManager.getDefault();
            String message = "GramSeva: Your service verification OTP is " + otp;
            smsManager.sendTextMessage(phoneNumber, null, message, null, null);
            Toast.makeText(this, "SMS Sent!", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "SMS failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void finalizeTaskCompletion(String requestId) {
        // ONLY place where status changes to completed
        db.collection("requests").document(requestId)
                .update("status", "completed")
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Verified & Completed!", Toast.LENGTH_SHORT).show();
                    loadTasks("in_progress");
                });
    }

    private void loadSidebarData() {
        db.collection("asha_workers").document(currentAshaId).get().addOnSuccessListener(doc -> {
            if (doc.exists()) {
                String name = doc.getString("workerName");
                String id = doc.getString("ashaID");
                if (navName != null) navName.setText(name != null ? name : "Health Worker");
                if (navId != null) navId.setText(id != null ? "ID: " + id : "ID: N/A");
            }
        });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == SMS_PERMISSION_CODE && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Permission granted. Tap 'Complete' again.", Toast.LENGTH_SHORT).show();
        }
    }
}
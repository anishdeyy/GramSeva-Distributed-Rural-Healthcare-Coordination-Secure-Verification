package com.example.ashava.villager_user;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.ashava.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class RequestServiceActivity extends AppCompatActivity {
    private AutoCompleteTextView spinnerServiceType;
    private TextInputEditText etDescription;
    private SwitchMaterial switchUrgent;
    private MaterialButton btnSubmit;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_request_service);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        spinnerServiceType = findViewById(R.id.spinnerServiceType);
        String[] services = {"Vaccination", "Maternal Checkup", "Child Health", "Fever/Flu", "General Consultation"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, services);
        spinnerServiceType.setAdapter(adapter);

        etDescription = findViewById(R.id.etDescription);
        switchUrgent = findViewById(R.id.switchUrgent);
        btnSubmit = findViewById(R.id.btnSubmitRequest);

        btnSubmit.setOnClickListener(v -> submitRequest());
    }

    private void submitRequest() {
        String type = spinnerServiceType.getText().toString();
        String desc = etDescription.getText().toString();
        boolean isUrgent = switchUrgent.isChecked();

        if (TextUtils.isEmpty(type)) {
            Toast.makeText(this, "Please select a service", Toast.LENGTH_SHORT).show();
            return;
        }

        btnSubmit.setEnabled(false); // Prevent double clicks
        String userId = mAuth.getCurrentUser().getUid();

        // --- Fetch User Phone Number First ---
        db.collection("users").document(userId).get().addOnSuccessListener(documentSnapshot -> {
            String userPhone = documentSnapshot.getString("phone");

            if (userPhone == null || userPhone.isEmpty()) {
                Toast.makeText(this, "Profile incomplete. Please add phone number in Profile.", Toast.LENGTH_LONG).show();
                btnSubmit.setEnabled(true);
                return;
            }

            saveRequestToFirestore(userId, userPhone, type, desc, isUrgent);

        }).addOnFailureListener(e -> {
            Toast.makeText(this, "Failed to fetch user profile", Toast.LENGTH_SHORT).show();
            btnSubmit.setEnabled(true);
        });
    }

    private void saveRequestToFirestore(String userId, String userPhone, String type, String desc, boolean isUrgent) {
        String requestId = db.collection("requests").document().getId();

        Map<String, Object> request = new HashMap<>();
        request.put("requestId", requestId);
        request.put("userId", userId);
        request.put("phone", userPhone); // <--- CRITICAL for SMS OTP
        request.put("serviceType", type);
        request.put("description", desc);
        request.put("isUrgent", isUrgent);
        request.put("status", "pending");
        request.put("ashaId", null);
        request.put("verificationOtp", null); // Placeholder for OTP
        request.put("timestamp", FieldValue.serverTimestamp());

        db.collection("requests").document(requestId).set(request)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Request logged! Syncing...", Toast.LENGTH_LONG).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    btnSubmit.setEnabled(true);
                });
    }
}
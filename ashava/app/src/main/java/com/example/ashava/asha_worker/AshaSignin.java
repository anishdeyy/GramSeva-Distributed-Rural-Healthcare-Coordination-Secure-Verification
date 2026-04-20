package com.example.ashava.asha_worker;

import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.ashava.R;
import com.example.ashava.MainActivity;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

public class AshaSignin extends AppCompatActivity {

    private static final int RC_SIGN_IN = 9001;
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$");

    private TextInputLayout tilAshaName, tilAshaID, tilPhone;
    private TextInputEditText etAshaName, etAshaID, etPhone, etEmail, etPassword;
    private MaterialButton btnAction, btnGoogleSignIn;
    private ProgressBar progressBar;
    private TextView tvToggleMode, tvTitle, tvForgotPassword;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private GoogleSignInClient mGoogleSignInClient;

    private boolean isRegisterMode = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_asha_signin);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        // Bind Views
        tilAshaName = findViewById(R.id.til_asha_name);
        tilAshaID = findViewById(R.id.til_asha_id);
        tilPhone = findViewById(R.id.til_phone);
        etAshaName = findViewById(R.id.etAshaName);
        etAshaID = findViewById(R.id.etAshaID);
        etPhone = findViewById(R.id.etPhone);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnAction = findViewById(R.id.btnAction);
        btnGoogleSignIn = findViewById(R.id.btnGoogleSignIn);
        progressBar = findViewById(R.id.progressBar);
        tvToggleMode = findViewById(R.id.tvToggleMode);
        tvTitle = findViewById(R.id.tv_title);
        tvForgotPassword = findViewById(R.id.tvForgotPassword);

        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail()
                .build();
        mGoogleSignInClient = GoogleSignIn.getClient(this, gso);

        // Auto-login check with role validation
        if (mAuth.getCurrentUser() != null) {
            validateUserRole(mAuth.getCurrentUser());
            return;
        }

        updateUI();

        btnAction.setOnClickListener(v -> handleAuthAction());
        tvToggleMode.setOnClickListener(v -> {
            isRegisterMode = !isRegisterMode;
            updateUI();
        });
        btnGoogleSignIn.setOnClickListener(v -> signInWithGoogle());
        tvForgotPassword.setOnClickListener(v -> showForgotPasswordDialog());
    }

    private void handleAuthAction() {
        if (!isNetworkAvailable() || !validateInputs()) return;

        progressBar.setVisibility(View.VISIBLE);
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (isRegisterMode) {
            // REGISTRATION GUARD: Check if email is already a Villager
            db.collection("users").whereEqualTo("email", email).get()
                    .addOnSuccessListener(snapshots -> {
                        if (!snapshots.isEmpty()) {
                            progressBar.setVisibility(View.GONE);
                            Toast.makeText(this, "Error: This email belongs to a Villager.", Toast.LENGTH_LONG).show();
                        } else {
                            mAuth.createUserWithEmailAndPassword(email, password)
                                    .addOnCompleteListener(task -> {
                                        if (task.isSuccessful()) {
                                            saveAshaProfile(mAuth.getUid(), etAshaName.getText().toString().trim(),
                                                    etAshaID.getText().toString().trim(), etPhone.getText().toString().trim(), email);
                                        } else {
                                            handleAuthFailure(task.getException());
                                        }
                                    });
                        }
                    });
        } else {
            // LOGIN GUARD: Validate role AFTER successful Auth sign-in
            mAuth.signInWithEmailAndPassword(email, password)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            validateUserRole(mAuth.getCurrentUser());
                        } else {
                            handleAuthFailure(task.getException());
                        }
                    });
        }
    }

    private void validateUserRole(FirebaseUser user) {
        if (user == null) return;
        progressBar.setVisibility(View.VISIBLE);

        // Level 1: Check ASHA collection
        db.collection("asha_workers").document(user.getUid()).get()
                .addOnSuccessListener(document -> {
                    if (document.exists()) {
                        navigateToDashboard();
                    } else {
                        // Level 2: Check Villager collection to prevent cross-login
                        checkIfVillager(user);
                    }
                }).addOnFailureListener(this::handleAuthFailure);
    }

    private void checkIfVillager(FirebaseUser user) {
        db.collection("users").document(user.getUid()).get().addOnSuccessListener(doc -> {
            progressBar.setVisibility(View.GONE);
            if (doc.exists()) {
                // Security Kick-out
                mAuth.signOut();
                mGoogleSignInClient.signOut();
                Toast.makeText(this, "Access Denied: This is a Villager account.", Toast.LENGTH_LONG).show();
            } else {
                // Account exists in Auth but not in either Firestore collection
                Toast.makeText(this, "Account profile not found.", Toast.LENGTH_SHORT).show();
                mAuth.signOut();
            }
        });
    }

    private void showForgotPasswordDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Reset Password");
        builder.setMessage("Enter your ASHA email to receive a reset link.");

        final EditText input = new EditText(this);
        input.setHint("Email Address");
        input.setInputType(android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);

        FrameLayout container = new FrameLayout(this);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.leftMargin = 50; params.rightMargin = 50;
        input.setLayoutParams(params);
        container.addView(input);
        builder.setView(container);

        builder.setPositiveButton("Send Link", (dialog, which) -> {
            String email = input.getText().toString().trim();
            if (!TextUtils.isEmpty(email) && EMAIL_PATTERN.matcher(email).matches()) {
                sendResetEmail(email);
            } else {
                Toast.makeText(this, "Invalid email", Toast.LENGTH_SHORT).show();
            }
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void sendResetEmail(String email) {
        progressBar.setVisibility(View.VISIBLE);
        mAuth.sendPasswordResetEmail(email).addOnCompleteListener(task -> {
            progressBar.setVisibility(View.GONE);
            if (task.isSuccessful()) Toast.makeText(this, "Reset link sent!", Toast.LENGTH_LONG).show();
            else Toast.makeText(this, "Error sending email.", Toast.LENGTH_SHORT).show();
        });
    }

    private void saveAshaProfile(String uid, String name, String ashaID, String phone, String email) {
        Map<String, Object> profile = new HashMap<>();
        profile.put("workerName", name);
        profile.put("ashaID", ashaID);
        profile.put("phone", phone);
        profile.put("email", email);
        profile.put("userType", "asha_worker");
        profile.put("createdAt", FieldValue.serverTimestamp());

        db.collection("asha_workers").document(uid).set(profile)
                .addOnSuccessListener(aVoid -> navigateToDashboard())
                .addOnFailureListener(this::handleAuthFailure);
    }

    private void signInWithGoogle() {
        if (!isNetworkAvailable()) return;
        progressBar.setVisibility(View.VISIBLE);
        mGoogleSignInClient.signOut().addOnCompleteListener(task -> {
            Intent signInIntent = mGoogleSignInClient.getSignInIntent();
            startActivityForResult(signInIntent, RC_SIGN_IN);
        });
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == RC_SIGN_IN) {
            Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(data);
            try {
                GoogleSignInAccount account = task.getResult(ApiException.class);
                firebaseAuthWithGoogle(account.getIdToken());
            } catch (ApiException e) {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(this, "Sign-In cancelled.", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void firebaseAuthWithGoogle(String idToken) {
        AuthCredential credential = GoogleAuthProvider.getCredential(idToken, null);
        mAuth.signInWithCredential(credential)
                .addOnSuccessListener(authResult -> validateUserRole(mAuth.getCurrentUser()))
                .addOnFailureListener(this::handleAuthFailure);
    }

    private void updateUI() {
        int visibility = isRegisterMode ? View.VISIBLE : View.GONE;
        tilAshaName.setVisibility(visibility);
        tilAshaID.setVisibility(visibility);
        tilPhone.setVisibility(visibility);
        if (tvForgotPassword != null) tvForgotPassword.setVisibility(isRegisterMode ? View.GONE : View.VISIBLE);
        tvTitle.setText(isRegisterMode ? "ASHA Registration" : "ASHA Login");
        btnAction.setText(isRegisterMode ? "Register" : "Login");
        tvToggleMode.setText(isRegisterMode ? "Already have an account? Login" : "New Worker? Register Here");
    }

    private void navigateToDashboard() {
        progressBar.setVisibility(View.GONE);
        startActivity(new Intent(this, AshaDashboardActivity.class));
        finish();
    }

    private void handleAuthFailure(Exception e) {
        progressBar.setVisibility(View.GONE);
        String error = (e instanceof FirebaseAuthUserCollisionException) ? "Email already in use." : e.getLocalizedMessage();
        Toast.makeText(this, "Error: " + error, Toast.LENGTH_LONG).show();
    }

    private boolean validateInputs() {
        if (isRegisterMode) {
            if (TextUtils.isEmpty(etAshaName.getText())) { etAshaName.setError("Required"); return false; }
            if (TextUtils.isEmpty(etAshaID.getText())) { etAshaID.setError("Required"); return false; }
        }
        if (!EMAIL_PATTERN.matcher(etEmail.getText().toString().trim()).matches()) {
            etEmail.setError("Invalid Email"); return false;
        }
        return true;
    }

    private boolean isNetworkAvailable() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkCapabilities nc = cm.getNetworkCapabilities(cm.getActiveNetwork());
        return nc != null && nc.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }
}
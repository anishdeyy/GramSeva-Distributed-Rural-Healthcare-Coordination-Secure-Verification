package com.example.ashava.villager_user;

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

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.ashava.MainActivity;
import com.example.ashava.R;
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

public class UserSignin extends AppCompatActivity {

    private static final int RC_SIGN_IN = 9001;
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$");

    private TextInputLayout tilVillagerName, tilVillageAddress, tilPhone, tilEmail, tilPassword;
    private TextInputEditText etVillagerName, etVillageAddress, etPhone, etEmail, etPassword;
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
        setContentView(R.layout.activity_user_signin);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Bind Views
        tilVillagerName = findViewById(R.id.til_villager_name);
        tilVillageAddress = findViewById(R.id.til_village_address);
        tilPhone = findViewById(R.id.til_phone);
        tilEmail = findViewById(R.id.til_email);
        tilPassword = findViewById(R.id.til_password);
        etVillagerName = findViewById(R.id.etVillagerName);
        etVillageAddress = findViewById(R.id.etAddress);
        etPhone = findViewById(R.id.etPhone);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnAction = findViewById(R.id.btnRegister);
        btnGoogleSignIn = findViewById(R.id.btnGoogleSignIn);
        progressBar = findViewById(R.id.progressBar);
        tvToggleMode = findViewById(R.id.tvLoginLink);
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
            // REGISTRATION GUARD: Check if email is already an ASHA Worker
            db.collection("asha_workers").whereEqualTo("email", email).get()
                    .addOnSuccessListener(snapshots -> {
                        if (!snapshots.isEmpty()) {
                            progressBar.setVisibility(View.GONE);
                            Toast.makeText(this, "Error: This email belongs to an ASHA Worker.", Toast.LENGTH_LONG).show();
                        } else {
                            mAuth.createUserWithEmailAndPassword(email, password)
                                    .addOnCompleteListener(task -> {
                                        if (task.isSuccessful()) {
                                            saveVillagerProfile(mAuth.getUid(), etVillagerName.getText().toString().trim(),
                                                    etVillageAddress.getText().toString().trim(), etPhone.getText().toString().trim(), email);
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

        // Level 1: Check Villager (users) collection
        db.collection("users").document(user.getUid()).get()
                .addOnSuccessListener(document -> {
                    if (document.exists()) {
                        navigateToDashboard();
                    } else {
                        // Level 2: Check ASHA collection to prevent cross-login
                        checkIfAshaWorker(user);
                    }
                }).addOnFailureListener(this::handleAuthFailure);
    }

    private void checkIfAshaWorker(FirebaseUser user) {
        db.collection("asha_workers").document(user.getUid()).get().addOnSuccessListener(doc -> {
            progressBar.setVisibility(View.GONE);
            if (doc.exists()) {
                // Security Kick-out
                mAuth.signOut();
                mGoogleSignInClient.signOut();
                Toast.makeText(this, "Access Denied: Use the ASHA Worker Portal.", Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(this, "Account profile not found.", Toast.LENGTH_SHORT).show();
                mAuth.signOut();
            }
        });
    }

    private void showForgotPasswordDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Reset Password");
        builder.setMessage("Enter your registered email to receive a reset link.");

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

    private void saveVillagerProfile(String uid, String name, String addr, String phone, String email) {
        Map<String, Object> profile = new HashMap<>();
        profile.put("name", name);
        profile.put("wardNo", addr);
        profile.put("phone", phone);
        profile.put("email", email);
        profile.put("userType", "villager");
        profile.put("createdAt", FieldValue.serverTimestamp());

        db.collection("users").document(uid).set(profile)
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
                .addOnSuccessListener(authResult -> {
                    FirebaseUser user = mAuth.getCurrentUser();
                    if (user == null) return;

                    // Google Check: Is this a Worker trying to log in as a Villager?
                    db.collection("asha_workers").document(user.getUid()).get().addOnSuccessListener(doc -> {
                        if (doc.exists()) {
                            mAuth.signOut();
                            mGoogleSignInClient.signOut();
                            progressBar.setVisibility(View.GONE);
                            Toast.makeText(this, "This account belongs to an ASHA Worker.", Toast.LENGTH_LONG).show();
                        } else {
                            checkAndCreateVillagerProfile(user);
                        }
                    });
                })
                .addOnFailureListener(this::handleAuthFailure);
    }

    private void checkAndCreateVillagerProfile(FirebaseUser user) {
        db.collection("users").document(user.getUid()).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (!documentSnapshot.exists()) {
                        saveVillagerProfile(user.getUid(),
                                user.getDisplayName() != null ? user.getDisplayName() : "Villager User",
                                "", "", user.getEmail());
                    } else {
                        navigateToDashboard();
                    }
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Security check failed.", Toast.LENGTH_SHORT).show();
                });
    }

    private void updateUI() {
        int visibility = isRegisterMode ? View.VISIBLE : View.GONE;
        tilVillagerName.setVisibility(visibility);
        tilVillageAddress.setVisibility(visibility);
        tilPhone.setVisibility(visibility);
        if (tvForgotPassword != null) tvForgotPassword.setVisibility(isRegisterMode ? View.GONE : View.VISIBLE);
        tvTitle.setText(isRegisterMode ? "Create Account" : "Welcome Back");
        btnAction.setText(isRegisterMode ? "Register" : "Login");
        tvToggleMode.setText(isRegisterMode ? "Already have an account? Login" : "New here? Register");
    }

    private void navigateToDashboard() {
        progressBar.setVisibility(View.GONE);
        startActivity(new Intent(this, VillagerDashboardActivity.class));
        finish();
    }

    private void handleAuthFailure(Exception e) {
        progressBar.setVisibility(View.GONE);
        String error = (e instanceof FirebaseAuthUserCollisionException) ? "Email already in use." : e.getLocalizedMessage();
        Toast.makeText(this, "Error: " + error, Toast.LENGTH_LONG).show();
    }

    private boolean validateInputs() {
        if (isRegisterMode && TextUtils.isEmpty(etVillagerName.getText())) {
            etVillagerName.setError("Required");
            return false;
        }
        if (!EMAIL_PATTERN.matcher(etEmail.getText().toString().trim()).matches()) {
            etEmail.setError("Invalid Email");
            return false;
        }
        return true;
    }

    private boolean isNetworkAvailable() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkCapabilities nc = cm.getNetworkCapabilities(cm.getActiveNetwork());
        return nc != null && nc.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }
}
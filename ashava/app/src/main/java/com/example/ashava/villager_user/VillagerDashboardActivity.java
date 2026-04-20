package com.example.ashava.villager_user;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ashava.MainActivity;
import com.example.ashava.R;
import com.example.ashava.asha_worker.HealthRequest;
import com.example.ashava.asha_worker.ProfileActivity;
import com.example.ashava.asha_worker.TaskAdapter;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

public class VillagerDashboardActivity extends AppCompatActivity {

    private RecyclerView rvMyRequests;
    private FirebaseFirestore db;
    private List<HealthRequest> myRequests;
    private TaskAdapter adapter;
    private DrawerLayout drawerLayout;
    private String currentUserId;

    // Sidebar Views
    private TextView navName, navWard;
    private ImageView navProfilePic;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_villager_dashboard);

        // 1. Initialize Firebase
        db = FirebaseFirestore.getInstance();
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

        if (user == null) {
            redirectToLogin();
            return;
        }
        currentUserId = user.getUid();

        // 2. Toolbar Setup
        drawerLayout = findViewById(R.id.drawer_layout_villager);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(v -> drawerLayout.openDrawer(GravityCompat.START));

        // 3. Initialize Sidebar Views (FIX: Finding them directly from NavigationView)
        NavigationView navigationView = findViewById(R.id.nav_view_villager);

        // Since your XML has these views directly inside NavigationView, we use navigationView.findViewById
        navName = navigationView.findViewById(R.id.nav_user_name);
        navWard = navigationView.findViewById(R.id.nav_user_ward);
        navProfilePic = navigationView.findViewById(R.id.nav_profile_image);
        MaterialButton btnLogout = navigationView.findViewById(R.id.btnVillagerLogout);

        // Navigation to Unified Profile
        if (navProfilePic != null) {
            navProfilePic.setOnClickListener(v -> {
                drawerLayout.closeDrawer(GravityCompat.START); // Close sidebar first
                startActivity(new Intent(this, ProfileActivity.class));
            });
        }

        if (btnLogout != null) {
            btnLogout.setOnClickListener(v -> handleLogout());
        }

        // 4. RecyclerView Setup
        rvMyRequests = findViewById(R.id.rvMyRequests);
        rvMyRequests.setLayoutManager(new LinearLayoutManager(this));
        myRequests = new ArrayList<>();

        // isAsha = false (Villager view)
        adapter = new TaskAdapter(myRequests, false, request -> {
            Toast.makeText(this, "Service: " + request.getServiceType(), Toast.LENGTH_SHORT).show();
        });
        rvMyRequests.setAdapter(adapter);

        // 5. Submit Request Button
        findViewById(R.id.cardNewRequest).setOnClickListener(v -> {
            startActivity(new Intent(this, RequestServiceActivity.class));
        });

        // 6. Initial Data Load
        fetchUserData();
        fetchMyRequests();
    }

    private void fetchUserData() {
        db.collection("users").document(currentUserId).get().addOnSuccessListener(doc -> {
            if (doc.exists()) {
                String name = doc.getString("name");
                String ward = doc.getString("wardNo");

                if (navName != null) navName.setText(name != null ? name : "Villager User");
                if (navWard != null) navWard.setText("Ward No: " + (ward != null ? ward : "N/A"));
            }
        });
    }

    private void fetchMyRequests() {
        db.collection("requests")
                .whereEqualTo("userId", currentUserId)
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .addSnapshotListener((value, error) -> {
                    if (error != null) return;

                    if (value != null) {
                        myRequests.clear();
                        for (DocumentSnapshot doc : value.getDocuments()) {
                            HealthRequest req = doc.toObject(HealthRequest.class);
                            if (req != null) {
                                req.setRequestId(doc.getId());
                                myRequests.add(req);
                            }
                        }
                        adapter.notifyDataSetChanged();
                    }
                });
    }

    private void handleLogout() {
        FirebaseAuth.getInstance().signOut();
        redirectToLogin();
    }

    private void redirectToLogin() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    public void onBackPressed() {
        if (drawerLayout != null && drawerLayout.isDrawerOpen(GravityCompat.START)) {
            drawerLayout.closeDrawer(GravityCompat.START);
        } else {
            super.onBackPressed();
        }
    }
}
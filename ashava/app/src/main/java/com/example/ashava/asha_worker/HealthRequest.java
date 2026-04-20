package com.example.ashava.asha_worker;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.Exclude;
import com.google.firebase.firestore.PropertyName;

public class HealthRequest {
    private String requestId, userId, serviceType, description, status, ashaId;
    private String verificationOtp;
    private String phone;
    private boolean isUrgent; // Matches Firestore field "isUrgent"
    private Timestamp timestamp;

    public HealthRequest() {}

    @Exclude
    public String getRequestId() { return requestId; }
    public void setRequestId(String requestId) { this.requestId = requestId; }

    // Use PropertyName to explicitly link the boolean field
    @PropertyName("isUrgent")
    public boolean isUrgent() { return isUrgent; }

    @PropertyName("isUrgent")
    public void setUrgent(boolean urgent) { isUrgent = urgent; }

    // --- Standard Getters & Setters ---
    public String getServiceType() { return serviceType; }
    public void setServiceType(String serviceType) { this.serviceType = serviceType; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getAshaId() { return ashaId; }
    public void setAshaId(String ashaId) { this.ashaId = ashaId; }

    public String getVerificationOtp() { return verificationOtp; }
    public void setVerificationOtp(String verificationOtp) { this.verificationOtp = verificationOtp; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public Timestamp getTimestamp() { return timestamp; }
    public void setTimestamp(Timestamp timestamp) { this.timestamp = timestamp; }
}
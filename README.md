# 🌾 GramSeva – Distributed Rural Healthcare Coordination & Secure Verification

GramSeva is a scalable **Android-based healthcare coordination platform** designed to improve medical service accessibility in rural areas by enabling seamless communication between villagers and ASHA workers.

---

## 🌟 Key Highlights

- 📱 Android application built using **Java & XML**
- ☁️ Backend powered by **Firebase (Firestore + Auth)**
- 🌐 **Offline-first architecture** for low-connectivity regions
- 🔐 Secure **2-Factor Verification (OTP-based)**
- 👥 **Role-Based Access Control (RBAC)** for different user roles
- ⚡ Real-time data synchronization using Firestore listeners

---

## 🏗️ System Architecture


Villagers ↔ Firebase Backend ↔ ASHA Workers ↔ Admin Panel


- Firebase Firestore handles real-time database
- Firebase Auth ensures secure authentication
- SMS-based OTP enables verification

---

## 📁 Project Structure

GramSeva/
├── app/
│ ├── activities/ # UI screens
│ ├── adapters/ # RecyclerView adapters
│ ├── models/ # Data models
│ ├── utils/ # Helper functions
│ └── services/ # Firebase & SMS services
├── res/
│ ├── layout/ # XML layouts
│ ├── drawable/ # UI assets
│ └── values/ # Strings, styles
├── AndroidManifest.xml
└── README.md


---

## ⚡ Core Features

### 🏥 1. Healthcare Request Pipeline
- Villagers can raise real-time medical requests
- Requests are routed to nearby ASHA workers
- Status updates (pending, accepted, completed) are tracked live

---

### 🔐 2. Secure 2-Factor Verification System
- OTP-based verification using **Android SmsManager**
- Firestore-backed verification tracking
- Prevents unauthorized service claims
- Ensures **accountability and authenticity**

---

### 👥 3. Role-Based Access Control (RBAC)
- Separate roles:
  - Villager
  - ASHA Worker
  - Admin
- Firebase Authentication + Firestore rules enforce:
  - Restricted access
  - Prevention of role mismatch logins

---

### ⚡ 4. Real-Time Data Synchronization
- Implemented using **Firestore SnapshotListeners**
- Enables:
  - Instant updates across all users
  - Low-latency communication
  - Seamless multi-device consistency

---

### 📶 5. Offline-First Design
- Uses Firestore caching for offline access
- Automatically syncs data when connectivity is restored
- Ensures reliability in **low-bandwidth rural areas**

---

### 🧪 6. Software Quality & Reliability
- Designed with a structured **Software Quality Assurance (SQA) plan**
- Focus on:
  - Defect density reduction
  - Efficient testing workflows
  - System reliability under poor network conditions

---

## 🔧 Tech Stack

- **Frontend:** Android (Java, XML)
- **Backend:** Firebase Firestore
- **Authentication:** Firebase Auth
- **Messaging:** Android SmsManager
- **Architecture:** Offline-first, distributed system

---

## 🚀 How to Run

### 1️⃣ Clone the Repository
```bash
git clone https://github.com/anishdeyy/GramSeva.git
cd GramSeva

2️⃣ Open in Android Studio
Import the project
Sync Gradle dependencies
3️⃣ Configure Firebase
Add google-services.json
Enable:
Firestore Database
Firebase Authentication
4️⃣ Run the App
Connect Android device/emulator
Click Run ▶️

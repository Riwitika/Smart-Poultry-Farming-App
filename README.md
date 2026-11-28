<div align="center">

# 🐔 Smart Poultry Farming App

**Edge-to-Cloud Deep Learning Diagnostics for Avian Flock Health**

An end-to-end computer vision and cloud diagnostic ecosystem combining YOLOv5-Seg instance segmentation, an ONNX Runtime inference microservice, and a modern Android client for early poultry fecal pathology detection.

---

[![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=flat-square&logo=android&logoColor=white)](https://developer.android.com/jetpack/compose)
[![FastAPI](https://img.shields.io/badge/FastAPI-0.110+-009688?style=flat-square&logo=fastapi&logoColor=white)](https://fastapi.tiangolo.com/)
[![ONNX Runtime](https://img.shields.io/badge/ONNX%20Runtime-CPU%2FGPU-005CED?style=flat-square&logo=onnx&logoColor=white)](https://onnxruntime.ai/)
[![Firebase](https://img.shields.io/badge/Firebase-Auth%20%7C%20Firestore-FFCA28?style=flat-square&logo=firebase&logoColor=black)](https://firebase.google.com/)

</div>

<br />

## 🌟 Overview

Avian gastrointestinal diseases such as Coccidiosis, Salmonella, and Newcastle Disease spread exponentially through flocks if undetected in early stages. **Smart Poultry Farming** automates diagnostic pathology directly in the shed:

- **Mobile Dropping Capture:** Farmers capture or select flock dropping images directly on mobile.
- **Fast Neural Segmentation:** A cloud-hosted YOLOv5-Seg model runs ONNX inference in under 120ms.
- **Visual Pathological Overlay:** The mobile client renders scaled polygon segmentation contours and confidence scores over the affected sample.
- **Actionable Treatment Plans:** Delivers condition-specific biocontrol and veterinary remediation guidelines instantly.

---

## 🏗️ Architecture & Dataflow

```mermaid
flowchart TD
    subgraph Mobile["📱 Android Client (Material 3)"]
        A[Camera / Gallery Input] --> B[Image Preprocessing & Scaling]
        B --> C[Retrofit HTTP Client]
        M[Overlay Canvas Engine] --> N[Diagnosis & Treatment Card]
    end

    subgraph Cloud["⚡ FastAPI Inference Service"]
        C -->|POST /predict (Multipart)| D[FastAPI Endpoint]
        D --> E[Letterbox Resize 640x640]
        E --> F[ONNX Runtime Session]
        F --> G[YOLOv5-Seg Weights]
        G --> H[NMS & Contour Extraction]
        H -->|JSON: Box, Polygon, Class, Conf| M
    end

    subgraph Persistence["🔥 Firebase Cloud Services"]
        C -.->|Audit Record| I[Cloud Firestore]
        B -.->|Sample Storage| J[Firebase Cloud Storage]
        K[User Auth] --> A
    end

    style Mobile fill:#0f172a,stroke:#38bdf8,color:#f8fafc
    style Cloud fill:#1e1b4b,stroke:#818cf8,color:#f8fafc
    style Persistence fill:#1c1917,stroke:#fbbf24,color:#f8fafc
```

---

## 🎯 Target Pathologies

| Condition | Primary Symptoms | Model Target Class | Diagnostic Action |
|:---|:---|:---:|:---|
| **Healthy** | Normal consistency and coloration | `class_0` | Log baseline telemetry |
| **Coccidiosis** | Mucoid, reddish/bloody fecal matter | `class_1` | Immediate anticoccidial & pen isolation |
| **Salmonella** | Watery, yellowish/greenish droppings | `class_2` | Antimicrobial therapy & water sanitization |
| **Newcastle Disease** | Bright green, fluid watery excretions | `class_3` | Quarantine flock, notify state vet office |

---

## 🔬 Technical Specifications

- **Model Topology:** YOLOv5n-seg / YOLOv5s-seg exported to ONNX with dynamic batch axes.
- **Input Resolution:** `3 x 640 x 640` normalized float32 `[0.0, 1.0]`.
- **Post-Processing Pipeline:**
  - Non-Maximum Suppression (NMS) with IoU threshold = `0.45`, Confidence threshold = `0.50`.
  - Matrix multiplication of prototype masks (`32 x 160 x 160`) with mask coefficients.
  - Sub-pixel Douglas-Peucker polygon contour simplification for low-latency JSON serialization.
- **Client Canvas Rendering:** Android native `Canvas.drawPath` mapping normalized server polygons to device-specific viewport coordinates with 35% alpha fills and crisp stroke outlines.

---

## 💻 Tech Stack

- **Android Client:** Kotlin, Jetpack Compose, Material 3, Coroutines, StateFlow, Retrofit2, OkHttp3, Coil.
- **Backend Microservice:** Python 3.11, FastAPI, Uvicorn, ONNX Runtime, NumPy, OpenCV.
- **Cloud Infrastructure:** Firebase Authentication, Cloud Firestore, Firebase Storage, Render / Docker.

---

## 🚀 Getting Started

### 1. Backend Inference Service

```bash
# Clone the repository
git clone https://github.com/Riwitika/Smart-Poultry-Farming-App.git
cd Smart-Poultry-Farming-App/backend

# Create virtual environment & install dependencies
python3 -m venv venv && source venv/bin/activate
pip install -r requirements.txt

# Start FastAPI development server
uvicorn main:app --host 0.0.0.0 --port 8000 --reload
```

### 2. Android Client Application

1. Open `android-app/` in **Android Studio Meerkat / Ladybug (or newer)**.
2. Add your `google-services.json` inside `android-app/app/`.
3. Set your backend URL in `network/ApiClient.kt`:
   ```kotlin
   const val BASE_URL = "http://<YOUR_LOCAL_IP_OR_SERVER>:8000/"
   ```
4. Build and deploy to your Android device (`minSdk = 24`, `targetSdk = 34`).

---

<div align="center">
<sub>Designed & Maintained by <a href="https://github.com/Riwitika">Riwitika</a></sub>
</div>

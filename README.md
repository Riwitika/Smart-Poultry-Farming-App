# Smart Poultry Farming

<p align="center">
  AI-powered poultry disease diagnosis using YOLOv5-Seg, FastAPI, ONNX Runtime, and Android.
</p>

<p align="center">
  <strong>Computer Vision · Instance Segmentation · Android · FastAPI · Cloud Deployment</strong>
</p>

---

## Technology Stack

### AI / Computer Vision
[![YOLOv5](https://img.shields.io/badge/Model-YOLOv5--Seg-blue)](https://github.com/ultralytics/yolov5)
[![PyTorch](https://img.shields.io/badge/Framework-PyTorch-EE4C2C?logo=pytorch&logoColor=white)](https://pytorch.org/)
[![ONNX](https://img.shields.io/badge/Format-ONNX-005CAC?logo=onnx&logoColor=white)](https://onnx.ai/)
[![ONNX Runtime](https://img.shields.io/badge/Inference-ONNX%20Runtime-005CAC?logo=onnx&logoColor=white)](https://onnxruntime.ai/)
[![OpenCV](https://img.shields.io/badge/Library-OpenCV-5C3EE8?logo=opencv&logoColor=white)](https://opencv.org/)
[![NumPy](https://img.shields.io/badge/Library-NumPy-013243?logo=numpy&logoColor=white)](https://numpy.org/)

### Android Client
[![Kotlin](https://img.shields.io/badge/Language-Kotlin-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Material 3](https://img.shields.io/badge/Design-Material%203-7F52FF)](https://m3.material.io/)
[![Hilt](https://img.shields.io/badge/DI-Hilt-4285F4)](https://developer.android.com/training/dependency-injection/hilt-android)
[![Retrofit](https://img.shields.io/badge/Network-Retrofit-4285F4)](https://square.github.io/retrofit/)
[![Coil](https://img.shields.io/badge/Image-Coil-4285F4)](https://coil-kt.github.io/coil/)

### Backend & Cloud
[![FastAPI](https://img.shields.io/badge/Backend-FastAPI-009688?logo=fastapi&logoColor=white)](https://fastapi.tiangolo.com/)
[![Uvicorn](https://img.shields.io/badge/Server-Uvicorn-3949AB?logo=uvicorn&logoColor=white)](https://www.uvicorn.org/)
[![Pydantic](https://img.shields.io/badge/Validation-Pydantic-E91E63?logo=pydantic&logoColor=white)](https://docs.pydantic.dev/)
[![Render](https://img.shields.io/badge/Hosting-Render-46E3B7?logo=render&logoColor=white)](https://render.com/)
[![Firebase](https://img.shields.io/badge/Cloud-Firebase-FFCA28?logo=firebase&logoColor=white)](https://firebase.google.com/)

---

## Project Overview

This project is a diagnostics and analytics system that scans and tracks poultry flock health metrics. It integrates a computer vision instance segmentation pipeline, a cloud-hosted FastAPI inference engine, and a Material 3 Android client application to detect and analyze fecal anomalies. 

The system takes an uploaded poultry fecal dropping image, runs deep learning instance segmentation, classifies the dropping condition, and visualizes the target region back on the mobile interface.

The system is trained to differentiate between the following conditions:
* Healthy
* Coccidiosis
* Salmonella
* Newcastle Disease

---

## What the System Does

1. The user captures a new image via the app's camera interface or selects an existing photo from the system gallery.
2. The Android client performs basic validation checks and displays a high-resolution preview.
3. The client uploads the image to the FastAPI backend using Retrofit.
4. The backend loads the image and resizes it to 640x640.
5. The backend executes inference using ONNX Runtime.
6. Vectorized post-processing filters overlapping detections and extracts the segmented region.
7. The backend returns classification details, class confidence, bounding box coordinates, and a simplified segmentation polygon.
8. The Android application scales the polygon vertices and draws a translucent canvas overlay on the image container.
9. Diagnostic scan documents are written to Cloud Firestore and associated image files are archived in Firebase Storage.
10. The user can export the complete diagnostic result as a visual report via the Android Sharesheet.

---

## System Architecture

```mermaid
graph TD
    A[User] --> B[Android Application]
    B --> C[Camera / Gallery]
    B --> D[Image Preview]
    B --> E[Retrofit Client]
    E --> F[FastAPI Backend]
    F --> G[Image Preprocessing]
    G --> H[ONNX Runtime Session]
    H --> I[YOLOv5-Seg Model]
    I --> J[Classification]
    I --> K[Bounding Box]
    I --> L[Segmentation Mask]
    J --> M[NMS + Contour Processing]
    K --> M
    L --> M
    M --> N[JSON Response]
    N --> O[Android Result Screen]
    O --> P[Segmented Image Canvas]
    O --> Q[Diagnosis Details Card]
    O --> R[Treatment Recommendations]
    O --> S[Share Diagnosis Report]
    
    B --> T[Firebase Authentication]
    B --> U[Firebase Storage]
    B --> V[Cloud Firestore]
```

---

## AI Pipeline

```
Input Image ──► Preprocessing ──► YOLOv5-Seg ──► ONNX Runtime ──► Detection Scores 
                                                                         │
    ┌────────────────────────────────────────────────────────────────────┘
    ▼
Mask Coefficients + Prototype Masks ──► Mask Reconstruction ──► NMS ──► Contour Extraction ──► Polygon Approximation ──► API Response
```

The server-side vision pipeline runs the following operations:
* **Inference**: The input image is preprocessed (RGB conversion, resized to 640x640, normalized, and transposed) and passed to ONNX Runtime. 
* **Outputs**: Model inference yields two outputs: `output0` containing detection scores, bounding box coordinates, and 32 mask coefficients; and `output1` containing 32 prototype masks at 160x160 resolution.
* **Reconstruction**: The coefficients of the winning detection box are multiplied with the prototype masks via a dot product to reconstruct a raw single mask channel.
* **Contour Extraction**: Sigmoid activation is applied to convert the reconstructed values to probabilities. The mask is cropped to the bounding box region, resized back to the original image dimensions, thresholded, and processed via OpenCV `findContours`.
* **Approximation**: The largest detected contour is smoothed using the Douglas-Peucker algorithm (`approxPolyDP`) with an epsilon factor of `0.002` times the arc length. This reduces the boundary shape to a compact sequence of polygon vertices returned in the image's original coordinate system.

---

## Android Application

The mobile application is built in Kotlin using Jetpack Compose, Material 3, and the MVVM architecture patterns with dependency injection handled via Hilt.

### Key Screens & Features
* **Authentication**: Firebase Authentication controls login, user registration, and session persistence.
* **Diagnostics Screen**: Selects local image files, initiates analysis requests, and renders the segmentation overlay.
* **Prediction History**: Retrieves historical scan records directly from Firestore.
* **Visual Overlay Configuration**: To display the segmentation mask, the image is loaded with `ContentScale.Fit` to avoid aspect ratio distortion. The returned polygon vertices are scaled dynamically:
  $$\text{scale} = \min\left(\frac{\text{containerWidth}}{\text{originalWidth}}, \frac{\text{containerHeight}}{\text{originalHeight}}\right)$$
  $$\text{offsetX} = \frac{\text{containerWidth} - (\text{originalWidth} \times \text{scale})}{2}$$
  $$\text{offsetY} = \frac{\text{containerHeight} - (\text{originalHeight} \times \text{scale})}{2}$$
  $$\text{drawX} = \text{offsetX} + (\text{x} \times \text{scale}), \quad \text{drawY} = \text{offsetY} + (\text{y} \times \text{scale})$$
  A Jetpack Compose `Canvas` overlay draws the target polygon with a translucent orange fill, solid orange outline, and the bounding box boundary in cyan.

---

## Share Diagnosis

The Android application compiles the current diagnosis state into a single visual PNG report card. This card is written to the app's internal cache and shared using `FileProvider` content URIs to open the Android Sharesheet.

The generated report card contains:
* System branding headers (`SMART POULTRY FARMING / AI DIAGNOSTIC REPORT`).
* The complete original image centered and framed inside a border, preserving its native aspect ratio.
* The aligned orange segmentation mask and cyan bounding box boundary lines.
* Clear metadata sections listing the diagnosis class, class confidence, inference speed, model name, and the appropriate clinical treatment recommendation.

---

## Backend

The server environment is implemented in FastAPI, serving predictions via Uvicorn. Pydantic schemas enforce type safety and validation on API boundaries.

### Deployed `/predict` Endpoint
The API endpoint at `https://smart-poultry-farming-app.onrender.com/predict` handles image uploads, runs the ONNX model, and returns:

```json
{
  "success": true,
  "prediction": "Coccidiosis",
  "confidence": 67.37,
  "processing_time_ms": 1032,
  "bounding_box": {
    "x1": 1203.58,
    "y1": 1324.83,
    "x2": 2053.53,
    "y2": 2170.73
  },
  "segmentation": {
    "width": 3120,
    "height": 4160,
    "polygon": [
      {"x": 1393, "y": 1326},
      {"x": 1272, "y": 1422},
      {"x": 1229, "y": 1500},
      {"x": 1195, "y": 1604},
      {"x": 1198, "y": 1629},
      {"x": 1230, "y": 1685},
      {"x": 1437, "y": 1933},
      {"x": 1459, "y": 1967},
      {"x": 1488, "y": 2056},
      {"x": 1531, "y": 2095},
      {"x": 1647, "y": 2125},
      {"x": 1707, "y": 2155},
      {"x": 1841, "y": 2156},
      {"x": 1900, "y": 2144},
      {"x": 1982, "y": 2029},
      {"x": 2037, "y": 1983},
      {"x": 2044, "y": 1818},
      {"x": 2035, "y": 1755},
      {"x": 1985, "y": 1701},
      {"x": 1912, "y": 1655},
      {"x": 1846, "y": 1512},
      {"x": 1693, "y": 1375},
      {"x": 1607, "y": 1332},
      {"x": 1532, "y": 1311},
      {"x": 1432, "y": 1311}
    ]
  }
}
```

---

## Performance Evaluation

Model performance metrics evaluated on an `Intel(R) Core(TM) i5-5350U CPU @ 1.80GHz` with 8 GB RAM (10 warm-up, 100 runs):

### Model Forward Inference Latency
*(Model execution forward pass only)*

| Runtime | Forward Avg. Latency | FPS |
| :--- | :---: | :---: |
| PyTorch (`best.pt`) | 618.09 ms | 1.62 |
| ONNX (`best.onnx`) | 404.73 ms | 2.47 |

### Complete AI Pipeline Latency
*(Includes preprocessing, model inference, NMS, mask reconstruction, and polygon generation)*

| Runtime | Complete Pipeline Avg. Latency | FPS |
| :--- | :---: | :---: |
| PyTorch (`best.pt`) | 1282.69 ms | 0.78 |
| ONNX (`best.onnx`) | 1032.10 ms | 0.97 |

Converting the PyTorch weights to ONNX yields a **1.53x** speedup on model forward passes and a **1.24x** speedup on the complete local AI pipeline.

---

## Android End-to-End Performance

The complete user-facing transaction latency was benchmarked on a physical **Samsung SM-E546B** (Galaxy F54 5G) handset over a cellular data connection targeting the live production Render server:

* **Average Warm E2E Latency**: `10,783.16 ms`
* **Median Latency**: `10,670.89 ms`
* **P95 Latency**: `12,587.02 ms`
* **End-to-End Diagnosis Throughput**: `0.0927` FPS
* **Client/Network Overhead**: `9,751.06 ms` *(includes request preparation, 3.09 MB image upload, network transit, Render queueing, and response parsing)*

---

## Classification Accuracy

The system's diagnostic classification performance was verified over the 30-image application benchmark set:

* **Overall Classification Accuracy**: `73.33%` (22/30 correct predictions)

| Class | Samples | Correct | Incorrect | Accuracy |
| :--- | :---: | :---: | :---: | :---: |
| Healthy | 8 | 7 | 1 | 87.50% |
| Coccidiosis | 8 | 5 | 3 | 62.50% |
| Salmonella | 7 | 7 | 0 | 100.00% |
| Newcastle Disease | 7 | 3 | 4 | 42.86% |

---

## Segmentation Output Availability

* **Segmentation Output Availability**: `83.33%` (25 out of 30 successful diagnosis responses returned valid segmentation polygons; 5 out of 30 were returned as `null` due to fallback NMS negative detections).

---

## Model Conversion

* **Source weights**: `backend/models/best.pt` (PyTorch, 14.42 MB, 7,406,513 parameters)
* **Deployment weights**: `backend/models/best.onnx` (ONNX, 28.68 MB, 7,406,513 parameters)
* **ONNX Opset**: Version `17`
* **Export Duration**: *Not measured*

---

## Production Deployment

* **Backend Platform**: Deployed on Render Cloud.
* **Production Endpoint**: `https://smart-poultry-farming-app.onrender.com/`
* **Client Networking**: Retrofit 2 mapped with extended connection timeouts to handle serverless cold-start delays.

---

## Project Structure

```
Smart Poultry Farming/
├── android-app/
│   ├── app/
│   │   ├── build.gradle.kts
│   │   └── src/main/
│   │       ├── AndroidManifest.xml
│   │       ├── java/com/smartpoultry/app/
│   │       │   ├── data/
│   │       │   │   ├── model/PredictionResponse.kt
│   │       │   │   └── repository/PredictionRepositoryImpl.kt
│   │       │   ├── domain/model/Prediction.kt
│   │       │   └── ui/screens/prediction/PredictionScreen.kt
│   │       └── res/
│   │           ├── mipmap-anydpi-v26/ic_launcher.xml
│   │           └── xml/file_paths.xml
│   └── gradle.properties
├── backend/
│   ├── app/
│   │   ├── main.py
│   │   ├── predictor.py
│   │   └── schemas.py
│   ├── models/
│   │   ├── best.onnx
│   │   └── best.pt
│   ├── requirements.txt
│   └── runtime.txt
├── dataset/
├── training/
│   ├── results.csv
│   └── results.png
├── render.yaml
├── firestore.rules
└── README.md
```

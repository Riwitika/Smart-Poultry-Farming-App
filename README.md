# Smart Poultry Farming — AI-Powered Diagnostics & Analytics

An enterprise-grade, cloud-connected mobile health diagnostics and real-time management system for poultry farming. The platform leverages modern computer vision, low-memory serverless architectures, and reactive database models to scan, detect, track, and share flock health metrics instantly.

---

## 1. Project Overview
This is an AI-powered poultry disease diagnosis system that analyzes poultry fecal images to provide classification, confidence scoring, and segmentation visualization of fecal droppings. The system consists of:
* **YOLOv5-Seg**: An instance segmentation model trained on custom classes to segment fecal droppings.
* **Android Client App**: A Material 3 dark-themed application that captures/selects images, communicates with the API, overlays masks, and enables report sharing.
* **FastAPI Backend**: A high-performance Python ASGI backend hosting the ONNX Runtime model.
* **ONNX Runtime**: Used for lightweight, CPU-optimized cloud inference.
* **Firebase Services**: Handles User Authentication, Storage (fecal images), and Cloud Firestore (prediction history).
* **Render Deployment**: Live cloud hosting of the FastAPI inference engine.

---

## 2. Key Features
* **User Authentication**: Secure user login, registration, and session persistence via Firebase Authentication.
* **Camera Capture & Gallery Picker**: Seamless media selection utilizing CameraX and system photo pickers.
* **AI Disease Classification**: Automated categorization of fecal anomalies.
* **YOLOv5-Seg Instance Segmentation**: Precise bounding box and outline border polygon boundary rendering.
* **Prediction History**: Synchronized listing of past diagnostics stored in Cloud Firestore.
* **Treatment Recommendations**: Context-aware clinical veterinary advice based on diagnostic outcomes.
* **Share Diagnosis Report**: Compiles annotated images and metadata into a shareable visual card exported via the native Android Sharesheet.
* **Cloud-Hosted FastAPI Inference**: Scaled serverless deployments with memory optimizations.

---

## 3. Supported Disease Classes
The system maps predictions to the following 4 clinical classes:
1. **Healthy**: Normal fecal sample indicating active flock health.
2. **Coccidiosis**: Intestinal protozoan infection (coccidia parasite).
3. **Salmonella**: Contagious bacterial infection.
4. **Newcastle Disease (NCD)**: Highly infectious avian viral disease.

---

## 4. System Architecture
```
User
  └── Android Client Application
        ├── 1. Media Select (Camera/Gallery)
        ├── 2. HTTP POST Request (Multipart) ──► Deployed FastAPI Backend (Render)
        │                                          ├── 3. Preprocess Image (640x640)
        │                                          ├── 4. ONNX Runtime YOLOv5-Seg Inference
        │                                          ├── 5. Custom NumPy Vectorized NMS
        │                                          └── 6. Contour & Douglas-Peucker Polygon Extraction
        ├── 7. HTTP Response (JSON Payload) ◄──────┘
        ├── 8. Jetpack Compose Canvas Overlay Rendering
        ├── 9. Async Upload Fecal Image ────────► Firebase Storage (Returns public URL)
        └── 10. Atomic Scan Logging ────────────► Cloud Firestore (Prediction records)
```

---

## 5. Technology Stack
### Android (Mobile Client)
* **Language & UI**: Kotlin, Jetpack Compose, Material 3.
* **Architecture**: MVVM (Model-View-ViewModel), Repository Pattern, Jetpack Lifecycle.
* **Dependency Injection**: Dagger-Hilt.
* **Network & Image Engines**: Retrofit 2, OkHttp 4, Coil.
* **Cloud Infrastructure**: Firebase Auth, Firebase Storage, Cloud Firestore.

### Backend (Server)
* **Web Framework**: FastAPI, Uvicorn.
* **Computer Vision**: OpenCV, NumPy, Pillow, Pydantic.
* **Inference Runtime**: ONNX Runtime Engine (CPU Provider).

### AI & Deep Learning
* **AI Architecture**: YOLOv5s-Seg (Small Instance Segmentation).
* **Format**: PyTorch training format (`best.pt`) exported to simplified ONNX deployment format (`best.onnx`).

---

## 6. AI Pipeline
```
Input Image 
  └── PIL Image Parsing & RGB validation
        └── Resize to 640x640 (Bilinear) & Normalize values to [0, 1]
              └── Transpose shape to [1, 3, 640, 640] input tensor
                    └── ONNX Runtime Forward Pass (output0: bbox, output1: proto masks)
                          └── NumPy NMS Filter (Confidence > 0.25, IoU > 0.45)
                                └── Tensordot Coefficient Mask Reconstruction
                                      └── Sigmoid Activation & Bounding Box Crop
                                            └── Resize mask to native resolution
                                                  └── OpenCV findContours & cv2.approxPolyDP
                                                        └── API JSON Response (Ordered X, Y Vertices)
                                                              └── Android Jetpack Compose Canvas Render
```

---

## 7. API Response
The production endpoint returns the following structured JSON response:

```json
{
  "success": true,
  "prediction": "Coccidiosis",
  "confidence": 67.37,
  "processing_time_ms": 1032,
  "message": "Prediction completed successfully",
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

## 8. Android Segmentation Visualization
To visually display the returned coordinates:
* The image preview uses `ContentScale.Fit` inside the layout container to prevent image clipping or letterbox stretching.
* The original polygon vertices, returned in native image coordinates, are scaled dynamically using:
  $$\text{scale} = \min\left(\frac{\text{containerWidth}}{\text{originalWidth}}, \frac{\text{containerHeight}}{\text{originalHeight}}\right)$$
* Offsets are computed to bypass any empty letterboxing padding:
  $$\text{offsetX} = \frac{\text{containerWidth} - (\text{originalWidth} \times \text{scale})}{2}$$
  $$\text{offsetY} = \frac{\text{containerHeight} - (\text{originalHeight} \times \text{scale})}{2}$$
* A `Canvas` overlay draws the polygon with a translucent orange fill (`alpha = 0.35f`), solid orange outline stroke (`3.dp`), and the bounding box in cyan (`2.dp`).

---

## 9. Share Diagnosis
When the user taps "Share Diagnosis", a temporary PNG card is compiled in memory and shared via `FileProvider` to launch the native Android Sharesheet. The generated image contains:
* **Header branding** (`SMART POULTRY FARMING / AI DIAGNOSTIC REPORT`).
* **Complete analyzed image** framed inside a dedicated container with clean margins, preserving original aspect ratios.
* **Proportionally scaled** orange mask and cyan bounding box boundary lines.
* **Detailed cards** presenting: Diagnosis Class, Confidence, Inference Speed, Model type, Prediction status, AI Segmentation status, and Treatment recommendations.

---

## 10. Performance Evaluation
Audited locally on `Intel(R) Core(TM) i5-5350U CPU @ 1.80GHz` with 8 GB RAM (10 warm-up, 100 runs):

### Model Forward Inference Latency
| Runtime | Forward Avg. Latency | FPS |
| :--- | ---: | :---: |
| **PyTorch (`best.pt`)** | `618.09 ms` | `1.62` |
| **ONNX (`best.onnx`)** | `404.73 ms` | `2.47` |

### Complete AI Pipeline Latency
*(Includes preprocessing, inference, NMS, mask reconstruction, and polygon generation)*

| Runtime | Complete Pipeline Avg. Latency | FPS |
| :--- | ---: | :---: |
| **PyTorch (`best.pt`)** | `1282.69 ms` | `0.78` |
| **ONNX (`best.onnx`)** | `1032.10 ms` | `0.97` |

---

## 11. Android End-to-End Performance
Audited on a physical **Samsung SM-E546B** (Galaxy F54 5G) handset over a warm cellular data connection:
* **Average Warm E2E Latency**: `10,783.16 ms`
* **Median Latency**: `10,670.89 ms`
* **P95 Latency**: `12,587.02 ms`
* **End-to-End Diagnosis Throughput**: **`0.0927` FPS**
* **Client/Network Overhead**: `9,751.06 ms` *(includes request preparation, 3.09 MB image upload, WAN transit, and client-side JSON parsing)*.

---

## 12. Classification Accuracy
Audited classification performance over the 30-image benchmark set:
* **Overall Classification Accuracy**: **`73.33%`** (Correct: 22/30, Incorrect: 8/30)

| Class | Samples | Correct | Incorrect | Accuracy |
| :--- | :---: | :---: | :---: | :---: |
| **Healthy** | `8` | `7` | `1` | `87.50%` |
| **Coccidiosis** | `8` | `5` | `3` | `62.50%` |
| **Salmonella** | `7` | `7` | `0` | `100.00%` |
| **Newcastle Disease** | `7` | `3` | `4` | `42.86%` |

---

## 13. Segmentation Output Availability
* **Segmentation Output Availability**: **`83.33%`** (25/30 successful warm runs contained valid segmentation polygons; 5/30 were returned as `null` due to fallback NMS negative detections).

---

## 14. Model Conversion
* **Source Weights**: `backend/models/best.pt` (PyTorch, 14.42 MB, 7,406,513 parameters)
* **Deployment Weights**: `backend/models/best.onnx` (ONNX, 28.68 MB, 7,406,513 parameters)
* **Opset**: Version `17`
* **Export Duration**: *Not measured*

---

## 15. Production Deployment
* **Backend Platform**: Deployed on Render Cloud.
* **Production Endpoint**: `https://smart-poultry-farming-app.onrender.com/predict`
* **Client Networking**: Retrofit 2 mapped with extended connection timeouts to handle serverless cold-start delays.

---

## 16. Project Structure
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

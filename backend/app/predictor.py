import time
import os
import numpy as np
from PIL import Image
import onnxruntime as ort
from .config import settings

class YoloPredictor:
    def __init__(self, conf_thres: float = 0.25, iou_thres: float = 0.45):
        self.session = None
        self.input_name = None
        self.conf_thres = conf_thres
        self.iou_thres = iou_thres

    @property
    def model(self):
        return self.session

    def load_model(self):
        if self.session is None:
            # Load ONNX model instead of PyTorch model
            onnx_path = settings.MODEL_PATH.replace(".pt", ".onnx")
            if not os.path.exists(onnx_path):
                raise FileNotFoundError(f"ONNX model file not found at {onnx_path}")
            
            print(f"Loading YOLOv5 ONNX model from {onnx_path}...")
            # Load ONNX session (CPU only, using lightweight CPU execution provider)
            self.session = ort.InferenceSession(onnx_path, providers=['CPUExecutionProvider'])
            self.input_name = self.session.get_inputs()[0].name
            print("ONNX model loaded successfully!")

    def predict(self, image_path: str, conf_thres: float = None, iou_thres: float = None):
        if self.session is None:
            self.load_model()
        
        start_time = time.time()
        c_thres = conf_thres if conf_thres is not None else self.conf_thres
        i_thres = iou_thres if iou_thres is not None else self.iou_thres
        
        # Load and resize image to 640x640 as expected by YOLOv5
        img = Image.open(image_path).convert("RGB")
        img_resized = img.resize((640, 640), Image.Resampling.BILINEAR)
        
        # Convert PIL image to numpy array, normalize to [0, 1] range, and transpose to [1, 3, 640, 640]
        img_np = np.array(img_resized, dtype=np.float32) / 255.0
        img_np = np.transpose(img_np, (2, 0, 1)) # shape: [3, 640, 640]
        tensor = np.expand_dims(img_np, axis=0) # shape: [1, 3, 640, 640]
        
        # Run inference using ONNX Runtime
        outputs = self.session.run(None, {self.input_name: tensor})
        # outputs[0] has shape [1, 25200, 41] (custom segment model has 41 output elements)
        output0 = outputs[0][0] # shape [25200, 41]
        output1 = outputs[1][0] # shape [32, 160, 160] (prototype masks)
        
        # Filter detections with confidence threshold
        obj_conf = output0[:, 4]
        class_scores = output0[:, 5:9] # Only 4 classes
        class_ids = np.argmax(class_scores, axis=1)
        class_confs = class_scores[np.arange(len(class_scores)), class_ids]
        
        scores = obj_conf * class_confs
        mask = scores > c_thres
        
        filtered_output = output0[mask]
        filtered_scores = scores[mask]
        filtered_class_ids = class_ids[mask]
        filtered_boxes = filtered_output[:, :4] # [x_center, y_center, width, height]
        
        # Run Non-Maximum Suppression (NMS) in NumPy
        keep = self.numpy_nms(filtered_boxes, filtered_scores, iou_threshold=i_thres)
        
        # Extract class mapping
        class_mapping = {
            "healthy": "Healthy",
            "cocci": "Coccidiosis",
            "salmo": "Salmonella",
            "ncd": "Newcastle Disease"
        }
        
        names_list = ["healthy", "cocci", "salmo", "ncd"]
        
        bbox = None
        segmentation = None
        
        if len(keep) > 0:
            top_idx = keep[0]
            class_idx = filtered_class_ids[top_idx]
            confidence = round(float(filtered_scores[top_idx]) * 100.0, 2)
            
            raw_class = names_list[class_idx] if class_idx < len(names_list) else "healthy"
            
            # Segmentation Mask Reconstruction
            box_cx, box_cy, box_w, box_h = filtered_boxes[top_idx]
            coeffs = filtered_output[top_idx, 9:41] # 32 coefficients
            
            # Bounding box coordinates in 640x640 space
            x1 = box_cx - box_w / 2
            y1 = box_cy - box_h / 2
            x2 = box_cx + box_w / 2
            y2 = box_cy + box_h / 2
            
            # Combine coefficients and prototype masks
            raw_mask = np.tensordot(coeffs, output1, axes=(0, 0)) # shape (160, 160)
            sigmoid_mask = 1.0 / (1.0 + np.exp(-raw_mask))
            
            # Crop to bounding box (scaled to 160x160 space)
            x1_p, y1_p = int(max(0, x1 / 4)), int(max(0, y1 / 4))
            x2_p, y2_p = int(min(160, x2 / 4)), int(min(160, y2 / 4))
            
            cropped_mask = np.zeros_like(sigmoid_mask)
            cropped_mask[y1_p:y2_p, x1_p:x2_p] = sigmoid_mask[y1_p:y2_p, x1_p:x2_p]
            
            # Scale coordinates back to original image dimensions
            width_orig, height_orig = img.size
            x1_orig = max(0.0, x1 * width_orig / 640.0)
            y1_orig = max(0.0, y1 * height_orig / 640.0)
            x2_orig = min(float(width_orig), x2 * width_orig / 640.0)
            y2_orig = min(float(height_orig), y2 * height_orig / 640.0)
            
            bbox = {
                "x1": round(float(x1_orig), 2),
                "y1": round(float(y1_orig), 2),
                "x2": round(float(x2_orig), 2),
                "y2": round(float(y2_orig), 2)
            }
            
            # Resize mask back to original image size
            mask_img = Image.fromarray((cropped_mask * 255).astype(np.uint8)).resize((width_orig, height_orig), Image.Resampling.BILINEAR)
            binary_mask = np.array(mask_img) > 127
            
            # Find contours using OpenCV
            mask_uint8 = (binary_mask * 255).astype(np.uint8)
            import cv2
            contours, _ = cv2.findContours(mask_uint8, cv2.RETR_EXTERNAL, cv2.CHAIN_APPROX_SIMPLE)
            
            polygon = []
            if contours:
                largest_contour = max(contours, key=cv2.contourArea)
                epsilon = 0.002 * cv2.arcLength(largest_contour, True)
                approx_contour = cv2.approxPolyDP(largest_contour, epsilon, True)
                for point in approx_contour:
                    px, py = point[0]
                    polygon.append({"x": int(px), "y": int(py)})
                    
            segmentation = {
                "width": width_orig,
                "height": height_orig,
                "polygon": polygon
            }
            prediction = class_mapping.get(raw_class.lower(), raw_class.capitalize())
        else:
            prediction = "No Detection"
            confidence = 0.0
            
        processing_time_ms = int((time.time() - start_time) * 1000)
        
        return prediction, confidence, processing_time_ms, bbox, segmentation

    def numpy_nms(self, boxes, scores, iou_threshold=0.45):
        if len(boxes) == 0:
            return []
        
        x1 = boxes[:, 0] - boxes[:, 2] / 2
        y1 = boxes[:, 1] - boxes[:, 3] / 2
        x2 = boxes[:, 0] + boxes[:, 2] / 2
        y2 = boxes[:, 1] + boxes[:, 3] / 2
        
        areas = (x2 - x1) * (y2 - y1)
        order = scores.argsort()[::-1]
        
        keep = []
        while order.size > 0:
            i = order[0]
            keep.append(i)
            
            xx1 = np.maximum(x1[i], x1[order[1:]])
            yy1 = np.maximum(y1[i], y1[order[1:]])
            xx2 = np.minimum(x2[i], x2[order[1:]])
            yy2 = np.minimum(y2[i], y2[order[1:]])
            
            w = np.maximum(0.0, xx2 - xx1)
            h = np.maximum(0.0, yy2 - yy1)
            inter = w * h
            
            ovr = inter / (areas[i] + areas[order[1:]] - inter)
            inds = np.where(ovr <= iou_threshold)[0]
            order = order[inds + 1]
            
        return keep

predictor = YoloPredictor()

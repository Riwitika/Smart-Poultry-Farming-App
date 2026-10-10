import io
import os
import unittest
from unittest.mock import MagicMock, patch
import numpy as np
from PIL import Image
from starlette.testclient import TestClient

from backend.app.main import app
from backend.app.predictor import YoloPredictor


class TestPredictorRegression(unittest.TestCase):
    """
    Focused regression tests for YoloPredictor zero detections,
    low-confidence detections, and valid detections.
    """

    def setUp(self):
        # Create a small dummy image in memory
        self.dummy_img = Image.new("RGB", (640, 640), color=(128, 128, 128))
        self.dummy_img_bytes = io.BytesIO()
        self.dummy_img.save(self.dummy_img_bytes, format="JPEG")
        self.dummy_img_bytes.seek(0)

        # Temporary file path for predict()
        self.temp_img_path = "/tmp/test_dummy_sample.jpg"
        self.dummy_img.save(self.temp_img_path)

        # Mock predictor instance
        self.predictor = YoloPredictor(conf_thres=0.25, iou_thres=0.45)
        self.predictor.session = MagicMock()
        self.predictor.input_name = "images"

    def tearDown(self):
        if os.path.exists(self.temp_img_path):
            os.remove(self.temp_img_path)

    def test_zero_detections_returns_no_detection_and_zero_confidence(self):
        """
        Verify that when NMS produces zero candidate detections,
        the model returns 'No Detection' with 0.0 confidence, and None for bbox/seg.
        Never return 'Healthy' with 100.0% confidence.
        """
        # output0: shape [1, 25200, 41] all zeros
        mock_output0 = np.zeros((1, 25200, 41), dtype=np.float32)
        # output1: shape [1, 32, 160, 160] all zeros
        mock_output1 = np.zeros((1, 32, 160, 160), dtype=np.float32)

        self.predictor.session.run.return_value = [mock_output0, mock_output1]

        prediction, confidence, processing_time_ms, bbox, segmentation = self.predictor.predict(
            self.temp_img_path
        )

        self.assertEqual(prediction, "No Detection")
        self.assertEqual(confidence, 0.0)
        self.assertIsNone(bbox)
        self.assertIsNone(segmentation)
        self.assertGreaterEqual(processing_time_ms, 0)
        self.assertNotEqual(prediction, "Healthy", "Zero detections must never be diagnosed as Healthy")

    def test_low_confidence_filtered_out(self):
        """
        Verify that candidates with confidence scores below the threshold (e.g. 0.15 < 0.25)
        are filtered out and result in 'No Detection'.
        """
        mock_output0 = np.zeros((1, 25200, 41), dtype=np.float32)
        mock_output1 = np.zeros((1, 32, 160, 160), dtype=np.float32)

        # Candidate with low objectness * class score = 0.3 * 0.5 = 0.15 (< 0.25)
        mock_output0[0, 0, 0:4] = [320, 320, 100, 100]  # box
        mock_output0[0, 0, 4] = 0.30                    # obj_conf
        mock_output0[0, 0, 5:9] = [0.50, 0.10, 0.10, 0.10]  # class scores

        self.predictor.session.run.return_value = [mock_output0, mock_output1]

        prediction, confidence, _, bbox, segmentation = self.predictor.predict(self.temp_img_path)

        self.assertEqual(prediction, "No Detection")
        self.assertEqual(confidence, 0.0)
        self.assertIsNone(bbox)
        self.assertIsNone(segmentation)

    def test_valid_positive_detection_coccidiosis(self):
        """
        Verify that when a valid detection occurs above threshold,
        it returns the correct disease, confidence score, bounding box, and segmentation.
        """
        mock_output0 = np.zeros((1, 25200, 41), dtype=np.float32)
        mock_output1 = np.ones((1, 32, 160, 160), dtype=np.float32)

        # Candidate with high confidence: class 1 (cocci)
        mock_output0[0, 0, 0:4] = [320, 320, 120, 120]  # cx, cy, w, h
        mock_output0[0, 0, 4] = 0.95                    # obj_conf
        mock_output0[0, 0, 5:9] = [0.05, 0.85, 0.05, 0.05]  # class scores (cocci highest)
        mock_output0[0, 0, 9:41] = 1.0                  # mask coefficients

        self.predictor.session.run.return_value = [mock_output0, mock_output1]

        prediction, confidence, _, bbox, segmentation = self.predictor.predict(self.temp_img_path)

        self.assertEqual(prediction, "Coccidiosis")
        expected_conf = round(float(0.95 * 0.85) * 100.0, 2)
        self.assertAlmostEqual(confidence, expected_conf, places=2)
        self.assertIsNotNone(bbox)
        self.assertIn("x1", bbox)
        self.assertIn("y1", bbox)
        self.assertIsNotNone(segmentation)
        self.assertIn("polygon", segmentation)

    def test_valid_genuine_healthy_detection(self):
        """
        Verify that when the model genuinely detects a healthy dropping (class 0) above threshold,
        it returns 'Healthy' with the actual model confidence (e.g. 76.5%), and provides bbox/seg.
        """
        mock_output0 = np.zeros((1, 25200, 41), dtype=np.float32)
        mock_output1 = np.ones((1, 32, 160, 160), dtype=np.float32)

        # Candidate: class 0 (healthy) with 0.90 * 0.85 = 0.765 (76.5%)
        mock_output0[0, 0, 0:4] = [320, 320, 80, 80]
        mock_output0[0, 0, 4] = 0.90
        mock_output0[0, 0, 5:9] = [0.85, 0.05, 0.05, 0.05]
        mock_output0[0, 0, 9:41] = 1.0

        self.predictor.session.run.return_value = [mock_output0, mock_output1]

        prediction, confidence, _, bbox, segmentation = self.predictor.predict(self.temp_img_path)

        self.assertEqual(prediction, "Healthy")
        expected_conf = round(float(0.90 * 0.85) * 100.0, 2)
        self.assertEqual(confidence, expected_conf)
        self.assertIsNotNone(bbox)
        self.assertIsNotNone(segmentation)


class TestApiEndpointsRegression(unittest.TestCase):
    """
    FastAPI HTTP regression tests verifying response contracts for /predict
    under zero-detection and valid-detection scenarios.
    """

    def setUp(self):
        self.client = TestClient(app)

        # Create image payload bytes
        img = Image.new("RGB", (300, 300), color=(200, 100, 50))
        buf = io.BytesIO()
        img.save(buf, format="JPEG")
        self.img_bytes = buf.getvalue()

    @patch("backend.app.main.predictor.predict")
    def test_api_predict_zero_detection_contract(self, mock_predict):
        """
        Test API behavior when no detection is found:
        HTTP 200, success=False, prediction='No Detection', confidence=0.0,
        bounding_box=None, segmentation=None.
        """
        mock_predict.return_value = ("No Detection", 0.0, 85, None, None)

        response = self.client.post(
            "/predict",
            files={"file": ("sample.jpg", self.img_bytes, "image/jpeg")}
        )

        self.assertEqual(response.status_code, 200)
        data = response.json()
        self.assertFalse(data["success"])
        self.assertEqual(data["prediction"], "No Detection")
        self.assertEqual(data["confidence"], 0.0)
        self.assertIsNone(data["bounding_box"])
        self.assertIsNone(data["segmentation"])
        self.assertEqual(data["message"], "No poultry fecal dropping detected with sufficient confidence")

    @patch("backend.app.main.predictor.predict")
    def test_api_predict_valid_detection_contract(self, mock_predict):
        """
        Test API behavior when a valid detection is found:
        HTTP 200, success=True, prediction='Coccidiosis', confidence=85.5,
        bounding_box and segmentation populated.
        """
        mock_bbox = {"x1": 100.0, "y1": 100.0, "x2": 250.0, "y2": 250.0}
        mock_seg = {"width": 300, "height": 300, "polygon": [{"x": 100, "y": 100}, {"x": 200, "y": 200}]}
        mock_predict.return_value = ("Coccidiosis", 85.5, 120, mock_bbox, mock_seg)

        response = self.client.post(
            "/predict",
            files={"file": ("sample.jpg", self.img_bytes, "image/jpeg")}
        )

        self.assertEqual(response.status_code, 200)
        data = response.json()
        self.assertTrue(data["success"])
        self.assertEqual(data["prediction"], "Coccidiosis")
        self.assertEqual(data["confidence"], 85.5)
        self.assertIsNotNone(data["bounding_box"])
        self.assertIsNotNone(data["segmentation"])
        self.assertEqual(data["message"], "Prediction completed successfully")


if __name__ == "__main__":
    unittest.main()

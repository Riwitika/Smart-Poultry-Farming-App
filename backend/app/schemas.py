from pydantic import BaseModel
from typing import Optional, List

class StatusResponse(BaseModel):
    status: str
    model: str

class HealthResponse(BaseModel):
    status: str

class BoundingBox(BaseModel):
    x1: float
    y1: float
    x2: float
    y2: float

class Point2D(BaseModel):
    x: int
    y: int

class SegmentationData(BaseModel):
    width: int
    height: int
    polygon: List[Point2D]

class PredictionResponse(BaseModel):
    success: bool
    prediction: str
    confidence: float
    processing_time_ms: int
    message: str
    bounding_box: Optional[BoundingBox] = None
    segmentation: Optional[SegmentationData] = None

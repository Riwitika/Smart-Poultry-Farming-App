package com.smartpoultry.app.domain.model

data class Prediction(
    val success: Boolean,
    val disease: String,
    val confidence: Double,
    val processingTimeMs: Int,
    val message: String,
    val boundingBox: BoundingBox? = null,
    val segmentation: SegmentationData? = null
)

data class BoundingBox(
    val x1: Double,
    val y1: Double,
    val x2: Double,
    val y2: Double
)

data class SegmentationData(
    val width: Int,
    val height: Int,
    val polygon: List<Point2D>
)

data class Point2D(
    val x: Int,
    val y: Int
)

package com.smartpoultry.app.data.model

import com.google.gson.annotations.SerializedName

data class PredictionResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("prediction") val prediction: String,
    @SerializedName("confidence") val confidence: Double,
    @SerializedName("processing_time_ms") val processingTimeMs: Int,
    @SerializedName("message") val message: String,
    @SerializedName("bounding_box") val boundingBox: BoundingBoxDto? = null,
    @SerializedName("segmentation") val segmentation: SegmentationDto? = null
)

data class BoundingBoxDto(
    @SerializedName("x1") val x1: Double,
    @SerializedName("y1") val y1: Double,
    @SerializedName("x2") val x2: Double,
    @SerializedName("y2") val y2: Double
)

data class SegmentationDto(
    @SerializedName("width") val width: Int,
    @SerializedName("height") val height: Int,
    @SerializedName("polygon") val polygon: List<Point2DDto>
)

data class Point2DDto(
    @SerializedName("x") val x: Int,
    @SerializedName("y") val y: Int
)

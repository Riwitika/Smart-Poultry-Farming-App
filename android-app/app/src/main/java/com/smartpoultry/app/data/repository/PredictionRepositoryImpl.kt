package com.smartpoultry.app.data.repository

import com.smartpoultry.app.data.remote.ApiService
import com.smartpoultry.app.domain.model.AppResult
import com.smartpoultry.app.domain.model.Prediction
import com.smartpoultry.app.domain.repository.PredictionRepository
import okhttp3.MultipartBody
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PredictionRepositoryImpl @Inject constructor(
    private val apiService: ApiService
) : PredictionRepository {
    override suspend fun getPrediction(file: MultipartBody.Part): AppResult<Prediction> {
        return try {
            val response = apiService.predict(file)
            AppResult.Success(
                Prediction(
                    success = response.success,
                    disease = response.prediction,
                    confidence = response.confidence,
                    processingTimeMs = response.processingTimeMs,
                    message = response.message,
                    boundingBox = response.boundingBox?.let { bbox ->
                        com.smartpoultry.app.domain.model.BoundingBox(
                            x1 = bbox.x1,
                            y1 = bbox.y1,
                            x2 = bbox.x2,
                            y2 = bbox.y2
                        )
                    },
                    segmentation = response.segmentation?.let { seg ->
                        com.smartpoultry.app.domain.model.SegmentationData(
                            width = seg.width,
                            height = seg.height,
                            polygon = seg.polygon.map { pt ->
                                com.smartpoultry.app.domain.model.Point2D(x = pt.x, y = pt.y)
                            }
                        )
                    }
                )
            )
        } catch (e: Exception) {
            AppResult.Failure(e)
        }
    }
}

package com.smartpoultry.app.domain.model

import kotlin.math.abs

enum class MetricStatus {
    OPTIMAL,
    WARNING,
    CRITICAL
}

/**
 * Domain model representing a single poultry environmental and microclimate observation.
 *
 * Source: Dataset provided in mock_poultry_data_with_predictions.csv
 * Note: These values are replayed from simulated farm data for demonstration.
 */
data class EnvironmentalReading(
    val date: String,
    val farmId: Int,
    val temperature: Double,
    val humidity: Double,
    val growthRate: Double,
    val behaviorScore: Int,
    val mortalityRate: Double,
    val welfareScore: Double,
    val predictedGrowthRate: Double
) {
    /**
     * Prediction residual (Actual Growth - Predicted Growth)
     */
    val residual: Double
        get() = growthRate - predictedGrowthRate

    /**
     * Flagged as outlier when residual exceeds 0.2, matching mentor's predictive_modeling.py
     */
    val isOutlier: Boolean
        get() = abs(residual) > 0.2

    /**
     * Evaluates temperature status based on configurable demo reference thresholds.
     */
    fun getTemperatureStatus(thresholds: EnvironmentalDemoThresholds = EnvironmentalDemoThresholds.DEFAULT): MetricStatus {
        return when {
            temperature in thresholds.tempOptimalMin..thresholds.tempOptimalMax -> MetricStatus.OPTIMAL
            temperature in thresholds.tempWarningMin..thresholds.tempWarningMax -> MetricStatus.WARNING
            else -> MetricStatus.CRITICAL
        }
    }

    /**
     * Evaluates relative humidity status based on configurable demo reference thresholds.
     */
    fun getHumidityStatus(thresholds: EnvironmentalDemoThresholds = EnvironmentalDemoThresholds.DEFAULT): MetricStatus {
        return when {
            humidity in thresholds.humidityOptimalMin..thresholds.humidityOptimalMax -> MetricStatus.OPTIMAL
            humidity in thresholds.humidityWarningMin..thresholds.humidityWarningMax -> MetricStatus.WARNING
            else -> MetricStatus.CRITICAL
        }
    }

    /**
     * Evaluates welfare status based on configurable demo reference thresholds.
     */
    fun getWelfareStatus(thresholds: EnvironmentalDemoThresholds = EnvironmentalDemoThresholds.DEFAULT): MetricStatus {
        return when {
            welfareScore >= thresholds.welfareOptimalMin -> MetricStatus.OPTIMAL
            welfareScore >= thresholds.welfareWarningMin -> MetricStatus.WARNING
            else -> MetricStatus.CRITICAL
        }
    }
}

/**
 * Configurable demo reference thresholds.
 *
 * DISCLAIMER: These thresholds represent demo parameters suitable for simulated data
 * replay and do not constitute certified veterinary or breed-specific guidelines.
 */
data class EnvironmentalDemoThresholds(
    val tempOptimalMin: Double = 20.0,
    val tempOptimalMax: Double = 28.0,
    val tempWarningMin: Double = 18.0,
    val tempWarningMax: Double = 31.0,

    val humidityOptimalMin: Double = 55.0,
    val humidityOptimalMax: Double = 70.0,
    val humidityWarningMin: Double = 50.0,
    val humidityWarningMax: Double = 75.0,

    val welfareOptimalMin: Double = 6.5,
    val welfareWarningMin: Double = 5.0
) {
    companion object {
        val DEFAULT = EnvironmentalDemoThresholds()
    }
}

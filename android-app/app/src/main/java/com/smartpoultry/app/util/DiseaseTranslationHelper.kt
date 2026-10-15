package com.smartpoultry.app.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.smartpoultry.app.R

object DiseaseTranslationHelper {

    @Composable
    fun getLocalizedDiseaseName(rawDisease: String): String {
        val lower = rawDisease.lowercase()
        return when {
            lower.contains("no detection") || lower.contains("uncertain") || lower.contains("no poultry") -> {
                stringResource(R.string.disease_no_detection)
            }
            lower.contains("healthy") -> {
                stringResource(R.string.disease_healthy)
            }
            lower.contains("cocci") -> {
                stringResource(R.string.disease_coccidiosis)
            }
            lower.contains("salmo") -> {
                stringResource(R.string.disease_salmonella)
            }
            lower.contains("ncd") || lower.contains("newcastle") -> {
                stringResource(R.string.disease_newcastle)
            }
            else -> rawDisease
        }
    }

    @Composable
    fun getLocalizedRecommendation(rawDisease: String, success: Boolean): String {
        val lower = rawDisease.lowercase()
        return when {
            !success || lower.contains("no detection") || lower.contains("uncertain") || lower.contains("no poultry") -> {
                stringResource(R.string.rec_no_detection)
            }
            lower.contains("healthy") -> {
                stringResource(R.string.rec_healthy)
            }
            else -> {
                stringResource(R.string.rec_diseased)
            }
        }
    }
}

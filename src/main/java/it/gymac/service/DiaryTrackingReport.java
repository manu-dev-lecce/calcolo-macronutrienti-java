package it.gymac.service;

import it.gymac.domain.NutrientValues;

/**
 * Report comparativo tra il target calorico/macro e i nutrienti effettivamente assunti.
 */
public record DiaryTrackingReport(
        int targetCalories,
        double targetProtein,
        double targetCarbs,
        double targetFat,
        NutrientValues consumed,
        int remainingCalories,
        double remainingProtein,
        double remainingCarbs,
        double remainingFat,
        int caloriesPercentage,
        int proteinPercentage,
        int carbsPercentage,
        int fatPercentage
) {
}

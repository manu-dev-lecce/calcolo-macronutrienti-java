package it.gymac.domain;

/**
 * Ripartizione immutabile dei macronutrienti e delle calorie associate.
 */
public record MacroBreakdown(
        int totalCalories,
        double proteinGrams,
        double carbGrams,
        double fatGrams,
        int proteinCalories,
        int carbCalories,
        int fatCalories,
        int proteinPercentage,
        int carbPercentage,
        int fatPercentage
) {
}

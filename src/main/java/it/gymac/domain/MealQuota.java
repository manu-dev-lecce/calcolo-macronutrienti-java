package it.gymac.domain;

/**
 * Quota nutrizionale di un pasto, con target base e target dinamico risultante da rollover.
 */
public record MealQuota(
        MealType mealType,
        double basePercentage,
        int baseCalories,
        int dynamicCalories,
        double dynamicProtein,
        double dynamicCarbs,
        double dynamicFat,
        int consumedCalories,
        double consumedProtein,
        double consumedCarbs,
        double consumedFat,
        int remainingCalories,
        double remainingProtein
) {
    public int calorieDelta() {
        return dynamicCalories - consumedCalories;
    }

    public boolean isSurplus() {
        return consumedCalories > dynamicCalories;
    }

    public int percentageConsumed() {
        if (dynamicCalories <= 0) return 0;
        return (int) Math.round(((double) consumedCalories / dynamicCalories) * 100);
    }
}

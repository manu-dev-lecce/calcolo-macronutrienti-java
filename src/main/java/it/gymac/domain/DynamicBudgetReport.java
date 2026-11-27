package it.gymac.domain;

import java.util.Map;

/**
 * Report nutrizionale complessivo della giornata con quote dinamiche per pasto
 * e conteggio del salvadanaio cheat meal settimanale.
 */
public record DynamicBudgetReport(
        int dailyTargetCalories,
        int totalConsumedCalories,
        int totalRemainingCalories,
        double totalTargetProtein,
        double totalConsumedProtein,
        double totalTargetCarbs,
        double totalConsumedCarbs,
        double totalTargetFat,
        double totalConsumedFat,
        RolloverStrategy activeStrategy,
        int cheatMealBankCalories,
        Map<MealType, MealQuota> mealQuotas
) {
    public MealQuota getQuota(MealType mealType) {
        return mealQuotas != null ? mealQuotas.get(mealType) : null;
    }

    public int caloriesPercentage() {
        if (dailyTargetCalories <= 0) return 0;
        return (int) Math.round(((double) totalConsumedCalories / dailyTargetCalories) * 100);
    }

    public int proteinPercentage() {
        if (totalTargetProtein <= 0) return 0;
        return (int) Math.round((totalConsumedProtein / totalTargetProtein) * 100);
    }

    public int carbsPercentage() {
        if (totalTargetCarbs <= 0) return 0;
        return (int) Math.round((totalConsumedCarbs / totalTargetCarbs) * 100);
    }

    public int fatPercentage() {
        if (totalTargetFat <= 0) return 0;
        return (int) Math.round((totalConsumedFat / totalTargetFat) * 100);
    }
}

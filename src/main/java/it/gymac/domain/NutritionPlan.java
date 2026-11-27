package it.gymac.domain;

/**
 * Piano nutrizionale completo calcolato per un profilo utente.
 */
public record NutritionPlan(
        UserProfile profile,
        String formulaName,
        double bmr,
        double tdee,
        int targetCalories,
        MacroBreakdown macroBreakdown
) {
}

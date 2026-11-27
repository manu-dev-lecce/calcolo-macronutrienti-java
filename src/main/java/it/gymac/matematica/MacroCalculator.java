package it.gymac.matematica;

import it.gymac.domain.FitnessGoal;
import it.gymac.domain.MacroBreakdown;

/**
 * Motore scientifico di calcolo e ripartizione dei Macronutrienti.
 * Applica le quote raccomandate per atleti e appassionati di fitness:
 * - Proteine: 4 kcal per grammo
 * - Carboidrati: 4 kcal per grammo
 * - Grassi: 9 kcal per grammo
 */
public class MacroCalculator {

    public static final int KCAL_PER_PROTEIN_GRAM = 4;
    public static final int KCAL_PER_CARB_GRAM = 4;
    public static final int KCAL_PER_FAT_GRAM = 9;

    /**
     * Calcola la ripartizione dei macronutrienti partendo dal peso corporeo,
     * dalle calorie target e dall'obiettivo fitness.
     *
     * @param weightKg      peso corporeo in kg
     * @param targetCalories apporto calorico giornaliero target
     * @param goal          obiettivo (Cutting, Maintenance, Bulking)
     * @return record MacroBreakdown con grammi, calorie e percentuali
     */
    public static MacroBreakdown calculate(double weightKg, int targetCalories, FitnessGoal goal) {
        if (goal == null) {
            goal = FitnessGoal.MAINTENANCE;
        }
        if (weightKg <= 0 || targetCalories <= 0) {
            return new MacroBreakdown(0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
        }

        // 1. Quota Proteica in base all'obiettivo (g/kg)
        double proteinGrams = Math.round(weightKg * goal.getTargetProteinPerKg() * 10.0) / 10.0;
        int proteinCalories = (int) Math.round(proteinGrams * KCAL_PER_PROTEIN_GRAM);

        // 2. Quota Lipidica / Grassi in base all'obiettivo (g/kg)
        double fatGrams = Math.round(weightKg * goal.getTargetFatPerKg() * 10.0) / 10.0;
        int fatCalories = (int) Math.round(fatGrams * KCAL_PER_FAT_GRAM);

        // 3. Quota Glucidica / Carboidrati a copertura delle calorie rimanenti
        int remainingCalories = targetCalories - (proteinCalories + fatCalories);
        double carbGrams;
        int carbCalories;

        if (remainingCalories > 0) {
            carbGrams = Math.round((remainingCalories / (double) KCAL_PER_CARB_GRAM) * 10.0) / 10.0;
            carbCalories = (int) Math.round(carbGrams * KCAL_PER_CARB_GRAM);
        } else {
            // Caso limite estremo: deficit eccessivo o parametri fuori scala
            carbGrams = 0.0;
            carbCalories = 0;
        }

        // Totale calorie effettivo ricavato dai macro
        int effectiveTotalCalories = proteinCalories + fatCalories + carbCalories;
        if (effectiveTotalCalories <= 0) {
            effectiveTotalCalories = targetCalories;
        }

        // Calcolo percentuali di ripartizione
        int proteinPercentage = (int) Math.round(((double) proteinCalories / effectiveTotalCalories) * 100.0);
        int fatPercentage = (int) Math.round(((double) fatCalories / effectiveTotalCalories) * 100.0);
        int carbPercentage = Math.max(0, 100 - proteinPercentage - fatPercentage);

        return new MacroBreakdown(
                effectiveTotalCalories,
                proteinGrams,
                carbGrams,
                fatGrams,
                proteinCalories,
                carbCalories,
                fatCalories,
                proteinPercentage,
                carbPercentage,
                fatPercentage
        );
    }
}

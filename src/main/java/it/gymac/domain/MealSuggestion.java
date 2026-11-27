package it.gymac.domain;

import java.util.List;

/**
 * Proposta di combinazione alimenti generata dallo Smart Autofill ("Maggiordomo del Pasto")
 * per chiudere esattamente i macronutrienti mancanti, rispettando l'unità di misura (g o ml).
 */
public record MealSuggestion(
        String title,
        String description,
        List<SuggestedPortion> portions,
        NutrientValues totalNutrients,
        int calorieDiff,
        double proteinDiff
) {
    public record SuggestedPortion(FoodItem food, double grams, NutrientValues nutrients) {
        public double amount() {
            return grams;
        }

        public String unitSymbol() {
            return food != null ? food.unitSymbol() : "g";
        }

        public String formattedPortion() {
            return String.format("%.0f %s", grams, unitSymbol());
        }
    }
}

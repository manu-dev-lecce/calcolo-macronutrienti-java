package it.gymac.domain;

import java.util.UUID;

/**
 * Singola voce/alimento inserito all'interno di un pasto con relativa quantità e unità di misura (g o ml).
 */
public record MealEntry(
        String id,
        FoodItem foodItem,
        double grams,
        NutrientValues nutrients
) {
    public MealEntry(FoodItem foodItem, double amount) {
        this(UUID.randomUUID().toString(), foodItem, amount,
                foodItem != null ? foodItem.calculateForPortion(amount) : NutrientValues.ZERO);
    }

    /**
     * Quantità numerica della porzione (grammi per cibi solidi, millilitri per bevande/liquidi).
     */
    public double amount() {
        return grams;
    }

    /**
     * Simbolo dell'unità di misura ('g' o 'ml').
     */
    public String unitSymbol() {
        return (foodItem != null) ? foodItem.unitSymbol() : "g";
    }

    /**
     * Stringa formattata leggibile della porzione (es. "150 ml" o "200 g").
     */
    public String formattedPortion() {
        if (grams == Math.floor(grams)) {
            return String.format("%.0f %s", grams, unitSymbol());
        }
        return String.format("%.1f %s", grams, unitSymbol());
    }
}

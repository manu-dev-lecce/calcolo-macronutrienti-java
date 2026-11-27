package it.gymac.domain;

/**
 * Valori nutrizionali calcolati per una porzione specifica o per 100g.
 */
public record NutrientValues(
        double kcal,
        double protein,
        double carbs,
        double fat,
        double fiber
) {
    public static final NutrientValues ZERO = new NutrientValues(0, 0, 0, 0, 0);

    public NutrientValues add(NutrientValues other) {
        if (other == null) {
            return this;
        }
        return new NutrientValues(
                Math.round((this.kcal + other.kcal) * 10.0) / 10.0,
                Math.round((this.protein + other.protein) * 10.0) / 10.0,
                Math.round((this.carbs + other.carbs) * 10.0) / 10.0,
                Math.round((this.fat + other.fat) * 10.0) / 10.0,
                Math.round((this.fiber + other.fiber) * 10.0) / 10.0
        );
    }
}

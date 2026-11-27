package it.gymac.domain;

/**
 * Obiettivo nutrizionale/fitness dell'utente con relativo aggiustamento calorico.
 */
public enum FitnessGoal {
    CUTTING("Definizione / Dimagrimento", -0.15, 2.2, 0.8, "Deficit calorico del 15% con quota proteica elevata"),
    MAINTENANCE("Mantenimento", 0.0, 1.8, 1.0, "Bilancio isocalorico per mantenere peso e performance"),
    BULKING("Massa Muscolare / Ipertrofia", 0.12, 2.0, 1.0, "Surplus calorico del 12% per favorire la sintesi muscolare"),
    WELLNESS("Benessere / Mantenimento Salute", 0.0, 1.2, 0.9, "Apporto isocalorico pari al TDEE con quota proteica moderata (1.2 g/kg)");

    private final String label;
    private final double calorieAdjustmentMultiplier; // es: -0.15 = -15%, +0.12 = +12%
    private final double targetProteinPerKg;        // grammi per kg di peso corporeo
    private final double targetFatPerKg;            // grammi per kg di peso corporeo
    private final String description;

    FitnessGoal(String label, double calorieAdjustmentMultiplier, double targetProteinPerKg, double targetFatPerKg, String description) {
        this.label = label;
        this.calorieAdjustmentMultiplier = calorieAdjustmentMultiplier;
        this.targetProteinPerKg = targetProteinPerKg;
        this.targetFatPerKg = targetFatPerKg;
        this.description = description;
    }

    public String getLabel() {
        return label;
    }

    public double getCalorieAdjustmentMultiplier() {
        return calorieAdjustmentMultiplier;
    }

    public double getTargetProteinPerKg() {
        return targetProteinPerKg;
    }

    public double getTargetFatPerKg() {
        return targetFatPerKg;
    }

    public String getDescription() {
        return description;
    }

    @Override
    public String toString() {
        return label;
    }
}

package it.gymac.matematica;

import it.gymac.domain.Gender;

/**
 * Interfaccia Strategy per il calcolo del Metabolismo Basale (BMR).
 */
public interface BmrFormula {

    /**
     * Nome descrittivo della formula.
     */
    String getName();

    /**
     * Calcola il BMR in kcal/giorno con i parametri antropometrici standard.
     */
    double calculate(double heightCm, double weightKg, double age, Gender gender);

    /**
     * Indica se questa formula richiede la percentuale di massa grassa (Body Fat %).
     */
    default boolean requiresBodyFat() {
        return false;
    }

    /**
     * Calcola il BMR supportando la percentuale di massa grassa opzionale.
     * Le formule basate su peso totale (es. Mifflin-St Jeor, Harris-Benedict) ignorano il parametro.
     */
    default double calculate(double heightCm, double weightKg, double age, Gender gender, Double bodyFatPercentage) {
        return calculate(heightCm, weightKg, age, gender);
    }
}

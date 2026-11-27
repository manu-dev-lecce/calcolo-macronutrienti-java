package it.gymac.matematica;

import it.gymac.domain.Gender;

/**
 * Formula di Katch-McArdle (1996) basata sulla Massa Magra (Lean Body Mass - LBM).
 * <p>
 * Equazione: {@code BMR = 370 + (21.6 * Massa Magra in kg)}, dove
 * {@code Massa Magra = weightKg * (1 - bodyFatPercentage / 100)}.
 * Indipendente dal sesso biologico, ideale per chi conosce la propria composizione corporea.
 */
public class KatchMcArdleFormula implements BmrFormula {

    private final Double configuredBodyFatPercentage;

    public KatchMcArdleFormula() {
        this.configuredBodyFatPercentage = null;
    }

    /**
     * Crea un'istanza preconfigurata con una percentuale di massa grassa di riferimento.
     */
    public KatchMcArdleFormula(double bodyFatPercentage) {
        validateBodyFatPercentage(bodyFatPercentage);
        this.configuredBodyFatPercentage = bodyFatPercentage;
    }

    @Override
    public String getName() {
        return "Katch-McArdle";
    }

    @Override
    public boolean requiresBodyFat() {
        return true;
    }

    @Override
    public double calculate(double heightCm, double weightKg, double age, Gender gender) {
        if (configuredBodyFatPercentage == null) {
            throw new IllegalArgumentException(
                    "La percentuale di massa grassa (Body Fat %) è obbligatoria per la formula Katch-McArdle.");
        }
        return calculateWithBodyFat(weightKg, configuredBodyFatPercentage);
    }

    @Override
    public double calculate(double heightCm, double weightKg, double age, Gender gender, Double bodyFatPercentage) {
        Double effectiveBf = (bodyFatPercentage != null) ? bodyFatPercentage : configuredBodyFatPercentage;
        if (effectiveBf == null) {
            throw new IllegalArgumentException(
                    "La percentuale di massa grassa (Body Fat %) è obbligatoria per la formula Katch-McArdle.");
        }
        return calculateWithBodyFat(weightKg, effectiveBf);
    }

    /**
     * Calcola la massa magra (Lean Body Mass) in chilogrammi dal peso totale e dalla % di massa grassa.
     */
    public static double calculateLeanBodyMassKg(double weightKg, double bodyFatPercentage) {
        validateBodyFatPercentage(bodyFatPercentage);
        if (weightKg <= 0 || Double.isNaN(weightKg) || Double.isInfinite(weightKg)) {
            return 0.0;
        }
        double lbm = weightKg * (1.0 - (bodyFatPercentage / 100.0));
        return Math.round(lbm * 100.0) / 100.0;
    }

    /**
     * Calcola direttamente il BMR Katch-McArdle dato peso corporeo in kg e Body Fat %.
     */
    public double calculateWithBodyFat(double weightKg, double bodyFatPercentage) {
        validateBodyFatPercentage(bodyFatPercentage);
        if (weightKg <= 0 || Double.isNaN(weightKg) || Double.isInfinite(weightKg)) {
            return 0.0;
        }
        double leanMassKg = weightKg * (1.0 - (bodyFatPercentage / 100.0));
        double result = 370.0 + (21.6 * leanMassKg);
        return Math.round(result * 100.0) / 100.0;
    }

    private static void validateBodyFatPercentage(double bodyFatPercentage) {
        if (Double.isNaN(bodyFatPercentage) || Double.isInfinite(bodyFatPercentage)
                || bodyFatPercentage <= 0.0 || bodyFatPercentage >= 100.0) {
            throw new IllegalArgumentException(
                    "Percentuale di massa grassa non valida (deve essere > 0% e < 100%).");
        }
    }
}

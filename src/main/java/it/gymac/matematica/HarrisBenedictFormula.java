package it.gymac.matematica;

import it.gymac.domain.Gender;

/**
 * Formula classica di Harris-Benedict (revisione originale).
 * Uomo:  66.0 + (13.7 * kg) + (5.0 * cm) - (6.8 * anni)
 * Donna: 655.0 + (9.6 * kg) + (1.8 * cm) - (4.7 * anni)
 */
public class HarrisBenedictFormula implements BmrFormula {

    @Override
    public String getName() {
        return "Harris-Benedict";
    }

    @Override
    public double calculate(double heightCm, double weightKg, double age, Gender gender) {
        if (gender == null) {
            return 0.0;
        }

        double result;
        if (gender == Gender.FEMALE) {
            result = 655.0 + (9.6 * weightKg) + (1.8 * heightCm) - (4.7 * age);
        } else if (gender == Gender.MALE) {
            result = 66.0 + (13.7 * weightKg) + (5.0 * heightCm) - (6.8 * age);
        } else {
            return 0.0;
        }

        return Math.round(result * 100.0) / 100.0;
    }
}

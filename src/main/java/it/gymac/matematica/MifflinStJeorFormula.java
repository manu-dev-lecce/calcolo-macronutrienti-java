package it.gymac.matematica;

import it.gymac.domain.Gender;

/**
 * Formula Mifflin-St Jeor (1990).
 * Considerata il gold standard moderno più accurato per la popolazione generale e sportiva.
 * Formula base: (10 * kg) + (6.25 * cm) - (5 * anni) + s
 * dove s = +5 per uomini, s = -161 per donne.
 */
public class MifflinStJeorFormula implements BmrFormula {

    @Override
    public String getName() {
        return "Mifflin-St Jeor";
    }

    @Override
    public double calculate(double heightCm, double weightKg, double age, Gender gender) {
        if (gender == null) {
            return 0.0;
        }

        double base = (10.0 * weightKg) + (6.25 * heightCm) - (5.0 * age);
        double result;

        if (gender == Gender.MALE) {
            result = base + 5.0;
        } else if (gender == Gender.FEMALE) {
            result = base - 161.0;
        } else {
            return 0.0;
        }

        return Math.round(result * 100.0) / 100.0;
    }
}

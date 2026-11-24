package it.gymac.matematica;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TDEECalculatorTest {

    @Test
    @DisplayName("Calcolo TDEE per tutti i 5 livelli di attività")
    void testCalculateAllActivityLevels() {
        double bmr = 1500.0;

        TDEECalculator sedentary = new TDEECalculator(bmr, TDEECalculator.ActivityLevel.SEDENTARIO);
        assertEquals(1800.0, sedentary.calculate(), 0.01);

        TDEECalculator light = new TDEECalculator(bmr, "leggermente attivo");
        assertEquals(2062.5, light.calculate(), 0.01);

        TDEECalculator moderate = new TDEECalculator(bmr, "moderatamente attivo");
        assertEquals(2325.0, moderate.calculate(), 0.01);

        TDEECalculator active = new TDEECalculator(bmr, "molto attivo");
        assertEquals(2587.5, active.calculate(), 0.01);

        TDEECalculator extreme = new TDEECalculator(bmr, "estremamente attivo");
        assertEquals(2850.0, extreme.calculate(), 0.01);
    }

    @Test
    @DisplayName("Livello non riconosciuto ritorna il BMR di base")
    void testUnknownActivityLevel() {
        TDEECalculator tdee = new TDEECalculator(1600.0, (String) null);
        assertEquals(1600.0, tdee.calculate());
    }
}

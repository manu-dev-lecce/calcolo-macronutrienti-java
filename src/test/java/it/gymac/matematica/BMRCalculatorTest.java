package it.gymac.matematica;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BMRCalculatorTest {

    @Test
    @DisplayName("Calcolo BMR Maschile - Formula Harris-Benedict")
    void testCalculateMale() {
        // Altezza: 180 cm, Peso: 75 kg, Età: 25 anni, Maschio
        // 66 + (13.7 * 75) + (5 * 180) - (6.8 * 25) = 66 + 1027.5 + 900 - 170 = 1823.5
        BMRCalculator bmr = new BMRCalculator(180, 75, 25, "M");
        double result = bmr.calculate();
        assertEquals(1823.5, result, 0.01);
    }

    @Test
    @DisplayName("Calcolo BMR Femminile - Formula Harris-Benedict")
    void testCalculateFemale() {
        // Altezza: 165 cm, Peso: 60 kg, Età: 30 anni, Femmina
        // 655 + (9.6 * 60) + (1.8 * 165) - (4.7 * 30) = 655 + 576 + 297 - 141 = 1387.0
        BMRCalculator bmr = new BMRCalculator(165, 60, 30, "F");
        double result = bmr.calculate();
        assertEquals(1387.0, result, 0.01);
    }

    @Test
    @DisplayName("Genere non valido o nullo restituisce 0 senza eccezioni")
    void testInvalidGender() {
        BMRCalculator bmrNull = new BMRCalculator(170, 70, 20, null);
        assertEquals(0.0, bmrNull.calculate());

        BMRCalculator bmrInvalid = new BMRCalculator(170, 70, 20, "X");
        assertEquals(0.0, bmrInvalid.calculate());
    }
}

package it.gymac.matematica;

import it.gymac.domain.Gender;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class KatchMcArdleFormulaTest {

    private final KatchMcArdleFormula formula = new KatchMcArdleFormula();

    @Test
    @DisplayName("Calcolo BMR Katch-McArdle basato su Massa Magra (LBM)")
    void testCalculateWithBodyFat() {
        // Peso 80 kg, Massa Grassa 15% -> Massa Magra = 68 kg -> BMR = 370 + (21.6 * 68) = 1838.8
        double bmr = formula.calculate(180, 80, 30, Gender.MALE, 15.0);
        assertEquals(1838.8, bmr, 0.01);
        assertEquals(68.0, KatchMcArdleFormula.calculateLeanBodyMassKg(80, 15.0), 0.01);
        assertTrue(formula.requiresBodyFat());
        assertEquals("Katch-McArdle", formula.getName());
    }

    @Test
    @DisplayName("Katch-McArdle indipendente dal genere biologico")
    void testGenderIndependence() {
        double maleBmr = formula.calculate(175, 65, 28, Gender.MALE, 20.0);
        double femaleBmr = formula.calculate(165, 65, 35, Gender.FEMALE, 20.0);
        assertEquals(maleBmr, femaleBmr, 0.01);
        // LBM = 65 * 0.8 = 52 kg -> 370 + 21.6 * 52 = 1493.2
        assertEquals(1493.2, maleBmr, 0.01);
    }

    @Test
    @DisplayName("Body Fat mancante o fuori scala solleva eccezione")
    void testMissingOrInvalidBodyFatThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> formula.calculate(175, 70, 25, Gender.MALE, null));
        assertThrows(IllegalArgumentException.class,
                () -> formula.calculate(175, 70, 25, Gender.MALE, 0.0));
        assertThrows(IllegalArgumentException.class,
                () -> formula.calculate(175, 70, 25, Gender.MALE, 100.0));
    }
}

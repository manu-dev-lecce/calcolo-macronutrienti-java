package it.gymac.matematica;

import it.gymac.domain.Gender;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MifflinStJeorFormulaTest {

    private final MifflinStJeorFormula formula = new MifflinStJeorFormula();

    @Test
    @DisplayName("Calcolo BMR Uomo con formula Mifflin-St Jeor")
    void testCalculateMale() {
        // Uomo: 180 cm, 80 kg, 30 anni
        // (10 * 80) + (6.25 * 180) - (5 * 30) + 5 = 800 + 1125 - 150 + 5 = 1780.0
        double bmr = formula.calculate(180, 80, 30, Gender.MALE);
        assertEquals(1780.0, bmr, 0.01);
    }

    @Test
    @DisplayName("Calcolo BMR Donna con formula Mifflin-St Jeor")
    void testCalculateFemale() {
        // Donna: 165 cm, 60 kg, 25 anni
        // (10 * 60) + (6.25 * 165) - (5 * 25) - 161 = 600 + 1031.25 - 125 - 161 = 1345.25
        double bmr = formula.calculate(165, 60, 25, Gender.FEMALE);
        assertEquals(1345.25, bmr, 0.01);
    }

    @Test
    @DisplayName("Genere nullo restituisce 0.0")
    void testNullGender() {
        assertEquals(0.0, formula.calculate(175, 70, 25, null));
    }
}

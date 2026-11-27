package it.gymac.matematica;

import it.gymac.domain.FitnessGoal;
import it.gymac.domain.MacroBreakdown;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MacroCalculatorTest {

    @Test
    @DisplayName("Calcolo Macro in Mantenimento (peso 70kg, 2000 kcal)")
    void testMaintenanceMacros() {
        MacroBreakdown breakdown = MacroCalculator.calculate(70, 2000, FitnessGoal.MAINTENANCE);

        assertNotNull(breakdown);
        // Proteine: 70 * 1.8 = 126.0 g -> 504 kcal
        assertEquals(126.0, breakdown.proteinGrams(), 0.1);
        assertEquals(504, breakdown.proteinCalories());

        // Grassi: 70 * 1.0 = 70.0 g -> 630 kcal
        assertEquals(70.0, breakdown.fatGrams(), 0.1);
        assertEquals(630, breakdown.fatCalories());

        // Carboidrati: (2000 - 504 - 630) = 866 kcal / 4 = 216.5 g -> 866 kcal
        assertEquals(216.5, breakdown.carbGrams(), 0.5);

        // Somma calorie macro coerente col target
        int totalSum = breakdown.proteinCalories() + breakdown.fatCalories() + breakdown.carbCalories();
        assertEquals(breakdown.totalCalories(), totalSum);
    }

    @Test
    @DisplayName("Calcolo Macro in Definizione (Cutting) con quota proteica più alta")
    void testCuttingMacros() {
        MacroBreakdown breakdown = MacroCalculator.calculate(80, 1800, FitnessGoal.CUTTING);

        // Proteine: 80 * 2.2 = 176.0 g -> 704 kcal
        assertEquals(176.0, breakdown.proteinGrams(), 0.1);

        // Grassi: 80 * 0.8 = 64.0 g -> 576 kcal
        assertEquals(64.0, breakdown.fatGrams(), 0.1);

        assertTrue(breakdown.carbGrams() > 0);
        assertEquals(100, breakdown.proteinPercentage() + breakdown.carbPercentage() + breakdown.fatPercentage());
    }

    @Test
    @DisplayName("Input zero o negativi gestiti senza eccezioni")
    void testInvalidInputs() {
        MacroBreakdown zero = MacroCalculator.calculate(0, 0, FitnessGoal.MAINTENANCE);
        assertEquals(0, zero.totalCalories());
        assertEquals(0, zero.proteinGrams());
    }
}

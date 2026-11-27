package it.gymac.service;

import it.gymac.domain.*;
import it.gymac.matematica.HarrisBenedictFormula;
import it.gymac.matematica.KatchMcArdleFormula;
import it.gymac.matematica.MifflinStJeorFormula;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class NutritionServiceTest {

    private final NutritionService service = new NutritionService();

    @Test
    @DisplayName("Calcolo piano nutrizionale completo end-to-end con Mifflin-St Jeor")
    void testCompletePlanCalculation() {
        UserProfile profile = new UserProfile(
                175, 70, 30, Gender.MALE, ActivityLevel.SEDENTARIO, FitnessGoal.MAINTENANCE
        );

        NutritionPlan plan = service.calculatePlan(profile, new MifflinStJeorFormula());

        assertNotNull(plan);
        assertEquals("Mifflin-St Jeor", plan.formulaName());

        // BMR: (10*70) + (6.25*175) - (5*30) + 5 = 700 + 1093.75 - 150 + 5 = 1648.75
        assertEquals(1648.75, plan.bmr(), 0.01);

        // TDEE: 1648.75 * 1.2 = 1978.5
        assertEquals(1978.5, plan.tdee(), 0.01);

        // Target: Mantenimento = 1979 kcal
        assertEquals(1979, plan.targetCalories());

        // MacroBreakdown
        MacroBreakdown macros = plan.macroBreakdown();
        assertTrue(macros.proteinGrams() > 0);
        assertTrue(macros.carbGrams() > 0);
        assertTrue(macros.fatGrams() > 0);
    }

    @Test
    @DisplayName("Supporto per formula Harris-Benedict nello stesso servizio")
    void testHarrisBenedictFormulaInService() {
        UserProfile profile = new UserProfile(
                180, 75, 25, Gender.MALE, ActivityLevel.LEGGERMENTE_ATTIVO, FitnessGoal.BULKING
        );

        NutritionPlan plan = service.calculatePlan(profile, new HarrisBenedictFormula());

        assertEquals("Harris-Benedict", plan.formulaName());
        assertEquals(1823.5, plan.bmr(), 0.01);
        // TDEE: 1823.5 * 1.375 = 2507.31
        assertEquals(2507.31, plan.tdee(), 0.01);
        // Bulking: +12% = 2507.31 * 1.12 = 2808 kcal
        assertEquals(2808, plan.targetCalories());
    }

    @Test
    @DisplayName("Obiettivo WELLNESS con TDEE invariato e quota proteica moderata")
    void testWellnessGoalMacros() {
        UserProfile profile = new UserProfile(
                172, 70, 35, Gender.MALE, ActivityLevel.SEDENTARIO, FitnessGoal.WELLNESS
        );

        NutritionPlan plan = service.calculatePlan(profile);

        assertEquals(0.0, FitnessGoal.WELLNESS.getCalorieAdjustmentMultiplier());
        assertEquals(1.2, FitnessGoal.WELLNESS.getTargetProteinPerKg(), 0.01);
        assertEquals((int) Math.round(plan.tdee()), plan.targetCalories());
        assertEquals(84.0, plan.macroBreakdown().proteinGrams(), 0.1);
    }

    @Test
    @DisplayName("Supporto Katch-McArdle con Body Fat obbligatoria vs opzionale sulle altre formule")
    void testKatchMcArdleWithBodyFat() {
        UserProfile profile = new UserProfile(
                180, 80, 30, Gender.MALE, ActivityLevel.MODERATAMENTE_ATTIVO, FitnessGoal.MAINTENANCE
        );

        NutritionPlan plan = service.calculatePlan(profile, new KatchMcArdleFormula(), 15.0);
        assertEquals("Katch-McArdle", plan.formulaName());
        assertEquals(1838.8, plan.bmr(), 0.01);
        assertEquals(15.0, plan.profile().bodyFatPercentage());

        // Katch-McArdle senza body fat deve bloccare il calcolo
        assertThrows(IllegalArgumentException.class,
                () -> service.calculatePlan(profile, new KatchMcArdleFormula(), null));

        // Mifflin senza body fat continua a funzionare normalmente
        NutritionPlan mifflinWithoutBf = service.calculatePlan(profile, new MifflinStJeorFormula(), null);
        assertNull(mifflinWithoutBf.profile().bodyFatPercentage());
    }
}

package it.gymac.service;

import it.gymac.domain.*;
import it.gymac.repository.FoodRepository;
import it.gymac.repository.JsonFoodRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DiaryServiceTest {

    @Test
    @DisplayName("Aggiunta alimenti ai pasti e calcolo aggregato del diario")
    void testDiaryAggregation() {
        FoodRepository repo = new JsonFoodRepository();
        DiaryService service = new DiaryService(repo);

        FoodItem pollo = repo.search("Petto di Pollo", null).stream().findFirst().orElseThrow();
        FoodItem riso = repo.search("Riso Basmati", null).stream().findFirst().orElseThrow();

        // Pranzo: 100g riso + 200g pollo
        service.addFoodToMeal(MealType.PRANZO, riso, 100.0);
        service.addFoodToMeal(MealType.PRANZO, pollo, 200.0);

        DailyDietDiary diary = service.getActiveDiary();
        NutrientValues pranzo = diary.getNutrientsForMeal(MealType.PRANZO);

        // Riso 100g (352 kcal, 8.5g P, 77g C) + Pollo 200g (220 kcal, 46.6g P)
        assertTrue(pranzo.kcal() > 500.0);
        assertTrue(pranzo.protein() > 50.0);
        assertTrue(pranzo.carbs() > 70.0);

        // Report con Target attivo
        UserProfile profile = new UserProfile(180, 75, 25, Gender.MALE, ActivityLevel.MODERATAMENTE_ATTIVO, FitnessGoal.MAINTENANCE);
        NutritionPlan plan = new NutritionService().calculatePlan(profile);
        service.setActivePlan(plan);

        DiaryTrackingReport report = service.generateReport();
        assertNotNull(report);
        assertTrue(report.remainingCalories() < plan.targetCalories());
        assertTrue(report.proteinPercentage() > 0);

        // Esportazione riepilogo
        String summary = service.exportDailySummary();
        assertNotNull(summary);
        assertTrue(summary.contains("PRANZO"));
        assertTrue(summary.contains("Petto di Pollo"));
    }
}

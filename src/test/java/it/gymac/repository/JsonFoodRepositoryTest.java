package it.gymac.repository;

import it.gymac.domain.*;
import it.gymac.service.DiaryService;
import it.gymac.service.NutritionService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JsonFoodRepositoryTest {

    private final JsonFoodRepository repository = new JsonFoodRepository();

    @Test
    @DisplayName("Database alimenti pre-caricato con oltre 300 alimenti CREA/fitness/tradizionali")
    void testLoadInitialDatabase() {
        List<FoodItem> items = repository.findAll();
        assertNotNull(items);
        assertTrue(items.size() >= 300, "Il database deve contenere almeno 300 alimenti precaricati, trovati: " + items.size());
    }

    @Test
    @DisplayName("Ricerca per nome parziale case-insensitive")
    void testSearchByName() {
        List<FoodItem> results = repository.search("pollo", null);
        assertFalse(results.isEmpty());
        assertTrue(results.stream().anyMatch(f -> f.name().toLowerCase().contains("pollo")));
    }

    @Test
    @DisplayName("Filtro per categoria piatti tipici salentini")
    void testFilterBySalentoCategory() {
        List<FoodItem> salentoItems = repository.search("", FoodCategory.PIATTI_TIPICI_SALENTINI);
        assertFalse(salentoItems.isEmpty());
        assertTrue(salentoItems.size() >= 20, "Almeno 20 piatti salentini presenti, trovati: " + salentoItems.size());
        assertTrue(salentoItems.stream().anyMatch(f -> f.name().contains("Pasticciotto")));
        assertTrue(salentoItems.stream().anyMatch(f -> f.name().contains("Rustico")));
    }

    @Test
    @DisplayName("Filtro per categoria sughi e condimenti per pasta")
    void testFilterByCondimentiCategory() {
        List<FoodItem> sughi = repository.search("", FoodCategory.CONDIMENTI_SUGHI);
        assertFalse(sughi.isEmpty(), "La categoria sughi e condimenti non deve essere vuota");
        assertTrue(sughi.size() >= 15, "Almeno 15 condimenti presenti, trovati: " + sughi.size());
        assertTrue(sughi.stream().anyMatch(f -> f.name().toLowerCase().contains("bolognese")), "Ragù alla Bolognese presente");
        assertTrue(sughi.stream().anyMatch(f -> f.name().toLowerCase().contains("pesto")), "Pesto presente");
        assertTrue(sughi.stream().anyMatch(f -> f.name().toLowerCase().contains("carbonara")), "Carbonara presente");
        assertTrue(sughi.stream().anyMatch(f -> f.name().toLowerCase().contains("amatriciana")), "Amatriciana presente");
    }

    @Test
    @DisplayName("Presenza piatti classici e tipici salentini di pasta")
    void testPastaDishesPresence() {
        List<FoodItem> carbonara = repository.search("Carbonara", null);
        assertFalse(carbonara.isEmpty(), "Carbonara deve essere trovata");

        List<FoodItem> taiceddhre = repository.search("Taiceddhre", null);
        assertFalse(taiceddhre.isEmpty(), "Taiceddhre salentine devono essere trovate");

        List<FoodItem> lasagne = repository.search("Lasagne", null);
        assertFalse(lasagne.isEmpty(), "Lasagne devono essere trovate");
    }

    @Test
    @DisplayName("Calcolo proporzionale porzione in grammi")
    void testPortionCalculation() {
        // 100g di alimento fittizio con 20g proteine e 100 kcal
        FoodItem item = new FoodItem("test-1", "Alimento Test", FoodCategory.CARNI, 100.0, 20.0, 0.0, 2.0, 0.0);

        // 150g -> 150 kcal, 30g proteine
        NutrientValues portion = item.calculateForGrams(150.0);
        assertEquals(150.0, portion.kcal(), 0.1);
        assertEquals(30.0, portion.protein(), 0.1);
        assertEquals(3.0, portion.fat(), 0.1);
    }

    @Test
    @DisplayName("Persistenza locale user_data.json multi-utente con selezione utente di riferimento")
    void testUserDataPersistenceRoundTrip(@TempDir Path tempDir) {
        Path userDataPath = tempDir.resolve("user_data.json");
        JsonFoodRepository repo1 = JsonFoodRepository.withUserDataPath(userDataPath);
        DiaryService ds1 = new DiaryService(repo1, repo1);

        NutritionService ns = new NutritionService();
        UserProfile marco = new UserProfile(178, 76, 29, Gender.MALE, ActivityLevel.MODERATAMENTE_ATTIVO, FitnessGoal.CUTTING);
        NutritionPlan planMarco = ns.calculatePlan(marco);
        ds1.saveUserProfile("Marco", planMarco, false);
        ds1.setActivePlan(planMarco);

        FoodItem pollo = repo1.search("Petto di Pollo", null).get(0);
        ds1.addFoodToMeal(MealType.CENA, pollo, 200);
        ds1.addWater(500);

        UserProfile giulia = new UserProfile(165, 58, 26, Gender.FEMALE, ActivityLevel.LEGGERMENTE_ATTIVO, FitnessGoal.MAINTENANCE);
        NutritionPlan planGiulia = ns.calculatePlan(giulia);
        ds1.saveUserProfile("Giulia", planGiulia, true);
        ds1.setActivePlan(planGiulia);

        assertTrue(Files.exists(userDataPath));

        JsonFoodRepository repo2 = JsonFoodRepository.withUserDataPath(userDataPath);
        DiaryService ds2 = new DiaryService(repo2, repo2);

        assertEquals(2, ds2.getUsers().size());
        assertEquals("Giulia", ds2.getActiveUserDisplayName());
        assertEquals(0, ds2.getActiveDiary().getEntriesForMeal(MealType.CENA).size());

        String marcoId = ds2.getUsers().stream()
                .filter(u -> "Marco".equals(u.displayName()))
                .findFirst()
                .orElseThrow()
                .id();
        assertTrue(ds2.selectActiveUser(marcoId));
        assertEquals(marco, ds2.getActiveProfile());
        assertEquals(planMarco.tdee(), ds2.getLastCalculatedPlan().tdee(), 0.01);
        assertEquals(500, ds2.getWaterConsumed());
        assertEquals(1, ds2.getActiveDiary().getEntriesForMeal(MealType.CENA).size());
        assertEquals(200.0, ds2.getActiveDiary().getEntriesForMeal(MealType.CENA).get(0).grams(), 0.01);
    }
}

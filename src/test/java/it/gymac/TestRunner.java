package it.gymac;

import it.gymac.domain.*;
import it.gymac.matematica.*;
import it.gymac.repository.FoodRepository;
import it.gymac.repository.JsonFoodRepository;
import it.gymac.service.*;

import java.util.List;

public class TestRunner {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        System.out.println("=== GYM AC - Esecuzione Test Suite Standalone ===");

        // Test BMR Harris-Benedict
        test("BMR Harris-Benedict Uomo", () -> {
            BMRCalculator bmr = new BMRCalculator(180, 75, 25, "M");
            assertEq(1823.5, bmr.calculate(), 0.01);
        });

        test("BMR Harris-Benedict Donna", () -> {
            BMRCalculator bmr = new BMRCalculator(165, 60, 30, "F");
            assertEq(1387.0, bmr.calculate(), 0.01);
        });

        // Test BMR Mifflin-St Jeor
        test("BMR Mifflin-St Jeor Uomo", () -> {
            MifflinStJeorFormula formula = new MifflinStJeorFormula();
            double bmr = formula.calculate(180, 80, 30, Gender.MALE);
            assertEq(1780.0, bmr, 0.01);
        });

        test("BMR Mifflin-St Jeor Donna", () -> {
            MifflinStJeorFormula formula = new MifflinStJeorFormula();
            double bmr = formula.calculate(165, 60, 25, Gender.FEMALE);
            assertEq(1345.25, bmr, 0.01);
        });

        // Test TDEE
        test("TDEE Sedentario e Attività", () -> {
            double bmr = 1500.0;
            TDEECalculator sedentary = new TDEECalculator(bmr, TDEECalculator.ActivityLevel.SEDENTARIO);
            assertEq(1800.0, sedentary.calculate(), 0.01);

            TDEECalculator light = new TDEECalculator(bmr, "leggermente attivo");
            assertEq(2062.5, light.calculate(), 0.01);
        });

        // Test MacroCalculator
        test("MacroCalculator Mantenimento", () -> {
            MacroBreakdown mb = MacroCalculator.calculate(70, 2000, FitnessGoal.MAINTENANCE);
            assertEq(126.0, mb.proteinGrams(), 0.1);
            assertEq(70.0, mb.fatGrams(), 0.1);
            assertEq(216.5, mb.carbGrams(), 0.5);
            assertEq(2000, mb.proteinCalories() + mb.fatCalories() + mb.carbCalories(), 2);
        });

        test("MacroCalculator Cutting", () -> {
            MacroBreakdown mb = MacroCalculator.calculate(80, 1800, FitnessGoal.CUTTING);
            assertEq(176.0, mb.proteinGrams(), 0.1);
            assertEq(64.0, mb.fatGrams(), 0.1);
            assertTrue(mb.carbGrams() > 0, "I carboidrati devono essere positivi");
        });

        // Test Validatore
        test("UserProfileValidator - Profilo Valido", () -> {
            UserProfile p = new UserProfile(180, 75, 25, Gender.MALE, ActivityLevel.MODERATAMENTE_ATTIVO, FitnessGoal.MAINTENANCE);
            ValidationResult r = UserProfileValidator.validate(p);
            assertTrue(r.isValid(), "Il profilo deve essere valido");
        });

        test("UserProfileValidator - Parametri fuori range", () -> {
            UserProfile p = new UserProfile(30, 10, 5, Gender.MALE, ActivityLevel.SEDENTARIO, FitnessGoal.CUTTING);
            ValidationResult r = UserProfileValidator.validate(p);
            assertFalse(r.isValid(), "Il profilo deve essere non valido");
            assertEq(3, r.errors().size(), 0);
        });

        // Test NutritionService End-to-End
        test("NutritionService Piano Completo", () -> {
            NutritionService service = new NutritionService();
            UserProfile p = new UserProfile(175, 70, 30, Gender.MALE, ActivityLevel.SEDENTARIO, FitnessGoal.MAINTENANCE);
            NutritionPlan plan = service.calculatePlan(p);
            assertEq(1648.75, plan.bmr(), 0.01);
            assertEq(1978.5, plan.tdee(), 0.01);
            assertEq(1979, plan.targetCalories(), 1);
            assertTrue(plan.macroBreakdown().proteinGrams() > 0, "Proteine calcolate");
        });

        // Test Database Alimenti JSON
        test("JsonFoodRepository - Caricamento e Ricerca", () -> {
            FoodRepository repo = new JsonFoodRepository();
            List<FoodItem> items = repo.findAll();
            assertTrue(items.size() >= 300, "Almeno 300 alimenti nel database, trovati: " + items.size());

            List<FoodItem> pollo = repo.search("Petto di Pollo", null);
            assertFalse(pollo.isEmpty(), "Petto di pollo deve essere presente");

            List<FoodItem> salento = repo.search("", FoodCategory.PIATTI_TIPICI_SALENTINI);
            assertFalse(salento.isEmpty(), "Piatti salentini presenti");
            assertTrue(salento.size() >= 35, "Almeno 35 piatti salentini, trovati: " + salento.size());

            List<FoodItem> sughi = repo.search("", FoodCategory.CONDIMENTI_SUGHI);
            assertFalse(sughi.isEmpty(), "Condimenti e sughi presenti");
            assertTrue(sughi.size() >= 15, "Almeno 15 condimenti per la pasta");
            assertTrue(repo.search("Carbonara", null).size() >= 2, "Carbonara presente sia come condimento che come piatto");
            assertTrue(!repo.search("Taiceddhre", null).isEmpty(), "Taiceddhre salentine presenti");
            assertTrue(!repo.search("Assassina", null).isEmpty(), "Spaghetti all'assassina presenti");
            assertTrue(!repo.search("Cotoletta", null).isEmpty(), "Cotoletta alla milanese presente");
            assertTrue(!repo.search("Polpette Salentine", null).isEmpty(), "Polpette salentine presenti");
        });

        // Test Calcolo Porzioni
        test("FoodItem - Calcolo Porzione", () -> {
            FoodItem f = new FoodItem("t1", "Alimento Test", FoodCategory.PESCE, 200, 20, 0, 10, 0);
            NutrientValues n = f.calculateForGrams(150);
            assertEq(300.0, n.kcal(), 0.1);
            assertEq(30.0, n.protein(), 0.1);
            assertEq(15.0, n.fat(), 0.1);
        });

        // Test Diario Alimentare e Live Tracker
        test("DiaryService - Composizione Pasti e Report", () -> {
            FoodRepository repo = new JsonFoodRepository();
            DiaryService service = new DiaryService(repo);

            FoodItem pollo = repo.search("Petto di Pollo", null).get(0);
            service.addFoodToMeal(MealType.PRANZO, pollo, 150);

            NutrientValues pranzo = service.getActiveDiary().getNutrientsForMeal(MealType.PRANZO);
            assertTrue(pranzo.kcal() > 100, "Calorie pranzo calcolate");
            assertTrue(pranzo.protein() >= 30.0, "Proteine pranzo calcolate");

            String summary = service.exportDailySummary();
            assertTrue(summary.contains("PRANZO"), "Riepilogo contiene PRANZO");
        });

        // Test MainFrame e ViewNavigator (EDT Safety, FlatLaf e Navigazione tra View)
        test("MainFrame & ViewNavigator - Inizializzazione e Reindirizzamento", () -> {
            assertTrue(com.formdev.flatlaf.FlatLightLaf.setup(), "FlatLightLaf setup riuscito");
            if (java.awt.GraphicsEnvironment.isHeadless()) {
                System.out.println("      -> Headless mode detected: GUI frame instantiation skipped.");
                return;
            }
            java.nio.file.Path tempUserData = null;
            try {
                tempUserData = java.nio.file.Files.createTempFile("gymac-mainframe-test-", ".json");
                java.nio.file.Files.deleteIfExists(tempUserData);

                JsonFoodRepository isolatedRepo = JsonFoodRepository.withUserDataPath(tempUserData);
                it.gymac.ui.views.MainFrame frame = new it.gymac.ui.views.MainFrame("Gym AC Test", isolatedRepo);
                assertTrue(frame.getTitle().contains("Gym AC"), "Titolo finestra corretto");

                // Test navigazione tab
                frame.navigateToTab(1);
                frame.navigateToTab(2);
                frame.navigateToTab(0);

                // Test navigazione al catalogo per pasto specifico
                frame.navigateToCatalogForMeal(MealType.COLAZIONE);

                // Test aggiunta al diario da catalogo con reindirizzamento
                FoodItem pollo = isolatedRepo.search("Petto di Pollo", null).get(0);
                frame.addFoodToDiary(MealType.CENA, pollo, 200, true);

                // Test preselezione nel diario
                frame.preselectFoodInDiary(pollo);

                frame.dispose();

                // Verifica riavvio MainFrame su user_data.json persistito
                JsonFoodRepository restartedRepo = JsonFoodRepository.withUserDataPath(tempUserData);
                it.gymac.ui.views.MainFrame restarted = new it.gymac.ui.views.MainFrame("Gym AC Restart", restartedRepo);
                assertEq(1, restarted.getDiaryService().getActiveDiary().getEntriesForMeal(MealType.CENA).size(), 0);
                restarted.dispose();
            } catch (Exception ex) {
                throw new AssertionError("Errore test MainFrame: " + ex.getMessage(), ex);
            } finally {
                if (tempUserData != null) {
                    try {
                        java.nio.file.Files.deleteIfExists(tempUserData);
                    } catch (Exception ignored) {
                    }
                }
            }
        });

        // Test Validazione Inline per campi UI (UserProfileValidator + ValidatedTextField)
        test("UserProfileValidator & ValidatedTextField - Validazione Inline", () -> {
            assertTrue(UserProfileValidator.validateHeightRaw("abc") != null, "Lettere in altezza rilevate");
            assertTrue(UserProfileValidator.validateWeightRaw("10") != null, "Peso fuori range rilevato");
            assertTrue(UserProfileValidator.validateAgeRaw("28.5") != null, "Età decimale rilevata");
            assertTrue(UserProfileValidator.validateHeightRaw("175") == null, "Altezza valida accettata");
            assertTrue(UserProfileValidator.validateWeightRaw("72,5") == null, "Peso con virgola accettato");
            assertTrue(UserProfileValidator.validateAgeRaw("28") == null, "Età valida accettata");

            it.gymac.ui.components.ValidatedTextField field =
                    new it.gymac.ui.components.ValidatedTextField("Peso (kg)", "72", "es. 72");
            field.setError("Inserisci solo cifre");
            assertTrue(field.hasError(), "Errore inline impostato");
            field.clearError();
            assertFalse(field.hasError(), "Errore inline rimosso");
        });

        // Test RolloverEngine: Dynamic Rollover & Calorie Bank
        test("RolloverEngine - Dynamic Rollover & Calorie Bank", () -> {
            NutritionService ns = new NutritionService();
            UserProfile up = new UserProfile(180, 75, 25, Gender.MALE, ActivityLevel.MODERATAMENTE_ATTIVO, FitnessGoal.MAINTENANCE);
            NutritionPlan plan = ns.calculatePlan(up);
            int targetKcal = plan.targetCalories();

            DailyDietDiary diary = new DailyDietDiary();
            FoodRepository repo = new JsonFoodRepository();
            FoodItem avena = repo.search("Avena", null).get(0);

            // 1. Test ROLLOVER_TO_DINNER: Colazione mangia solo 100 kcal invece del 20%
            diary.addEntry(MealType.COLAZIONE, new MealEntry(avena, 25)); // ~90 kcal
            RolloverEngine engine = new RolloverEngine();
            DynamicBudgetReport repDinner = engine.calculateDynamicBudget(plan, diary, RolloverStrategy.ROLLOVER_TO_DINNER, 0);

            MealQuota colaz = repDinner.getQuota(MealType.COLAZIONE);
            MealQuota cena = repDinner.getQuota(MealType.CENA);

            assertTrue(colaz.dynamicCalories() > colaz.consumedCalories(), "Avanzo a colazione");
            assertTrue(cena.dynamicCalories() > cena.baseCalories(), "La cena assorbe i risparmi della colazione");

            // 2. Test WEEKLY_BANK: risparmi accantonati
            DynamicBudgetReport repBank = engine.calculateDynamicBudget(plan, diary, RolloverStrategy.WEEKLY_BANK, 100);
            assertTrue(repBank.cheatMealBankCalories() > 100, "Calorie Bank incrementato dai risparmi");
        });

        // Test Spostamento Cibo tra Pasti (Atomic Move)
        test("DailyDietDiary - Move Entry tra Pasti", () -> {
            DailyDietDiary diary = new DailyDietDiary();
            FoodRepository repo = new JsonFoodRepository();
            FoodItem mela = repo.search("Mela", null).get(0);
            MealEntry entry = new MealEntry(mela, 150);

            diary.addEntry(MealType.PRANZO, entry);
            assertEq(1, diary.getEntriesForMeal(MealType.PRANZO).size(), 0);
            assertEq(0, diary.getEntriesForMeal(MealType.MERENDA).size(), 0);

            // Sposta da Pranzo a Merenda
            boolean moved = diary.moveEntry(MealType.PRANZO, MealType.MERENDA, entry.id());
            assertTrue(moved, "Spostamento riuscito");
            assertEq(0, diary.getEntriesForMeal(MealType.PRANZO).size(), 0);
            assertEq(1, diary.getEntriesForMeal(MealType.MERENDA).size(), 0);

            // Modifica porzione esistente
            boolean updated = diary.updateEntryAmount(MealType.MERENDA, entry.id(), 250);
            assertTrue(updated, "Modifica porzione riuscita");
            assertEq(250.0, diary.getEntriesForMeal(MealType.MERENDA).get(0).amount(), 0.01);
        });

        // Test Copia Singolo Pasto da Ieri
        test("DiaryService - Copia Singolo Pasto da Ieri", () -> {
            FoodRepository repo = new JsonFoodRepository();
            DiaryService service = new DiaryService(repo);
            FoodItem avena = repo.search("Avena", null).get(0);

            // Aggiungi a ieri
            service.setSelectedDate(service.getSelectedDate().minusDays(1));
            service.addFoodToMeal(MealType.COLAZIONE, avena, 60);

            // Torna a oggi
            service.setSelectedDate(service.getSelectedDate().plusDays(1));
            assertEq(0, service.getActiveDiary().getEntriesForMeal(MealType.COLAZIONE).size(), 0);

            // Copia solo la colazione
            boolean ok = service.copyMealFromYesterday(MealType.COLAZIONE);
            assertTrue(ok, "Copia colazione riuscita");
            assertEq(1, service.getActiveDiary().getEntriesForMeal(MealType.COLAZIONE).size(), 0);
            assertEq(60.0, service.getActiveDiary().getEntriesForMeal(MealType.COLAZIONE).get(0).amount(), 0.01);
        });

        // Test SmartMacroFiller (Maggiordomo del Pasto)
        test("SmartMacroFiller - Autofill Predittivo Combinatorio", () -> {
            FoodRepository repo = new JsonFoodRepository();
            SmartMacroFiller filler = new SmartMacroFiller(repo);

            List<MealSuggestion> suggestions = filler.generateSuggestions(500, 40, 50, 15, MealType.CENA);
            assertFalse(suggestions.isEmpty(), "Almeno un suggerimento generato");

            MealSuggestion fitOption = suggestions.get(0);
            assertTrue(fitOption.totalNutrients().kcal() >= 300, "Calorie minime generate");
            assertTrue(fitOption.totalNutrients().protein() >= 25, "Proteine minime generate");
            assertFalse(fitOption.portions().isEmpty(), "Porzioni presenti");
        });

        // Test FrequentFoodService (Actionable Empty State Chips)
        test("FrequentFoodService - Quick Options per Pasto", () -> {
            FoodRepository repo = new JsonFoodRepository();
            FrequentFoodService ffs = new FrequentFoodService(repo);

            List<FrequentFoodService.QuickFoodOption> colazOpts = ffs.getQuickOptionsForMeal(MealType.COLAZIONE);
            assertFalse(colazOpts.isEmpty(), "Opzioni rapide per colazione presenti");
            assertTrue(colazOpts.stream().anyMatch(o -> o.food().name().toLowerCase().contains("avena") || o.food().name().toLowerCase().contains("latte")),
                    "Avena o latte presenti tra i cibi rapidi");
        });

        // Test IconHelper - Caricamento, Scaling e Fallback
        test("IconHelper - Scaling Icone e Fallback", () -> {
            String[] icons = {
                    "sedentario.png",
                    "leggermente_attivo.png",
                    "moderatamente_attivo.png",
                    "molto_attivo.png",
                    "estremamente_attivo.png",
                    "info.png"
            };

            for (String ic : icons) {
                javax.swing.ImageIcon scaled = it.gymac.ui.theme.IconHelper.loadScaledIcon(ic, 38, 38);
                assertTrue(scaled != null, "Icona caricata: " + ic);
                assertEq(38, scaled.getIconWidth(), 0);
                assertEq(38, scaled.getIconHeight(), 0);
                System.out.println("      -> Icon " + ic + ": loaded successfully (width: " + scaled.getIconWidth() + ", height: " + scaled.getIconHeight() + ")");
            }

            // Test fallback su icona inesistente
            javax.swing.ImageIcon fallback = it.gymac.ui.theme.IconHelper.loadScaledIcon("inesistente.png", 32, 32);
            assertTrue(fallback != null, "Icona fallback generata con successo");
            assertEq(32, fallback.getIconWidth(), 0);
            assertEq(32, fallback.getIconHeight(), 0);
        });

        // Test Unità di Misura (PortionUnit, g vs ml)
        test("PortionUnit & FoodItem - Unita di Misura (g vs ml per liquidi/bevande)", () -> {
            FoodRepository repo = new JsonFoodRepository();

            // 1. Verifica Caffè in Ghiaccio Salentino (Caffè Leccese)
            FoodItem caffe = repo.findById("salento-22").orElseThrow(() -> new AssertionError("salento-22 non trovato"));
            assertTrue(caffe.unit() == PortionUnit.MILLILITRI, "Caffè in ghiaccio deve avere unità MILLILITRI");
            assertTrue(caffe.isLiquid(), "Caffè in ghiaccio è liquido");
            assertEq("ml", caffe.unitSymbol());
            assertEq("100ml", caffe.per100Label());

            // Calcolo per bicchiere da 150ml (55 kcal per 100ml -> 82.5 kcal per 150ml)
            NutrientValues caffePortion = caffe.calculateForPortion(150);
            assertEq(82.5, caffePortion.kcal(), 0.1);

            // 2. Verifica Latte e Olio EVO
            FoodItem latte = repo.search("Latte Parzialmente Scremato", null).get(0);
            assertTrue(latte.unit() == PortionUnit.MILLILITRI, "Latte deve avere unità MILLILITRI");

            FoodItem olio = repo.search("Olio Extravergine d'Oliva", null).get(0);
            assertTrue(olio.unit() == PortionUnit.MILLILITRI, "Olio EVO deve avere unità MILLILITRI");

            // 3. Verifica Alimento Solido (Petto di Pollo)
            FoodItem pollo = repo.search("Petto di Pollo (crudo)", null).get(0);
            assertTrue(pollo.unit() == PortionUnit.GRAMMI, "Petto di pollo deve avere unità GRAMMI");
            assertFalse(pollo.isLiquid(), "Petto di pollo non è liquido");
            assertEq("g", pollo.unitSymbol());
            assertEq("100g", pollo.per100Label());
        });

        // Test MealEntry Formattazione Porzioni (ml e g nel Diario)
        test("MealEntry & Diario - Formattazione Porzioni (150 ml vs 200 g)", () -> {
            FoodRepository repo = new JsonFoodRepository();
            DiaryService diaryService = new DiaryService(repo);

            FoodItem caffe = repo.findById("salento-22").orElseThrow(() -> new AssertionError("salento-22 non trovato"));
            FoodItem pollo = repo.search("Petto di Pollo", null).get(0);

            MealEntry caffeEntry = new MealEntry(caffe, 150);
            MealEntry polloEntry = new MealEntry(pollo, 200);

            assertEq("150 ml", caffeEntry.formattedPortion());
            assertEq("200 g", polloEntry.formattedPortion());

            diaryService.addFoodToMeal(MealType.MERENDA, caffe, 150);
            diaryService.addFoodToMeal(MealType.PRANZO, pollo, 200);

            String summary = diaryService.exportDailySummary();
            assertTrue(summary.contains("150 ml"), "Il riepilogo deve contenere '150 ml'");
            assertTrue(summary.contains("200 g"), "Il riepilogo deve contenere '200 g'");
        });

        // Test DiaryTabPanel UX/UI Components
        test("DiaryTabPanel UX/UI - Header, Tracker, Filtri e Porzioni Adattive", () -> {
            if (java.awt.GraphicsEnvironment.isHeadless()) {
                System.out.println("      (Skipping Swing GUI visual checks in headless mode)");
                return;
            }
            FoodRepository repo = new JsonFoodRepository();
            DiaryService diaryService = new DiaryService(repo);
            it.gymac.ui.tabs.DiaryTabPanel diaryPanel = new it.gymac.ui.tabs.DiaryTabPanel(diaryService);

            // Preselezione di cibo liquido (Caffè in Ghiaccio)
            FoodItem caffe = repo.findById("salento-22").orElseThrow();
            diaryPanel.preselectFood(caffe);

            // Preselezione di cibo solido (Petto di Pollo)
            FoodItem pollo = repo.search("Petto di Pollo", null).get(0);
            diaryPanel.preselectFood(pollo);

            // Verifica aggiornamento tracker
            diaryPanel.refreshTracker();
        });

        // Test Sidebar & TopContextBar Modern Layout
        test("NavigationSidebar & TopContextBar - Layout SaaS Moderno", () -> {
            if (java.awt.GraphicsEnvironment.isHeadless()) {
                System.out.println("      (Skipping GUI sidebar checks in headless mode)");
                return;
            }
            int[] navigatedIndex = new int[]{-1};
            it.gymac.ui.components.NavigationSidebar sidebar =
                    new it.gymac.ui.components.NavigationSidebar(idx -> navigatedIndex[0] = idx);

            assertEq(0, sidebar.getActiveIndex(), 0);
            sidebar.setActiveIndex(1);
            assertEq(1, sidebar.getActiveIndex(), 0);
            sidebar.setActiveIndex(2);
            assertEq(2, sidebar.getActiveIndex(), 0);
            sidebar.setActiveIndex(3);
            assertEq(3, sidebar.getActiveIndex(), 0);

            NutritionService ns = new NutritionService();
            UserProfile up = new UserProfile(180, 80, 30, Gender.MALE, ActivityLevel.MODERATAMENTE_ATTIVO, FitnessGoal.CUTTING);
            NutritionPlan plan = ns.calculatePlan(up);
            sidebar.updateTargetWidget(plan);

            it.gymac.ui.components.TopContextBar topBar = new it.gymac.ui.components.TopContextBar();
            topBar.updateView(0);
            topBar.updateView(1);
            topBar.updateView(2);
            topBar.updateView(3);
            topBar.updateTarget(plan);
            topBar.showNotification("Notifica di test");
        });

        // Test Multi-Data, Copia Pasti e Water Tracking
        test("DiaryService - Multi-Data, Copia Pasti & Water Tracking", () -> {
            FoodRepository repo = new JsonFoodRepository();
            DiaryService ds = new DiaryService(repo);
            FoodItem pollo = repo.search("Petto di Pollo", null).get(0);

            java.time.LocalDate today = java.time.LocalDate.now();
            java.time.LocalDate yesterday = today.minusDays(1);

            // 1. Aggiungi pasti a ieri
            ds.setSelectedDate(yesterday);
            ds.addFoodToMeal(MealType.PRANZO, pollo, 150);
            ds.addWater(500);

            assertEq(150.0, ds.getActiveDiary().getEntriesForMeal(MealType.PRANZO).get(0).amount(), 0.1);
            assertEq(500, ds.getWaterConsumed(), 0);

            // 2. Passa a oggi (vuoto)
            ds.setSelectedDate(today);
            assertEq(0, ds.getActiveDiary().getTotalEntriesCount(), 0);

            // 3. Copia da ieri a oggi
            boolean copied = ds.copyYesterdayToToday();
            assertTrue(copied, "Copia riuscita");
            assertEq(1, ds.getActiveDiary().getTotalEntriesCount(), 0);
            assertEq(500, ds.getWaterConsumed(), 0);

            // 4. Riepilogo Settimanale
            java.time.LocalDate monday = today.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY));
            java.util.List<WeeklyDaySummary> week = ds.getWeeklySummaries(monday);
            assertEq(7, week.size(), 0);
        });

        // Test WeeklyPlanTabPanel (Scheda 4)
        test("WeeklyPlanTabPanel - Calendario Settimanale & 4 Viste", () -> {
            if (java.awt.GraphicsEnvironment.isHeadless()) {
                System.out.println("      (Skipping GUI weekly plan checks in headless mode)");
                return;
            }
            FoodRepository repo = new JsonFoodRepository();
            DiaryService ds = new DiaryService(repo);
            it.gymac.ui.tabs.WeeklyPlanTabPanel weeklyPanel = new it.gymac.ui.tabs.WeeklyPlanTabPanel(ds, null);
            weeklyPanel.refreshView();

            java.nio.file.Path tempUserData = null;
            try {
                tempUserData = java.nio.file.Files.createTempFile("gymac-weekly-test-", ".json");
                java.nio.file.Files.deleteIfExists(tempUserData);
                it.gymac.ui.views.MainFrame frame = new it.gymac.ui.views.MainFrame(
                        "Gym AC Test Full 4-Views", JsonFoodRepository.withUserDataPath(tempUserData));
                frame.navigateToTab(3); // Naviga alla nuova scheda 4
                frame.dispose();
            } catch (Exception ex) {
                throw new AssertionError("Errore test WeeklyPlanTabPanel: " + ex.getMessage(), ex);
            } finally {
                if (tempUserData != null) {
                    try {
                        java.nio.file.Files.deleteIfExists(tempUserData);
                    } catch (Exception ignored) {
                    }
                }
            }
        });

        // Test Persistenza Stateful JSON (user_data.json tra riavvii) & Multi-Utente
        test("JsonFoodRepository & DiaryService - Persistenza Stateful & Multi-Utente", () -> {
            java.nio.file.Path tempUserData = null;
            try {
                tempUserData = java.nio.file.Files.createTempFile("gymac-persist-test-", ".json");
                java.nio.file.Files.deleteIfExists(tempUserData);

                JsonFoodRepository repo1 = JsonFoodRepository.withUserDataPath(tempUserData);
                DiaryService ds1 = new DiaryService(repo1, repo1);

                NutritionService ns = new NutritionService();
                UserProfile profileMarco = new UserProfile(
                        182.0, 84.5, 31, Gender.MALE, ActivityLevel.MOLTO_ATTIVO, FitnessGoal.BULKING
                );
                NutritionPlan planMarco = ns.calculatePlan(profileMarco, new HarrisBenedictFormula());

                ds1.saveUserProfile("Marco Rossi", planMarco, false);
                ds1.setActivePlan(planMarco);
                ds1.setRolloverStrategy(RolloverStrategy.WEEKLY_BANK);

                FoodItem pollo = repo1.search("Petto di Pollo", null).get(0);
                FoodItem caffe = repo1.findById("salento-22").orElseThrow();
                ds1.addFoodToMeal(MealType.PRANZO, pollo, 180.0);
                ds1.addFoodToMeal(MealType.MERENDA, caffe, 150.0);
                ds1.addWater(750);

                // Crea secondo utente di riferimento indipendente: Giulia Bianchi
                UserProfile profileGiulia = new UserProfile(
                        165.0, 58.0, 27, Gender.FEMALE, ActivityLevel.MODERATAMENTE_ATTIVO, FitnessGoal.CUTTING
                );
                NutritionPlan planGiulia = ns.calculatePlan(profileGiulia);
                UserAccount giuliaAccount = ds1.saveUserProfile("Giulia Bianchi", planGiulia, true);
                ds1.setActivePlan(planGiulia);
                FoodItem avena = repo1.search("Avena", null).get(0);
                ds1.addFoodToMeal(MealType.COLAZIONE, avena, 50.0);
                ds1.addWater(300);

                assertEq(2, ds1.getUsers().size(), 0);
                assertEq("Giulia Bianchi", ds1.getActiveUserDisplayName());
                assertTrue(java.nio.file.Files.exists(tempUserData), "user_data.json creato su disco");

                // Simula riavvio completo del JAR con nuova istanza repository + DiaryService
                JsonFoodRepository repo2 = JsonFoodRepository.withUserDataPath(tempUserData);
                DiaryService ds2 = new DiaryService(repo2, repo2);

                assertEq(2, ds2.getUsers().size(), 0);
                assertEq("Giulia Bianchi", ds2.getActiveUserDisplayName());
                assertEq(165.0, ds2.getActiveProfile().heightCm(), 0.01);
                assertEq(300, ds2.getWaterConsumed(), 0);
                assertEq(1, ds2.getActiveDiary().getEntriesForMeal(MealType.COLAZIONE).size(), 0);
                assertEq(0, ds2.getActiveDiary().getEntriesForMeal(MealType.PRANZO).size(), 0);

                // Seleziona Marco Rossi come utente di riferimento per le schede successive
                String marcoId = ds2.getUsers().stream()
                        .filter(u -> "Marco Rossi".equals(u.displayName()))
                        .findFirst()
                        .orElseThrow()
                        .id();
                assertTrue(ds2.selectActiveUser(marcoId), "Switch utente riuscito");
                assertEq("Marco Rossi", ds2.getActiveUserDisplayName());
                assertEq(182.0, ds2.getActiveProfile().heightCm(), 0.01);
                assertEq(84.5, ds2.getActiveProfile().weightKg(), 0.01);
                assertEq(planMarco.tdee(), ds2.getLastCalculatedPlan().tdee(), 0.01);
                assertTrue(ds2.getRolloverStrategy() == RolloverStrategy.WEEKLY_BANK, "Strategia rollover di Marco ripristinata");
                assertEq(750, ds2.getWaterConsumed(), 0);

                List<MealEntry> pranzoMarco = ds2.getActiveDiary().getEntriesForMeal(MealType.PRANZO);
                List<MealEntry> merendaMarco = ds2.getActiveDiary().getEntriesForMeal(MealType.MERENDA);
                assertEq(1, pranzoMarco.size(), 0);
                assertEq(180.0, pranzoMarco.get(0).grams(), 0.01);
                assertEq(1, merendaMarco.size(), 0);
                assertEq("150 ml", merendaMarco.get(0).formattedPortion());

                // Verifica validazione nome utente
                assertTrue(UserProfileValidator.validateDisplayName("   ") != null, "Nome vuoto rifiutato");
                assertTrue(UserProfileValidator.validateDisplayName("Marco Rossi") == null, "Nome valido accettato");

                // Verifica eliminazione secondo utente e blocco sull'ultimo rimasto
                assertTrue(ds2.deleteUser(giuliaAccount.id()), "Eliminazione utente Giulia riuscita");
                assertEq(1, ds2.getUsers().size(), 0);
                assertFalse(ds2.deleteUser(marcoId), "L'ultimo utente rimasto non può essere eliminato");
            } catch (Exception ex) {
                throw new AssertionError("Errore test persistenza JSON multi-utente: " + ex.getMessage(), ex);
            } finally {
                if (tempUserData != null) {
                    try {
                        java.nio.file.Files.deleteIfExists(tempUserData);
                    } catch (Exception ignored) {
                    }
                }
            }
        });

        // Test Drag & Drop Nativo Swing (TransferHandler) tra MealCardPanel
        test("MealCardPanel & DiaryTabPanel - Drag & Drop TransferHandler tra Pasti", () -> {
            if (java.awt.GraphicsEnvironment.isHeadless()) {
                System.out.println("      (Skipping GUI Drag & Drop checks in headless mode)");
                return;
            }
            java.nio.file.Path tempUserData = null;
            try {
                tempUserData = java.nio.file.Files.createTempFile("gymac-dnd-test-", ".json");
                java.nio.file.Files.deleteIfExists(tempUserData);

                JsonFoodRepository repo = JsonFoodRepository.withUserDataPath(tempUserData);
                DiaryService ds = new DiaryService(repo, repo);
                FoodItem yogurt = repo.search("Yogurt Greco", null).get(0);

                javax.swing.SwingUtilities.invokeAndWait(() -> {
                    it.gymac.ui.tabs.DiaryTabPanel diaryPanel = new it.gymac.ui.tabs.DiaryTabPanel(ds);
                    ds.addFoodToMeal(MealType.SPUNTINO_MATTINA, yogurt, 150.0);

                    it.gymac.ui.tabs.MealCardPanel colazioneCard = diaryPanel.getMealCardPanel(MealType.COLAZIONE);
                    it.gymac.ui.tabs.MealCardPanel spuntinoCard = diaryPanel.getMealCardPanel(MealType.SPUNTINO_MATTINA);
                    it.gymac.ui.tabs.MealCardPanel pranzoCard = diaryPanel.getMealCardPanel(MealType.PRANZO);

                    int colazioneUpdatesBeforeDrop = colazioneCard.getCardUpdateCount();
                    int spuntinoUpdatesBeforeDrop = spuntinoCard.getCardUpdateCount();
                    int pranzoUpdatesBeforeDrop = pranzoCard.getCardUpdateCount();

                    javax.swing.JTable spuntinoTable = spuntinoCard.getEntriesTable();
                    assertTrue(spuntinoTable.getDragEnabled(), "Drag abilitato su JTable");
                    assertEq(1, spuntinoTable.getRowCount(), 0);
                    assertEq(0, pranzoCard.getEntriesTable().getRowCount(), 0);

                    spuntinoTable.setRowSelectionInterval(0, 0);
                    javax.swing.TransferHandler sourceHandler = spuntinoTable.getTransferHandler();
                    assertTrue(sourceHandler != null, "TransferHandler configurato su entriesTable");

                    java.awt.datatransfer.Transferable transferable = spuntinoCard.createSelectedTransferable();
                    assertTrue(transferable != null, "Transferable creato dalla riga selezionata");

                    // Verifica che non si possa droppare sulla stessa card di partenza
                    javax.swing.TransferHandler.TransferSupport sameCardSupport =
                            new javax.swing.TransferHandler.TransferSupport(spuntinoCard, transferable);
                    assertFalse(spuntinoCard.getTransferHandler().canImport(sameCardSupport), "Drop sulla stessa card rifiutato");

                    // Verifica importazione sulla card Pranzo e ricalcolo parziale solo delle 2 card coinvolte
                    javax.swing.TransferHandler.TransferSupport targetSupport =
                            new javax.swing.TransferHandler.TransferSupport(pranzoCard, transferable);
                    assertTrue(pranzoCard.getTransferHandler().canImport(targetSupport), "Drop su Pranzo accettato");
                    assertTrue(pranzoCard.getTransferHandler().importData(targetSupport), "Importazione Drag & Drop riuscita");

                    assertEq(0, ds.getActiveDiary().getEntriesForMeal(MealType.SPUNTINO_MATTINA).size(), 0);
                    assertEq(1, ds.getActiveDiary().getEntriesForMeal(MealType.PRANZO).size(), 0);
                    assertEq(0, spuntinoCard.getEntriesTable().getRowCount(), 0);
                    assertEq(1, pranzoCard.getEntriesTable().getRowCount(), 0);
                    assertEq(spuntinoUpdatesBeforeDrop + 1, spuntinoCard.getCardUpdateCount(), 0);
                    assertEq(pranzoUpdatesBeforeDrop + 1, pranzoCard.getCardUpdateCount(), 0);
                    assertEq(colazioneUpdatesBeforeDrop, colazioneCard.getCardUpdateCount(), 0);
                    assertTrue(pranzoCard.getProteinProgressBar().getString().contains("P:"),
                            "Progress bar macro su card Pranzo aggiornata");
                    assertTrue(spuntinoCard.getSubtotalsText().contains("Pasto vuoto"), "Subtotale Spuntino aggiornato");
                    assertTrue(pranzoCard.getSubtotalsText().contains("Totale:") && !pranzoCard.getSubtotalsText().startsWith("Totale: 0 "),
                            "Subtotale Pranzo ricalcolato: " + pranzoCard.getSubtotalsText());
                });

                // Verifica persistenza immediata su user_data.json
                DiaryService dsReloaded = new DiaryService(repo, JsonFoodRepository.withUserDataPath(tempUserData));
                assertEq(0, dsReloaded.getActiveDiary().getEntriesForMeal(MealType.SPUNTINO_MATTINA).size(), 0);
                assertEq(1, dsReloaded.getActiveDiary().getEntriesForMeal(MealType.PRANZO).size(), 0);
            } catch (java.lang.reflect.InvocationTargetException ite) {
                Throwable cause = ite.getCause() != null ? ite.getCause() : ite;
                throw new AssertionError("Errore test Drag & Drop: " + cause.getMessage(), cause);
            } catch (Exception ex) {
                throw new AssertionError("Errore test Drag & Drop: " + ex.getMessage(), ex);
            } finally {
                if (tempUserData != null) {
                    try {
                        java.nio.file.Files.deleteIfExists(tempUserData);
                    } catch (Exception ignored) {
                    }
                }
            }
        });

        // Test Quick-Add Chips basati sullo storico di user_data.json e aggiornamento immediato progress bar
        test("MealCardPanel & FrequentFoodService - Quick-Add Chips Storici e Target Progress Bar", () -> {
            if (java.awt.GraphicsEnvironment.isHeadless()) {
                System.out.println("      (Skipping GUI Quick-Add Chips checks in headless mode)");
                return;
            }
            java.nio.file.Path tempUserData = null;
            try {
                tempUserData = java.nio.file.Files.createTempFile("gymac-quickchips-test-", ".json");
                java.nio.file.Files.deleteIfExists(tempUserData);

                JsonFoodRepository repo1 = JsonFoodRepository.withUserDataPath(tempUserData);
                DiaryService ds1 = new DiaryService(repo1, repo1);
                NutritionPlan plan = new NutritionService().calculatePlan(
                        new UserProfile(175, 72, 28, Gender.MALE, ActivityLevel.MODERATAMENTE_ATTIVO, FitnessGoal.MAINTENANCE));
                ds1.setActivePlan(plan);

                FoodItem banana = repo1.search("Banana", null).get(0);
                FoodItem yogurt = repo1.search("Yogurt Greco", null).get(0);
                FoodItem mandorle = repo1.findById("grassi-07").orElseThrow();

                java.time.LocalDate today = java.time.LocalDate.now();
                for (int d = 1; d <= 3; d++) {
                    ds1.setSelectedDate(today.minusDays(d));
                    ds1.addFoodToMeal(MealType.COLAZIONE, banana, 120.0);
                    if (d <= 2) {
                        ds1.addFoodToMeal(MealType.COLAZIONE, yogurt, 170.0);
                        ds1.addFoodToMeal(MealType.COLAZIONE, mandorle, 30.0);
                    }
                }

                // Riapri da zero leggendo user_data.json su oggi (vuoto)
                JsonFoodRepository repo2 = JsonFoodRepository.withUserDataPath(tempUserData);
                DiaryService ds2 = new DiaryService(repo2, repo2);

                javax.swing.SwingUtilities.invokeAndWait(() -> {
                    it.gymac.ui.tabs.DiaryTabPanel diaryPanel = new it.gymac.ui.tabs.DiaryTabPanel(ds2);
                    it.gymac.ui.tabs.MealCardPanel colazioneCard = diaryPanel.getMealCardPanel(MealType.COLAZIONE);

                    List<javax.swing.JButton> chips = colazioneCard.getQuickAddChipButtons();
                    assertEq(3, chips.size(), 0);
                    assertEq("roundRect", String.valueOf(chips.get(0).getClientProperty("JButton.buttonType")));
                    assertEq(it.gymac.ui.theme.UiTheme.SPACE_4, chips.get(0).getMargin().top, 0);
                    assertTrue(ds2.getUserDataState().activeUser() != null, "UserDataState attivo disponibile");
                    assertTrue(chips.get(0).getText().contains("Banana") && chips.get(0).getText().contains("120"),
                            "Primo chip dallo storico deve essere Banana (120g), trovato: " + chips.get(0).getText());
                    assertTrue(chips.get(1).getText().contains("Mandorle") || chips.get(1).getText().contains("Yogurt"),
                            "Secondo chip dallo storico atteso, trovato: " + chips.get(1).getText());

                    assertEq(0, colazioneCard.getMealProgressBar().getValue(), 0);
                    assertEq(0, diaryPanel.getCaloriesProgressBar().getValue(), 0);

                    // Singolo click sul chip
                    chips.get(0).doClick();

                    assertEq(1, ds2.getActiveDiary().getEntriesForMeal(MealType.COLAZIONE).size(), 0);
                    assertEq(120.0, ds2.getActiveDiary().getEntriesForMeal(MealType.COLAZIONE).get(0).grams(), 0.01);
                    assertTrue(colazioneCard.getMealProgressBar().getValue() > 0,
                            "Progress bar della MealCard aggiornata immediatamente");
                    assertTrue(colazioneCard.getCarbsProgressBar().getValue() > 0,
                            "Progress bar macro Carboidrati della MealCard aggiornata");
                    assertTrue(diaryPanel.getCaloriesProgressBar().getValue() > 0,
                            "Progress bar target del Cockpit aggiornata immediatamente");
                });
            } catch (java.lang.reflect.InvocationTargetException ite) {
                Throwable cause = ite.getCause() != null ? ite.getCause() : ite;
                throw new AssertionError("Errore test Quick-Add Chips: " + cause.getMessage(), cause);
            } catch (Exception ex) {
                throw new AssertionError("Errore test Quick-Add Chips: " + ex.getMessage(), ex);
            } finally {
                if (tempUserData != null) {
                    try {
                        java.nio.file.Files.deleteIfExists(tempUserData);
                    } catch (Exception ignored) {
                    }
                }
            }
        });

        // Test 31: Rollover Strategy sincronizzato (TopContextBar <-> Cockpit <-> WeeklyPlanTabPanel) e feedback Salvadanaio
        test("TopContextBar, DiaryTabPanel & WeeklyPlanTabPanel - Rollover Strategy e Trasferimento Salvadanaio", () -> {
            java.nio.file.Path tempUserData = null;
            try {
                tempUserData = java.nio.file.Files.createTempFile("gymac-rollover-test-", ".json");
                java.nio.file.Files.deleteIfExists(tempUserData);
                final java.nio.file.Path isolatedUserPath = tempUserData;

                javax.swing.SwingUtilities.invokeAndWait(() -> {
                    JsonFoodRepository isolatedRepo = JsonFoodRepository.withUserDataPath(isolatedUserPath);
                    it.gymac.ui.views.MainFrame frame = new it.gymac.ui.views.MainFrame("Gym AC Rollover Test", isolatedRepo);
                    try {
                        frame.setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);

                        DiaryService ds = frame.getDiaryService();
                        it.gymac.ui.components.TopContextBar topBar = frame.getTopContextBar();
                        it.gymac.ui.tabs.DiaryTabPanel diaryTab = frame.getDiaryTab();
                        it.gymac.ui.tabs.WeeklyPlanTabPanel weeklyTab = frame.getWeeklyPlanTab();

                        javax.swing.JComboBox<DailyRolloverOption> topCombo = topBar.getRolloverComboBox();
                        javax.swing.JComboBox<DailyRolloverOption> cockpitCombo = diaryTab.getDailyRolloverCombo();

                        assertEq(3, topCombo.getItemCount(), 0);
                        assertEq(3, cockpitCombo.getItemCount(), 0);
                        assertEq("Azzera Residuo", topCombo.getItemAt(0).getLabel());
                        assertEq("Spalma su Domani", topCombo.getItemAt(1).getLabel());
                        assertEq("Invia al Salvadanaio", topCombo.getItemAt(2).getLabel());

                        NutritionService ns = new NutritionService();
                        NutritionPlan plan = ns.calculatePlan(new UserProfile(
                                180, 75, 28, Gender.MALE, ActivityLevel.MODERATAMENTE_ATTIVO, FitnessGoal.MAINTENANCE));
                        ds.setActivePlan(plan);

                        List<FoodItem> catalog = isolatedRepo.findAll();
                        assertTrue(!catalog.isEmpty(), "Il catalogo alimenti non deve essere vuoto");
                        ds.addFoodToMeal(MealType.COLAZIONE, catalog.get(0), 100.0);

                        java.time.LocalDate today = java.time.LocalDate.now();
                        int expectedDeficit = ds.getActiveDayCalorieDeficit();
                        assertTrue(expectedDeficit > 0, "La giornata deve chiudersi in deficit calorico");

                        String weeklyBefore = weeklyTab.getWeekendBankText();

                        // 1. Selezione "Spalma su Domani" dalla TopContextBar -> sincronia su Cockpit e Piano Settimanale
                        topCombo.setSelectedItem(DailyRolloverOption.SPALMA_SU_DOMANI);
                        assertTrue(cockpitCombo.getSelectedItem() == DailyRolloverOption.SPALMA_SU_DOMANI,
                                "Cockpit deve sincronizzarsi su 'Spalma su Domani'");
                        assertTrue(ds.getTomorrowCarryoverCalories(today.plusDays(1)) > 0,
                                "Il residuo in deficit deve generare carryover positivo su domani");
                        assertEq(0, ds.getBankedCaloriesForDate(today), 0);

                        // 2. Selezione "Invia al Salvadanaio" dal Cockpit -> animazione/feedback e sync istantaneo senza cambio tab
                        cockpitCombo.setSelectedItem(DailyRolloverOption.INVIA_AL_SALVADANAIO);
                        assertTrue(topCombo.getSelectedItem() == DailyRolloverOption.INVIA_AL_SALVADANAIO,
                                "TopContextBar deve sincronizzarsi su 'Invia al Salvadanaio'");
                        assertEq(expectedDeficit, ds.getBankedCaloriesForDate(today), 0);
                        assertEq(expectedDeficit, ds.getLastBankTransferDelta(), 0);
                        assertTrue(ds.getCheatMealBankCalories() >= expectedDeficit,
                                "Salvadanaio Weekend deve ricevere il deficit calorico");

                        assertTrue(diaryTab.isTransferFeedbackVisible(),
                                "Il Cockpit deve mostrare il feedback visivo di trasferimento al Bank");
                        String feedback = diaryTab.getTransferFeedbackText();
                        assertTrue(feedback.contains("trasferite al Bank"),
                                "Il feedback visivo deve recitare '+ X kcal trasferite al Bank': " + feedback);
                        assertTrue(feedback.toLowerCase().contains("salvadanaio"),
                                "Il feedback visivo deve menzionare anche il Salvadanaio");
                        assertTrue(feedback.replaceAll("[^0-9]", "").contains(String.valueOf(expectedDeficit)),
                                "Il feedback visivo deve indicare le kcal trasferite (" + expectedDeficit + ")");

                        int bankFromState = ds.getUserDataState().activeUser().cheatMealBankCalories();
                        assertEq(ds.getCheatMealBankCalories(), bankFromState, 0);

                        String weeklyAfter = weeklyTab.getWeekendBankText();
                        assertTrue(!weeklyAfter.equals(weeklyBefore),
                                "WeeklyPlanTabPanel deve aggiornarsi istantaneamente senza cambiare tab");
                        assertTrue(weeklyAfter.replaceAll("[^0-9]", "")
                                        .contains(String.valueOf(bankFromState)),
                                "WeeklyPlanTabPanel deve mostrare cheatMealBankCalories da UserDataState");

                        // 3. Selezione "Azzera Residuo" -> azzera lo stato del giorno su tutti i pannelli
                        topCombo.setSelectedItem(DailyRolloverOption.AZZERA_RESIDUO);
                        assertTrue(cockpitCombo.getSelectedItem() == DailyRolloverOption.AZZERA_RESIDUO,
                                "Cockpit deve sincronizzarsi su 'Azzera Residuo'");
                        assertEq(0, ds.getBankedCaloriesForDate(today), 0);
                        assertEq(0, ds.getTomorrowCarryoverCalories(today.plusDays(1)), 0);
                        assertEq(0, ds.getCheatMealBankCalories(), 0);
                        assertTrue(weeklyTab.getWeekendBankText().replaceAll("[^0-9]", "").contains("0"),
                                "WeeklyPlanTabPanel deve riflettere immediatamente l'azzeramento");
                    } finally {
                        frame.dispose();
                    }
                });
            } catch (Exception e) {
                throw new AssertionError("Errore esecuzione test UI Rollover: " + e.getMessage(), e);
            } finally {
                if (tempUserData != null) {
                    try {
                        java.nio.file.Files.deleteIfExists(tempUserData);
                    } catch (Exception ignored) {
                    }
                }
            }
        });

        // Test 32: FoodCatalogTabPanel - Leggibilita Tabella e Progressive Disclosure Pannello Contesto
        test("FoodCatalogTabPanel - Progressive Disclosure e Pannello Contesto Selezione", () -> {
            java.nio.file.Path tempUserData = null;
            try {
                tempUserData = java.nio.file.Files.createTempFile("gymac-catalog-test-", ".json");
                java.nio.file.Files.deleteIfExists(tempUserData);
                final java.nio.file.Path isolatedUserPath = tempUserData;

                javax.swing.SwingUtilities.invokeAndWait(() -> {
                    JsonFoodRepository isolatedRepo = JsonFoodRepository.withUserDataPath(isolatedUserPath);
                    final FoodItem[] capturedFood = new FoodItem[1];
                    final MealType[] capturedMeal = new MealType[1];
                    final double[] capturedGrams = new double[1];
                    final int[] addCallCount = new int[1];

                    it.gymac.ui.tabs.FoodCatalogTabPanel catalogPanel =
                            new it.gymac.ui.tabs.FoodCatalogTabPanel(isolatedRepo, () -> {});
                    catalogPanel.setNavigator(new it.gymac.ui.ViewNavigator() {
                        @Override public void navigateToTab(int tabIndex) {}
                        @Override public void applyTargetPlanAndNavigateToDiary(NutritionPlan plan) {}
                        @Override public void addFoodToDiary(MealType mealType, FoodItem food, double grams, boolean switchToDiary) {
                            capturedMeal[0] = mealType;
                            capturedFood[0] = food;
                            capturedGrams[0] = grams;
                            addCallCount[0]++;
                        }
                        @Override public void navigateToCatalogForMeal(MealType mealType) {}
                        @Override public void preselectFoodInDiary(FoodItem food) {}
                        @Override public void navigateToCatalogWithSearch(String query, FoodCategory category) {}
                        @Override public void showNotification(String message) {}
                    });

                    javax.swing.JTable table = catalogPanel.getFoodTable();
                    javax.swing.JPanel contextPanel = catalogPanel.getSelectionContextPanel();

                    // 1. Progressive Disclosure: pannello controlli operativi nascosto finche nessuna riga e selezionata
                    assertEq(-1, table.getSelectedRow(), 0);
                    assertFalse(catalogPanel.isSelectionContextVisible(),
                            "Il pannello di contesto per aggiunta al diario deve essere nascosto senza selezione");

                    // Controlli operativi dentro selectionContextPanel (non sopra la tabella)
                    assertTrue(javax.swing.SwingUtilities.isDescendingFrom(catalogPanel.getAddToDiaryButton(), contextPanel),
                            "'Aggiungi al Diario' deve trovarsi nel pannello di contesto");
                    assertTrue(javax.swing.SwingUtilities.isDescendingFrom(catalogPanel.getQuickAddBaseButton(), contextPanel),
                            "'Inserisci Porzione Base' deve trovarsi nel pannello di contesto");
                    assertTrue(javax.swing.SwingUtilities.isDescendingFrom(catalogPanel.getActiveMealComboBox(), contextPanel),
                            "Il selettore Destinazione deve trovarsi nel pannello di contesto");
                    assertTrue(javax.swing.SwingUtilities.isDescendingFrom(catalogPanel.getPortionAmountField(), contextPanel),
                            "Il campo grammi esatti deve trovarsi nel pannello di contesto");

                    // Verifica leggibilita tabella e preservazione unitRenderer distinto dal numericRenderer
                    assertTrue(table.getRowHeight() >= 38, "Altezza righe adeguata per leggibilita");
                    assertTrue(table.getColumnModel().getColumn(2).getCellRenderer()
                                    != table.getColumnModel().getColumn(3).getCellRenderer(),
                            "Il renderer colonna Unita deve restare distinto dal renderer numerico");
                    assertTrue(table.getRowCount() > 0, "Il catalogo deve contenere alimenti");

                    // 2. Selezione riga -> apparizione pannello di contesto con alimento in grassetto
                    table.setRowSelectionInterval(0, 0);
                    FoodItem selected = catalogPanel.getSelectedFood();
                    assertTrue(selected != null, "Alimento selezionato presente");
                    assertTrue(catalogPanel.isSelectionContextVisible(),
                            "Il pannello di contesto deve apparire dopo la selezione di una riga");
                    assertEq(selected.name(), catalogPanel.getSelectedFoodTitleText());
                    assertTrue(catalogPanel.getSelectedFoodTitleLabel().getFont().isBold(),
                            "Il nome dell'alimento selezionato deve essere mostrato in grassetto");

                    // 2b. Se la selezione viene persa, il pannello deve scomparire subito
                    table.clearSelection();
                    assertFalse(catalogPanel.isSelectionContextVisible(),
                            "Alla perdita della selezione il pannello operativo deve scomparire");

                    // Riseleziona per proseguire con inserimento e validazione
                    table.setRowSelectionInterval(0, 0);
                    assertTrue(catalogPanel.isSelectionContextVisible(),
                            "Il pannello deve riapparire alla nuova selezione");

                    // 3. Validazione input porzione errato -> nessuna aggiunta, selezione preservata
                    catalogPanel.getPortionAmountField().setText("-20");
                    catalogPanel.getAddToDiaryButton().doClick();
                    assertEq(0, addCallCount[0], 0);
                    assertTrue(catalogPanel.isSelectionContextVisible(),
                            "Con porzione non valida il pannello deve restare visibile per correzione");

                    // 4. Porzione valida (225) + cambio pasto -> aggiunta esatta + pulizia selezione
                    catalogPanel.setActiveMeal(MealType.CENA);
                    catalogPanel.getPortionAmountField().setText("225");
                    assertTrue(catalogPanel.getPortionPreviewText().contains("225"),
                            "Anteprima nutrizionale deve riflettere i 225 grammi/ml inseriti");
                    catalogPanel.getAddToDiaryButton().doClick();

                    assertEq(1, addCallCount[0], 0);
                    assertTrue(capturedFood[0] != null && capturedFood[0].id().equals(selected.id()),
                            "L'alimento aggiunto deve coincidere con quello mostrato nel pannello di contesto");
                    assertTrue(capturedMeal[0] == MealType.CENA, "La destinazione deve essere Cena");
                    assertEq(225.0, capturedGrams[0], 0.01);
                    assertEq(-1, table.getSelectedRow(), 0);
                    assertFalse(catalogPanel.isSelectionContextVisible(),
                            "Dopo l'aggiunta la selezione si azzera nascondendo il pannello per evitare doppi invii");
                });
            } catch (Exception e) {
                throw new AssertionError("Errore esecuzione test FoodCatalogTabPanel: " + e.getMessage(), e);
            } finally {
                if (tempUserData != null) {
                    try {
                        java.nio.file.Files.deleteIfExists(tempUserData);
                    } catch (Exception ignored) {
                    }
                }
            }
        });

        // Test 33: Toggle bottone stile menu per nascondere/espandere la sidebar laterale e guadagnare spazio
        test("MainFrame & TopContextBar - Toggle Menu Sidebar per Piu Spazio", () -> {
            java.nio.file.Path tempUserData = null;
            try {
                tempUserData = java.nio.file.Files.createTempFile("gymac-sidebar-toggle-test-", ".json");
                java.nio.file.Files.deleteIfExists(tempUserData);
                final java.nio.file.Path isolatedUserPath = tempUserData;

                javax.swing.SwingUtilities.invokeAndWait(() -> {
                    JsonFoodRepository isolatedRepo = JsonFoodRepository.withUserDataPath(isolatedUserPath);
                    it.gymac.ui.views.MainFrame frame = new it.gymac.ui.views.MainFrame("Gym AC Sidebar Test", isolatedRepo);
                    try {
                        frame.setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
                        frame.setSize(1240, 800);
                        frame.validate();

                        it.gymac.ui.components.TopContextBar topBar = frame.getTopContextBar();
                        it.gymac.ui.components.NavigationSidebar sidebar = frame.getSidebar();
                        javax.swing.JButton menuBtn = topBar.getMenuToggleButton();

                        assertFalse(frame.isSidebarCollapsed(), "La sidebar deve partire espansa all'avvio");
                        assertTrue(sidebar.isVisible(), "La sidebar deve essere visibile all'avvio");
                        assertTrue(menuBtn.isVisible(), "Il bottone stile menu deve essere visibile nella barra superiore");

                        int expandedSidebarWidth = sidebar.getWidth();
                        int expandedWorkspaceWidth = topBar.getWidth();
                        assertTrue(expandedSidebarWidth >= 220, "Larghezza sidebar espansa attesa >= 220px");

                        // 1. Click sul bottone stile menu -> sidebar nascosta, workspace guadagna spazio
                        menuBtn.doClick();
                        frame.validate();

                        assertTrue(frame.isSidebarCollapsed(), "La sidebar deve risultare compressa dopo il click");
                        assertFalse(sidebar.isVisible(), "La sidebar deve essere nascosta per liberare spazio");
                        int collapsedWorkspaceWidth = topBar.getWidth();
                        assertTrue(collapsedWorkspaceWidth >= expandedWorkspaceWidth + expandedSidebarWidth,
                                "La compressione della sidebar deve ampliare l'area di lavoro dello spazio liberato");

                        // 2. Secondo click -> sidebar ripristinata esattamente
                        menuBtn.doClick();
                        frame.validate();

                        assertFalse(frame.isSidebarCollapsed(), "La sidebar deve tornare espansa al secondo click");
                        assertTrue(sidebar.isVisible(), "La sidebar deve tornare visibile");
                        assertEq(expandedWorkspaceWidth, topBar.getWidth(), 2);
                    } finally {
                        frame.dispose();
                    }
                });
            } catch (Exception e) {
                throw new AssertionError("Errore esecuzione test Toggle Menu Sidebar: " + e.getMessage(), e);
            } finally {
                if (tempUserData != null) {
                    try {
                        java.nio.file.Files.deleteIfExists(tempUserData);
                    } catch (Exception ignored) {
                    }
                }
            }
        });

        // Test 34: FitnessGoal.WELLNESS, KatchMcArdleFormula, NutritionService BF & CalculatorTabPanel Progressive Disclosure
        test("FitnessGoal.WELLNESS, KatchMcArdleFormula & CalculatorTabPanel Progressive Disclosure", () -> {
            // 1. Verifica Backend WELLNESS e Katch-McArdle
            assertEq(0.0, FitnessGoal.WELLNESS.getCalorieAdjustmentMultiplier(), 0.001);
            assertEq(1.2, FitnessGoal.WELLNESS.getTargetProteinPerKg(), 0.01);

            KatchMcArdleFormula katch = new KatchMcArdleFormula();
            assertTrue(katch.requiresBodyFat(), "Katch-McArdle deve richiedere Body Fat %");
            // Peso 80 kg, 15% body fat -> 68 kg massa magra -> 370 + 21.6 * 68 = 1838.8 kcal
            assertEq(1838.8, katch.calculate(180, 80, 30, Gender.MALE, 15.0), 0.01);

            NutritionService ns = new NutritionService();
            UserProfile wellnessProfile = new UserProfile(
                    175, 70, 32, Gender.MALE, ActivityLevel.SEDENTARIO, FitnessGoal.WELLNESS);
            NutritionPlan wellnessPlan = ns.calculatePlan(wellnessProfile, new KatchMcArdleFormula(), 20.0);
            assertEq("Katch-McArdle", wellnessPlan.formulaName());
            // 70 kg * 0.8 = 56 kg massa magra -> BMR = 370 + 21.6 * 56 = 1579.6
            assertEq(1579.6, wellnessPlan.bmr(), 0.01);
            // TDEE = 1579.6 * 1.2 = 1895.52 -> WELLNESS senza surplus/deficit -> target ~1896
            assertEq(1896, wellnessPlan.targetCalories(), 1);
            assertEq(84.0, wellnessPlan.macroBreakdown().proteinGrams(), 0.1);

            boolean thrownWithoutBf = false;
            try {
                ns.calculatePlan(wellnessProfile, new KatchMcArdleFormula(), null);
            } catch (IllegalArgumentException expected) {
                thrownWithoutBf = true;
            }
            assertTrue(thrownWithoutBf, "NutritionService deve bloccare Katch-McArdle senza Body Fat %");

            // 2. Verifica UI CalculatorTabPanel Progressive Disclosure, svuotamento stato e persistenza
            java.nio.file.Path tempUserData = null;
            try {
                tempUserData = java.nio.file.Files.createTempFile("gymac-calc-pd-test-", ".json");
                java.nio.file.Files.deleteIfExists(tempUserData);
                final java.nio.file.Path isolatedUserPath = tempUserData;

                javax.swing.SwingUtilities.invokeAndWait(() -> {
                    JsonFoodRepository repo = JsonFoodRepository.withUserDataPath(isolatedUserPath);
                    it.gymac.ui.views.MainFrame frame = new it.gymac.ui.views.MainFrame("Gym AC Calc PD Test", repo);
                    try {
                        frame.setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
                        it.gymac.ui.tabs.CalculatorTabPanel calc = frame.getCalculatorTab();

                        // ComboBox devono contenere WELLNESS e KATCH_MCARDLE
                        javax.swing.JComboBox<FitnessGoal> goalCombo = calc.getGoalComboBox();
                        javax.swing.JComboBox<BmrFormulaType> formulaCombo = calc.getFormulaComboBox();
                        boolean hasWellness = false;
                        for (int i = 0; i < goalCombo.getItemCount(); i++) {
                            if (goalCombo.getItemAt(i) == FitnessGoal.WELLNESS) hasWellness = true;
                        }
                        boolean hasKatch = false;
                        for (int i = 0; i < formulaCombo.getItemCount(); i++) {
                            if (formulaCombo.getItemAt(i) == BmrFormulaType.KATCH_MCARDLE) hasKatch = true;
                        }
                        assertTrue(hasWellness, "ComboBox Obiettivo deve includere FitnessGoal.WELLNESS");
                        assertTrue(hasKatch, "ComboBox Formula BMR deve includere BmrFormulaType.KATCH_MCARDLE");

                        // Default: Mifflin-St Jeor -> Massa Grassa (%) nascosta
                        assertFalse(calc.isBodyFatFieldVisible(),
                                "Il campo Massa Grassa (%) deve essere nascosto di default");

                        // Seleziona Katch-McArdle -> Massa Grassa (%) appare
                        formulaCombo.setSelectedItem(BmrFormulaType.KATCH_MCARDLE);
                        assertTrue(calc.isBodyFatFieldVisible(),
                                "Selezionando Katch-McArdle il campo Massa Grassa (%) deve apparire");

                        NutritionPlan prevPlan = calc.getLastCalculatedPlan();

                        // Calcolo bloccato se Massa Grassa (%) vuota
                        calc.getBodyFatField().setText("");
                        calc.getCalculateButton().doClick();
                        assertTrue(calc.getBodyFatField().hasError(),
                                "Campo Massa Grassa vuoto con Katch-McArdle deve mostrare errore inline");
                        assertTrue(calc.getLastCalculatedPlan() == prevPlan,
                                "Calcolo deve essere bloccato se Massa Grassa (%) è vuota");

                        // Calcolo bloccato se Massa Grassa (%) invalida
                        calc.getBodyFatField().setText("95");
                        calc.getCalculateButton().doClick();
                        assertTrue(calc.getBodyFatField().hasError(),
                                "Campo Massa Grassa fuori scala (95%) deve mostrare errore inline");
                        assertTrue(calc.getLastCalculatedPlan() == prevPlan,
                                "Calcolo deve essere bloccato se Massa Grassa (%) è invalida");

                        // Calcolo valido con Katch-McArdle (peso default 72 -> 15% BF -> LBM 61.2 -> BMR 1691.92) + WELLNESS
                        goalCombo.setSelectedItem(FitnessGoal.WELLNESS);
                        calc.getBodyFatField().setText("15");
                        calc.getCalculateButton().doClick();
                        assertFalse(calc.getBodyFatField().hasError(), "Errore inline deve sparire con input valido");

                        NutritionPlan katchPlan = calc.getLastCalculatedPlan();
                        assertTrue(katchPlan != null, "Piano Katch-McArdle calcolato");
                        assertEq("Katch-McArdle", katchPlan.formulaName());
                        assertTrue(katchPlan.profile().fitnessGoal() == FitnessGoal.WELLNESS,
                                "Obiettivo WELLNESS deve essere applicato al piano");
                        assertEq(15.0, katchPlan.profile().bodyFatPercentage(), 0.01);

                        // Ritorno a Harris-Benedict/Mifflin -> campo sparisce e valore viene svuotato
                        formulaCombo.setSelectedItem(BmrFormulaType.HARRIS_BENEDICT);
                        assertFalse(calc.isBodyFatFieldVisible(),
                                "Tornando a Harris-Benedict il campo Massa Grassa (%) deve scomparire");
                        assertEq("", calc.getBodyFatField().getText());
                        assertFalse(calc.getBodyFatField().hasError(),
                                "Anche eventuali errori inline devono essere ripuliti al cambio formula");
                    } finally {
                        frame.dispose();
                    }
                });
            } catch (Exception e) {
                throw new AssertionError("Errore test Progressive Disclosure CalculatorTabPanel: " + e.getMessage(), e);
            } finally {
                if (tempUserData != null) {
                    try {
                        java.nio.file.Files.deleteIfExists(tempUserData);
                    } catch (Exception ignored) {
                    }
                }
            }
        });

        // Test 35: MacroDonutChartPanel Zero-Dependency Java2D & Integrazione live nel Cockpit Giornata
        test("MacroDonutChartPanel & DiaryTabPanel - Donut Chart Java2D e Aggiornamento Live", () -> {
            // 1. Verifica rendering Java2D offscreen in vari stati (vuoto, singolo macro, bilanciato)
            it.gymac.ui.components.MacroDonutChartPanel standalone =
                    new it.gymac.ui.components.MacroDonutChartPanel(30, 45, 25, 1850);
            assertEq(30, standalone.getProteinPercent(), 0);
            assertEq(45, standalone.getCarbsPercent(), 0);
            assertEq(25, standalone.getFatPercent(), 0);
            assertEq(1850, standalone.getTotalCalories(), 0);

            standalone.setSize(256, 132);
            java.awt.image.BufferedImage canvas =
                    new java.awt.image.BufferedImage(256, 132, java.awt.image.BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics2D g2 = canvas.createGraphics();
            standalone.paint(g2);
            standalone.setMacros(0, 0, 0, 0);
            standalone.paint(g2);
            standalone.setMacros(100, 0, 0, 400);
            standalone.paint(g2);
            g2.dispose();

            // 1b. Verifica modalita compatta per Cockpit orizzontale
            standalone.setCompactMode(true);
            assertTrue(standalone.isCompactMode(), "Modalita compatta attiva");
            standalone.setSize(76, 76);
            java.awt.image.BufferedImage compactCanvas =
                    new java.awt.image.BufferedImage(76, 76, java.awt.image.BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics2D cg2 = compactCanvas.createGraphics();
            standalone.setMacros(35, 40, 25, 2150);
            standalone.paint(cg2);
            cg2.dispose();

            // 2. Verifica integrazione live in DiaryTabPanel (aggiunta alimento + Drag & Drop)
            java.nio.file.Path tempUserData = null;
            try {
                tempUserData = java.nio.file.Files.createTempFile("gymac-donut-test-", ".json");
                java.nio.file.Files.deleteIfExists(tempUserData);

                JsonFoodRepository repo = JsonFoodRepository.withUserDataPath(tempUserData);
                DiaryService ds = new DiaryService(repo, repo);
                FoodItem pollo = repo.search("Petto di Pollo", null).get(0);
                FoodItem yogurt = repo.search("Yogurt Greco", null).get(0);

                javax.swing.SwingUtilities.invokeAndWait(() -> {
                    it.gymac.ui.tabs.DiaryTabPanel diaryPanel = new it.gymac.ui.tabs.DiaryTabPanel(ds);
                    it.gymac.ui.components.MacroDonutChartPanel chart = diaryPanel.getMacroDonutChart();

                    // Stato iniziale vuoto
                    assertEq(0, chart.getTotalCalories(), 0);
                    assertEq(0, chart.getProteinPercent(), 0);

                    // Aggiunta alimenti -> aggiornamento immediato del Donut Chart
                    ds.addFoodToMeal(MealType.COLAZIONE, yogurt, 150.0);
                    ds.addFoodToMeal(MealType.PRANZO, pollo, 200.0);

                    int kcalAfterAdd = chart.getTotalCalories();
                    int sumPct = chart.getProteinPercent() + chart.getCarbsPercent() + chart.getFatPercent();
                    assertTrue(kcalAfterAdd > 0, "Calorie totali nel Donut Chart aggiornate > 0");
                    assertEq(100, sumPct, 1);

                    // Spostamento via Drag & Drop -> onMealEntryMoved aggiorna il Donut Chart
                    it.gymac.ui.tabs.MealCardPanel colazioneCard = diaryPanel.getMealCardPanel(MealType.COLAZIONE);
                    it.gymac.ui.tabs.MealCardPanel spuntinoCard = diaryPanel.getMealCardPanel(MealType.SPUNTINO_MATTINA);
                    colazioneCard.getEntriesTable().setRowSelectionInterval(0, 0);
                    java.awt.datatransfer.Transferable tr = colazioneCard.createSelectedTransferable();
                    javax.swing.TransferHandler.TransferSupport dropSupport =
                            new javax.swing.TransferHandler.TransferSupport(spuntinoCard, tr);
                    assertTrue(spuntinoCard.getTransferHandler().importData(dropSupport), "Drop su Spuntino riuscito");

                    assertEq(kcalAfterAdd, chart.getTotalCalories(), 0);
                    assertEq(100, chart.getProteinPercent() + chart.getCarbsPercent() + chart.getFatPercent(), 1);
                    assertTrue(chart.isCompactMode(), "Il Donut Chart nel Cockpit orizzontale deve essere in modalita compatta");
                });
            } catch (Exception e) {
                throw new AssertionError("Errore test MacroDonutChartPanel: " + e.getMessage(), e);
            } finally {
                if (tempUserData != null) {
                    try {
                        java.nio.file.Files.deleteIfExists(tempUserData);
                    } catch (Exception ignored) {
                    }
                }
            }
        });

        // Test 36: Cockpit Giornata Orizzontale Compatto in DiaryTabPanel
        test("DiaryTabPanel - Cockpit Giornata Orizzontale Compatto", () -> {
            if (java.awt.GraphicsEnvironment.isHeadless()) {
                System.out.println("      (Skipping GUI Cockpit layout checks in headless mode)");
                return;
            }
            java.nio.file.Path tempUserData = null;
            try {
                tempUserData = java.nio.file.Files.createTempFile("gymac-cockpit-horiz-", ".json");
                java.nio.file.Files.deleteIfExists(tempUserData);

                JsonFoodRepository repo = JsonFoodRepository.withUserDataPath(tempUserData);
                DiaryService ds = new DiaryService(repo, repo);
                NutritionPlan plan = new NutritionService().calculatePlan(
                        new UserProfile(178, 76, 29, Gender.MALE, ActivityLevel.MODERATAMENTE_ATTIVO, FitnessGoal.MAINTENANCE));
                ds.setActivePlan(plan);
                ds.addFoodToMeal(MealType.PRANZO, repo.search("Petto di Pollo", null).get(0), 180.0);

                javax.swing.SwingUtilities.invokeAndWait(() -> {
                    it.gymac.ui.tabs.DiaryTabPanel diaryPanel = new it.gymac.ui.tabs.DiaryTabPanel(ds);
                    diaryPanel.setSize(952, 650);
                    diaryPanel.doLayout();
                    layoutTree(diaryPanel);

                    javax.swing.JPanel cockpit = diaryPanel.getCockpitPanel();
                    assertTrue(cockpit != null && cockpit.isVisible(), "Cockpit Giornata deve essere visibile");
                    assertTrue(cockpit.getWidth() >= 900, "Cockpit deve estendersi orizzontalmente a piena larghezza: " + cockpit.getWidth());
                    assertTrue(cockpit.getHeight() <= 165, "Cockpit orizzontale compatto atteso <= 165px, effettivo: " + cockpit.getHeight());
                    assertTrue(cockpit.getWidth() > cockpit.getHeight() * 4,
                            "Proporzione orizzontale attesa (width > 4 * height), trovata: " + cockpit.getWidth() + "x" + cockpit.getHeight());

                    // Verifica compattezza orizzontale anche a larghezza minima finestra (1024px -> ~722px workspace)
                    diaryPanel.setSize(722, 530);
                    diaryPanel.doLayout();
                    layoutTree(diaryPanel);
                    assertTrue(cockpit.getWidth() >= 700, "Cockpit deve adattarsi orizzontalmente a 722px: " + cockpit.getWidth());
                    assertTrue(cockpit.getHeight() <= 165, "Cockpit deve restare compatto anche a 1024px: " + cockpit.getHeight());
                });
            } catch (Exception e) {
                throw new AssertionError("Errore test Cockpit orizzontale: " + e.getMessage(), e);
            } finally {
                if (tempUserData != null) {
                    try {
                        java.nio.file.Files.deleteIfExists(tempUserData);
                    } catch (Exception ignored) {
                    }
                }
            }
        });

        System.out.println("-------------------------------------------------");
        System.out.println("RISULTATO: " + passed + " passati, " + failed + " falliti.");
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void layoutTree(java.awt.Container container) {
        container.doLayout();
        for (java.awt.Component child : container.getComponents()) {
            if (child instanceof java.awt.Container nested) {
                layoutTree(nested);
            }
        }
    }

    private static void test(String name, Runnable runnable) {
        try {
            runnable.run();
            System.out.println("  [PASS] " + name);
            passed++;
        } catch (Throwable t) {
            System.err.println("  [FAIL] " + name + ": " + t.getMessage());
            failed++;
        }
    }

    private static void assertEq(double expected, double actual, double delta) {
        if (Math.abs(expected - actual) > delta) {
            throw new AssertionError("Atteso: " + expected + ", Effettivo: " + actual);
        }
    }

    private static void assertEq(String expected, String actual) {
        if (!java.util.Objects.equals(expected, actual)) {
            throw new AssertionError("Atteso: '" + expected + "', Effettivo: '" + actual + "'");
        }
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("Condizione non verificata: " + message);
        }
    }

    private static void assertFalse(boolean condition, String message) {
        if (condition) {
            throw new AssertionError("Condizione attesa false: " + message);
        }
    }
}

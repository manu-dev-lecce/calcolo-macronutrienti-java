package it.gymac.repository;

import it.gymac.domain.*;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Implementazione embedded zero-dependency del repository locale basata su JSON.
 * <p>
 * Gestisce in modo atomico e thread-safe sia:
 * <ul>
 *   <li>Il database degli alimenti ({@code data/foods.json} con fallback sul classpath).</li>
 *   <li>La persistenza locale dello stato utente ({@code user_data.json}): profili utente,
 *       piano/TDEE calcolato, target attivo sul diario e diario alimentare multi-data.</li>
 * </ul>
 */
public class JsonFoodRepository implements FoodRepository, UserDataRepository {

    public static final Path DEFAULT_FOODS_PATH = Paths.get("data", "foods.json");
    public static final Path DEFAULT_USER_DATA_PATH = Paths.get("user_data.json");

    private final Map<String, FoodItem> foodMap = new LinkedHashMap<>();
    private final Path localFilePath;
    private final Path userDataFilePath;

    public JsonFoodRepository() {
        this(DEFAULT_FOODS_PATH, DEFAULT_USER_DATA_PATH);
    }

    public JsonFoodRepository(Path localFilePath) {
        this(localFilePath, DEFAULT_USER_DATA_PATH);
    }

    public JsonFoodRepository(Path localFilePath, Path userDataFilePath) {
        this.localFilePath = (localFilePath != null) ? localFilePath : DEFAULT_FOODS_PATH;
        this.userDataFilePath = (userDataFilePath != null) ? userDataFilePath : DEFAULT_USER_DATA_PATH;
        loadDatabase();
    }

    /**
     * Crea un repository che usa il catalogo alimenti predefinito e salva lo stato utente
     * nel percorso indicato (utile per test isolati o profili portabili).
     */
    public static JsonFoodRepository withUserDataPath(Path userDataFilePath) {
        return new JsonFoodRepository(DEFAULT_FOODS_PATH, userDataFilePath);
    }

    public Path getLocalFilePath() {
        return localFilePath;
    }

    public Path getUserDataFilePath() {
        return userDataFilePath;
    }

    // =========================================================================
    // Gestione Catalogo Alimenti (foods.json)
    // =========================================================================

    private synchronized void loadDatabase() {
        foodMap.clear();

        // 1. Prova a caricare da file locale utente se esiste
        if (Files.exists(localFilePath)) {
            try {
                String json = Files.readString(localFilePath, StandardCharsets.UTF_8);
                parseAndPopulateFoods(json);
                if (!foodMap.isEmpty()) {
                    return;
                }
            } catch (Exception ignored) {
            }
        }

        // 2. Fallback su risorsa integrata nel classpath
        try (InputStream is = getClass().getResourceAsStream("/data/foods.json")) {
            if (is != null) {
                String json = new String(is.readAllBytes(), StandardCharsets.UTF_8);
                parseAndPopulateFoods(json);
            }
        } catch (Exception e) {
            System.err.println("Errore caricamento database alimenti dal classpath: " + e.getMessage());
        }

        // 3. Fallback per esecuzione da filesystem di sviluppo
        if (foodMap.isEmpty()) {
            Path devPath = Paths.get("src", "main", "resources", "data", "foods.json");
            if (Files.exists(devPath)) {
                try {
                    String json = Files.readString(devPath, StandardCharsets.UTF_8);
                    parseAndPopulateFoods(json);
                } catch (Exception ignored) {
                }
            }
        }
    }

    private void parseAndPopulateFoods(String json) {
        if (json == null || json.isBlank()) {
            return;
        }
        List<Object> array = SimpleJson.asArray(SimpleJson.parse(json));
        if (array == null) {
            return;
        }
        for (Object element : array) {
            FoodItem item = deserializeFoodItem(SimpleJson.asObject(element));
            if (item != null) {
                foodMap.put(item.id(), item);
            }
        }
    }

    @Override
    public synchronized List<FoodItem> findAll() {
        return new ArrayList<>(foodMap.values());
    }

    @Override
    public synchronized Optional<FoodItem> findById(String id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(foodMap.get(id));
    }

    @Override
    public synchronized List<FoodItem> search(String query, FoodCategory category) {
        String cleanQuery = (query != null) ? query.trim().toLowerCase() : "";
        List<FoodItem> results = new ArrayList<>();

        for (FoodItem item : foodMap.values()) {
            boolean matchesName = cleanQuery.isEmpty() || item.name().toLowerCase().contains(cleanQuery);
            boolean matchesCat = (category == null) || (item.category() == category);

            if (matchesName && matchesCat) {
                results.add(item);
            }
        }

        results.sort(Comparator.comparing(FoodItem::name));
        return results;
    }

    @Override
    public synchronized void save(FoodItem foodItem) {
        if (foodItem == null) {
            return;
        }
        foodMap.put(foodItem.id(), foodItem);
        persistFoodsToFile();
    }

    @Override
    public synchronized boolean delete(String id) {
        if (id == null) {
            return false;
        }
        FoodItem removed = foodMap.remove(id);
        if (removed != null) {
            persistFoodsToFile();
            return true;
        }
        return false;
    }

    @Override
    public synchronized int count() {
        return foodMap.size();
    }

    private synchronized void persistFoodsToFile() {
        List<Map<String, Object>> serialized = new ArrayList<>(foodMap.size());
        for (FoodItem item : foodMap.values()) {
            serialized.add(serializeFoodItem(item));
        }
        try {
            writeAtomically(localFilePath, SimpleJson.stringify(serialized));
        } catch (IOException e) {
            System.err.println("Impossibile salvare il database alimenti su file: " + e.getMessage());
        }
    }

    // =========================================================================
    // Gestione Persistenza Stato Utente (user_data.json)
    // =========================================================================

    @Override
    public synchronized UserDataState loadUserData() {
        if (!Files.exists(userDataFilePath)) {
            return UserDataState.empty();
        }
        try {
            String json = Files.readString(userDataFilePath, StandardCharsets.UTF_8);
            if (json == null || json.isBlank()) {
                return UserDataState.empty();
            }
            Map<String, Object> root = SimpleJson.asObject(SimpleJson.parse(json));
            if (root == null) {
                return UserDataState.empty();
            }

            // Schema v2: multi-utente con activeUserId e array users
            List<Object> usersArr = SimpleJson.asArray(root.get("users"));
            if (usersArr != null) {
                String activeUserId = SimpleJson.asString(root.get("activeUserId"));
                List<UserAccount> users = new ArrayList<>();
                for (Object uObj : usersArr) {
                    UserAccount account = deserializeUserAccount(SimpleJson.asObject(uObj));
                    if (account != null) {
                        users.add(account);
                    }
                }
                return new UserDataState(activeUserId, users);
            }

            // Migrazione retrocompatibile da Schema v1 (singolo utente)
            UserAccount legacyAccount = deserializeLegacyV1Account(root);
            if (legacyAccount == null) {
                return UserDataState.empty();
            }
            return new UserDataState(legacyAccount.id(), List.of(legacyAccount));
        } catch (Exception e) {
            System.err.println("Impossibile caricare user_data.json (" + userDataFilePath + "): " + e.getMessage());
            return UserDataState.empty();
        }
    }

    @Override
    public synchronized void saveUserData(UserDataState state) {
        UserDataState safeState = (state != null) ? state : UserDataState.empty();

        Map<String, Object> root = new LinkedHashMap<>();
        root.put("schemaVersion", 2);
        root.put("updatedAt", LocalDateTime.now().withNano(0).toString());
        root.put("activeUserId", safeState.activeUserId());

        List<Map<String, Object>> usersList = new ArrayList<>(safeState.users().size());
        for (UserAccount account : safeState.users()) {
            usersList.add(serializeUserAccount(account));
        }
        root.put("users", usersList);

        try {
            writeAtomically(userDataFilePath, SimpleJson.stringify(root));
        } catch (IOException e) {
            System.err.println("Impossibile salvare user_data.json (" + userDataFilePath + "): " + e.getMessage());
        }
    }

    private Map<String, Object> serializeUserAccount(UserAccount account) {
        Map<String, Object> obj = new LinkedHashMap<>();
        obj.put("id", account.id());
        obj.put("displayName", account.displayName());
        obj.put("profile", serializeUserProfile(account.profile()));
        obj.put("lastCalculatedPlan", serializeNutritionPlan(account.lastCalculatedPlan()));
        obj.put("activeDiaryPlan", serializeNutritionPlan(account.activeDiaryPlan()));
        obj.put("rolloverStrategy", account.rolloverStrategy().name());
        obj.put("cheatMealBankCalories", account.cheatMealBankCalories());

        Map<String, Object> diariesMap = new TreeMap<>();
        for (Map.Entry<LocalDate, DailyDietDiary> entry : account.diaries().entrySet()) {
            diariesMap.put(entry.getKey().toString(), serializeDiary(entry.getValue()));
        }
        obj.put("diaries", diariesMap);
        return obj;
    }

    private UserAccount deserializeUserAccount(Map<String, Object> obj) {
        if (obj == null) {
            return null;
        }
        String id = SimpleJson.asString(obj.get("id"));
        String displayName = SimpleJson.asString(obj.get("displayName"));
        UserProfile profile = deserializeUserProfile(SimpleJson.asObject(obj.get("profile")));
        NutritionPlan lastCalculatedPlan = deserializeNutritionPlan(SimpleJson.asObject(obj.get("lastCalculatedPlan")));
        NutritionPlan activeDiaryPlan = deserializeNutritionPlan(SimpleJson.asObject(obj.get("activeDiaryPlan")));
        RolloverStrategy strategy = parseEnum(RolloverStrategy.class, SimpleJson.asString(obj.get("rolloverStrategy")),
                RolloverStrategy.DISTRIBUTE_REMAINING);
        int cheatMealBank = SimpleJson.asInt(obj.get("cheatMealBankCalories"), 0);
        Map<LocalDate, DailyDietDiary> diaries = deserializeDiariesMap(SimpleJson.asObject(obj.get("diaries")));

        return new UserAccount(id, displayName, profile, lastCalculatedPlan, activeDiaryPlan, strategy, cheatMealBank, diaries);
    }

    private UserAccount deserializeLegacyV1Account(Map<String, Object> root) {
        UserProfile activeProfile = deserializeUserProfile(SimpleJson.asObject(root.get("activeProfile")));
        NutritionPlan lastCalculatedPlan = deserializeNutritionPlan(SimpleJson.asObject(root.get("lastCalculatedPlan")));
        NutritionPlan activeDiaryPlan = deserializeNutritionPlan(SimpleJson.asObject(root.get("activeDiaryPlan")));
        RolloverStrategy strategy = parseEnum(RolloverStrategy.class, SimpleJson.asString(root.get("rolloverStrategy")),
                RolloverStrategy.DISTRIBUTE_REMAINING);
        int cheatMealBank = SimpleJson.asInt(root.get("cheatMealBankCalories"), 0);
        Map<LocalDate, DailyDietDiary> diaries = deserializeDiariesMap(SimpleJson.asObject(root.get("diaries")));

        if (activeProfile == null && lastCalculatedPlan == null && activeDiaryPlan == null && diaries.isEmpty()) {
            return null;
        }
        return new UserAccount(
                UserAccount.DEFAULT_USER_ID,
                UserAccount.DEFAULT_USER_NAME,
                activeProfile,
                lastCalculatedPlan,
                activeDiaryPlan,
                strategy,
                cheatMealBank,
                diaries
        );
    }

    private Map<LocalDate, DailyDietDiary> deserializeDiariesMap(Map<String, Object> diariesObj) {
        Map<LocalDate, DailyDietDiary> diaries = new TreeMap<>();
        if (diariesObj == null) {
            return diaries;
        }
        for (Map.Entry<String, Object> entry : diariesObj.entrySet()) {
            try {
                LocalDate date = LocalDate.parse(entry.getKey());
                DailyDietDiary diary = deserializeDiary(SimpleJson.asObject(entry.getValue()));
                if (diary != null) {
                    diaries.put(date, diary);
                }
            } catch (Exception ignored) {
            }
        }
        return diaries;
    }

    // =========================================================================
    // Serializzazione / Deserializzazione Modelli di Dominio
    // =========================================================================

    private Map<String, Object> serializeFoodItem(FoodItem item) {
        Map<String, Object> obj = new LinkedHashMap<>();
        obj.put("id", item.id());
        obj.put("name", item.name());
        obj.put("category", item.category().name());
        obj.put("unit", item.unitSymbol());
        obj.put("kcal100g", item.kcal100g());
        obj.put("protein100g", item.protein100g());
        obj.put("carbs100g", item.carbs100g());
        obj.put("fat100g", item.fat100g());
        obj.put("fiber100g", item.fiber100g());
        return obj;
    }

    private FoodItem deserializeFoodItem(Map<String, Object> obj) {
        if (obj == null) {
            return null;
        }
        String name = SimpleJson.asString(obj.get("name"));
        if (name == null || name.isBlank()) {
            return null;
        }
        String id = SimpleJson.asString(obj.get("id"));
        FoodCategory category = FoodCategory.fromString(SimpleJson.asString(obj.get("category")));
        if (category == null) {
            category = FoodCategory.INTEGRATORI_ALTRO;
        }
        PortionUnit unit = PortionUnit.fromString(SimpleJson.asString(obj.get("unit")));

        return new FoodItem(
                id,
                name,
                category,
                unit,
                SimpleJson.asDouble(obj.get("kcal100g"), 0.0),
                SimpleJson.asDouble(obj.get("protein100g"), 0.0),
                SimpleJson.asDouble(obj.get("carbs100g"), 0.0),
                SimpleJson.asDouble(obj.get("fat100g"), 0.0),
                SimpleJson.asDouble(obj.get("fiber100g"), 0.0)
        );
    }

    private Map<String, Object> serializeUserProfile(UserProfile profile) {
        if (profile == null) {
            return null;
        }
        Map<String, Object> obj = new LinkedHashMap<>();
        obj.put("heightCm", profile.heightCm());
        obj.put("weightKg", profile.weightKg());
        obj.put("age", profile.age());
        obj.put("gender", profile.gender().name());
        obj.put("activityLevel", profile.activityLevel().name());
        obj.put("fitnessGoal", profile.fitnessGoal().name());
        if (profile.bodyFatPercentage() != null) {
            obj.put("bodyFatPercentage", profile.bodyFatPercentage());
        }
        return obj;
    }

    private UserProfile deserializeUserProfile(Map<String, Object> obj) {
        if (obj == null) {
            return null;
        }
        double height = SimpleJson.asDouble(obj.get("heightCm"), 0.0);
        double weight = SimpleJson.asDouble(obj.get("weightKg"), 0.0);
        int age = SimpleJson.asInt(obj.get("age"), 0);
        if (height <= 0 || weight <= 0 || age <= 0) {
            return null;
        }
        Gender gender = Gender.fromString(SimpleJson.asString(obj.get("gender")));
        ActivityLevel activity = parseEnum(ActivityLevel.class, SimpleJson.asString(obj.get("activityLevel")),
                ActivityLevel.MODERATAMENTE_ATTIVO);
        FitnessGoal goal = parseEnum(FitnessGoal.class, SimpleJson.asString(obj.get("fitnessGoal")),
                FitnessGoal.MAINTENANCE);

        Double bodyFat = null;
        if (obj.get("bodyFatPercentage") != null) {
            double parsedBf = SimpleJson.asDouble(obj.get("bodyFatPercentage"), Double.NaN);
            if (!Double.isNaN(parsedBf) && parsedBf > 0.0) {
                bodyFat = parsedBf;
            }
        }

        return new UserProfile(height, weight, age, gender, activity, goal, bodyFat);
    }

    private Map<String, Object> serializeNutritionPlan(NutritionPlan plan) {
        if (plan == null) {
            return null;
        }
        Map<String, Object> obj = new LinkedHashMap<>();
        obj.put("formulaName", plan.formulaName());
        obj.put("bmr", plan.bmr());
        obj.put("tdee", plan.tdee());
        obj.put("targetCalories", plan.targetCalories());
        obj.put("profile", serializeUserProfile(plan.profile()));
        obj.put("macroBreakdown", serializeMacroBreakdown(plan.macroBreakdown()));
        return obj;
    }

    private NutritionPlan deserializeNutritionPlan(Map<String, Object> obj) {
        if (obj == null) {
            return null;
        }
        UserProfile profile = deserializeUserProfile(SimpleJson.asObject(obj.get("profile")));
        MacroBreakdown macros = deserializeMacroBreakdown(SimpleJson.asObject(obj.get("macroBreakdown")));
        if (profile == null || macros == null) {
            return null;
        }
        String formulaName = SimpleJson.asString(obj.get("formulaName"));
        double bmr = SimpleJson.asDouble(obj.get("bmr"), 0.0);
        double tdee = SimpleJson.asDouble(obj.get("tdee"), 0.0);
        int targetCalories = SimpleJson.asInt(obj.get("targetCalories"), macros.totalCalories());

        return new NutritionPlan(profile, formulaName, bmr, tdee, targetCalories, macros);
    }

    private Map<String, Object> serializeMacroBreakdown(MacroBreakdown mb) {
        if (mb == null) {
            return null;
        }
        Map<String, Object> obj = new LinkedHashMap<>();
        obj.put("totalCalories", mb.totalCalories());
        obj.put("proteinGrams", mb.proteinGrams());
        obj.put("carbGrams", mb.carbGrams());
        obj.put("fatGrams", mb.fatGrams());
        obj.put("proteinCalories", mb.proteinCalories());
        obj.put("carbCalories", mb.carbCalories());
        obj.put("fatCalories", mb.fatCalories());
        obj.put("proteinPercentage", mb.proteinPercentage());
        obj.put("carbPercentage", mb.carbPercentage());
        obj.put("fatPercentage", mb.fatPercentage());
        return obj;
    }

    private MacroBreakdown deserializeMacroBreakdown(Map<String, Object> obj) {
        if (obj == null) {
            return null;
        }
        return new MacroBreakdown(
                SimpleJson.asInt(obj.get("totalCalories"), 0),
                SimpleJson.asDouble(obj.get("proteinGrams"), 0.0),
                SimpleJson.asDouble(obj.get("carbGrams"), 0.0),
                SimpleJson.asDouble(obj.get("fatGrams"), 0.0),
                SimpleJson.asInt(obj.get("proteinCalories"), 0),
                SimpleJson.asInt(obj.get("carbCalories"), 0),
                SimpleJson.asInt(obj.get("fatCalories"), 0),
                SimpleJson.asInt(obj.get("proteinPercentage"), 0),
                SimpleJson.asInt(obj.get("carbPercentage"), 0),
                SimpleJson.asInt(obj.get("fatPercentage"), 0)
        );
    }

    private Map<String, Object> serializeDiary(DailyDietDiary diary) {
        Map<String, Object> obj = new LinkedHashMap<>();
        obj.put("waterConsumedMl", diary.getWaterConsumedMl());
        obj.put("waterTargetMl", diary.getWaterTargetMl());

        Map<String, Object> mealsMap = new LinkedHashMap<>();
        for (MealType type : MealType.values()) {
            List<MealEntry> entries = diary.getEntriesForMeal(type);
            if (!entries.isEmpty()) {
                List<Map<String, Object>> entryList = new ArrayList<>(entries.size());
                for (MealEntry entry : entries) {
                    Map<String, Object> entryObj = new LinkedHashMap<>();
                    entryObj.put("id", entry.id());
                    entryObj.put("foodId", entry.foodItem() != null ? entry.foodItem().id() : null);
                    entryObj.put("grams", entry.grams());
                    entryObj.put("foodSnapshot", entry.foodItem() != null ? serializeFoodItem(entry.foodItem()) : null);
                    entryList.add(entryObj);
                }
                mealsMap.put(type.name(), entryList);
            }
        }
        obj.put("meals", mealsMap);
        return obj;
    }

    private DailyDietDiary deserializeDiary(Map<String, Object> obj) {
        if (obj == null) {
            return null;
        }
        DailyDietDiary diary = new DailyDietDiary();
        diary.setWaterConsumed(SimpleJson.asInt(obj.get("waterConsumedMl"), 0));
        int waterTarget = SimpleJson.asInt(obj.get("waterTargetMl"), 2500);
        if (waterTarget > 0) {
            diary.setWaterTargetMl(waterTarget);
        }

        Map<String, Object> mealsObj = SimpleJson.asObject(obj.get("meals"));
        if (mealsObj != null) {
            for (MealType type : MealType.values()) {
                List<Object> arr = SimpleJson.asArray(mealsObj.get(type.name()));
                if (arr == null) {
                    continue;
                }
                for (Object itemObj : arr) {
                    Map<String, Object> entryMap = SimpleJson.asObject(itemObj);
                    if (entryMap == null) {
                        continue;
                    }
                    String entryId = SimpleJson.asString(entryMap.get("id"));
                    String foodId = SimpleJson.asString(entryMap.get("foodId"));
                    double grams = SimpleJson.asDouble(entryMap.get("grams"), 0.0);
                    if (grams <= 0) {
                        continue;
                    }

                    FoodItem food = findById(foodId)
                            .orElseGet(() -> deserializeFoodItem(SimpleJson.asObject(entryMap.get("foodSnapshot"))));
                    if (food != null) {
                        String resolvedId = (entryId != null && !entryId.isBlank()) ? entryId : UUID.randomUUID().toString();
                        diary.addEntry(type, new MealEntry(resolvedId, food, grams, food.calculateForPortion(grams)));
                    }
                }
            }
        }
        return diary;
    }

    private <E extends Enum<E>> E parseEnum(Class<E> enumType, String name, E fallback) {
        if (name == null || name.isBlank()) {
            return fallback;
        }
        try {
            return Enum.valueOf(enumType, name.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return fallback;
        }
    }

    private void writeAtomically(Path target, String content) throws IOException {
        Path parent = target.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Path tempFile = Files.createTempFile(parent != null ? parent : Paths.get("."), "gymac-", ".tmp");
        try {
            Files.writeString(tempFile, content, StandardCharsets.UTF_8);
            try {
                Files.move(tempFile, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(tempFile, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }
}

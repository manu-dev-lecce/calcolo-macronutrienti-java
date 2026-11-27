package it.gymac.service;

import it.gymac.domain.*;
import it.gymac.matematica.RolloverEngine;
import it.gymac.repository.FoodRepository;
import it.gymac.repository.UserDataRepository;

import java.time.LocalDate;
import java.util.*;

/**
 * Servizio applicativo per la gestione del diario alimentare giornaliero e settimanale.
 * Integra:
 * 1. Supporto multi-data e calendario settimanale con duplicazione rapida pasti
 * 2. Dynamic Rollover adattivo e salvadanaio per il pasto libero (Cheat Meal Bank)
 * 3. Tracker di idratazione (ml) con target scientifico basato sul peso corporeo
 * 4. Smart Autofill predittivo combinatorio ("Il Maggiordomo del Pasto")
 * 5. Pattern reattivo con StateListener e persistenza immediata su {@link UserDataRepository}
 */
public class DiaryService {

    public interface DiaryStateListener {
        void onDiaryStateChanged(DailyDietDiary diary, DynamicBudgetReport report);

        /**
         * Notifica mirata dello spostamento di un alimento tra due pasti, così da consentire
         * l'aggiornamento incrementale delle sole card coinvolte senza ricaricare l'intera vista.
         */
        default void onMealEntryMoved(MealType fromMeal, MealType toMeal,
                                      DailyDietDiary diary, DynamicBudgetReport report) {
            onDiaryStateChanged(diary, report);
        }
    }

    private final FoodRepository foodRepository;
    private final UserDataRepository userDataRepository;
    private final RolloverEngine rolloverEngine = new RolloverEngine();
    private final SmartMacroFiller smartMacroFiller;
    private final FrequentFoodService frequentFoodService;

    private final List<DiaryStateListener> listeners = new ArrayList<>();

    // Gestione Multi-Utente & Multi-Giorno
    private LocalDate selectedDate = LocalDate.now();
    private final Map<LocalDate, DailyDietDiary> diariesByDate = new HashMap<>();

    private final Map<String, UserAccount> usersById = new LinkedHashMap<>();
    private String activeUserId = UserAccount.DEFAULT_USER_ID;
    private String activeUserName = UserAccount.DEFAULT_USER_NAME;

    private UserProfile activeProfile;
    private NutritionPlan lastCalculatedPlan;
    private NutritionPlan activePlan;
    private RolloverStrategy rolloverStrategy = RolloverStrategy.DISTRIBUTE_REMAINING;
    private int baseBankCalories = 0;
    private final Map<LocalDate, Integer> bankedCaloriesByDate = new LinkedHashMap<>();
    private int cheatMealBankCalories = 0;
    private int lastBankTransferDelta = 0;

    public DiaryService(FoodRepository foodRepository) {
        this(foodRepository, null);
    }

    public DiaryService(FoodRepository foodRepository, UserDataRepository userDataRepository) {
        this.foodRepository = foodRepository;
        this.userDataRepository = userDataRepository;
        this.smartMacroFiller = new SmartMacroFiller(foodRepository);
        this.frequentFoodService = new FrequentFoodService(foodRepository);
        restoreFromRepository();
        if (usersById.isEmpty()) {
            UserAccount defaultAccount = UserAccount.createDefault();
            usersById.put(defaultAccount.id(), defaultAccount);
            applyAccountToLiveState(defaultAccount);
        }
        diariesByDate.computeIfAbsent(selectedDate, d -> createEmptyDiary());
    }

    private DailyDietDiary createEmptyDiary() {
        DailyDietDiary diary = new DailyDietDiary();
        if (activePlan != null) {
            diary.setWaterTargetMl(expectedWaterTarget(activePlan.profile()));
        }
        return diary;
    }

    private int expectedWaterTarget(UserProfile profile) {
        return (profile != null) ? (int) Math.round(profile.weightKg() * 35) : 2500;
    }

    private void restoreFromRepository() {
        if (userDataRepository == null) {
            return;
        }
        UserDataState loaded = userDataRepository.loadUserData();
        if (loaded == null || loaded.users().isEmpty()) {
            return;
        }
        usersById.clear();
        for (UserAccount account : loaded.users()) {
            usersById.put(account.id(), account);
        }
        UserAccount active = loaded.activeUser();
        if (active != null) {
            applyAccountToLiveState(active);
        }
    }

    private void applyAccountToLiveState(UserAccount account) {
        this.activeUserId = account.id();
        this.activeUserName = account.displayName();
        this.activeProfile = account.profile();
        this.lastCalculatedPlan = account.lastCalculatedPlan();
        this.activePlan = account.activeDiaryPlan();
        this.rolloverStrategy = account.rolloverStrategy();
        this.diariesByDate.clear();
        for (Map.Entry<LocalDate, DailyDietDiary> entry : account.diaries().entrySet()) {
            this.diariesByDate.put(entry.getKey(), entry.getValue().copy());
        }
        this.diariesByDate.computeIfAbsent(selectedDate, d -> createEmptyDiary());

        this.bankedCaloriesByDate.clear();
        this.lastBankTransferDelta = 0;
        int currentTodayBankable = (this.rolloverStrategy == RolloverStrategy.WEEKLY_BANK)
                ? computeDeficitForDate(this.selectedDate)
                : 0;
        if (currentTodayBankable > 0 && account.cheatMealBankCalories() >= currentTodayBankable) {
            this.bankedCaloriesByDate.put(this.selectedDate, currentTodayBankable);
            this.baseBankCalories = account.cheatMealBankCalories() - currentTodayBankable;
        } else {
            this.baseBankCalories = account.cheatMealBankCalories();
        }
        this.cheatMealBankCalories = Math.max(0, account.cheatMealBankCalories());
    }

    private UserAccount buildActiveAccountSnapshot() {
        int defaultWaterTarget = expectedWaterTarget(activePlan != null ? activePlan.profile() : null);
        Map<LocalDate, DailyDietDiary> nonEmptyDiaries = new TreeMap<>();
        for (Map.Entry<LocalDate, DailyDietDiary> entry : diariesByDate.entrySet()) {
            DailyDietDiary d = entry.getValue();
            if (d == null) {
                continue;
            }
            boolean hasMeals = d.getTotalEntriesCount() > 0;
            boolean hasWater = d.getWaterConsumedMl() > 0;
            boolean hasCustomTarget = d.getWaterTargetMl() != defaultWaterTarget && d.getWaterTargetMl() != 2500;
            if (hasMeals || hasWater || hasCustomTarget) {
                nonEmptyDiaries.put(entry.getKey(), d.copy());
            }
        }
        return new UserAccount(
                activeUserId,
                activeUserName,
                activeProfile,
                lastCalculatedPlan,
                activePlan,
                rolloverStrategy,
                cheatMealBankCalories,
                nonEmptyDiaries
        );
    }

    private void syncActiveUserIntoMap() {
        usersById.put(activeUserId, buildActiveAccountSnapshot());
    }

    private void persistState() {
        UserDataState snapshot = getUserDataState();
        if (userDataRepository == null) {
            return;
        }
        userDataRepository.saveUserData(snapshot);
    }

    /**
     * Restituisce lo snapshot sincronizzato {@link UserDataState} dell'utente attivo e di tutti gli account salvati.
     */
    public UserDataState getUserDataState() {
        syncActiveUserIntoMap();
        return new UserDataState(activeUserId, new ArrayList<>(usersById.values()));
    }

    public void addStateListener(DiaryStateListener listener) {
        if (listener != null && !listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    public void removeStateListener(DiaryStateListener listener) {
        listeners.remove(listener);
    }

    public void notifyStateChanged() {
        recalculateBankForActiveDate(false);
        persistState();
        notifyListenersOnly();
    }

    private DynamicBudgetReport notifyListenersOnly() {
        DynamicBudgetReport report = getDynamicBudgetReport();
        DailyDietDiary diary = getActiveDiary();
        for (DiaryStateListener l : listeners) {
            try {
                l.onDiaryStateChanged(diary, report);
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
        return report;
    }

    // ==========================================
    // Gestione Utenti di Riferimento & Profili
    // ==========================================

    public List<UserAccount> getUsers() {
        syncActiveUserIntoMap();
        return List.copyOf(usersById.values());
    }

    public UserAccount getActiveUser() {
        syncActiveUserIntoMap();
        return usersById.get(activeUserId);
    }

    public String getActiveUserId() {
        return activeUserId;
    }

    public String getActiveUserDisplayName() {
        return activeUserName;
    }

    /**
     * Seleziona l'utente di riferimento per tutte le schede dell'applicazione
     * (Calcolatore, Catalogo Alimenti, Diario Pasti, Piano Settimanale).
     */
    public boolean selectActiveUser(String userId) {
        if (userId == null || userId.isBlank() || !usersById.containsKey(userId)) {
            return false;
        }
        syncActiveUserIntoMap();
        if (userId.equals(this.activeUserId)) {
            return true;
        }
        applyAccountToLiveState(usersById.get(userId));
        notifyStateChanged();
        return true;
    }

    /**
     * Salva i dati compilati (nome, profilo biometrico e piano TDEE calcolato) aggiornando
     * l'utente corrente oppure creando e selezionando un nuovo utente di riferimento.
     */
    public UserAccount saveUserProfile(String displayName, NutritionPlan plan, boolean createNewUser) {
        if (plan == null) {
            return getActiveUser();
        }
        String cleanName = (displayName != null && !displayName.isBlank())
                ? displayName.trim()
                : UserAccount.DEFAULT_USER_NAME;

        syncActiveUserIntoMap();

        if (createNewUser) {
            String newId = UUID.randomUUID().toString();
            UserAccount newAccount = new UserAccount(
                    newId,
                    cleanName,
                    plan.profile(),
                    plan,
                    null,
                    RolloverStrategy.DISTRIBUTE_REMAINING,
                    0,
                    Map.of()
            );
            usersById.put(newId, newAccount);
            applyAccountToLiveState(newAccount);
            notifyStateChanged();
            return newAccount;
        } else {
            this.activeUserName = cleanName;
            this.lastCalculatedPlan = plan;
            this.activeProfile = plan.profile();
            persistState();
            notifyListenersOnly();
            return getActiveUser();
        }
    }

    /**
     * Elimina un utente salvato (mantenendo sempre almeno un utente disponibile).
     */
    public boolean deleteUser(String userId) {
        if (userId == null || usersById.size() <= 1 || !usersById.containsKey(userId)) {
            return false;
        }
        syncActiveUserIntoMap();
        usersById.remove(userId);
        if (userId.equals(this.activeUserId)) {
            UserAccount next = usersById.values().iterator().next();
            applyAccountToLiveState(next);
        }
        notifyStateChanged();
        return true;
    }

    public UserProfile getActiveProfile() {
        return activeProfile;
    }

    public List<UserProfile> getSavedProfiles() {
        syncActiveUserIntoMap();
        List<UserProfile> list = new ArrayList<>();
        for (UserAccount account : usersById.values()) {
            if (account.profile() != null) {
                list.add(account.profile());
            }
        }
        return Collections.unmodifiableList(list);
    }

    public NutritionPlan getLastCalculatedPlan() {
        return lastCalculatedPlan;
    }

    /**
     * Registra in tempo reale l'ultimo piano BMR/TDEE calcolato sull'utente di riferimento attivo.
     */
    public void recordCalculatedPlan(NutritionPlan plan) {
        if (plan == null) {
            return;
        }
        this.lastCalculatedPlan = plan;
        if (plan.profile() != null) {
            this.activeProfile = plan.profile();
        }
        persistState();
    }

    /**
     * Azzera il profilo e il piano calcolato dell'utente corrente mantenendo lo storico del diario.
     */
    public void clearCalculatedPlan() {
        this.lastCalculatedPlan = null;
        this.activeProfile = null;
        persistState();
    }

    // ==========================================
    // Gestione Data e Calendario
    // ==========================================

    public LocalDate getSelectedDate() {
        return selectedDate;
    }

    public void setSelectedDate(LocalDate date) {
        if (date != null && !date.equals(this.selectedDate)) {
            this.selectedDate = date;
            notifyListenersOnly();
        }
    }

    public DailyDietDiary getActiveDiary() {
        return getDiaryForDate(selectedDate);
    }

    public DailyDietDiary getDiaryForDate(LocalDate date) {
        return diariesByDate.computeIfAbsent(date, d -> {
            DailyDietDiary diary = new DailyDietDiary();
            if (activePlan != null) {
                diary.setWaterTargetMl((int) Math.round(activePlan.profile().weightKg() * 35));
            }
            return diary;
        });
    }

    /**
     * Copia tutti i pasti e la quota idrica da una data a un'altra.
     */
    public boolean copyMeals(LocalDate fromDate, LocalDate toDate) {
        if (fromDate == null || toDate == null || fromDate.equals(toDate)) {
            return false;
        }
        DailyDietDiary source = getDiaryForDate(fromDate);
        if (source.getTotalEntriesCount() == 0) {
            return false;
        }
        DailyDietDiary target = getDiaryForDate(toDate);
        target.copyFrom(source);
        notifyStateChanged();
        return true;
    }

    /**
     * Copia i pasti del giorno precedente nella giornata correntemente selezionata.
     */
    public boolean copyYesterdayToToday() {
        return copyMeals(selectedDate.minusDays(1), selectedDate);
    }

    /**
     * Copia solo uno specifico pasto del giorno precedente nella giornata corrente.
     */
    public boolean copyMealFromYesterday(MealType mealType) {
        if (mealType == null) return false;
        DailyDietDiary yesterday = getDiaryForDate(selectedDate.minusDays(1));
        List<MealEntry> sourceEntries = yesterday.getEntriesForMeal(mealType);
        if (sourceEntries.isEmpty()) {
            return false;
        }
        DailyDietDiary today = getActiveDiary();
        for (MealEntry e : sourceEntries) {
            today.addEntry(mealType, new MealEntry(e.foodItem(), e.amount()));
        }
        notifyStateChanged();
        return true;
    }

    /**
     * Calcola il riepilogo sintetico per un singolo giorno.
     */
    public WeeklyDaySummary getDaySummary(LocalDate date) {
        DailyDietDiary d = getDiaryForDate(date);
        NutrientValues consumed = d.getTotalNutrients();
        int baseTarget = activePlan != null ? activePlan.targetCalories() : 0;
        int carryover = getTomorrowCarryoverCalories(date);
        int targetKcal = baseTarget > 0 ? baseTarget + carryover : 0;
        double targetP = activePlan != null ? activePlan.macroBreakdown().proteinGrams() : 0;
        double targetC = activePlan != null ? activePlan.macroBreakdown().carbGrams() : 0;
        double targetF = activePlan != null ? activePlan.macroBreakdown().fatGrams() : 0;

        int consKcal = (int) Math.round(consumed.kcal());
        int balance = targetKcal - consKcal;

        String dayLabel = switch (date.getDayOfWeek()) {
            case MONDAY -> "Lun";
            case TUESDAY -> "Mar";
            case WEDNESDAY -> "Mer";
            case THURSDAY -> "Gio";
            case FRIDAY -> "Ven";
            case SATURDAY -> "Sab";
            case SUNDAY -> "Dom";
        };

        return new WeeklyDaySummary(
                date,
                dayLabel,
                date.equals(LocalDate.now()),
                consKcal,
                targetKcal,
                consumed.protein(),
                targetP,
                consumed.carbs(),
                targetC,
                consumed.fat(),
                targetF,
                balance,
                d.getWaterConsumedMl(),
                d.getWaterTargetMl(),
                d.getTotalEntriesCount()
        );
    }

    /**
     * Calcola i riepiloghi per l'intera settimana a partire dal lunedì.
     */
    public List<WeeklyDaySummary> getWeeklySummaries(LocalDate startOfWeek) {
        List<WeeklyDaySummary> list = new ArrayList<>(7);
        for (int i = 0; i < 7; i++) {
            list.add(getDaySummary(startOfWeek.plusDays(i)));
        }
        return list;
    }

    // ==========================================
    // Tracker Idratazione (Water Tracker)
    // ==========================================

    public void addWater(int ml) {
        getActiveDiary().addWater(ml);
        notifyStateChanged();
    }

    public void setWaterConsumed(int ml) {
        getActiveDiary().setWaterConsumed(ml);
        notifyStateChanged();
    }

    public int getWaterConsumed() {
        return getActiveDiary().getWaterConsumedMl();
    }

    public int getWaterTarget() {
        return getActiveDiary().getWaterTargetMl();
    }

    // ==========================================
    // Gestione Piano Nutrizionale & Rollover
    // ==========================================

    public NutritionPlan getActivePlan() {
        return activePlan;
    }

    public void setActivePlan(NutritionPlan plan) {
        this.activePlan = plan;
        if (plan != null) {
            recordCalculatedPlan(plan);
            int waterRec = expectedWaterTarget(plan.profile());
            for (DailyDietDiary d : diariesByDate.values()) {
                d.setWaterTargetMl(waterRec);
            }
        }
        notifyStateChanged();
    }

    public RolloverStrategy getRolloverStrategy() {
        return rolloverStrategy;
    }

    public DailyRolloverOption getDailyRolloverOption() {
        return DailyRolloverOption.fromStrategy(rolloverStrategy);
    }

    public void setDailyRolloverOption(DailyRolloverOption option) {
        if (option != null) {
            setRolloverStrategy(option.getStrategy());
        }
    }

    public void setRolloverStrategy(RolloverStrategy strategy) {
        if (strategy != null && strategy != this.rolloverStrategy) {
            this.rolloverStrategy = strategy;
            recalculateBankForActiveDate(strategy == RolloverStrategy.WEEKLY_BANK);
            persistState();
            notifyListenersOnly();
        }
    }

    public int getCheatMealBankCalories() {
        return cheatMealBankCalories;
    }

    /**
     * Calorie accantonate nel salvadanaio provenienti dal deficit della data indicata.
     */
    public int getBankedCaloriesForDate(LocalDate date) {
        if (date == null) {
            return 0;
        }
        return bankedCaloriesByDate.getOrDefault(date, 0);
    }

    /**
     * Variazione positiva appena trasferita al Salvadanaio Weekend nell'ultimo cambio strategia.
     */
    public int getLastBankTransferDelta() {
        return lastBankTransferDelta;
    }

    /**
     * Calorie riportate su {@code date} dal giorno precedente quando è attiva l'opzione 'Spalma su Domani'.
     */
    public int getTomorrowCarryoverCalories(LocalDate date) {
        if (date == null || rolloverStrategy != RolloverStrategy.DISTRIBUTE_REMAINING || activePlan == null) {
            return 0;
        }
        return computeDeficitForDate(date.minusDays(1));
    }

    /**
     * Restituisce il deficit calorico residuo della giornata selezionata (se > 0 e con pasti registrati).
     */
    public int getActiveDayCalorieDeficit() {
        return computeDeficitForDate(selectedDate);
    }

    public void resetCheatMealBank() {
        this.baseBankCalories = 0;
        this.bankedCaloriesByDate.clear();
        this.cheatMealBankCalories = 0;
        this.lastBankTransferDelta = 0;
        notifyStateChanged();
    }

    private int computeDeficitForDate(LocalDate date) {
        if (date == null || activePlan == null || activePlan.targetCalories() <= 0) {
            return 0;
        }
        DailyDietDiary diary = diariesByDate.get(date);
        if (diary == null || diary.getTotalEntriesCount() == 0) {
            return 0;
        }
        int consumedKcal = (int) Math.round(diary.getTotalNutrients().kcal());
        if (consumedKcal <= 0) {
            return 0;
        }
        return Math.max(0, activePlan.targetCalories() - consumedKcal);
    }

    private void recalculateBankForActiveDate(boolean recordTransferDelta) {
        int previousTotal = this.cheatMealBankCalories;
        if (rolloverStrategy == RolloverStrategy.WEEKLY_BANK) {
            int deficit = computeDeficitForDate(selectedDate);
            if (deficit > 0) {
                bankedCaloriesByDate.put(selectedDate, deficit);
            } else {
                bankedCaloriesByDate.remove(selectedDate);
            }
        } else {
            bankedCaloriesByDate.remove(selectedDate);
        }

        int bankedSum = 0;
        for (int val : bankedCaloriesByDate.values()) {
            bankedSum += val;
        }
        this.cheatMealBankCalories = Math.max(0, baseBankCalories + bankedSum);
        this.lastBankTransferDelta = (recordTransferDelta && this.cheatMealBankCalories > previousTotal)
                ? (this.cheatMealBankCalories - previousTotal)
                : 0;
    }

    public void addFoodToMeal(MealType mealType, FoodItem food, double grams) {
        if (mealType == null || food == null || grams <= 0) {
            return;
        }
        getActiveDiary().addEntry(mealType, new MealEntry(food, grams));
        notifyStateChanged();
    }

    public boolean removeEntry(MealType mealType, String entryId) {
        boolean removed = getActiveDiary().removeEntry(mealType, entryId);
        if (removed) {
            notifyStateChanged();
        }
        return removed;
    }

    public boolean updateEntryAmount(MealType mealType, String entryId, double newAmount) {
        boolean updated = getActiveDiary().updateEntryAmount(mealType, entryId, newAmount);
        if (updated) {
            notifyStateChanged();
        }
        return updated;
    }

    public boolean moveEntry(MealType fromMeal, MealType toMeal, String entryId) {
        boolean moved = getActiveDiary().moveEntry(fromMeal, toMeal, entryId);
        if (moved) {
            recalculateBankForActiveDate(false);
            DynamicBudgetReport report = getDynamicBudgetReport();
            DailyDietDiary diary = getActiveDiary();
            persistState();
            for (DiaryStateListener l : listeners) {
                try {
                    l.onMealEntryMoved(fromMeal, toMeal, diary, report);
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }
        }
        return moved;
    }

    public void applySuggestion(MealType mealType, MealSuggestion suggestion) {
        if (mealType == null || suggestion == null) {
            return;
        }
        for (MealSuggestion.SuggestedPortion p : suggestion.portions()) {
            getActiveDiary().addEntry(mealType, new MealEntry(p.food(), p.grams()));
        }
        notifyStateChanged();
    }

    public void clearMeal(MealType mealType) {
        getActiveDiary().clearMeal(mealType);
        notifyStateChanged();
    }

    public void clearAllMeals() {
        getActiveDiary().clearAll();
        notifyStateChanged();
    }

    /**
     * Svuota tutti i pasti registrati per una specifica giornata persistendo immediatamente lo stato.
     */
    public void clearDay(LocalDate date) {
        if (date == null) {
            return;
        }
        getDiaryForDate(date).clearAll();
        notifyStateChanged();
    }

    public DynamicBudgetReport getDynamicBudgetReport() {
        NutritionPlan effectivePlan = activePlan;
        if (activePlan != null && rolloverStrategy == RolloverStrategy.DISTRIBUTE_REMAINING) {
            int carryover = getTomorrowCarryoverCalories(selectedDate);
            if (carryover > 0) {
                effectivePlan = new NutritionPlan(
                        activePlan.profile(),
                        activePlan.formulaName(),
                        activePlan.bmr(),
                        activePlan.tdee(),
                        activePlan.targetCalories() + carryover,
                        activePlan.macroBreakdown()
                );
            }
        }
        DynamicBudgetReport rep = rolloverEngine.calculateDynamicBudget(
                effectivePlan, getActiveDiary(), rolloverStrategy, cheatMealBankCalories
        );
        return new DynamicBudgetReport(
                rep.dailyTargetCalories(),
                rep.totalConsumedCalories(),
                rep.totalRemainingCalories(),
                rep.totalTargetProtein(),
                rep.totalConsumedProtein(),
                rep.totalTargetCarbs(),
                rep.totalConsumedCarbs(),
                rep.totalTargetFat(),
                rep.totalConsumedFat(),
                rep.activeStrategy(),
                this.cheatMealBankCalories,
                rep.mealQuotas()
        );
    }

    public List<MealSuggestion> getSmartSuggestionsForMeal(MealType mealType) {
        DynamicBudgetReport rep = getDynamicBudgetReport();
        MealQuota q = rep.getQuota(mealType);

        int remKcal = q != null ? q.remainingCalories() : rep.totalRemainingCalories();
        double remProt = q != null ? q.remainingProtein() : rep.totalTargetProtein() - rep.totalConsumedProtein();
        double remCarb = rep.totalTargetCarbs() - rep.totalConsumedCarbs();
        double remFat = rep.totalTargetFat() - rep.totalConsumedFat();

        return smartMacroFiller.generateSuggestions(remKcal, remProt, remCarb, remFat, mealType);
    }

    /**
     * Interroga {@link UserDataState} per estrarre fino a 3 alimenti più inseriti storicamente nello specifico pasto.
     */
    public List<FrequentFoodService.QuickFoodOption> getQuickOptionsForMeal(MealType mealType) {
        return frequentFoodService.getQuickOptionsForMeal(mealType, getUserDataState());
    }

    public DiaryTrackingReport generateReport() {
        NutrientValues consumed = getActiveDiary().getTotalNutrients();
        int targetKcal = activePlan != null ? activePlan.targetCalories() : 0;
        double targetP = activePlan != null ? activePlan.macroBreakdown().proteinGrams() : 0;
        double targetC = activePlan != null ? activePlan.macroBreakdown().carbGrams() : 0;
        double targetF = activePlan != null ? activePlan.macroBreakdown().fatGrams() : 0;

        int remKcal = targetKcal - (int) Math.round(consumed.kcal());
        double remP = Math.round((targetP - consumed.protein()) * 10.0) / 10.0;
        double remC = Math.round((targetC - consumed.carbs()) * 10.0) / 10.0;
        double remF = Math.round((targetF - consumed.fat()) * 10.0) / 10.0;

        int kcalPct = (targetKcal > 0) ? (int) Math.round((consumed.kcal() / targetKcal) * 100.0) : 0;
        int pPct = (targetP > 0) ? (int) Math.round((consumed.protein() / targetP) * 100.0) : 0;
        int cPct = (targetC > 0) ? (int) Math.round((consumed.carbs() / targetC) * 100.0) : 0;
        int fPct = (targetF > 0) ? (int) Math.round((consumed.fat() / targetF) * 100.0) : 0;

        return new DiaryTrackingReport(
                targetKcal, targetP, targetC, targetF,
                consumed, remKcal, remP, remC, remF,
                kcalPct, pPct, cPct, fPct
        );
    }

    public String exportDailySummary() {
        StringBuilder sb = new StringBuilder();
        sb.append("====================================================\n");
        sb.append(String.format("   GYM AC — DIARIO ALIMENTARE (%s)\n", selectedDate.toString()));
        sb.append("====================================================\n\n");

        DynamicBudgetReport rep = getDynamicBudgetReport();
        DailyDietDiary currentDiary = getActiveDiary();

        if (activePlan != null) {
            sb.append(String.format("TARGET OBIETTIVO (%s):\n", activePlan.profile().fitnessGoal().getLabel()));
            sb.append(String.format("   • Calorie Target: %d kcal (BMR: %.0f, TDEE: %.0f)\n",
                    activePlan.targetCalories(), activePlan.bmr(), activePlan.tdee()));
            sb.append(String.format("   • Macro Target: Proteine %.1fg | Carboidrati %.1fg | Grassi %.1fg\n",
                    activePlan.macroBreakdown().proteinGrams(),
                    activePlan.macroBreakdown().carbGrams(),
                    activePlan.macroBreakdown().fatGrams()));
            sb.append(String.format("   • Strategia Rollover: %s\n", rolloverStrategy.getLabel()));
            if (cheatMealBankCalories > 0) {
                sb.append(String.format("   • Salvadanaio Cheat Meal: %d kcal accumulate\n", cheatMealBankCalories));
            }
            sb.append(String.format("   • Idratazione: %d / %d ml (%d%%)\n",
                    currentDiary.getWaterConsumedMl(), currentDiary.getWaterTargetMl(), currentDiary.getWaterPercentage()));
            sb.append("\n");
        }

        sb.append("COMPOSIZIONE DEI PASTI:\n");
        for (MealType type : MealType.values()) {
            List<MealEntry> entries = currentDiary.getEntriesForMeal(type);
            NutrientValues mealNutrients = currentDiary.getNutrientsForMeal(type);
            MealQuota q = rep.getQuota(type);

            String quotaStr = (q != null && q.dynamicCalories() > 0)
                    ? String.format(" [Target dinamico: %d kcal - %s]", q.dynamicCalories(), q.calorieDelta() >= 0 ? "+" + q.calorieDelta() + " rimaste" : q.calorieDelta() + " surplus")
                    : "";

            sb.append(String.format("\n[%s] - Totale: %.0f kcal (P: %.1fg, C: %.1fg, G: %.1fg)%s\n",
                    type.getLabel().toUpperCase(),
                    mealNutrients.kcal(),
                    mealNutrients.protein(),
                    mealNutrients.carbs(),
                    mealNutrients.fat(),
                    quotaStr));

            if (entries.isEmpty()) {
                sb.append("   (Nessun alimento registrato)\n");
            } else {
                for (MealEntry e : entries) {
                    NutrientValues n = e.nutrients();
                    sb.append(String.format("   • %s - %s  -->  %.0f kcal [P: %.1fg, C: %.1fg, G: %.1fg, Fib: %.1fg]\n",
                            e.foodItem().name(),
                            e.formattedPortion(),
                            n.kcal(),
                            n.protein(),
                            n.carbs(),
                            n.fat(),
                            n.fiber()));
                }
            }
        }

        NutrientValues total = currentDiary.getTotalNutrients();
        sb.append("\n====================================================\n");
        sb.append("TOTALE GIORNALIERO CONSUMATO:\n");
        sb.append(String.format("   • Calorie Totali: %.0f kcal (Target: %d kcal, %d%%)\n", total.kcal(), rep.dailyTargetCalories(), rep.caloriesPercentage()));
        sb.append(String.format("   • Proteine: %.1f g (Target: %.0f g, %d%%)\n", total.protein(), rep.totalTargetProtein(), rep.proteinPercentage()));
        sb.append(String.format("   • Carboidrati: %.1f g (Target: %.0f g, %d%%)\n", total.carbs(), rep.totalTargetCarbs(), rep.carbsPercentage()));
        sb.append(String.format("   • Grassi: %.1f g (Target: %.0f g, %d%%)\n", total.fat(), rep.totalTargetFat(), rep.fatPercentage()));
        sb.append(String.format("   • Fibre: %.1f g\n", total.fiber()));
        sb.append(String.format("   • Idratazione: %d ml su %d ml (%d%%)\n", currentDiary.getWaterConsumedMl(), currentDiary.getWaterTargetMl(), currentDiary.getWaterPercentage()));

        sb.append("====================================================\n");
        return sb.toString();
    }

    public FoodRepository getFoodRepository() {
        return foodRepository;
    }
}

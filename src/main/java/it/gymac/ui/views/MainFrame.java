package it.gymac.ui.views;

import it.gymac.domain.DailyDietDiary;
import it.gymac.domain.DailyRolloverOption;
import it.gymac.domain.DynamicBudgetReport;
import it.gymac.domain.FoodCategory;
import it.gymac.domain.FoodItem;
import it.gymac.domain.MealType;
import it.gymac.domain.NutritionPlan;
import it.gymac.domain.UserAccount;
import it.gymac.repository.JsonFoodRepository;
import it.gymac.service.DiaryService;
import it.gymac.service.NutritionService;
import it.gymac.ui.ViewNavigator;
import it.gymac.ui.components.NavigationSidebar;
import it.gymac.ui.components.TopContextBar;
import it.gymac.ui.tabs.CalculatorTabPanel;
import it.gymac.ui.tabs.DiaryTabPanel;
import it.gymac.ui.tabs.FoodCatalogTabPanel;
import it.gymac.ui.tabs.WeeklyPlanTabPanel;
import it.gymac.ui.theme.IconHelper;
import it.gymac.ui.theme.UiTheme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;

/**
 * Finestra principale dell'applicazione desktop Gym AC ({@code it.gymac.ui.views.MainFrame}).
 * <p>
 * Coordina la navigazione tra viste, lo stato multi-utente dell'utente di riferimento
 * selezionato e la persistenza immediata tramite {@link JsonFoodRepository} e {@link DiaryService}.
 */
public class MainFrame extends JFrame implements ViewNavigator {

    public static final String VIEW_CALCULATOR = "VIEW_0";
    public static final String VIEW_CATALOG = "VIEW_1";
    public static final String VIEW_DIARY = "VIEW_2";
    public static final String VIEW_WEEKLY = "VIEW_3";

    // Servizi applicativi iniettati nei pannelli (Separation of Concerns)
    private final NutritionService nutritionService = new NutritionService();
    private final JsonFoodRepository foodRepository;
    private final DiaryService diaryService;

    // Componenti di navigazione e contesto
    private final NavigationSidebar sidebar;
    private final TopContextBar topContextBar;
    private boolean sidebarCollapsed = false;

    // Container centrale basato su CardLayout per commutazione istantanea
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel viewsContainer = new JPanel(cardLayout);

    // Pannelli delle viste applicative
    private final CalculatorTabPanel calculatorTab;
    private final FoodCatalogTabPanel foodCatalogTab;
    private final DiaryTabPanel diaryTab;
    private final WeeklyPlanTabPanel weeklyPlanTab;

    /**
     * Costruisce e inizializza la finestra principale {@link MainFrame} con persistenza
     * locale predefinita ({@code data/foods.json} e {@code user_data.json}).
     *
     * @param title titolo della finestra desktop
     */
    public MainFrame(String title) {
        this(title, new JsonFoodRepository());
    }

    /**
     * Costruisce {@link MainFrame} utilizzando un repository esplicito
     * (utile per test isolati o percorsi personalizzati).
     *
     * @param title      titolo della finestra desktop
     * @param repository repository unificato alimenti + stato utenti
     */
    public MainFrame(String title, JsonFoodRepository repository) {
        super(title);
        this.foodRepository = (repository != null) ? repository : new JsonFoodRepository();
        this.diaryService = new DiaryService(this.foodRepository, this.foodRepository);

        setDefaultCloseOperation(EXIT_ON_CLOSE);

        Image appIcon = IconHelper.loadAppIcon();
        if (appIcon != null) {
            setIconImage(appIcon);
        }

        // Dimensioni minime e preferite su griglia da 4px
        setMinimumSize(new Dimension(1024, 680));
        setPreferredSize(new Dimension(1240, 800));
        getContentPane().setBackground(UiTheme.BG_APP);

        // Inizializza i pannelli collegandoli esclusivamente allo strato Service/Repository
        this.diaryTab = new DiaryTabPanel(diaryService);
        this.calculatorTab = new CalculatorTabPanel(nutritionService, this);
        this.foodCatalogTab = new FoodCatalogTabPanel(foodRepository, diaryTab::populateFoodCombo);
        this.weeklyPlanTab = new WeeklyPlanTabPanel(diaryService, this);

        this.diaryTab.setNavigator(this);
        this.calculatorTab.setNavigator(this);
        this.foodCatalogTab.setNavigator(this);
        this.weeklyPlanTab.setNavigator(this);

        // Sidebar e barra contestuale superiore
        this.sidebar = new NavigationSidebar(this::navigateToTab);
        this.topContextBar = new TopContextBar();
        this.topContextBar.setOnMenuToggle(this::toggleSidebar);
        this.topContextBar.setOnTargetClicked(this::navigateToTab);
        this.topContextBar.setOnUserSelected(this::onReferenceUserSelected);
        this.topContextBar.setOnRolloverSelected(this::onRolloverOptionSelected);

        // Mantiene TopContextBar sincronizzata con qualsiasi cambio stato (incluso dal Cockpit)
        this.diaryService.addStateListener(new DiaryService.DiaryStateListener() {
            @Override
            public void onDiaryStateChanged(DailyDietDiary diary, DynamicBudgetReport report) {
                syncTopContextRollover();
            }

            @Override
            public void onMealEntryMoved(MealType fromMeal, MealType toMeal,
                                         DailyDietDiary diary, DynamicBudgetReport report) {
                syncTopContextRollover();
            }
        });

        initLayout();
        restorePersistedState();
        pack();
        setLocationRelativeTo(null);
    }

    /**
     * Ripristina all'avvio gli utenti salvati, l'utente di riferimento attivo,
     * il piano/TDEE calcolato, il target del diario e la cronologia pasti da {@code user_data.json}.
     */
    private void restorePersistedState() {
        refreshUserContextAcrossViews();

        NutritionPlan savedPlan = diaryService.getLastCalculatedPlan();
        if (savedPlan != null) {
            calculatorTab.restorePlan(savedPlan);
        } else if (diaryService.getActiveProfile() != null) {
            calculatorTab.restoreProfile(diaryService.getActiveProfile());
        }

        diaryTab.refreshTracker();
        weeklyPlanTab.refreshView();
    }

    private void refreshUserContextAcrossViews() {
        List<UserAccount> users = diaryService.getUsers();
        UserAccount activeUser = diaryService.getActiveUser();
        String activeId = diaryService.getActiveUserId();
        String activeName = diaryService.getActiveUserDisplayName();
        NutritionPlan activeDiaryPlan = diaryService.getActivePlan();

        calculatorTab.syncReferenceUsers(users, activeUser);
        topContextBar.updateUsers(users, activeId);
        topContextBar.updateRolloverStrategy(diaryService.getRolloverStrategy());
        topContextBar.updateTarget(activeDiaryPlan);
        sidebar.updateTargetWidget(activeDiaryPlan, activeName);
    }

    private void syncTopContextRollover() {
        if (SwingUtilities.isEventDispatchThread()) {
            topContextBar.updateRolloverStrategy(diaryService.getRolloverStrategy());
        } else {
            SwingUtilities.invokeLater(() -> topContextBar.updateRolloverStrategy(diaryService.getRolloverStrategy()));
        }
    }

    private void onRolloverOptionSelected(DailyRolloverOption option) {
        if (option == null) {
            return;
        }
        diaryService.setDailyRolloverOption(option);
        if (option == DailyRolloverOption.INVIA_AL_SALVADANAIO && diaryService.getLastBankTransferDelta() > 0) {
            showNotification(String.format("+%d kcal trasferite al Salvadanaio Weekend!",
                    diaryService.getLastBankTransferDelta()));
        } else {
            showNotification("Rollover giornaliero: " + option.getLabel());
        }
    }

    private void initLayout() {
        Container contentPane = getContentPane();
        contentPane.setLayout(new BorderLayout());

        // 1. Sidebar di navigazione fissa a sinistra
        contentPane.add(sidebar, BorderLayout.WEST);

        // 2. Area contenuti destra (TopContextBar + Workspace centrale con padding 24px)
        JPanel mainArea = new JPanel(new BorderLayout());
        mainArea.setBackground(UiTheme.BG_APP);

        mainArea.add(topContextBar, BorderLayout.NORTH);

        JPanel workspaceWrapper = new JPanel(new BorderLayout());
        workspaceWrapper.setBackground(UiTheme.BG_APP);
        workspaceWrapper.setBorder(new EmptyBorder(
                UiTheme.SPACE_12, UiTheme.SPACE_12, UiTheme.SPACE_12, UiTheme.SPACE_12
        ));

        viewsContainer.setBackground(UiTheme.BG_APP);
        registerView(VIEW_CALCULATOR, wrapInScrollPane(calculatorTab));
        registerView(VIEW_CATALOG, wrapInScrollPane(foodCatalogTab));
        registerView(VIEW_DIARY, diaryTab);
        registerView(VIEW_WEEKLY, weeklyPlanTab);

        workspaceWrapper.add(viewsContainer, BorderLayout.CENTER);
        mainArea.add(workspaceWrapper, BorderLayout.CENTER);

        contentPane.add(mainArea, BorderLayout.CENTER);

        navigateToTab(0);
    }

    public final void registerView(String viewKey, JComponent view) {
        viewsContainer.add(view, viewKey);
    }

    public void showView(String viewKey) {
        cardLayout.show(viewsContainer, viewKey);
    }

    private JComponent wrapInScrollPane(JComponent component) {
        JScrollPane sp = new JScrollPane(component);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.getVerticalScrollBar().setUnitIncrement(UiTheme.SPACE_16);
        sp.getHorizontalScrollBar().setUnitIncrement(UiTheme.SPACE_16);
        sp.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        sp.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        sp.setBackground(UiTheme.BG_APP);
        sp.getViewport().setBackground(UiTheme.BG_APP);
        return sp;
    }

    // =========================================================================
    // Implementazione ViewNavigator
    // =========================================================================

    @Override
    public void navigateToTab(int tabIndex) {
        if (tabIndex < 0 || tabIndex > 3) {
            return;
        }
        showView("VIEW_" + tabIndex);
        sidebar.setActiveIndex(tabIndex);
        topContextBar.updateView(tabIndex);

        if (tabIndex == 3) {
            weeklyPlanTab.refreshView();
        } else if (tabIndex == 2) {
            diaryTab.refreshTracker();
        }
    }

    @Override
    public void applyTargetPlanAndNavigateToDiary(NutritionPlan plan) {
        diaryService.setActivePlan(plan);
        refreshUserContextAcrossViews();
        diaryTab.refreshTracker();
        navigateToTab(2);

        String msg = String.format("Target per %s: %d kcal (P: %.0fg, C: %.0fg, G: %.0fg)",
                diaryService.getActiveUserDisplayName(),
                plan.targetCalories(),
                plan.macroBreakdown().proteinGrams(),
                plan.macroBreakdown().carbGrams(),
                plan.macroBreakdown().fatGrams());

        diaryTab.showToast(msg);
        showNotification(msg);
    }

    @Override
    public void addFoodToDiary(MealType mealType, FoodItem food, double grams, boolean switchToDiary) {
        diaryService.addFoodToMeal(mealType, food, grams);
        diaryTab.refreshTable();
        diaryTab.refreshTracker();

        String feedback = String.format("Aggiunti %.0fg di %s a %s (%s)",
                grams, food.name(), mealType.getLabel(), diaryService.getActiveUserDisplayName());

        if (switchToDiary) {
            navigateToTab(2);
            diaryTab.showToast(feedback);
        } else {
            foodCatalogTab.showToast(feedback);
            showNotification(feedback);
        }
    }

    @Override
    public void navigateToCatalogForMeal(MealType mealType) {
        foodCatalogTab.setActiveMeal(mealType);
        navigateToTab(1);
    }

    @Override
    public void preselectFoodInDiary(FoodItem food) {
        navigateToTab(2);
        diaryTab.preselectFood(food);
    }

    @Override
    public void navigateToCatalogWithSearch(String query, FoodCategory category) {
        navigateToTab(1);
        foodCatalogTab.setSearchQuery(query, category);
    }

    @Override
    public void showNotification(String message) {
        topContextBar.showNotification(message);
    }

    @Override
    public void onPlanCalculated(NutritionPlan plan) {
        diaryService.recordCalculatedPlan(plan);
        refreshUserContextAcrossViews();
    }

    @Override
    public void onUserProfileSaved(String displayName, NutritionPlan plan, boolean createNewUser) {
        UserAccount saved = diaryService.saveUserProfile(displayName, plan, createNewUser);
        refreshUserContextAcrossViews();
        diaryTab.refreshTracker();
        weeklyPlanTab.refreshView();
        showNotification("Profilo '" + saved.displayName() + "' salvato e selezionato!");
    }

    @Override
    public void onReferenceUserSelected(String userId) {
        if (diaryService.selectActiveUser(userId)) {
            refreshUserContextAcrossViews();
            diaryTab.refreshTracker();
            weeklyPlanTab.refreshView();
            showNotification("Utente di riferimento: " + diaryService.getActiveUserDisplayName());
        }
    }

    @Override
    public void onDeleteReferenceUser(String userId) {
        if (diaryService.deleteUser(userId)) {
            refreshUserContextAcrossViews();
            diaryTab.refreshTracker();
            weeklyPlanTab.refreshView();
            showNotification("Utente attivo: " + diaryService.getActiveUserDisplayName());
        }
    }

    @Override
    public void onCalculatorReset() {
        diaryService.clearCalculatedPlan();
        refreshUserContextAcrossViews();
    }

    public DiaryService getDiaryService() {
        return diaryService;
    }

    public CalculatorTabPanel getCalculatorTab() {
        return calculatorTab;
    }

    public TopContextBar getTopContextBar() {
        return topContextBar;
    }

    public DiaryTabPanel getDiaryTab() {
        return diaryTab;
    }

    public void toggleSidebar() {
        setSidebarCollapsed(!sidebarCollapsed);
    }

    /**
     * Comprime o espande la barra di navigazione laterale per massimizzare lo spazio di lavoro.
     */
    public void setSidebarCollapsed(boolean collapsed) {
        this.sidebarCollapsed = collapsed;
        sidebar.setVisible(!collapsed);
        topContextBar.updateSidebarState(collapsed);
        getContentPane().revalidate();
        getContentPane().repaint();
    }

    public boolean isSidebarCollapsed() {
        return sidebarCollapsed;
    }

    public NavigationSidebar getSidebar() {
        return sidebar;
    }

    public WeeklyPlanTabPanel getWeeklyPlanTab() {
        return weeklyPlanTab;
    }
}

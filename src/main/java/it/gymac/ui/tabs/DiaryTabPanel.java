package it.gymac.ui.tabs;

import it.gymac.domain.*;
import it.gymac.service.DiaryService;
import it.gymac.ui.ViewNavigator;
import it.gymac.ui.components.MacroDonutChartPanel;
import it.gymac.ui.theme.IconHelper;
import it.gymac.ui.theme.UiTheme;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Scheda 3: Diario Pasti a Piena Larghezza con Cockpit Nutrizionale
 * Orizzontale Compatto.
 *
 * Tutte le icone sono renderizzate vettorialmente tramite IconHelper (Java2D native),
 * garantendo piena compatibilità e zero problemi di caratteri mancanti (tofu boxes) su Windows.
 */
public class DiaryTabPanel extends JPanel implements DiaryService.DiaryStateListener {

    private final DiaryService diaryService;
    private ViewNavigator navigator;

    // Barra Navigazione Data e Duplicazione
    private final JPanel dateBar = new JPanel(new BorderLayout(UiTheme.SPACE_8, 0));
    private final JButton btnPrevDay = UiTheme.createPillButton("Ieri");
    private final JLabel lblCurrentDate = new JLabel("Oggi", JLabel.CENTER);
    private final JButton btnNextDay = UiTheme.createPillButton("Domani");
    private final JButton btnToday = UiTheme.createPillButton("Oggi");
    private final JButton btnCopyYesterday = UiTheme.createSecondaryButton("Copia da Ieri");

    // Azioni e Navigazione Rapida Alimenti (Singola Primary CTA nella vista Diario)
    private final JButton btnOpenCatalog = UiTheme.createPrimaryButton("Cerca & Aggiungi Alimenti");
    private final JPanel feedbackRow = new JPanel(new FlowLayout(FlowLayout.LEFT, UiTheme.SPACE_8, 0));
    private final JLabel lblFeedback = new JLabel("", JLabel.LEFT);

    // Filtro Pasti Orizzontale a Pillola + Switch Vista Compatta
    private MealType activeFilterMeal = null; // null = tutti i pasti
    private JButton btnFilterAll;
    private final Map<MealType, JButton> filterButtons = new EnumMap<>(MealType.class);
    private final JButton btnToggleView = UiTheme.createPillButton("Vista Compatta");
    private boolean isCompactView = false;

    // Centro: CardLayout tra Vista Dettagliata (Meal Cards) e Vista Compatta (Tabella Sinottica)
    private final CardLayout centerCardLayout = new CardLayout();
    private final JPanel centerContainer = new JPanel(centerCardLayout);

    // Mappa delle Meal Cards modulari & Container
    private final Map<MealType, MealCardPanel> mealCardPanels = new EnumMap<>(MealType.class);
    private final JPanel cardsContainer = new JPanel();

    // Vista Compatta
    private final DefaultTableModel compactTableModel;
    private final JTable compactTable;

    // =========================================================================
    // Componenti del Cockpit Nutrizionale Orizzontale Compatto
    // =========================================================================
    private JPanel cockpitPanel;
    private final JLabel lblTargetTitle = new JLabel("Nessun target impostato", JLabel.LEFT);
    private final JButton btnTargetRedirect = UiTheme.createPillButton("Imposta Target");
    private final JLabel lblCalorieHero = new JLabel("0 kcal rimaste", JLabel.LEFT);
    private final JLabel lblCalorieStats = new JLabel("0 / 0 kcal", JLabel.LEFT);
    private final JLabel lblCalorieDelta = new JLabel("-", JLabel.RIGHT);
    private final JProgressBar barCalories = createProgressBar(UiTheme.MACRO_KCAL);

    private final JLabel lblProteinStats = new JLabel("0.0 / 0.0 g", JLabel.RIGHT);
    private final JLabel lblProteinDelta = new JLabel("-", JLabel.RIGHT);
    private final JProgressBar barProtein = createProgressBar(UiTheme.MACRO_PROTEIN);

    private final JLabel lblCarbStats = new JLabel("0.0 / 0.0 g", JLabel.RIGHT);
    private final JLabel lblCarbDelta = new JLabel("-", JLabel.RIGHT);
    private final JProgressBar barCarbs = createProgressBar(UiTheme.MACRO_CARBS);

    private final JLabel lblFatStats = new JLabel("0.0 / 0.0 g", JLabel.RIGHT);
    private final JLabel lblFatDelta = new JLabel("-", JLabel.RIGHT);
    private final JProgressBar barFat = createProgressBar(UiTheme.MACRO_FAT);

    private final MacroDonutChartPanel macroDonutChart = new MacroDonutChartPanel();

    // Idratazione
    private final JLabel lblWaterStats = new JLabel("0 / 2500 ml", JLabel.RIGHT);
    private final JProgressBar barWater = createProgressBar(new Color(2, 132, 199));
    private final JButton btnAddWater250 = UiTheme.createPillButton("+250");
    private final JButton btnAddWater500 = UiTheme.createPillButton("+500");
    private final JButton btnSubWater250 = UiTheme.createPillButton("-250");

    // Salvadanaio & Strategia Rollover Giornaliera (nel Cockpit Giornata)
    private final JPanel budgetBox = new JPanel();
    private final JComboBox<DailyRolloverOption> cmbRolloverStrategy = new JComboBox<>(DailyRolloverOption.values());
    private boolean syncingRolloverCombo = false;
    private final JLabel lblCheatMealBank = new JLabel("Salvadanaio: 0 kcal");
    private final JPanel transferFeedbackPanel = new JPanel(new BorderLayout(0, 2));
    private final JLabel lblTransferFeedback = new JLabel("");
    private final JProgressBar barTransferAnim = new JProgressBar(0, 100);
    private final JButton btnBudgetModal = UiTheme.createPillButton("");
    private final JLabel lblTargetStatus = new JLabel("Target Giornaliero: Non impostato", JLabel.LEFT);

    private Timer bankTransferAnimTimer;
    private RolloverStrategy lastObservedStrategy = null;
    private int lastObservedBankCalories = -1;

    // Azioni giornaliere compatte nell'header del Cockpit
    private final JButton btnClearAll = UiTheme.createPillButton("Svuota");
    private final JButton btnExportSummary = UiTheme.createPillButton("Esporta");

    private Timer feedbackTimer;
    private static final DateTimeFormatter FORMATTER_DATE = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.ITALIAN);

    public DiaryTabPanel(DiaryService diaryService) {
        this.diaryService = diaryService;

        setBackground(UiTheme.BG_APP);
        setLayout(new BorderLayout(0, UiTheme.SPACE_4));
        setBorder(new EmptyBorder(0, 0, 0, 0));

        // Assegna icone vettoriali nitide (dimensioni multiple di 4px)
        btnPrevDay.setIcon(IconHelper.getVectorIcon("arrow_left", UiTheme.SPACE_12, UiTheme.TEXT_MAIN));
        btnNextDay.setIcon(IconHelper.getVectorIcon("arrow_right", UiTheme.SPACE_12, UiTheme.TEXT_MAIN));
        btnNextDay.setHorizontalTextPosition(SwingConstants.LEFT);
        btnToday.setIcon(IconHelper.getVectorIcon("calendar", UiTheme.SPACE_12, UiTheme.TEXT_MAIN));
        btnCopyYesterday.setIcon(IconHelper.getVectorIcon("copy", UiTheme.SPACE_12, UiTheme.TEXT_MAIN));
        btnOpenCatalog.setIcon(IconHelper.getVectorIcon("search", UiTheme.SPACE_12, Color.WHITE));
        btnToggleView.setIcon(IconHelper.getVectorIcon("diary", UiTheme.SPACE_12, UiTheme.TEXT_MAIN));

        styleCompactWaterButton(btnAddWater250, new Color(2, 132, 199), "Aggiungi 250 ml di acqua");
        styleCompactWaterButton(btnAddWater500, new Color(2, 132, 199), "Aggiungi 500 ml di acqua");
        styleCompactWaterButton(btnSubWater250, UiTheme.TEXT_MUTED, "Sottrai 250 ml di acqua");

        btnTargetRedirect.setIcon(IconHelper.getVectorIcon("target", UiTheme.SPACE_12, UiTheme.PRIMARY));
        styleCompactHeaderActionButton(btnTargetRedirect, UiTheme.PRIMARY_DARK, "Vai a Calcolo Fabbisogno (Tab 1)");

        btnExportSummary.setIcon(IconHelper.getVectorIcon("export", UiTheme.SPACE_12, UiTheme.PRIMARY_DARK));
        styleCompactHeaderActionButton(btnExportSummary, UiTheme.PRIMARY_DARK, "Esporta riepilogo giornaliero");

        btnClearAll.setIcon(IconHelper.getVectorIcon("delete", UiTheme.SPACE_12, UiTheme.DANGER_RED));
        styleCompactHeaderActionButton(btnClearAll, UiTheme.DANGER_RED, "Svuota tutti i pasti della giornata");

        lblCheatMealBank.setIcon(IconHelper.getVectorIcon("bank", UiTheme.SPACE_12, new Color(180, 83, 9)));
        btnBudgetModal.setIcon(IconHelper.getVectorIcon("settings", UiTheme.SPACE_12, UiTheme.TEXT_MAIN));
        btnBudgetModal.setBorder(new EmptyBorder(3, 6, 3, 6));
        btnBudgetModal.setToolTipText("Opzioni & Reset Salvadanaio");
        btnBudgetModal.getAccessibleContext().setAccessibleName("Opzioni e Reset Salvadanaio");

        // Tabella Vista Compatta
        String[] compactCols = {"Pasto", "Alimenti Registrati", "Kcal", "Proteine", "Carbo", "Grassi", "Target Dinamico"};
        compactTableModel = new DefaultTableModel(compactCols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        compactTable = new JTable(compactTableModel);
        compactTable.setFont(UiTheme.FONT_REGULAR);
        compactTable.setRowHeight(34);
        compactTable.setShowGrid(false);
        compactTable.setSelectionBackground(new Color(239, 246, 255));
        compactTable.setSelectionForeground(UiTheme.PRIMARY_DARK);
        compactTable.getTableHeader().setFont(UiTheme.FONT_LABEL_BOLD);
        compactTable.getTableHeader().setBackground(new Color(248, 250, 252));
        compactTable.getTableHeader().setForeground(UiTheme.TEXT_MUTED);
        compactTable.getTableHeader().setPreferredSize(new Dimension(0, 32));

        compactTable.getColumnModel().getColumn(0).setPreferredWidth(120);
        compactTable.getColumnModel().getColumn(1).setPreferredWidth(280);
        compactTable.getColumnModel().getColumn(2).setPreferredWidth(70);
        compactTable.getColumnModel().getColumn(3).setPreferredWidth(65);
        compactTable.getColumnModel().getColumn(4).setPreferredWidth(65);
        compactTable.getColumnModel().getColumn(5).setPreferredWidth(65);
        compactTable.getColumnModel().getColumn(6).setPreferredWidth(150);

        initMealCards();
        initLayout();
        initListeners();

        // Registrazione reattiva per aggiornamenti a zero latenza
        diaryService.addStateListener(this);

        populateFoodCombo();
        refreshTracker();
    }

    public void setNavigator(ViewNavigator navigator) {
        this.navigator = navigator;
    }

    private void initMealCards() {
        MealType[] types = new MealType[]{
                MealType.COLAZIONE,
                MealType.SPUNTINO_MATTINA,
                MealType.PRANZO,
                MealType.MERENDA,
                MealType.CENA,
                MealType.SPUNTINO_SERALE
        };

        for (MealType mt : types) {
            MealCardPanel card = new MealCardPanel(mt, diaryService, navigator, () -> {
                if (navigator != null) {
                    navigator.navigateToCatalogForMeal(mt);
                }
            });
            mealCardPanels.put(mt, card);
        }
    }

    private void styleCompactHeaderActionButton(JButton btn, Color textColor, String tooltip) {
        btn.setFont(new Font("Segoe UI", Font.BOLD, 11));
        btn.setForeground(textColor);
        btn.setBorder(new EmptyBorder(3, UiTheme.SPACE_12, 3, UiTheme.SPACE_12));
        btn.setToolTipText(tooltip);
    }

    private void styleCompactWaterButton(JButton btn, Color textColor, String tooltip) {
        btn.setFont(new Font("Segoe UI", Font.BOLD, 10));
        btn.setForeground(textColor);
        btn.setBorder(new EmptyBorder(3, UiTheme.SPACE_4, 3, UiTheme.SPACE_4));
        btn.setToolTipText(tooltip);
    }

    private void initLayout() {
        // =====================================================================
        // 1. TESTATA SUPERIORE: Data + Cockpit Giornata Orizzontale + Filtri
        // =====================================================================
        JPanel topContainer = new JPanel(new GridBagLayout());
        topContainer.setBackground(UiTheme.BG_APP);

        GridBagConstraints topGbc = new GridBagConstraints();
        topGbc.gridx = 0;
        topGbc.weightx = 1.0;
        topGbc.fill = GridBagConstraints.HORIZONTAL;

        // A. Barra Navigazione Data e Cerca Alimenti nel Catalogo
        dateBar.setBackground(UiTheme.CARD_BG);
        dateBar.setBorder(new CompoundBorder(
                new LineBorder(UiTheme.BORDER, 1, true),
                new EmptyBorder(UiTheme.SPACE_4, UiTheme.SPACE_8, UiTheme.SPACE_4, UiTheme.SPACE_8)
        ));

        JPanel leftDate = new JPanel(new FlowLayout(FlowLayout.LEFT, UiTheme.SPACE_4, 0));
        leftDate.setOpaque(false);
        leftDate.add(btnPrevDay);
        leftDate.add(btnToday);

        lblCurrentDate.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblCurrentDate.setForeground(UiTheme.TEXT_MAIN);
        lblCurrentDate.setIcon(IconHelper.getVectorIcon("calendar", UiTheme.SPACE_12, UiTheme.PRIMARY));

        JPanel rightDate = new JPanel(new FlowLayout(FlowLayout.RIGHT, UiTheme.SPACE_4, 0));
        rightDate.setOpaque(false);
        rightDate.add(btnOpenCatalog);
        rightDate.add(btnCopyYesterday);
        rightDate.add(btnNextDay);

        dateBar.add(leftDate, BorderLayout.WEST);
        dateBar.add(lblCurrentDate, BorderLayout.CENTER);
        dateBar.add(rightDate, BorderLayout.EAST);

        topGbc.gridy = 0;
        topGbc.insets = new Insets(0, 0, 0, 0);
        topContainer.add(dateBar, topGbc);

        // B. Cockpit Giornata Orizzontale Compatto
        this.cockpitPanel = buildHorizontalCockpitPanel();
        topGbc.gridy = 1;
        topGbc.insets = new Insets(UiTheme.SPACE_4, 0, 0, 0);
        topContainer.add(cockpitPanel, topGbc);

        // C. Feedback toast notification (0px reali quando nascosta)
        feedbackRow.setOpaque(false);
        feedbackRow.setBorder(new EmptyBorder(UiTheme.SPACE_4, 0, 0, 0));
        lblFeedback.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblFeedback.setForeground(UiTheme.ACCENT_GREEN);
        feedbackRow.add(lblFeedback);
        feedbackRow.setVisible(false);
        topGbc.gridy = 2;
        topGbc.insets = new Insets(0, 0, 0, 0);
        topContainer.add(feedbackRow, topGbc);

        // D. Barra Filtro Pasti + Toggle Vista Compatta
        topGbc.gridy = 3;
        topGbc.insets = new Insets(UiTheme.SPACE_4, 0, 0, 0);
        topContainer.add(buildMealFilterBar(), topGbc);

        add(topContainer, BorderLayout.NORTH);

        // =====================================================================
        // 2. CORPO CENTRALE A PIENA LARGHEZZA: Meal Cards o Vista Compatta
        // =====================================================================
        cardsContainer.setLayout(new BoxLayout(cardsContainer, BoxLayout.Y_AXIS));
        cardsContainer.setBackground(UiTheme.BG_APP);
        for (MealCardPanel mcp : mealCardPanels.values()) {
            cardsContainer.add(mcp);
        }

        JScrollPane cardsScroll = new JScrollPane(cardsContainer);
        cardsScroll.setBorder(null);
        cardsScroll.getViewport().setBackground(UiTheme.BG_APP);
        cardsScroll.getVerticalScrollBar().setUnitIncrement(16);

        // Wrapper Vista Compatta
        JPanel compactWrapper = new JPanel(new BorderLayout(0, UiTheme.SPACE_4));
        compactWrapper.setBackground(UiTheme.BG_APP);
        compactWrapper.setBorder(UiTheme.createCardBorder(UiTheme.SPACE_8));
        compactWrapper.add(compactTable.getTableHeader(), BorderLayout.NORTH);
        compactWrapper.add(compactTable, BorderLayout.CENTER);

        JScrollPane compactScroll = new JScrollPane(compactWrapper);
        compactScroll.setBorder(null);
        compactScroll.getViewport().setBackground(UiTheme.BG_APP);

        centerContainer.add(cardsScroll, "DETAILED");
        centerContainer.add(compactScroll, "COMPACT");

        add(centerContainer, BorderLayout.CENTER);
    }

    private JPanel buildHorizontalCockpitPanel() {
        JPanel cockpit = new JPanel(new BorderLayout(0, UiTheme.SPACE_4));
        cockpit.setBackground(UiTheme.CARD_BG);
        cockpit.setBorder(new CompoundBorder(
                new LineBorder(UiTheme.BORDER, 1, true),
                new EmptyBorder(6, UiTheme.SPACE_8, 6, UiTheme.SPACE_8)
        ));

        // 1. Header Strip Compatta: Titolo + Target Attivo + Azioni Rapide
        JPanel headerStrip = new JPanel(new BorderLayout(UiTheme.SPACE_8, 0));
        headerStrip.setOpaque(false);
        headerStrip.setBorder(new CompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.BORDER),
                new EmptyBorder(0, 0, 3, 0)
        ));

        JPanel headerLeft = new JPanel(new BorderLayout(UiTheme.SPACE_8, 0));
        headerLeft.setOpaque(false);

        JLabel lblTitle = new JLabel("COCKPIT GIORNATA");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblTitle.setForeground(UiTheme.TEXT_MAIN);
        lblTitle.setIcon(IconHelper.getVectorIcon("target", UiTheme.SPACE_12, UiTheme.PRIMARY));
        headerLeft.add(lblTitle, BorderLayout.WEST);

        lblTargetTitle.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lblTargetTitle.setForeground(UiTheme.TEXT_MUTED);
        headerLeft.add(lblTargetTitle, BorderLayout.CENTER);

        JPanel headerRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, UiTheme.SPACE_4, 0));
        headerRight.setOpaque(false);
        headerRight.add(btnTargetRedirect);
        headerRight.add(btnExportSummary);
        headerRight.add(btnClearAll);

        headerStrip.add(headerLeft, BorderLayout.CENTER);
        headerStrip.add(headerRight, BorderLayout.EAST);
        cockpit.add(headerStrip, BorderLayout.NORTH);

        // 2. Corpo Orizzontale a 4 Blocchi Semplici (Calorie | Macro+Donut | Acqua | Salvadanaio)
        JPanel bodyRow = new JPanel(new GridBagLayout());
        bodyRow.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0;

        // Blocco 1: Calorie Giornaliere
        JPanel calBox = new JPanel(new BorderLayout(0, 2));
        calBox.setOpaque(false);

        lblCalorieHero.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblCalorieHero.setForeground(UiTheme.ACCENT_GREEN);
        barCalories.setPreferredSize(new Dimension(100, 14));

        JPanel calBottom = new JPanel(new GridBagLayout());
        calBottom.setOpaque(false);
        GridBagConstraints cGbc = new GridBagConstraints();
        cGbc.gridy = 0;
        lblCalorieStats.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lblCalorieStats.setForeground(UiTheme.TEXT_MAIN);
        cGbc.gridx = 0;
        cGbc.weightx = 1.0;
        cGbc.fill = GridBagConstraints.HORIZONTAL;
        calBottom.add(lblCalorieStats, cGbc);

        lblCalorieDelta.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        lblCalorieDelta.setForeground(UiTheme.TEXT_MUTED);
        cGbc.gridx = 1;
        cGbc.weightx = 0.0;
        cGbc.fill = GridBagConstraints.NONE;
        cGbc.insets = new Insets(0, UiTheme.SPACE_4, 0, 0);
        calBottom.add(lblCalorieDelta, cGbc);

        calBox.add(lblCalorieHero, BorderLayout.NORTH);
        calBox.add(barCalories, BorderLayout.CENTER);
        calBox.add(calBottom, BorderLayout.SOUTH);

        gbc.gridx = 0;
        gbc.weightx = 0.19;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.CENTER;
        gbc.insets = new Insets(0, 0, 0, 0);
        bodyRow.add(calBox, gbc);

        addBodyDivider(bodyRow, gbc, 1);

        // Blocco 2: Macronutrienti (Mini Donut + 3 Barre Orizzontali Compatte)
        JPanel macrosBlock = new JPanel(new BorderLayout(UiTheme.SPACE_4, 0));
        macrosBlock.setOpaque(false);

        macroDonutChart.setCompactMode(true);
        JPanel donutWrapper = new JPanel(new GridBagLayout());
        donutWrapper.setOpaque(false);
        donutWrapper.add(macroDonutChart);
        macrosBlock.add(donutWrapper, BorderLayout.WEST);

        JPanel macrosBarsCol = new JPanel(new GridLayout(3, 1, 0, 2));
        macrosBarsCol.setOpaque(false);
        macrosBarsCol.add(createMacroRow("Prot", "protein", lblProteinStats, lblProteinDelta, barProtein, UiTheme.MACRO_PROTEIN));
        macrosBarsCol.add(createMacroRow("Carbo", "carbs", lblCarbStats, lblCarbDelta, barCarbs, UiTheme.MACRO_CARBS));
        macrosBarsCol.add(createMacroRow("Grassi", "fat", lblFatStats, lblFatDelta, barFat, UiTheme.MACRO_FAT));
        macrosBlock.add(macrosBarsCol, BorderLayout.CENTER);

        gbc.gridx = 2;
        gbc.weightx = 0.43;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.CENTER;
        gbc.insets = new Insets(0, 0, 0, 0);
        bodyRow.add(macrosBlock, gbc);

        addBodyDivider(bodyRow, gbc, 3);

        // Blocco 3: Idratazione
        JPanel waterBox = new JPanel(new BorderLayout(0, 2));
        waterBox.setOpaque(false);

        JPanel waterTop = new JPanel(new BorderLayout(UiTheme.SPACE_4, 0));
        waterTop.setOpaque(false);
        JLabel lblW = new JLabel("Acqua");
        lblW.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lblW.setForeground(new Color(2, 132, 199));
        lblW.setIcon(IconHelper.getVectorIcon("water", UiTheme.SPACE_12, new Color(2, 132, 199)));
        waterTop.add(lblW, BorderLayout.WEST);

        lblWaterStats.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lblWaterStats.setForeground(UiTheme.TEXT_MAIN);
        lblWaterStats.setHorizontalAlignment(SwingConstants.RIGHT);
        waterTop.add(lblWaterStats, BorderLayout.CENTER);

        JPanel waterBtns = new JPanel(new GridLayout(1, 3, UiTheme.SPACE_4, 0));
        waterBtns.setOpaque(false);
        waterBtns.add(btnAddWater250);
        waterBtns.add(btnAddWater500);
        waterBtns.add(btnSubWater250);

        waterBox.add(waterTop, BorderLayout.NORTH);
        barWater.setPreferredSize(new Dimension(90, 14));
        waterBox.add(barWater, BorderLayout.CENTER);
        waterBox.add(waterBtns, BorderLayout.SOUTH);

        gbc.gridx = 4;
        gbc.weightx = 0.17;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.CENTER;
        gbc.insets = new Insets(0, 0, 0, 0);
        bodyRow.add(waterBox, gbc);

        addBodyDivider(bodyRow, gbc, 5);

        // Blocco 4: Salvadanaio & Rollover Giornaliero
        budgetBox.setLayout(new GridBagLayout());
        budgetBox.setBackground(UiTheme.BG_APP);
        budgetBox.setBorder(new CompoundBorder(
                new LineBorder(UiTheme.BORDER, 1, true),
                new EmptyBorder(3, 6, 3, 6)
        ));

        GridBagConstraints bGbc = new GridBagConstraints();
        bGbc.gridx = 0;
        bGbc.weightx = 1.0;
        bGbc.fill = GridBagConstraints.HORIZONTAL;

        JPanel bankTop = new JPanel(new BorderLayout(UiTheme.SPACE_4, 0));
        bankTop.setOpaque(false);
        lblCheatMealBank.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lblCheatMealBank.setForeground(new Color(180, 83, 9));
        lblCheatMealBank.setMinimumSize(new Dimension(70, 16));
        lblCheatMealBank.setPreferredSize(new Dimension(135, 16));
        bankTop.add(lblCheatMealBank, BorderLayout.CENTER);
        bankTop.add(btnBudgetModal, BorderLayout.EAST);

        bGbc.gridy = 0;
        bGbc.insets = new Insets(0, 0, 2, 0);
        budgetBox.add(bankTop, bGbc);

        UiTheme.applyFieldStyle(cmbRolloverStrategy);
        cmbRolloverStrategy.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        cmbRolloverStrategy.setBackground(Color.WHITE);
        cmbRolloverStrategy.setPreferredSize(new Dimension(140, 24));
        cmbRolloverStrategy.setMinimumSize(new Dimension(100, 24));
        cmbRolloverStrategy.setToolTipText("Scegli cosa fare delle calorie residue a fine giornata");

        bGbc.gridy = 1;
        bGbc.insets = new Insets(0, 0, 0, 0);
        budgetBox.add(cmbRolloverStrategy, bGbc);

        // Banner animato compatto di trasferimento al Salvadanaio Weekend
        transferFeedbackPanel.setBackground(UiTheme.ACCENT_GREEN_LIGHT);
        transferFeedbackPanel.setBorder(new CompoundBorder(
                new LineBorder(UiTheme.ACCENT_GREEN_BORDER, 1, true),
                new EmptyBorder(2, 6, 2, 6)
        ));
        transferFeedbackPanel.setVisible(false);

        lblTransferFeedback.setFont(new Font("Segoe UI", Font.BOLD, 10));
        lblTransferFeedback.setForeground(UiTheme.ACCENT_GREEN);
        lblTransferFeedback.setMinimumSize(new Dimension(60, 14));
        lblTransferFeedback.setPreferredSize(new Dimension(130, 14));
        transferFeedbackPanel.add(lblTransferFeedback, BorderLayout.NORTH);

        barTransferAnim.setValue(0);
        barTransferAnim.setStringPainted(false);
        barTransferAnim.setPreferredSize(new Dimension(100, 3));
        barTransferAnim.setUI(new UiTheme.ModernProgressBarUI(UiTheme.ACCENT_GREEN, UiTheme.ACCENT_GREEN_BORDER, 3));
        barTransferAnim.setBorder(null);
        transferFeedbackPanel.add(barTransferAnim, BorderLayout.SOUTH);

        bGbc.gridy = 2;
        bGbc.insets = new Insets(2, 0, 0, 0);
        budgetBox.add(transferFeedbackPanel, bGbc);

        gbc.gridx = 6;
        gbc.weightx = 0.21;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.CENTER;
        gbc.insets = new Insets(0, 0, 0, 0);
        bodyRow.add(budgetBox, gbc);

        cockpit.add(bodyRow, BorderLayout.CENTER);
        return cockpit;
    }

    private void addBodyDivider(JPanel bodyRow, GridBagConstraints gbc, int gridx) {
        JSeparator sep = new JSeparator(SwingConstants.VERTICAL);
        sep.setForeground(UiTheme.BORDER);
        sep.setBackground(UiTheme.BORDER);
        sep.setPreferredSize(new Dimension(1, 1));
        sep.setMinimumSize(new Dimension(1, 1));

        gbc.gridx = gridx;
        gbc.weightx = 0.0;
        gbc.fill = GridBagConstraints.VERTICAL;
        gbc.anchor = GridBagConstraints.CENTER;
        gbc.insets = new Insets(1, 6, 1, 6);
        bodyRow.add(sep, gbc);
    }

    private JPanel createMacroRow(String title, String iconName, JLabel statsLabel, JLabel deltaLabel, JProgressBar bar, Color accentColor) {
        JPanel row = new JPanel(new BorderLayout(0, 1));
        row.setOpaque(false);

        JPanel top = new JPanel(new GridBagLayout());
        top.setOpaque(false);
        GridBagConstraints tg = new GridBagConstraints();
        tg.gridy = 0;

        JLabel lbl = new JLabel(title);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 10));
        lbl.setForeground(accentColor);
        lbl.setIcon(IconHelper.getVectorIcon(iconName, 10, accentColor));
        tg.gridx = 0;
        tg.weightx = 0.0;
        tg.fill = GridBagConstraints.NONE;
        tg.anchor = GridBagConstraints.WEST;
        top.add(lbl, tg);

        statsLabel.setFont(new Font("Segoe UI", Font.BOLD, 10));
        statsLabel.setForeground(UiTheme.TEXT_MAIN);
        statsLabel.setHorizontalAlignment(SwingConstants.RIGHT);
        tg.gridx = 1;
        tg.weightx = 1.0;
        tg.fill = GridBagConstraints.HORIZONTAL;
        tg.anchor = GridBagConstraints.EAST;
        tg.insets = new Insets(0, UiTheme.SPACE_4, 0, 0);
        top.add(statsLabel, tg);

        JPanel barLine = new JPanel(new GridBagLayout());
        barLine.setOpaque(false);
        GridBagConstraints mg = new GridBagConstraints();
        mg.gridy = 0;

        bar.setPreferredSize(new Dimension(60, 11));
        mg.gridx = 0;
        mg.weightx = 1.0;
        mg.fill = GridBagConstraints.HORIZONTAL;
        barLine.add(bar, mg);

        deltaLabel.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        deltaLabel.setForeground(UiTheme.TEXT_MUTED);
        mg.gridx = 1;
        mg.weightx = 0.0;
        mg.fill = GridBagConstraints.NONE;
        mg.insets = new Insets(0, UiTheme.SPACE_4, 0, 0);
        barLine.add(deltaLabel, mg);

        row.add(top, BorderLayout.NORTH);
        row.add(barLine, BorderLayout.CENTER);
        return row;
    }

    private JPanel buildMealFilterBar() {
        JPanel filterBar = new JPanel(new BorderLayout(UiTheme.SPACE_4, 0));
        filterBar.setBackground(UiTheme.BG_APP);
        filterBar.setBorder(new EmptyBorder(0, UiTheme.SPACE_4, 0, UiTheme.SPACE_4));

        JPanel leftFilters = new JPanel(new FlowLayout(FlowLayout.LEFT, 3, 0));
        leftFilters.setOpaque(false);

        JLabel lblNav = new JLabel("Pasti:");
        lblNav.setFont(UiTheme.FONT_LABEL_BOLD);
        lblNav.setForeground(UiTheme.TEXT_MUTED);
        leftFilters.add(lblNav);

        btnFilterAll = UiTheme.createPillButton("Tutti (6)");
        btnFilterAll.setBorder(new EmptyBorder(3, UiTheme.SPACE_8, 3, UiTheme.SPACE_8));
        applyFilterButtonActive(btnFilterAll, true);
        btnFilterAll.addActionListener(e -> setMealFilter(null));
        leftFilters.add(btnFilterAll);

        MealType[] meals = new MealType[]{
                MealType.COLAZIONE,
                MealType.SPUNTINO_MATTINA,
                MealType.PRANZO,
                MealType.MERENDA,
                MealType.CENA,
                MealType.SPUNTINO_SERALE
        };

        for (MealType mt : meals) {
            JButton btn = UiTheme.createPillButton(mt.getLabel());
            btn.setBorder(new EmptyBorder(3, UiTheme.SPACE_8, 3, UiTheme.SPACE_8));
            btn.setIcon(IconHelper.getMealIcon(mt, 11));
            applyFilterButtonActive(btn, false);
            btn.addActionListener(e -> setMealFilter(mt));
            filterButtons.put(mt, btn);
            leftFilters.add(btn);
        }

        JPanel rightSwitch = new JPanel(new FlowLayout(FlowLayout.RIGHT, 2, 0));
        rightSwitch.setOpaque(false);
        btnToggleView.setBorder(new EmptyBorder(3, UiTheme.SPACE_8, 3, UiTheme.SPACE_8));
        rightSwitch.add(btnToggleView);

        filterBar.add(leftFilters, BorderLayout.CENTER);
        filterBar.add(rightSwitch, BorderLayout.EAST);

        return filterBar;
    }

    private void setMealFilter(MealType target) {
        this.activeFilterMeal = target;
        applyFilterButtonActive(btnFilterAll, target == null);
        for (Map.Entry<MealType, JButton> e : filterButtons.entrySet()) {
            applyFilterButtonActive(e.getValue(), e.getKey() == target);
        }

        for (MealCardPanel card : mealCardPanels.values()) {
            boolean visible = (target == null || card.getMealType() == target);
            card.setVisible(visible);
        }
        cardsContainer.revalidate();
        cardsContainer.repaint();
    }

    private void applyFilterButtonActive(JButton btn, boolean active) {
        if (btn instanceof UiTheme.ModernButton mb) {
            mb.setColors(
                    active ? UiTheme.PRIMARY : UiTheme.CARD_SUB,
                    active ? UiTheme.PRIMARY_HOVER : new Color(226, 232, 240),
                    active ? null : UiTheme.BORDER
            );
        }
        btn.setForeground(active ? Color.WHITE : UiTheme.TEXT_MAIN);
    }

    private JProgressBar createProgressBar(Color foregroundColor) {
        JProgressBar bar = new JProgressBar(0, 100);
        bar.setValue(0);
        bar.setStringPainted(true);
        bar.setUI(new UiTheme.ModernProgressBarUI(foregroundColor, new Color(241, 245, 249), 8));
        bar.setFont(new Font("Segoe UI", Font.BOLD, 9));
        bar.setPreferredSize(new Dimension(72, 12));
        bar.setBorder(null);
        return bar;
    }

    private void initListeners() {
        btnClearAll.addActionListener(e -> handleClearAll());
        btnExportSummary.addActionListener(e -> handleExportSummary());

        btnPrevDay.addActionListener(e -> {
            diaryService.setSelectedDate(diaryService.getSelectedDate().minusDays(1));
        });

        btnNextDay.addActionListener(e -> {
            diaryService.setSelectedDate(diaryService.getSelectedDate().plusDays(1));
        });

        btnToday.addActionListener(e -> {
            diaryService.setSelectedDate(LocalDate.now());
        });

        btnCopyYesterday.addActionListener(e -> {
            boolean ok = diaryService.copyYesterdayToToday();
            if (ok) {
                showToast("Pasti di ieri copiati nella data corrente!");
            } else {
                showToast("Nessun pasto registrato ieri");
            }
        });

        // Listener Idratazione
        btnAddWater250.addActionListener(e -> diaryService.addWater(250));
        btnAddWater500.addActionListener(e -> diaryService.addWater(500));
        btnSubWater250.addActionListener(e -> diaryService.addWater(-250));

        // Switch Vista Compatta / Dettagliata
        btnToggleView.addActionListener(e -> {
            isCompactView = !isCompactView;
            btnToggleView.setText(isCompactView ? "Vista Dettagliata" : "Vista Compatta");
            centerCardLayout.show(centerContainer, isCompactView ? "COMPACT" : "DETAILED");
        });

        btnBudgetModal.addActionListener(e -> showBudgetSettingsDialog());

        cmbRolloverStrategy.addActionListener(e -> {
            if (syncingRolloverCombo) {
                return;
            }
            DailyRolloverOption sel = (DailyRolloverOption) cmbRolloverStrategy.getSelectedItem();
            if (sel != null) {
                diaryService.setDailyRolloverOption(sel);
            }
        });

        btnTargetRedirect.addActionListener(e -> {
            if (navigator != null) {
                navigator.navigateToTab(0);
            }
        });

        btnOpenCatalog.addActionListener(e -> {
            if (navigator != null) {
                navigator.navigateToTab(1);
            }
        });
    }

    private void showBudgetSettingsDialog() {
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this),
                "Gestione Budget Calorico & Salvadanaio Weekend", true);
        dialog.setLayout(new BorderLayout(12, 12));
        dialog.getContentPane().setBackground(UiTheme.BG_APP);

        JPanel main = new JPanel();
        main.setLayout(new BoxLayout(main, BoxLayout.Y_AXIS));
        main.setBackground(UiTheme.BG_APP);
        main.setBorder(new EmptyBorder(16, 18, 16, 18));

        // Card Strategia Rollover
        JPanel stratCard = new JPanel(new BorderLayout(UiTheme.SPACE_8, UiTheme.SPACE_8));
        stratCard.setBackground(UiTheme.CARD_BG);
        stratCard.setBorder(UiTheme.createCardBorder());

        JLabel lblS = new JLabel("Strategia Rollover Giornaliera attiva:");
        lblS.setFont(UiTheme.FONT_LABEL_BOLD);
        stratCard.add(lblS, BorderLayout.NORTH);

        JComboBox<DailyRolloverOption> modalCombo = new JComboBox<>(DailyRolloverOption.values());
        modalCombo.setSelectedItem(diaryService.getDailyRolloverOption());
        UiTheme.applyFieldStyle(modalCombo);
        modalCombo.setBackground(Color.WHITE);
        modalCombo.addActionListener(ev -> {
            DailyRolloverOption sel = (DailyRolloverOption) modalCombo.getSelectedItem();
            if (sel != null) {
                diaryService.setDailyRolloverOption(sel);
            }
        });
        stratCard.add(modalCombo, BorderLayout.CENTER);

        JLabel lblDesc = new JLabel("<html><small style='color:#64748B;'><b>Azzera Residuo</b>: nessun riporto • <b>Spalma su Domani</b>: riporta su domani • <b>Invia al Salvadanaio</b>: accantona per il weekend.</small></html>");
        stratCard.add(lblDesc, BorderLayout.SOUTH);
        main.add(stratCard);
        main.add(Box.createVerticalStrut(UiTheme.SPACE_12));

        // Card Salvadanaio (usa label dedicata per non staccare quella del Cockpit)
        JPanel bankCard = new JPanel(new BorderLayout(UiTheme.SPACE_8, UiTheme.SPACE_8));
        bankCard.setBackground(UiTheme.CARD_BG);
        bankCard.setBorder(UiTheme.createCardBorder());

        JLabel modalBankLabel = new JLabel(lblCheatMealBank.getText());
        modalBankLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
        modalBankLabel.setForeground(new Color(180, 83, 9));
        modalBankLabel.setIcon(IconHelper.getVectorIcon("bank", UiTheme.SPACE_12, new Color(180, 83, 9)));
        bankCard.add(modalBankLabel, BorderLayout.WEST);

        JButton modalResetBtn = UiTheme.createPillButton("Azzera Salvadanaio");
        modalResetBtn.setIcon(IconHelper.getVectorIcon("clear", UiTheme.SPACE_12, UiTheme.TEXT_MUTED));
        modalResetBtn.addActionListener(ev -> {
            diaryService.resetCheatMealBank();
            modalBankLabel.setText("Salvadanaio Weekend: 0 kcal");
        });
        bankCard.add(modalResetBtn, BorderLayout.EAST);
        main.add(bankCard);
        main.add(Box.createVerticalStrut(UiTheme.SPACE_12));

        // Card Target
        JPanel targetCard = new JPanel(new BorderLayout(8, 8));
        targetCard.setBackground(UiTheme.CARD_BG);
        targetCard.setBorder(UiTheme.createCardBorder());

        lblTargetStatus.setFont(UiTheme.FONT_LABEL_BOLD);
        lblTargetStatus.setForeground(UiTheme.PRIMARY_DARK);
        lblTargetStatus.setIcon(IconHelper.getVectorIcon("target", 13, UiTheme.PRIMARY_DARK));
        targetCard.add(lblTargetStatus, BorderLayout.CENTER);

        JButton btnGoTab1 = UiTheme.createSecondaryButton("Vai a Fabbisogno & Target (Tab 1)");
        btnGoTab1.setIcon(IconHelper.getVectorIcon("target", 12, UiTheme.PRIMARY));
        btnGoTab1.addActionListener(ev -> {
            dialog.dispose();
            if (navigator != null) {
                navigator.navigateToTab(0);
            }
        });
        targetCard.add(btnGoTab1, BorderLayout.SOUTH);
        main.add(targetCard);

        dialog.add(main, BorderLayout.CENTER);

        JButton btnClose = UiTheme.createPrimaryButton("Chiudi");
        btnClose.addActionListener(e -> dialog.dispose());
        JPanel bot = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 10));
        bot.setBackground(UiTheme.BG_APP);
        bot.add(btnClose);
        dialog.add(bot, BorderLayout.SOUTH);

        dialog.pack();
        dialog.setSize(new Dimension(500, 380));
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    @Override
    public void onDiaryStateChanged(DailyDietDiary diary, DynamicBudgetReport report) {
        if (SwingUtilities.isEventDispatchThread()) {
            applyState(diary, report);
        } else {
            SwingUtilities.invokeLater(() -> applyState(diary, report));
        }
    }

    @Override
    public void onMealEntryMoved(MealType fromMeal, MealType toMeal,
                                 DailyDietDiary diary, DynamicBudgetReport report) {
        if (SwingUtilities.isEventDispatchThread()) {
            applyMovedEntryUpdate(fromMeal, toMeal, diary, report);
        } else {
            SwingUtilities.invokeLater(() -> applyMovedEntryUpdate(fromMeal, toMeal, diary, report));
        }
    }

    /**
     * Aggiornamento incrementale post Drag & Drop: ricalcola solo il cockpit e le due card
     * coinvolte nello spostamento (più eventuali quote dinamiche), evitando il refresh dell'intera pagina.
     */
    private void applyMovedEntryUpdate(MealType fromMeal, MealType toMeal,
                                       DailyDietDiary diary, DynamicBudgetReport report) {
        updateCockpitSummary(diary, report);

        for (Map.Entry<MealType, MealCardPanel> entry : mealCardPanels.entrySet()) {
            MealType mt = entry.getKey();
            MealCardPanel panel = entry.getValue();
            MealQuota quota = report.getQuota(mt);
            if (mt == fromMeal || mt == toMeal) {
                panel.updateCard(quota, diary.getEntriesForMeal(mt));
            } else if (diaryService.getRolloverStrategy() == RolloverStrategy.ROLLOVER_TO_DINNER) {
                panel.updateQuotaOnly(quota);
            }
        }

        if (compactTableModel.getRowCount() == MealType.values().length) {
            updateCompactRow(fromMeal, diary, report);
            updateCompactRow(toMeal, diary, report);
        } else {
            rebuildCompactTable(diary, report);
        }

        showToast(String.format("Alimento spostato da %s a %s", fromMeal.getLabel(), toMeal.getLabel()));
    }

    private void applyState(DailyDietDiary diary, DynamicBudgetReport report) {
        updateCockpitSummary(diary, report);

        // 6. Aggiorna tutte le Meal Cards Dettagliate
        for (Map.Entry<MealType, MealCardPanel> entry : mealCardPanels.entrySet()) {
            MealType mt = entry.getKey();
            MealCardPanel panel = entry.getValue();
            MealQuota quota = report.getQuota(mt);
            List<MealEntry> entries = diary.getEntriesForMeal(mt);
            panel.updateCard(quota, entries);
        }

        // 7. Aggiorna la Tabella della Vista Compatta
        rebuildCompactTable(diary, report);
    }

    private void updateCockpitSummary(DailyDietDiary diary, DynamicBudgetReport report) {
        // 1. Aggiorna Data Corrente
        LocalDate d = diaryService.getSelectedDate();
        boolean isToday = d.equals(LocalDate.now());
        String dateStr = d.format(FORMATTER_DATE);
        lblCurrentDate.setText(isToday ? dateStr + " (Oggi)" : dateStr);
        lblCurrentDate.setIcon(IconHelper.getVectorIcon("calendar", 13, UiTheme.PRIMARY));

        // 2. Aggiorna Idratazione
        barWater.setValue(diary.getWaterPercentage());
        barWater.setString(diary.getWaterPercentage() + "%");
        lblWaterStats.setText(diary.getWaterConsumedMl() + "/" + diary.getWaterTargetMl() + " ml");

        // 3. Aggiorna Salvadanaio, Strategia Rollover e Animazione Trasferimento Deficit
        RolloverStrategy currentStrategy = diaryService.getRolloverStrategy();
        syncingRolloverCombo = true;
        try {
            cmbRolloverStrategy.setSelectedItem(DailyRolloverOption.fromStrategy(currentStrategy));
        } finally {
            syncingRolloverCombo = false;
        }

        UserDataState userState = diaryService.getUserDataState();
        UserAccount activeUser = (userState != null) ? userState.activeUser() : null;
        int newBank = (activeUser != null)
                ? activeUser.cheatMealBankCalories()
                : report.cheatMealBankCalories();
        int bankedToday = diaryService.getBankedCaloriesForDate(d);
        int transferDelta = diaryService.getLastBankTransferDelta();
        boolean switchedToBank = (lastObservedStrategy != null
                && lastObservedStrategy != RolloverStrategy.WEEKLY_BANK
                && currentStrategy == RolloverStrategy.WEEKLY_BANK);
        boolean gainedUnderBank = (currentStrategy == RolloverStrategy.WEEKLY_BANK
                && lastObservedBankCalories >= 0
                && newBank > lastObservedBankCalories);

        if ((switchedToBank && bankedToday > 0) || (transferDelta > 0 && currentStrategy == RolloverStrategy.WEEKLY_BANK) || gainedUnderBank) {
            int deltaToShow = (bankedToday > 0) ? bankedToday : Math.max(transferDelta, newBank - Math.max(0, lastObservedBankCalories));
            int startBank = Math.max(0, lastObservedBankCalories >= 0 ? lastObservedBankCalories : newBank - deltaToShow);
            triggerBankTransferAnimation(deltaToShow, startBank, newBank);
        } else {
            updateRolloverFeedbackBanner(currentStrategy, bankedToday, newBank);
        }

        lastObservedStrategy = currentStrategy;
        lastObservedBankCalories = newBank;

        // 4. Aggiorna Target
        if (report.dailyTargetCalories() > 0) {
            lblTargetTitle.setText(String.format("•  Target: %d kcal  •  P %.0fg • C %.0fg • G %.0fg",
                    report.dailyTargetCalories(), report.totalTargetProtein(), report.totalTargetCarbs(), report.totalTargetFat()));
            lblTargetTitle.setForeground(UiTheme.PRIMARY_DARK);
            lblTargetStatus.setText(String.format("Target Attivo: %d kcal (P: %.0fg, C: %.0fg, G: %.0fg)",
                    report.dailyTargetCalories(), report.totalTargetProtein(), report.totalTargetCarbs(), report.totalTargetFat()));
            lblTargetStatus.setIcon(IconHelper.getVectorIcon("target", 13, UiTheme.PRIMARY_DARK));
            btnTargetRedirect.setText("Modifica Target");
            btnTargetRedirect.setIcon(IconHelper.getVectorIcon("target", 12, UiTheme.PRIMARY));
        } else {
            lblTargetTitle.setText("•  Nessun target impostato");
            lblTargetTitle.setForeground(UiTheme.AMBER);
            lblTargetStatus.setText("Nessun target attivo. Calcola il tuo fabbisogno in Tab 1.");
            lblTargetStatus.setIcon(IconHelper.getVectorIcon("target", 13, UiTheme.AMBER));
            btnTargetRedirect.setText("Imposta Target");
            btnTargetRedirect.setIcon(IconHelper.getVectorIcon("target", 12, UiTheme.PRIMARY));
        }

        // 5. Aggiorna Hero Calorie
        int consKcal = report.totalConsumedCalories();
        if (report.dailyTargetCalories() > 0) {
            lblCalorieStats.setText(String.format("%d / %d kcal", consKcal, report.dailyTargetCalories()));
            barCalories.setValue(Math.min(100, report.caloriesPercentage()));
            barCalories.setString(report.caloriesPercentage() + "%");
            int remKcal = report.totalRemainingCalories();
            if (remKcal > 0) {
                lblCalorieHero.setText(String.format("%d kcal rimaste", remKcal));
                lblCalorieHero.setIcon(IconHelper.getVectorIcon("check", 13, UiTheme.ACCENT_GREEN));
                lblCalorieHero.setForeground(UiTheme.ACCENT_GREEN);
                lblCalorieDelta.setText("In target");
            } else if (remKcal == 0) {
                lblCalorieHero.setText("Obiettivo Centrato");
                lblCalorieHero.setIcon(IconHelper.getVectorIcon("target", 13, UiTheme.PRIMARY));
                lblCalorieHero.setForeground(UiTheme.PRIMARY);
                lblCalorieDelta.setText("Centrato");
            } else {
                lblCalorieHero.setText(String.format("+%d kcal surplus", Math.abs(remKcal)));
                lblCalorieHero.setIcon(IconHelper.getVectorIcon("clear", 13, UiTheme.DANGER_RED));
                lblCalorieHero.setForeground(UiTheme.DANGER_RED);
                lblCalorieDelta.setText("Surplus");
            }
        } else {
            lblCalorieStats.setText(String.format("%d kcal", consKcal));
            lblCalorieHero.setText(consKcal + " kcal registrate");
            lblCalorieHero.setIcon(IconHelper.getVectorIcon("flame", 13, UiTheme.TEXT_MAIN));
            lblCalorieHero.setForeground(UiTheme.TEXT_MAIN);
            barCalories.setValue(0);
            barCalories.setString("No Target");
            lblCalorieDelta.setText("Tab 1");
        }

        // Proteine
        if (report.totalTargetProtein() > 0) {
            lblProteinStats.setText(String.format("%.0f/%.0fg", report.totalConsumedProtein(), report.totalTargetProtein()));
            barProtein.setValue(Math.min(100, report.proteinPercentage()));
            barProtein.setString(report.proteinPercentage() + "%");
            double remP = Math.round((report.totalTargetProtein() - report.totalConsumedProtein()) * 10.0) / 10.0;
            if (remP > 0) {
                lblProteinDelta.setText(String.format("Rim. %.0fg", remP));
                lblProteinDelta.setForeground(UiTheme.ACCENT_GREEN);
            } else if (remP == 0.0) {
                lblProteinDelta.setText("OK");
                lblProteinDelta.setForeground(UiTheme.PRIMARY);
            } else {
                lblProteinDelta.setText(String.format("+%.0fg", Math.abs(remP)));
                lblProteinDelta.setForeground(UiTheme.DANGER_RED);
            }
        } else {
            lblProteinStats.setText(String.format("%.1f g", report.totalConsumedProtein()));
            barProtein.setValue(0);
            barProtein.setString("--");
            lblProteinDelta.setText("--");
            lblProteinDelta.setForeground(UiTheme.TEXT_MUTED);
        }

        // Carboidrati
        if (report.totalTargetCarbs() > 0) {
            lblCarbStats.setText(String.format("%.0f/%.0fg", report.totalConsumedCarbs(), report.totalTargetCarbs()));
            barCarbs.setValue(Math.min(100, report.carbsPercentage()));
            barCarbs.setString(report.carbsPercentage() + "%");
            double remC = Math.round((report.totalTargetCarbs() - report.totalConsumedCarbs()) * 10.0) / 10.0;
            if (remC > 0) {
                lblCarbDelta.setText(String.format("Rim. %.0fg", remC));
                lblCarbDelta.setForeground(UiTheme.ACCENT_GREEN);
            } else if (remC == 0.0) {
                lblCarbDelta.setText("OK");
                lblCarbDelta.setForeground(UiTheme.PRIMARY);
            } else {
                lblCarbDelta.setText(String.format("+%.0fg", Math.abs(remC)));
                lblCarbDelta.setForeground(UiTheme.DANGER_RED);
            }
        } else {
            lblCarbStats.setText(String.format("%.1f g", report.totalConsumedCarbs()));
            barCarbs.setValue(0);
            barCarbs.setString("--");
            lblCarbDelta.setText("--");
            lblCarbDelta.setForeground(UiTheme.TEXT_MUTED);
        }

        // Grassi
        if (report.totalTargetFat() > 0) {
            lblFatStats.setText(String.format("%.0f/%.0fg", report.totalConsumedFat(), report.totalTargetFat()));
            barFat.setValue(Math.min(100, report.fatPercentage()));
            barFat.setString(report.fatPercentage() + "%");
            double remF = Math.round((report.totalTargetFat() - report.totalConsumedFat()) * 10.0) / 10.0;
            if (remF > 0) {
                lblFatDelta.setText(String.format("Rim. %.0fg", remF));
                lblFatDelta.setForeground(UiTheme.ACCENT_GREEN);
            } else if (remF == 0.0) {
                lblFatDelta.setText("OK");
                lblFatDelta.setForeground(UiTheme.PRIMARY);
            } else {
                lblFatDelta.setText(String.format("+%.0fg", Math.abs(remF)));
                lblFatDelta.setForeground(UiTheme.DANGER_RED);
            }
        } else {
            lblFatStats.setText(String.format("%.1f g", report.totalConsumedFat()));
            barFat.setValue(0);
            barFat.setString("--");
            lblFatDelta.setText("--");
            lblFatDelta.setForeground(UiTheme.TEXT_MUTED);
        }

        // Aggiorna Grafico a Ciambella (Ripartizione Macro % Kcal + Calorie Totali al centro)
        double pKcal = report.totalConsumedProtein() * 4.0;
        double cKcal = report.totalConsumedCarbs() * 4.0;
        double fKcal = report.totalConsumedFat() * 9.0;
        double totalKcalFromMacros = pKcal + cKcal + fKcal;
        if (totalKcalFromMacros > 0) {
            int pPct = (int) Math.round((pKcal * 100.0) / totalKcalFromMacros);
            int cPct = (int) Math.round((cKcal * 100.0) / totalKcalFromMacros);
            int fPct = Math.max(0, 100 - pPct - cPct);
            macroDonutChart.setMacros(pPct, cPct, fPct, report.totalConsumedCalories());
        } else {
            macroDonutChart.setMacros(0, 0, 0, report.totalConsumedCalories());
        }
    }

    private void rebuildCompactTable(DailyDietDiary diary, DynamicBudgetReport report) {
        compactTableModel.setRowCount(0);
        for (MealType mt : MealType.values()) {
            compactTableModel.addRow(buildCompactRowData(mt, diary, report));
        }
    }

    private void updateCompactRow(MealType mt, DailyDietDiary diary, DynamicBudgetReport report) {
        if (mt == null) {
            return;
        }
        int row = mt.ordinal();
        if (row < 0 || row >= compactTableModel.getRowCount()) {
            return;
        }
        Object[] rowData = buildCompactRowData(mt, diary, report);
        for (int col = 0; col < rowData.length; col++) {
            compactTableModel.setValueAt(rowData[col], row, col);
        }
    }

    private Object[] buildCompactRowData(MealType mt, DailyDietDiary diary, DynamicBudgetReport report) {
        List<MealEntry> entries = diary.getEntriesForMeal(mt);
        NutrientValues nut = diary.getNutrientsForMeal(mt);
        MealQuota quota = report.getQuota(mt);

        String foodList = entries.isEmpty()
                ? "(Nessun alimento registrato)"
                : entries.stream().map(e -> e.foodItem().name() + " (" + e.formattedPortion() + ")").reduce((a, b) -> a + ", " + b).orElse("");

        String quotaStr = (quota != null && quota.dynamicCalories() > 0)
                ? String.format("Quota: %d kcal (%s)", quota.dynamicCalories(), quota.calorieDelta() >= 0 ? "+" + quota.calorieDelta() + " rimanenti" : quota.calorieDelta() + " surplus")
                : "Standard";

        return new Object[]{
                mt.getLabel(),
                foodList,
                String.format("%.0f kcal", nut.kcal()),
                String.format("%.1f g", nut.protein()),
                String.format("%.1f g", nut.carbs()),
                String.format("%.1f g", nut.fat()),
                quotaStr
        };
    }

    public MealCardPanel getMealCardPanel(MealType mealType) {
        return mealCardPanels.get(mealType);
    }

    private void updateRolloverFeedbackBanner(RolloverStrategy strategy, int bankedToday, int totalBank) {
        if (bankTransferAnimTimer == null || !bankTransferAnimTimer.isRunning()) {
            lblCheatMealBank.setText(String.format("Salvadanaio: %d kcal", totalBank));
            lblCheatMealBank.setIcon(IconHelper.getVectorIcon("bank", UiTheme.SPACE_12, new Color(180, 83, 9)));
            budgetBox.setBackground(UiTheme.BG_APP);
            budgetBox.setBorder(new CompoundBorder(
                    new LineBorder(UiTheme.BORDER, 1, true),
                    new EmptyBorder(3, 6, 3, 6)
            ));
        }

        if (strategy == RolloverStrategy.WEEKLY_BANK && bankedToday > 0) {
            transferFeedbackPanel.setBackground(UiTheme.ACCENT_GREEN_LIGHT);
            transferFeedbackPanel.setBorder(new CompoundBorder(
                    new LineBorder(UiTheme.ACCENT_GREEN_BORDER, 1, true),
                    new EmptyBorder(2, 6, 2, 6)
            ));
            lblTransferFeedback.setForeground(UiTheme.ACCENT_GREEN);
            lblTransferFeedback.setIcon(IconHelper.getVectorIcon("check", UiTheme.SPACE_12, UiTheme.ACCENT_GREEN));
            String msg = String.format("+%d kcal trasferite al Bank (Salvadanaio)", bankedToday);
            lblTransferFeedback.setText(msg);
            lblTransferFeedback.setToolTipText(msg);
            barTransferAnim.setValue(100);
            barTransferAnim.setVisible(true);
            transferFeedbackPanel.setVisible(true);
        } else if (strategy == RolloverStrategy.DISTRIBUTE_REMAINING && diaryService.getActiveDayCalorieDeficit() > 0) {
            int deficit = diaryService.getActiveDayCalorieDeficit();
            transferFeedbackPanel.setBackground(UiTheme.PRIMARY_LIGHT);
            transferFeedbackPanel.setBorder(new CompoundBorder(
                    new LineBorder(UiTheme.PRIMARY_BORDER, 1, true),
                    new EmptyBorder(2, 6, 2, 6)
            ));
            lblTransferFeedback.setForeground(UiTheme.PRIMARY_DARK);
            lblTransferFeedback.setIcon(IconHelper.getVectorIcon("move", UiTheme.SPACE_12, UiTheme.PRIMARY_DARK));
            String msg = String.format("+%d kcal pronte per Domani", deficit);
            lblTransferFeedback.setText(msg);
            lblTransferFeedback.setToolTipText(msg);
            barTransferAnim.setVisible(false);
            transferFeedbackPanel.setVisible(true);
        } else {
            transferFeedbackPanel.setVisible(false);
        }
    }

    private void triggerBankTransferAnimation(int transferredDelta, int startBank, int targetBank) {
        if (bankTransferAnimTimer != null && bankTransferAnimTimer.isRunning()) {
            bankTransferAnimTimer.stop();
        }

        Color flashBrightBg = new Color(209, 250, 229);
        transferFeedbackPanel.setBackground(flashBrightBg);
        transferFeedbackPanel.setBorder(new CompoundBorder(
                new LineBorder(UiTheme.ACCENT_GREEN, 1, true),
                new EmptyBorder(2, 6, 2, 6)
        ));
        lblTransferFeedback.setForeground(UiTheme.ACCENT_GREEN_HOVER);
        lblTransferFeedback.setIcon(IconHelper.getVectorIcon("bank", UiTheme.SPACE_12, UiTheme.ACCENT_GREEN));
        String msg = String.format("+%d kcal trasferite al Bank (Salvadanaio)", transferredDelta);
        lblTransferFeedback.setText(msg);
        lblTransferFeedback.setToolTipText(msg);
        barTransferAnim.setVisible(true);
        barTransferAnim.setValue(15);
        transferFeedbackPanel.setVisible(true);

        lblCheatMealBank.setText(String.format("Salvadanaio: %d kcal (+%d)", targetBank, transferredDelta));
        lblCheatMealBank.setIcon(IconHelper.getVectorIcon("bank", UiTheme.SPACE_12, UiTheme.ACCENT_GREEN));
        budgetBox.setBackground(UiTheme.ACCENT_GREEN_LIGHT);
        budgetBox.setBorder(new CompoundBorder(
                new LineBorder(UiTheme.ACCENT_GREEN, 2, true),
                new EmptyBorder(2, 5, 2, 5)
        ));

        final int totalSteps = 20;
        final int[] step = {0};
        bankTransferAnimTimer = new Timer(35, e -> {
            step[0]++;
            double progress = Math.min(1.0, (double) step[0] / totalSteps);
            int animatedBank = (int) Math.round(startBank + (targetBank - startBank) * progress);
            barTransferAnim.setValue((int) Math.round(progress * 100));

            if (step[0] < totalSteps) {
                boolean flashPhase = (step[0] / 3) % 2 == 0;
                transferFeedbackPanel.setBackground(flashPhase ? flashBrightBg : UiTheme.ACCENT_GREEN_LIGHT);
                lblTransferFeedback.setForeground(flashPhase ? UiTheme.ACCENT_GREEN_HOVER : UiTheme.ACCENT_GREEN);
                lblCheatMealBank.setText(String.format("Salvadanaio: %d kcal (+%d)", animatedBank, transferredDelta));
            } else {
                ((Timer) e.getSource()).stop();
                transferFeedbackPanel.setBackground(UiTheme.ACCENT_GREEN_LIGHT);
                lblTransferFeedback.setForeground(UiTheme.ACCENT_GREEN);
                lblCheatMealBank.setText(String.format("Salvadanaio: %d kcal", targetBank));
                lblCheatMealBank.setIcon(IconHelper.getVectorIcon("bank", UiTheme.SPACE_12, new Color(180, 83, 9)));
                lblTransferFeedback.setIcon(IconHelper.getVectorIcon("check", UiTheme.SPACE_12, UiTheme.ACCENT_GREEN));
                lblTransferFeedback.setText(msg);
                lblTransferFeedback.setToolTipText(msg);
                budgetBox.setBackground(UiTheme.BG_APP);
                budgetBox.setBorder(new CompoundBorder(
                        new LineBorder(UiTheme.ACCENT_GREEN_BORDER, 1, true),
                        new EmptyBorder(3, 6, 3, 6)
                ));
            }
        });
        bankTransferAnimTimer.start();
    }

    public JPanel getCockpitPanel() {
        return cockpitPanel;
    }

    public JComboBox<DailyRolloverOption> getDailyRolloverCombo() {
        return cmbRolloverStrategy;
    }

    public String getCheatMealBankText() {
        return lblCheatMealBank.getText();
    }

    public boolean isTransferFeedbackVisible() {
        return transferFeedbackPanel.isVisible();
    }

    public String getTransferFeedbackText() {
        return lblTransferFeedback.getText();
    }

    public JProgressBar getCaloriesProgressBar() {
        return barCalories;
    }

    public MacroDonutChartPanel getMacroDonutChart() {
        return macroDonutChart;
    }

    public void populateFoodCombo() {
        // Mantenuto per compatibilità architetturale con eventi di aggiornamento DB
    }

    public void preselectFood(FoodItem food) {
        if (food != null) {
            showToast("Alimento selezionato: " + food.name());
        }
    }

    public void showToast(String message) {
        lblFeedback.setText(message);
        lblFeedback.setIcon(IconHelper.getVectorIcon("check", 12, UiTheme.ACCENT_GREEN));
        feedbackRow.setVisible(true);
        if (feedbackTimer != null && feedbackTimer.isRunning()) {
            feedbackTimer.stop();
        }
        feedbackTimer = new Timer(3000, e -> {
            lblFeedback.setText("");
            lblFeedback.setIcon(null);
            feedbackRow.setVisible(false);
        });
        feedbackTimer.setRepeats(false);
        feedbackTimer.start();
    }

    private void handleClearAll() {
        int confirm = JOptionPane.showConfirmDialog(this,
                "Sei sicuro di voler svuotare tutti i pasti registrati in questa giornata?",
                "Conferma Reset Diario", JOptionPane.YES_NO_OPTION);

        if (confirm == JOptionPane.YES_OPTION) {
            diaryService.clearAllMeals();
            showToast("Diario svuotato con successo");
        }
    }

    private void handleExportSummary() {
        String summary = diaryService.exportDailySummary();

        JTextArea ta = new JTextArea(summary);
        ta.setFont(new Font("Monospaced", Font.PLAIN, 12));
        ta.setEditable(false);
        ta.setCaretPosition(0);

        JScrollPane sp = new JScrollPane(ta);
        sp.setPreferredSize(new Dimension(560, 440));

        Object[] options = {"Copia negli Appunti", "Chiudi"};
        int choice = JOptionPane.showOptionDialog(this, sp, "Riepilogo Diario Alimentare",
                JOptionPane.YES_NO_OPTION, JOptionPane.PLAIN_MESSAGE, null, options, options[0]);

        if (choice == 0) {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(summary), null);
            JOptionPane.showMessageDialog(this, "Riepilogo copiato negli appunti!", "Copia Riuscita", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    public void refreshTable() {
        refreshTracker();
    }

    public void refreshTracker() {
        DynamicBudgetReport rep = diaryService.getDynamicBudgetReport();
        DailyDietDiary diary = diaryService.getActiveDiary();
        if (SwingUtilities.isEventDispatchThread()) {
            applyState(diary, rep);
        } else {
            SwingUtilities.invokeLater(() -> applyState(diary, rep));
        }
    }
}

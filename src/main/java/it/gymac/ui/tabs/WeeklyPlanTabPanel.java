package it.gymac.ui.tabs;

import it.gymac.domain.*;
import it.gymac.service.DiaryService;
import it.gymac.ui.ViewNavigator;
import it.gymac.ui.theme.IconHelper;
import it.gymac.ui.theme.UiTheme;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Locale;

/**
 * Scheda 4: Settimana & Calendario Nutrizionale.
 * Funzionalità:
 * 1. Navigazione tra le settimane con selettore a 7 card giornaliere interattive
 * 2. Visualizzazione della media calorica settimanale e aderenza al target
 * 3. Monitoraggio del Salvadanaio Weekend (Cheat Meal Bank) accumulato dal Lunedì al Venerdì
 * 4. Azione rapida 'Copia pasti da Ieri' per abbattere l'attrito quotidiano
 * 5. Reindirizzamento istantaneo al Diario Live per il giorno selezionato
 */
public class WeeklyPlanTabPanel extends JPanel implements DiaryService.DiaryStateListener {

    private final DiaryService diaryService;
    private ViewNavigator navigator;

    private LocalDate currentWeekStart;
    private LocalDate activeSelectedDay;

    // Header Settimana
    private final JLabel lblWeekRange = new JLabel("", JLabel.CENTER);
    private final JButton btnPrevWeek = UiTheme.createPillButton("Settimana Prec.");
    private final JButton btnNextWeek = UiTheme.createPillButton("Settimana Succ.");
    private final JButton btnToday = UiTheme.createSecondaryButton("Oggi");

    // Container 7 Giorni
    private final JPanel daysContainer = new JPanel(new GridLayout(1, 7, UiTheme.SPACE_8, 0));

    // Dashboard Metriche Settimanali (3 Card)
    private final JLabel lblAvgKcal = new JLabel("- kcal / giorno", JLabel.CENTER);
    private final JLabel lblAvgKcalSub = new JLabel("Target: -", JLabel.CENTER);

    private final JLabel lblWeekendBank = new JLabel("0 kcal", JLabel.CENTER);
    private final JLabel lblWeekendBankSub = new JLabel("Risparmiate dal Lun al Ven", JLabel.CENTER);
    private final JButton btnResetBank = UiTheme.createPillButton("Azzera Bank");

    private final JLabel lblAdherence = new JLabel("-", JLabel.CENTER);
    private final JLabel lblAdherenceSub = new JLabel("Giorni in target", JLabel.CENTER);

    // Dettaglio Giorno Selezionato & Azioni (Singola Primary CTA: Apri nel Diario Live)
    private final JLabel lblSelectedDayTitle = new JLabel("Dettagli Giorno");
    private final JLabel lblSelectedDayWater = new JLabel("Idratazione: 0 / 2500 ml");
    private final JButton btnCopyYesterday = UiTheme.createSecondaryButton("Copia pasti da Ieri");
    private final JButton btnOpenInDiary = UiTheme.createPrimaryButton("Apri nel Diario Live ->");
    private final JButton btnClearDay = UiTheme.createSecondaryButton("Svuota Giorno");
    private final JLabel lblToast = new JLabel("", JLabel.LEFT);
    private Timer toastTimer;

    // Tabella sintetica pasti del giorno
    private final DefaultTableModel dayMealsModel;
    private final JTable dayMealsTable;

    private static final DateTimeFormatter FORMATTER_DATE = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ITALIAN);

    public WeeklyPlanTabPanel(DiaryService diaryService, ViewNavigator navigator) {
        this.diaryService = diaryService;
        this.navigator = navigator;

        btnPrevWeek.setIcon(IconHelper.getVectorIcon("arrow_left", UiTheme.SPACE_12, UiTheme.TEXT_MAIN));
        btnNextWeek.setIcon(IconHelper.getVectorIcon("arrow_right", UiTheme.SPACE_12, UiTheme.TEXT_MAIN));
        btnNextWeek.setHorizontalTextPosition(SwingConstants.LEFT);
        btnToday.setIcon(IconHelper.getVectorIcon("calendar", UiTheme.SPACE_12, UiTheme.PRIMARY));

        lblSelectedDayWater.setIcon(IconHelper.getVectorIcon("water", UiTheme.SPACE_12, new Color(2, 132, 199)));
        btnCopyYesterday.setIcon(IconHelper.getVectorIcon("copy", UiTheme.SPACE_12, UiTheme.TEXT_MAIN));
        btnOpenInDiary.setIcon(IconHelper.getVectorIcon("diary", UiTheme.SPACE_12, Color.WHITE));
        btnClearDay.setIcon(IconHelper.getVectorIcon("delete", UiTheme.SPACE_12, UiTheme.TEXT_MUTED));

        this.activeSelectedDay = diaryService.getSelectedDate();
        this.currentWeekStart = activeSelectedDay.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));

        setBackground(UiTheme.BG_APP);
        setLayout(new BorderLayout(UiTheme.SPACE_16, UiTheme.SPACE_16));
        setBorder(new EmptyBorder(0, 0, 0, 0));

        // Tabella pasti
        String[] cols = {"Pasto", "Alimenti", "Kcal", "Proteine", "Carbo", "Grassi"};
        dayMealsModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        dayMealsTable = new JTable(dayMealsModel);
        dayMealsTable.setFont(UiTheme.FONT_REGULAR);
        dayMealsTable.setRowHeight(32);
        dayMealsTable.setShowGrid(false);
        dayMealsTable.setSelectionBackground(new Color(239, 246, 255));
        dayMealsTable.setSelectionForeground(UiTheme.PRIMARY_DARK);

        dayMealsTable.getTableHeader().setFont(UiTheme.FONT_LABEL_BOLD);
        dayMealsTable.getTableHeader().setBackground(new Color(248, 250, 252));
        dayMealsTable.getTableHeader().setForeground(UiTheme.TEXT_MUTED);
        dayMealsTable.getTableHeader().setPreferredSize(new Dimension(0, 32));

        dayMealsTable.getColumnModel().getColumn(0).setPreferredWidth(140);
        dayMealsTable.getColumnModel().getColumn(1).setPreferredWidth(340);
        dayMealsTable.getColumnModel().getColumn(2).setPreferredWidth(80);
        dayMealsTable.getColumnModel().getColumn(3).setPreferredWidth(70);
        dayMealsTable.getColumnModel().getColumn(4).setPreferredWidth(70);
        dayMealsTable.getColumnModel().getColumn(5).setPreferredWidth(70);

        initLayout();
        initListeners();

        diaryService.addStateListener(this);
        refreshView();
    }

    public void setNavigator(ViewNavigator navigator) {
        this.navigator = navigator;
    }

    private void initLayout() {
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(UiTheme.BG_APP);

        // 1. Barra Navigazione Settimana
        JPanel navBar = new JPanel(new BorderLayout(UiTheme.SPACE_12, 0));
        navBar.setBackground(UiTheme.CARD_BG);
        navBar.setBorder(new CompoundBorder(
                new LineBorder(UiTheme.BORDER, 1, true),
                new EmptyBorder(UiTheme.SPACE_8, UiTheme.SPACE_16, UiTheme.SPACE_8, UiTheme.SPACE_16)
        ));

        JPanel leftNav = new JPanel(new FlowLayout(FlowLayout.LEFT, UiTheme.SPACE_8, 0));
        leftNav.setOpaque(false);
        leftNav.add(btnPrevWeek);
        leftNav.add(btnToday);

        lblWeekRange.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblWeekRange.setForeground(UiTheme.TEXT_MAIN);

        JPanel rightNav = new JPanel(new FlowLayout(FlowLayout.RIGHT, UiTheme.SPACE_8, 0));
        rightNav.setOpaque(false);
        rightNav.add(btnNextWeek);

        navBar.add(leftNav, BorderLayout.WEST);
        navBar.add(lblWeekRange, BorderLayout.CENTER);
        navBar.add(rightNav, BorderLayout.EAST);

        content.add(navBar);
        content.add(Box.createVerticalStrut(UiTheme.SPACE_12));

        // 2. Griglia a 7 Card Giornaliere
        daysContainer.setBackground(UiTheme.BG_APP);
        content.add(daysContainer);
        content.add(Box.createVerticalStrut(UiTheme.SPACE_16));

        // 3. Dashboard Metriche Settimanali (3 Card)
        JPanel metricsGrid = new JPanel(new GridLayout(1, 3, UiTheme.SPACE_12, 0));
        metricsGrid.setBackground(UiTheme.BG_APP);

        metricsGrid.add(createMetricCard("Media Settimanale", "flame", lblAvgKcal, lblAvgKcalSub, UiTheme.MACRO_KCAL, null));
        metricsGrid.add(createMetricCard("Salvadanaio Weekend (Bank)", "bank", lblWeekendBank, lblWeekendBankSub, new Color(180, 83, 9), btnResetBank));
        metricsGrid.add(createMetricCard("Aderenza Dieta", "target", lblAdherence, lblAdherenceSub, UiTheme.ACCENT_GREEN, null));

        content.add(metricsGrid);
        content.add(Box.createVerticalStrut(UiTheme.SPACE_16));

        // 4. Sezione Dettagli e Azioni sul Giorno Selezionato
        JPanel dayDetailCard = new JPanel(new BorderLayout(UiTheme.SPACE_8, UiTheme.SPACE_12));
        dayDetailCard.setBackground(UiTheme.CARD_BG);
        dayDetailCard.setBorder(UiTheme.createCardBorder());

        // Header Card Dettaglio
        JPanel dayHeader = new JPanel(new BorderLayout());
        dayHeader.setOpaque(false);

        JPanel dayTitlePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, UiTheme.SPACE_12, 0));
        dayTitlePanel.setOpaque(false);
        lblSelectedDayTitle.setFont(UiTheme.FONT_CARD_TITLE);
        lblSelectedDayTitle.setForeground(UiTheme.TEXT_MAIN);
        dayTitlePanel.add(lblSelectedDayTitle);

        lblSelectedDayWater.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblSelectedDayWater.setForeground(new Color(2, 132, 199));
        dayTitlePanel.add(lblSelectedDayWater);

        dayHeader.add(dayTitlePanel, BorderLayout.WEST);

        // Azioni Giorno
        JPanel dayActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, UiTheme.SPACE_8, 0));
        dayActions.setOpaque(false);
        dayActions.add(lblToast);
        dayActions.add(btnCopyYesterday);
        dayActions.add(btnClearDay);
        dayActions.add(btnOpenInDiary);
        dayHeader.add(dayActions, BorderLayout.EAST);

        dayDetailCard.add(dayHeader, BorderLayout.NORTH);

        // Tabella Pasti
        JPanel tableWrapper = new JPanel(new BorderLayout());
        tableWrapper.setBackground(UiTheme.CARD_BG);
        tableWrapper.setBorder(new LineBorder(UiTheme.BORDER, 1));
        tableWrapper.add(dayMealsTable.getTableHeader(), BorderLayout.NORTH);
        tableWrapper.add(dayMealsTable, BorderLayout.CENTER);

        dayDetailCard.add(tableWrapper, BorderLayout.CENTER);
        content.add(dayDetailCard);

        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.getViewport().setBackground(UiTheme.BG_APP);

        add(scroll, BorderLayout.CENTER);
    }

    private JPanel createMetricCard(String title, String iconName, JLabel mainLabel, JLabel subLabel, Color accent, JButton actionBtn) {
        JPanel card = new JPanel(new BorderLayout(4, 6));
        card.setBackground(UiTheme.CARD_BG);
        card.setBorder(new CompoundBorder(
                BorderFactory.createMatteBorder(3, 0, 0, 0, accent),
                new CompoundBorder(
                        new LineBorder(UiTheme.BORDER, 1, true),
                        new EmptyBorder(10, 14, 10, 14)
                )
        ));

        JLabel t = new JLabel(title);
        t.setFont(UiTheme.FONT_LABEL_BOLD);
        t.setForeground(accent);
        if (iconName != null) {
            t.setIcon(IconHelper.getVectorIcon(iconName, 14, accent));
        }

        mainLabel.setFont(new Font("Segoe UI", Font.BOLD, 17));
        mainLabel.setForeground(UiTheme.TEXT_MAIN);

        subLabel.setFont(UiTheme.FONT_METRIC_SUB);
        subLabel.setForeground(UiTheme.TEXT_MUTED);

        JPanel center = new JPanel();
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        center.setOpaque(false);
        center.add(mainLabel);
        center.add(Box.createVerticalStrut(2));
        center.add(subLabel);

        card.add(t, BorderLayout.NORTH);
        card.add(center, BorderLayout.CENTER);

        if (actionBtn != null) {
            JPanel bPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 4));
            bPanel.setOpaque(false);
            bPanel.add(actionBtn);
            card.add(bPanel, BorderLayout.SOUTH);
        }

        return card;
    }

    private void initListeners() {
        btnPrevWeek.addActionListener(e -> {
            currentWeekStart = currentWeekStart.minusWeeks(1);
            activeSelectedDay = currentWeekStart;
            refreshView();
        });

        btnNextWeek.addActionListener(e -> {
            currentWeekStart = currentWeekStart.plusWeeks(1);
            activeSelectedDay = currentWeekStart;
            refreshView();
        });

        btnToday.addActionListener(e -> {
            LocalDate today = LocalDate.now();
            currentWeekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            activeSelectedDay = today;
            diaryService.setSelectedDate(today);
            refreshView();
        });

        btnCopyYesterday.addActionListener(e -> {
            LocalDate yesterday = activeSelectedDay.minusDays(1);
            boolean ok = diaryService.copyMeals(yesterday, activeSelectedDay);
            if (ok) {
                showToast("Pasti di " + yesterday.getDayOfWeek().name() + " copiati con successo!");
            } else {
                showToast("Nessun pasto registrato per " + yesterday);
            }
            refreshView();
        });

        btnClearDay.addActionListener(e -> {
            int res = JOptionPane.showConfirmDialog(this,
                    "Vuoi svuotare tutti i pasti registrati per " + activeSelectedDay.format(FORMATTER_DATE) + "?",
                    "Svuota Giorno", JOptionPane.YES_NO_OPTION);
            if (res == JOptionPane.YES_OPTION) {
                diaryService.clearDay(activeSelectedDay);
                showToast("Giornata svuotata");
                refreshView();
            }
        });

        btnOpenInDiary.addActionListener(e -> {
            diaryService.setSelectedDate(activeSelectedDay);
            if (navigator != null) {
                navigator.navigateToTab(2);
            }
        });

        btnResetBank.addActionListener(e -> diaryService.resetCheatMealBank());
    }

    public void refreshView() {
        LocalDate weekEnd = currentWeekStart.plusDays(6);
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("d MMM", Locale.ITALIAN);
        lblWeekRange.setText(String.format("Settimana: %s – %s %d",
                currentWeekStart.format(fmt), weekEnd.format(fmt), weekEnd.getYear()));

        List<WeeklyDaySummary> summaries = diaryService.getWeeklySummaries(currentWeekStart);

        // 1. Ricostruisci le 7 card
        daysContainer.removeAll();
        int totalKcal = 0;
        int targetKcal = 0;
        int daysWithTarget = 0;
        int onTrackDays = 0;
        int accumulatedBank = 0;

        for (WeeklyDaySummary s : summaries) {
            boolean isSelected = s.date().equals(activeSelectedDay);
            daysContainer.add(createDayCard(s, isSelected));

            if (s.consumedKcal() > 0) {
                totalKcal += s.consumedKcal();
            }
            if (s.hasTarget()) {
                targetKcal += s.targetKcal();
                daysWithTarget++;
                if (s.consumedKcal() > 0 && s.isOnTrack()) {
                    onTrackDays++;
                }
                // Risparmi dal Lunedì al Venerdì per la banca
                if (s.date().getDayOfWeek().getValue() <= 5 && s.calorieBalance() > 0 && s.consumedKcal() > 0) {
                    accumulatedBank += s.calorieBalance();
                }
            }
        }
        daysContainer.revalidate();
        daysContainer.repaint();

        // 2. Metriche Settimanali
        int avgCons = totalKcal / 7;
        int avgTarget = daysWithTarget > 0 ? targetKcal / daysWithTarget : 0;
        lblAvgKcal.setText(avgCons + " kcal / giorno");
        lblAvgKcalSub.setText(avgTarget > 0 ? "Target medio: " + avgTarget + " kcal" : "Nessun target impostato");

        UserDataState userDataState = diaryService.getUserDataState();
        UserAccount activeAccount = (userDataState != null) ? userDataState.activeUser() : null;
        int totalBank = (activeAccount != null)
                ? activeAccount.cheatMealBankCalories()
                : diaryService.getCheatMealBankCalories();
        int bankedToday = diaryService.getBankedCaloriesForDate(diaryService.getSelectedDate());
        int tomorrowCarryover = diaryService.getTomorrowCarryoverCalories(diaryService.getSelectedDate().plusDays(1));
        lblWeekendBank.setText(totalBank + " kcal");

        if (diaryService.getRolloverStrategy() == RolloverStrategy.WEEKLY_BANK && bankedToday > 0) {
            lblWeekendBankSub.setText("Include +" + bankedToday + " kcal dal deficit di oggi");
            lblWeekendBankSub.setForeground(UiTheme.ACCENT_GREEN);
        } else if (diaryService.getRolloverStrategy() == RolloverStrategy.DISTRIBUTE_REMAINING && tomorrowCarryover > 0) {
            lblWeekendBankSub.setText("Spalma su Domani attivo (+" + tomorrowCarryover + " kcal)");
            lblWeekendBankSub.setForeground(UiTheme.PRIMARY);
        } else if (diaryService.getRolloverStrategy() == RolloverStrategy.STRICT_FIXED) {
            lblWeekendBankSub.setText("Azzera Residuo attivo");
            lblWeekendBankSub.setForeground(UiTheme.TEXT_MUTED);
        } else {
            lblWeekendBankSub.setText(accumulatedBank > 0
                    ? "Deficit settimanale stimato: +" + accumulatedBank + " kcal"
                    : "Risparmiate dal Lun al Ven");
            lblWeekendBankSub.setForeground(UiTheme.TEXT_MUTED);
        }

        if (daysWithTarget > 0) {
            lblAdherence.setText(onTrackDays + " / 7 giorni");
            lblAdherenceSub.setText(onTrackDays >= 5 ? "Ottima aderenza alla dieta" : "Aderenza moderata");
        } else {
            lblAdherence.setText("-");
            lblAdherenceSub.setText("Target non attivo");
        }

        // 3. Aggiorna Dettaglio Giorno Selezionato
        updateSelectedDayTable();
    }

    private JPanel createDayCard(WeeklyDaySummary s, boolean isSelected) {
        JPanel card = new JPanel(new BorderLayout(4, 4));
        card.setBackground(isSelected ? new Color(239, 246, 255) : UiTheme.CARD_BG);
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        Color borderColor = isSelected ? UiTheme.PRIMARY : UiTheme.BORDER;
        int borderWidth = isSelected ? 2 : 1;

        card.setBorder(new CompoundBorder(
                new LineBorder(borderColor, borderWidth, true),
                new EmptyBorder(8, 8, 8, 8)
        ));

        // Intestazione Card: Giorno (es. LUN 24) + eventuale badge OGGI
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);

        JLabel lblDay = new JLabel(s.dayOfWeekLabel().toUpperCase() + " " + s.date().getDayOfMonth());
        lblDay.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblDay.setForeground(isSelected ? UiTheme.PRIMARY : UiTheme.TEXT_MAIN);
        top.add(lblDay, BorderLayout.WEST);

        if (s.isToday()) {
            JLabel badgeToday = new JLabel("OGGI");
            badgeToday.setFont(new Font("Segoe UI", Font.BOLD, 8));
            badgeToday.setForeground(UiTheme.PRIMARY);
            badgeToday.setBackground(UiTheme.PRIMARY_LIGHT);
            badgeToday.setOpaque(true);
            badgeToday.setBorder(new EmptyBorder(1, 4, 1, 4));
            top.add(badgeToday, BorderLayout.EAST);
        }

        // Centro: Calorie e stato
        JPanel center = new JPanel();
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        center.setOpaque(false);

        JLabel lblKcal = new JLabel(s.consumedKcal() + " kcal");
        lblKcal.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblKcal.setForeground(UiTheme.TEXT_MAIN);
        center.add(lblKcal);

        String statusText;
        Color statusColor;
        if (s.consumedKcal() == 0) {
            statusText = "Nessun pasto";
            statusColor = UiTheme.TEXT_MUTED;
        } else if (s.hasTarget()) {
            if (s.isSurplus()) {
                statusText = "+" + Math.abs(s.calorieBalance()) + " kcal";
                statusColor = UiTheme.DANGER_RED;
            } else {
                statusText = "-" + s.calorieBalance() + " kcal";
                statusColor = UiTheme.ACCENT_GREEN;
            }
        } else {
            statusText = s.entriesCount() + " alimenti";
            statusColor = UiTheme.TEXT_MUTED;
        }

        JLabel lblStatus = new JLabel(statusText);
        lblStatus.setFont(new Font("Segoe UI", Font.BOLD, 10));
        lblStatus.setForeground(statusColor);
        center.add(lblStatus);

        card.add(top, BorderLayout.NORTH);
        card.add(center, BorderLayout.CENTER);

        card.setToolTipText("Clicca per selezionare • Doppio click per aprire nel Diario");
        card.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                activeSelectedDay = s.date();
                refreshView();
                if (e.getClickCount() == 2 && navigator != null) {
                    diaryService.setSelectedDate(activeSelectedDay);
                    navigator.navigateToTab(2);
                }
            }
        });

        return card;
    }

    private void updateSelectedDayTable() {
        lblSelectedDayTitle.setText("Pasti Registrati: " + activeSelectedDay.format(FORMATTER_DATE));
        DailyDietDiary diary = diaryService.getDiaryForDate(activeSelectedDay);

        lblSelectedDayWater.setText(String.format("Idratazione: %d / %d ml (%d%%)",
                diary.getWaterConsumedMl(), diary.getWaterTargetMl(), diary.getWaterPercentage()));

        dayMealsModel.setRowCount(0);

        for (MealType mt : MealType.values()) {
            List<MealEntry> entries = diary.getEntriesForMeal(mt);
            NutrientValues nut = diary.getNutrientsForMeal(mt);

            if (!entries.isEmpty()) {
                StringBuilder foodList = new StringBuilder();
                for (int i = 0; i < entries.size(); i++) {
                    MealEntry me = entries.get(i);
                    foodList.append(me.foodItem().name()).append(" (").append(me.formattedPortion()).append(")");
                    if (i < entries.size() - 1) foodList.append(", ");
                }

                dayMealsModel.addRow(new Object[]{
                        mt.getLabel(),
                        foodList.toString(),
                        String.format("%.0f kcal", nut.kcal()),
                        String.format("%.1f g", nut.protein()),
                        String.format("%.1f g", nut.carbs()),
                        String.format("%.1f g", nut.fat())
                });
            } else {
                dayMealsModel.addRow(new Object[]{
                        mt.getLabel(),
                        "(Vuoto)",
                        "0 kcal",
                        "0.0 g",
                        "0.0 g",
                        "0.0 g"
                });
            }
        }
    }

    private void showToast(String message) {
        lblToast.setText(message);
        lblToast.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lblToast.setForeground(UiTheme.ACCENT_GREEN);

        if (toastTimer != null && toastTimer.isRunning()) {
            toastTimer.stop();
        }
        toastTimer = new Timer(3000, e -> lblToast.setText(""));
        toastTimer.setRepeats(false);
        toastTimer.start();
    }

    public String getWeekendBankText() {
        return lblWeekendBank.getText();
    }

    public String getWeekendBankSubText() {
        return lblWeekendBankSub.getText();
    }

    @Override
    public void onDiaryStateChanged(DailyDietDiary diary, DynamicBudgetReport report) {
        if (SwingUtilities.isEventDispatchThread()) {
            refreshView();
        } else {
            SwingUtilities.invokeLater(this::refreshView);
        }
    }
}

package it.gymac.ui.tabs;

import it.gymac.domain.*;
import it.gymac.matematica.BmrFormula;
import it.gymac.matematica.KatchMcArdleFormula;
import it.gymac.service.NutritionService;
import it.gymac.service.UserProfileValidator;
import it.gymac.service.ValidationResult;
import it.gymac.ui.ViewNavigator;
import it.gymac.ui.components.CardPanel;
import it.gymac.ui.components.ValidatedTextField;
import it.gymac.ui.theme.IconHelper;
import it.gymac.ui.theme.UiTheme;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

/**
 * Scheda 1: Compilazione Utente di Riferimento, Calcolo Biometrico (BMR / TDEE) e Macronutrienti.
 * <p>
 * Permette di creare, selezionare e aggiornare più profili utente di riferimento;
 * l'utente selezionato viene propagato alle schede successive (Catalogo, Diario, Piano Settimanale)
 * e persistito in tempo reale su {@code user_data.json}.
 */
public class CalculatorTabPanel extends JPanel {

    private record UserChoice(String id, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    private final NutritionService nutritionService;
    private ViewNavigator navigator;
    private final Map<ActivityLevel, JButton> activityButtons = new HashMap<>();

    // Gestione Utente di Riferimento
    private final JComboBox<UserChoice> cmbReferenceUser = new JComboBox<>();
    private final JButton btnNewUser = UiTheme.createPillButton("+ Nuovo Utente");
    private final JButton btnDeleteUser = UiTheme.createPillButton("Elimina");
    private final JLabel lblUserModeHint = new JLabel(" ");
    private boolean syncingUserCombo = false;
    private boolean creatingNewUser = false;
    private String activeUserId = UserAccount.DEFAULT_USER_ID;

    // Campi Input con validazione inline dedicata
    private final ValidatedTextField fldDisplayName = new ValidatedTextField(
            "Nome utente di riferimento", UserAccount.DEFAULT_USER_NAME, "es. Marco Rossi");
    private final ValidatedTextField fldHeight = new ValidatedTextField("Altezza (cm)", "175", "es. 175");
    private final ValidatedTextField fldWeight = new ValidatedTextField("Peso corporeo (kg)", "72", "es. 72.5");
    private final ValidatedTextField fldAge = new ValidatedTextField("Età (anni)", "28", "es. 28");
    private final ValidatedTextField fldBodyFat = new ValidatedTextField("Massa Grassa (%)", "", "es. 15.0");

    private final JComboBox<Gender> cmbGender = new JComboBox<>(Gender.values());
    private final JComboBox<FitnessGoal> cmbGoal = new JComboBox<>(FitnessGoal.values());
    private final JComboBox<BmrFormulaType> cmbFormula = new JComboBox<>(BmrFormulaType.values());

    private final JPanel formGrid = new JPanel(new GridBagLayout());
    private final JPanel bodyFatSection = new JPanel(new GridBagLayout());
    private final JLabel lblLeanMassEstimate = new JLabel("Formula Katch-McArdle: BMR = 370 + (21.6 × Massa Magra)");

    private ActivityLevel selectedActivity = ActivityLevel.MODERATAMENTE_ATTIVO;

    // Pulsanti Attività con Icone ad alta definizione scalate
    private final JButton btnSedentario = createActivityButton(ActivityLevel.SEDENTARIO, "sedentario.png", "Sedentario", "x1.2");
    private final JButton btnLeggermente = createActivityButton(ActivityLevel.LEGGERMENTE_ATTIVO, "leggermente_attivo.png", "Leggero", "x1.375");
    private final JButton btnModeratamente = createActivityButton(ActivityLevel.MODERATAMENTE_ATTIVO, "moderatamente_attivo.png", "Moderato", "x1.55");
    private final JButton btnMolto = createActivityButton(ActivityLevel.MOLTO_ATTIVO, "molto_attivo.png", "Attivo", "x1.725");
    private final JButton btnEstremamente = createActivityButton(ActivityLevel.ESTREMAMENTE_ATTIVO, "estremamente_attivo.png", "Intenso", "x1.9");

    private final JLabel lblSelectedActivity = new JLabel("Attività: Moderatamente attivo (x1.55)", JLabel.CENTER);

    // Risultati Metriche
    private final JLabel lblBmrValue = new JLabel("- kcal", JLabel.CENTER);
    private final JLabel lblTdeeValue = new JLabel("- kcal", JLabel.CENTER);
    private final JLabel lblTargetValue = new JLabel("- kcal", JLabel.CENTER);

    // Risultati Macronutrienti
    private final JLabel lblProteinGrams = new JLabel("- g", JLabel.RIGHT);
    private final JLabel lblProteinKcal = new JLabel("- kcal (- %)", JLabel.RIGHT);
    private final JLabel lblCarbGrams = new JLabel("- g", JLabel.RIGHT);
    private final JLabel lblCarbKcal = new JLabel("- kcal (- %)", JLabel.RIGHT);
    private final JLabel lblFatGrams = new JLabel("- g", JLabel.RIGHT);
    private final JLabel lblFatKcal = new JLabel("- kcal (- %)", JLabel.RIGHT);

    private final JProgressBar barProteinRatio = createMiniBar(UiTheme.MACRO_PROTEIN);
    private final JProgressBar barCarbRatio = createMiniBar(UiTheme.MACRO_CARBS);
    private final JProgressBar barFatRatio = createMiniBar(UiTheme.MACRO_FAT);

    // Singola Primary CTA + Azioni Secondarie ordinate per importanza
    private final JButton btnCalculate = UiTheme.createPrimaryButton("Calcola TDEE e Salva Profilo");
    private final JButton btnReset = UiTheme.createSecondaryButton("Ripristina");
    private final JButton btnSetTarget = UiTheme.createOutlineAccentButton("Applica Target al Diario ->");
    private final JButton btnGoToCatalog = UiTheme.createSecondaryButton("Esplora Database Alimenti");

    private NutritionPlan lastCalculatedPlan;

    public CalculatorTabPanel(NutritionService nutritionService, ViewNavigator navigator) {
        this.nutritionService = nutritionService;
        this.navigator = navigator;

        setBackground(UiTheme.BG_APP);

        btnCalculate.setIcon(IconHelper.getVectorIcon("bolt", UiTheme.SPACE_16, Color.WHITE));
        btnReset.setIcon(IconHelper.getVectorIcon("clear", UiTheme.SPACE_12, UiTheme.TEXT_MUTED));
        btnSetTarget.setIcon(IconHelper.getVectorIcon("target", UiTheme.SPACE_12, UiTheme.PRIMARY_DARK));
        btnGoToCatalog.setIcon(IconHelper.getVectorIcon("food", UiTheme.SPACE_12, UiTheme.TEXT_MAIN));
        btnDeleteUser.setIcon(IconHelper.getVectorIcon("delete", UiTheme.SPACE_12, UiTheme.DANGER_RED));
        btnDeleteUser.setForeground(UiTheme.DANGER_RED);

        initLayout();
        initListeners();
        updateActivitySelection(ActivityLevel.MODERATAMENTE_ATTIVO);

        // Anteprima iniziale pre-popolata senza sovrascrivere user_data.json
        calculatePlan(false);
    }

    public void setNavigator(ViewNavigator navigator) {
        this.navigator = navigator;
    }

    private void initLayout() {
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(0, 0, 0, 0));

        JPanel mainContent = new JPanel(new GridBagLayout());
        mainContent.setBackground(UiTheme.BG_APP);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weighty = 1.0;

        // Colonna Sinistra (Utente + Form biometrico + Attività + Singola Primary CTA)
        gbc.gridx = 0;
        gbc.weightx = 0.54;
        JPanel leftPanel = new JPanel();
        leftPanel.setLayout(new BoxLayout(leftPanel, BoxLayout.Y_AXIS));
        leftPanel.setBackground(UiTheme.BG_APP);

        leftPanel.add(buildFormCard());
        leftPanel.add(Box.createVerticalStrut(UiTheme.SPACE_16));
        leftPanel.add(buildActivityCard());
        leftPanel.add(Box.createVerticalStrut(UiTheme.SPACE_16));
        leftPanel.add(buildActionButtonsPanel());

        mainContent.add(leftPanel, gbc);

        // Separazione macro da 24px tra le due colonne
        gbc.gridx = 1;
        gbc.weightx = 0.0;
        mainContent.add(Box.createHorizontalStrut(UiTheme.SPACE_24), gbc);

        // Colonna Destra (Card Risultati & Macronutrienti)
        gbc.gridx = 2;
        gbc.weightx = 0.46;
        JPanel rightPanel = new JPanel(new BorderLayout());
        rightPanel.setBackground(UiTheme.BG_APP);
        rightPanel.add(buildResultsCard(), BorderLayout.NORTH);

        mainContent.add(rightPanel, gbc);

        add(mainContent, BorderLayout.CENTER);
    }

    private JPanel buildFormCard() {
        CardPanel card = new CardPanel(
                "1. Utente di Riferimento & Parametri Biometrici",
                "Seleziona un utente salvato o compilane uno nuovo: sarà attivo anche per Diario e Piano Settimanale.",
                UiTheme.SPACE_16
        );

        JPanel container = new JPanel();
        container.setLayout(new BoxLayout(container, BoxLayout.Y_AXIS));
        container.setOpaque(false);

        // Barra selezione/creazione Utente di Riferimento
        JPanel userBar = new JPanel(new BorderLayout(UiTheme.SPACE_8, UiTheme.SPACE_4));
        userBar.setBackground(UiTheme.BG_APP);
        userBar.setBorder(new CompoundBorder(
                new LineBorder(UiTheme.BORDER, 1, true),
                new EmptyBorder(UiTheme.SPACE_8, UiTheme.SPACE_12, UiTheme.SPACE_8, UiTheme.SPACE_12)
        ));

        JPanel userLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, UiTheme.SPACE_8, 0));
        userLeft.setOpaque(false);
        JLabel lblRefUser = new JLabel("Utente attivo:");
        lblRefUser.setFont(UiTheme.FONT_LABEL_BOLD);
        lblRefUser.setForeground(UiTheme.PRIMARY_DARK);
        UiTheme.applyFieldStyle(cmbReferenceUser);
        cmbReferenceUser.setPreferredSize(new Dimension(224, 32));
        userLeft.add(lblRefUser);
        userLeft.add(cmbReferenceUser);

        JPanel userRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, UiTheme.SPACE_8, 0));
        userRight.setOpaque(false);
        userRight.add(btnNewUser);
        userRight.add(btnDeleteUser);

        lblUserModeHint.setFont(UiTheme.FONT_METRIC_SUB);
        lblUserModeHint.setForeground(UiTheme.PRIMARY);

        userBar.add(userLeft, BorderLayout.WEST);
        userBar.add(userRight, BorderLayout.EAST);
        userBar.add(lblUserModeHint, BorderLayout.SOUTH);

        container.add(userBar);
        container.add(Box.createVerticalStrut(UiTheme.SPACE_12));

        // Griglia Form Biometrico
        formGrid.setOpaque(false);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        gbc.weightx = 1.0;

        // Riga 0: Nome Utente di Riferimento (3 colonne)
        gbc.gridy = 0;
        gbc.gridx = 0;
        gbc.gridwidth = 3;
        gbc.insets = new Insets(0, 0, UiTheme.SPACE_8, 0);
        formGrid.add(fldDisplayName, gbc);

        // Riga 1: Altezza, Peso, Età (con spazio inline per errori sotto ciascun campo)
        gbc.gridwidth = 1;
        gbc.gridy = 1;
        gbc.gridx = 0;
        gbc.insets = new Insets(0, 0, UiTheme.SPACE_8, UiTheme.SPACE_12);
        formGrid.add(fldHeight, gbc);

        gbc.gridx = 1;
        gbc.insets = new Insets(0, 0, UiTheme.SPACE_8, UiTheme.SPACE_12);
        formGrid.add(fldWeight, gbc);

        gbc.gridx = 2;
        gbc.insets = new Insets(0, 0, UiTheme.SPACE_8, 0);
        formGrid.add(fldAge, gbc);

        // Riga 2: Selettori coerenti (Genere, Obiettivo con WELLNESS, Formula BMR con Katch-McArdle)
        UiTheme.applyFieldStyle(cmbGender);
        UiTheme.applyFieldStyle(cmbGoal);
        UiTheme.applyFieldStyle(cmbFormula);
        cmbGoal.setToolTipText(FitnessGoal.CUTTING.getDescription());
        cmbFormula.setToolTipText("Seleziona la formula BMR; scegli Katch-McArdle se conosci la tua % di massa grassa");

        gbc.gridy = 2;
        gbc.gridx = 0;
        gbc.insets = new Insets(UiTheme.SPACE_8, 0, 0, UiTheme.SPACE_12);
        formGrid.add(createLabeledSelector("Genere biologico", cmbGender), gbc);

        gbc.gridx = 1;
        gbc.insets = new Insets(UiTheme.SPACE_8, 0, 0, UiTheme.SPACE_12);
        formGrid.add(createLabeledSelector("Obiettivo nutrizionale", cmbGoal), gbc);

        gbc.gridx = 2;
        gbc.insets = new Insets(UiTheme.SPACE_8, 0, 0, 0);
        formGrid.add(createLabeledSelector("Formula BMR", cmbFormula), gbc);

        // Riga 3: Progressive Disclosure per Massa Grassa (%) - nascosto di default
        buildBodyFatSection();
        gbc.gridy = 3;
        gbc.gridx = 0;
        gbc.gridwidth = 3;
        gbc.insets = new Insets(0, 0, 0, 0);
        formGrid.add(bodyFatSection, gbc);

        container.add(formGrid);
        card.setContent(container);
        return card;
    }

    private void buildBodyFatSection() {
        bodyFatSection.setOpaque(false);
        bodyFatSection.setBorder(new EmptyBorder(UiTheme.SPACE_12, 0, 0, 0));
        bodyFatSection.setVisible(false);
        fldBodyFat.setVisible(false);

        GridBagConstraints g = new GridBagConstraints();
        g.gridy = 0;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.anchor = GridBagConstraints.NORTHWEST;

        g.gridx = 0;
        g.gridwidth = 1;
        g.weightx = 0.34;
        g.insets = new Insets(0, 0, 0, UiTheme.SPACE_12);
        bodyFatSection.add(fldBodyFat, g);

        JPanel infoBanner = new JPanel(new BorderLayout(UiTheme.SPACE_8, UiTheme.SPACE_4));
        infoBanner.setBackground(UiTheme.PRIMARY_LIGHT);
        infoBanner.setBorder(new CompoundBorder(
                new LineBorder(UiTheme.PRIMARY_BORDER, 1, true),
                new EmptyBorder(UiTheme.SPACE_8, UiTheme.SPACE_12, UiTheme.SPACE_8, UiTheme.SPACE_12)
        ));

        lblLeanMassEstimate.setFont(UiTheme.FONT_LABEL_BOLD);
        lblLeanMassEstimate.setForeground(UiTheme.PRIMARY_DARK);
        lblLeanMassEstimate.setIcon(IconHelper.getVectorIcon("info", UiTheme.SPACE_12, UiTheme.PRIMARY));

        JLabel lblBodyFatTip = new JLabel("Campo obbligatorio per Katch-McArdle (intervallo valido: 2% - 70%).");
        lblBodyFatTip.setFont(UiTheme.FONT_METRIC_SUB);
        lblBodyFatTip.setForeground(UiTheme.TEXT_MUTED);

        infoBanner.add(lblLeanMassEstimate, BorderLayout.NORTH);
        infoBanner.add(lblBodyFatTip, BorderLayout.SOUTH);

        g.gridx = 1;
        g.gridwidth = 2;
        g.weightx = 0.66;
        g.insets = new Insets(UiTheme.SPACE_20, 0, 0, 0);
        bodyFatSection.add(infoBanner, g);
    }

    private JPanel createLabeledSelector(String labelText, JComponent selector) {
        JPanel box = new JPanel(new GridBagLayout());
        box.setOpaque(false);

        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.weightx = 1.0;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.anchor = GridBagConstraints.WEST;

        JLabel lbl = new JLabel(labelText);
        lbl.setFont(UiTheme.FONT_LABEL_BOLD);
        lbl.setForeground(UiTheme.TEXT_MAIN);
        g.gridy = 0;
        g.insets = new Insets(0, 0, UiTheme.SPACE_4, 0);
        box.add(lbl, g);

        selector.setPreferredSize(new Dimension(160, 36));
        g.gridy = 1;
        g.insets = new Insets(0, 0, 0, 0);
        box.add(selector, g);

        return box;
    }

    private JPanel buildActivityCard() {
        CardPanel card = new CardPanel(
                "2. Livello di Attività Fisica Settimanale",
                "Seleziona il moltiplicatore più aderente al tuo stile di vita e allenamenti.",
                UiTheme.SPACE_16
        );

        JPanel body = new JPanel(new BorderLayout(UiTheme.SPACE_8, UiTheme.SPACE_12));
        body.setOpaque(false);

        JPanel grid = new JPanel(new GridLayout(1, 5, UiTheme.SPACE_8, UiTheme.SPACE_8));
        grid.setOpaque(false);

        grid.add(btnSedentario);
        grid.add(btnLeggermente);
        grid.add(btnModeratamente);
        grid.add(btnMolto);
        grid.add(btnEstremamente);

        lblSelectedActivity.setFont(UiTheme.FONT_LABEL_BOLD);
        lblSelectedActivity.setForeground(UiTheme.PRIMARY_DARK);

        body.add(grid, BorderLayout.CENTER);
        body.add(lblSelectedActivity, BorderLayout.SOUTH);

        card.setContent(body);
        return card;
    }

    private JPanel buildActionButtonsPanel() {
        JPanel panel = new JPanel(new BorderLayout(UiTheme.SPACE_12, 0));
        panel.setBackground(UiTheme.BG_APP);

        // Unica Primary Call to Action visivamente dominante nella schermata
        btnCalculate.setPreferredSize(new Dimension(0, 44));
        panel.add(btnCalculate, BorderLayout.CENTER);

        // Azione secondaria discreta
        btnReset.setPreferredSize(new Dimension(132, 44));
        panel.add(btnReset, BorderLayout.EAST);

        return panel;
    }

    private JPanel buildResultsCard() {
        CardPanel card = new CardPanel(
                "3. Fabbisogno Energetico & Macronutrienti",
                "Riepilogo calorico giornaliero e ripartizione consigliata.",
                UiTheme.SPACE_16
        );

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setOpaque(false);

        JPanel metricsPanel = new JPanel(new GridLayout(1, 3, UiTheme.SPACE_8, UiTheme.SPACE_8));
        metricsPanel.setOpaque(false);
        metricsPanel.add(createMetricSubcard("BMR", lblBmrValue, "Metabolismo Base", UiTheme.TEXT_MAIN));
        metricsPanel.add(createMetricSubcard("TDEE", lblTdeeValue, "Mantenimento", UiTheme.TEXT_MAIN));
        metricsPanel.add(createMetricSubcard("TARGET", lblTargetValue, "Obiettivo", UiTheme.PRIMARY));

        body.add(metricsPanel);
        body.add(Box.createVerticalStrut(UiTheme.SPACE_16));

        JLabel macroTitle = new JLabel("Distribuzione Macronutrienti Consigliata");
        macroTitle.setFont(UiTheme.FONT_LABEL_BOLD);
        macroTitle.setForeground(UiTheme.TEXT_MAIN);
        macroTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(macroTitle);
        body.add(Box.createVerticalStrut(UiTheme.SPACE_8));

        JPanel macrosPanel = new JPanel(new GridLayout(3, 1, 0, UiTheme.SPACE_8));
        macrosPanel.setOpaque(false);
        macrosPanel.add(createMacroRow("Proteine (4 kcal/g)", lblProteinGrams, lblProteinKcal, barProteinRatio, UiTheme.MACRO_PROTEIN));
        macrosPanel.add(createMacroRow("Carboidrati (4 kcal/g)", lblCarbGrams, lblCarbKcal, barCarbRatio, UiTheme.MACRO_CARBS));
        macrosPanel.add(createMacroRow("Grassi (9 kcal/g)", lblFatGrams, lblFatKcal, barFatRatio, UiTheme.MACRO_FAT));

        body.add(macrosPanel);
        body.add(Box.createVerticalStrut(UiTheme.SPACE_24));

        JPanel nextSteps = new JPanel(new GridLayout(2, 1, 0, UiTheme.SPACE_8));
        nextSteps.setOpaque(false);

        btnSetTarget.setPreferredSize(new Dimension(0, 40));
        btnGoToCatalog.setPreferredSize(new Dimension(0, 36));
        nextSteps.add(btnSetTarget);
        nextSteps.add(btnGoToCatalog);

        body.add(nextSteps);

        card.setContent(body);
        return card;
    }

    private JPanel createMetricSubcard(String title, JLabel valueLabel, String subtitle, Color valueColor) {
        JPanel sub = new JPanel();
        sub.setLayout(new BoxLayout(sub, BoxLayout.Y_AXIS));
        sub.setBackground(UiTheme.BG_APP);
        sub.setBorder(new CompoundBorder(
                new LineBorder(UiTheme.BORDER, 1, true),
                new EmptyBorder(UiTheme.SPACE_12, UiTheme.SPACE_8, UiTheme.SPACE_12, UiTheme.SPACE_8)
        ));

        JLabel t = new JLabel(title, JLabel.CENTER);
        t.setAlignmentX(Component.CENTER_ALIGNMENT);
        t.setFont(new Font("Segoe UI", Font.BOLD, 11));
        t.setForeground(UiTheme.TEXT_MUTED);

        valueLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        valueLabel.setFont(UiTheme.FONT_METRIC);
        valueLabel.setForeground(valueColor);

        JLabel subT = new JLabel(subtitle, JLabel.CENTER);
        subT.setAlignmentX(Component.CENTER_ALIGNMENT);
        subT.setFont(UiTheme.FONT_METRIC_SUB);
        subT.setForeground(UiTheme.TEXT_MUTED);

        sub.add(t);
        sub.add(Box.createVerticalStrut(UiTheme.SPACE_4));
        sub.add(valueLabel);
        sub.add(Box.createVerticalStrut(UiTheme.SPACE_4));
        sub.add(subT);

        return sub;
    }

    private JPanel createMacroRow(String name, JLabel gramsLabel, JLabel kcalLabel, JProgressBar bar, Color accentColor) {
        JPanel row = new JPanel(new BorderLayout(UiTheme.SPACE_8, UiTheme.SPACE_4));
        row.setBackground(UiTheme.BG_APP);
        row.setBorder(new CompoundBorder(
                BorderFactory.createMatteBorder(0, UiTheme.SPACE_4, 0, 0, accentColor),
                new EmptyBorder(UiTheme.SPACE_8, UiTheme.SPACE_12, UiTheme.SPACE_8, UiTheme.SPACE_12)
        ));

        JPanel left = new JPanel(new BorderLayout(0, UiTheme.SPACE_4));
        left.setOpaque(false);
        JLabel nameLabel = new JLabel(name);
        nameLabel.setFont(UiTheme.FONT_LABEL_BOLD);
        nameLabel.setForeground(UiTheme.TEXT_MAIN);
        left.add(nameLabel, BorderLayout.NORTH);
        left.add(bar, BorderLayout.SOUTH);

        JPanel right = new JPanel(new GridLayout(2, 1));
        right.setOpaque(false);

        gramsLabel.setFont(new Font("Segoe UI", Font.BOLD, 15));
        gramsLabel.setForeground(accentColor);

        kcalLabel.setFont(UiTheme.FONT_METRIC_SUB);
        kcalLabel.setForeground(UiTheme.TEXT_MUTED);

        right.add(gramsLabel);
        right.add(kcalLabel);

        row.add(left, BorderLayout.CENTER);
        row.add(right, BorderLayout.EAST);

        return row;
    }

    private JProgressBar createMiniBar(Color color) {
        JProgressBar bar = new JProgressBar(0, 100);
        bar.setValue(33);
        bar.setUI(new UiTheme.ModernProgressBarUI(color, UiTheme.BORDER, UiTheme.SPACE_4));
        bar.setPreferredSize(new Dimension(140, UiTheme.SPACE_8));
        bar.setBorder(null);
        return bar;
    }

    private JButton createActivityButton(ActivityLevel level, String iconName, String shortTitle, String multiplier) {
        ImageIcon icon = IconHelper.loadScaledIcon(iconName, 36, 36);

        JButton btn = new JButton(icon);
        btn.setText("<html><center><b>" + shortTitle + "</b><br><font color='#64748B' size='2'>" + multiplier + "</font></center></html>");
        btn.setVerticalTextPosition(SwingConstants.BOTTOM);
        btn.setHorizontalTextPosition(SwingConstants.CENTER);
        btn.setIconTextGap(UiTheme.SPACE_4);

        btn.setToolTipText("<html><b>" + level.getLabel() + "</b> (" + multiplier + ")<br>" + level.getDescription() + "</html>");
        btn.setPreferredSize(new Dimension(88, 84));
        btn.setBackground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setFont(new Font("Segoe UI", Font.PLAIN, 11));

        activityButtons.put(level, btn);
        return btn;
    }

    private void initListeners() {
        for (Map.Entry<ActivityLevel, JButton> entry : activityButtons.entrySet()) {
            ActivityLevel level = entry.getKey();
            entry.getValue().addActionListener(e -> updateActivitySelection(level));
        }

        cmbReferenceUser.addActionListener(e -> {
            if (syncingUserCombo) {
                return;
            }
            UserChoice chosen = (UserChoice) cmbReferenceUser.getSelectedItem();
            if (chosen != null && navigator != null) {
                setNewUserMode(false);
                navigator.onReferenceUserSelected(chosen.id());
            }
        });

        btnNewUser.addActionListener(e -> {
            if (creatingNewUser) {
                setNewUserMode(false);
                if (navigator != null) {
                    navigator.onReferenceUserSelected(activeUserId);
                }
            } else {
                enterNewUserCreationMode();
            }
        });

        btnDeleteUser.addActionListener(e -> {
            if (navigator == null || cmbReferenceUser.getItemCount() <= 1) {
                return;
            }
            UserChoice chosen = (UserChoice) cmbReferenceUser.getSelectedItem();
            if (chosen == null) {
                return;
            }
            int confirm = JOptionPane.showConfirmDialog(
                    this,
                    "Vuoi eliminare il profilo e il diario di '" + chosen.label() + "'?",
                    "Elimina Utente di Riferimento",
                    JOptionPane.YES_NO_OPTION
            );
            if (confirm == JOptionPane.YES_OPTION) {
                navigator.onDeleteReferenceUser(chosen.id());
            }
        });

        // Validazione inline immediata sui campi delegata a UserProfileValidator
        attachInlineValidator(fldDisplayName, UserProfileValidator::validateDisplayName);
        attachInlineValidator(fldHeight, UserProfileValidator::validateHeightRaw);
        attachInlineValidator(fldWeight, weightText -> {
            updateLeanMassPreview();
            return UserProfileValidator.validateWeightRaw(weightText);
        });
        attachInlineValidator(fldAge, UserProfileValidator::validateAgeRaw);
        attachInlineValidator(fldBodyFat, bodyFatText -> {
            updateLeanMassPreview();
            return isKatchMcArdleSelected() ? UserProfileValidator.validateBodyFatRaw(bodyFatText) : null;
        });

        cmbFormula.addActionListener(e -> handleFormulaChanged());
        cmbGoal.addActionListener(e -> {
            FitnessGoal goal = (FitnessGoal) cmbGoal.getSelectedItem();
            if (goal != null) {
                cmbGoal.setToolTipText(goal.getDescription());
            }
        });

        btnCalculate.addActionListener(e -> calculatePlan(true));

        btnSetTarget.addActionListener(e -> {
            if (calculatePlan(true) && lastCalculatedPlan != null && navigator != null) {
                navigator.applyTargetPlanAndNavigateToDiary(lastCalculatedPlan);
            }
        });

        btnGoToCatalog.addActionListener(e -> {
            if (navigator != null) {
                navigator.navigateToTab(1);
            }
        });

        btnReset.addActionListener(e -> resetForm());
    }

    private BmrFormulaType getSelectedFormulaType() {
        BmrFormulaType selected = (BmrFormulaType) cmbFormula.getSelectedItem();
        return (selected != null) ? selected : BmrFormulaType.MIFFLIN_ST_JEOR;
    }

    private boolean isKatchMcArdleSelected() {
        return getSelectedFormulaType().isBodyFatRequired();
    }

    private void handleFormulaChanged() {
        syncBodyFatSection(true);
    }

    /**
     * Implementa la Progressive Disclosure sul campo Massa Grassa (%):
     * visibile con anteprima Massa Magra solo per Katch-McArdle, nascosto e svuotato per le altre formule.
     */
    private void syncBodyFatSection(boolean resetInvalidIfAppearing) {
        boolean showBodyFat = isKatchMcArdleSelected();
        if (showBodyFat) {
            bodyFatSection.setVisible(true);
            fldBodyFat.setVisible(true);
            if (resetInvalidIfAppearing && fldBodyFat.getText().trim().isEmpty()) {
                fldBodyFat.clearError();
            }
            cmbFormula.setToolTipText("Katch-McArdle: BMR = 370 + (21.6 × Massa Magra in kg)");
            updateLeanMassPreview();
        } else {
            bodyFatSection.setVisible(false);
            fldBodyFat.setVisible(false);
            fldBodyFat.setText("");
            fldBodyFat.clearError();
            cmbFormula.setToolTipText("Seleziona la formula BMR; scegli Katch-McArdle se conosci la tua % di massa grassa");
        }
        formGrid.revalidate();
        formGrid.repaint();
        revalidate();
        repaint();
    }

    private void updateLeanMassPreview() {
        if (!isKatchMcArdleSelected()) {
            return;
        }
        String errW = UserProfileValidator.validateWeightRaw(fldWeight.getText());
        String errBf = UserProfileValidator.validateBodyFatRaw(fldBodyFat.getText());
        if (errW == null && errBf == null) {
            double weight = Double.parseDouble(fldWeight.getText().trim().replace(',', '.'));
            double bf = Double.parseDouble(fldBodyFat.getText().trim().replace(',', '.'));
            double lbm = KatchMcArdleFormula.calculateLeanBodyMassKg(weight, bf);
            lblLeanMassEstimate.setText(String.format(Locale.ROOT,
                    "Massa Magra stimata: %.1f kg (su %.1f kg totali al %.1f%% BF)", lbm, weight, bf));
        } else {
            lblLeanMassEstimate.setText("Formula Katch-McArdle: BMR = 370 + (21.6 × Massa Magra)");
        }
    }

    private void enterNewUserCreationMode() {
        setNewUserMode(true);
        fldDisplayName.setText("");
        fldDisplayName.clearError();
        fldHeight.setText("");
        fldWeight.setText("");
        fldAge.setText("");
        fldHeight.clearError();
        fldWeight.clearError();
        fldAge.clearError();

        cmbGender.setSelectedItem(Gender.MALE);
        cmbGoal.setSelectedItem(FitnessGoal.MAINTENANCE);
        cmbFormula.setSelectedItem(BmrFormulaType.MIFFLIN_ST_JEOR);
        syncBodyFatSection(false);
        updateActivitySelection(ActivityLevel.MODERATAMENTE_ATTIVO);
        clearResultsDisplay();

        SwingUtilities.invokeLater(() -> fldDisplayName.getTextField().requestFocusInWindow());
    }

    private void setNewUserMode(boolean active) {
        this.creatingNewUser = active;
        if (active) {
            btnNewUser.setText("Annulla");
            btnDeleteUser.setEnabled(false);
            lblUserModeHint.setText("Modalità nuovo utente: compila nome e parametri, poi premi \"Calcola TDEE e Salva Profilo\".");
        } else {
            btnNewUser.setText("+ Nuovo Utente");
            btnDeleteUser.setEnabled(cmbReferenceUser.getItemCount() > 1);
            lblUserModeHint.setText(" ");
        }
    }

    private void attachInlineValidator(ValidatedTextField field, Function<String, String> validatorFn) {
        JTextField tf = field.getTextField();
        Runnable validateNow = () -> {
            String err = validatorFn.apply(field.getText());
            field.setError(err);
        };

        tf.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { validateNow.run(); }
            @Override public void removeUpdate(DocumentEvent e) { validateNow.run(); }
            @Override public void changedUpdate(DocumentEvent e) { validateNow.run(); }
        });

        tf.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                validateNow.run();
            }
        });
    }

    private void resetForm() {
        fldHeight.setText("");
        fldWeight.setText("");
        fldAge.setText("");
        fldHeight.clearError();
        fldWeight.clearError();
        fldAge.clearError();

        cmbGender.setSelectedItem(Gender.MALE);
        cmbGoal.setSelectedItem(FitnessGoal.MAINTENANCE);
        cmbFormula.setSelectedItem(BmrFormulaType.MIFFLIN_ST_JEOR);
        syncBodyFatSection(false);
        updateActivitySelection(ActivityLevel.MODERATAMENTE_ATTIVO);

        clearResultsDisplay();
        if (navigator != null) {
            navigator.onCalculatorReset();
        }
    }

    private void clearResultsDisplay() {
        lblBmrValue.setText("- kcal");
        lblTdeeValue.setText("- kcal");
        lblTargetValue.setText("- kcal");
        lblProteinGrams.setText("- g");
        lblProteinKcal.setText("- kcal (- %)");
        lblCarbGrams.setText("- g");
        lblCarbKcal.setText("- kcal (- %)");
        lblFatGrams.setText("- g");
        lblFatKcal.setText("- kcal (- %)");
        barProteinRatio.setValue(0);
        barCarbRatio.setValue(0);
        barFatRatio.setValue(0);

        lastCalculatedPlan = null;
        btnSetTarget.setEnabled(false);
    }

    private void updateActivitySelection(ActivityLevel level) {
        ActivityLevel resolved = (level != null) ? level : ActivityLevel.MODERATAMENTE_ATTIVO;
        this.selectedActivity = resolved;
        lblSelectedActivity.setText("Attività selezionata: " + resolved.getLabel() + " (x" + resolved.getMultiplier() + ")");

        for (Map.Entry<ActivityLevel, JButton> entry : activityButtons.entrySet()) {
            JButton btn = entry.getValue();
            if (entry.getKey() == resolved) {
                btn.setBorder(new CompoundBorder(
                        new LineBorder(UiTheme.PRIMARY, 2, true),
                        new EmptyBorder(UiTheme.SPACE_4, UiTheme.SPACE_4, UiTheme.SPACE_4, UiTheme.SPACE_4)
                ));
                btn.setBackground(UiTheme.PRIMARY_LIGHT);
            } else {
                btn.setBorder(new CompoundBorder(
                        new LineBorder(UiTheme.BORDER, 1, true),
                        new EmptyBorder(UiTheme.SPACE_4, UiTheme.SPACE_4, UiTheme.SPACE_4, UiTheme.SPACE_4)
                ));
                btn.setBackground(Color.WHITE);
            }
        }
    }

    /**
     * Esegue la validazione delegandola a {@link UserProfileValidator} e mostra eventuali
     * errori inline sotto i campi, poi delega il calcolo a {@link NutritionService}.
     */
    private boolean calculatePlan(boolean persistToNavigator) {
        String strName = fldDisplayName.getText();
        String strH = fldHeight.getText();
        String strW = fldWeight.getText();
        String strA = fldAge.getText();
        Gender gender = (Gender) cmbGender.getSelectedItem();
        FitnessGoal goal = (FitnessGoal) cmbGoal.getSelectedItem();
        BmrFormulaType formulaType = getSelectedFormulaType();
        boolean bodyFatRequired = formulaType.isBodyFatRequired();
        String strBf = bodyFatRequired ? fldBodyFat.getText() : "";

        String errName = persistToNavigator ? UserProfileValidator.validateDisplayName(strName) : null;
        String errH = UserProfileValidator.validateHeightRaw(strH);
        String errW = UserProfileValidator.validateWeightRaw(strW);
        String errA = UserProfileValidator.validateAgeRaw(strA);
        String errBf = bodyFatRequired ? UserProfileValidator.validateBodyFatRaw(strBf) : null;

        fldDisplayName.setError(errName);
        fldHeight.setError(errH);
        fldWeight.setError(errW);
        fldAge.setError(errA);
        fldBodyFat.setError(errBf);

        ValidationResult validation = UserProfileValidator.validateRaw(
                strH, strW, strA, gender, selectedActivity, goal, bodyFatRequired, strBf
        );

        if (errName != null || errBf != null || !validation.isValid()) {
            btnSetTarget.setEnabled(lastCalculatedPlan != null);
            return false;
        }

        double height = Double.parseDouble(strH.trim().replace(',', '.'));
        double weight = Double.parseDouble(strW.trim().replace(',', '.'));
        int age = Integer.parseInt(strA.trim());
        Double bodyFat = bodyFatRequired ? Double.parseDouble(strBf.trim().replace(',', '.')) : null;

        UserProfile profile = new UserProfile(height, weight, age, gender, selectedActivity, goal, bodyFat);
        BmrFormula formula = nutritionService.resolveFormula(formulaType);

        this.lastCalculatedPlan = nutritionService.calculatePlan(profile, formula, bodyFat);
        displayPlan(lastCalculatedPlan);
        btnSetTarget.setEnabled(true);

        if (persistToNavigator && navigator != null) {
            boolean shouldCreateNew = creatingNewUser;
            setNewUserMode(false);
            navigator.onUserProfileSaved(strName.trim(), lastCalculatedPlan, shouldCreateNew);
        }
        return true;
    }

    /**
     * Aggiorna la lista degli utenti salvati e popola il form con l'utente di riferimento attivo.
     */
    public void syncReferenceUsers(List<UserAccount> users, UserAccount activeUser) {
        syncingUserCombo = true;
        try {
            cmbReferenceUser.removeAllItems();
            if (users != null) {
                for (UserAccount u : users) {
                    String summary = (u.profile() != null)
                            ? String.format(Locale.ROOT, "%s (%.0f cm • %.0f kg)", u.displayName(), u.profile().heightCm(), u.profile().weightKg())
                            : u.displayName();
                    cmbReferenceUser.addItem(new UserChoice(u.id(), summary));
                }
            }
            if (activeUser != null) {
                this.activeUserId = activeUser.id();
                for (int i = 0; i < cmbReferenceUser.getItemCount(); i++) {
                    UserChoice opt = cmbReferenceUser.getItemAt(i);
                    if (opt != null && activeUser.id().equals(opt.id())) {
                        cmbReferenceUser.setSelectedIndex(i);
                        break;
                    }
                }
            }
            btnDeleteUser.setEnabled(!creatingNewUser && cmbReferenceUser.getItemCount() > 1);
        } finally {
            syncingUserCombo = false;
        }

        if (activeUser != null && !creatingNewUser) {
            fldDisplayName.setText(activeUser.displayName());
            fldDisplayName.clearError();
            if (activeUser.lastCalculatedPlan() != null) {
                restorePlan(activeUser.lastCalculatedPlan());
            } else if (activeUser.profile() != null) {
                BmrFormulaType fallbackFormula = (activeUser.profile().bodyFatPercentage() != null)
                        ? BmrFormulaType.KATCH_MCARDLE
                        : BmrFormulaType.MIFFLIN_ST_JEOR;
                cmbFormula.setSelectedItem(fallbackFormula);
                syncBodyFatSection(false);
                restoreProfile(activeUser.profile());
                clearResultsDisplay();
            } else {
                cmbFormula.setSelectedItem(BmrFormulaType.MIFFLIN_ST_JEOR);
                syncBodyFatSection(false);
                clearResultsDisplay();
            }
        }
    }

    /**
     * Ripristina nei campi del form e nei risultati un piano BMR/TDEE precedentemente salvato.
     */
    public void restorePlan(NutritionPlan plan) {
        if (plan == null) {
            return;
        }
        BmrFormulaType formulaType = BmrFormulaType.fromFormulaName(plan.formulaName());
        cmbFormula.setSelectedItem(formulaType);
        syncBodyFatSection(false);
        restoreProfile(plan.profile());
        this.lastCalculatedPlan = plan;
        displayPlan(plan);
        btnSetTarget.setEnabled(true);
    }

    /**
     * Ripristina i soli dati biometrici e preferenze del profilo utente nei controlli del form.
     */
    public void restoreProfile(UserProfile profile) {
        if (profile == null) {
            return;
        }
        fldHeight.setText(formatNumberInput(profile.heightCm()));
        fldWeight.setText(formatNumberInput(profile.weightKg()));
        fldAge.setText(String.valueOf(profile.age()));
        fldHeight.clearError();
        fldWeight.clearError();
        fldAge.clearError();

        if (profile.bodyFatPercentage() != null && isKatchMcArdleSelected()) {
            fldBodyFat.setText(formatNumberInput(profile.bodyFatPercentage()));
            fldBodyFat.clearError();
            updateLeanMassPreview();
        } else {
            fldBodyFat.setText("");
            fldBodyFat.clearError();
        }

        cmbGender.setSelectedItem(profile.gender());
        cmbGoal.setSelectedItem(profile.fitnessGoal());
        updateActivitySelection(profile.activityLevel());
    }

    private String formatNumberInput(double value) {
        if (value == Math.floor(value)) {
            return String.format(Locale.ROOT, "%.0f", value);
        }
        return String.format(Locale.ROOT, "%.1f", value);
    }

    private void displayPlan(NutritionPlan plan) {
        lblBmrValue.setText(String.format("%.0f kcal", plan.bmr()));
        lblTdeeValue.setText(String.format("%.0f kcal", plan.tdee()));
        lblTargetValue.setText(String.format("%d kcal", plan.targetCalories()));

        MacroBreakdown m = plan.macroBreakdown();
        lblProteinGrams.setText(String.format("%.1f g", m.proteinGrams()));
        lblProteinKcal.setText(String.format("%d kcal (%d%%)", m.proteinCalories(), m.proteinPercentage()));
        barProteinRatio.setValue(m.proteinPercentage());

        lblCarbGrams.setText(String.format("%.1f g", m.carbGrams()));
        lblCarbKcal.setText(String.format("%d kcal (%d%%)", m.carbCalories(), m.carbPercentage()));
        barCarbRatio.setValue(m.carbPercentage());

        lblFatGrams.setText(String.format("%.1f g", m.fatGrams()));
        lblFatKcal.setText(String.format("%d kcal (%d%%)", m.fatCalories(), m.fatPercentage()));
        barFatRatio.setValue(m.fatPercentage());
    }

    public NutritionPlan getLastCalculatedPlan() {
        return lastCalculatedPlan;
    }

    public JComboBox<FitnessGoal> getGoalComboBox() {
        return cmbGoal;
    }

    public JComboBox<BmrFormulaType> getFormulaComboBox() {
        return cmbFormula;
    }

    public ValidatedTextField getBodyFatField() {
        return fldBodyFat;
    }

    public boolean isBodyFatFieldVisible() {
        return bodyFatSection.isVisible() && fldBodyFat.isVisible();
    }

    public JButton getCalculateButton() {
        return btnCalculate;
    }

    public String getLeanMassEstimateText() {
        return lblLeanMassEstimate.getText();
    }
}

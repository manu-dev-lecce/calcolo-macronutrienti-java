package it.gymac.ui.components;

import it.gymac.domain.DailyRolloverOption;
import it.gymac.domain.NutritionPlan;
import it.gymac.domain.RolloverStrategy;
import it.gymac.domain.UserAccount;
import it.gymac.ui.theme.IconHelper;
import it.gymac.ui.theme.UiTheme;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.function.Consumer;

/**
 * Barra superiore contestuale riutilizzabile per Gym AC.
 * <p>
 * Rispetta rigorosamente la griglia da 4px (altezza 64px, padding 8px/24px, gap 8px/12px)
 * e fornisce:
 * <ul>
 *   <li>Titolo e sottotitolo contestuale della vista attiva</li>
 *   <li>Selettore rapido dell'utente di riferimento per tutte le schede</li>
 *   <li>Selettore sincronizzato della Rollover Strategy giornaliera</li>
 *   <li>Pillola riassuntiva del target giornaliero</li>
 *   <li>Notifica non bloccante temporizzata</li>
 * </ul>
 */
public class TopContextBar extends JPanel {

    private record UserOption(String id, String displayName) {
        @Override
        public String toString() {
            return displayName;
        }
    }

    private final UiTheme.ModernButton btnMenuToggle = new UiTheme.ModernButton(
            "",
            UiTheme.BG_APP,
            UiTheme.CARD_SUB,
            UiTheme.BORDER,
            UiTheme.TEXT_MAIN,
            UiTheme.BORDER,
            UiTheme.SPACE_8,
            UiTheme.FONT_LABEL_BOLD
    );
    private final JLabel lblViewTitle = new JLabel("Calcolo Biometrico & Target");
    private final JLabel lblViewSub = new JLabel("Stima scientifica di BMR, TDEE e ripartizione macronutrienti");

    private final JPanel userSwitcherBox = new JPanel(new FlowLayout(FlowLayout.CENTER, UiTheme.SPACE_8, 0));
    private final JLabel lblUserPrefix = new JLabel("Utente:");
    private final JComboBox<UserOption> cmbActiveUser = new JComboBox<>();
    private boolean syncingUserCombo = false;

    private final JPanel rolloverSwitcherBox = new JPanel(new FlowLayout(FlowLayout.CENTER, UiTheme.SPACE_8, 0));
    private final JLabel lblRolloverPrefix = new JLabel("Rollover:");
    private final JComboBox<DailyRolloverOption> cmbRolloverStrategy = new JComboBox<>(DailyRolloverOption.values());
    private boolean syncingRolloverCombo = false;

    private final JPanel targetPill = new JPanel(new FlowLayout(FlowLayout.CENTER, UiTheme.SPACE_8, UiTheme.SPACE_4));
    private final JLabel lblTargetText = new JLabel("Nessun Target");

    private final JPanel notificationPill = new JPanel(new FlowLayout(FlowLayout.CENTER, UiTheme.SPACE_8, UiTheme.SPACE_4));
    private final JLabel lblNotificationText = new JLabel("");
    private Timer notificationTimer;

    private Runnable onMenuToggle;
    private Consumer<Integer> onTargetClicked;
    private Consumer<String> onUserSelected;
    private Consumer<DailyRolloverOption> onRolloverSelected;

    public TopContextBar() {
        setBackground(Color.WHITE);
        setLayout(new BorderLayout(UiTheme.SPACE_16, 0));
        setPreferredSize(new Dimension(0, 64));
        setBorder(new CompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.BORDER),
                new EmptyBorder(UiTheme.SPACE_8, UiTheme.SPACE_16, UiTheme.SPACE_8, UiTheme.SPACE_24)
        ));

        initLayout();
    }

    public void setOnMenuToggle(Runnable onMenuToggle) {
        this.onMenuToggle = onMenuToggle;
    }

    public void setOnTargetClicked(Consumer<Integer> onTargetClicked) {
        this.onTargetClicked = onTargetClicked;
    }

    public void setOnUserSelected(Consumer<String> onUserSelected) {
        this.onUserSelected = onUserSelected;
    }

    public void setOnRolloverSelected(Consumer<DailyRolloverOption> onRolloverSelected) {
        this.onRolloverSelected = onRolloverSelected;
    }

    private void initLayout() {
        // Sinistra: Bottone stile Menu per espandere/comprimere la sidebar + Titolo Vista
        JPanel leftContainer = new JPanel(new BorderLayout(UiTheme.SPACE_12, 0));
        leftContainer.setOpaque(false);

        btnMenuToggle.setPreferredSize(new Dimension(36, 36));
        btnMenuToggle.setMinimumSize(new Dimension(36, 36));
        btnMenuToggle.setMaximumSize(new Dimension(36, 36));
        btnMenuToggle.setBorder(new EmptyBorder(UiTheme.SPACE_8, UiTheme.SPACE_8, UiTheme.SPACE_8, UiTheme.SPACE_8));
        btnMenuToggle.setIcon(IconHelper.getVectorIcon("menu", UiTheme.SPACE_16, UiTheme.TEXT_MAIN));
        btnMenuToggle.setToolTipText("Nascondi pannello laterale per avere più spazio");
        btnMenuToggle.getAccessibleContext().setAccessibleName("Menu laterale");
        btnMenuToggle.addActionListener(e -> {
            if (onMenuToggle != null) {
                onMenuToggle.run();
            }
        });

        JPanel menuBtnWrapper = new JPanel(new GridBagLayout());
        menuBtnWrapper.setOpaque(false);
        menuBtnWrapper.add(btnMenuToggle);
        leftContainer.add(menuBtnWrapper, BorderLayout.WEST);

        JPanel leftBox = new JPanel();
        leftBox.setLayout(new BoxLayout(leftBox, BoxLayout.Y_AXIS));
        leftBox.setOpaque(false);

        lblViewTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        lblViewTitle.setForeground(UiTheme.TEXT_MAIN);

        lblViewSub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblViewSub.setForeground(UiTheme.TEXT_MUTED);

        leftBox.add(lblViewTitle);
        leftBox.add(Box.createVerticalStrut(UiTheme.SPACE_4));
        leftBox.add(lblViewSub);

        JPanel titleCenterWrapper = new JPanel(new BorderLayout());
        titleCenterWrapper.setOpaque(false);
        titleCenterWrapper.add(leftBox, BorderLayout.CENTER);
        leftContainer.add(titleCenterWrapper, BorderLayout.CENTER);

        add(leftContainer, BorderLayout.CENTER);

        // Destra: Notifica, Selettore Utente, Selettore Rollover e Target Pill
        JPanel rightBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, UiTheme.SPACE_8, UiTheme.SPACE_4));
        rightBox.setOpaque(false);

        // Pillola Notifica
        notificationPill.setBackground(UiTheme.ACCENT_GREEN_LIGHT);
        notificationPill.setBorder(new CompoundBorder(
                new LineBorder(UiTheme.ACCENT_GREEN_BORDER, 1, true),
                new EmptyBorder(UiTheme.SPACE_4, UiTheme.SPACE_12, UiTheme.SPACE_4, UiTheme.SPACE_12)
        ));
        notificationPill.setVisible(false);

        lblNotificationText.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lblNotificationText.setForeground(UiTheme.ACCENT_GREEN);
        notificationPill.add(lblNotificationText);
        rightBox.add(notificationPill);

        // Selettore Utente di Riferimento
        userSwitcherBox.setOpaque(false);
        lblUserPrefix.setFont(UiTheme.FONT_LABEL_BOLD);
        lblUserPrefix.setForeground(UiTheme.TEXT_MUTED);
        UiTheme.applyFieldStyle(cmbActiveUser);
        cmbActiveUser.setPreferredSize(new Dimension(148, 32));
        cmbActiveUser.setToolTipText("Utente di riferimento attivo per Diario, Catalogo e Piano Settimanale");
        cmbActiveUser.addActionListener(e -> {
            if (syncingUserCombo || onUserSelected == null) {
                return;
            }
            UserOption selected = (UserOption) cmbActiveUser.getSelectedItem();
            if (selected != null) {
                onUserSelected.accept(selected.id());
            }
        });
        userSwitcherBox.add(lblUserPrefix);
        userSwitcherBox.add(cmbActiveUser);
        userSwitcherBox.setVisible(false);
        rightBox.add(userSwitcherBox);

        // Selettore Rollover Strategy Giornaliera
        rolloverSwitcherBox.setOpaque(false);
        lblRolloverPrefix.setFont(UiTheme.FONT_LABEL_BOLD);
        lblRolloverPrefix.setForeground(UiTheme.TEXT_MUTED);
        UiTheme.applyFieldStyle(cmbRolloverStrategy);
        cmbRolloverStrategy.setPreferredSize(new Dimension(160, 32));
        cmbRolloverStrategy.setSelectedItem(DailyRolloverOption.SPALMA_SU_DOMANI);
        cmbRolloverStrategy.setToolTipText("Strategia di chiusura giornaliera per le calorie residue");
        cmbRolloverStrategy.addActionListener(e -> {
            if (syncingRolloverCombo || onRolloverSelected == null) {
                return;
            }
            DailyRolloverOption selected = (DailyRolloverOption) cmbRolloverStrategy.getSelectedItem();
            if (selected != null) {
                onRolloverSelected.accept(selected);
            }
        });
        rolloverSwitcherBox.add(lblRolloverPrefix);
        rolloverSwitcherBox.add(cmbRolloverStrategy);
        rightBox.add(rolloverSwitcherBox);

        // Pillola Target
        targetPill.setBackground(UiTheme.PRIMARY_LIGHT);
        targetPill.setBorder(new CompoundBorder(
                new LineBorder(UiTheme.PRIMARY_BORDER, 1, true),
                new EmptyBorder(UiTheme.SPACE_4, UiTheme.SPACE_12, UiTheme.SPACE_4, UiTheme.SPACE_12)
        ));
        targetPill.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        targetPill.setToolTipText("Clicca per passare al Diario Nutrizionale");

        lblTargetText.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lblTargetText.setForeground(UiTheme.PRIMARY_DARK);
        lblTargetText.setIcon(IconHelper.getVectorIcon("target", UiTheme.SPACE_12, UiTheme.PRIMARY_DARK));
        targetPill.add(lblTargetText);

        targetPill.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (onTargetClicked != null) {
                    onTargetClicked.accept(2);
                }
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                targetPill.setBackground(new Color(219, 234, 254));
            }

            @Override
            public void mouseExited(MouseEvent e) {
                targetPill.setBackground(UiTheme.PRIMARY_LIGHT);
            }
        });

        rightBox.add(targetPill);
        add(rightBox, BorderLayout.EAST);
    }

    /**
     * Aggiorna il selettore degli utenti salvati evidenziando l'utente di riferimento attivo.
     */
    public void updateUsers(List<UserAccount> users, String activeUserId) {
        syncingUserCombo = true;
        try {
            cmbActiveUser.removeAllItems();
            if (users != null) {
                for (UserAccount account : users) {
                    cmbActiveUser.addItem(new UserOption(account.id(), account.displayName()));
                }
            }
            if (activeUserId != null) {
                for (int i = 0; i < cmbActiveUser.getItemCount(); i++) {
                    UserOption opt = cmbActiveUser.getItemAt(i);
                    if (opt != null && activeUserId.equals(opt.id())) {
                        cmbActiveUser.setSelectedIndex(i);
                        break;
                    }
                }
            }
            userSwitcherBox.setVisible(cmbActiveUser.getItemCount() > 0);
        } finally {
            syncingUserCombo = false;
        }
    }

    /**
     * Sincronizza la selezione del selettore Rollover nella TopContextBar.
     */
    public void updateRolloverStrategy(RolloverStrategy strategy) {
        syncingRolloverCombo = true;
        try {
            cmbRolloverStrategy.setSelectedItem(DailyRolloverOption.fromStrategy(strategy));
        } finally {
            syncingRolloverCombo = false;
        }
    }

    public JComboBox<DailyRolloverOption> getRolloverComboBox() {
        return cmbRolloverStrategy;
    }

    public JButton getMenuToggleButton() {
        return btnMenuToggle;
    }

    /**
     * Aggiorna lo stato visivo del bottone menu in base alla visibilità della sidebar laterale.
     */
    public void updateSidebarState(boolean collapsed) {
        if (collapsed) {
            btnMenuToggle.setColors(UiTheme.PRIMARY_LIGHT, new Color(219, 234, 254), UiTheme.PRIMARY_BORDER);
            btnMenuToggle.setIcon(IconHelper.getVectorIcon("menu", UiTheme.SPACE_16, UiTheme.PRIMARY_DARK));
            btnMenuToggle.setToolTipText("Mostra pannello laterale di navigazione");
        } else {
            btnMenuToggle.setColors(UiTheme.BG_APP, UiTheme.CARD_SUB, UiTheme.BORDER);
            btnMenuToggle.setIcon(IconHelper.getVectorIcon("menu", UiTheme.SPACE_16, UiTheme.TEXT_MAIN));
            btnMenuToggle.setToolTipText("Nascondi pannello laterale per avere più spazio");
        }
    }

    public void updateView(int tabIndex) {
        switch (tabIndex) {
            case 0 -> {
                lblViewTitle.setText("Calcolo Biometrico & Target Nutrizionale");
                lblViewTitle.setIcon(IconHelper.getVectorIcon("target", UiTheme.SPACE_16, UiTheme.PRIMARY));
                lblViewSub.setText("Compila e seleziona l'utente di riferimento, calcola BMR, TDEE e macronutrienti");
            }
            case 1 -> {
                lblViewTitle.setText("Database Alimenti & Ricerca Nutrizionale");
                lblViewTitle.setIcon(IconHelper.getVectorIcon("food", UiTheme.SPACE_16, UiTheme.ACCENT_GREEN));
                lblViewSub.setText("Catalogo nutrizionale per 100g/100ml con aggiunta diretta al diario utente");
            }
            case 2 -> {
                lblViewTitle.setText("Diario Alimentare & Tracker Live");
                lblViewTitle.setIcon(IconHelper.getVectorIcon("diary", UiTheme.SPACE_16, UiTheme.PRIMARY));
                lblViewSub.setText("Tracciamento pasti a Meal Cards, Drag & Drop e Dynamic Rollover live");
            }
            case 3 -> {
                lblViewTitle.setText("Settimana & Calendario Nutrizionale");
                lblViewTitle.setIcon(IconHelper.getVectorIcon("calendar", UiTheme.SPACE_16, UiTheme.PRIMARY));
                lblViewSub.setText("Monitoraggio settimanale su 7 giorni, salvadanaio weekend e storico utente");
            }
            default -> {
            }
        }
    }

    public void updateTarget(NutritionPlan plan) {
        if (plan != null && plan.targetCalories() > 0) {
            lblTargetText.setText(String.format("Target: %d kcal (P: %.0fg | C: %.0fg | G: %.0fg)",
                    plan.targetCalories(),
                    plan.macroBreakdown().proteinGrams(),
                    plan.macroBreakdown().carbGrams(),
                    plan.macroBreakdown().fatGrams()));
        } else {
            lblTargetText.setText("Nessun Target Attivo");
        }
        lblTargetText.setIcon(IconHelper.getVectorIcon("target", UiTheme.SPACE_12, UiTheme.PRIMARY_DARK));
        targetPill.setVisible(true);
    }

    public void showNotification(String message) {
        lblNotificationText.setText(message);
        lblNotificationText.setIcon(IconHelper.getVectorIcon("check", UiTheme.SPACE_12, UiTheme.ACCENT_GREEN));
        notificationPill.setVisible(true);

        if (notificationTimer != null && notificationTimer.isRunning()) {
            notificationTimer.stop();
        }
        notificationTimer = new Timer(3500, e -> {
            notificationPill.setVisible(false);
            lblNotificationText.setText("");
        });
        notificationTimer.setRepeats(false);
        notificationTimer.start();
    }
}

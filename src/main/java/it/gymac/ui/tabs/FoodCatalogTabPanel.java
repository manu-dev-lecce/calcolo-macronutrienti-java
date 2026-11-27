package it.gymac.ui.tabs;

import it.gymac.domain.FoodCategory;
import it.gymac.domain.FoodItem;
import it.gymac.domain.MealType;
import it.gymac.domain.NutrientValues;
import it.gymac.domain.PortionUnit;
import it.gymac.repository.FoodRepository;
import it.gymac.ui.ViewNavigator;
import it.gymac.ui.theme.CategoryBadgeRenderer;
import it.gymac.ui.theme.IconHelper;
import it.gymac.ui.theme.UiTheme;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

/**
 * Scheda 2 Ottimizzata: Database Alimenti con Ricerca, Ordinamento e Reindirizzamento Fluido al Diario.
 * Con styling CSS moderno: badge pastello, focus ring, bottoni hover e tabella ad alto contrasto.
 */
public class FoodCatalogTabPanel extends JPanel {

    private final FoodRepository foodRepository;
    private final Runnable onDatabaseChanged;
    private ViewNavigator navigator;

    // Ricerca e Filtri (sopra la tabella)
    private final JTextField txtSearch = new JTextField(16);
    private final JButton btnClearSearch = UiTheme.createPillButton("");
    private final JComboBox<String> cmbCategoryFilter = new JComboBox<>();
    private final JLabel lblCount = new JLabel("Alimenti disponibili: 0");
    private final JLabel lblSelectionHint = new JLabel("• Seleziona una riga per impostare i grammi e aggiungere al diario");
    private final JButton btnBackToDiary = UiTheme.createPillButton("< Torna al Diario");
    private final JLabel lblCatalogFeedback = new JLabel("", JLabel.RIGHT);
    private Timer feedbackTimer;

    // Pannello di Contesto Dinamico (Progressive Disclosure: visibile SOLO quando una riga è selezionata)
    private final JPanel selectionContextPanel = new JPanel(new BorderLayout(0, UiTheme.SPACE_8));
    private final JLabel lblSelectedFoodTitle = new JLabel("Nessun alimento selezionato");
    private final JLabel lblSelectedFoodMeta = new JLabel("");
    private final JLabel lblPortionUnit = new JLabel("Quantità (g):");
    private final JTextField txtPortionAmount = new JTextField("100", 5);
    private final JLabel lblPortionPreview = new JLabel(" ");
    private final JButton[] quickPresetButtons = new JButton[4];
    private final JButton btnClearSelection = UiTheme.createPillButton("Deseleziona");
    private String lastContextFoodId;

    // Azioni Contestuali sull'Alimento Selezionato (Singola Primary CTA: Aggiungi al Diario)
    private MealType activeMeal = MealType.PRANZO;
    private final JComboBox<MealTypeDisplay> cmbActiveMeal = new JComboBox<>();
    private final JButton btnAddToDiary = UiTheme.createPrimaryButton("Aggiungi al Diario");
    private final JButton btnQuickAdd100 = UiTheme.createSecondaryButton("Inserisci Porzione Base");
    private final JButton btnDetails = UiTheme.createSecondaryButton("Scheda Alimento");

    // Tabella con Modello Tipizzato per Ordinamento Numerico
    private final DefaultTableModel tableModel;
    private final JTable foodTable;
    private final TableRowSorter<DefaultTableModel> sorter;

    // Form Aggiunta Nuovo Alimento (Progressive Disclosure + validazione inline)
    private final JTextField txtNewName = new JTextField(12);
    private final JComboBox<FoodCategory> cmbNewCategory = new JComboBox<>(FoodCategory.values());
    private final JComboBox<PortionUnit> cmbNewUnit = new JComboBox<>(PortionUnit.values());
    private final JTextField txtNewKcal = new JTextField(5);
    private final JTextField txtNewProtein = new JTextField(5);
    private final JTextField txtNewCarbs = new JTextField(5);
    private final JTextField txtNewFat = new JTextField(5);
    private final JTextField txtNewFiber = new JTextField(5);
    private final JButton btnAddFood = UiTheme.createOutlineAccentButton("Salva nel Database");
    private final JButton btnToggleAddForm = UiTheme.createPillButton("+ Nuovo Alimento");
    private final JLabel lblNewFoodError = new JLabel(" ");
    private final JButton btnDeleteSelected = UiTheme.createSecondaryButton("Elimina Selezionato");

    public FoodCatalogTabPanel(FoodRepository foodRepository, Runnable onDatabaseChanged) {
        this.foodRepository = foodRepository;
        this.onDatabaseChanged = onDatabaseChanged;

        btnClearSearch.setIcon(IconHelper.getVectorIcon("clear", UiTheme.SPACE_12, UiTheme.TEXT_MUTED));
        btnClearSearch.setToolTipText("Cancella ricerca");

        btnAddToDiary.setIcon(IconHelper.getVectorIcon("plus", UiTheme.SPACE_12, Color.WHITE));
        btnQuickAdd100.setIcon(IconHelper.getVectorIcon("flame", UiTheme.SPACE_12, UiTheme.TEXT_MAIN));
        btnDetails.setIcon(IconHelper.getVectorIcon("info", UiTheme.SPACE_12, UiTheme.TEXT_MAIN));
        btnAddFood.setIcon(IconHelper.getVectorIcon("plus", UiTheme.SPACE_12, UiTheme.PRIMARY_DARK));
        btnDeleteSelected.setIcon(IconHelper.getVectorIcon("delete", UiTheme.SPACE_12, UiTheme.TEXT_MUTED));
        btnDeleteSelected.setEnabled(false);

        setBackground(UiTheme.BG_APP);
        setLayout(new BorderLayout(UiTheme.SPACE_16, UiTheme.SPACE_12));
        setBorder(new EmptyBorder(0, 0, 0, 0));

        // Modello Tabella con tipi di colonna per il TableRowSorter
        String[] columns = {"ID", "Nome Alimento", "Categoria", "Unità", "Kcal", "Proteine", "Carboidrati", "Grassi", "Fibre"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int columnIndex) {
                return switch (columnIndex) {
                    case 0, 1, 2, 3 -> String.class;
                    case 4, 5, 6, 7, 8 -> Double.class;
                    default -> Object.class;
                };
            }
        };

        foodTable = new JTable(tableModel);
        sorter = new TableRowSorter<>(tableModel);
        foodTable.setRowSorter(sorter);

        configureTableAppearance();
        populateActiveMealCombo();
        initLayout();
        initListeners();
        populateCategoryFilter();
        refreshTable();
    }

    private void configureTableAppearance() {
        foodTable.setFont(UiTheme.FONT_REGULAR);
        foodTable.setRowHeight(40);
        foodTable.setShowHorizontalLines(true);
        foodTable.setShowVerticalLines(false);
        foodTable.setGridColor(UiTheme.CARD_SUB);
        foodTable.setIntercellSpacing(new Dimension(0, 1));
        foodTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        foodTable.setSelectionBackground(UiTheme.PRIMARY_LIGHT);
        foodTable.setSelectionForeground(UiTheme.PRIMARY_DARK);
        foodTable.setFillsViewportHeight(true);

        foodTable.getTableHeader().setFont(UiTheme.FONT_LABEL_BOLD);
        foodTable.getTableHeader().setBackground(UiTheme.BG_APP);
        foodTable.getTableHeader().setForeground(UiTheme.TEXT_MUTED);
        foodTable.getTableHeader().setPreferredSize(new Dimension(0, 40));
        foodTable.getTableHeader().setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.BORDER));
        foodTable.getTableHeader().setToolTipText("Clicca sull'intestazione di qualsiasi colonna per ordinare (es. per Proteine o Kcal)");
        foodTable.getTableHeader().setDefaultRenderer(createAlignedHeaderRenderer(foodTable.getTableHeader().getDefaultRenderer()));

        // Nascondi colonna tecnica ID
        foodTable.removeColumn(foodTable.getColumnModel().getColumn(0));

        // Larghezze preferite (le colonne visibili sono sfasate di -1 rispetto al model per via di ID nascosto)
        foodTable.getColumnModel().getColumn(0).setPreferredWidth(260); // Nome Alimento
        foodTable.getColumnModel().getColumn(1).setPreferredWidth(176); // Categoria Badge
        foodTable.getColumnModel().getColumn(2).setPreferredWidth(68);  // Unità (g / ml)
        foodTable.getColumnModel().getColumn(3).setPreferredWidth(92);  // Kcal
        foodTable.getColumnModel().getColumn(4).setPreferredWidth(84);  // Proteine
        foodTable.getColumnModel().getColumn(5).setPreferredWidth(88);  // Carboidrati
        foodTable.getColumnModel().getColumn(6).setPreferredWidth(84);  // Grassi
        foodTable.getColumnModel().getColumn(7).setPreferredWidth(84);  // Fibre

        DefaultTableCellRenderer nameRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                l.setFont(UiTheme.FONT_BODY_BOLD);
                l.setBorder(new EmptyBorder(0, UiTheme.SPACE_12, 0, UiTheme.SPACE_8));
                l.setForeground(isSelected ? UiTheme.PRIMARY_DARK : UiTheme.TEXT_MAIN);
                if (!isSelected) {
                    l.setBackground(row % 2 == 0 ? Color.WHITE : UiTheme.BG_APP);
                }
                return l;
            }
        };

        DefaultTableCellRenderer unitRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                l.setHorizontalAlignment(CENTER);
                l.setFont(UiTheme.FONT_BADGE);
                l.setBorder(new EmptyBorder(0, UiTheme.SPACE_4, 0, UiTheme.SPACE_4));
                if (isSelected) {
                    l.setForeground(UiTheme.PRIMARY_DARK);
                } else if ("ml".equals(value)) {
                    l.setForeground(new Color(2, 132, 199));
                } else {
                    l.setForeground(UiTheme.TEXT_MUTED);
                }
                if (!isSelected) {
                    l.setBackground(row % 2 == 0 ? Color.WHITE : UiTheme.BG_APP);
                }
                return l;
            }
        };

        DefaultTableCellRenderer numericRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                l.setHorizontalAlignment(RIGHT);
                l.setBorder(new EmptyBorder(0, UiTheme.SPACE_8, 0, UiTheme.SPACE_12));
                if (value instanceof Double d) {
                    if (column == 3) { // Kcal
                        l.setText(formatSmartDecimal(d) + " kcal");
                        l.setFont(UiTheme.FONT_LABEL_BOLD);
                        l.setForeground(isSelected ? UiTheme.PRIMARY_DARK : UiTheme.MACRO_KCAL);
                    } else if (column == 4) { // Proteine
                        l.setText(formatSmartDecimal(d) + " g");
                        l.setFont(UiTheme.FONT_LABEL_BOLD);
                        l.setForeground(isSelected ? UiTheme.PRIMARY_DARK : UiTheme.TEXT_MAIN);
                    } else if (column == 7) { // Fibre
                        l.setText(formatSmartDecimal(d) + " g");
                        l.setFont(UiTheme.FONT_REGULAR);
                        l.setForeground(isSelected ? UiTheme.PRIMARY_DARK : UiTheme.TEXT_MUTED);
                    } else { // Carboidrati / Grassi
                        l.setText(formatSmartDecimal(d) + " g");
                        l.setFont(UiTheme.FONT_REGULAR);
                        l.setForeground(isSelected ? UiTheme.PRIMARY_DARK : UiTheme.TEXT_MAIN);
                    }
                }
                if (!isSelected) {
                    l.setBackground(row % 2 == 0 ? Color.WHITE : UiTheme.BG_APP);
                }
                return l;
            }
        };

        foodTable.getColumnModel().getColumn(0).setCellRenderer(nameRenderer);
        foodTable.getColumnModel().getColumn(1).setCellRenderer(new CategoryBadgeRenderer());
        foodTable.getColumnModel().getColumn(2).setCellRenderer(unitRenderer);
        for (int i = 3; i <= 7; i++) {
            foodTable.getColumnModel().getColumn(i).setCellRenderer(numericRenderer);
        }
    }

    private javax.swing.table.TableCellRenderer createAlignedHeaderRenderer(javax.swing.table.TableCellRenderer baseRenderer) {
        return (table, value, isSelected, hasFocus, row, column) -> {
            Component c = baseRenderer.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            if (c instanceof JLabel lbl) {
                lbl.setFont(UiTheme.FONT_LABEL_BOLD);
                lbl.setForeground(UiTheme.TEXT_MUTED);
                lbl.setBackground(UiTheme.BG_APP);
                lbl.setOpaque(true);
                if (column == 0) {
                    lbl.setHorizontalAlignment(SwingConstants.LEFT);
                    lbl.setBorder(new EmptyBorder(0, UiTheme.SPACE_12, 0, UiTheme.SPACE_8));
                } else if (column == 1 || column == 2) {
                    lbl.setHorizontalAlignment(SwingConstants.CENTER);
                    lbl.setBorder(new EmptyBorder(0, UiTheme.SPACE_4, 0, UiTheme.SPACE_4));
                } else {
                    lbl.setHorizontalAlignment(SwingConstants.RIGHT);
                    lbl.setBorder(new EmptyBorder(0, UiTheme.SPACE_8, 0, UiTheme.SPACE_12));
                }
            }
            return c;
        };
    }

    public void setNavigator(ViewNavigator navigator) {
        this.navigator = navigator;
    }

    private void populateActiveMealCombo() {
        populateMealCombo(cmbActiveMeal);
        cmbActiveMeal.setSelectedIndex(2); // Default Pranzo
    }

    private void populateMealCombo(JComboBox<MealTypeDisplay> combo) {
        combo.removeAllItems();
        for (MealType mt : MealType.values()) {
            combo.addItem(new MealTypeDisplay(mt, mt.getLabel()));
        }
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                JLabel l = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof MealTypeDisplay mtd) {
                    l.setText(mtd.display());
                    l.setIcon(IconHelper.getMealIcon(mtd.mealType(), 14));
                }
                return l;
            }
        });
    }

    public void setActiveMeal(MealType mealType) {
        if (mealType != null) {
            this.activeMeal = mealType;
            for (int i = 0; i < cmbActiveMeal.getItemCount(); i++) {
                MealTypeDisplay item = cmbActiveMeal.getItemAt(i);
                if (item != null && item.mealType() == mealType) {
                    cmbActiveMeal.setSelectedIndex(i);
                    break;
                }
            }
        }
        SwingUtilities.invokeLater(() -> {
            txtSearch.requestFocus();
            txtSearch.selectAll();
        });
    }

    private void initLayout() {
        add(createFilterBarPanel(), BorderLayout.NORTH);

        JScrollPane scrollPane = new JScrollPane(foodTable);
        scrollPane.setBorder(new LineBorder(UiTheme.BORDER, 1, true));
        scrollPane.getViewport().setBackground(Color.WHITE);
        scrollPane.getVerticalScrollBar().setUnitIncrement(UiTheme.SPACE_16);
        add(scrollPane, BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel();
        bottomPanel.setLayout(new BoxLayout(bottomPanel, BoxLayout.Y_AXIS));
        bottomPanel.setBackground(UiTheme.BG_APP);

        createSelectionContextPanel();
        selectionContextPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        bottomPanel.add(selectionContextPanel);

        JPanel addCard = createNewFoodCard();
        addCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        bottomPanel.add(addCard);

        add(bottomPanel, BorderLayout.SOUTH);
    }

    private JPanel createFilterBarPanel() {
        JPanel topCard = new JPanel(new BorderLayout(0, UiTheme.SPACE_8));
        topCard.setBackground(UiTheme.CARD_BG);
        topCard.setBorder(UiTheme.createCardBorder(UiTheme.SPACE_12));

        // Riga principale: Ricerca e Filtro Categorie (sinistra) + Ritorno al Diario (destra)
        JPanel controlsRow = new JPanel(new BorderLayout(UiTheme.SPACE_8, 0));
        controlsRow.setOpaque(false);

        JPanel leftFilters = new JPanel(new FlowLayout(FlowLayout.LEFT, UiTheme.SPACE_8, 0));
        leftFilters.setOpaque(false);

        JLabel lblSearch = new JLabel("Cerca:");
        lblSearch.setFont(UiTheme.FONT_LABEL_BOLD);
        lblSearch.setIcon(IconHelper.getVectorIcon("search", UiTheme.SPACE_12, UiTheme.TEXT_MUTED));
        leftFilters.add(lblSearch);

        UiTheme.applyFieldStyle(txtSearch);
        UiTheme.setPlaceholder(txtSearch, "Nome alimento o piatto...");
        leftFilters.add(txtSearch);
        leftFilters.add(btnClearSearch);

        leftFilters.add(Box.createHorizontalStrut(UiTheme.SPACE_4));
        JLabel lblCat = new JLabel("Categoria:");
        lblCat.setFont(UiTheme.FONT_LABEL_BOLD);
        leftFilters.add(lblCat);

        UiTheme.applyFieldStyle(cmbCategoryFilter);
        cmbCategoryFilter.setBackground(Color.WHITE);
        leftFilters.add(cmbCategoryFilter);

        btnBackToDiary.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnBackToDiary.setToolTipText("Torna direttamente alla vista del Diario");

        controlsRow.add(leftFilters, BorderLayout.WEST);
        controlsRow.add(btnBackToDiary, BorderLayout.EAST);

        // Riga informativa: Conteggio + Hint contestuale + Toast conferma aggiunta
        JPanel statusRow = new JPanel(new BorderLayout(UiTheme.SPACE_8, 0));
        statusRow.setOpaque(false);

        JPanel statusLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, UiTheme.SPACE_8, 0));
        statusLeft.setOpaque(false);
        lblCount.setFont(UiTheme.FONT_LABEL_BOLD);
        lblCount.setForeground(UiTheme.PRIMARY);
        lblSelectionHint.setFont(UiTheme.FONT_METRIC_SUB);
        lblSelectionHint.setForeground(UiTheme.TEXT_MUTED);
        statusLeft.add(lblCount);
        statusLeft.add(lblSelectionHint);

        lblCatalogFeedback.setFont(UiTheme.FONT_LABEL_BOLD);
        lblCatalogFeedback.setForeground(UiTheme.ACCENT_GREEN);

        statusRow.add(statusLeft, BorderLayout.WEST);
        statusRow.add(lblCatalogFeedback, BorderLayout.EAST);

        topCard.add(controlsRow, BorderLayout.NORTH);
        topCard.add(statusRow, BorderLayout.SOUTH);
        return topCard;
    }

    private void createSelectionContextPanel() {
        selectionContextPanel.setBackground(UiTheme.CARD_BG);
        selectionContextPanel.setBorder(new CompoundBorder(
                new EmptyBorder(0, 0, UiTheme.SPACE_12, 0),
                new CompoundBorder(
                        new LineBorder(UiTheme.PRIMARY_BORDER, 1, true),
                        new CompoundBorder(
                                BorderFactory.createMatteBorder(0, UiTheme.SPACE_4, 0, 0, UiTheme.PRIMARY),
                                new EmptyBorder(UiTheme.SPACE_12, UiTheme.SPACE_16, UiTheme.SPACE_12, UiTheme.SPACE_16)
                        )
                )
        ));
        selectionContextPanel.setVisible(false); // Progressive Disclosure: nascosto finché nessuna riga è selezionata

        // 1. Header Alimento Selezionato (identificazione univoca + scheda/chiudi)
        JPanel headerRow = new JPanel(new BorderLayout(UiTheme.SPACE_8, 0));
        headerRow.setOpaque(false);

        JPanel titleCluster = new JPanel(new FlowLayout(FlowLayout.LEFT, UiTheme.SPACE_8, 0));
        titleCluster.setOpaque(false);
        lblSelectedFoodTitle.setFont(UiTheme.FONT_CARD_TITLE);
        lblSelectedFoodTitle.setForeground(UiTheme.PRIMARY_DARK);
        lblSelectedFoodTitle.setIcon(IconHelper.getVectorIcon("food", UiTheme.SPACE_16, UiTheme.PRIMARY));
        lblSelectedFoodMeta.setFont(UiTheme.FONT_METRIC_SUB);
        lblSelectedFoodMeta.setForeground(UiTheme.TEXT_MUTED);
        titleCluster.add(lblSelectedFoodTitle);
        titleCluster.add(lblSelectedFoodMeta);

        JPanel secondaryActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, UiTheme.SPACE_8, 0));
        secondaryActions.setOpaque(false);
        secondaryActions.add(btnDetails);
        secondaryActions.add(btnClearSelection);

        headerRow.add(titleCluster, BorderLayout.WEST);
        headerRow.add(secondaryActions, BorderLayout.EAST);

        // 2. Controlli Porzione Esatta + Destinazione Pasto + Pillole Rapide
        JPanel inputsRow = new JPanel(new FlowLayout(FlowLayout.LEFT, UiTheme.SPACE_8, 0));
        inputsRow.setOpaque(false);

        JLabel lblMealTarget = new JLabel("Destinazione:");
        lblMealTarget.setFont(UiTheme.FONT_LABEL_BOLD);
        lblMealTarget.setForeground(UiTheme.TEXT_MAIN);
        inputsRow.add(lblMealTarget);

        UiTheme.applyFieldStyle(cmbActiveMeal);
        cmbActiveMeal.setBackground(Color.WHITE);
        cmbActiveMeal.setPreferredSize(new Dimension(168, 32));
        cmbActiveMeal.setToolTipText("Seleziona il pasto a cui assegnare l'alimento nel Diario");
        inputsRow.add(cmbActiveMeal);

        inputsRow.add(Box.createHorizontalStrut(UiTheme.SPACE_8));

        lblPortionUnit.setFont(UiTheme.FONT_LABEL_BOLD);
        lblPortionUnit.setForeground(UiTheme.TEXT_MAIN);
        inputsRow.add(lblPortionUnit);

        UiTheme.applyFieldStyle(txtPortionAmount);
        txtPortionAmount.setHorizontalAlignment(SwingConstants.RIGHT);
        txtPortionAmount.setPreferredSize(new Dimension(72, 32));
        txtPortionAmount.setToolTipText("Inserisci i grammi (o ml) esatti prima di aggiungere al Diario");
        inputsRow.add(txtPortionAmount);

        int[] defaults = {50, 100, 150, 200};
        for (int i = 0; i < quickPresetButtons.length; i++) {
            int val = defaults[i];
            JButton pill = UiTheme.createPillButton(val + "g");
            pill.addActionListener(e -> {
                FoodItem sel = getSelectedFood();
                int[] amounts = (sel != null && sel.isLiquid())
                        ? new int[]{50, 100, 150, 250}
                        : new int[]{50, 100, 150, 200};
                int chosen = amounts[Math.min(amounts.length - 1, quickPresetIndexOf(pill))];
                txtPortionAmount.setText(String.valueOf(chosen));
                updatePortionPreview();
            });
            quickPresetButtons[i] = pill;
            inputsRow.add(pill);
        }

        // 3. Footer: Anteprima Nutrizionale Live (sinistra) + CTA Conferma (destra)
        JPanel footerRow = new JPanel(new BorderLayout(UiTheme.SPACE_12, 0));
        footerRow.setOpaque(false);

        lblPortionPreview.setFont(UiTheme.FONT_LABEL_BOLD);
        lblPortionPreview.setForeground(UiTheme.PRIMARY);
        footerRow.add(lblPortionPreview, BorderLayout.CENTER);

        JPanel confirmActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, UiTheme.SPACE_8, 0));
        confirmActions.setOpaque(false);
        btnQuickAdd100.setToolTipText("Aggiunge la porzione base (100g per solidi o 150ml per bevande)");
        btnAddToDiary.setToolTipText("Aggiunge al pasto selezionato la quantità esatta indicata");
        confirmActions.add(btnQuickAdd100);
        confirmActions.add(btnAddToDiary);
        footerRow.add(confirmActions, BorderLayout.EAST);

        selectionContextPanel.add(headerRow, BorderLayout.NORTH);
        selectionContextPanel.add(inputsRow, BorderLayout.CENTER);
        selectionContextPanel.add(footerRow, BorderLayout.SOUTH);
    }

    private int quickPresetIndexOf(JButton button) {
        for (int i = 0; i < quickPresetButtons.length; i++) {
            if (quickPresetButtons[i] == button) {
                return i;
            }
        }
        return 0;
    }

    private JPanel createNewFoodCard() {
        JPanel addCard = new JPanel(new BorderLayout(0, UiTheme.SPACE_8));
        addCard.setBackground(UiTheme.CARD_BG);
        addCard.setBorder(UiTheme.createCardBorder(UiTheme.SPACE_12));

        JPanel addCardHeader = new JPanel(new BorderLayout(UiTheme.SPACE_8, 0));
        addCardHeader.setOpaque(false);

        JLabel addTitle = new JLabel("Registra Nuovo Alimento (Valori per 100g / 100ml)");
        addTitle.setFont(UiTheme.FONT_CARD_TITLE);
        addTitle.setForeground(UiTheme.TEXT_MAIN);
        addTitle.setIcon(IconHelper.getVectorIcon("plus", UiTheme.SPACE_12, UiTheme.PRIMARY));
        addCardHeader.add(addTitle, BorderLayout.WEST);

        JPanel headerControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, UiTheme.SPACE_8, 0));
        headerControls.setOpaque(false);
        headerControls.add(btnToggleAddForm);
        headerControls.add(btnDeleteSelected);
        addCardHeader.add(headerControls, BorderLayout.EAST);

        addCard.add(addCardHeader, BorderLayout.NORTH);

        JPanel addFormGrid = new JPanel(new GridBagLayout());
        addFormGrid.setOpaque(false);
        addFormGrid.setVisible(false); // Progressive Disclosure: chiuso di default per ridurre il carico cognitivo

        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(UiTheme.SPACE_4, UiTheme.SPACE_4, UiTheme.SPACE_4, UiTheme.SPACE_4);
        g.fill = GridBagConstraints.HORIZONTAL;

        g.gridy = 0;
        g.gridwidth = 1;
        addHeaderLabel(addFormGrid, g, 0, "Nome Alimento");
        addHeaderLabel(addFormGrid, g, 1, "Categoria");
        addHeaderLabel(addFormGrid, g, 2, "Unità");
        addHeaderLabel(addFormGrid, g, 3, "Kcal");
        addHeaderLabel(addFormGrid, g, 4, "Proteine (g)");
        addHeaderLabel(addFormGrid, g, 5, "Carbo (g)");
        addHeaderLabel(addFormGrid, g, 6, "Grassi (g)");
        addHeaderLabel(addFormGrid, g, 7, "Fibre (g)");

        g.gridy = 1;
        UiTheme.applyFieldStyle(txtNewName);
        UiTheme.applyFieldStyle(txtNewKcal);
        UiTheme.applyFieldStyle(txtNewProtein);
        UiTheme.applyFieldStyle(txtNewCarbs);
        UiTheme.applyFieldStyle(txtNewFat);
        UiTheme.applyFieldStyle(txtNewFiber);
        UiTheme.applyFieldStyle(cmbNewCategory);
        cmbNewCategory.setBackground(Color.WHITE);
        UiTheme.applyFieldStyle(cmbNewUnit);
        cmbNewUnit.setBackground(Color.WHITE);

        g.gridx = 0;
        addFormGrid.add(txtNewName, g);
        g.gridx = 1;
        addFormGrid.add(cmbNewCategory, g);
        g.gridx = 2;
        addFormGrid.add(cmbNewUnit, g);
        g.gridx = 3;
        addFormGrid.add(txtNewKcal, g);
        g.gridx = 4;
        addFormGrid.add(txtNewProtein, g);
        g.gridx = 5;
        addFormGrid.add(txtNewCarbs, g);
        g.gridx = 6;
        addFormGrid.add(txtNewFat, g);
        g.gridx = 7;
        addFormGrid.add(txtNewFiber, g);
        g.gridx = 8;
        addFormGrid.add(btnAddFood, g);

        g.gridy = 2;
        g.gridx = 0;
        g.gridwidth = 9;
        lblNewFoodError.setFont(UiTheme.FONT_ERROR_INLINE);
        lblNewFoodError.setForeground(UiTheme.DANGER_RED);
        lblNewFoodError.setPreferredSize(new Dimension(200, UiTheme.SPACE_16));
        addFormGrid.add(lblNewFoodError, g);

        btnToggleAddForm.addActionListener(e -> {
            boolean nextVisible = !addFormGrid.isVisible();
            addFormGrid.setVisible(nextVisible);
            btnToggleAddForm.setText(nextVisible ? "Chiudi Form" : "+ Nuovo Alimento");
            lblNewFoodError.setText(" ");
            addCard.revalidate();
            addCard.repaint();
        });

        addCard.add(addFormGrid, BorderLayout.CENTER);
        return addCard;
    }

    private void addHeaderLabel(JPanel p, GridBagConstraints g, int col, String text) {
        g.gridx = col;
        JLabel lbl = new JLabel(text);
        lbl.setFont(UiTheme.FONT_METRIC_SUB);
        lbl.setForeground(UiTheme.TEXT_MUTED);
        p.add(lbl, g);
    }

    private void populateCategoryFilter() {
        cmbCategoryFilter.addItem("Tutte le Categorie");
        for (FoodCategory c : FoodCategory.values()) {
            cmbCategoryFilter.addItem(c.getLabel());
        }
    }

    private void initListeners() {
        txtSearch.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                refreshTable();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                refreshTable();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                refreshTable();
            }
        });

        btnClearSearch.addActionListener(e -> {
            txtSearch.setText("");
            txtSearch.requestFocus();
        });

        cmbCategoryFilter.addActionListener(e -> refreshTable());
        btnAddFood.addActionListener(e -> handleAddFood());
        btnDeleteSelected.addActionListener(e -> handleDeleteSelected());

        cmbActiveMeal.addActionListener(e -> {
            MealTypeDisplay sel = (MealTypeDisplay) cmbActiveMeal.getSelectedItem();
            if (sel != null) {
                this.activeMeal = sel.mealType();
            }
        });

        // Progressive Disclosure: mostra/aggiorna il pannello di contesto alla selezione della riga
        foodTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateSelectionContext();
            }
        });

        txtPortionAmount.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { updatePortionPreview(); }
            @Override public void removeUpdate(DocumentEvent e) { updatePortionPreview(); }
            @Override public void changedUpdate(DocumentEvent e) { updatePortionPreview(); }
        });
        txtPortionAmount.addActionListener(e -> handleAddPortionFromContext());

        btnClearSelection.addActionListener(e -> foodTable.clearSelection());
        btnQuickAdd100.addActionListener(e -> handleQuickAdd());
        btnAddToDiary.addActionListener(e -> handleAddPortionFromContext());

        btnBackToDiary.addActionListener(e -> {
            if (navigator != null) {
                navigator.navigateToTab(2);
            }
        });

        btnDetails.addActionListener(e -> {
            FoodItem selected = getSelectedFood();
            if (selected != null) {
                showFoodDetailsDialog(selected);
            }
        });

        // Doppio click su una riga per aprire il dialogo avanzato con scelta destinazione e note
        foodTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && foodTable.getSelectedRow() >= 0) {
                    FoodItem selected = getSelectedFood();
                    if (selected != null) {
                        showAddToDiaryDialog(selected);
                    }
                }
            }

            @Override
            public void mousePressed(MouseEvent e) {
                if (!e.isPopupTrigger() && SwingUtilities.isLeftMouseButton(e)
                        && foodTable.rowAtPoint(e.getPoint()) < 0) {
                    foodTable.clearSelection();
                }
                handleContextMenu(e);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                handleContextMenu(e);
            }
        });
    }

    private void updateSelectionContext() {
        FoodItem selected = getSelectedFood();
        if (selected == null) {
            lastContextFoodId = null;
            selectionContextPanel.setVisible(false);
            lblSelectionHint.setVisible(true);
            btnDeleteSelected.setEnabled(false);
            revalidate();
            repaint();
            return;
        }

        boolean foodChanged = !selected.id().equals(lastContextFoodId);
        lastContextFoodId = selected.id();

        lblSelectedFoodTitle.setText(selected.name());
        lblSelectedFoodMeta.setText(String.format("• %s • %s: %s kcal (P %sg • C %sg • G %sg)",
                selected.category().getLabel(),
                selected.per100Label(),
                formatSmartDecimal(selected.kcal100g()),
                formatSmartDecimal(selected.protein100g()),
                formatSmartDecimal(selected.carbs100g()),
                formatSmartDecimal(selected.fat100g())));

        lblPortionUnit.setText("Quantità (" + selected.unitSymbol() + "):");
        String baseAmountStr = selected.isLiquid() ? "150" : "100";
        btnQuickAdd100.setText("Inserisci Porzione Base (" + baseAmountStr + selected.unitSymbol() + ")");

        int[] presetAmounts = selected.isLiquid()
                ? new int[]{50, 100, 150, 250}
                : new int[]{50, 100, 150, 200};
        for (int i = 0; i < quickPresetButtons.length; i++) {
            if (quickPresetButtons[i] != null) {
                quickPresetButtons[i].setText(presetAmounts[i] + selected.unitSymbol());
            }
        }

        if (foodChanged) {
            UiTheme.applyErrorState(txtPortionAmount, false);
            txtPortionAmount.setText(baseAmountStr);
        }

        selectionContextPanel.setVisible(true);
        lblSelectionHint.setVisible(false);
        btnDeleteSelected.setEnabled(true);
        updatePortionPreview();
        revalidate();
        repaint();
    }

    private void updatePortionPreview() {
        FoodItem selected = getSelectedFood();
        if (selected == null) {
            return;
        }
        Double amount = parsePositivePortion();
        if (amount == null) {
            UiTheme.applyErrorState(txtPortionAmount, true);
            lblPortionPreview.setForeground(UiTheme.DANGER_RED);
            lblPortionPreview.setText("Inserisci un numero positivo valido (in " + selected.unitLabel().toLowerCase() + ").");
            return;
        }
        UiTheme.applyErrorState(txtPortionAmount, false);
        NutrientValues nv = selected.calculateForPortion(amount);
        lblPortionPreview.setForeground(UiTheme.PRIMARY);
        lblPortionPreview.setText(String.format(
                "Anteprima %s %s: %s kcal • Proteine %s g • Carbo %s g • Grassi %s g",
                formatSmartDecimal(amount), selected.unitSymbol(),
                formatSmartDecimal(nv.kcal()), formatSmartDecimal(nv.protein()),
                formatSmartDecimal(nv.carbs()), formatSmartDecimal(nv.fat())));
    }

    private void handleAddPortionFromContext() {
        FoodItem selected = getSelectedFood();
        if (selected == null) {
            return;
        }
        Double amount = parsePositivePortion();
        if (amount == null) {
            UiTheme.applyErrorState(txtPortionAmount, true);
            lblPortionPreview.setForeground(UiTheme.DANGER_RED);
            lblPortionPreview.setText("Inserisci una quantità valida > 0 prima di aggiungere al diario.");
            txtPortionAmount.requestFocusInWindow();
            txtPortionAmount.selectAll();
            return;
        }
        UiTheme.applyErrorState(txtPortionAmount, false);
        commitFoodAddition(selected, amount);
    }

    private Double parsePositivePortion() {
        String raw = txtPortionAmount.getText().trim().replace(',', '.');
        try {
            double amount = Double.parseDouble(raw);
            if (Double.isNaN(amount) || Double.isInfinite(amount) || amount <= 0) {
                return null;
            }
            return amount;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private void commitFoodAddition(FoodItem selected, double amount) {
        MealTypeDisplay selMeal = (MealTypeDisplay) cmbActiveMeal.getSelectedItem();
        MealType mt = selMeal != null ? selMeal.mealType() : activeMeal;

        showToast(String.format("Aggiunti %s %s di %s a %s!",
                formatSmartDecimal(amount), selected.unitSymbol(), selected.name(), mt.getLabel()));
        if (navigator != null) {
            navigator.addFoodToDiary(mt, selected, amount, false);
        }
        foodTable.clearSelection();
    }

    private static String formatSmartDecimal(double val) {
        if (Math.abs(val - Math.rint(val)) < 0.05) {
            return String.format("%.0f", val);
        }
        return String.format("%.1f", val);
    }

    private void handleContextMenu(MouseEvent e) {
        if (e.isPopupTrigger()) {
            int row = foodTable.rowAtPoint(e.getPoint());
            if (row >= 0) {
                foodTable.setRowSelectionInterval(row, row);
                FoodItem selected = getSelectedFood();
                if (selected != null) {
                    JPopupMenu menu = new JPopupMenu();

                    JMenuItem itemAdd = new JMenuItem("Aggiungi al Diario Pasti...");
                    itemAdd.setIcon(IconHelper.getVectorIcon("diary", 13, UiTheme.PRIMARY));
                    itemAdd.addActionListener(ev -> showAddToDiaryDialog(selected));
                    menu.add(itemAdd);

                    JMenuItem itemPreselect = new JMenuItem("Preseleziona nel Diario ->");
                    itemPreselect.setIcon(IconHelper.getVectorIcon("target", 13, UiTheme.PRIMARY));
                    itemPreselect.addActionListener(ev -> {
                        if (navigator != null) navigator.preselectFoodInDiary(selected);
                    });
                    menu.add(itemPreselect);

                    menu.addSeparator();

                    JMenuItem itemDetails = new JMenuItem("Scheda Nutrizionale Completa");
                    itemDetails.setIcon(IconHelper.getVectorIcon("food", 13, UiTheme.PRIMARY));
                    itemDetails.addActionListener(ev -> showFoodDetailsDialog(selected));
                    menu.add(itemDetails);

                    JMenuItem itemDelete = new JMenuItem("Elimina dal Database");
                    itemDelete.setIcon(IconHelper.getVectorIcon("delete", 13, UiTheme.DANGER_RED));
                    itemDelete.addActionListener(ev -> handleDeleteSelected());
                    menu.add(itemDelete);

                    menu.show(e.getComponent(), e.getX(), e.getY());
                }
            }
        }
    }

    public FoodItem getSelectedFood() {
        int viewRow = foodTable.getSelectedRow();
        if (viewRow < 0) return null;
        int modelRow = foodTable.convertRowIndexToModel(viewRow);
        String id = (String) tableModel.getValueAt(modelRow, 0);
        return foodRepository.findById(id).orElse(null);
    }

    /**
     * Dialog interattivo avanzato per aggiungere l'alimento selezionato al diario pasti
     * con anteprima dei macronutrienti in tempo reale e bottoni stile CSS.
     */
    public void showAddToDiaryDialog(FoodItem food) {
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Aggiungi al Diario Pasti", true);
        dialog.setLayout(new BorderLayout(12, 12));
        dialog.getContentPane().setBackground(UiTheme.BG_APP);

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(new EmptyBorder(16, 20, 16, 20));
        content.setBackground(UiTheme.BG_APP);

        // Header alimento
        JPanel headerCard = new JPanel(new BorderLayout(8, 4));
        headerCard.setBackground(UiTheme.CARD_BG);
        headerCard.setBorder(new CompoundBorder(
                BorderFactory.createMatteBorder(0, 4, 0, 0, UiTheme.PRIMARY),
                new EmptyBorder(10, 14, 10, 14)
        ));

        JLabel lblName = new JLabel(food.name());
        lblName.setFont(new Font("Segoe UI", Font.BOLD, 16));
        lblName.setForeground(UiTheme.TEXT_MAIN);

        JLabel lblCategory = new JLabel(food.category().getLabel() + " • Valori standard per " + food.per100Label() + ":");
        lblCategory.setFont(UiTheme.FONT_METRIC_SUB);
        lblCategory.setForeground(UiTheme.TEXT_MUTED);

        JLabel lblRef100 = new JLabel(String.format("%.0f kcal | Proteine: %.1fg | Carbo: %.1fg | Grassi: %.1fg | Fibre: %.1fg",
                food.kcal100g(), food.protein100g(), food.carbs100g(), food.fat100g(), food.fiber100g()));
        lblRef100.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblRef100.setForeground(UiTheme.PRIMARY_DARK);

        headerCard.add(lblName, BorderLayout.NORTH);
        headerCard.add(lblCategory, BorderLayout.CENTER);
        headerCard.add(lblRef100, BorderLayout.SOUTH);
        content.add(headerCard);
        content.add(Box.createVerticalStrut(12));

        // Selezione Pasto
        JPanel mealPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        mealPanel.setBackground(UiTheme.CARD_BG);
        mealPanel.setBorder(UiTheme.createCardBorder());

        JLabel lblMeal = new JLabel("Assegna al Pasto:");
        lblMeal.setFont(UiTheme.FONT_LABEL_BOLD);
        mealPanel.add(lblMeal);

        JComboBox<MealTypeDisplay> cmbMeal = new JComboBox<>();
        populateMealCombo(cmbMeal);
        cmbMeal.setSelectedIndex(2); // Default: Pranzo
        for (int i = 0; i < cmbMeal.getItemCount(); i++) {
            MealTypeDisplay mtd = cmbMeal.getItemAt(i);
            if (mtd != null && mtd.mealType() == activeMeal) {
                cmbMeal.setSelectedIndex(i);
                break;
            }
        }
        UiTheme.applyFieldStyle(cmbMeal);
        cmbMeal.setBackground(Color.WHITE);
        mealPanel.add(cmbMeal);

        content.add(mealPanel);
        content.add(Box.createVerticalStrut(12));

        // Selezione Quantità / Porzione
        JPanel gramPanel = new JPanel(new BorderLayout(8, 8));
        gramPanel.setBackground(UiTheme.CARD_BG);
        gramPanel.setBorder(UiTheme.createCardBorder());

        JPanel gramInputRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        gramInputRow.setBackground(UiTheme.CARD_BG);
        JLabel lblGrams = new JLabel("Quantità (" + food.unitSymbol() + "):");
        lblGrams.setFont(UiTheme.FONT_LABEL_BOLD);
        gramInputRow.add(lblGrams);

        String defaultAmountStr = food.isLiquid() ? "150" : "100";
        JTextField txtDialogGrams = new JTextField(defaultAmountStr, 6);
        UiTheme.applyFieldStyle(txtDialogGrams);
        gramInputRow.add(txtDialogGrams);

        // Sub-pannello calcolo live
        JLabel lblLivePortion = new JLabel("", JLabel.CENTER);
        lblLivePortion.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblLivePortion.setForeground(UiTheme.PRIMARY);

        Runnable updatePortionPreview = () -> {
            try {
                double amount = Double.parseDouble(txtDialogGrams.getText().trim().replace(',', '.'));
                NutrientValues nv = food.calculateForPortion(amount);
                lblLivePortion.setText(String.format("Porzione da %.0f %s: %.0f kcal • Proteine: %.1fg • Carbo: %.1fg • Grassi: %.1fg",
                        amount, food.unitSymbol(), nv.kcal(), nv.protein(), nv.carbs(), nv.fat()));
            } catch (Exception ex) {
                lblLivePortion.setText("Inserisci un valore numerico valido in " + food.unitLabel().toLowerCase());
            }
        };

        // Pulsanti rapidi adattivi con pill styling
        int[] quickAmounts = food.isLiquid()
                ? new int[]{15, 50, 100, 150, 200, 250}
                : new int[]{50, 100, 150, 200, 250, 300};

        for (int qa : quickAmounts) {
            String pillLabel = qa + food.unitSymbol();
            if (food.isLiquid()) {
                if (qa == 15) pillLabel = "15ml (Cucchiaio)";
                else if (qa == 150) pillLabel = "150ml (Bicchiere)";
                else if (qa == 200) pillLabel = "200ml (Tazza)";
            }
            JButton btnQ = UiTheme.createPillButton(pillLabel);
            final int chosen = qa;
            btnQ.addActionListener(e -> {
                txtDialogGrams.setText(String.valueOf(chosen));
                updatePortionPreview.run();
            });
            gramInputRow.add(btnQ);
        }

        txtDialogGrams.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { updatePortionPreview.run(); }
            @Override public void removeUpdate(DocumentEvent e) { updatePortionPreview.run(); }
            @Override public void changedUpdate(DocumentEvent e) { updatePortionPreview.run(); }
        });

        updatePortionPreview.run();

        gramPanel.add(gramInputRow, BorderLayout.NORTH);
        gramPanel.add(lblLivePortion, BorderLayout.SOUTH);
        content.add(gramPanel);

        dialog.add(content, BorderLayout.CENTER);

        // Barra pulsanti azioni
        JPanel bottomButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        bottomButtons.setBackground(UiTheme.BG_APP);

        JButton btnAddAndGo = UiTheme.createPrimaryButton("Aggiungi e Vai al Diario ->");
        btnAddAndGo.setIcon(IconHelper.getVectorIcon("check", 12, Color.WHITE));
        JButton btnAddAndStay = UiTheme.createSecondaryButton("Aggiungi e Resta qui");
        btnAddAndStay.setIcon(IconHelper.getVectorIcon("plus", 12, UiTheme.TEXT_MAIN));
        JButton btnCancel = UiTheme.createSecondaryButton("Annulla");

        btnAddAndGo.addActionListener(e -> {
            try {
                double grams = Double.parseDouble(txtDialogGrams.getText().trim().replace(',', '.'));
                if (grams <= 0) throw new NumberFormatException();
                MealTypeDisplay mtd = (MealTypeDisplay) cmbMeal.getSelectedItem();
                if (mtd != null && navigator != null) {
                    setActiveMeal(mtd.mealType());
                    navigator.addFoodToDiary(mtd.mealType(), food, grams, true);
                    dialog.dispose();
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dialog, "Inserisci una quantità valida (es. 150).", "Errore", JOptionPane.ERROR_MESSAGE);
            }
        });

        btnAddAndStay.addActionListener(e -> {
            try {
                double grams = Double.parseDouble(txtDialogGrams.getText().trim().replace(',', '.'));
                if (grams <= 0) throw new NumberFormatException();
                MealTypeDisplay mtd = (MealTypeDisplay) cmbMeal.getSelectedItem();
                if (mtd != null && navigator != null) {
                    setActiveMeal(mtd.mealType());
                    navigator.addFoodToDiary(mtd.mealType(), food, grams, false);
                    dialog.dispose();
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dialog, "Inserisci una quantità valida (es. 150).", "Errore", JOptionPane.ERROR_MESSAGE);
            }
        });

        btnCancel.addActionListener(e -> dialog.dispose());

        bottomButtons.add(btnCancel);
        bottomButtons.add(btnAddAndStay);
        bottomButtons.add(btnAddAndGo);

        dialog.add(bottomButtons, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void handleQuickAdd() {
        FoodItem selected = getSelectedFood();
        if (selected == null) {
            return;
        }
        double amount = selected.isLiquid() ? 150 : 100;
        commitFoodAddition(selected, amount);
    }

    private record MealTypeDisplay(MealType mealType, String display) {
        @Override
        public String toString() {
            return display;
        }
    }

    private void showFoodDetailsDialog(FoodItem item) {
        String msg = String.format(
                "%s\n"
                        + "──────────────────────────────\n"
                        + "• Categoria: %s\n"
                        + "• Unità di Misura: %s (%s)\n"
                        + "• Calorie: %.1f kcal / %s\n"
                        + "• Proteine: %.1f g\n"
                        + "• Carboidrati: %.1f g\n"
                        + "• Grassi: %.1f g\n"
                        + "• Fibre: %.1f g\n"
                        + "──────────────────────────────\n"
                        + "Vuoi aggiungere questo alimento al diario?",
                item.name(), item.category().getLabel(), item.unitLabel(), item.unitSymbol(),
                item.kcal100g(), item.per100Label(),
                item.protein100g(), item.carbs100g(), item.fat100g(), item.fiber100g()
        );

        int choice = JOptionPane.showConfirmDialog(this, msg, "Scheda Nutrizionale - " + item.name(),
                JOptionPane.YES_NO_OPTION, JOptionPane.INFORMATION_MESSAGE);

        if (choice == JOptionPane.YES_OPTION) {
            showAddToDiaryDialog(item);
        }
    }

    public void setSearchQuery(String query, FoodCategory category) {
        txtSearch.setText(query != null ? query : "");
        if (category != null) {
            cmbCategoryFilter.setSelectedItem(category.getLabel());
        } else {
            cmbCategoryFilter.setSelectedIndex(0);
        }
        refreshTable();
    }

    public void showToast(String message) {
        lblCatalogFeedback.setText(message);
        if (feedbackTimer != null && feedbackTimer.isRunning()) {
            feedbackTimer.stop();
        }
        feedbackTimer = new Timer(3000, e -> lblCatalogFeedback.setText(""));
        feedbackTimer.setRepeats(false);
        feedbackTimer.start();
    }

    public void refreshTable() {
        String query = txtSearch.getText().trim();
        int catIndex = cmbCategoryFilter.getSelectedIndex();
        FoodCategory selectedCat = (catIndex > 0) ? FoodCategory.values()[catIndex - 1] : null;

        List<FoodItem> items = foodRepository.search(query, selectedCat);

        tableModel.setRowCount(0);
        for (FoodItem item : items) {
            tableModel.addRow(new Object[]{
                    item.id(),
                    item.name(),
                    item.category().getLabel(),
                    item.unitSymbol(),
                    item.kcal100g(),
                    item.protein100g(),
                    item.carbs100g(),
                    item.fat100g(),
                    item.fiber100g()
            });
        }

        lblCount.setText(String.format("Alimenti visualizzati: %d (di %d totali)", items.size(), foodRepository.count()));
        foodTable.clearSelection();
        updateSelectionContext();
    }

    private void handleAddFood() {
        lblNewFoodError.setText(" ");
        UiTheme.applyErrorState(txtNewName, false);
        UiTheme.applyErrorState(txtNewKcal, false);
        UiTheme.applyErrorState(txtNewProtein, false);
        UiTheme.applyErrorState(txtNewCarbs, false);
        UiTheme.applyErrorState(txtNewFat, false);
        UiTheme.applyErrorState(txtNewFiber, false);

        String name = txtNewName.getText().trim();
        if (name.isEmpty()) {
            UiTheme.applyErrorState(txtNewName, true);
            lblNewFoodError.setText("Inserisci il nome dell'alimento.");
            return;
        }

        try {
            double kcal = parseDoubleField(txtNewKcal, "Kcal");
            double protein = parseDoubleField(txtNewProtein, "Proteine");
            double carbs = parseDoubleField(txtNewCarbs, "Carboidrati");
            double fat = parseDoubleField(txtNewFat, "Grassi");
            double fiber = txtNewFiber.getText().trim().isEmpty() ? 0.0 : parseDoubleField(txtNewFiber, "Fibre");

            FoodCategory category = (FoodCategory) cmbNewCategory.getSelectedItem();
            PortionUnit unit = (PortionUnit) cmbNewUnit.getSelectedItem();

            FoodItem newItem = new FoodItem(null, name, category, unit, kcal, protein, carbs, fat, fiber);
            foodRepository.save(newItem);

            txtNewName.setText("");
            txtNewKcal.setText("");
            txtNewProtein.setText("");
            txtNewCarbs.setText("");
            txtNewFat.setText("");
            txtNewFiber.setText("");

            refreshTable();
            if (onDatabaseChanged != null) {
                onDatabaseChanged.run();
            }

            showToast("Alimento '" + name + "' aggiunto con successo al database!");

        } catch (IllegalArgumentException ex) {
            lblNewFoodError.setText("Valori nutrizionali non validi (" + ex.getMessage() + "): inserisci numeri >= 0.");
        }
    }

    private double parseDoubleField(JTextField tf, String fieldName) {
        String t = tf.getText().trim().replace(',', '.');
        if (t.isEmpty()) {
            UiTheme.applyErrorState(tf, true);
            throw new IllegalArgumentException(fieldName + " mancante");
        }
        try {
            double val = Double.parseDouble(t);
            if (Double.isNaN(val) || Double.isInfinite(val) || val < 0) {
                UiTheme.applyErrorState(tf, true);
                throw new IllegalArgumentException(fieldName + " negativo");
            }
            return val;
        } catch (NumberFormatException ex) {
            UiTheme.applyErrorState(tf, true);
            throw new IllegalArgumentException(fieldName + " non numerico");
        }
    }

    private void handleDeleteSelected() {
        int selectedRow = foodTable.getSelectedRow();
        if (selectedRow < 0) {
            JOptionPane.showMessageDialog(this, "Seleziona prima una riga da eliminare dalla tabella.",
                    "Nessuna Selezione", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int modelRow = foodTable.convertRowIndexToModel(selectedRow);
        String id = (String) tableModel.getValueAt(modelRow, 0);
        String name = (String) tableModel.getValueAt(modelRow, 1);

        int confirm = JOptionPane.showConfirmDialog(this,
                "Sei sicuro di voler eliminare '" + name + "' dal database?",
                "Conferma Eliminazione", JOptionPane.YES_NO_OPTION);

        if (confirm == JOptionPane.YES_OPTION) {
            foodRepository.delete(id);
            refreshTable();
            if (onDatabaseChanged != null) {
                onDatabaseChanged.run();
            }
            showToast("Alimento '" + name + "' eliminato");
        }
    }

    public JTable getFoodTable() {
        return foodTable;
    }

    public JPanel getSelectionContextPanel() {
        return selectionContextPanel;
    }

    public boolean isSelectionContextVisible() {
        return selectionContextPanel.isVisible();
    }

    public String getSelectedFoodTitleText() {
        return lblSelectedFoodTitle.getText();
    }

    public JLabel getSelectedFoodTitleLabel() {
        return lblSelectedFoodTitle;
    }

    public JTextField getPortionAmountField() {
        return txtPortionAmount;
    }

    public JButton getAddToDiaryButton() {
        return btnAddToDiary;
    }

    public JButton getQuickAddBaseButton() {
        return btnQuickAdd100;
    }

    public JComboBox<?> getActiveMealComboBox() {
        return cmbActiveMeal;
    }

    public String getPortionPreviewText() {
        return lblPortionPreview.getText();
    }

    public String getCatalogFeedbackText() {
        return lblCatalogFeedback.getText();
    }
}

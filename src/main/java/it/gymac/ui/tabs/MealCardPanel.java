package it.gymac.ui.tabs;

import com.formdev.flatlaf.FlatClientProperties;
import it.gymac.domain.*;
import it.gymac.service.DiaryService;
import it.gymac.service.FrequentFoodService;
import it.gymac.ui.ViewNavigator;
import it.gymac.ui.theme.IconHelper;
import it.gymac.ui.theme.UiTheme;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.awt.dnd.DropTarget;
import java.awt.dnd.DropTargetAdapter;
import java.awt.dnd.DropTargetDragEvent;
import java.awt.dnd.DropTargetDropEvent;
import java.awt.dnd.DropTargetEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * Componente grafico modulare per una singola Meal Card (Colazione, Spuntino, Pranzo, Merenda, Cena).
 * Ottimizzato per evitare scrollpane annidati (lo scroll è gestito in modo fluido a livello di container).
 */
public class MealCardPanel extends JPanel {

    private final MealType mealType;
    private final DiaryService diaryService;
    private final ViewNavigator navigator;
    private final Runnable onAddRequested;

    // Header & Progress Bar Kcal + Macronutrienti
    private final JLabel lblMealTitle = new JLabel();
    private final JLabel lblTargetStats = new JLabel();
    private final JLabel lblDeltaStats = new JLabel();
    private final JProgressBar barMealProgress = new JProgressBar(0, 100);
    private final JProgressBar barMealProtein = createCompactMacroBar(UiTheme.MACRO_PROTEIN);
    private final JProgressBar barMealCarbs = createCompactMacroBar(UiTheme.MACRO_CARBS);
    private final JProgressBar barMealFat = createCompactMacroBar(UiTheme.MACRO_FAT);
    private int cardUpdateCount = 0;

    // Pulsanti Header (secondari per rispettare l'unica Primary CTA della vista Diario)
    private final JButton btnAdd = UiTheme.createOutlineAccentButton("Aggiungi");
    private final JButton btnSuggest = UiTheme.createSecondaryButton("Suggerisci Pasto");
    private final JButton btnCopyYesterdayMeal = UiTheme.createPillButton("Copia Ieri");

    // Centro: CardLayout tra Tabella ed Empty State con chip
    private final JPanel centerContainer = new JPanel(new CardLayout());
    private final DefaultTableModel tableModel;
    private final JTable entriesTable;
    private final JPanel tableWrapper = new JPanel(new BorderLayout());

    // Empty state panel
    private final JPanel emptyStatePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, UiTheme.SPACE_8, UiTheme.SPACE_8));

    // Riga Quick-Add Chips (sotto il titolo, accanto a "Copia Ieri")
    private final JPanel quickChipsContainer = new JPanel(new FlowLayout(FlowLayout.LEFT, UiTheme.SPACE_8, 0));
    private String lastQuickChipsSignature = "";

    // Footer subtotali
    private final JLabel lblSubtotals = new JLabel("Totale pasto: 0 kcal");
    private final JButton btnClearMeal = UiTheme.createPillButton("Svuota pasto");

    // Drag & Drop nativo Swing (TransferHandler)
    public static final DataFlavor MEAL_ENTRY_FLAVOR =
            new DataFlavor(MealEntryDragPayload.class, "GymAC MealEntry Payload");
    private static MealType activeDragSourceMeal;
    private final Border normalCardBorder;
    private final Border dropHighlightBorder;
    private final MealCardTransferHandler cardTransferHandler = new MealCardTransferHandler();

    public record MealEntryDragPayload(MealType sourceMeal, String entryId, String foodName) {
    }

    public MealCardPanel(MealType mealType, DiaryService diaryService, ViewNavigator navigator, Runnable onAddRequested) {
        this.mealType = mealType;
        this.diaryService = diaryService;
        this.navigator = navigator;
        this.onAddRequested = onAddRequested;

        this.normalCardBorder = new CompoundBorder(
                new EmptyBorder(0, 0, UiTheme.SPACE_8, 0),
                new CompoundBorder(
                        BorderFactory.createMatteBorder(0, UiTheme.SPACE_4, 0, 0, getMealColor()),
                        new CompoundBorder(
                                new LineBorder(UiTheme.BORDER, 1, true),
                                new EmptyBorder(UiTheme.SPACE_8, UiTheme.SPACE_12, UiTheme.SPACE_8, UiTheme.SPACE_12)
                        )
                )
        );
        this.dropHighlightBorder = new CompoundBorder(
                new EmptyBorder(0, 0, UiTheme.SPACE_8, 0),
                new CompoundBorder(
                        BorderFactory.createMatteBorder(0, UiTheme.SPACE_4, 0, 0, UiTheme.PRIMARY),
                        new CompoundBorder(
                                new LineBorder(UiTheme.PRIMARY, 2, true),
                                new EmptyBorder(UiTheme.SPACE_8 - 1, UiTheme.SPACE_12 - 1, UiTheme.SPACE_8 - 1, UiTheme.SPACE_12 - 1)
                        )
                )
        );

        setLayout(new BorderLayout(UiTheme.SPACE_4, UiTheme.SPACE_4));
        setBackground(UiTheme.CARD_BG);
        setBorder(normalCardBorder);

        // Inizializza tabella
        String[] cols = {"ID", "Alimento", "Quantità", "Kcal", "Proteine", "Carbo", "Grassi", "Modifica", "Sposta", "Elimina"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        entriesTable = new JTable(tableModel);
        entriesTable.setFont(UiTheme.FONT_REGULAR);
        entriesTable.setRowHeight(28);
        entriesTable.setShowGrid(false);
        entriesTable.setIntercellSpacing(new Dimension(0, 0));
        entriesTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        entriesTable.setSelectionBackground(new Color(239, 246, 255));
        entriesTable.setSelectionForeground(UiTheme.PRIMARY_DARK);

        entriesTable.getTableHeader().setFont(UiTheme.FONT_LABEL_BOLD);
        entriesTable.getTableHeader().setBackground(new Color(248, 250, 252));
        entriesTable.getTableHeader().setForeground(UiTheme.TEXT_MUTED);
        entriesTable.getTableHeader().setPreferredSize(new Dimension(0, 28));
        entriesTable.getTableHeader().setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.BORDER));

        // Nascondi colonna ID
        entriesTable.removeColumn(entriesTable.getColumnModel().getColumn(0));

        // Larghezze (delle 9 colonne visibili)
        entriesTable.getColumnModel().getColumn(0).setPreferredWidth(170); // Nome
        entriesTable.getColumnModel().getColumn(1).setPreferredWidth(70);  // Quantità (g / ml)
        entriesTable.getColumnModel().getColumn(2).setPreferredWidth(55);  // Kcal
        entriesTable.getColumnModel().getColumn(3).setPreferredWidth(50);  // Prot
        entriesTable.getColumnModel().getColumn(4).setPreferredWidth(50);  // Carbo
        entriesTable.getColumnModel().getColumn(5).setPreferredWidth(50);  // Grassi
        entriesTable.getColumnModel().getColumn(6).setPreferredWidth(55);  // Tasto Modifica
        entriesTable.getColumnModel().getColumn(7).setPreferredWidth(60);  // Tasto Sposta
        entriesTable.getColumnModel().getColumn(8).setPreferredWidth(50);  // Tasto Elimina

        // Renderer Nome Alimento
        DefaultTableCellRenderer nameRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                l.setFont(UiTheme.FONT_LABEL_BOLD);
                l.setForeground(UiTheme.TEXT_MAIN);
                l.setBorder(new EmptyBorder(0, 6, 0, 4));
                if (!isSelected) {
                    l.setBackground(row % 2 == 0 ? Color.WHITE : new Color(248, 250, 252));
                }
                return l;
            }
        };
        entriesTable.getColumnModel().getColumn(0).setCellRenderer(nameRenderer);

        // Renderer Quantità con risalto unità ml/g
        DefaultTableCellRenderer qtyRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                l.setHorizontalAlignment(RIGHT);
                l.setFont(UiTheme.FONT_BADGE);
                String valStr = String.valueOf(value);
                if (valStr.endsWith("ml")) {
                    l.setForeground(new Color(2, 132, 199)); // Blu per millilitri
                } else {
                    l.setForeground(UiTheme.TEXT_MAIN);
                }
                if (!isSelected) {
                    l.setBackground(row % 2 == 0 ? Color.WHITE : new Color(248, 250, 252));
                }
                return l;
            }
        };
        entriesTable.getColumnModel().getColumn(1).setCellRenderer(qtyRenderer);

        // Allineamento celle numeriche a destra
        DefaultTableCellRenderer rightRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                setHorizontalAlignment(JLabel.RIGHT);
                if (!isSelected) {
                    c.setBackground(row % 2 == 0 ? Color.WHITE : new Color(248, 250, 252));
                }
                return c;
            }
        };
        for (int i = 2; i <= 5; i++) {
            entriesTable.getColumnModel().getColumn(i).setCellRenderer(rightRenderer);
        }

        // Renderer per azioni Modifica, Sposta ed Elimina con stile a pulsante e icone vettoriali
        DefaultTableCellRenderer actionRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                l.setHorizontalAlignment(CENTER);
                l.setFont(UiTheme.FONT_BADGE);
                if (column == 6) { // Modifica
                    l.setForeground(UiTheme.AMBER);
                    l.setText("Modifica");
                    l.setIcon(IconHelper.getVectorIcon("edit", 11, UiTheme.AMBER));
                } else if (column == 7) { // Sposta
                    l.setForeground(UiTheme.PRIMARY);
                    l.setText("Sposta");
                    l.setIcon(IconHelper.getVectorIcon("move", 11, UiTheme.PRIMARY));
                } else if (column == 8) { // Elimina
                    l.setForeground(UiTheme.DANGER_RED);
                    l.setText("Elimina");
                    l.setIcon(IconHelper.getVectorIcon("delete", 11, UiTheme.DANGER_RED));
                }
                if (!isSelected) {
                    l.setBackground(row % 2 == 0 ? Color.WHITE : new Color(248, 250, 252));
                }
                return l;
            }
        };
        entriesTable.getColumnModel().getColumn(6).setCellRenderer(actionRenderer);
        entriesTable.getColumnModel().getColumn(7).setCellRenderer(actionRenderer);
        entriesTable.getColumnModel().getColumn(8).setCellRenderer(actionRenderer);

        // Icone per i pulsanti
        btnAdd.setIcon(IconHelper.getVectorIcon("plus", UiTheme.SPACE_12, UiTheme.PRIMARY_DARK));
        btnSuggest.setIcon(IconHelper.getVectorIcon("sparkle", UiTheme.SPACE_12, UiTheme.ACCENT_GREEN));
        btnCopyYesterdayMeal.setIcon(IconHelper.getVectorIcon("copy", UiTheme.SPACE_12, UiTheme.TEXT_MAIN));
        btnClearMeal.setIcon(IconHelper.getVectorIcon("delete", UiTheme.SPACE_12, UiTheme.DANGER_RED));

        initLayout();
        initListeners();
        initDragAndDrop();
    }

    private void initLayout() {
        // 1. Header Card + Riga Quick-Add Chips sotto il titolo (accanto a "Copia Ieri")
        JPanel headerWrapper = new JPanel(new BorderLayout(0, UiTheme.SPACE_4));
        headerWrapper.setBackground(UiTheme.CARD_BG);

        JPanel headerPanel = new JPanel(new BorderLayout(UiTheme.SPACE_8, 0));
        headerPanel.setBackground(UiTheme.CARD_BG);

        JPanel leftHeader = new JPanel(new FlowLayout(FlowLayout.LEFT, UiTheme.SPACE_8, 0));
        leftHeader.setBackground(UiTheme.CARD_BG);

        lblMealTitle.setText(mealType.getLabel().toUpperCase());
        lblMealTitle.setIcon(IconHelper.getMealIcon(mealType, UiTheme.SPACE_16));
        lblMealTitle.setFont(UiTheme.FONT_CARD_TITLE);
        lblMealTitle.setForeground(UiTheme.TEXT_MAIN);
        leftHeader.add(lblMealTitle);

        lblTargetStats.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblTargetStats.setForeground(UiTheme.PRIMARY);
        leftHeader.add(lblTargetStats);

        lblDeltaStats.setFont(UiTheme.FONT_METRIC_SUB);
        lblDeltaStats.setForeground(UiTheme.TEXT_MUTED);
        leftHeader.add(lblDeltaStats);

        JPanel rightHeader = new JPanel(new FlowLayout(FlowLayout.RIGHT, UiTheme.SPACE_8, 0));
        rightHeader.setBackground(UiTheme.CARD_BG);

        barMealProgress.setPreferredSize(new Dimension(80, UiTheme.SPACE_16));
        barMealProgress.setUI(new UiTheme.ModernProgressBarUI(UiTheme.MACRO_KCAL, UiTheme.CARD_SUB, UiTheme.SPACE_8));
        barMealProgress.setStringPainted(true);
        barMealProgress.setFont(new Font("Segoe UI", Font.BOLD, 9));
        barMealProgress.setBorder(null);

        rightHeader.add(barMealProgress);
        rightHeader.add(btnSuggest);
        rightHeader.add(btnAdd);

        headerPanel.add(leftHeader, BorderLayout.WEST);
        headerPanel.add(rightHeader, BorderLayout.EAST);

        // Riga Quick-Add Chips appena sotto il titolo, accanto a "Copia Ieri"
        JPanel quickAddRow = new JPanel(new FlowLayout(FlowLayout.LEFT, UiTheme.SPACE_4, 2));
        quickAddRow.setBackground(UiTheme.BG_APP);
        quickAddRow.setBorder(new CompoundBorder(
                new LineBorder(UiTheme.BORDER, 1, true),
                new EmptyBorder(2, UiTheme.SPACE_8, 2, UiTheme.SPACE_8)
        ));

        quickAddRow.add(btnCopyYesterdayMeal);

        JLabel lblQuickPrefix = new JLabel("Rapidi:");
        lblQuickPrefix.setFont(UiTheme.FONT_METRIC_SUB);
        lblQuickPrefix.setForeground(UiTheme.TEXT_MUTED);
        lblQuickPrefix.setIcon(IconHelper.getVectorIcon("bolt", UiTheme.SPACE_12, UiTheme.PRIMARY));
        quickAddRow.add(lblQuickPrefix);

        quickChipsContainer.setOpaque(false);
        quickAddRow.add(quickChipsContainer);

        headerWrapper.add(headerPanel, BorderLayout.NORTH);
        headerWrapper.add(quickAddRow, BorderLayout.SOUTH);
        add(headerWrapper, BorderLayout.NORTH);

        populateQuickAddChips();

        // 2. Centro: CardLayout tra Tabella ed Empty State con chip
        centerContainer.setBackground(UiTheme.CARD_BG);

        // Wrapper tabella con intestazione senza JScrollPane annidato che cattura la rotellina del mouse
        tableWrapper.setBackground(UiTheme.CARD_BG);
        tableWrapper.setBorder(new LineBorder(UiTheme.BORDER, 1));
        tableWrapper.add(entriesTable.getTableHeader(), BorderLayout.NORTH);
        tableWrapper.add(entriesTable, BorderLayout.CENTER);

        centerContainer.add(tableWrapper, "TABLE");

        // Scheda Empty State con Chip Rapidi
        emptyStatePanel.setBackground(new Color(248, 250, 252));
        emptyStatePanel.setBorder(new CompoundBorder(
                new LineBorder(new Color(241, 245, 249), 1, true),
                new EmptyBorder(UiTheme.SPACE_4, UiTheme.SPACE_8, UiTheme.SPACE_4, UiTheme.SPACE_8)
        ));
        centerContainer.add(emptyStatePanel, "EMPTY");

        add(centerContainer, BorderLayout.CENTER);

        // 3. Footer Progress Bar Macronutrienti + Subtotali
        JPanel footerWrapper = new JPanel(new BorderLayout(0, UiTheme.SPACE_4));
        footerWrapper.setBackground(UiTheme.CARD_BG);

        JPanel macroBarsStrip = new JPanel(new GridLayout(1, 3, UiTheme.SPACE_8, 0));
        macroBarsStrip.setBackground(UiTheme.CARD_BG);
        macroBarsStrip.add(barMealProtein);
        macroBarsStrip.add(barMealCarbs);
        macroBarsStrip.add(barMealFat);

        JPanel footerPanel = new JPanel(new BorderLayout(UiTheme.SPACE_8, 0));
        footerPanel.setBackground(UiTheme.CARD_BG);
        lblSubtotals.setFont(UiTheme.FONT_LABEL_BOLD);
        lblSubtotals.setForeground(UiTheme.TEXT_MAIN);
        footerPanel.add(lblSubtotals, BorderLayout.WEST);

        btnClearMeal.setForeground(UiTheme.DANGER_RED);
        btnClearMeal.setToolTipText("Rimuove tutti gli alimenti registrati in questo pasto");
        btnClearMeal.addActionListener(e -> {
            int res = JOptionPane.showConfirmDialog(this,
                    "Vuoi svuotare tutti gli alimenti da " + mealType.getLabel() + "?",
                    "Svuota Pasto", JOptionPane.YES_NO_OPTION);
            if (res == JOptionPane.YES_OPTION) {
                diaryService.clearMeal(mealType);
            }
        });
        footerPanel.add(btnClearMeal, BorderLayout.EAST);

        footerWrapper.add(macroBarsStrip, BorderLayout.NORTH);
        footerWrapper.add(footerPanel, BorderLayout.SOUTH);
        add(footerWrapper, BorderLayout.SOUTH);
    }

    private static JProgressBar createCompactMacroBar(Color fillColor) {
        JProgressBar bar = new JProgressBar(0, 100);
        bar.setPreferredSize(new Dimension(0, 14));
        bar.setUI(new UiTheme.ModernProgressBarUI(fillColor, UiTheme.CARD_SUB, UiTheme.SPACE_8));
        bar.setStringPainted(true);
        bar.setFont(new Font("Segoe UI", Font.BOLD, 9));
        bar.setBorder(null);
        return bar;
    }

    private void initListeners() {
        btnAdd.addActionListener(e -> {
            if (onAddRequested != null) {
                onAddRequested.run();
            }
        });

        btnSuggest.addActionListener(e -> showSmartSuggestDialog());

        btnCopyYesterdayMeal.setToolTipText("Copia solo questo pasto dal giorno precedente");
        btnCopyYesterdayMeal.addActionListener(e -> {
            boolean ok = diaryService.copyMealFromYesterday(mealType);
            if (!ok) {
                JOptionPane.showMessageDialog(this,
                        "Nessun alimento registrato in " + mealType.getLabel() + " ieri.",
                        "Copia Pasto da Ieri", JOptionPane.INFORMATION_MESSAGE);
            }
        });

        // Click su tabella per modificare, spostare o eliminare
        entriesTable.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                int row = entriesTable.rowAtPoint(e.getPoint());
                int viewCol = entriesTable.columnAtPoint(e.getPoint());
                if (row >= 0 && viewCol >= 0) {
                    int modelRow = entriesTable.convertRowIndexToModel(row);
                    int modelCol = entriesTable.convertColumnIndexToModel(viewCol);
                    String entryId = (String) tableModel.getValueAt(modelRow, 0);
                    String foodName = (String) tableModel.getValueAt(modelRow, 1);
                    String currentPortion = (String) tableModel.getValueAt(modelRow, 2);

                    if (e.getClickCount() == 2) {
                        showEditAmountDialog(entryId, foodName, currentPortion);
                    } else if (modelCol == 7) { // Colonna "Modifica"
                        showEditAmountDialog(entryId, foodName, currentPortion);
                    } else if (modelCol == 8) { // Colonna "Sposta"
                        showMovePopupMenu(entriesTable, e.getX(), e.getY(), entryId, foodName);
                    } else if (modelCol == 9) { // Colonna "Elimina"
                        diaryService.removeEntry(mealType, entryId);
                    }
                }
            }
        });

        // Cursore a mano quando si passa sopra le colonne azione
        entriesTable.addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            @Override
            public void mouseMoved(java.awt.event.MouseEvent e) {
                int viewCol = entriesTable.columnAtPoint(e.getPoint());
                if (viewCol >= 0) {
                    int modelCol = entriesTable.convertColumnIndexToModel(viewCol);
                    if (modelCol == 7 || modelCol == 8 || modelCol == 9) {
                        entriesTable.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                        return;
                    }
                }
                entriesTable.setCursor(Cursor.getDefaultCursor());
            }
        });
    }

    private void showEditAmountDialog(String entryId, String foodName, String currentPortion) {
        String numOnly = currentPortion != null ? currentPortion.replaceAll("[^0-9.]", "").trim() : "100";
        String res = JOptionPane.showInputDialog(this,
                "Modifica la quantità per '" + foodName + "':",
                numOnly);
        if (res != null && !res.trim().isEmpty()) {
            try {
                double val = Double.parseDouble(res.trim().replace(',', '.'));
                if (val > 0) {
                    diaryService.updateEntryAmount(mealType, entryId, val);
                } else {
                    JOptionPane.showMessageDialog(this, "La quantità deve essere maggiore di zero.", "Errore", JOptionPane.ERROR_MESSAGE);
                }
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Inserisci un numero valido (es. 150).", "Errore", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void showMovePopupMenu(Component invoker, int x, int y, String entryId, String foodName) {
        JPopupMenu menu = new JPopupMenu("Sposta in un altro pasto");
        JMenuItem titleItem = new JMenuItem("Sposta '" + foodName + "' in:");
        titleItem.setEnabled(false);
        menu.add(titleItem);
        menu.addSeparator();

        for (MealType target : MealType.values()) {
            if (target != this.mealType) {
                JMenuItem item = new JMenuItem(target.getLabel());
                item.setIcon(IconHelper.getMealIcon(target, 12));
                item.addActionListener(ev -> {
                    diaryService.moveEntry(this.mealType, target, entryId);
                });
                menu.add(item);
            }
        }

        menu.show(invoker, x, y);
    }

    private void showSmartSuggestDialog() {
        List<MealSuggestion> suggestions = diaryService.getSmartSuggestionsForMeal(mealType);

        if (suggestions.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Nessun suggerimento disponibile. I macro per questo pasto sono già bilanciati!",
                    "Smart Autofill", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this),
                "Maggiordomo del Pasto — Suggerimenti per " + mealType.getLabel(), true);
        dialog.setLayout(new BorderLayout(12, 12));
        dialog.getContentPane().setBackground(UiTheme.BG_APP);

        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));
        mainPanel.setBackground(UiTheme.BG_APP);
        mainPanel.setBorder(new EmptyBorder(16, 18, 16, 18));

        JLabel info = new JLabel("<html><b>Seleziona una combinazione generata per chiudere il fabbisogno:</b></html>");
        info.setFont(UiTheme.FONT_REGULAR);
        mainPanel.add(info);
        mainPanel.add(Box.createVerticalStrut(12));

        for (MealSuggestion sug : suggestions) {
            JPanel card = new JPanel(new BorderLayout(8, 6));
            card.setBackground(UiTheme.CARD_BG);
            card.setBorder(new CompoundBorder(
                    new LineBorder(UiTheme.BORDER, 1, true),
                    new EmptyBorder(10, 14, 10, 14)
            ));

            JLabel title = new JLabel(sug.title());
            title.setFont(UiTheme.FONT_CARD_TITLE);
            title.setForeground(UiTheme.PRIMARY);

            JLabel desc = new JLabel(sug.description());
            desc.setFont(UiTheme.FONT_METRIC_SUB);
            desc.setForeground(UiTheme.TEXT_MUTED);

            StringBuilder ingStr = new StringBuilder("<html>");
            for (MealSuggestion.SuggestedPortion p : sug.portions()) {
                ingStr.append("• <b>").append(p.formattedPortion()).append("</b> ").append(p.food().name())
                        .append(" (").append((int) p.nutrients().kcal()).append(" kcal, ")
                        .append(String.format("%.1f", p.nutrients().protein())).append("g P)<br>");
            }
            ingStr.append("<b>Totale:</b> ").append((int) sug.totalNutrients().kcal()).append(" kcal | Proteine: ")
                    .append(String.format("%.1f", sug.totalNutrients().protein())).append("g</html>");

            JLabel ingLabel = new JLabel(ingStr.toString());
            ingLabel.setFont(UiTheme.FONT_REGULAR);

            JButton btnApply = UiTheme.createSuccessButton("Applica questo Pasto");
            btnApply.setIcon(IconHelper.getVectorIcon("check", 12, Color.WHITE));
            btnApply.addActionListener(e -> {
                diaryService.applySuggestion(mealType, sug);
                dialog.dispose();
            });

            JPanel top = new JPanel(new BorderLayout());
            top.setBackground(UiTheme.CARD_BG);
            top.add(title, BorderLayout.NORTH);
            top.add(desc, BorderLayout.SOUTH);

            card.add(top, BorderLayout.NORTH);
            card.add(ingLabel, BorderLayout.CENTER);
            card.add(btnApply, BorderLayout.EAST);

            mainPanel.add(card);
            mainPanel.add(Box.createVerticalStrut(10));
        }

        dialog.add(new JScrollPane(mainPanel), BorderLayout.CENTER);

        JButton btnClose = UiTheme.createSecondaryButton("Chiudi");
        btnClose.addActionListener(e -> dialog.dispose());
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        bottom.setBackground(UiTheme.BG_APP);
        bottom.add(btnClose);
        dialog.add(bottom, BorderLayout.SOUTH);

        dialog.pack();
        dialog.setSize(new Dimension(580, 480));
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    /**
     * Aggiorna esclusivamente le metriche di quota dinamica dell'intestazione card
     * (senza ricreare righe tabella né chip di empty state).
     */
    public void updateQuotaOnly(MealQuota quota) {
        if (quota != null && quota.dynamicCalories() > 0) {
            lblTargetStats.setText(String.format("Target: %d kcal (P: %.0fg)", quota.dynamicCalories(), quota.dynamicProtein()));
            int delta = quota.calorieDelta();
            if (delta >= 0) {
                lblDeltaStats.setText(String.format("(rimangono %d kcal)", delta));
                lblDeltaStats.setForeground(UiTheme.TEXT_MUTED);
            } else {
                lblDeltaStats.setText(String.format("(surplus di %d kcal)", Math.abs(delta)));
                lblDeltaStats.setForeground(new Color(185, 28, 28));
            }
            barMealProgress.setValue(Math.min(100, quota.percentageConsumed()));
            barMealProgress.setString(quota.percentageConsumed() + "%");

            updateMacroBarWithTarget(barMealProtein, "P", quota.consumedProtein(), quota.dynamicProtein());
            updateMacroBarWithTarget(barMealCarbs, "C", quota.consumedCarbs(), quota.dynamicCarbs());
            updateMacroBarWithTarget(barMealFat, "G", quota.consumedFat(), quota.dynamicFat());
        } else {
            lblTargetStats.setText("Nessun Target");
            lblDeltaStats.setText("");
            barMealProgress.setValue(0);
            barMealProgress.setString("0%");
            updateMacroBarsWithoutTarget(NutrientValues.ZERO);
        }
        lblTargetStats.repaint();
        lblDeltaStats.repaint();
        barMealProgress.repaint();
        barMealProtein.repaint();
        barMealCarbs.repaint();
        barMealFat.repaint();
    }

    private void updateMacroBarWithTarget(JProgressBar bar, String prefix, double consumed, double target) {
        int pct = (target > 0) ? (int) Math.round((consumed * 100.0) / target) : 0;
        bar.setValue(Math.max(0, Math.min(100, pct)));
        bar.setString(String.format("%s: %.0f/%.0fg", prefix, consumed, target));
    }

    private void updateMacroBarsWithoutTarget(NutrientValues sum) {
        double macroKcal = (sum.protein() * 4.0) + (sum.carbs() * 4.0) + (sum.fat() * 9.0);
        int pPct = macroKcal > 0 ? (int) Math.round((sum.protein() * 400.0) / macroKcal) : 0;
        int cPct = macroKcal > 0 ? (int) Math.round((sum.carbs() * 400.0) / macroKcal) : 0;
        int fPct = macroKcal > 0 ? Math.max(0, 100 - pPct - cPct) : 0;

        barMealProtein.setValue(pPct);
        barMealProtein.setString(String.format("P: %.1fg", sum.protein()));
        barMealCarbs.setValue(cPct);
        barMealCarbs.setString(String.format("C: %.1fg", sum.carbs()));
        barMealFat.setValue(fPct);
        barMealFat.setString(String.format("G: %.1fg", sum.fat()));
    }

    public void updateCard(MealQuota quota, List<MealEntry> entries) {
        cardUpdateCount++;
        tableModel.setRowCount(0);
        updateQuotaOnly(quota);
        populateQuickAddChips();

        NutrientValues mealSum = NutrientValues.ZERO;

        if (entries == null || entries.isEmpty()) {
            btnClearMeal.setVisible(false);
            CardLayout cl = (CardLayout) centerContainer.getLayout();
            cl.show(centerContainer, "EMPTY");
            populateEmptyStatePanel();
            lblSubtotals.setText("Pasto vuoto • Usa un Quick-Add Chip sopra o cerca nel database");
        } else {
            btnClearMeal.setVisible(true);
            CardLayout cl = (CardLayout) centerContainer.getLayout();
            cl.show(centerContainer, "TABLE");

            for (MealEntry e : entries) {
                NutrientValues n = e.nutrients();
                mealSum = mealSum.add(n);
                tableModel.addRow(new Object[]{
                        e.id(),
                        e.foodItem().name(),
                        e.formattedPortion(),
                        String.format("%.0f", n.kcal()),
                        String.format("%.1fg", n.protein()),
                        String.format("%.1fg", n.carbs()),
                        String.format("%.1fg", n.fat()),
                        "Modifica",
                        "Sposta",
                        "Elimina"
                });
            }

            lblSubtotals.setText(String.format("Totale: %.0f kcal  •  Proteine: %.1fg  •  Carbo: %.1fg  •  Grassi: %.1fg",
                    mealSum.kcal(), mealSum.protein(), mealSum.carbs(), mealSum.fat()));
        }

        if (quota == null || quota.dynamicCalories() <= 0) {
            updateMacroBarsWithoutTarget(mealSum);
        }

        revalidate();
        repaint();
    }

    /**
     * Popola o aggiorna la riga dei 3 Quick-Add Chips basata sullo storico reale di {@code UserDataState}.
     */
    private void populateQuickAddChips() {
        List<FrequentFoodService.QuickFoodOption> options = diaryService.getQuickOptionsForMeal(mealType);
        StringBuilder sig = new StringBuilder();
        for (FrequentFoodService.QuickFoodOption opt : options) {
            sig.append(opt.food().id()).append(':').append(opt.defaultGrams()).append('|');
        }
        String nextSig = sig.toString();
        if (nextSig.equals(lastQuickChipsSignature) && quickChipsContainer.getComponentCount() > 0) {
            return;
        }
        lastQuickChipsSignature = nextSig;

        quickChipsContainer.removeAll();
        for (FrequentFoodService.QuickFoodOption opt : options) {
            quickChipsContainer.add(createQuickAddChipButton(opt));
        }
        quickChipsContainer.revalidate();
        quickChipsContainer.repaint();
    }

    private JButton createQuickAddChipButton(FrequentFoodService.QuickFoodOption opt) {
        JButton chip = new JButton(opt.label());
        chip.putClientProperty("JButton.buttonType", "roundRect");
        chip.putClientProperty(FlatClientProperties.STYLE,
                "arc: 999; background: #FFFFFF; hoverBackground: #EFF6FF; pressedBackground: #DBEAFE;"
                        + " borderColor: #BFDBFE; focusedBorderColor: #2563EB; borderWidth: 1");
        chip.setFont(new Font("Segoe UI", Font.BOLD, 11));
        chip.setForeground(UiTheme.PRIMARY_DARK);
        chip.setBackground(Color.WHITE);
        chip.setMargin(new Insets(UiTheme.SPACE_4, UiTheme.SPACE_4, UiTheme.SPACE_4, UiTheme.SPACE_4));
        chip.setFocusPainted(false);
        chip.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        chip.setIcon(IconHelper.getVectorIcon("plus", UiTheme.SPACE_12, UiTheme.PRIMARY));

        NutrientValues preview = opt.food().calculateForPortion(opt.defaultGrams());
        String sourceHint = opt.isFromHistory()
                ? String.format("Consumo frequente (%dx) • ", opt.usageCount())
                : "Consigliato • ";
        chip.setToolTipText(String.format("%sClick per aggiungere %.0f %s di %s (%.0f kcal, P: %.1fg)",
                sourceHint, opt.defaultGrams(), opt.food().unitSymbol(), opt.food().name(),
                preview.kcal(), preview.protein()));
        chip.addActionListener(e ->
                diaryService.addFoodToMeal(mealType, opt.food(), opt.defaultGrams())
        );
        return chip;
    }

    /**
     * Restituisce i pulsanti Quick-Add Chips attualmente mostrati sotto il titolo della card.
     */
    public List<JButton> getQuickAddChipButtons() {
        List<JButton> chips = new ArrayList<>();
        for (Component c : quickChipsContainer.getComponents()) {
            if (c instanceof JButton btn) {
                chips.add(btn);
            }
        }
        return chips;
    }

    private void populateEmptyStatePanel() {
        if (emptyStatePanel.getComponentCount() > 0) {
            return;
        }
        JLabel emptyLbl = new JLabel("Nessun alimento registrato in " + mealType.getLabel() + ":");
        emptyLbl.setFont(new Font("Segoe UI", Font.ITALIC, 11));
        emptyLbl.setForeground(UiTheme.TEXT_MUTED);
        emptyLbl.setIcon(IconHelper.getVectorIcon("sparkle", UiTheme.SPACE_12, UiTheme.TEXT_MUTED));
        emptyStatePanel.add(emptyLbl);

        JButton btnBrowse = UiTheme.createSecondaryButton("+ Cerca nel Database");
        btnBrowse.setFont(new Font("Segoe UI", Font.BOLD, 11));
        btnBrowse.setIcon(IconHelper.getVectorIcon("search", UiTheme.SPACE_12, UiTheme.PRIMARY));
        btnBrowse.setToolTipText("Cerca un alimento nel catalogo per " + mealType.getLabel());
        btnBrowse.addActionListener(e -> {
            if (navigator != null) {
                navigator.navigateToCatalogForMeal(mealType);
            }
        });
        emptyStatePanel.add(btnBrowse);
        emptyStatePanel.revalidate();
        emptyStatePanel.repaint();
    }

    public Color getMealColor() {
        return switch (mealType) {
            case COLAZIONE -> new Color(245, 158, 11);       // Warm Amber
            case SPUNTINO_MATTINA -> new Color(2, 132, 199); // Sky Blue
            case PRANZO -> new Color(99, 102, 241);          // Indigo
            case MERENDA -> new Color(16, 185, 129);         // Emerald Green
            case CENA -> new Color(244, 63, 94);             // Rose Coral
            case SPUNTINO_SERALE -> new Color(139, 92, 246); // Violet
        };
    }

    public MealType getMealType() {
        return mealType;
    }

    public JTable getEntriesTable() {
        return entriesTable;
    }

    public String getSubtotalsText() {
        return lblSubtotals.getText();
    }

    public JProgressBar getMealProgressBar() {
        return barMealProgress;
    }

    public JProgressBar getProteinProgressBar() {
        return barMealProtein;
    }

    public JProgressBar getCarbsProgressBar() {
        return barMealCarbs;
    }

    public JProgressBar getFatProgressBar() {
        return barMealFat;
    }

    public int getCardUpdateCount() {
        return cardUpdateCount;
    }

    /**
     * Espone in modo sicuro l'esportazione Transferable per la riga correntemente selezionata.
     */
    public Transferable createSelectedTransferable() {
        return cardTransferHandler.createTransferable(entriesTable);
    }

    // =========================================================================
    // Drag & Drop Nativo Swing (TransferHandler)
    // =========================================================================

    private void initDragAndDrop() {
        entriesTable.setDragEnabled(true);
        entriesTable.setDropMode(DropMode.ON);
        entriesTable.setTransferHandler(cardTransferHandler);
        entriesTable.setToolTipText("Trascina un alimento su un'altra card pasto per spostarlo istantaneamente");

        setTransferHandler(cardTransferHandler);
        emptyStatePanel.setTransferHandler(cardTransferHandler);

        attachDropHighlightListener(this);
        attachDropHighlightListener(entriesTable);
        attachDropHighlightListener(emptyStatePanel);
    }

    private void attachDropHighlightListener(JComponent component) {
        DropTarget dt = component.getDropTarget();
        if (dt == null) {
            return;
        }
        try {
            dt.addDropTargetListener(new DropTargetAdapter() {
                @Override
                public void dragEnter(DropTargetDragEvent dtde) {
                    if (isAcceptableDrag(dtde)) {
                        setDropHighlight(true);
                    }
                }

                @Override
                public void dragOver(DropTargetDragEvent dtde) {
                    if (isAcceptableDrag(dtde)) {
                        setDropHighlight(true);
                    }
                }

                @Override
                public void dragExit(DropTargetEvent dte) {
                    setDropHighlight(false);
                }

                @Override
                public void drop(DropTargetDropEvent dtde) {
                    setDropHighlight(false);
                }
            });
        } catch (Exception ignored) {
        }
    }

    private boolean isAcceptableDrag(DropTargetDragEvent dtde) {
        return dtde.isDataFlavorSupported(MEAL_ENTRY_FLAVOR)
                && (activeDragSourceMeal == null || activeDragSourceMeal != mealType);
    }

    private void setDropHighlight(boolean highlighted) {
        setBorder(highlighted ? dropHighlightBorder : normalCardBorder);
        setBackground(highlighted ? UiTheme.PRIMARY_LIGHT : UiTheme.CARD_BG);
        repaint();
    }

    private Image createDragPreviewImage(String foodName) {
        if (GraphicsEnvironment.isHeadless() || foodName == null) {
            return null;
        }
        String text = "Sposta: " + foodName;
        Font font = UiTheme.FONT_BADGE;
        BufferedImage probe = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        Graphics2D gProbe = probe.createGraphics();
        FontMetrics fm = gProbe.getFontMetrics(font);
        int width = Math.min(260, fm.stringWidth(text) + UiTheme.SPACE_24);
        gProbe.dispose();

        int height = 28;
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(UiTheme.PRIMARY);
        g2.fillRoundRect(0, 0, width - 1, height - 1, UiTheme.SPACE_8, UiTheme.SPACE_8);
        g2.setColor(Color.WHITE);
        g2.setFont(font);
        g2.drawString(text, UiTheme.SPACE_12, (height + fm.getAscent()) / 2 - 2);
        g2.dispose();
        return img;
    }

    private static final class MealEntryTransferable implements Transferable {
        private final MealEntryDragPayload payload;

        private MealEntryTransferable(MealEntryDragPayload payload) {
            this.payload = payload;
        }

        @Override
        public DataFlavor[] getTransferDataFlavors() {
            return new DataFlavor[]{MEAL_ENTRY_FLAVOR, DataFlavor.stringFlavor};
        }

        @Override
        public boolean isDataFlavorSupported(DataFlavor flavor) {
            return MEAL_ENTRY_FLAVOR.equals(flavor) || DataFlavor.stringFlavor.equals(flavor);
        }

        @Override
        public Object getTransferData(DataFlavor flavor) throws UnsupportedFlavorException {
            if (MEAL_ENTRY_FLAVOR.equals(flavor)) {
                return payload;
            }
            if (DataFlavor.stringFlavor.equals(flavor)) {
                return payload.foodName();
            }
            throw new UnsupportedFlavorException(flavor);
        }
    }

    private final class MealCardTransferHandler extends TransferHandler {

        @Override
        public int getSourceActions(JComponent c) {
            return MOVE;
        }

        @Override
        public Transferable createTransferable(JComponent c) {
            if (c != entriesTable) {
                return null;
            }
            int viewRow = entriesTable.getSelectedRow();
            if (viewRow < 0) {
                return null;
            }
            int modelRow = entriesTable.convertRowIndexToModel(viewRow);
            String entryId = (String) tableModel.getValueAt(modelRow, 0);
            String foodName = (String) tableModel.getValueAt(modelRow, 1);
            if (entryId == null || entryId.isBlank()) {
                return null;
            }
            activeDragSourceMeal = mealType;
            Image dragImg = createDragPreviewImage(foodName);
            if (dragImg != null) {
                setDragImage(dragImg);
            }
            return new MealEntryTransferable(new MealEntryDragPayload(mealType, entryId, foodName));
        }

        @Override
        public boolean canImport(TransferSupport support) {
            if (!support.isDataFlavorSupported(MEAL_ENTRY_FLAVOR)) {
                return false;
            }
            MealEntryDragPayload payload = extractPayload(support.getTransferable());
            if (payload == null || payload.sourceMeal() == mealType) {
                return false;
            }
            if (support.isDrop() && support.getComponent() == entriesTable) {
                support.setShowDropLocation(false);
            }
            return true;
        }

        @Override
        public boolean importData(TransferSupport support) {
            setDropHighlight(false);
            if (!canImport(support)) {
                return false;
            }
            MealEntryDragPayload payload = extractPayload(support.getTransferable());
            if (payload == null || payload.sourceMeal() == mealType) {
                return false;
            }
            return diaryService.moveEntry(payload.sourceMeal(), mealType, payload.entryId());
        }

        @Override
        protected void exportDone(JComponent source, Transferable data, int action) {
            activeDragSourceMeal = null;
            setDropHighlight(false);
            // Lo spostamento è già eseguito atomicamente da diaryService.moveEntry in importData
        }

        private MealEntryDragPayload extractPayload(Transferable transferable) {
            if (transferable == null) {
                return null;
            }
            try {
                Object data = transferable.getTransferData(MEAL_ENTRY_FLAVOR);
                return (data instanceof MealEntryDragPayload p) ? p : null;
            } catch (Exception ex) {
                return null;
            }
        }
    }
}

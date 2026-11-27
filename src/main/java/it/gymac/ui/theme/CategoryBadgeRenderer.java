package it.gymac.ui.theme;

import it.gymac.domain.FoodCategory;

import javax.swing.*;
import javax.swing.table.TableCellRenderer;
import java.awt.*;

/**
 * Renderer per la cella della categoria nella JTable.
 * Disegna un badge a pillola arrotondato con toni pastello moderni ad alta leggibilità,
 * conforme agli standard WCAG e con supporto completo alla selezione riga.
 */
public class CategoryBadgeRenderer extends JLabel implements TableCellRenderer {

    private UiTheme.BadgeStyle currentStyle;
    private boolean isSelectedRow = false;
    private Color selectionBgColor = new Color(239, 246, 255);
    private Color rowBgColor = Color.WHITE;

    public CategoryBadgeRenderer() {
        setOpaque(false);
        setHorizontalAlignment(CENTER);
        setVerticalAlignment(CENTER);
        setFont(UiTheme.FONT_BADGE);
    }

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                   boolean hasFocus, int row, int column) {
        String catText = (value != null) ? value.toString() : "";
        setText(catText);

        this.isSelectedRow = isSelected;
        this.rowBgColor = (row % 2 == 0) ? Color.WHITE : UiTheme.BG_APP;
        if (table != null) {
            this.selectionBgColor = table.getSelectionBackground();
        }

        FoodCategory category = FoodCategory.fromString(catText);
        this.currentStyle = UiTheme.getCategoryBadgeStyle(category);

        setForeground(currentStyle.text());

        return this;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        // 1. Dipingi lo sfondo riga (selezione o zebra striping coerente con le altre colonne)
        g2.setColor(isSelectedRow ? selectionBgColor : rowBgColor);
        g2.fillRect(0, 0, w, h);

        if (getText() == null || getText().isEmpty()) {
            g2.dispose();
            return;
        }

        FontMetrics fm = g2.getFontMetrics(getFont());
        int textW = fm.stringWidth(getText());
        int textH = fm.getAscent();

        int padX = 16;
        int badgeW = Math.max(10, Math.min(w - 6, textW + padX));
        int badgeH = Math.min(h - 4, 22);
        int x = Math.max(0, (w - badgeW) / 2);
        int y = Math.max(0, (h - badgeH) / 2);

        if (currentStyle != null) {
            // Sfondo pillola pastello
            g2.setColor(currentStyle.background());
            g2.fillRoundRect(x, y, badgeW, badgeH, 12, 12);

            // Bordo pillola
            g2.setColor(currentStyle.border());
            g2.drawRoundRect(x, y, badgeW, badgeH, 12, 12);
        }

        // Testo centrato ad alto contrasto
        g2.setColor(getForeground());
        g2.setFont(getFont());
        int tx = Math.max(0, (w - textW) / 2);
        int ty = Math.max(textH, (h + textH) / 2 - 2);
        g2.drawString(getText(), tx, ty);

        g2.dispose();
    }
}

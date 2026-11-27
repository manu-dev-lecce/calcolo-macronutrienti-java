package it.gymac.ui.theme;

import com.formdev.flatlaf.FlatClientProperties;
import it.gymac.domain.FoodCategory;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.plaf.basic.BasicProgressBarUI;
import javax.swing.plaf.basic.BasicTabbedPaneUI;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Design system e token visivi centralizzati per Gym AC.
 * <p>
 * Convenzioni rigorose:
 * 1. Spaziatura su griglia da 4px ({@code SPACE_4}, {@code SPACE_8}, {@code SPACE_12}, {@code SPACE_16}, {@code SPACE_24}).
 * 2. Integrazione nativa con FlatLaf ({@link FlatClientProperties}) per angoli smussati, focus ring e stati di errore inline.
 * 3. Palette cromatica moderna ad alta leggibilità (WCAG AAA/AA compliant) e gerarchia chiara delle CTA.
 */
public final class UiTheme {

    private UiTheme() {
    }

    // =========================================================================
    // Griglia di Spaziatura (Regola dei 4px)
    // =========================================================================

    public static final int SPACE_4 = 4;
    public static final int SPACE_8 = 8;
    public static final int SPACE_12 = 12;
    public static final int SPACE_16 = 16;
    public static final int SPACE_20 = 20;
    public static final int SPACE_24 = 24;
    public static final int SPACE_32 = 32;

    // =========================================================================
    // Palette Cromatica Principale (Tailwind & Modern Slate Design)
    // =========================================================================

    public static final Color PRIMARY = new Color(37, 99, 235);          // Blu elettrico #2563EB
    public static final Color PRIMARY_HOVER = new Color(29, 78, 216);    // Blu scuro #1D4ED8
    public static final Color PRIMARY_DARK = new Color(30, 64, 175);     // Blu notte #1E40AF
    public static final Color PRIMARY_LIGHT = new Color(239, 246, 255);  // Celeste tenue #EFF6FF
    public static final Color PRIMARY_BORDER = new Color(191, 219, 254); // Bordo celeste #BFDBFE

    public static final Color ACCENT_GREEN = new Color(5, 150, 105);     // Smeraldo #059669
    public static final Color ACCENT_GREEN_HOVER = new Color(4, 120, 87);// #047857
    public static final Color ACCENT_GREEN_LIGHT = new Color(236, 253, 245);// #ECFDF5
    public static final Color ACCENT_GREEN_BORDER = new Color(167, 243, 208);

    public static final Color DANGER_RED = new Color(220, 38, 38);       // Rosso #DC2626
    public static final Color DANGER_RED_HOVER = new Color(185, 28, 28); // #B91C1C
    public static final Color DANGER_RED_LIGHT = new Color(254, 242, 242);

    public static final Color AMBER = new Color(217, 119, 6);            // Ambra #D97706
    public static final Color AMBER_LIGHT = new Color(254, 243, 199);    // #FEF3C7
    public static final Color AMBER_BORDER = new Color(253, 230, 138);

    public static final Color BG_APP = new Color(248, 250, 252);         // Sfondo globale #F8FAFC
    public static final Color CARD_BG = Color.WHITE;
    public static final Color CARD_SUB = new Color(241, 245, 249);       // Grigio neutro #F1F5F9
    public static final Color BORDER = new Color(226, 232, 240);         // Bordo neutro #E2E8F0
    public static final Color BORDER_ACTIVE = new Color(59, 130, 246);   // Bordo focus #3B82F6

    public static final Color TEXT_MAIN = new Color(15, 23, 42);         // Testo primario #0F172A
    public static final Color TEXT_MUTED = new Color(100, 116, 139);     // Testo secondario #64748B
    public static final Color TEXT_LIGHT = new Color(148, 163, 184);     // Testo chiaro #94A3B8

    // Palette Macronutrienti Armonica
    public static final Color MACRO_KCAL = new Color(79, 70, 229);       // Indaco #4F46E5
    public static final Color MACRO_PROTEIN = new Color(2, 132, 199);    // Celeste oceanico #0284C7
    public static final Color MACRO_CARBS = new Color(217, 119, 6);      // Ambra dorata #D97706
    public static final Color MACRO_FAT = new Color(5, 150, 105);        // Smeraldo #059669
    public static final Color SALENTO_ORANGE = new Color(234, 88, 12);   // Terracotta salentina #EA580C

    // Sidebar scura elegante
    public static final Color HEADER_BG_START = new Color(15, 23, 42);   // Slate 900 #0F172A
    public static final Color HEADER_BG_END = new Color(30, 41, 59);     // Slate 800 #1E293B

    // =========================================================================
    // Tipografia Segoe UI Pulita e Coerente
    // =========================================================================

    public static final Font FONT_APP_TITLE = new Font("Segoe UI", Font.BOLD, 17);
    public static final Font FONT_CARD_TITLE = new Font("Segoe UI", Font.BOLD, 14);
    public static final Font FONT_HEADER_SUB = new Font("Segoe UI", Font.PLAIN, 12);
    public static final Font FONT_LABEL_BOLD = new Font("Segoe UI", Font.BOLD, 12);
    public static final Font FONT_REGULAR = new Font("Segoe UI", Font.PLAIN, 12);
    public static final Font FONT_BODY_BOLD = new Font("Segoe UI", Font.BOLD, 13);
    public static final Font FONT_INPUT = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font FONT_BADGE = new Font("Segoe UI", Font.BOLD, 11);
    public static final Font FONT_ERROR_INLINE = new Font("Segoe UI", Font.PLAIN, 11);
    public static final Font FONT_METRIC = new Font("Segoe UI", Font.BOLD, 20);
    public static final Font FONT_METRIC_SUB = new Font("Segoe UI", Font.PLAIN, 11);

    // =========================================================================
    // Badge Cromatici Pastello per Categorie (WCAG Compliant)
    // =========================================================================

    public record BadgeStyle(Color background, Color text, Color border) {
    }

    public static BadgeStyle getCategoryBadgeStyle(FoodCategory cat) {
        if (cat == null) {
            return new BadgeStyle(CARD_SUB, TEXT_MUTED, BORDER);
        }
        return switch (cat) {
            case PIATTI_TIPICI_SALENTINI -> new BadgeStyle(
                    new Color(255, 237, 213), new Color(154, 52, 18), new Color(253, 186, 116)
            );
            case CONDIMENTI_SUGHI -> new BadgeStyle(
                    new Color(254, 226, 226), new Color(185, 28, 28), new Color(252, 165, 165)
            );
            case CARNI -> new BadgeStyle(
                    new Color(255, 228, 230), new Color(159, 18, 57), new Color(253, 164, 175)
            );
            case PESCE -> new BadgeStyle(
                    new Color(224, 242, 254), new Color(3, 105, 161), new Color(125, 211, 252)
            );
            case UOVA_LATTICINI -> new BadgeStyle(
                    new Color(254, 243, 199), new Color(146, 64, 14), new Color(252, 211, 77)
            );
            case CEREALI_TUBERI -> new BadgeStyle(
                    new Color(254, 249, 195), new Color(133, 77, 14), new Color(253, 224, 71)
            );
            case LEGUMI -> new BadgeStyle(
                    new Color(236, 253, 245), new Color(6, 95, 70), new Color(110, 231, 183)
            );
            case FRUTTA_VERDURA -> new BadgeStyle(
                    new Color(220, 252, 231), new Color(22, 101, 52), new Color(134, 239, 172)
            );
            case GRASSI_FRUTTA_SECCA -> new BadgeStyle(
                    new Color(243, 232, 255), new Color(107, 33, 168), new Color(216, 180, 254)
            );
            case INTEGRATORI_ALTRO -> new BadgeStyle(
                    new Color(238, 242, 255), new Color(55, 48, 163), new Color(199, 210, 254)
            );
        };
    }

    public static Color getCategoryColor(FoodCategory cat) {
        return getCategoryBadgeStyle(cat).text();
    }

    // =========================================================================
    // Fabbrica Bordi e Styling Campi Form (Griglia 4px + FlatLaf Native Ring)
    // =========================================================================

    public static Border createCardBorder() {
        return new CompoundBorder(
                new LineBorder(BORDER, 1, true),
                new EmptyBorder(SPACE_16, SPACE_16, SPACE_16, SPACE_16)
        );
    }

    public static Border createCardBorder(int padding) {
        return new CompoundBorder(
                new LineBorder(BORDER, 1, true),
                new EmptyBorder(padding, padding, padding, padding)
        );
    }

    public static Border createFieldBorder() {
        return new CompoundBorder(
                new LineBorder(BORDER, 1, true),
                new EmptyBorder(SPACE_8, SPACE_12, SPACE_8, SPACE_12)
        );
    }

    /**
     * Applica lo styling FlatLaf moderno (angoli 8px, padding su griglia 4px)
     * lasciando gestire il focus ring al Look &amp; Feel nativo FlatLaf.
     */
    public static void applyFieldStyle(JComponent component) {
        component.setFont(FONT_INPUT);
        component.putClientProperty(FlatClientProperties.STYLE, "arc: 8");
        if (component instanceof JTextField tf) {
            tf.putClientProperty(FlatClientProperties.TEXT_FIELD_PADDING, new Insets(SPACE_4, SPACE_8, SPACE_4, SPACE_8));
        }
    }

    /**
     * Applica o rimuove lo stato visivo di errore nativo FlatLaf sul componente di input.
     */
    public static void applyErrorState(JComponent component, boolean hasError) {
        component.putClientProperty(
                FlatClientProperties.OUTLINE,
                hasError ? FlatClientProperties.OUTLINE_ERROR : null
        );
        component.repaint();
    }

    /**
     * Imposta un testo segnaposto FlatLaf sul campo di testo.
     */
    public static void setPlaceholder(JTextField field, String placeholder) {
        field.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, placeholder);
    }

    // =========================================================================
    // Componente Bottone Moderno (Griglia 4px, Hover, Active e Angoli 8px)
    // =========================================================================

    public static class ModernButton extends JButton {
        private Color normalBg;
        private Color hoverBg;
        private Color pressedBg;
        private Color borderColor;
        private final int cornerRadius;
        private boolean isHovered = false;
        private boolean isPressed = false;

        public ModernButton(String text, Color normalBg, Color hoverBg, Color pressedBg,
                            Color textColor, Color borderColor, int cornerRadius, Font font) {
            super(text);
            this.normalBg = normalBg;
            this.hoverBg = hoverBg;
            this.pressedBg = pressedBg;
            this.borderColor = borderColor;
            this.cornerRadius = cornerRadius;

            setFont(font);
            setForeground(textColor);
            setFocusPainted(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(SPACE_8, SPACE_16, SPACE_8, SPACE_16));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    if (isEnabled()) {
                        isHovered = true;
                        repaint();
                    }
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    isHovered = false;
                    repaint();
                }

                @Override
                public void mousePressed(MouseEvent e) {
                    if (isEnabled()) {
                        isPressed = true;
                        repaint();
                    }
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    isPressed = false;
                    repaint();
                }
            });
        }

        public void setColors(Color normalBg, Color hoverBg, Color borderColor) {
            this.normalBg = normalBg;
            this.hoverBg = hoverBg;
            this.borderColor = borderColor;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();

            Color currentBg;
            if (!isEnabled()) {
                currentBg = CARD_SUB;
            } else if (isPressed) {
                currentBg = pressedBg;
            } else if (isHovered) {
                currentBg = hoverBg;
            } else {
                currentBg = normalBg;
            }

            g2.setColor(currentBg);
            g2.fillRoundRect(0, 0, w - 1, h - 1, cornerRadius, cornerRadius);

            if (borderColor != null) {
                g2.setColor(isEnabled() ? borderColor : BORDER);
                g2.drawRoundRect(0, 0, w - 1, h - 1, cornerRadius, cornerRadius);
            }

            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Crea l'unica Primary Call to Action visivamente prominente di una schermata.
     */
    public static JButton createPrimaryButton(String text) {
        return new ModernButton(
                text,
                PRIMARY,
                PRIMARY_HOVER,
                PRIMARY_DARK,
                Color.WHITE,
                null,
                SPACE_8,
                new Font("Segoe UI", Font.BOLD, 13)
        );
    }

    /**
     * Crea una CTA secondaria con accento verde (es. conferme/applicazioni) a basso contrasto visivo
     * oppure per azioni di completamento non concorrenti con la CTA primaria.
     */
    public static JButton createSuccessButton(String text) {
        return new ModernButton(
                text,
                ACCENT_GREEN,
                ACCENT_GREEN_HOVER,
                new Color(4, 95, 70),
                Color.WHITE,
                null,
                SPACE_8,
                new Font("Segoe UI", Font.BOLD, 12)
        );
    }

    /**
     * Crea un pulsante secondario outline con bordo neutro, ideale per non competere con la Primary CTA.
     */
    public static JButton createSecondaryButton(String text) {
        return new ModernButton(
                text,
                Color.WHITE,
                BG_APP,
                CARD_SUB,
                TEXT_MAIN,
                BORDER,
                SPACE_8,
                new Font("Segoe UI", Font.PLAIN, 12)
        );
    }

    /**
     * Crea un pulsante secondario con bordo e testo blu per azioni successive (es. "Applica Target ->")
     * mantenendo il pieno rispetto della gerarchia a singola Primary CTA.
     */
    public static JButton createOutlineAccentButton(String text) {
        return new ModernButton(
                text,
                PRIMARY_LIGHT,
                new Color(219, 234, 254),
                PRIMARY_BORDER,
                PRIMARY_DARK,
                PRIMARY_BORDER,
                SPACE_8,
                new Font("Segoe UI", Font.BOLD, 12)
        );
    }

    public static JButton createPillButton(String text) {
        ModernButton btn = new ModernButton(
                text,
                CARD_SUB,
                BORDER,
                new Color(203, 213, 225),
                TEXT_MAIN,
                BORDER,
                SPACE_16,
                new Font("Segoe UI", Font.BOLD, 11)
        );
        btn.setBorder(new EmptyBorder(SPACE_4, SPACE_12, SPACE_4, SPACE_12));
        return btn;
    }

    // =========================================================================
    // UI Progress Bar Arrotondata (Pill Style)
    // =========================================================================

    public static class ModernProgressBarUI extends BasicProgressBarUI {
        private final Color fillColor;
        private final Color trackColor;
        private final int radius;

        public ModernProgressBarUI(Color fillColor, Color trackColor, int radius) {
            this.fillColor = fillColor;
            this.trackColor = trackColor;
            this.radius = radius;
        }

        @Override
        protected void paintDeterminate(Graphics g, JComponent c) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = progressBar.getWidth();
            int h = progressBar.getHeight();

            g2.setColor(trackColor);
            g2.fillRoundRect(0, 0, w, h, radius, radius);

            int amountFull = getAmountFull(new Insets(0, 0, 0, 0), w, h);
            if (amountFull > 0) {
                g2.setColor(fillColor);
                g2.fillRoundRect(0, 0, Math.min(w, amountFull), h, radius, radius);
            }

            if (progressBar.isStringPainted()) {
                g2.setFont(progressBar.getFont());
                String str = progressBar.getString();
                FontMetrics fm = g2.getFontMetrics();
                int textW = fm.stringWidth(str);
                int textH = fm.getAscent();
                int x = (w - textW) / 2;
                int y = (h + textH) / 2 - 1;

                g2.setColor(TEXT_MAIN);
                g2.drawString(str, x, y);
            }

            g2.dispose();
        }
    }

    // =========================================================================
    // UI JTabbedPane Moderna (mantenuta per eventuale uso locale in sub-viste)
    // =========================================================================

    public static class ModernTabbedPaneUI extends BasicTabbedPaneUI {

        @Override
        protected void installDefaults() {
            super.installDefaults();
            tabInsets = new Insets(SPACE_8, SPACE_20, SPACE_8, SPACE_20);
            selectedTabPadInsets = new Insets(0, 0, 0, 0);
            contentBorderInsets = new Insets(SPACE_8, 0, 0, 0);
        }

        @Override
        protected void paintTabBackground(Graphics g, int tabPlacement, int tabIndex,
                                          int x, int y, int w, int h, boolean isSelected) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            if (isSelected) {
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(x + 2, y + 2, w - 4, h - 2, SPACE_8, SPACE_8);

                g2.setColor(PRIMARY);
                g2.fillRoundRect(x + SPACE_8, y, w - SPACE_16, SPACE_4, 2, 2);
            } else {
                g2.setColor(CARD_SUB);
                g2.fillRoundRect(x + 2, y + SPACE_4, w - 4, h - SPACE_4, SPACE_8, SPACE_8);
            }
            g2.dispose();
        }

        @Override
        protected void paintTabBorder(Graphics g, int tabPlacement, int tabIndex,
                                      int x, int y, int w, int h, boolean isSelected) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            if (isSelected) {
                g2.setColor(BORDER);
                g2.drawRoundRect(x + 2, y + 2, w - 4, h - 2, SPACE_8, SPACE_8);
            }
            g2.dispose();
        }

        @Override
        protected void paintContentBorder(Graphics g, int tabPlacement, int selectedIndex) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setColor(BORDER);
            g2.drawLine(0, 0, tabPane.getWidth(), 0);
            g2.dispose();
        }

        @Override
        protected void paintFocusIndicator(Graphics g, int tabPlacement, Rectangle[] rects,
                                           int tabIndex, Rectangle iconRect, Rectangle textRect, boolean isSelected) {
        }
    }
}

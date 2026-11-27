package it.gymac.ui.components;

import it.gymac.ui.theme.UiTheme;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.geom.Arc2D;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;

/**
 * Componente grafico custom Zero-Dependency (Java2D nativo) per visualizzare
 * la ripartizione percentuale dei macronutrienti tramite Donut Chart (ciambella)
 * con le Calorie Totali al centro.
 */
public class MacroDonutChartPanel extends JPanel {

    private int proteinPercent;
    private int carbsPercent;
    private int fatPercent;
    private int totalCalories;
    private boolean compactMode = false;

    public MacroDonutChartPanel() {
        this(0, 0, 0, 0);
    }

    public MacroDonutChartPanel(int proteinPercent, int carbsPercent, int fatPercent, int totalCalories) {
        setOpaque(true);
        setBackground(UiTheme.BG_APP);
        setBorder(new CompoundBorder(
                new LineBorder(UiTheme.BORDER, 1, true),
                new EmptyBorder(UiTheme.SPACE_8, UiTheme.SPACE_12, UiTheme.SPACE_8, UiTheme.SPACE_12)
        ));
        setPreferredSize(new Dimension(256, 132));
        setMinimumSize(new Dimension(160, 116));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 132));

        setMacros(proteinPercent, carbsPercent, fatPercent, totalCalories);
    }

    /**
     * Attiva o disattiva la modalita compatta (solo ciambella con kcal al centro,
     * senza bordo esterno ne legenda interna) per il Cockpit orizzontale.
     */
    public void setCompactMode(boolean compactMode) {
        this.compactMode = compactMode;
        if (compactMode) {
            setOpaque(false);
            setBackground(UiTheme.CARD_BG);
            setBorder(new EmptyBorder(2, 2, 2, 2));
            setPreferredSize(new Dimension(68, 68));
            setMinimumSize(new Dimension(60, 60));
            setMaximumSize(new Dimension(76, 76));
        } else {
            setOpaque(true);
            setBackground(UiTheme.BG_APP);
            setBorder(new CompoundBorder(
                    new LineBorder(UiTheme.BORDER, 1, true),
                    new EmptyBorder(UiTheme.SPACE_8, UiTheme.SPACE_12, UiTheme.SPACE_8, UiTheme.SPACE_12)
            ));
            setPreferredSize(new Dimension(256, 132));
            setMinimumSize(new Dimension(160, 116));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 132));
        }
        revalidate();
        repaint();
    }

    public boolean isCompactMode() {
        return compactMode;
    }

    /**
     * Aggiorna percentuali macronutrienti (Proteine, Carboidrati, Grassi) e calorie totali al centro.
     */
    public void setMacros(int proteinPercent, int carbsPercent, int fatPercent, int totalCalories) {
        this.proteinPercent = Math.max(0, proteinPercent);
        this.carbsPercent = Math.max(0, carbsPercent);
        this.fatPercent = Math.max(0, fatPercent);
        this.totalCalories = Math.max(0, totalCalories);

        String summary = String.format("Ripartizione Macro: %d%% Proteine • %d%% Carboidrati • %d%% Grassi (%d kcal)",
                this.proteinPercent, this.carbsPercent, this.fatPercent, this.totalCalories);
        setToolTipText(summary);
        getAccessibleContext().setAccessibleName(summary);
        repaint();
    }

    public int getProteinPercent() {
        return proteinPercent;
    }

    public int getCarbsPercent() {
        return carbsPercent;
    }

    public int getFatPercent() {
        return fatPercent;
    }

    public int getTotalCalories() {
        return totalCalories;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            Insets insets = getInsets();
            int availX = insets.left;
            int availY = insets.top;
            int availW = Math.max(40, getWidth() - insets.left - insets.right);
            int availH = Math.max(40, getHeight() - insets.top - insets.bottom);

            boolean showLegend = !compactMode && availW >= 200;
            int donutDiameter = showLegend
                    ? Math.min(availH, Math.min(112, availW / 2))
                    : Math.min(availH, availW);
            donutDiameter = Math.max(compactMode ? 48 : 56, donutDiameter);

            double rOut = donutDiameter / 2.0;
            double thickness = compactMode
                    ? Math.max(9.0, Math.round(donutDiameter * 0.17))
                    : Math.max(12.0, Math.round(donutDiameter * 0.19));
            double rIn = Math.max(compactMode ? 15.0 : 18.0, rOut - thickness);

            double cx = showLegend
                    ? availX + rOut + UiTheme.SPACE_4
                    : availX + (availW / 2.0);
            double cy = availY + (availH / 2.0);

            Area ringMask = new Area(new Ellipse2D.Double(cx - rOut, cy - rOut, 2.0 * rOut, 2.0 * rOut));
            ringMask.subtract(new Area(new Ellipse2D.Double(cx - rIn, cy - rIn, 2.0 * rIn, 2.0 * rIn)));

            int sum = proteinPercent + carbsPercent + fatPercent;
            if (sum <= 0) {
                g2.setColor(UiTheme.CARD_SUB);
                g2.fill(ringMask);
                g2.setColor(UiTheme.BORDER);
                g2.setStroke(new BasicStroke(1.0f));
                g2.draw(new Ellipse2D.Double(cx - rOut, cy - rOut, 2.0 * rOut, 2.0 * rOut));
                g2.draw(new Ellipse2D.Double(cx - rIn, cy - rIn, 2.0 * rIn, 2.0 * rIn));
            } else {
                int[] values = {proteinPercent, carbsPercent, fatPercent};
                Color[] colors = {
                        UiTheme.MACRO_PROTEIN, // Azzurro
                        UiTheme.MACRO_CARBS,   // Arancione
                        UiTheme.MACRO_FAT      // Verde
                };

                int lastPositiveIdx = -1;
                int nonZeroCount = 0;
                for (int i = 0; i < values.length; i++) {
                    if (values[i] > 0) {
                        lastPositiveIdx = i;
                        nonZeroCount++;
                    }
                }

                double startAngle = 90.0;
                double accumulatedExtent = 0.0;
                for (int i = 0; i < values.length; i++) {
                    if (values[i] <= 0) {
                        continue;
                    }
                    double extent = (i == lastPositiveIdx)
                            ? (360.0 - accumulatedExtent)
                            : ((values[i] / (double) sum) * 360.0);
                    accumulatedExtent += extent;

                    Arc2D.Double pie = new Arc2D.Double(
                            cx - rOut, cy - rOut, 2.0 * rOut, 2.0 * rOut,
                            startAngle, -extent, Arc2D.PIE
                    );
                    Area slice = new Area(pie);
                    slice.intersect(ringMask);

                    g2.setColor(colors[i]);
                    g2.fill(slice);
                    startAngle -= extent;
                }

                // Sottili divisori bianchi tra gli spicchi quando ci sono più macro
                if (nonZeroCount > 1) {
                    g2.setColor(getBackground());
                    g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
                    double sepAngle = 90.0;
                    double sepAccum = 0.0;
                    for (int i = 0; i < values.length; i++) {
                        if (values[i] <= 0) {
                            continue;
                        }
                        double rad = Math.toRadians(sepAngle);
                        g2.drawLine(
                                (int) Math.round(cx + rIn * Math.cos(rad)),
                                (int) Math.round(cy - rIn * Math.sin(rad)),
                                (int) Math.round(cx + rOut * Math.cos(rad)),
                                (int) Math.round(cy - rOut * Math.sin(rad))
                        );
                        double extent = (i == lastPositiveIdx)
                                ? (360.0 - sepAccum)
                                : ((values[i] / (double) sum) * 360.0);
                        sepAccum += extent;
                        sepAngle -= extent;
                    }
                }
            }

            // Testo Calorie Totali in grassetto al centro del buco della ciambella
            drawCenterCalories(g2, cx, cy, rIn);

            // Legenda compatta sulla destra su griglia 4px
            if (showLegend) {
                int legendX = (int) Math.round(cx + rOut + UiTheme.SPACE_16);
                int legendRight = availX + availW;
                drawLegend(g2, legendX, legendRight, (int) Math.round(cy));
            }
        } finally {
            g2.dispose();
        }
    }

    private void drawCenterCalories(Graphics2D g2, double cx, double cy, double rIn) {
        String kcalNumber = String.valueOf(totalCalories);
        String kcalUnit = "kcal";

        int fontSize = (rIn <= 23.0) ? 12 : 15;
        Font numFont = new Font("Segoe UI", Font.BOLD, fontSize);
        FontMetrics fmNum = g2.getFontMetrics(numFont);
        double maxTextWidth = Math.max(24.0, rIn * 1.65);
        while (fontSize > 9 && fmNum.stringWidth(kcalNumber) > maxTextWidth) {
            fontSize--;
            numFont = new Font("Segoe UI", Font.BOLD, fontSize);
            fmNum = g2.getFontMetrics(numFont);
        }

        int unitFontSize = (rIn <= 23.0) ? 9 : 10;
        Font unitFont = new Font("Segoe UI", Font.BOLD, unitFontSize);
        FontMetrics fmUnit = g2.getFontMetrics(unitFont);
        int verticalGap = (rIn <= 23.0) ? 2 : UiTheme.SPACE_4;

        int totalH = fmNum.getAscent() + verticalGap + fmUnit.getAscent();
        int topY = (int) Math.round(cy - (totalH / 2.0));

        g2.setFont(numFont);
        g2.setColor(UiTheme.TEXT_MAIN);
        g2.drawString(kcalNumber,
                (int) Math.round(cx - fmNum.stringWidth(kcalNumber) / 2.0),
                topY + fmNum.getAscent());

        g2.setFont(unitFont);
        g2.setColor(UiTheme.TEXT_MUTED);
        g2.drawString(kcalUnit,
                (int) Math.round(cx - fmUnit.stringWidth(kcalUnit) / 2.0),
                topY + fmNum.getAscent() + verticalGap + fmUnit.getAscent() - 2);
    }

    private void drawLegend(Graphics2D g2, int x, int rightX, int centerY) {
        String[] labels = {"Proteine", "Carbo", "Grassi"};
        int[] percents = {proteinPercent, carbsPercent, fatPercent};
        Color[] colors = {UiTheme.MACRO_PROTEIN, UiTheme.MACRO_CARBS, UiTheme.MACRO_FAT};

        int rowStep = UiTheme.SPACE_24;
        int startY = centerY - rowStep;
        int dotSize = UiTheme.SPACE_8;

        Font labelFont = new Font("Segoe UI", Font.PLAIN, 11);
        Font pctFont = new Font("Segoe UI", Font.BOLD, 11);

        for (int i = 0; i < labels.length; i++) {
            int rowCenterY = startY + (i * rowStep);

            g2.setColor(colors[i]);
            g2.fillOval(x, rowCenterY - (dotSize / 2), dotSize, dotSize);

            g2.setFont(labelFont);
            FontMetrics fmLbl = g2.getFontMetrics();
            g2.setColor(UiTheme.TEXT_MAIN);
            g2.drawString(labels[i], x + dotSize + UiTheme.SPACE_8, rowCenterY + (fmLbl.getAscent() / 2) - 1);

            String pctStr = percents[i] + "%";
            g2.setFont(pctFont);
            FontMetrics fmPct = g2.getFontMetrics();
            g2.setColor(colors[i]);
            int pctX = Math.max(x + dotSize + UiTheme.SPACE_16, rightX - fmPct.stringWidth(pctStr));
            g2.drawString(pctStr, pctX, rowCenterY + (fmPct.getAscent() / 2) - 1);
        }
    }
}

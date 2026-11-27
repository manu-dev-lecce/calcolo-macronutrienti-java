package it.gymac.ui.theme;

import it.gymac.domain.MealType;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;

/**
 * Utilità centralizzata per il rendering di icone in Gym AC.
 *
 * Fornisce:
 * 1. Rendering vettoriale Java2D nativo (getVectorIcon) per icone nitide,
 *    indipendenti dai font di sistema e senza il problema dei missing glyphs (box bianchi / tofu).
 * 2. Icone dei pasti dedicate con palette cromatica coordinata.
 * 3. Caricamento e ridimensionamento bilineare per immagini raster da classpath.
 */
public final class IconHelper {

    private static final Map<String, ImageIcon> CACHE = new HashMap<>();

    private IconHelper() {
    }

    /**
     * Restituisce un'icona vettoriale Java2D anti-aliasata, memorizzata in cache.
     * Funziona in modo deterministico su qualsiasi OS (Windows, macOS, Linux)
     * senza dipendere da font emoji di terze parti.
     */
    public static ImageIcon getVectorIcon(String name, int size, Color color) {
        if (size <= 0) size = 16;
        if (color == null) color = UiTheme.TEXT_MAIN;
        if (name == null) name = "circle";

        String cacheKey = "vector_" + name.toLowerCase() + "_" + size + "_" + color.getRGB();
        if (CACHE.containsKey(cacheKey)) {
            return CACHE.get(cacheKey);
        }

        BufferedImage buf = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = buf.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setColor(color);

        drawVectorShape(g2, name.toLowerCase(), size, color);

        g2.dispose();
        ImageIcon icon = new ImageIcon(buf);
        CACHE.put(cacheKey, icon);
        return icon;
    }

    /**
     * Restituisce l'icona vettoriale tematica per il tipo di pasto indicato.
     */
    public static ImageIcon getMealIcon(MealType mealType, int size) {
        if (mealType == null) {
            return getVectorIcon("diary", size, UiTheme.PRIMARY);
        }
        return switch (mealType) {
            case COLAZIONE -> getVectorIcon("coffee", size, new Color(245, 158, 11));
            case SPUNTINO_MATTINA -> getVectorIcon("snack", size, new Color(2, 132, 199));
            case PRANZO -> getVectorIcon("lunch", size, new Color(99, 102, 241));
            case MERENDA -> getVectorIcon("apple", size, new Color(16, 185, 129));
            case CENA -> getVectorIcon("dinner", size, new Color(244, 63, 94));
            case SPUNTINO_SERALE -> getVectorIcon("moon", size, new Color(139, 92, 246));
        };
    }

    private static void drawVectorShape(Graphics2D g2, String name, int s, Color color) {
        switch (name) {
            case "gym", "dumbbell" -> {
                int barY = s / 2;
                int plateW = Math.max(2, s / 7);
                int outerH = Math.max(6, (int)(s * 0.65));
                int innerH = Math.max(4, (int)(s * 0.45));
                // Dischi esterni
                g2.fillRoundRect(1, (s - outerH) / 2, plateW, outerH, 2, 2);
                g2.fillRoundRect(s - 1 - plateW, (s - outerH) / 2, plateW, outerH, 2, 2);
                // Dischi interni
                g2.fillRoundRect(plateW + 2, (s - innerH) / 2, plateW, innerH, 2, 2);
                g2.fillRoundRect(s - 1 - plateW * 2 - 2, (s - innerH) / 2, plateW, innerH, 2, 2);
                // Barra centrale zigrinata
                g2.setStroke(new BasicStroke(Math.max(2.0f, s / 7.0f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine(plateW * 2 + 2, barY, s - plateW * 2 - 3, barY);
            }
            case "target" -> {
                g2.setStroke(new BasicStroke(Math.max(1.3f, s / 11.0f)));
                g2.drawOval(2, 2, s - 5, s - 5);
                int rMid = s / 2;
                g2.drawOval((s - rMid) / 2, (s - rMid) / 2, rMid, rMid);
                int dot = Math.max(3, s / 4);
                g2.fillOval((s - dot) / 2, (s - dot) / 2, dot, dot);
                // Tacche a croce
                g2.drawLine(s / 2, 1, s / 2, 3);
                g2.drawLine(s / 2, s - 3, s / 2, s - 1);
                g2.drawLine(1, s / 2, 3, s / 2);
                g2.drawLine(s - 3, s / 2, s - 1, s / 2);
            }
            case "food", "catalog", "salad" -> {
                int bowlH = Math.max(4, s / 3);
                int bowlY = s / 2;
                g2.fillArc(2, bowlY - bowlH, s - 4, bowlH * 2, 180, 180);
                g2.setStroke(new BasicStroke(Math.max(1.3f, s / 11.0f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine(2, bowlY, s - 2, bowlY);
                // Foglie fresche superiori
                Path2D.Double leaf = new Path2D.Double();
                leaf.moveTo(s / 2.0, bowlY);
                leaf.quadTo(s / 4.0, 2, s / 2.0, 2);
                leaf.quadTo(s * 0.75, 2, s / 2.0, bowlY);
                g2.fill(leaf);
            }
            case "diary", "plate" -> {
                g2.setStroke(new BasicStroke(Math.max(1.3f, s / 10.0f)));
                int d = s - 4;
                g2.drawOval(2, 2, d, d);
                int dIn = Math.max(2, d - 6);
                g2.drawOval((s - dIn) / 2, (s - dIn) / 2, dIn, dIn);
            }
            case "calendar" -> {
                g2.setStroke(new BasicStroke(Math.max(1.2f, s / 12.0f)));
                g2.drawRoundRect(2, 3, s - 5, s - 5, 2, 2);
                int topH = Math.max(3, s / 4);
                g2.fillRect(2, 3, s - 4, topH);
                g2.drawLine(s / 3, 1, s / 3, 3);
                g2.drawLine(s - 1 - s / 3, 1, s - 1 - s / 3, 3);
            }
            case "coffee" -> {
                int cw = Math.max(6, s - 7);
                int ch = Math.max(5, s / 2);
                int cy = s - ch - 3;
                g2.fillRoundRect(2, cy, cw, ch, 3, 3);
                g2.setStroke(new BasicStroke(Math.max(1.3f, s / 12.0f)));
                g2.drawArc(cw - 1, cy + 1, Math.max(4, s / 4), Math.max(4, ch - 2), -90, 180);
                g2.drawLine(1, s - 2, cw + 3, s - 2);
                // Vapore
                g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine(cw / 3, cy - 2, cw / 3 + 1, 2);
                g2.drawLine(cw * 2 / 3, cy - 2, cw * 2 / 3 + 1, 2);
            }
            case "snack" -> {
                // Sandwich a triangolo con farcitura
                Path2D.Double bread = new Path2D.Double();
                bread.moveTo(2, s - 2);
                bread.lineTo(s - 2, s - 2);
                bread.lineTo(2, 2);
                bread.closePath();
                g2.setStroke(new BasicStroke(Math.max(1.3f, s / 11.0f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.draw(bread);
                g2.drawLine(4, s - 5, s - 5, s - 5);
            }
            case "lunch" -> {
                // Cloche copri-piatto
                g2.fillArc(2, s / 4, s - 4, s / 2, 0, 180);
                g2.setStroke(new BasicStroke(Math.max(1.5f, s / 9.0f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine(1, s / 2 + 2, s - 2, s / 2 + 2);
                int handle = Math.max(2, s / 6);
                g2.fillOval((s - handle) / 2, Math.max(1, s / 7), handle, handle);
            }
            case "apple" -> {
                // Mela con picciolo e fogliolina
                int aw = s - 4;
                int ah = s * 5 / 8;
                g2.fillOval(2, s - ah - 2, aw, ah);
                g2.setStroke(new BasicStroke(Math.max(1.3f, s / 11.0f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine(s / 2, s - ah - 2, s / 2, 2);
                Path2D.Double leaf = new Path2D.Double();
                leaf.moveTo(s / 2.0, 4);
                leaf.quadTo(s * 0.75, 2, s * 0.8, 5);
                leaf.quadTo(s * 0.65, 6, s / 2.0, 4);
                g2.fill(leaf);
            }
            case "dinner" -> {
                // Posate (forchetta a sinistra + coltello a destra)
                int leftX = Math.max(3, s / 4);
                g2.setStroke(new BasicStroke(Math.max(1.3f, s / 12.0f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine(leftX, s - 2, leftX, s / 2);
                g2.drawLine(leftX - 2, 2, leftX - 2, s / 2);
                g2.drawLine(leftX, 2, leftX, s / 2);
                g2.drawLine(leftX + 2, 2, leftX + 2, s / 2);
                g2.drawLine(leftX - 2, s / 2, leftX + 2, s / 2);

                int rightX = s - Math.max(3, s / 4) - 1;
                g2.drawLine(rightX, s - 2, rightX, 2);
                Path2D.Double blade = new Path2D.Double();
                blade.moveTo(rightX, 2);
                blade.quadTo(rightX - Math.max(2, s / 5), s / 3.5, rightX, s * 0.6);
                blade.closePath();
                g2.fill(blade);
            }
            case "moon" -> {
                Area a1 = new Area(new Ellipse2D.Double(1, 1, s - 3, s - 3));
                Area a2 = new Area(new Ellipse2D.Double(s * 0.38, -1, s - 2, s - 2));
                a1.subtract(a2);
                g2.fill(a1);
                int starX = s - Math.max(4, s / 3);
                int starY = Math.max(3, s / 4);
                int starR = Math.max(2, s / 6);
                g2.drawLine(starX - starR, starY, starX + starR, starY);
                g2.drawLine(starX, starY - starR, starX, starY + starR);
            }
            case "flame", "calories" -> {
                Path2D.Double p = new Path2D.Double();
                p.moveTo(s / 2.0, 1.0);
                p.curveTo(s * 0.9, s * 0.35, s * 0.95, s * 0.75, s / 2.0, s - 1.0);
                p.curveTo(s * 0.05, s * 0.75, s * 0.1, s * 0.35, s / 2.0, 1.0);
                p.closePath();
                g2.fill(p);
                // Nucleo interno chiaro
                Path2D.Double core = new Path2D.Double();
                core.moveTo(s / 2.0, s * 0.45);
                core.curveTo(s * 0.72, s * 0.6, s * 0.72, s * 0.8, s / 2.0, s - 2.0);
                core.curveTo(s * 0.28, s * 0.8, s * 0.28, s * 0.6, s / 2.0, s * 0.45);
                core.closePath();
                g2.setColor(Color.WHITE);
                g2.fill(core);
            }
            case "bolt", "zap", "energy" -> {
                Path2D.Double p = new Path2D.Double();
                p.moveTo(s * 0.58, 1);
                p.lineTo(s * 0.22, s * 0.52);
                p.lineTo(s * 0.48, s * 0.52);
                p.lineTo(s * 0.38, s - 1);
                p.lineTo(s * 0.78, s * 0.42);
                p.lineTo(s * 0.52, s * 0.42);
                p.closePath();
                g2.fill(p);
            }
            case "plus", "add" -> {
                g2.setStroke(new BasicStroke(Math.max(2.0f, s / 7.0f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine(s / 2, 2, s / 2, s - 2);
                g2.drawLine(2, s / 2, s - 2, s / 2);
            }
            case "protein" -> {
                Path2D.Double shield = new Path2D.Double();
                shield.moveTo(2, 2);
                shield.lineTo(s - 2, 2);
                shield.lineTo(s - 2, s * 0.55);
                shield.quadTo(s / 2.0, s - 1, 2, s * 0.55);
                shield.closePath();
                g2.fill(shield);
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("Segoe UI", Font.BOLD, Math.max(8, s - 6)));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString("P", (s - fm.stringWidth("P")) / 2, (s + fm.getAscent()) / 2 - 2);
            }
            case "carbs" -> {
                g2.setStroke(new BasicStroke(Math.max(1.3f, s / 10.0f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine(s / 2, 2, s / 2, s - 1);
                int step = Math.max(3, s / 5);
                for (int y = 3; y < s - 3; y += step) {
                    g2.drawLine(s / 2, y + step, s / 4, y);
                    g2.drawLine(s / 2, y + step, s - s / 4, y);
                }
            }
            case "fat" -> {
                Path2D.Double p = new Path2D.Double();
                p.moveTo(s / 2.0, 1.5);
                p.quadTo(s - 1.5, s * 0.58, s / 2.0, s - 1.5);
                p.quadTo(1.5, s * 0.58, s / 2.0, 1.5);
                p.closePath();
                g2.fill(p);
            }
            case "water" -> {
                Path2D.Double p = new Path2D.Double();
                p.moveTo(s / 2.0, 1.0);
                p.curveTo(s * 0.95, s * 0.5, s * 0.95, s - 1.0, s / 2.0, s - 1.0);
                p.curveTo(s * 0.05, s - 1.0, s * 0.05, s * 0.5, s / 2.0, 1.0);
                p.closePath();
                g2.fill(p);
                g2.setColor(Color.WHITE);
                g2.setStroke(new BasicStroke(Math.max(1.0f, s / 12.0f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawArc((int)(s * 0.22), (int)(s * 0.45), (int)(s * 0.35), (int)(s * 0.35), 90, 90);
            }
            case "bank", "piggy" -> {
                g2.setStroke(new BasicStroke(Math.max(1.4f, s / 10.0f)));
                g2.drawOval(2, 2, s - 5, s - 5);
                int rIn = Math.max(2, s - 8);
                g2.drawOval((s - rIn) / 2, (s - rIn) / 2, rIn, rIn);
                g2.setFont(new Font("Segoe UI", Font.BOLD, Math.max(9, s - 7)));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString("€", (s - fm.stringWidth("€")) / 2, (s + fm.getAscent()) / 2 - 2);
            }
            case "settings", "gear" -> {
                g2.setStroke(new BasicStroke(Math.max(1.8f, s / 7.0f)));
                int rad = Math.max(4, s / 3);
                g2.drawOval((s - rad) / 2, (s - rad) / 2, rad, rad);
                g2.setStroke(new BasicStroke(Math.max(1.4f, s / 10.0f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine(s / 2, 1, s / 2, s - 2);
                g2.drawLine(1, s / 2, s - 2, s / 2);
            }
            case "edit", "pencil" -> {
                g2.setStroke(new BasicStroke(Math.max(1.8f, s / 8.0f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine(s - 3, 2, 4, s - 5);
                g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine(4, s - 5, 2, s - 2);
                g2.drawLine(2, s - 2, 5, s - 4);
            }
            case "move", "arrow_right" -> {
                g2.setStroke(new BasicStroke(Math.max(1.6f, s / 9.0f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine(3, s / 2, s - 4, s / 2);
                g2.drawLine(s - 7, s / 2 - 4, s - 4, s / 2);
                g2.drawLine(s - 7, s / 2 + 4, s - 4, s / 2);
            }
            case "arrow_left" -> {
                g2.setStroke(new BasicStroke(Math.max(1.6f, s / 9.0f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine(s - 3, s / 2, 4, s / 2);
                g2.drawLine(7, s / 2 - 4, 4, s / 2);
                g2.drawLine(7, s / 2 + 4, 4, s / 2);
            }
            case "delete", "trash" -> {
                g2.setStroke(new BasicStroke(Math.max(1.3f, s / 11.0f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine(1, 4, s - 2, 4);
                g2.drawLine(s / 2 - 2, 2, s / 2 + 2, 2);
                g2.drawPolyline(new int[]{3, 4, s - 5, s - 4}, new int[]{5, s - 2, s - 2, 5}, 4);
                g2.drawLine(s / 2, 6, s / 2, s - 4);
            }
            case "copy" -> {
                g2.setStroke(new BasicStroke(Math.max(1.2f, s / 12.0f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawRoundRect(1, 1, s - 6, s - 6, 2, 2);
                g2.setColor(Color.WHITE);
                g2.fillRect(5, 5, s - 6, s - 6);
                g2.setColor(color);
                g2.drawRoundRect(5, 5, s - 6, s - 6, 2, 2);
            }
            case "export" -> {
                g2.setStroke(new BasicStroke(Math.max(1.4f, s / 10.0f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawPolyline(new int[]{2, 2, s - 3, s - 3}, new int[]{s / 2, s - 2, s - 2, s / 2}, 4);
                g2.drawLine(s / 2, 2, s / 2, s - 4);
                g2.drawLine(s / 2 - 3, 5, s / 2, 2);
                g2.drawLine(s / 2 + 3, 5, s / 2, 2);
            }
            case "search" -> {
                int r = s - 7;
                g2.setStroke(new BasicStroke(Math.max(1.5f, s / 9.0f)));
                g2.drawOval(2, 2, r, r);
                g2.setStroke(new BasicStroke(Math.max(2.2f, s / 6.5f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine(r, r, s - 2, s - 2);
            }
            case "sparkle", "ai" -> {
                Path2D.Double p = new Path2D.Double();
                p.moveTo(s / 2.0, 1);
                p.quadTo(s / 2.0, s / 2.0, s - 1, s / 2.0);
                p.quadTo(s / 2.0, s / 2.0, s / 2.0, s - 1);
                p.quadTo(s / 2.0, s / 2.0, 1, s / 2.0);
                p.quadTo(s / 2.0, s / 2.0, s / 2.0, 1);
                p.closePath();
                g2.fill(p);
            }
            case "check" -> {
                g2.setStroke(new BasicStroke(Math.max(2.0f, s / 7.0f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine(2, (int)(s * 0.52), (int)(s * 0.42), s - 3);
                g2.drawLine((int)(s * 0.42), s - 3, s - 2, 3);
            }
            case "clear", "close" -> {
                g2.setStroke(new BasicStroke(Math.max(1.8f, s / 8.0f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine(3, 3, s - 4, s - 4);
                g2.drawLine(s - 4, 3, 3, s - 4);
            }
            case "menu", "hamburger" -> {
                float strokeW = Math.max(1.8f, s / 8.5f);
                g2.setStroke(new BasicStroke(strokeW, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int padX = Math.max(2, s / 7);
                int yTop = Math.max(3, s / 4);
                int yMid = s / 2;
                int yBot = s - yTop;
                g2.drawLine(padX, yTop, s - padX, yTop);
                g2.drawLine(padX, yMid, s - padX, yMid);
                g2.drawLine(padX, yBot, s - padX, yBot);
            }
            default -> {
                g2.fillOval(2, 2, s - 4, s - 4);
            }
        }
    }

    /**
     * Carica e scala un'icona alla dimensione target con rendering bilineare anti-alias.
     * Se la risorsa non è disponibile, genera un'icona vettoriale di fallback.
     */
    public static ImageIcon loadScaledIcon(String resourceName, int targetW, int targetH) {
        String cacheKey = resourceName + "_" + targetW + "x" + targetH;
        if (CACHE.containsKey(cacheKey)) {
            return CACHE.get(cacheKey);
        }

        Image rawImage = loadRawImage(resourceName);

        if (rawImage == null) {
            ImageIcon fallback = createFallbackIcon(resourceName, targetW, targetH);
            CACHE.put(cacheKey, fallback);
            return fallback;
        }

        int origW = rawImage.getWidth(null);
        int origH = rawImage.getHeight(null);

        // Se l'immagine non è ancora caricata completamente
        if (origW <= 0 || origH <= 0) {
            ImageIcon temp = new ImageIcon(rawImage);
            origW = temp.getIconWidth();
            origH = temp.getIconHeight();
        }

        if (origW <= 0 || origH <= 0) {
            ImageIcon fallback = createFallbackIcon(resourceName, targetW, targetH);
            CACHE.put(cacheKey, fallback);
            return fallback;
        }

        // Calcola dimensioni preservando l'aspect ratio originale
        double scale = Math.min((double) targetW / origW, (double) targetH / origH);
        int scaledW = Math.max(1, (int) Math.round(origW * scale));
        int scaledH = Math.max(1, (int) Math.round(origH * scale));

        BufferedImage buf = new BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = buf.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int x = (targetW - scaledW) / 2;
        int y = (targetH - scaledH) / 2;
        g2.drawImage(rawImage, x, y, scaledW, scaledH, null);
        g2.dispose();

        ImageIcon icon = new ImageIcon(buf);
        CACHE.put(cacheKey, icon);
        return icon;
    }

    private static Image loadRawImage(String resourceName) {
        URL url = IconHelper.class.getResource("/icons/" + resourceName);
        if (url != null) {
            return new ImageIcon(url).getImage();
        }

        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        if (cl != null) {
            url = cl.getResource("icons/" + resourceName);
            if (url != null) {
                return new ImageIcon(url).getImage();
            }
        }

        File file = new File("src/main/resources/icons/" + resourceName);
        if (file.exists()) {
            return new ImageIcon(file.getAbsolutePath()).getImage();
        }

        File fileTarget = new File("target/classes/icons/" + resourceName);
        if (fileTarget.exists()) {
            return new ImageIcon(fileTarget.getAbsolutePath()).getImage();
        }

        return null;
    }

    public static Image loadAppIcon() {
        ImageIcon icon = loadScaledIcon("moderatamente_attivo.png", 64, 64);
        if (icon != null) {
            return icon.getImage();
        }
        return null;
    }

    private static ImageIcon createFallbackIcon(String resourceName, int w, int h) {
        BufferedImage buf = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = buf.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g2.setColor(new Color(239, 246, 255));
        g2.fillRoundRect(2, 2, w - 4, h - 4, 8, 8);

        g2.setColor(UiTheme.PRIMARY);
        g2.drawRoundRect(2, 2, w - 4, h - 4, 8, 8);

        String letter = resourceName != null && !resourceName.isEmpty()
                ? resourceName.substring(0, 1).toUpperCase()
                : "G";

        g2.setFont(new Font("Segoe UI", Font.BOLD, Math.max(12, h / 3)));
        FontMetrics fm = g2.getFontMetrics();
        int tx = (w - fm.stringWidth(letter)) / 2;
        int ty = (h + fm.getAscent()) / 2 - 2;
        g2.drawString(letter, tx, ty);

        g2.dispose();
        return new ImageIcon(buf);
    }
}

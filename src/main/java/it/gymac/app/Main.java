package it.gymac.app;

import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;
import it.gymac.ui.theme.UiTheme;
import it.gymac.ui.views.MainFrame;

import javax.swing.*;
import java.awt.*;

/**
 * Entry point applicativo per "Gym AC — Calcolo Macronutrienti e Fabbisogno Calorico".
 * <p>
 * Inizializza FlatLaf prima della creazione di qualsiasi componente Swing,
 * configura i token grafici globali su griglia da 4px e avvia {@link MainFrame}
 * sull'Event Dispatch Thread (EDT).
 */
public class Main {

    public static void main(String[] args) {
        // Proprietà di rendering font e scalatura High-DPI
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        System.setProperty("sun.java2d.uiScale.enabled", "true");

        // Inizializzazione obbligatoria di FlatLaf prima di istanziare la GUI
        configureLookAndFeel();

        // Avvio sicuro della GUI sull'Event Dispatch Thread (EDT)
        EventQueue.invokeLater(() -> {
            MainFrame mainFrame = new MainFrame("Gym AC — Calcolo Macronutrienti & Fabbisogno Calorico");
            mainFrame.setLocationRelativeTo(null);
            mainFrame.setResizable(true);
            mainFrame.setVisible(true);
        });
    }

    /**
     * Configura il Look &amp; Feel FlatLaf (FlatLightLaf) e registra le proprietà
     * globali UIManager allineate alla griglia di spaziatura da 4px.
     */
    private static void configureLookAndFeel() {
        try {
            // Token visivi FlatLaf globali (multipli di 4px)
            UIManager.put("Component.arc", UiTheme.SPACE_8);
            UIManager.put("Button.arc", UiTheme.SPACE_8);
            UIManager.put("TextComponent.arc", UiTheme.SPACE_8);
            UIManager.put("CheckBox.arc", UiTheme.SPACE_4);
            UIManager.put("ProgressBar.arc", UiTheme.SPACE_8);
            UIManager.put("Component.focusWidth", 1);
            UIManager.put("Component.innerFocusWidth", 0);
            UIManager.put("Component.focusColor", UiTheme.BORDER_ACTIVE);

            // Scrollbar moderne e pulite
            UIManager.put("ScrollBar.width", UiTheme.SPACE_12);
            UIManager.put("ScrollBar.thumbArc", 999);
            UIManager.put("ScrollBar.showButtons", false);

            // Tabelle con righe ariose (36px = 9 * 4px)
            UIManager.put("Table.rowHeight", 36);
            UIManager.put("Table.showHorizontalLines", false);
            UIManager.put("Table.showVerticalLines", false);
            UIManager.put("Table.intercellSpacing", new Dimension(0, 0));

            // Imposta FlatLightLaf (coerente con le superfici Card chiare e la sidebar scura)
            FlatLightLaf.setup();
            FlatLaf.updateUI();
        } catch (Exception ex) {
            // Fallback difensivo sul Look & Feel di sistema se FlatLaf non fosse disponibile
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
            }
        }
    }
}

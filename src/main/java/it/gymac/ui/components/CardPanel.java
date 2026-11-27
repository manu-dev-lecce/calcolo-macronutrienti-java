package it.gymac.ui.components;

import it.gymac.ui.theme.UiTheme;

import javax.swing.*;
import java.awt.*;

/**
 * Pannello "Card" riutilizzabile conforme al design system Gym AC.
 * <p>
 * Garantisce spaziature rigorosamente multiple di 4px (padding esterno 16px/24px,
 * gap verticale 12px/16px tra titolo e contenuto) e bordo sottile uniforme.
 */
public class CardPanel extends JPanel {

    private final JPanel bodyPanel;

    /**
     * Crea una Card senza intestazione con padding standard da 16px.
     */
    public CardPanel() {
        this(null, null, UiTheme.SPACE_16);
    }

    /**
     * Crea una Card con titolo sezione e padding standard da 16px.
     *
     * @param title titolo sezione mostrato in alto nella card
     */
    public CardPanel(String title) {
        this(title, null, UiTheme.SPACE_16);
    }

    /**
     * Crea una Card configurabile con titolo, sottotitolo opzionale e padding multiplo di 4px.
     *
     * @param title    titolo sezione (opzionale, può essere {@code null})
     * @param subtitle sottotitolo descrittivo opzionale
     * @param padding  padding interno in px (multiplo di 4px, es. 16 o 24)
     */
    public CardPanel(String title, String subtitle, int padding) {
        setLayout(new BorderLayout(0, UiTheme.SPACE_12));
        setBackground(UiTheme.CARD_BG);
        setBorder(UiTheme.createCardBorder(padding));

        if (title != null && !title.isBlank()) {
            JPanel header = new JPanel();
            header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
            header.setOpaque(false);

            JLabel lblTitle = new JLabel(title);
            lblTitle.setFont(UiTheme.FONT_CARD_TITLE);
            lblTitle.setForeground(UiTheme.PRIMARY_DARK);
            lblTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
            header.add(lblTitle);

            if (subtitle != null && !subtitle.isBlank()) {
                header.add(Box.createVerticalStrut(UiTheme.SPACE_4));
                JLabel lblSub = new JLabel(subtitle);
                lblSub.setFont(UiTheme.FONT_METRIC_SUB);
                lblSub.setForeground(UiTheme.TEXT_MUTED);
                lblSub.setAlignmentX(Component.LEFT_ALIGNMENT);
                header.add(lblSub);
            }

            add(header, BorderLayout.NORTH);
        }

        this.bodyPanel = new JPanel(new BorderLayout());
        this.bodyPanel.setOpaque(false);
        add(this.bodyPanel, BorderLayout.CENTER);
    }

    /**
     * Restituisce il pannello interno destinato a ospitare i controlli della card.
     */
    public JPanel getBodyPanel() {
        return bodyPanel;
    }

    /**
     * Imposta comodamente il contenuto centrale della card.
     */
    public void setContent(JComponent content) {
        bodyPanel.removeAll();
        bodyPanel.add(content, BorderLayout.CENTER);
        bodyPanel.revalidate();
        bodyPanel.repaint();
    }
}

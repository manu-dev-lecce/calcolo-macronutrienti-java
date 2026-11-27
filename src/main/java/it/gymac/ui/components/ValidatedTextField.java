package it.gymac.ui.components;

import it.gymac.ui.theme.UiTheme;

import javax.swing.*;
import java.awt.*;

/**
 * Campo di input ergonomico riutilizzabile con prevenzione errori inline.
 * <p>
 * Struttura su griglia da 4px:
 * <ul>
 *   <li>Etichetta superiore allineata a sinistra ({@code JLabel})</li>
 *   <li>Campo {@link JTextField} con placeholder FlatLaf e bordo di errore nativo ({@code outline = error})</li>
 *   <li>Riga dedicata sotto il campo (altezza fissa 16px) riservata al messaggio di validazione inline
 *       in rosso, così da evitare salti di layout quando gli errori compaiono o spariscono.</li>
 * </ul>
 */
public class ValidatedTextField extends JPanel {

    private final JLabel fieldLabel;
    private final JTextField textField;
    private final JLabel errorLabel;

    /**
     * Crea un campo input validato con etichetta, valore iniziale e testo placeholder.
     *
     * @param labelText    etichetta descrittiva (es. "Altezza (cm)")
     * @param initialValue valore iniziale opzionale
     * @param placeholder  suggerimento visivo interno (es. "es. 175")
     */
    public ValidatedTextField(String labelText, String initialValue, String placeholder) {
        setLayout(new GridBagLayout());
        setOpaque(false);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        // 1. Etichetta superiore allineata in modo coerente
        fieldLabel = new JLabel(labelText);
        fieldLabel.setFont(UiTheme.FONT_LABEL_BOLD);
        fieldLabel.setForeground(UiTheme.TEXT_MAIN);
        gbc.gridy = 0;
        gbc.insets = new Insets(0, 0, UiTheme.SPACE_4, 0);
        add(fieldLabel, gbc);

        // 2. Campo input FlatLaf
        textField = new JTextField(initialValue != null ? initialValue : "", 12);
        textField.setPreferredSize(new Dimension(160, 36));
        UiTheme.applyFieldStyle(textField);
        if (placeholder != null && !placeholder.isBlank()) {
            UiTheme.setPlaceholder(textField, placeholder);
        }
        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, UiTheme.SPACE_4, 0);
        add(textField, gbc);

        // 3. Spazio riservato sotto il campo per validazione inline (16px fissi)
        errorLabel = new JLabel(" ");
        errorLabel.setFont(UiTheme.FONT_ERROR_INLINE);
        errorLabel.setForeground(UiTheme.DANGER_RED);
        errorLabel.setPreferredSize(new Dimension(160, UiTheme.SPACE_16));
        errorLabel.setMinimumSize(new Dimension(100, UiTheme.SPACE_16));
        gbc.gridy = 2;
        gbc.insets = new Insets(0, 0, 0, 0);
        add(errorLabel, gbc);
    }

    /**
     * Imposta o cancella lo stato di errore inline sotto il campo.
     *
     * @param message testo errore da mostrare in rosso, oppure {@code null}/vuoto per stato valido
     */
    public void setError(String message) {
        boolean hasErr = message != null && !message.isBlank();
        if (hasErr) {
            errorLabel.setText(message);
            errorLabel.setToolTipText(message);
        } else {
            errorLabel.setText(" ");
            errorLabel.setToolTipText(null);
        }
        UiTheme.applyErrorState(textField, hasErr);
    }

    /**
     * Rimuove qualsiasi messaggio e bordo di errore dal campo.
     */
    public void clearError() {
        setError(null);
    }

    public boolean hasError() {
        String txt = errorLabel.getText();
        return txt != null && !txt.trim().isEmpty();
    }

    public String getText() {
        return textField.getText();
    }

    public void setText(String text) {
        textField.setText(text != null ? text : "");
    }

    public JTextField getTextField() {
        return textField;
    }

    public JLabel getFieldLabel() {
        return fieldLabel;
    }

    public String getErrorMessage() {
        return hasError() ? errorLabel.getText() : null;
    }
}

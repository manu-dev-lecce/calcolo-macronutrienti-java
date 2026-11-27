package it.gymac.ui.components;

import it.gymac.domain.NutritionPlan;
import it.gymac.ui.theme.IconHelper;
import it.gymac.ui.theme.UiTheme;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Sidebar di navigazione laterale fissa (240px, >= 200px) conforme alla griglia da 4px.
 * <p>
 * Fornisce:
 * <ul>
 *   <li>Brand header con logo e badge applicativo</li>
 *   <li>Voci di navigazione con gap verticale uniforme di 8px e stati active/hover</li>
 *   <li>Widget riepilogativo live del target giornaliero</li>
 *   <li>Footer informativo discreto</li>
 * </ul>
 */
public class NavigationSidebar extends JPanel {

    private final Consumer<Integer> onNavigate;
    private final List<NavItemPanel> navItems = new ArrayList<>();
    private int activeIndex = 0;

    // Live Target Widget in Sidebar
    private final JPanel targetWidget = new JPanel(new BorderLayout(UiTheme.SPACE_8, UiTheme.SPACE_8));
    private final JLabel lblTargetTitle = new JLabel("TARGET ATTIVO");
    private final JLabel lblTargetKcal = new JLabel("Nessun target");
    private final JLabel lblTargetMacros = new JLabel("Calcola il tuo fabbisogno");

    public NavigationSidebar(Consumer<Integer> onNavigate) {
        this.onNavigate = onNavigate;

        // Larghezza >= 200px e multiplo di 4px (240px preferiti, 220px minimi)
        setPreferredSize(new Dimension(240, 0));
        setMinimumSize(new Dimension(220, 0));
        setBackground(UiTheme.HEADER_BG_START);
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, UiTheme.HEADER_BG_END));

        initLayout();
    }

    private void initLayout() {
        // 1. Sezione Superiore: Brand Header & Menu Voci
        JPanel topContainer = new JPanel();
        topContainer.setLayout(new BoxLayout(topContainer, BoxLayout.Y_AXIS));
        topContainer.setOpaque(false);

        // Header Brand (padding 16px)
        JPanel brandHeader = new JPanel(new BorderLayout(UiTheme.SPACE_8, UiTheme.SPACE_4));
        brandHeader.setOpaque(false);
        brandHeader.setBorder(new EmptyBorder(UiTheme.SPACE_16, UiTheme.SPACE_16, UiTheme.SPACE_16, UiTheme.SPACE_16));

        JPanel titleRow = new JPanel(new FlowLayout(FlowLayout.LEFT, UiTheme.SPACE_8, 0));
        titleRow.setOpaque(false);

        JLabel iconLabel = new JLabel(IconHelper.getVectorIcon("gym", UiTheme.SPACE_24, new Color(56, 189, 248)));
        titleRow.add(iconLabel);

        JLabel brandLabel = new JLabel("Gym AC");
        brandLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        brandLabel.setForeground(Color.WHITE);
        titleRow.add(brandLabel);

        JLabel badge = new JLabel("PRO");
        badge.setFont(new Font("Segoe UI", Font.BOLD, 9));
        badge.setForeground(new Color(56, 189, 248));
        badge.setBackground(new Color(15, 42, 74));
        badge.setOpaque(true);
        badge.setBorder(new CompoundBorder(
                new LineBorder(new Color(14, 165, 233), 1, true),
                new EmptyBorder(0, UiTheme.SPACE_4, 0, UiTheme.SPACE_4)
        ));
        titleRow.add(badge);

        JLabel subtitle = new JLabel("Nutrizione & Macro Scientifici");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        subtitle.setForeground(UiTheme.TEXT_LIGHT);
        subtitle.setBorder(new EmptyBorder(UiTheme.SPACE_4, UiTheme.SPACE_32, 0, 0));

        brandHeader.add(titleRow, BorderLayout.NORTH);
        brandHeader.add(subtitle, BorderLayout.SOUTH);

        topContainer.add(brandHeader);

        // Separatore sottile
        JSeparator sep = new JSeparator();
        sep.setForeground(UiTheme.HEADER_BG_END);
        sep.setBackground(UiTheme.HEADER_BG_END);
        sep.setMaximumSize(new Dimension(Short.MAX_VALUE, 1));
        topContainer.add(sep);
        topContainer.add(Box.createVerticalStrut(UiTheme.SPACE_16));

        // Intestazione Sezione Menu
        JPanel menuTitlePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, UiTheme.SPACE_16, 0));
        menuTitlePanel.setOpaque(false);
        JLabel lblMenu = new JLabel("NAVIGAZIONE PRINCIPALE");
        lblMenu.setFont(new Font("Segoe UI", Font.BOLD, 10));
        lblMenu.setForeground(UiTheme.TEXT_MUTED);
        menuTitlePanel.add(lblMenu);
        topContainer.add(menuTitlePanel);
        topContainer.add(Box.createVerticalStrut(UiTheme.SPACE_8));

        // Voci di Navigazione separate con gap di 8px
        addNavItem(topContainer, 0, "target", "BMR, TDEE & Macro", "Calcolo");
        addNavItem(topContainer, 1, "food", "Database Alimenti", "240+ Cibi");
        addNavItem(topContainer, 2, "diary", "Diario & Tracker", "Live");
        addNavItem(topContainer, 3, "calendar", "Piano Settimanale", "7 Giorni");

        add(topContainer, BorderLayout.NORTH);

        // 2. Sezione Inferiore: Target Widget & Footer
        JPanel bottomContainer = new JPanel();
        bottomContainer.setLayout(new BoxLayout(bottomContainer, BoxLayout.Y_AXIS));
        bottomContainer.setOpaque(false);
        bottomContainer.setBorder(new EmptyBorder(UiTheme.SPACE_12, UiTheme.SPACE_16, UiTheme.SPACE_16, UiTheme.SPACE_16));

        initTargetWidget();
        bottomContainer.add(targetWidget);
        bottomContainer.add(Box.createVerticalStrut(UiTheme.SPACE_12));

        JPanel footerPanel = new JPanel(new BorderLayout());
        footerPanel.setOpaque(false);

        JLabel lblVer = new JLabel("Gym AC • v1.2.0");
        lblVer.setFont(new Font("Segoe UI", Font.BOLD, 10));
        lblVer.setForeground(UiTheme.TEXT_MUTED);
        footerPanel.add(lblVer, BorderLayout.WEST);

        JLabel lblInfo = new JLabel("Java 17 • FlatLaf");
        lblInfo.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        lblInfo.setForeground(new Color(71, 85, 105));
        footerPanel.add(lblInfo, BorderLayout.EAST);

        bottomContainer.add(footerPanel);

        add(bottomContainer, BorderLayout.SOUTH);
        setActiveIndex(0);
    }

    private void addNavItem(JPanel container, int index, String icon, String title, String badgeText) {
        NavItemPanel item = new NavItemPanel(index, icon, title, badgeText, idx -> {
            setActiveIndex(idx);
            if (onNavigate != null) {
                onNavigate.accept(idx);
            }
        });
        navItems.add(item);
        container.add(item);
        container.add(Box.createVerticalStrut(UiTheme.SPACE_8));
    }

    private void initTargetWidget() {
        targetWidget.setBackground(new Color(24, 33, 50));
        targetWidget.setBorder(new CompoundBorder(
                new LineBorder(new Color(38, 52, 78), 1, true),
                new EmptyBorder(UiTheme.SPACE_12, UiTheme.SPACE_12, UiTheme.SPACE_12, UiTheme.SPACE_12)
        ));
        targetWidget.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        lblTargetTitle.setFont(new Font("Segoe UI", Font.BOLD, 10));
        lblTargetTitle.setForeground(UiTheme.TEXT_LIGHT);

        lblTargetKcal.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblTargetKcal.setForeground(new Color(56, 189, 248));

        lblTargetMacros.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblTargetMacros.setForeground(UiTheme.TEXT_LIGHT);

        JPanel centerPanel = new JPanel();
        centerPanel.setLayout(new BoxLayout(centerPanel, BoxLayout.Y_AXIS));
        centerPanel.setOpaque(false);
        centerPanel.add(lblTargetKcal);
        centerPanel.add(Box.createVerticalStrut(UiTheme.SPACE_4));
        centerPanel.add(lblTargetMacros);

        targetWidget.add(lblTargetTitle, BorderLayout.NORTH);
        targetWidget.add(centerPanel, BorderLayout.CENTER);

        targetWidget.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (onNavigate != null) {
                    onNavigate.accept("Nessun target".equals(lblTargetKcal.getText()) ? 0 : 2);
                }
            }
        });
    }

    public void setActiveIndex(int index) {
        this.activeIndex = index;
        for (NavItemPanel item : navItems) {
            item.setSelected(item.getIndex() == index);
        }
        repaint();
    }

    public int getActiveIndex() {
        return activeIndex;
    }

    public void updateTargetWidget(NutritionPlan plan) {
        updateTargetWidget(plan, null);
    }

    public void updateTargetWidget(NutritionPlan plan, String userName) {
        String userPrefix = (userName != null && !userName.isBlank())
                ? " • " + userName.trim().toUpperCase()
                : "";
        if (plan != null && plan.targetCalories() > 0) {
            lblTargetTitle.setText("TARGET" + userPrefix);
            lblTargetTitle.setIcon(IconHelper.getVectorIcon("target", UiTheme.SPACE_12, new Color(56, 189, 248)));
            lblTargetKcal.setText(plan.targetCalories() + " kcal");
            lblTargetKcal.setForeground(new Color(56, 189, 248));
            lblTargetMacros.setText(String.format("P: %.0fg • C: %.0fg • G: %.0fg",
                    plan.macroBreakdown().proteinGrams(),
                    plan.macroBreakdown().carbGrams(),
                    plan.macroBreakdown().fatGrams()));
        } else {
            lblTargetTitle.setText("TARGET" + userPrefix);
            lblTargetTitle.setIcon(IconHelper.getVectorIcon("target", UiTheme.SPACE_12, UiTheme.TEXT_LIGHT));
            lblTargetKcal.setText("Nessun target");
            lblTargetKcal.setForeground(UiTheme.TEXT_LIGHT);
            lblTargetMacros.setText("Calcola il tuo fabbisogno");
        }
    }

    /**
     * Singola voce cliccabile della sidebar con spaziatura su griglia da 4px.
     */
    private static class NavItemPanel extends JPanel {
        private final int index;
        private final String iconKey;
        private boolean isSelected = false;
        private boolean isHovered = false;

        private final JLabel lblIcon;
        private final JLabel lblTitle;
        private final JLabel lblBadge;

        public NavItemPanel(int index, String iconKey, String title, String badgeText, Consumer<Integer> onClick) {
            this.index = index;
            this.iconKey = iconKey;

            setLayout(new BorderLayout(UiTheme.SPACE_8, 0));
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(UiTheme.SPACE_8, UiTheme.SPACE_16, UiTheme.SPACE_8, UiTheme.SPACE_16));
            setMaximumSize(new Dimension(Short.MAX_VALUE, 44));

            lblIcon = new JLabel(IconHelper.getVectorIcon(iconKey, UiTheme.SPACE_16, UiTheme.TEXT_LIGHT));

            lblTitle = new JLabel(title);
            lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 13));
            lblTitle.setForeground(new Color(203, 213, 225));

            lblBadge = new JLabel(badgeText);
            lblBadge.setFont(new Font("Segoe UI", Font.BOLD, 9));
            lblBadge.setForeground(UiTheme.TEXT_LIGHT);
            lblBadge.setBorder(new CompoundBorder(
                    new LineBorder(new Color(51, 65, 85), 1, true),
                    new EmptyBorder(0, UiTheme.SPACE_4, 0, UiTheme.SPACE_4)
            ));

            add(lblIcon, BorderLayout.WEST);
            add(lblTitle, BorderLayout.CENTER);
            add(lblBadge, BorderLayout.EAST);

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    isHovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    isHovered = false;
                    repaint();
                }

                @Override
                public void mouseClicked(MouseEvent e) {
                    onClick.accept(index);
                }
            });
        }

        public int getIndex() {
            return index;
        }

        public void setSelected(boolean selected) {
            this.isSelected = selected;
            lblIcon.setIcon(IconHelper.getVectorIcon(iconKey, UiTheme.SPACE_16, selected ? Color.WHITE : UiTheme.TEXT_LIGHT));
            if (selected) {
                lblTitle.setForeground(Color.WHITE);
                lblBadge.setForeground(new Color(224, 242, 254));
                lblBadge.setBorder(new CompoundBorder(
                        new LineBorder(new Color(56, 189, 248), 1, true),
                        new EmptyBorder(0, UiTheme.SPACE_4, 0, UiTheme.SPACE_4)
                ));
            } else {
                lblTitle.setForeground(UiTheme.TEXT_LIGHT);
                lblBadge.setForeground(UiTheme.TEXT_MUTED);
                lblBadge.setBorder(new CompoundBorder(
                        new LineBorder(new Color(51, 65, 85), 1, true),
                        new EmptyBorder(0, UiTheme.SPACE_4, 0, UiTheme.SPACE_4)
                ));
            }
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();

            if (isSelected) {
                g2.setColor(UiTheme.PRIMARY);
                g2.fillRoundRect(UiTheme.SPACE_8, 0, w - UiTheme.SPACE_16, h, UiTheme.SPACE_8, UiTheme.SPACE_8);

                g2.setColor(new Color(56, 189, 248));
                g2.fillRoundRect(UiTheme.SPACE_8, UiTheme.SPACE_8, UiTheme.SPACE_4, h - UiTheme.SPACE_16, UiTheme.SPACE_4, UiTheme.SPACE_4);
            } else if (isHovered) {
                g2.setColor(UiTheme.HEADER_BG_END);
                g2.fillRoundRect(UiTheme.SPACE_8, 0, w - UiTheme.SPACE_16, h, UiTheme.SPACE_8, UiTheme.SPACE_8);
            }

            g2.dispose();
            super.paintComponent(g);
        }
    }
}

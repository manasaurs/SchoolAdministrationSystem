package com.school.view.theme;

import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Insets;

/**
 * Centralized theme palette, FlatLaf initialization, and Swing UI helpers.
 */
public final class UITheme {

    // Core Brand Palette (Navy Blue, White, Sky Blue, Light Grey)
    public static final Color NAVY_PRIMARY = new Color(27, 54, 93);       // #1B365D
    public static final Color NAVY_DARK = new Color(18, 37, 66);          // #122542
    public static final Color NAVY_HOVER = new Color(37, 74, 126);        // #254A7E
    public static final Color SKY_ACCENT = new Color(14, 165, 233);       // #0EA5E9
    public static final Color SKY_LIGHT = new Color(224, 242, 254);       // #E0F2FE
    public static final Color BG_LIGHT_GREY = new Color(241, 245, 249);   // #F1F5F9
    public static final Color WHITE = Color.WHITE;
    public static final Color BORDER_GREY = new Color(226, 232, 240);     // #E2E8F0
    public static final Color TEXT_PRIMARY = new Color(15, 23, 42);       // #0F172A
    public static final Color TEXT_SECONDARY = new Color(100, 116, 139);  // #64748B
    public static final Color SUCCESS = new Color(22, 163, 74);           // #16A34A
    public static final Color WARNING = new Color(217, 119, 6);           // #D97706
    public static final Color DANGER = new Color(220, 38, 38);            // #DC2626
    public static final Color TABLE_ALT_ROW = new Color(248, 250, 252);   // #F8FAFC

    public static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 22);
    public static final Font FONT_SUBTITLE = new Font("Segoe UI", Font.BOLD, 15);
    public static final Font FONT_BODY = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font FONT_BODY_BOLD = new Font("Segoe UI", Font.BOLD, 13);
    public static final Font FONT_SMALL = new Font("Segoe UI", Font.PLAIN, 12);
    public static final Font FONT_KPI = new Font("Segoe UI", Font.BOLD, 26);

    private UITheme() {
    }

    public static void setupLookAndFeel() {
        try {
            FlatLightLaf.setup();
            UIManager.put("defaultFont", FONT_BODY);
            UIManager.put("Component.arc", 8);
            UIManager.put("Button.arc", 8);
            UIManager.put("TextComponent.arc", 6);
            UIManager.put("Component.focusWidth", 1);
            UIManager.put("Component.focusColor", SKY_ACCENT);
            UIManager.put("ScrollBar.width", 10);
            UIManager.put("Table.rowHeight", 32);
            UIManager.put("Table.showHorizontalLines", true);
            UIManager.put("Table.showVerticalLines", false);
            UIManager.put("Table.gridColor", BORDER_GREY);
            UIManager.put("Table.selectionBackground", new Color(219, 234, 254));
            UIManager.put("Table.selectionForeground", TEXT_PRIMARY);
        } catch (Exception e) {
            System.err.println("Failed to initialize FlatLaf: " + e.getMessage());
        }
    }

    public static Border cardBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_GREY, 1, true),
                BorderFactory.createEmptyBorder(14, 16, 14, 16)
        );
    }

    public static JPanel createCardPanel() {
        JPanel panel = new JPanel();
        panel.setBackground(WHITE);
        panel.setBorder(cardBorder());
        return panel;
    }

    public static JButton primaryButton(String text) {
        return styledButton(text, NAVY_PRIMARY, WHITE);
    }

    public static JButton accentButton(String text) {
        return styledButton(text, SKY_ACCENT, WHITE);
    }

    public static JButton successButton(String text) {
        return styledButton(text, SUCCESS, WHITE);
    }

    public static JButton dangerButton(String text) {
        return styledButton(text, DANGER, WHITE);
    }

    public static JButton secondaryButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(FONT_BODY_BOLD);
        btn.setBackground(WHITE);
        btn.setForeground(NAVY_PRIMARY);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setMargin(new Insets(7, 14, 7, 14));
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_GREY, 1, true),
                BorderFactory.createEmptyBorder(6, 12, 6, 12)
        ));
        return btn;
    }

    public static JButton styledButton(String text, Color bg, Color fg) {
        JButton btn = new JButton(text);
        btn.setFont(FONT_BODY_BOLD);
        btn.setBackground(bg);
        btn.setForeground(fg);
        btn.setFocusPainted(false);
        btn.setOpaque(true);
        btn.setBorderPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setMargin(new Insets(7, 14, 7, 14));
        return btn;
    }

    public static void styleTable(JTable table) {
        table.setFont(FONT_BODY);
        table.setRowHeight(32);
        table.setFillsViewportHeight(true);
        table.setSelectionBackground(new Color(219, 234, 254));
        table.setSelectionForeground(TEXT_PRIMARY);
        table.setGridColor(BORDER_GREY);
        table.setIntercellSpacing(new Dimension(8, 1));

        JTableHeader header = table.getTableHeader();
        header.setFont(FONT_BODY_BOLD);
        header.setBackground(NAVY_PRIMARY);
        header.setForeground(WHITE);
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 36));
        header.setReorderingAllowed(false);

        DefaultTableCellRenderer cellRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column);
                if (!isSelected) {
                    c.setBackground(row % 2 == 0 ? WHITE : TABLE_ALT_ROW);
                    c.setForeground(TEXT_PRIMARY);
                }
                if (c instanceof JLabel lbl) {
                    lbl.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                }
                return c;
            }
        };
        table.setDefaultRenderer(Object.class, cellRenderer);
    }

    public static JScrollPane wrapTable(JTable table) {
        styleTable(table);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER_GREY, 1));
        scroll.getViewport().setBackground(WHITE);
        return scroll;
    }

    public static JTextField createTextField(int columns) {
        JTextField tf = new JTextField(columns);
        tf.setFont(FONT_BODY);
        return tf;
    }

    public static JLabel sectionHeader(String text) {
        JLabel label = new JLabel(text);
        label.setFont(FONT_TITLE);
        label.setForeground(NAVY_PRIMARY);
        return label;
    }

    public static JLabel fieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(FONT_BODY_BOLD);
        label.setForeground(TEXT_PRIMARY);
        return label;
    }

    public static void showSuccess(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Success", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void showError(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    public static void showWarning(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Warning", JOptionPane.WARNING_MESSAGE);
    }

    public static boolean confirmDelete(Component parent, String itemDescription) {
        int res = JOptionPane.showConfirmDialog(
                parent,
                "Are you sure you want to delete " + itemDescription + "?\nThis action cannot be undone.",
                "Confirm Deletion",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        return res == JOptionPane.YES_OPTION;
    }

    public static void setEmptyPlaceholder(JTextField field, String placeholder) {
        field.putClientProperty("JTextField.placeholderText", placeholder);
    }

    public static JLabel emptyStateLabel(String message) {
        JLabel lbl = new JLabel(message, SwingConstants.CENTER);
        lbl.setFont(FONT_BODY);
        lbl.setForeground(TEXT_SECONDARY);
        return lbl;
    }

    public static void setPadding(JComponent c, int top, int left, int bottom, int right) {
        c.setBorder(BorderFactory.createEmptyBorder(top, left, bottom, right));
    }
}

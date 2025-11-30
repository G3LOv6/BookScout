package login_panels;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Window;

/**
 * Reusable modern dialog helper for the whole app.
 * Supports: SUCCESS, ERROR, WARNING, INFO, CONFIRM.
 * Royal-blue themed, with rounded corners and soft shadow.
 */
public class ModernDialog {

    public enum Type {
        SUCCESS,
        ERROR,
        WARNING,
        INFO,
        CONFIRM
    }

    // Design system
    private static final Color ROYAL_BLUE   = new Color(65, 105, 225);
    private static final Color ROYAL_BLUE_D = new Color(37, 71, 178);
    private static final Color GREEN        = new Color(34, 197, 94);
    private static final Color RED          = new Color(239, 68, 68);
    private static final Color AMBER        = new Color(245, 158, 11);

    private static final Color BG_LIGHT     = new Color(248, 250, 252);
    private static final Color CARD_WHITE   = Color.WHITE;
    private static final Color TEXT_PRIMARY = new Color(17, 24, 39);
    private static final Color TEXT_SECOND  = new Color(107, 114, 128);
    private static final Color SHADOW       = new Color(15, 23, 42, 40);

    // --------------------------------------------------------------------
    // Public API
    // --------------------------------------------------------------------

    public static void showSuccess(Component parent, String message, String title) {
        show(parent, titleOrDefault(title, "Success"), message, Type.SUCCESS);
    }

    public static void showError(Component parent, String message, String title) {
        show(parent, titleOrDefault(title, "Error"), message, Type.ERROR);
    }

    public static void showWarning(Component parent, String message, String title) {
        show(parent, titleOrDefault(title, "Warning"), message, Type.WARNING);
    }

    public static void showInfo(Component parent, String message, String title) {
        show(parent, titleOrDefault(title, "Information"), message, Type.INFO);
    }

    /**
     * Confirmation dialog.
     * @return true if user clicked Yes/OK, false otherwise.
     */
    public static boolean showConfirm(Component parent, String message, String title) {
        int result = show(parent, titleOrDefault(title, "Confirm"), message, Type.CONFIRM);
        return result == JOptionPane.YES_OPTION;
    }

    // --------------------------------------------------------------------
    // Core render method
    // --------------------------------------------------------------------

    private static int show(Component parent, String title, String message, Type type) {
        Window owner = parent instanceof Window
                ? (Window) parent
                : SwingUtilities.getWindowAncestor(parent);

        final JDialog dialog = new JDialog(owner, title, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.setResizable(false);
        dialog.setUndecorated(true); // custom chrome

        // Determine accent color and icon text
        Color accent;
        String iconText;
        switch (type) {
            case SUCCESS -> {
                accent = GREEN;
                iconText = "✓";
            }
            case ERROR -> {
                accent = RED;
                iconText = "!";
            }
            case WARNING -> {
                accent = AMBER;
                iconText = "!";
            }
            case INFO -> {
                accent = ROYAL_BLUE;
                iconText = "i";
            }
            case CONFIRM -> {
                accent = ROYAL_BLUE;
                iconText = "?";
            }
            default -> {
                accent = ROYAL_BLUE;
                iconText = "i";
            }
        }

        // Root with shadow and rounded card
        JPanel shadowWrapper = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                // Outer shadow
                g2.setColor(SHADOW);
                g2.fillRoundRect(4, 6, w - 8, h - 12, 18, 18);
                // Background
                g2.setColor(CARD_WHITE);
                g2.fillRoundRect(0, 0, w - 8, h - 12, 18, 18);
                g2.dispose();
            }
        };
        shadowWrapper.setOpaque(false);
        shadowWrapper.setBorder(new EmptyBorder(12, 14, 18, 14));

        JPanel root = new JPanel(new BorderLayout(0, 0));
        root.setOpaque(false);

        // ----------------------------------------------------------------
        // Title bar
        // ----------------------------------------------------------------
        JPanel titleBar = new JPanel(new BorderLayout());
        titleBar.setOpaque(false);
        titleBar.setBorder(new EmptyBorder(12, 18, 0, 12));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 15));
        titleLabel.setForeground(TEXT_PRIMARY);

        JButton closeBtn = new JButton("×") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color bg = new Color(148, 163, 184, getModel().isRollover() ? 70 : 40);
                g2.setColor(bg);
                g2.fillOval(0, 0, getWidth(), getHeight());
                g2.setColor(TEXT_SECOND);
                g2.setFont(getFont());
                FontMetrics fm = g2.getFontMetrics();
                int x = (getWidth() - fm.stringWidth(getText())) / 2;
                int y = (getHeight() + fm.getAscent()) / 2 - 2;
                g2.drawString(getText(), x, y);
                g2.dispose();
            }
        };
        closeBtn.setBorder(null);
        closeBtn.setContentAreaFilled(false);
        closeBtn.setFocusPainted(false);
        closeBtn.setFont(new Font("SansSerif", Font.BOLD, 14));
        closeBtn.setPreferredSize(new Dimension(24, 24));
        closeBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        closeBtn.addActionListener(e -> dialog.dispose());

        titleBar.add(titleLabel, BorderLayout.WEST);
        titleBar.add(closeBtn, BorderLayout.EAST);

        // ----------------------------------------------------------------
        // Body (icon + text)
        // ----------------------------------------------------------------
        JPanel body = new JPanel(new BorderLayout());
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(10, 18, 14, 18));

        JPanel iconPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int size = Math.min(getWidth(), getHeight());
                int x = (getWidth() - size) / 2;
                int y = (getHeight() - size) / 2;
                g2.setColor(accent);
                g2.fillOval(x, y, size, size);
                g2.dispose();
            }
        };
        iconPanel.setOpaque(false);
        iconPanel.setPreferredSize(new Dimension(58, 58));
        iconPanel.setLayout(new BorderLayout());
        JLabel iconLabel = new JLabel(iconText, SwingConstants.CENTER);
        iconLabel.setForeground(Color.WHITE);
        iconLabel.setFont(new Font("SansSerif", Font.BOLD, 24));
        iconPanel.add(iconLabel, BorderLayout.CENTER);

        JPanel textPanel = new JPanel();
        textPanel.setOpaque(false);
        textPanel.setLayout(new BoxLayout(textPanel, BoxLayout.Y_AXIS));
        textPanel.setBorder(new EmptyBorder(0, 14, 0, 4));

        JTextArea msgArea = new JTextArea(message);
        msgArea.setFont(new Font("SansSerif", Font.PLAIN, 14));
        msgArea.setForeground(TEXT_SECOND);
        msgArea.setOpaque(false);
        msgArea.setLineWrap(true);
        msgArea.setWrapStyleWord(true);
        msgArea.setEditable(false);
        msgArea.setBorder(null);

        textPanel.add(msgArea);

        body.add(iconPanel, BorderLayout.WEST);
        body.add(textPanel, BorderLayout.CENTER);

        // ----------------------------------------------------------------
        // Buttons
        // ----------------------------------------------------------------
        JPanel buttonsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttonsPanel.setOpaque(false);
        buttonsPanel.setBorder(new EmptyBorder(8, 18, 14, 18));

        final int[] result = { JOptionPane.CLOSED_OPTION };

        if (type == Type.CONFIRM) {
            JButton cancelBtn = createButton("Cancel", new Color(148, 163, 184), true);
            JButton okBtn     = createButton("Confirm", accent, false);

            cancelBtn.addActionListener(e -> { result[0] = JOptionPane.NO_OPTION; dialog.dispose(); });
            okBtn.addActionListener(e -> { result[0] = JOptionPane.YES_OPTION; dialog.dispose(); });

            buttonsPanel.add(cancelBtn);
            buttonsPanel.add(okBtn);
        } else {
            JButton okBtn = createButton("OK", accent, false);
            okBtn.addActionListener(e -> { result[0] = JOptionPane.OK_OPTION; dialog.dispose(); });
            buttonsPanel.add(okBtn);
        }

        // ----------------------------------------------------------------
        // Assemble
        // ----------------------------------------------------------------
        root.add(titleBar,      BorderLayout.NORTH);
        root.add(body,          BorderLayout.CENTER);
        root.add(buttonsPanel,  BorderLayout.SOUTH);

        shadowWrapper.add(root, BorderLayout.CENTER);
        dialog.setContentPane(shadowWrapper);
        dialog.pack();

        // Ensure a comfortable default width
        int minW = 360;
        if (dialog.getWidth() < minW) {
            dialog.setSize(minW, dialog.getHeight());
        }

        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
        return result[0];
    }

    // --------------------------------------------------------------------
    // Helpers
    // --------------------------------------------------------------------

    private static String titleOrDefault(String title, String def) {
        return (title == null || title.trim().isEmpty()) ? def : title.trim();
    }

    private static JButton createButton(String text, Color color, boolean outline) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                Color base = outline
                        ? new Color(color.getRed(), color.getGreen(), color.getBlue(), 24)
                        : color;

                Color fill;
                if (getModel().isPressed()) fill = base.darker();
                else if (getModel().isRollover()) fill = base.brighter();
                else fill = base;

                g2.setColor(fill);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);

                if (outline) {
                    g2.setColor(color);
                    g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                }

                g2.setColor(outline ? color.darker() : Color.WHITE);
                g2.setFont(getFont());
                FontMetrics fm = g2.getFontMetrics();
                int x = (getWidth() - fm.stringWidth(getText())) / 2;
                int y = (getHeight() + fm.getAscent()) / 2 - 2;
                g2.drawString(getText(), x, y);
                g2.dispose();
            }
        };
        btn.setFont(new Font("SansSerif", Font.BOLD, 13));
        btn.setBorder(new EmptyBorder(7, 18, 7, 18));
        btn.setContentAreaFilled(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }
}
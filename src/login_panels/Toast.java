package login_panels;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Modern-looking non-modal toast (auto-dismiss) that matches the ModernDialog visual style:
 * - soft shadow
 * - rounded white card
 * - colored circular accent icon on the left
 * - slides up from below parent and auto-dismisses
 *
 * Usage:
 *   Toast.success(myFrame, "Saved");
 *   Toast.error(myFrame, "Failed to save");
 */
public class Toast extends JWindow {

    // Design tokens reused from ModernDialog for consistent look
    private static final Color ROYAL_BLUE = new Color(65, 105, 225);
    private static final Color GREEN = new Color(34, 197, 94);
    private static final Color RED = new Color(239, 68, 68);
    private static final Color AMBER = new Color(245, 158, 11);

    private static final Color CARD_WHITE = Color.WHITE;
    private static final Color TEXT_PRIMARY = new Color(17, 24, 39);
    private static final Color TEXT_SECOND = new Color(107, 114, 128);
    private static final Color SHADOW = new Color(15, 23, 42, 48);

    private final String message;
    private final ModernDialog.Type type;

    public Toast(Component parent, String message, ModernDialog.Type type) {
        super(SwingUtilities.getWindowAncestor(parent));
        this.message = message;
        this.type = type;

        initUI();

        // Pack and position relative to parent
        pack();
        positionAndAnimate(parent);
    }

    private void initUI() {
        setBackground(new Color(0, 0, 0, 0)); // window transparency

        JPanel shadowWrapper = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                // Draw shadow + rounded white card like ModernDialog
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();

                // soft outer shadow
                g2.setColor(SHADOW);
                g2.fillRoundRect(6, 6, w - 12, h - 12, 16, 16);

                // card
                g2.setColor(CARD_WHITE);
                g2.fillRoundRect(0, 0, w - 12, h - 12, 16, 16);

                g2.dispose();
            }
        };
        shadowWrapper.setOpaque(false);
        shadowWrapper.setBorder(new EmptyBorder(8, 8, 8, 8));

        // Build content: icon + text
        JPanel content = new JPanel(new BorderLayout(12, 0)) {
            @Override
            public Dimension getPreferredSize() {
                Dimension d = super.getPreferredSize();
                // keep toasts compact but comfortable
                d.width = Math.max(d.width, 320);
                return d;
            }
        };
        content.setOpaque(false);
        content.setBorder(new EmptyBorder(8, 12, 8, 12));

        // Determine accent and icon
        Color accent = ROYAL_BLUE;
        String iconText = "i";
        switch (type) {
            case SUCCESS -> { accent = GREEN; iconText = "✓"; }
            case ERROR   -> { accent = RED;   iconText = "!"; }
            case WARNING -> { accent = AMBER; iconText = "!"; }
            case INFO    -> { accent = ROYAL_BLUE; iconText = "i"; }
            default     -> { accent = ROYAL_BLUE; iconText = "i"; }
        }

        // Make final copies so anonymous inner classes can safely reference them
        final Color accentColor = accent;
        final String icon = iconText;

        // Icon circle panel
        JPanel iconPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int size = Math.min(getWidth(), getHeight());
                // center the circle vertically; draw from x=0 for left alignment
                int y = (getHeight() - size) / 2;
                g2.setColor(accentColor);
                g2.fillOval(0, y, size, size);
                g2.dispose();
            }
        };
        iconPanel.setOpaque(false);
        iconPanel.setPreferredSize(new Dimension(44, 44));
        iconPanel.setLayout(new GridBagLayout());

        JLabel iconLabel = new JLabel(icon);
        iconLabel.setForeground(Color.WHITE);
        iconLabel.setFont(new Font("SansSerif", Font.BOLD, 18));
        iconPanel.add(iconLabel);

        // Text area
        JTextArea msgArea = new JTextArea(message);
        msgArea.setFont(new Font("SansSerif", Font.PLAIN, 13));
        msgArea.setForeground(TEXT_PRIMARY);
        msgArea.setOpaque(false);
        msgArea.setLineWrap(true);
        msgArea.setWrapStyleWord(true);
        msgArea.setEditable(false);
        msgArea.setBorder(null);

        content.add(iconPanel, BorderLayout.WEST);
        content.add(msgArea, BorderLayout.CENTER);

        shadowWrapper.add(content, BorderLayout.CENTER);
        setContentPane(shadowWrapper);
    }

    private void positionAndAnimate(Component parent) {
        // Determine parent bounds or center on screen if null
        Rectangle parentBounds;
        if (parent != null) {
            Point p = parent.getLocationOnScreen();
            parentBounds = new Rectangle(p.x, p.y, parent.getWidth(), parent.getHeight());
        } else {
            Dimension scr = Toolkit.getDefaultToolkit().getScreenSize();
            parentBounds = new Rectangle(0, 0, scr.width, scr.height);
        }

        // Set size constraints and pack again in case font/layout changed
        pack();
        int toastW = getWidth();
        int toastH = getHeight();

        int x = parentBounds.x + (parentBounds.width - toastW) / 2;
        int startY = parentBounds.y + parentBounds.height;
        int finalY = startY - toastH - 90; // float above bottom

        setLocation(x, startY);

        Thread t = new Thread(() -> {
            try {
                SwingUtilities.invokeAndWait(() -> setVisible(true));

                // slide up
                for (int y = startY; y > finalY; y -= 6) {
                    final int yy = y;
                    SwingUtilities.invokeLater(() -> setLocation(x, yy));
                    Thread.sleep(8);
                }
                SwingUtilities.invokeLater(() -> setLocation(x, finalY));

                // stay visible
                Thread.sleep(2300);

                // slide down (dismiss)
                for (int y = finalY; y < startY + 20; y += 8) {
                    final int yy = y;
                    SwingUtilities.invokeLater(() -> setLocation(x, yy));
                    Thread.sleep(8);
                }
                SwingUtilities.invokeLater(this::dispose);

            } catch (Exception ex) {
                SwingUtilities.invokeLater(this::dispose);
                ex.printStackTrace();
            }
        }, "Toast-Animator");

        t.setDaemon(true);
        t.start();
    }

    // ------------------------------------------------------------------------
    // Convenience factory methods to match previous Toast API
    // ------------------------------------------------------------------------

    public static void success(Component parent, String msg) {
        new Toast(parent, msg, ModernDialog.Type.SUCCESS);
    }

    public static void error(Component parent, String msg) {
        new Toast(parent, msg, ModernDialog.Type.ERROR);
    }

    public static void warning(Component parent, String msg) {
        new Toast(parent, msg, ModernDialog.Type.WARNING);
    }

    public static void info(Component parent, String msg) {
        new Toast(parent, msg, ModernDialog.Type.INFO);
    }

    // Overloads accepting JFrame (keeps original usage pattern)
    public static void success(JFrame parent, String msg) { success((Component) parent, msg); }
    public static void error(JFrame parent, String msg)   { error((Component) parent, msg); }
    public static void warning(JFrame parent, String msg) { warning((Component) parent, msg); }
    public static void info(JFrame parent, String msg)    { info((Component) parent, msg); }

    // Keep the previously present custom signature (was throwing UnsupportedOperationException)
    public static void error(SettingsPanel aThis, String incorrect_confirmation_text_Account_delet, String cancelled) {
        error((Component) aThis, incorrect_confirmation_text_Account_delet);
    }
}
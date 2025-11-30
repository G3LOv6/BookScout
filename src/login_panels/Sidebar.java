package login_panels;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.net.URL;
import java.util.LinkedHashMap;
import java.util.Map;
/**
 * Modern Sidebar with Dark Mode Support for BookScout
 * @author G3LOv6
 */
public class Sidebar extends JPanel implements ThemeManager.ThemeListener {

    private final Homepage homepage;
    private final boolean isAdmin;
    private final Map<String, ModernNavItem> navItems = new LinkedHashMap<>();
    private String activePageName = "Dashboard";
    private final ThemeManager themeManager = ThemeManager.getInstance();

    public Sidebar(Homepage homepage, boolean isAdmin) {
        this.homepage = homepage;
        this.isAdmin = isAdmin;

        setOpaque(false);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setPreferredSize(new Dimension(280, 0));
        setBorder(new EmptyBorder(0, 0, 0, 0));

        themeManager.addThemeListener(this);

        initializeComponents();
        setActivePage(activePageName);
        applyCurrentTheme();
    }

    private void initializeComponents() {
        // Header
        add(createBookScoutHeader());
        add(Box.createVerticalStrut(35));

        // Main nav items
        String[] menuItems = {"Dashboard", "Profile", "Genres", "Bookstores", "Settings"};
        for (String menuItem : menuItems) {
            ModernNavItem item = new ModernNavItem(menuItem, false);
            navItems.put(menuItem, item);
            add(item);
            add(Box.createVerticalStrut(8));
        }

        // Admin item only for admins
        if (isAdmin) {
            ModernNavItem adminItem = new ModernNavItem("Admin", false);
            navItems.put("Admin", adminItem);
            add(adminItem);
            add(Box.createVerticalStrut(8));
        }

        // Push logout to bottom
        add(Box.createVerticalGlue());
        // Simple text-only logout item at the bottom
        ModernNavItem logoutItem = new ModernNavItem("Logout", true);
        add(logoutItem);
        add(Box.createVerticalStrut(20));
    }

private JPanel createBookScoutHeader() {
    JPanel headerPanel = new JPanel();
    headerPanel.setOpaque(false);
    headerPanel.setLayout(new BoxLayout(headerPanel, BoxLayout.Y_AXIS));
    headerPanel.setBorder(new EmptyBorder(35, 25, 0, 25));

    // ------------------------------------
    // LOAD IMAGE SAFELY
    // ------------------------------------
    URL imgUrl = getClass().getResource("/login_panels/search (3) (1).png");
    if (imgUrl == null) {
        System.err.println("❌ ERROR: Image not found at /login_panels/search (3) (1).png");
    }

    Image logoImg = new ImageIcon(imgUrl).getImage();

    int logoSize = 90;
    // <<< BIGGER LOGO SIZE HERE

    // ------------------------------------
    // LOGO PANEL (Transparent + Big Logo)
    // ------------------------------------
    JPanel logoPanel = new JPanel() {
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2d = (Graphics2D) g.create();
            g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Draw BIG logo
            if (logoImg != null) {
                g2d.drawImage(logoImg, 0, 0, logoSize, logoSize, this);
            }

            g2d.dispose();
        }
    };

    logoPanel.setOpaque(false);
    logoPanel.setPreferredSize(new Dimension(logoSize, logoSize));
    logoPanel.setMaximumSize(new Dimension(logoSize, logoSize));
    logoPanel.setAlignmentX(Component.CENTER_ALIGNMENT);

    // ------------------------------------
    // LABELS
    // ------------------------------------
    JLabel titleLabel = new JLabel("BookScout");
    titleLabel.setFont(new Font("Arial", Font.BOLD, 26));
    titleLabel.setForeground(Color.WHITE);
    titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

    JLabel subtitleLabel = new JLabel("QC Book Finder");
    subtitleLabel.setFont(new Font("Arial", Font.PLAIN, 14));
    subtitleLabel.setForeground(new Color(255, 255, 255, 180));
    subtitleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

    // ------------------------------------
    // ADD COMPONENTS
    // ------------------------------------
    headerPanel.add(logoPanel);
    headerPanel.add(Box.createVerticalStrut(18));
    headerPanel.add(titleLabel);
    headerPanel.add(Box.createVerticalStrut(8));
    headerPanel.add(subtitleLabel);

    return headerPanel;
}


    private void handleLogout() {
        // REPLACED: JOptionPane.showConfirmDialog with ModernDialog.showConfirm
        boolean confirmed = ModernDialog.showConfirm(
                this,
                "Are you sure you want to logout?",
                "Logout"
        );

        if (confirmed) {
            SwingUtilities.getWindowAncestor(this).dispose();
            try {
                // Assuming LoginPage is accessible
                LoginPage login = new LoginPage();
                login.setLocationRelativeTo(null);
                login.setVisible(true);
            } catch (Exception ex) {
                System.err.println("Error showing login page: " + ex.getMessage());
            }
        }
    }

    public void setActivePage(String pageName) {
        this.activePageName = pageName;
        navItems.forEach((name, item) -> item.setActive(name.equals(pageName)));
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2d = (Graphics2D) g.create();
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        GradientPaint gradient = new GradientPaint(
            0, 0, themeManager.getSidebarColor(),
            0, getHeight(), themeManager.getSidebarColor().darker()
        );
        g2d.setPaint(gradient);
        g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 25, 25);

        g2d.setColor(new Color(0, 0, 0, 15));
        g2d.fillRect(getWidth() - 2, 0, 2, getHeight());
        g2d.setColor(new Color(255, 255, 255, 8));
        for (int i = 0; i < 5; i++) {
            int y = 100 + i * 120;
            g2d.fillOval(getWidth() - 30, y, 20, 20);
            g2d.fillOval(getWidth() - 50, y + 30, 15, 15);
        }

        g2d.dispose();
        super.paintComponent(g);
    }

    @Override
    public void onThemeChanged(boolean isDarkMode) {
        applyCurrentTheme();
    }

    private void applyCurrentTheme() {
        SwingUtilities.invokeLater(() -> {
            updateUserSectionTheme();
            repaint();
        });
    }

    private void updateUserSectionTheme() {
        removeAll();
        initializeComponents();
        setActivePage(activePageName);
        revalidate();
    }

    // Modern nav item class with enhanced styling
    private class ModernNavItem extends JPanel {
        private final String text;
        private final JLabel textLabel;
        private final JLabel iconLabel;
        private final boolean isLogoutItem;
        private boolean isActive = false;
        private boolean isHovered = false;

        public ModernNavItem(String text, boolean isLogoutItem) {
            this.text = text;
            this.isLogoutItem = isLogoutItem;

            setOpaque(false);
            setLayout(new BorderLayout(15, 0));
            setBorder(new EmptyBorder(0, 20, 0, 20));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 55));
            setPreferredSize(new Dimension(280, 55));
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            iconLabel = new JLabel(getMenuIcon(text));
            iconLabel.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 20));
            iconLabel.setHorizontalAlignment(SwingConstants.CENTER);
            iconLabel.setVerticalAlignment(SwingConstants.CENTER);
            iconLabel.setPreferredSize(new Dimension(24, 24));

            textLabel = new JLabel(text);
            textLabel.setFont(new Font("Arial", Font.BOLD, 17));
            textLabel.setHorizontalAlignment(SwingConstants.LEFT);
            textLabel.setVerticalAlignment(SwingConstants.CENTER);

            // Ensure Logout starts white
            if (isLogoutItem) {
                textLabel.setForeground(Color.WHITE);
                iconLabel.setForeground(new Color(255, 255, 255, 200));
            }

            add(iconLabel, BorderLayout.WEST);
            add(textLabel, BorderLayout.CENTER);

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (isLogoutItem) {
                        handleLogout();
                    } else {
                        homepage.showPage(text);
                        setActivePage(text);
                    }
                }

                @Override
                public void mouseEntered(MouseEvent e) {
                    if (!isActive) {
                        isHovered = true;
                        repaint();
                    }
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    isHovered = false;
                    repaint();
                }
            });
            updateColors();
        }

        private String getMenuIcon(String menuText) {
            switch (menuText) {
                case "Dashboard": return "";
                case "Profile": return "";
                case "Genres": return "";
                case "Bookstores": return "";
                case "Settings": return "";
                case "Admin": return "";
                case "Logout": return "";
                default: return "▪";
            }
        }

        public void setActive(boolean active) {
            this.isActive = active;
            updateColors();
            repaint();
        }

        private void updateColors() {
            if (isLogoutItem) {
                // Always white for Logout;
                // nothing else allowed to change it
                textLabel.setForeground(Color.WHITE);
                iconLabel.setForeground(new Color(255, 255, 255, 200));
                return;
            }

            if (isActive) {
                textLabel.setForeground(themeManager.getSidebarColor());
                iconLabel.setForeground(themeManager.getSidebarColor());
            } else {
                textLabel.setForeground(Color.WHITE);
                iconLabel.setForeground(new Color(255, 255, 255, 200));
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2d = (Graphics2D) g.create();
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            if (!isLogoutItem) {
                if (isActive) {
                    g2d.setColor(Color.WHITE);
                    g2d.fill(new RoundRectangle2D.Float(10, 8, getWidth() - 20, getHeight() - 16, 25, 25));

                    g2d.setColor(new Color(0, 0, 0, 12));
                    g2d.fill(new RoundRectangle2D.Float(12, 10, getWidth() - 24, getHeight() - 20, 23, 23));

                    g2d.setColor(Color.WHITE);
                    g2d.fill(new RoundRectangle2D.Float(10, 8, getWidth() - 20, getHeight() - 16, 25, 25));

                    g2d.setColor(ThemeManager.PRIMARY_BLUE);
                    g2d.fillRoundRect(15, 15, 4, getHeight() - 30, 2, 2);
                } else if (isHovered) {
                    g2d.setColor(new Color(255, 255, 255, 25));
                    g2d.fill(new RoundRectangle2D.Float(10, 8, getWidth() - 20, getHeight() - 16, 25, 25));
                }
            } else {
                // Logout: subtle hover only, no active pill
                if (isHovered) {
                    g2d.setColor(new Color(255, 255, 255, 20));
                    g2d.fill(new RoundRectangle2D.Float(10, 8, getWidth() - 20, getHeight() - 16, 25, 25));
                }
            }

            g2d.dispose();
            super.paintComponent(g);
        }
    }
    
}
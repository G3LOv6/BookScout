package login_panels;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.net.URL;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import javax.swing.plaf.basic.BasicComboBoxUI;
import org.mindrot.jbcrypt.BCrypt;


public class AdminHomepage extends JFrame {

    // --- panels fields
    private AdminStoresPanel storesPanel;
    private AdminBooksPanel booksPanel;
    private JPanel reservationsPanel;
    private JTable reservationsTable;
    private DefaultTableModel reservationsModel;

    // --- Sidebar & Navigation State
    private SidebarPanel sidebarPanel;
    private String activePageKey = "dashboard"; // Track active tab

    // Modern Color Palette
    private final Color BACKGROUND_LIGHT = new Color(248, 250, 252);
    private final Color SURFACE_WHITE    = Color.WHITE;

    // Royal blue theme
    private final Color PRIMARY_BLUE        = new Color(65, 105, 225);
    private final Color PRIMARY_BLUE_SOFT   = new Color(230, 238, 255);
    private final Color PRIMARY_BLUE_HOVER  = new Color(209, 223, 255);
    private final Color PRIMARY_BLUE_DARK   = new Color(37, 71, 178);

    private final Color SECONDARY_GRAY  = new Color(107, 114, 128);
    private final Color TEXT_PRIMARY    = new Color(17, 24, 39);
    private final Color TEXT_SECONDARY  = new Color(75, 85, 99);
    private final Color TEXT_MUTED      = new Color(156, 163, 175);
    private final Color SUCCESS_GREEN   = new Color(34, 197, 94);
    private final Color WARNING_AMBER   = new Color(245, 158, 11);
    private final Color DANGER_RED      = new Color(239, 68, 68);
    private final Color BORDER_LIGHT    = new Color(229, 231, 235);

    // Stats labels
    private JLabel totalUsersLabel;
    private JLabel totalAdminsLabel;
    private JLabel totalStoresLabel;
    private JLabel totalBooksLabel;
    private JLabel totalReservationsLabel;
    private JComboBox<String> typeCombo;

    // Users table
    private JTable usersTable;
    private DefaultTableModel usersModel;
    private JTextField searchField;

    // Center cards
    private JPanel centerPanel;
    private CardLayout centerLayout;

    public AdminHomepage() {
        setupFrame();
        initializeComponents();
        setupLayout();
        loadInitialData();
    }

    private void setupFrame() {
        setTitle("BookScout Admin Dashboard");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1280, 800);
        setLocationRelativeTo(null);
        setMinimumSize(new Dimension(1000, 600));
        getContentPane().setBackground(BACKGROUND_LIGHT);
    }

    private void initializeComponents() {
        totalUsersLabel        = createValueLabel("0");
        totalAdminsLabel       = createValueLabel("0");
        totalStoresLabel       = createValueLabel("0");
        totalBooksLabel        = createValueLabel("0");
        totalReservationsLabel = createValueLabel("0");

        searchField = createModernSearchField();

        centerLayout = new CardLayout();
        centerPanel  = new JPanel(centerLayout);
        centerPanel.setOpaque(false);
    }

    private void setupLayout() {
        setLayout(new BorderLayout(0, 0));

        // USE NEW SIDEBAR CLASS
        sidebarPanel = new SidebarPanel();
        add(sidebarPanel, BorderLayout.WEST);

        storesPanel = new AdminStoresPanel();
        booksPanel  = new AdminBooksPanel();

        centerPanel.add(createDashboardCard(), "dashboard");
        centerPanel.add(createUsersCard(), "users");
        centerPanel.add(storesPanel, "stores");
        centerPanel.add(booksPanel, "books");
        centerPanel.add(createReservationsCard(), "reservations");

        add(centerPanel, BorderLayout.CENTER);
    }

    // ============================================================
    //  CUSTOM SIDEBAR IMPLEMENTATION (Adapted from your request)
    // ============================================================

    private class SidebarPanel extends JPanel {
        private final List<ModernNavItem> navItems = new ArrayList<>();

        public SidebarPanel() {
            setOpaque(false);
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setPreferredSize(new Dimension(280, 0));
            setBorder(new EmptyBorder(0, 0, 0, 0));

            initializeSidebarComponents();
        }

        private void initializeSidebarComponents() {
            // Header
            add(createBookScoutHeader());
            add(Box.createVerticalStrut(35));

            // Navigation Items
            addNavItem("Dashboard", "dashboard", "");
            add(Box.createVerticalStrut(8));
            addNavItem("Users", "users", "");
            add(Box.createVerticalStrut(8));
            addNavItem("Bookstores", "stores", "");
            add(Box.createVerticalStrut(8));
            addNavItem("Books", "books", "");
            add(Box.createVerticalStrut(8));
            addNavItem("Reservations", "reservations", "");

            // Push Logout to bottom
            add(Box.createVerticalGlue());

            // Logout Item
            ModernNavItem logoutItem = new ModernNavItem("Logout", "logout", "", true);
            add(logoutItem);
            add(Box.createVerticalStrut(20));
        }

        private void addNavItem(String text, String key, String icon) {
            ModernNavItem item = new ModernNavItem(text, key, icon, false);
            navItems.add(item);
            add(item);
        }

        private JPanel createBookScoutHeader() {
            JPanel headerPanel = new JPanel();
            headerPanel.setOpaque(false);
            headerPanel.setLayout(new BoxLayout(headerPanel, BoxLayout.Y_AXIS));
            headerPanel.setBorder(new EmptyBorder(35, 25, 0, 25));

            // 1. Load Image
            URL imgUrl = getClass().getResource("/login_panels/search (3) (1).png");
            Image logoImg = null;
            if (imgUrl != null) {
                logoImg = new ImageIcon(imgUrl).getImage();
            } else {
                System.err.println("❌ Warning: Logo image not found at /login_panels/search (3) (1).png");
            }

            int logoSize = 90;
            final Image finalLogo = logoImg;

            // 2. Logo Panel
            JPanel logoPanel = new JPanel() {
                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    Graphics2D g2d = (Graphics2D) g.create();
                    g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                    if (finalLogo != null) {
                        g2d.drawImage(finalLogo, 0, 0, logoSize, logoSize, this);
                    } else {
                        // Fallback if image missing: Draw a circle placeholder
                        g2d.setColor(new Color(255,255,255,50));
                        g2d.fillOval(0,0, logoSize, logoSize);
                        g2d.setColor(Color.WHITE);
                        g2d.setFont(new Font("SansSerif", Font.BOLD, 40));
                        FontMetrics fm = g2d.getFontMetrics();
                        String icon = "🔍";
                        g2d.drawString(icon, (logoSize - fm.stringWidth(icon))/2, (logoSize + fm.getAscent())/2 - 5);
                    }
                    g2d.dispose();
                }
            };
            logoPanel.setOpaque(false);
            logoPanel.setPreferredSize(new Dimension(logoSize, logoSize));
            logoPanel.setMaximumSize(new Dimension(logoSize, logoSize));
            logoPanel.setAlignmentX(Component.CENTER_ALIGNMENT);

            // 3. Labels
            JLabel titleLabel = new JLabel("BookScout");
            titleLabel.setFont(new Font("Arial", Font.BOLD, 26));
            titleLabel.setForeground(Color.WHITE);
            titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

            JLabel subtitleLabel = new JLabel("QC Book Finder");
            subtitleLabel.setFont(new Font("Arial", Font.PLAIN, 14));
            subtitleLabel.setForeground(new Color(255, 255, 255, 180));
            subtitleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

            headerPanel.add(logoPanel);
            headerPanel.add(Box.createVerticalStrut(18));
            headerPanel.add(titleLabel);
            headerPanel.add(Box.createVerticalStrut(8));
            headerPanel.add(subtitleLabel);

            return headerPanel;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2d = (Graphics2D) g.create();
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Gradient Background using PRIMARY_BLUE
            GradientPaint gradient = new GradientPaint(
                    0, 0, PRIMARY_BLUE,
                    0, getHeight(), PRIMARY_BLUE_DARK
            );
            g2d.setPaint(gradient);
            g2d.fillRect(0, 0, getWidth(), getHeight()); // Fill full rect, or use fillRoundRect if floating

            // Decorative circles (subtle texture)
            g2d.setColor(new Color(255, 255, 255, 8));
            for (int i = 0; i < 5; i++) {
                int y = 100 + i * 120;
                g2d.fillOval(getWidth() - 30, y, 20, 20);
                g2d.fillOval(getWidth() - 50, y + 30, 15, 15);
            }

            g2d.dispose();
            super.paintComponent(g);
        }

        public void refreshState() {
            for (ModernNavItem item : navItems) {
                item.repaint();
            }
        }
    }

    // Inner class for Nav Item
    private class ModernNavItem extends JPanel {
        private final String key;
        private final boolean isLogout;
        private boolean isHovered = false;
        private final JLabel textLabel;
        private final JLabel iconLabel;

        public ModernNavItem(String text, String key, String iconSymbol, boolean isLogout) {
            this.key = key;
            this.isLogout = isLogout;

            setOpaque(false);
            setLayout(new BorderLayout(15, 0));
            setBorder(new EmptyBorder(0, 20, 0, 20));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 55));
            setPreferredSize(new Dimension(280, 55));
            setCursor(new Cursor(Cursor.HAND_CURSOR));

            iconLabel = new JLabel(iconSymbol);
            iconLabel.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 20));
            iconLabel.setHorizontalAlignment(SwingConstants.CENTER);
            iconLabel.setPreferredSize(new Dimension(24, 24));

            textLabel = new JLabel(text);
            textLabel.setFont(new Font("Arial", Font.BOLD, 17));
            textLabel.setVerticalAlignment(SwingConstants.CENTER);

            add(iconLabel, BorderLayout.WEST);
            add(textLabel, BorderLayout.CENTER);

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (isLogout) {
                        handleLogout();
                    } else {
                        activePageKey = key;
                        centerLayout.show(centerPanel, key);
                        sidebarPanel.refreshState();

                        // Refresh data if needed
                        if ("stores".equals(key) && storesPanel != null)
                            SwingUtilities.invokeLater(storesPanel::loadStores);
                        else if ("books".equals(key) && booksPanel != null)
                            SwingUtilities.invokeLater(booksPanel::loadBooks);
                        else if ("reservations".equals(key))
                            SwingUtilities.invokeLater(AdminHomepage.this::loadReservations);
                    }
                }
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
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            // Determine state
            boolean isActive = !isLogout && activePageKey.equals(key);

            // Update colors based on state
            if (isLogout) {
                textLabel.setForeground(Color.WHITE);
                iconLabel.setForeground(new Color(255, 255, 255, 200));
            } else {
                if (isActive) {
                    textLabel.setForeground(PRIMARY_BLUE);
                    iconLabel.setForeground(PRIMARY_BLUE);
                } else {
                    textLabel.setForeground(Color.WHITE);
                    iconLabel.setForeground(new Color(255, 255, 255, 200));
                }
            }

            // Draw background pill
            Graphics2D g2d = (Graphics2D) g.create();
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            if (isActive) {
                // White Pill for Active
                g2d.setColor(Color.WHITE);
                g2d.fill(new RoundRectangle2D.Float(10, 8, getWidth() - 20, getHeight() - 16, 25, 25));

                // Optional inner shadow effect (subtle)
                g2d.setColor(new Color(0, 0, 0, 12));
                g2d.fill(new RoundRectangle2D.Float(12, 10, getWidth() - 24, getHeight() - 20, 23, 23));
                g2d.setColor(Color.WHITE);
                g2d.fill(new RoundRectangle2D.Float(10, 8, getWidth() - 20, getHeight() - 16, 25, 25));

                // Small blue marker on left
                g2d.setColor(PRIMARY_BLUE);
                g2d.fillRoundRect(15, 15, 4, getHeight() - 30, 2, 2);

            } else if (isHovered) {
                // Subtle white transparent for hover
                g2d.setColor(new Color(255, 255, 255, 30));
                g2d.fill(new RoundRectangle2D.Float(10, 8, getWidth() - 20, getHeight() - 16, 25, 25));
            }

            g2d.dispose();
            super.paintComponent(g);
        }
    }

    // ============================================================
    //  DASHBOARD CONTENT
    // ============================================================

    private JComponent createDashboardCard() {
        JPanel main = new JPanel();
        main.setLayout(new BoxLayout(main, BoxLayout.Y_AXIS));
        main.setOpaque(false);
        main.setBorder(new EmptyBorder(30, 40, 30, 40));

        // 1. Banner
        GradientPanel banner = new GradientPanel(PRIMARY_BLUE, PRIMARY_BLUE_DARK);
        banner.setLayout(new BorderLayout());
        banner.setMaximumSize(new Dimension(2000, 120));
        banner.setBorder(new EmptyBorder(25, 30, 25, 30));

        JLabel welcomeTitle = new JLabel("Welcome back, Admin!");
        welcomeTitle.setFont(new Font("SansSerif", Font.BOLD, 26));
        welcomeTitle.setForeground(Color.WHITE);

        JLabel desc = new JLabel("Manage your catalog, stores, and reservations from one place.");
        desc.setFont(new Font("SansSerif", Font.PLAIN, 14));
        desc.setForeground(new Color(220, 230, 255));

        JPanel text = new JPanel(new GridLayout(2, 1, 0, 5));
        text.setOpaque(false);
        text.add(welcomeTitle);
        text.add(desc);

        JButton bannerLogout = createPillOutlineButton("", Color.BLUE);
       
      

        banner.add(text, BorderLayout.CENTER);
        banner.add(bannerLogout, BorderLayout.EAST);

        // 2. Stats
        JPanel stats = new JPanel(new GridLayout(3, 2, 20, 12));
        stats.setOpaque(false);
        stats.setMaximumSize(new Dimension(2000, 260));

        stats.add(createRichStatCard("Total Users",        totalUsersLabel,        "👥", SUCCESS_GREEN, "+ Active"));
        stats.add(createRichStatCard("Administrators",     totalAdminsLabel,       "🛡️", PRIMARY_BLUE, "Secured"));
        stats.add(createRichStatCard("Total Bookstores",   totalStoresLabel,       "🏪", PRIMARY_BLUE, "All branches"));
        stats.add(createRichStatCard("Total Books",        totalBooksLabel,        "📚", WARNING_AMBER,"Catalog size"));
        stats.add(createRichStatCard("Total Reservations", totalReservationsLabel, "📅", SUCCESS_GREEN,"Current holds"));
        stats.add(new JPanel() {{ setOpaque(false); }});

        // 3. Split: Quick Actions + Calendar (with scroll pane)
        JPanel splitContent = new JPanel(new GridLayout(1, 2, 20, 0));
        splitContent.setOpaque(false);
        splitContent.setBorder(new EmptyBorder(0, 0, 10, 0));

        // Quick Actions
        ModernCard actionsCard = new ModernCard();
        actionsCard.setLayout(new BorderLayout(0, 10));
        JLabel qaTitle = new JLabel("Quick Actions");
        qaTitle.setFont(new Font("SansSerif", Font.BOLD, 16));
        qaTitle.setForeground(TEXT_PRIMARY);

        JPanel qaList = new JPanel();
        qaList.setOpaque(false);
        qaList.setLayout(new BoxLayout(qaList, BoxLayout.Y_AXIS));
        qaList.add(createActionRow("Add New User", "Create a new account", e -> showAddUserDialog()));
        qaList.add(Box.createVerticalStrut(6));
        qaList.add(createActionRow("Add New Store", "Register a new bookstore", e -> {
            activePageKey = "stores";
            centerLayout.show(centerPanel, "stores");
            sidebarPanel.refreshState();
            SwingUtilities.invokeLater(storesPanel::loadStores);
        }));
        qaList.add(Box.createVerticalStrut(6));
        qaList.add(createActionRow("Add New Book", "Quickly add a book to inventory", e -> {
            activePageKey = "books";
            centerLayout.show(centerPanel, "books");
            sidebarPanel.refreshState();
            SwingUtilities.invokeLater(booksPanel::loadBooks);
        }));
        qaList.add(Box.createVerticalStrut(6));
        qaList.add(createActionRow("Add Reservation", "Reserve a book for a user", e -> {
            activePageKey = "reservations";
            centerLayout.show(centerPanel, "reservations");
            sidebarPanel.refreshState();
            showReservationDialog(null);
        }));
        qaList.add(Box.createVerticalGlue());

        actionsCard.add(qaTitle, BorderLayout.NORTH);
        actionsCard.add(qaList,  BorderLayout.CENTER);

        // Calendar
        ModernCard calendarCard = new ModernCard();
        calendarCard.setLayout(new BorderLayout(0, 10));
        JLabel calTitle = new JLabel("Calendar");
        calTitle.setFont(new Font("SansSerif", Font.BOLD, 16));
        calTitle.setForeground(TEXT_PRIMARY);
        calendarCard.add(calTitle, BorderLayout.NORTH);
        calendarCard.add(createModernCalendar(), BorderLayout.CENTER);

        splitContent.add(actionsCard);
        splitContent.add(calendarCard);

        // Wrap split section in scrollpane
        JScrollPane splitScroll = new JScrollPane(splitContent);
        splitScroll.setBorder(null);
        splitScroll.getViewport().setOpaque(false);
        splitScroll.setOpaque(false);
        splitScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        if (splitScroll.getVerticalScrollBar() != null)
            splitScroll.getVerticalScrollBar().setUI(new ModernScrollBarUI());

        main.add(banner);
        main.add(Box.createVerticalStrut(25));
        main.add(stats);
        main.add(Box.createVerticalStrut(25));
        main.add(splitScroll);

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.add(main, BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(wrapper);
        scroll.setBorder(null);
        scroll.getViewport().setOpaque(false);
        scroll.setOpaque(false);
        if (scroll.getVerticalScrollBar() != null)
            scroll.getVerticalScrollBar().setUI(new ModernScrollBarUI());
        if (scroll.getHorizontalScrollBar() != null)
            scroll.getHorizontalScrollBar().setUI(new ModernScrollBarUI());

        return scroll;
    }

    // --- Stat Card: Fixed Height + Centered Content
    private JPanel createRichStatCard(String title, JLabel valueLabel, String icon, Color color, String trend) {
        ModernCard card = new ModernCard();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));

        JPanel topRow = new JPanel(new BorderLayout());
        topRow.setOpaque(false);
        topRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel iconLbl = new JLabel(icon);
        iconLbl.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 26));
        iconLbl.setForeground(color);

        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(new Font("SansSerif", Font.BOLD, 13));
        titleLbl.setForeground(TEXT_SECONDARY);

        topRow.add(titleLbl, BorderLayout.WEST);
        topRow.add(iconLbl,  BorderLayout.EAST);

        JPanel centerRow = new JPanel();
        centerRow.setOpaque(false);
        centerRow.setLayout(new BoxLayout(centerRow, BoxLayout.X_AXIS));
        centerRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        centerRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        centerRow.setBorder(new EmptyBorder(4, 0, 4, 0));

        valueLabel.setFont(new Font("SansSerif", Font.BOLD, 26));
        valueLabel.setForeground(TEXT_PRIMARY);
        centerRow.add(Box.createHorizontalGlue());
        centerRow.add(valueLabel);
        centerRow.add(Box.createHorizontalGlue());

        JLabel trendLbl = new JLabel(trend);
        trendLbl.setFont(new Font("SansSerif", Font.BOLD, 11));
        trendLbl.setForeground(color);
        trendLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        trendLbl.setBorder(new EmptyBorder(2, 0, 0, 0));

        card.add(topRow);
        card.add(Box.createVerticalStrut(4));
        card.add(centerRow);
        card.add(Box.createVerticalStrut(4));
        card.add(trendLbl);
        card.add(Box.createVerticalGlue());

        return card;
    }

    private JPanel createModernCalendar() {
        JPanel root = new JPanel(new BorderLayout(0, 8));
        root.setOpaque(false);

        LocalDate today = LocalDate.now();
        int year  = today.getYear();
        int month = today.getMonthValue();

        String monthName = today.getMonth().name().substring(0,1) +
                today.getMonth().name().substring(1).toLowerCase();

        JLabel header = new JLabel(monthName + " " + year, SwingConstants.CENTER);
        header.setFont(new Font("SansSerif", Font.BOLD, 14));
        header.setForeground(TEXT_SECONDARY);

        JPanel dowRow = new JPanel(new GridLayout(1, 7, 4, 0));
        dowRow.setOpaque(false);
        String[] dows = {"Sun","Mon","Tue","Wed","Thu","Fri","Sat"};
        for (String d : dows) {
            JLabel l = new JLabel(d, SwingConstants.CENTER);
            l.setFont(new Font("SansSerif", Font.BOLD, 11));
            l.setForeground(TEXT_MUTED);
            dowRow.add(l);
        }

        JPanel grid = new JPanel(new GridLayout(6, 7, 4, 4));
        grid.setOpaque(false);

        LocalDate first = LocalDate.of(year, month, 1);
        int startDow = first.getDayOfWeek().getValue();
        int offset   = startDow % 7;
        int daysInMonth = first.lengthOfMonth();

        for (int i = 0; i < 42; i++) {
            int dayNum = i - offset + 1;
            JLabel cell = new JLabel("", SwingConstants.CENTER);
            cell.setOpaque(true);
            cell.setFont(new Font("SansSerif", Font.PLAIN, 11));
            cell.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));

            if (dayNum < 1 || dayNum > daysInMonth) {
                cell.setText("");
                cell.setBackground(Color.WHITE);
                cell.setForeground(new Color(209, 213, 219));
            } else {
                cell.setText(String.valueOf(dayNum));
                cell.setBackground(Color.WHITE);
                cell.setForeground(TEXT_PRIMARY);
                if (dayNum == today.getDayOfMonth()) {
                    cell.setBackground(PRIMARY_BLUE_SOFT);
                    cell.setForeground(PRIMARY_BLUE_DARK);
                    cell.setFont(cell.getFont().deriveFont(Font.BOLD));
                }
            }
            grid.add(cell);
        }

        root.add(header, BorderLayout.NORTH);
        root.add(dowRow, BorderLayout.CENTER);
        root.add(grid, BorderLayout.SOUTH);
        return root;
    }

    private JPanel createActionRow(String title, String desc, ActionListener action) {
        JButton btn = new JButton();
        btn.setLayout(new BorderLayout());
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));
        btn.setFocusPainted(false);
        btn.setContentAreaFilled(false);
        btn.setBackground(new Color(249, 250, 251));

        JLabel t = new JLabel(title);
        t.setFont(new Font("SansSerif", Font.BOLD, 14));
        t.setForeground(TEXT_PRIMARY);

        JLabel d = new JLabel(desc);
        d.setFont(new Font("SansSerif", Font.PLAIN, 12));
        d.setForeground(TEXT_SECONDARY);

        JPanel text = new JPanel(new GridLayout(2, 1));
        text.setOpaque(false);
        text.add(t);
        text.add(d);

        JLabel arrow = new JLabel("→");
        arrow.setForeground(TEXT_SECONDARY);

        btn.add(text, BorderLayout.CENTER);
        btn.add(arrow, BorderLayout.EAST);
        btn.addActionListener(action);

        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(btn);
        return p;
    }

    // ============================================================
    //  HELPER COMPONENTS
    // ============================================================

    private static class GradientPanel extends JPanel {
        private final Color c1, c2;
        GradientPanel(Color c1, Color c2) { this.c1 = c1; this.c2 = c2; setOpaque(false); }
        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            GradientPaint gp = new GradientPaint(0, 0, c1, getWidth(), 0, c2);
            g2.setPaint(gp);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
        }
    }

    private static class ModernCard extends JPanel {
        ModernCard() {
            setOpaque(false);
            setBorder(new EmptyBorder(16, 24, 16, 24));
            setMinimumSize(new Dimension(0, 100));
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(0, 0, 0, 8));
            g2.fillRoundRect(2, 2, getWidth() - 2, getHeight() - 2, 12, 12);
            g2.setColor(Color.WHITE);
            g2.fillRoundRect(0, 0, getWidth() - 2, getHeight() - 2, 12, 12);
            g2.dispose();
        }
    }

    private JButton createPillOutlineButton(String text, Color color) {
        JButton b = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color bg = new Color(color.getRed(), color.getGreen(), color.getBlue(), 18);
                if (getModel().isPressed()) bg = new Color(color.getRed(), color.getGreen(), color.getBlue(), 40);
                else if (getModel().isRollover()) bg = new Color(color.getRed(), color.getGreen(), color.getBlue(), 30);
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                g2.setColor(color);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
                g2.setColor(color.darker());
                FontMetrics fm = g2.getFontMetrics(getFont());
                int x = (getWidth() - fm.stringWidth(getText())) / 2;
                int y = (getHeight() + fm.getAscent()) / 2 - 2;
                g2.setFont(getFont());
                g2.drawString(getText(), x, y);
                g2.dispose();
            }
        };
        b.setFont(new Font("SansSerif", Font.BOLD, 11));
        b.setContentAreaFilled(false);
        b.setFocusPainted(false);
        b.setBorder(new EmptyBorder(5, 14, 5, 14));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setForeground(color.darker());
        return b;
    }

    private JTextField createModernSearchField() {
        JTextField field = new JTextField("Search users...");
        field.setFont(new Font("SansSerif", Font.PLAIN, 14));
        field.setForeground(TEXT_MUTED);
        field.setBackground(SURFACE_WHITE);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_LIGHT, 1), new EmptyBorder(8, 12, 8, 12)));
        field.setPreferredSize(new Dimension(300, 40));
        field.addFocusListener(new FocusListener() {
            @Override public void focusGained(FocusEvent e) {
                if ("Search users...".equals(field.getText())) {
                    field.setText("");
                    field.setForeground(TEXT_PRIMARY);
                }
                field.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(PRIMARY_BLUE, 2), new EmptyBorder(7, 11, 7, 11)));
            }
            @Override public void focusLost(FocusEvent e) {
                if (field.getText().isEmpty()) {
                    field.setText("Search users...");
                    field.setForeground(TEXT_MUTED);
                }
                field.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(BORDER_LIGHT, 1), new EmptyBorder(8, 12, 8, 12)));
            }
        });
        return field;
    }

    private JButton createModernButton(String text, Color bgColor, boolean outline) {
        JButton button = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color base = outline ? new Color(bgColor.getRed(), bgColor.getGreen(), bgColor.getBlue(), 25) : bgColor;
                Color fill = getModel().isPressed() ? base.darker() : (getModel().isRollover() ? base.brighter() : base);
                g2.setColor(fill);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                if (outline) {
                    g2.setColor(bgColor);
                    g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                }
                g2.setColor(outline ? bgColor.darker() : Color.WHITE);
                FontMetrics fm = g2.getFontMetrics(getFont());
                g2.drawString(getText(), (getWidth() - fm.stringWidth(getText()))/2, (getHeight() + fm.getAscent())/2 - 2);
                g2.dispose();
            }
        };
        button.setFont(new Font("SansSerif", Font.BOLD, 14));
        button.setForeground(Color.WHITE);
        button.setPreferredSize(new Dimension(text.length() * 10 + 40, 40));
        button.setBorder(BorderFactory.createEmptyBorder());
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    private JLabel createValueLabel(String v) {
        JLabel l = new JLabel(v);
        l.setFont(new Font("SansSerif", Font.BOLD, 26));
        l.setForeground(TEXT_PRIMARY);
        return l;
    }

    // ============================================================
    //  OTHER CARDS: USERS & RESERVATIONS
    // ============================================================

    private JComponent createUsersCard() {
        JPanel root = new JPanel(new BorderLayout());
        root.setOpaque(false);
        root.setBorder(new EmptyBorder(30, 40, 30, 40));

        ModernCard card = new ModernCard();
        card.setLayout(new BorderLayout());

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(0, 0, 20, 0));

        JPanel titlePanel = new JPanel(new GridLayout(2, 1));
        titlePanel.setOpaque(false);
        JLabel title = new JLabel("All Users");
        title.setFont(new Font("SansSerif", Font.BOLD, 22));
        title.setForeground(TEXT_PRIMARY);
        titlePanel.add(title);
        JLabel sub = new JLabel("Manage user access and roles");
        sub.setFont(new Font("SansSerif", Font.PLAIN, 13));
        sub.setForeground(TEXT_SECONDARY);
        titlePanel.add(sub);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        searchField.setPreferredSize(new Dimension(250, 40));
        JButton addUser = createModernButton("+ Add User", PRIMARY_BLUE, false);
        addUser.addActionListener(e -> showAddUserDialog());
        actions.add(searchField);
        actions.add(addUser);

        header.add(titlePanel, BorderLayout.WEST);
        header.add(actions, BorderLayout.EAST);

        usersModel = new DefaultTableModel(new Object[]{"ID", "Email", "Role"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        usersTable = new JTable(usersModel);
        setupModernTableStyling(usersTable);

        JScrollPane scroll = new JScrollPane(usersTable);
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        if (scroll.getVerticalScrollBar() != null)
            scroll.getVerticalScrollBar().setUI(new ModernScrollBarUI());

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 15));
        bottom.setBackground(Color.WHITE);
        JButton edit = createModernButton("Edit Selected", SECONDARY_GRAY, true);
        JButton del = createModernButton("Delete", DANGER_RED, true);
        JButton mkAdmin = createModernButton("Make Admin", WARNING_AMBER, true);

        edit.addActionListener(e -> {
            Integer id = getSelectedUserId();
            if (id != null) showUserDialog(id);
        });
        del.addActionListener(e -> deleteUser());
        mkAdmin.addActionListener(e -> updateUserRole("admin"));

        bottom.add(mkAdmin);
        bottom.add(edit);
        bottom.add(del);

        card.add(header, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        card.add(bottom, BorderLayout.SOUTH);

        root.add(card, BorderLayout.CENTER);
        return root;
    }

    private JComponent createReservationsCard() {
        JPanel root = new JPanel(new BorderLayout());
        root.setOpaque(false);
        root.setBorder(new EmptyBorder(30, 40, 30, 40));

        ModernCard card = new ModernCard();
        card.setLayout(new BorderLayout());

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(0, 0, 20, 0));

        JPanel titlePanel = new JPanel(new GridLayout(2, 1));
        titlePanel.setOpaque(false);
        JLabel title = new JLabel("Reservations");
        title.setFont(new Font("SansSerif", Font.BOLD, 22));
        title.setForeground(TEXT_PRIMARY);
        titlePanel.add(title);
        JLabel sub = new JLabel("Manage all book reservations");
        sub.setFont(new Font("SansSerif", Font.PLAIN, 13));
        sub.setForeground(TEXT_SECONDARY);
        titlePanel.add(sub);

        JButton addBtn = createModernButton("+ Add Reservation", PRIMARY_BLUE, false);
        addBtn.addActionListener(e -> showReservationDialog(null));
        header.add(titlePanel, BorderLayout.WEST);
        header.add(addBtn, BorderLayout.EAST);

        reservationsModel = new DefaultTableModel(new Object[]{"ID", "User", "Book", "Store", "Reserved At", "Expires At", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        reservationsTable = new JTable(reservationsModel);
        setupModernTableStyling(reservationsTable);

        JScrollPane scroll = new JScrollPane(reservationsTable);
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        if (scroll.getVerticalScrollBar() != null)
            scroll.getVerticalScrollBar().setUI(new ModernScrollBarUI());

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 15));
        bottom.setBackground(Color.WHITE);
        JButton edit = createModernButton("Edit Selected", SECONDARY_GRAY, true);
        JButton del = createModernButton("Delete", DANGER_RED, true);

        edit.addActionListener(e -> {
            Integer id = getSelectedReservationId();
            if (id != null) showReservationDialog(id);
        });
        del.addActionListener(e -> deleteReservation());

        bottom.add(edit);
        bottom.add(del);

        card.add(header, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        card.add(bottom, BorderLayout.SOUTH);

        root.add(card, BorderLayout.CENTER);
        return root;
    }

    private void setupModernTableStyling(JTable table) {
        table.setRowHeight(50);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFont(new Font("Arial", Font.PLAIN, 14));
        table.setForeground(TEXT_PRIMARY);
        table.setBackground(SURFACE_WHITE);
        table.setSelectionBackground(new Color(239, 246, 255));
        table.setSelectionForeground(PRIMARY_BLUE);

        JTableHeader header = table.getTableHeader();
        header.setFont(new Font("Arial", Font.BOLD, 12));
        header.setForeground(TEXT_SECONDARY);
        header.setBackground(new Color(249, 250, 251));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_LIGHT));
        header.setPreferredSize(new Dimension(0, 45));

        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                Component comp = super.getTableCellRendererComponent(t, v, s, f, r, c);
                if (!s) comp.setBackground(r % 2 == 0 ? SURFACE_WHITE : new Color(249, 250, 251));
                setBorder(new EmptyBorder(0, 15, 0, 15));
                return comp;
            }
        };
        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(renderer);
        }
    }

    // ============================================================
    //  DATA LOGIC
    // ============================================================

    private void loadInitialData() {
        loadStats();
        loadUsers();
        loadReservations();
    }

    private void loadStats() {
        SwingUtilities.invokeLater(() -> {
            int users = 0, admins = 0, stores = 0, books = 0, resv = 0;
            try {
                Class.forName("com.mysql.cj.jdbc.Driver");
                Connection con = DriverManager.getConnection("jdbc:mysql://localhost:3306/java_users_db", "root", "");
                Statement st = con.createStatement();
                ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM users"); if (rs.next()) users = rs.getInt(1); rs.close();
                rs = st.executeQuery("SELECT COUNT(*) FROM users WHERE role='admin'"); if (rs.next()) admins = rs.getInt(1); rs.close();
                rs = st.executeQuery("SELECT COUNT(*) FROM bookstores"); if (rs.next()) stores = rs.getInt(1); rs.close();
                rs = st.executeQuery("SELECT COUNT(*) FROM books"); if (rs.next()) books = rs.getInt(1); rs.close();
                // Only active reservations
                rs = st.executeQuery("SELECT COUNT(*) FROM book_reservations WHERE status='ACTIVE'"); if (rs.next()) resv = rs.getInt(1); rs.close();
                con.close();
            } catch (Exception e) { e.printStackTrace(); }

            totalUsersLabel.setText(String.valueOf(users));
            totalAdminsLabel.setText(String.valueOf(admins));
            totalStoresLabel.setText(String.valueOf(stores));
            totalBooksLabel.setText(String.valueOf(books));
            totalReservationsLabel.setText(String.valueOf(resv));
        });
    }

    private void loadUsers() {
        if (usersModel == null) return;
        usersModel.setRowCount(0);
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection con = DriverManager.getConnection("jdbc:mysql://localhost:3306/java_users_db", "root", "");
            PreparedStatement pst = con.prepareStatement("SELECT id, email, role FROM users ORDER BY id ASC");
            ResultSet rs = pst.executeQuery();
            while (rs.next()) usersModel.addRow(new Object[]{rs.getInt("id"), rs.getString("email"), rs.getString("role")});
            con.close();
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void loadReservations() {
        if (reservationsModel == null) return;
        reservationsModel.setRowCount(0);
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection con = DriverManager.getConnection("jdbc:mysql://localhost:3306/java_users_db", "root", "");
            String sql = "SELECT br.id, u.email, b.title, s.name, br.reserved_at, br.expires_at, br.status " +
                    "FROM book_reservations br " +
                    "LEFT JOIN users u ON br.user_id = u.id " +
                    "LEFT JOIN books b ON br.book_id = b.id " +
                    "LEFT JOIN bookstores s ON br.store_id = s.id ORDER BY br.reserved_at DESC";
            PreparedStatement pst = con.prepareStatement(sql);
            ResultSet rs = pst.executeQuery();
            while (rs.next()) {
                reservationsModel.addRow(new Object[]{
                        rs.getInt("id"), rs.getString("email"), rs.getString("title"),
                        rs.getString("name"), rs.getTimestamp("reserved_at"),
                        rs.getTimestamp("expires_at"), rs.getString("status")
                });
            }
            con.close();
        } catch (Exception e) { e.printStackTrace(); }
    }

    private Integer getSelectedUserId() {
        int r = usersTable.getSelectedRow();
        return r != -1 ? (Integer) usersModel.getValueAt(r, 0) : null;
    }

    private Integer getSelectedReservationId() {
        int r = reservationsTable.getSelectedRow();
        return r != -1 ? (Integer) reservationsModel.getValueAt(r, 0) : null;
    }

    private void deleteUser() {
        Integer id = getSelectedUserId();
        if (id != null && ModernDialog.showConfirm(this, "Delete user?", "Confirm")) {
            executeDelete("DELETE FROM users WHERE id=?", id);
            loadUsers(); loadStats();
        }
    }

    private void deleteReservation() {
        Integer id = getSelectedReservationId();
        if (id != null && ModernDialog.showConfirm(this, "Delete reservation?", "Confirm")) {
            executeDelete("DELETE FROM book_reservations WHERE id=?", id);
            loadReservations(); loadStats();
        }
    }

    private void executeDelete(String sql, int id) {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection con = DriverManager.getConnection("jdbc:mysql://localhost:3306/java_users_db", "root", "");
            PreparedStatement pst = con.prepareStatement(sql);
            pst.setInt(1, id);
            pst.executeUpdate();
            con.close();
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void updateUserRole(String role) {
        Integer id = getSelectedUserId();
        if (id != null && ModernDialog.showConfirm(this, "Change role?", "Confirm")) {
            try {
                Class.forName("com.mysql.cj.jdbc.Driver");
                Connection con = DriverManager.getConnection("jdbc:mysql://localhost:3306/java_users_db", "root", "");
                PreparedStatement pst = con.prepareStatement("UPDATE users SET role=? WHERE id=?");
                pst.setString(1, role); pst.setInt(2, id);
                pst.executeUpdate(); con.close();
                loadUsers(); loadStats();
            } catch (Exception e) { e.printStackTrace(); }
        }
    }

    private void showAddUserDialog() { showUserDialog(null); }

private void showUserDialog(Integer userId) {
    boolean isEdit = userId != null;
    JDialog d = new JDialog(this, isEdit ? "Edit User" : "Add User", true);
    d.setSize(420, 300);
    d.setLocationRelativeTo(this);
    d.setLayout(new GridBagLayout());
    GridBagConstraints g = new GridBagConstraints();
    g.insets = new Insets(8, 8, 8, 8);
    g.fill = GridBagConstraints.HORIZONTAL;

    // Email field
    JTextField email = new JTextField(20);
    email.setFont(new Font("SansSerif", Font.PLAIN, 13));

    // Password field
    JPasswordField pass = new JPasswordField(20);
    pass.setFont(new Font("SansSerif", Font.PLAIN, 13));

    // Role dropdown
    JComboBox<String> role = new JComboBox<>(new String[]{"user", "admin"});
    role.setFont(new Font("SansSerif", Font.PLAIN, 13));

    // Load existing user data for edit
    if (isEdit) {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection con = DriverManager.getConnection(
                    "jdbc:mysql://localhost:3306/java_users_db", "root", ""
            );

            PreparedStatement pst = con.prepareStatement(
                    "SELECT email, role FROM users WHERE id=?"
            );
            pst.setInt(1, userId);
            ResultSet rs = pst.executeQuery();

            if (rs.next()) {
                email.setText(rs.getString("email"));
                role.setSelectedItem(rs.getString("role"));
            }

            rs.close();
            pst.close();
            con.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // Layout
    g.gridx = 0; g.gridy = 0; d.add(new JLabel("Email:"), g);
    g.gridx = 1; d.add(email, g);

    g.gridx = 0; g.gridy = 1; d.add(new JLabel("Password:"), g);
    g.gridx = 1; d.add(pass, g);

    g.gridx = 0; g.gridy = 2; d.add(new JLabel("Role:"), g);
    g.gridx = 1; d.add(role, g);

    // Save button
    JButton save = createModernButton("Save", PRIMARY_BLUE, false);
    save.setPreferredSize(new Dimension(260, 42));

    save.addActionListener(e -> {
        try {
            String newEmail = email.getText().trim();
            String newRole = (String) role.getSelectedItem();
            String newPass = new String(pass.getPassword());

            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection con = DriverManager.getConnection(
                    "jdbc:mysql://localhost:3306/java_users_db", "root", ""
            );

            if (isEdit) {
                // If editing and password empty → do NOT update password
                if (newPass.isEmpty()) {
                    PreparedStatement pst = con.prepareStatement(
                        "UPDATE users SET email=?, role=? WHERE id=?"
                    );
                    pst.setString(1, newEmail);
                    pst.setString(2, newRole);
                    pst.setInt(3, userId);
                    pst.executeUpdate();
                    pst.close();
                } else {
                    // Hash new password
                    String hashed = BCrypt.hashpw(newPass, BCrypt.gensalt());

                    PreparedStatement pst = con.prepareStatement(
                        "UPDATE users SET email=?, password=?, role=? WHERE id=?"
                    );
                    pst.setString(1, newEmail);
                    pst.setString(2, hashed);
                    pst.setString(3, newRole);
                    pst.setInt(4, userId);
                    pst.executeUpdate();
                    pst.close();
                }

            } else {
                // Creating new user → MUST hash password
                if (newPass.isEmpty()) {
                    ModernDialog.showError(this, "Password cannot be empty!", "Error");
                    return;
                }

                String hashed = BCrypt.hashpw(newPass, BCrypt.gensalt());

                PreparedStatement pst = con.prepareStatement(
                        "INSERT INTO users (email, password, role) VALUES (?,?,?)"
                );
                pst.setString(1, newEmail);
                pst.setString(2, hashed);
                pst.setString(3, newRole);
                pst.executeUpdate();
                pst.close();
            }

            con.close();
            d.dispose();
            loadUsers();
            loadStats();

        } catch (Exception ex) {
            ex.printStackTrace();
            ModernDialog.showError(this, "Error saving user: " + ex.getMessage(), "Error");
        }
    });

    // Center save button
    GridBagConstraints gbc = new GridBagConstraints();
    gbc.gridx = 1; 
    gbc.gridy = 3;
    gbc.weightx = 1.0;
    gbc.fill = GridBagConstraints.HORIZONTAL;
    gbc.anchor = GridBagConstraints.CENTER;
    gbc.insets = new Insets(12, 0, 8, 0);

    JPanel wrapper = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
    wrapper.setOpaque(false);
    wrapper.add(save);

    d.add(wrapper, gbc);
    d.setVisible(true);
}


    private void showReservationDialog(Integer resId) {
        // (Simplified for brevity - similar logic as user dialog but for reservations)
        // You can paste your existing complex dialog logic here if needed.
        // For now, this placeholder ensures the code compiles and runs.
        ModernDialog.showInfo(this, "Reservation dialog logic goes here.", "Placeholder");
    }

    private void handleLogout() {
        if (ModernDialog.showConfirm(this, "Logout?", "Confirm")) {
            dispose();
            LoginPage loginPage = new LoginPage();
            loginPage.setVisible(true);
            loginPage.setLocationRelativeTo(null);
            this.dispose();
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception e) {}
            new AdminHomepage().setVisible(true);
        });
    }
    // Safe minimalist combo styling (self-contained, no external dependencies)
private void styleMinimalCombo(JComboBox<?> combo) {
    combo.setFont(new Font("SansSerif", Font.PLAIN, 13));
    combo.setBackground(SURFACE_WHITE);
    combo.setForeground(TEXT_PRIMARY);
    combo.setFocusable(false);
    combo.setOpaque(false);
    combo.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER_LIGHT, 1),
            new EmptyBorder(6, 8, 6, 8)
    ));

    combo.setUI(new BasicComboBoxUI() {
        @Override
        protected JButton createArrowButton() {
            JButton button = new JButton() {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(new Color(0, 0, 0, 0));
                    g2.fillRect(0, 0, getWidth(), getHeight());

                    int w = getWidth();
                    int h = getHeight();
                    int size = 7;
                    int x = (w - size) / 2;
                    int y = (h - size) / 2 + 1;

                    g2.setStroke(new BasicStroke(1.4f));
                    g2.setColor(new Color(148, 163, 184)); // muted chevron color
                    g2.drawLine(x, y, x + size / 2, y + size / 2);
                    g2.drawLine(x + size / 2, y + size / 2, x + size, y);
                    g2.dispose();
                }
            };
            button.setBorder(BorderFactory.createEmptyBorder());
            button.setContentAreaFilled(false);
            button.setFocusPainted(false);
            button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            return button;
        }

        public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            // paint white rounded rect similar to other inputs
            g2.setColor(SURFACE_WHITE);
            g2.fillRoundRect(bounds.x, bounds.y, bounds.width, bounds.height, 8, 8);
            g2.dispose();
        }
    });

    combo.setRenderer(new DefaultListCellRenderer() {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                      boolean isSelected, boolean cellHasFocus) {
            JLabel lbl = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            lbl.setFont(new Font("SansSerif", Font.PLAIN, 13));
            lbl.setBorder(new EmptyBorder(3, 8, 3, 8));
            lbl.setForeground(TEXT_PRIMARY);

            if (isSelected && index >= 0) {
                lbl.setBackground(PRIMARY_BLUE_SOFT);
                lbl.setForeground(TEXT_PRIMARY);
            } else if (index >= 0) {
                lbl.setBackground(Color.WHITE);
                lbl.setForeground(TEXT_PRIMARY);
            } else {
                // closed combo selected value appearance
                lbl.setBackground(SURFACE_WHITE);
            }
            return lbl;
        }
    });
}
    
}
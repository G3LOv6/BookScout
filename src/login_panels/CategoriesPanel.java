package login_panels;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

// Assumes FavoriteBook, FavoriteBooksManager, and ModernDialog are in this package

/**
 * Categories/Genres page with Bookstore-style layout
 * + Reservation button like BookstoresPanel
 * + FIXED: Search functionality within genres now works
 */
public class CategoriesPanel extends JPanel {

    // Color palette - matching bookstore panel
    private final Color PRIMARY_BLUE = new Color(65, 105, 225);
    private final Color LIGHT_GRAY = new Color(248, 249, 250);
    private final Color CARD_WHITE = Color.WHITE;
    private final Color TEXT_DARK = new Color(52, 58, 64);
    private final Color TEXT_LIGHT = new Color(108, 117, 125);
    private final Color ACCENT_BLUE = new Color(30, 144, 255);
    private final Color ACCENT_GREEN = new Color(40, 167, 69);

    // Components
    private JTextField searchField;
    private JPanel genreGridPanel;
    private CardLayout mainCardLayout;
    private JPanel mainContentPanel;
    private String selectedGenre = null;
    private JLabel genreCountLabel;

    // Data
    private List<Genre> allGenres;
    private List<Genre> filteredGenres;

    // For reservations (to get user_id like in BookstoresPanel)
    private final ProfilePanel profilePanel;

    public CategoriesPanel(ProfilePanel profilePanel) {
        this.profilePanel = profilePanel;
        initializeData();
        initializeUI();
    }

    // ============================================================
    //  DATA from MySQL
    // ============================================================

    private void initializeData() {
        allGenres = new ArrayList<>();
        filteredGenres = new ArrayList<>();

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection con = DriverManager.getConnection(
                    "jdbc:mysql://localhost:3306/java_users_db", "root", "");

            String sql = "SELECT genre, COUNT(*) AS book_count " +
                    "FROM books " +
                    "GROUP BY genre " +
                    "ORDER BY genre ASC";

            PreparedStatement pst = con.prepareStatement(sql);
            ResultSet rs = pst.executeQuery();

            while (rs.next()) {
                String name = rs.getString("genre");
                int count = rs.getInt("book_count");

                Genre g = createGenreFromName(name, count);
                allGenres.add(g);
            }

            rs.close();
            pst.close();
            con.close();
        } catch (Exception e) {
            e.printStackTrace();
            ModernDialog.showError(this,
                    "Error loading genres from database. Categories will be empty.\n" + e.getMessage(),
                    "Database Error");
        }

        filteredGenres = new ArrayList<>(allGenres);
    }

    private Genre createGenreFromName(String name, int bookCount) {
        String n = name != null ? name.toLowerCase() : "";

        String icon = "📘";
        String color = "#4ECDC4"; // default

        if (n.contains("fantasy")) {
            icon = "🔮";
            color = "#A8E6CF";
        } else if (n.contains("mystery") || n.contains("thriller")) {
            icon = "🔍";
            color = "#9932CC";
        } else if (n.contains("sci-fi") || n.contains("science fiction") || n.equals("sci fi") || n.contains("sci")) {
            icon = "🚀";
            color = "#FFD93D";
        } else if (n.contains("historical") || n.contains("history")) {
            icon = "🏛️";
            color = "#B4A7D6";
        } else if (n.contains("horror")) {
            icon = "👻";
            color = "#FF4500";
        } else if (n.contains("action") || n.contains("adventure")) {
            icon = "🗺️";
            color = "#20B2AA";
        } else if (n.contains("educational") || n.contains("textbook") || n.contains("school")) {
            icon = "📚";
            color = "#82CCDD";
        } else if (n.contains("manga") || n.contains("comic")) {
            icon = "📓";
            color = "#FFB6C1";
        } else if (n.contains("romance") || n.contains("romannce")) {
            icon = "💕";
            color = "#FF6B9D";
        } else if (n.contains("non-fiction") || n.contains("nonfiction")) {
            icon = "📙";
            color = "#F8B500";
        } else if (n.contains("biography") || n.contains("autobiography")) {
            icon = "📖";
            color = "#F7D794";
        } else if (n.contains("fiction")) {
            icon = "📘";
            color = "#4ECDC4";
        }

        return new Genre(name, icon, color, bookCount);
    }

    // ============================================================
    //  UI INITIALIZATION
    // ============================================================

    private void initializeUI() {
        setBackground(LIGHT_GRAY);
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(25, 30, 25, 30));

        // Header section (fixed at top)
        add(createHeaderSection(), BorderLayout.NORTH);

        // Main content with CardLayout
        mainCardLayout = new CardLayout();
        mainContentPanel = new JPanel(mainCardLayout);
        mainContentPanel.setOpaque(false);

        mainContentPanel.add(createGenreGridView(), "GENRES");
        mainContentPanel.add(createBookResultsView(""), "BOOKS"); // Initial empty search

        add(mainContentPanel, BorderLayout.CENTER);

        showGenreGrid();
    }

    private JPanel createHeaderSection() {
        JPanel headerPanel = new JPanel();
        headerPanel.setOpaque(false);
        headerPanel.setLayout(new BoxLayout(headerPanel, BoxLayout.Y_AXIS));
        headerPanel.setBorder(new EmptyBorder(0, 0, 25, 0));

        JPanel titlePanel = new JPanel(new BorderLayout());
        titlePanel.setOpaque(false);

        JPanel leftSection = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        leftSection.setOpaque(false);

        JButton backButton = createBackButton();

        JLabel titleLabel = new JLabel(selectedGenre == null ? "Browse Categories" : selectedGenre + " Books");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 32));
        titleLabel.setForeground(TEXT_DARK);

        if (selectedGenre != null) {
            leftSection.add(backButton);
            leftSection.add(Box.createHorizontalStrut(15));
        }
        leftSection.add(titleLabel);

        titlePanel.add(leftSection, BorderLayout.WEST);

        JPanel searchPanel = createSearchSection();

        headerPanel.add(titlePanel);
        headerPanel.add(Box.createVerticalStrut(20));
        headerPanel.add(searchPanel);

        return headerPanel;
    }

    private JButton createBackButton() {
        JButton backBtn = new JButton() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                if (getModel().isPressed()) {
                    g2d.setColor(PRIMARY_BLUE.darker());
                } else if (getModel().isRollover()) {
                    g2d.setColor(PRIMARY_BLUE.brighter());
                } else {
                    g2d.setColor(PRIMARY_BLUE);
                }
                g2d.fillOval(0, 0, getWidth(), getHeight());

                g2d.setColor(Color.WHITE);
                g2d.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2d.drawLine(20, 15, 12, 23);
                g2d.drawLine(12, 23, 20, 31);
                g2d.drawLine(12, 23, 32, 23);

                g2d.dispose();
            }
        };
        backBtn.setPreferredSize(new Dimension(46, 46));
        backBtn.setContentAreaFilled(false);
        backBtn.setBorder(null);
        backBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        backBtn.addActionListener(e -> showGenreGrid());
        return backBtn;
    }

    private JPanel createSearchSection() {
        JPanel searchWrapper = new JPanel(new BorderLayout());
        searchWrapper.setOpaque(false);

        JPanel searchBarPanel = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2d.setColor(CARD_WHITE);
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 25, 25);
                g2d.setColor(new Color(220, 225, 230));
                g2d.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 25, 25);
                g2d.dispose();
            }
        };
        searchBarPanel.setOpaque(false);
        searchBarPanel.setPreferredSize(new Dimension(400, 45));
        searchBarPanel.setMaximumSize(new Dimension(400, 45));
        searchBarPanel.setBorder(new EmptyBorder(5, 20, 5, 15));

        searchField = new JTextField(selectedGenre == null ? "Search genres..." : "Search books in " + selectedGenre + "...");
        searchField.setFont(new Font("Arial", Font.PLAIN, 14));
        searchField.setForeground(TEXT_LIGHT);
        searchField.setBorder(null);
        searchField.setOpaque(false);

        // Add proper focus handling
        searchField.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusGained(java.awt.event.FocusEvent e) {
                String placeholder1 = "Search genres...";
                String placeholder2 = selectedGenre != null ? "Search books in " + selectedGenre + "..." : "";
                if (searchField.getText().equalsIgnoreCase(placeholder1) || searchField.getText().equalsIgnoreCase(placeholder2)) {
                    searchField.setText("");
                    searchField.setForeground(TEXT_DARK);
                }
            }

            @Override
            public void focusLost(java.awt.event.FocusEvent e) {
                if (searchField.getText().isEmpty()) {
                    String placeholder = selectedGenre == null ? "Search genres..." : "Search books in " + selectedGenre + "...";
                    searchField.setText(placeholder);
                    searchField.setForeground(TEXT_LIGHT);
                }
            }
        });

        // Add key listener for real-time search
        searchField.addKeyListener(new java.awt.event.KeyAdapter() {
            @Override
            public void keyReleased(java.awt.event.KeyEvent e) {
                performSearch();
            }
        });
        searchField.addActionListener(e -> performSearch());

        JButton searchButton = new JButton() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2d.setColor(PRIMARY_BLUE);
                g2d.fillOval(2, 2, getWidth() - 4, getHeight() - 4);
                g2d.setColor(Color.WHITE);
                g2d.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2d.drawOval(9, 9, 10, 10);
                g2d.drawLine(17, 17, 23, 23);
                g2d.dispose();
            }
        };
        searchButton.setPreferredSize(new Dimension(35, 35));
        searchButton.setContentAreaFilled(false);
        searchButton.setBorder(null);
        searchButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        searchButton.addActionListener(e -> performSearch());

        searchBarPanel.add(searchField, BorderLayout.CENTER);
        searchBarPanel.add(searchButton, BorderLayout.EAST);

        JPanel searchContainer = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        searchContainer.setOpaque(false);
        searchContainer.add(searchBarPanel);
        searchWrapper.add(searchContainer, BorderLayout.WEST);
        return searchWrapper;
    }

    // ============================================================
    //  GENRE GRID VIEW
    // ============================================================

    private ModernScrollPane createGenreGridView() {
        // 1. Header Label
        genreCountLabel = new JLabel();
        genreCountLabel.setFont(new Font("Arial", Font.PLAIN, 16));
        genreCountLabel.setForeground(TEXT_LIGHT);
        genreCountLabel.setBorder(new EmptyBorder(0, 5, 20, 0));
        updateGenreCount();

        // 2. Grid setup
        genreGridPanel = new JPanel(new GridBagLayout());
        genreGridPanel.setOpaque(true);
        genreGridPanel.setBackground(LIGHT_GRAY);
        genreGridPanel.setBorder(new EmptyBorder(0, 5, 20, 5));

        populateGenreGrid();

        // 3. Main Scrollable Content
        JPanel scrollableContent = new JPanel(new BorderLayout());
        scrollableContent.setOpaque(true);
        scrollableContent.setBackground(LIGHT_GRAY);
        scrollableContent.add(genreCountLabel, BorderLayout.NORTH);
        scrollableContent.add(genreGridPanel, BorderLayout.CENTER);

        // 4. ScrollPane Setup
        ModernScrollPane scrollPane = new ModernScrollPane(scrollableContent);
        scrollPane.getVerticalScrollBar().setUnitIncrement(20);
        scrollPane.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
        scrollPane.getViewport().setOpaque(true);
        scrollPane.getViewport().setBackground(LIGHT_GRAY);

        return scrollPane;
    }

    private void populateGenreGrid() {
        genreGridPanel.removeAll();
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(12, 12, 12, 12);
        gbc.anchor = GridBagConstraints.NORTHWEST;

        int col = 0;
        int row = 0;
        int cols = 3; // 3 columns

        for (Genre genre : filteredGenres) {
            gbc.gridx = col;
            gbc.gridy = row;
            gbc.weightx = 1.0;
            gbc.weighty = 0.0;
            gbc.fill = GridBagConstraints.NONE;

            genreGridPanel.add(createGenreCard(genre), gbc);

            col++;
            if (col >= cols) {
                col = 0;
                row++;
            }
        }

        // Add vertical glue to push content up
        gbc.gridx = 0;
        gbc.gridy = row + 1;
        gbc.gridwidth = cols;
        gbc.weightx = 1.0;
        gbc.weighty = 1.0;
        gbc.fill = GridBagConstraints.BOTH;
        genreGridPanel.add(Box.createVerticalGlue(), gbc);

        genreGridPanel.revalidate();
        genreGridPanel.repaint();
    }

    private JPanel createGenreCard(Genre genre) {
        JPanel card = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2d.setColor(getBackground());
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 15, 15);
                g2d.dispose();
            }
        };

        card.setBackground(CARD_WHITE);
        card.setLayout(new BorderLayout(15, 15));
        card.setBorder(new EmptyBorder(25, 25, 25, 25));
        card.setCursor(new Cursor(Cursor.HAND_CURSOR));
        card.setPreferredSize(new Dimension(280, 160));
        card.setMinimumSize(new Dimension(280, 160));
        card.setMaximumSize(new Dimension(280, 160));
        card.setOpaque(false);

        JPanel iconPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2d.setColor(Color.decode(genre.getColorCode()));
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 15, 15);
                g2d.setColor(Color.WHITE);
                g2d.setFont(getEmojiFont(Font.PLAIN, 24));
                FontMetrics fm = g2d.getFontMetrics();
                String icon = genre.getIcon();
                int x = (getWidth() - fm.stringWidth(icon)) / 2;
                int y = (getHeight() + fm.getAscent()) / 2 - 2;
                g2d.drawString(icon, x, y);
                g2d.dispose();
            }
        };
        iconPanel.setPreferredSize(new Dimension(60, 60));
        iconPanel.setOpaque(false);

        JPanel textPanel = new JPanel();
        textPanel.setOpaque(false);
        textPanel.setLayout(new BoxLayout(textPanel, BoxLayout.Y_AXIS));

        JLabel nameLabel = new JLabel(genre.getName());
        nameLabel.setFont(new Font("Arial", Font.BOLD, 18));
        nameLabel.setForeground(TEXT_DARK);
        nameLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel countLabel = new JLabel(genre.getBookCount() + " books");
        countLabel.setFont(new Font("Arial", Font.PLAIN, 14));
        countLabel.setForeground(TEXT_LIGHT);
        countLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        textPanel.add(nameLabel);
        textPanel.add(Box.createVerticalStrut(8));
        textPanel.add(countLabel);

        card.add(iconPanel, BorderLayout.WEST);
        card.add(textPanel, BorderLayout.CENTER);

        card.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                showBooksInGenre(genre.getName());
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                card.setBackground(new Color(248, 250, 255));
            }

            @Override
            public void mouseExited(MouseEvent e) {
                card.setBackground(CARD_WHITE);
            }
        });
        return card;
    }

    // ============================================================
    //  BOOK RESULTS VIEW - BOOKSTORE STYLE
    // ============================================================

    // Default method (no search)
    private ModernScrollPane createBookResultsView() {
        return createBookResultsView("");
    }

    // Overloaded method (with search)
    private ModernScrollPane createBookResultsView(String searchQuery) {
        JPanel mainPanel = new JPanel();
        mainPanel.setOpaque(true);
        mainPanel.setBackground(LIGHT_GRAY);
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));

        if (selectedGenre != null) {
            JPanel genreInfoPanel = createGenreInfoSummary();
            mainPanel.add(genreInfoPanel);
            mainPanel.add(Box.createVerticalStrut(30));
        }

        List<BookCardData> books = loadBooksForGenre(selectedGenre, searchQuery);

        if (books != null && !books.isEmpty()) {
            JPanel gridWrapper = new JPanel(new BorderLayout());
            gridWrapper.setOpaque(true);
            gridWrapper.setBackground(LIGHT_GRAY);

            int cols = 3;
            int rows = (books.size() + cols - 1) / cols;

            JPanel booksGrid = new JPanel(new GridLayout(rows, cols, 25, 25));
            booksGrid.setOpaque(true);
            booksGrid.setBackground(LIGHT_GRAY);
            booksGrid.setBorder(new EmptyBorder(0, 5, 20, 5));

            for (BookCardData book : books) {
                booksGrid.add(createBookCard(book));
            }

            int emptySlots = (rows * cols) - books.size();
            for (int i = 0; i < emptySlots; i++) {
                JPanel emptyPanel = new JPanel();
                emptyPanel.setOpaque(false);
                emptyPanel.setPreferredSize(new Dimension(200, 320));
                booksGrid.add(emptyPanel);
            }

            gridWrapper.add(booksGrid, BorderLayout.CENTER);
            int totalWidth = (cols * 200) + ((cols + 1) * 25) + 50;
            gridWrapper.setMaximumSize(new Dimension(totalWidth, Integer.MAX_VALUE));

            mainPanel.add(gridWrapper);
        } else {
            // Check if we are searching to show appropriate empty state
            boolean isSearching = searchQuery != null && !searchQuery.trim().isEmpty();

            if (isSearching) {
                JPanel noResultsPanel = new JPanel();
                noResultsPanel.setOpaque(false);
                noResultsPanel.setLayout(new BoxLayout(noResultsPanel, BoxLayout.Y_AXIS));
                noResultsPanel.setBorder(new EmptyBorder(50, 20, 50, 20));

                JLabel icon = new JLabel("🔍");
                icon.setFont(getEmojiFont(Font.PLAIN, 48));
                icon.setAlignmentX(Component.CENTER_ALIGNMENT);

                JLabel text = new JLabel("No matches found for \"" + searchQuery + "\"");
                text.setFont(new Font("Arial", Font.PLAIN, 18));
                text.setForeground(TEXT_LIGHT);
                text.setAlignmentX(Component.CENTER_ALIGNMENT);

                noResultsPanel.add(icon);
                noResultsPanel.add(Box.createVerticalStrut(10));
                noResultsPanel.add(text);
                mainPanel.add(noResultsPanel);
            } else {
                JPanel noBooksPanel = createNoBooksPanel();
                mainPanel.add(noBooksPanel);
            }
        }

        ModernScrollPane scrollPane = new ModernScrollPane(mainPanel);
        scrollPane.getVerticalScrollBar().setUnitIncrement(20);
        scrollPane.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
        scrollPane.getViewport().setOpaque(true);
        scrollPane.getViewport().setBackground(LIGHT_GRAY);

        return scrollPane;
    }

    private JPanel createGenreInfoSummary() {
        JPanel summaryPanel = new JPanel();
        summaryPanel.setBackground(CARD_WHITE);
        summaryPanel.setLayout(new BorderLayout(20, 15));
        summaryPanel.setBorder(new EmptyBorder(20, 25, 20, 25));

        JPanel infoPanel = new JPanel();
        infoPanel.setOpaque(false);
        infoPanel.setLayout(new BoxLayout(infoPanel, BoxLayout.Y_AXIS));

        Genre currentGenre = null;
        for (Genre g : allGenres) {
            if (g.getName().equals(selectedGenre)) {
                currentGenre = g;
                break;
            }
        }

        if (currentGenre != null) {
            JLabel descLabel = new JLabel("Explore books in the " + currentGenre.getName() + " category");
            descLabel.setFont(new Font("Arial", Font.PLAIN, 16));
            descLabel.setForeground(TEXT_DARK);
            descLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

            JLabel countLabel = new JLabel("📚 " + currentGenre.getBookCount() + " books available in this genre");
            countLabel.setFont(new Font(Font.DIALOG, Font.PLAIN, 14));
            countLabel.setForeground(TEXT_LIGHT);
            countLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

            JLabel tipLabel = new JLabel("💡 Browse through our curated collection of " + currentGenre.getName().toLowerCase() + " books");
            tipLabel.setFont(new Font(Font.DIALOG, Font.PLAIN, 14));
            tipLabel.setForeground(TEXT_LIGHT);
            tipLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

            infoPanel.add(descLabel);
            infoPanel.add(Box.createVerticalStrut(8));
            infoPanel.add(countLabel);
            infoPanel.add(Box.createVerticalStrut(5));
            infoPanel.add(tipLabel);
        }

        summaryPanel.add(infoPanel, BorderLayout.CENTER);
        return summaryPanel;
    }

    private List<BookCardData> loadBooksForGenre(String genreName, String searchQuery) {
        if (genreName == null) return new ArrayList<>();
        List<BookCardData> books = new ArrayList<>();

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection con = DriverManager.getConnection(
                    "jdbc:mysql://localhost:3306/java_users_db", "root", "");

            StringBuilder sqlBuilder = new StringBuilder(
                    "SELECT b.id, b.title, b.author, b.price, b.color_hex, b.image_path, " +
                    "       b.genre, b.stock, b.condition, b.store_id, " +
                    "       s.name AS store_name, s.location AS store_location " +
                    "FROM books b " +
                    "LEFT JOIN bookstores s ON b.store_id = s.id " +
                    "WHERE b.genre = ? ");

            // Apply search filter if it exists
            boolean hasSearch = searchQuery != null && !searchQuery.trim().isEmpty();
            if (hasSearch) {
                sqlBuilder.append("AND (LOWER(b.title) LIKE ? OR LOWER(b.author) LIKE ?) ");
            }

            sqlBuilder.append("ORDER BY b.title ASC");

            PreparedStatement pst = con.prepareStatement(sqlBuilder.toString());
            pst.setString(1, genreName);

            if (hasSearch) {
                String searchPattern = "%" + searchQuery.toLowerCase().trim() + "%";
                pst.setString(2, searchPattern);
                pst.setString(3, searchPattern);
            }

            ResultSet rs = pst.executeQuery();

            while (rs.next()) {
                int id = rs.getInt("id");
                String title = rs.getString("title");
                String author = rs.getString("author");
                String priceDisplay = "₱" + rs.getBigDecimal("price").stripTrailingZeros().toPlainString();
                String colorHex = rs.getString("color_hex");
                String imagePath = rs.getString("image_path");
                String genre = rs.getString("genre");
                int stock = rs.getInt("stock");
                String condition = rs.getString("condition");
                int storeId = rs.getInt("store_id");
                String storeName = rs.getString("store_name");
                String storeLocation = rs.getString("store_location");

                if (colorHex == null || colorHex.isEmpty()) {
                    colorHex = "#4ECDC4";
                }

                books.add(new BookCardData(
                        id, title, author, priceDisplay, colorHex, imagePath,
                        genre, stock, condition, storeId, storeName, storeLocation
                ));
            }

            rs.close();
            pst.close();
            con.close();
        } catch (Exception e) {
            e.printStackTrace();
            ModernDialog.showError(this,
                    "Error loading books for genre: " + genreName + "\n" + e.getMessage(),
                    "Database Error");
        }

        return books;
    }

    private JPanel createBookCard(BookCardData book) {
        String source = selectedGenre != null ? selectedGenre : book.genre;

        FavoriteBook favBook = new FavoriteBook(
                book.id,
                (book.storeId == 0 ? null : book.storeId),
                book.title,
                book.author,
                source
        );
        FavoriteBooksManager favMgr = FavoriteBooksManager.getInstance();
        final boolean[] isFavorite = {favMgr.isFavorite(favBook)};

        JPanel card = new JPanel();
        card.putClientProperty("bookId", book.id);
        card.setOpaque(false);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setCursor(new Cursor(Cursor.HAND_CURSOR));
        card.setBorder(new EmptyBorder(10, 10, 10, 10));

        int cardWidth = 200;
        card.setPreferredSize(new Dimension(cardWidth, 320));
        card.setMinimumSize(new Dimension(cardWidth, 320));
        card.setMaximumSize(new Dimension(cardWidth, 320));

        // Top row: heart
        JPanel heartRow = new JPanel(new BorderLayout());
        heartRow.setOpaque(false);
        heartRow.setAlignmentX(Component.CENTER_ALIGNMENT);
        heartRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));

        JPanel heartAlignRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        heartAlignRight.setOpaque(false);

        JLabel heartLabel = new JLabel("❤");
        heartLabel.setFont(new Font(Font.DIALOG, Font.BOLD, 16));
        heartLabel.setCursor(new Cursor(Cursor.HAND_CURSOR));
        updateHeartLabel(heartLabel, isFavorite[0]);

        heartLabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                e.consume();
                if (isFavorite[0]) {
                    favMgr.removeFavorite(favBook);
                } else {
                    favMgr.addFavorite(favBook);
                }
                isFavorite[0] = !isFavorite[0];
                updateHeartLabel(heartLabel, isFavorite[0]);
            }
        });
        heartAlignRight.add(heartLabel);
        heartRow.add(heartAlignRight, BorderLayout.EAST);

        // Cover panel
        JPanel cover = new JPanel() {
            private volatile ImageIcon cachedImage = null;
            private volatile boolean imageLoaded = false;
            private volatile boolean isLoading = false;

            {
                loadImageInBackground();
            }

            private void loadImageInBackground() {
                String imagePath = book.imagePath;
                if (imagePath != null && !imagePath.trim().isEmpty() && !isLoading) {
                    isLoading = true;
                    new Thread(() -> {
                        try {
                            java.net.URL url = getClass().getResource(imagePath);
                            if (url != null) {
                                ImageIcon loadedImage = new ImageIcon(url);
                                SwingUtilities.invokeLater(() -> {
                                    cachedImage = loadedImage;
                                    imageLoaded = true;
                                    revalidate();
                                    repaint();
                                });
                            }
                        } catch (Exception ex) {
                            System.err.println("Error loading book image: " + imagePath + " - " + ex.getMessage());
                        } finally {
                            isLoading = false;
                        }
                    }, "BookImageLoader-" + book.id).start();
                }
            }

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

                boolean drewImage = false;
                if (imageLoaded && cachedImage != null) {
                    Image img = cachedImage.getImage();
                    if (img != null) {
                        g2d.setClip(new java.awt.geom.RoundRectangle2D.Float(
                                0, 0, getWidth(), getHeight(), 15, 15));
                        g2d.drawImage(img, 0, 0, getWidth(), getHeight(), this);
                        drewImage = true;
                    }
                }

                if (!drewImage) {
                    Color baseColor;
                    try {
                        baseColor = Color.decode(book.colorHex);
                    } catch (NumberFormatException ex) {
                        baseColor = PRIMARY_BLUE;
                    }
                    GradientPaint gradient = new GradientPaint(
                            0, 0, baseColor,
                            getWidth(), getHeight(), baseColor.darker()
                    );
                    g2d.setPaint(gradient);
                    g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 15, 15);

                    g2d.setColor(new Color(255, 255, 255, 180));
                    g2d.fillRoundRect(8, 8, getWidth() - 16, 25, 8, 8);
                    g2d.setColor(baseColor.darker());
                    g2d.setFont(new Font("Arial", Font.BOLD, 10));
                    FontMetrics fm = g2d.getFontMetrics();
                    String genre = book.genre != null ? book.genre.toUpperCase() : "BOOK";
                    int x = (getWidth() - fm.stringWidth(genre)) / 2;
                    g2d.drawString(genre, x, 25);

                    if (book.stock <= 2) {
                        g2d.setColor(new Color(255, 87, 87, 200));
                        g2d.fillRoundRect(getWidth() - 35, getHeight() - 35, 30, 25, 8, 8);
                        g2d.setColor(Color.WHITE);
                        g2d.setFont(new Font("Arial", Font.BOLD, 9));
                        g2d.drawString("LOW", getWidth() - 30, getHeight() - 20);
                    }

                    if (isLoading) {
                        g2d.setColor(new Color(255, 255, 255, 150));
                        g2d.fillRect(0, getHeight() - 4, getWidth(), 4);
                    }
                }

                g2d.dispose();
            }

            @Override
            public void removeNotify() {
                super.removeNotify();
                cachedImage = null;
                imageLoaded = false;
            }
        };
        cover.setPreferredSize(new Dimension(180, 220));
        cover.setMinimumSize(new Dimension(180, 220));
        cover.setMaximumSize(new Dimension(180, 220));
        cover.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Info Panel
        JPanel infoPanel = new JPanel();
        infoPanel.setOpaque(true);
        infoPanel.setBackground(Color.WHITE);
        infoPanel.setBorder(new EmptyBorder(10, 10, 10, 10));
        infoPanel.setLayout(new BoxLayout(infoPanel, BoxLayout.Y_AXIS));
        infoPanel.setAlignmentX(Component.CENTER_ALIGNMENT);
        infoPanel.setPreferredSize(new Dimension(180, 80));
        infoPanel.setMinimumSize(new Dimension(180, 80));
        infoPanel.setMaximumSize(new Dimension(180, 80));

        String titleText = book.title != null ? book.title : "Unknown Title";
        String authorText = book.author != null ? book.author : "Unknown Author";
        String priceText = book.priceDisplay != null ? book.priceDisplay : "Price N/A";

        JLabel titleLabel = new JLabel(titleText);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 12));
        titleLabel.setForeground(TEXT_DARK);
        titleLabel.setHorizontalAlignment(SwingConstants.CENTER);
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel authorLabel = new JLabel("by " + authorText);
        authorLabel.setFont(new Font("Arial", Font.PLAIN, 10));
        authorLabel.setForeground(TEXT_LIGHT);
        authorLabel.setHorizontalAlignment(SwingConstants.CENTER);
        authorLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel priceLabel = new JLabel(priceText);
        priceLabel.setFont(new Font("Arial", Font.BOLD, 12));
        priceLabel.setForeground(PRIMARY_BLUE);
        priceLabel.setHorizontalAlignment(SwingConstants.CENTER);
        priceLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        infoPanel.add(titleLabel);
        infoPanel.add(Box.createVerticalStrut(3));
        infoPanel.add(authorLabel);
        infoPanel.add(Box.createVerticalStrut(3));
        infoPanel.add(priceLabel);

        card.add(heartRow);
        card.add(Box.createVerticalStrut(5));
        card.add(cover);
        card.add(Box.createVerticalStrut(5));
        card.add(infoPanel);

        card.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getSource() == heartLabel) return;
                showBookDetailsDialog(book);
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                card.setOpaque(true);
                card.setBackground(new Color(248, 250, 255));
                card.repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                card.setOpaque(false);
                card.setBackground(null);
                card.repaint();
            }
        });
        return card;
    }

    private JPanel createNoBooksPanel() {
        JPanel noBooksPanel = new JPanel();
        noBooksPanel.setOpaque(false);
        noBooksPanel.setLayout(new BoxLayout(noBooksPanel, BoxLayout.Y_AXIS));
        noBooksPanel.setBorder(new EmptyBorder(50, 20, 50, 20));

        JLabel noBooksIcon = new JLabel("📚");
        noBooksIcon.setFont(getEmojiFont(Font.PLAIN, 48));
        noBooksIcon.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel noBooksText = new JLabel("No books available in this genre");
        noBooksText.setFont(new Font("Arial", Font.PLAIN, 18));
        noBooksText.setForeground(TEXT_LIGHT);
        noBooksText.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel suggestionText = new JLabel("Please check back later or try a different category");
        suggestionText.setFont(new Font("Arial", Font.PLAIN, 14));
        suggestionText.setForeground(TEXT_LIGHT);
        suggestionText.setAlignmentX(Component.CENTER_ALIGNMENT);

        noBooksPanel.add(noBooksIcon);
        noBooksPanel.add(Box.createVerticalStrut(20));
        noBooksPanel.add(noBooksText);
        noBooksPanel.add(Box.createVerticalStrut(10));
        noBooksPanel.add(suggestionText);

        return noBooksPanel;
    }

    // ============================================================
    //  Navigation
    // ============================================================

    private void showGenreGrid() {
        selectedGenre = null;
        if (searchField != null) {
            searchField.setText("Search genres...");
            searchField.setForeground(TEXT_LIGHT);
        }
        refreshHeader();
        mainCardLayout.show(mainContentPanel, "GENRES");
    }

    private void showBooksInGenre(String genreName) {
        selectedGenre = genreName;
        if (searchField != null) {
            searchField.setText("Search books in " + genreName + "...");
            searchField.setForeground(TEXT_LIGHT);
        }
        refreshHeader();
        // Recreate the book results view with the new genre (empty search initially)
        mainContentPanel.remove(1); // Remove old book view (index 1)
        mainContentPanel.add(createBookResultsView(""), "BOOKS");

        mainCardLayout.show(mainContentPanel, "BOOKS");
    }

    // ============================================================
    //  BOOK DETAILS DIALOG + RESERVATION TOGGLE
    // ============================================================

    private void showBookDetailsDialog(BookCardData book) {
        JDialog dialog = new JDialog(
                (Frame) SwingUtilities.getWindowAncestor(this),
                "Book Details",
                true
        );
        dialog.setSize(800, 520);
        dialog.setLocationRelativeTo(this);
        dialog.setResizable(true);

        JPanel root = new JPanel(new BorderLayout());
        root.setBorder(new EmptyBorder(20, 25, 20, 25));
        root.setBackground(new Color(248, 249, 252));

        // LEFT: cover
        JPanel leftPanel = new JPanel(new BorderLayout());
        leftPanel.setOpaque(false);
        leftPanel.setPreferredSize(new Dimension(240, 0));

        JPanel coverPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

                boolean drewImage = false;
                String imagePath = book.imagePath;
                if (imagePath != null && !imagePath.trim().isEmpty()) {
                    try {
                        java.net.URL url = getClass().getResource(imagePath);
                        if (url != null) {
                            Image img = new ImageIcon(url).getImage();
                            g2d.setClip(new java.awt.geom.RoundRectangle2D.Float(
                                    0, 0, getWidth(), getHeight(), 18, 18));
                            g2d.drawImage(img, 0, 0, getWidth(), getHeight(), this);
                            drewImage = true;
                        }
                    } catch (Exception ex) {
                        System.err.println("Error loading book image in dialog: " + imagePath + " - " + ex.getMessage());
                    }
                }

                if (!drewImage) {
                    Color baseColor;
                    try {
                        baseColor = Color.decode(book.colorHex);
                    } catch (NumberFormatException ex) {
                        baseColor = PRIMARY_BLUE;
                    }
                    g2d.setPaint(new GradientPaint(
                            0, 0, baseColor,
                            getWidth(), getHeight(), baseColor.darker()
                    ));
                    g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);

                    g2d.setColor(new Color(255, 255, 255, 60));
                    g2d.fillRoundRect(12, 12, getWidth() - 24, 28, 14, 14);

                    g2d.setColor(baseColor.darker());
                    g2d.setFont(new Font("Arial", Font.BOLD, 11));
                    FontMetrics fm = g2d.getFontMetrics();
                    String genre = book.genre != null ? book.genre.toUpperCase() : "BOOK";
                    int x = (getWidth() - fm.stringWidth(genre)) / 2;
                    int y = 12 + 18 + (fm.getAscent() - fm.getDescent()) / 2;
                    g2d.drawString(genre, x, y);
                }

                g2d.dispose();
            }
        };
        coverPanel.setOpaque(false);
        coverPanel.setPreferredSize(new Dimension(220, 320));
        coverPanel.setMaximumSize(new Dimension(220, 320));

        leftPanel.add(coverPanel, BorderLayout.NORTH);

        // RIGHT: content
        JPanel contentWrapper = new JPanel(new BorderLayout());
        contentWrapper.setBackground(Color.WHITE);
        contentWrapper.setBorder(new EmptyBorder(25, 25, 25, 25));

        JPanel contentPanel = new JPanel();
        contentPanel.setOpaque(false);
        contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));

        String titleText = book.title != null ? book.title : "Unknown Title";
        String authorText = book.author != null ? book.author : "Unknown Author";

        JPanel titleContainer = new JPanel();
        titleContainer.setOpaque(false);
        titleContainer.setLayout(new BoxLayout(titleContainer, BoxLayout.Y_AXIS));
        titleContainer.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextArea titleArea = new JTextArea(titleText);
        titleArea.setFont(new Font("Arial", Font.BOLD, 20));
        titleArea.setForeground(TEXT_DARK);
        titleArea.setOpaque(false);
        titleArea.setEditable(false);
        titleArea.setFocusable(false);
        titleArea.setWrapStyleWord(true);
        titleArea.setLineWrap(true);
        titleArea.setBorder(null);
        titleArea.setColumns(35);
        titleArea.setAlignmentX(0.0f);

        JLabel authorLabel = new JLabel("by " + authorText);
        authorLabel.setFont(new Font("Arial", Font.PLAIN, 15));
        authorLabel.setForeground(TEXT_LIGHT);
        authorLabel.setAlignmentX(0.0f);
        authorLabel.setBorder(new EmptyBorder(8, 0, 0, 0));

        titleContainer.add(titleArea);
        titleContainer.add(authorLabel);

        contentPanel.add(titleContainer);
        contentPanel.add(Box.createVerticalStrut(20));

        // Price
        JPanel priceContainer = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        priceContainer.setOpaque(false);
        priceContainer.setAlignmentX(Component.LEFT_ALIGNMENT);

        String priceText = book.priceDisplay != null ? book.priceDisplay : "Price N/A";
        JLabel priceLabel = new JLabel(priceText);
        priceLabel.setFont(new Font("Arial", Font.BOLD, 22));
        priceLabel.setForeground(PRIMARY_BLUE);

        priceContainer.add(priceLabel);
        contentPanel.add(priceContainer);
        contentPanel.add(Box.createVerticalStrut(15));

        // Tags (stock, condition, genre)
        JPanel tagsContainer = new JPanel();
        tagsContainer.setOpaque(false);
        tagsContainer.setLayout(new BoxLayout(tagsContainer, BoxLayout.Y_AXIS));
        tagsContainer.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel tagsRow1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 5));
        tagsRow1.setOpaque(false);
        tagsRow1.setAlignmentX(Component.LEFT_ALIGNMENT);

        String stockStatus = book.stock > 5 ? "In Stock (" + book.stock + ")" :
                book.stock > 0 ? "Low Stock (" + book.stock + ")" : "Out of Stock";
        Color stockColor = book.stock > 0 ? ACCENT_GREEN : new Color(220, 53, 69);
        tagsRow1.add(createTagLabel(stockStatus, stockColor));
        tagsRow1.add(Box.createHorizontalStrut(8));

        String condRaw = book.condition != null ? book.condition : "";
        condRaw = condRaw.replace("_", " ");
        String conditionText = condRaw.isEmpty()
                ? "Condition: Unknown"
                : "Condition: " + condRaw.substring(0, 1).toUpperCase() + condRaw.substring(1).toLowerCase();
        tagsRow1.add(createTagLabel(conditionText, new Color(108, 117, 125)));

        JPanel tagsRow2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 5));
        tagsRow2.setOpaque(false);
        tagsRow2.setAlignmentX(Component.LEFT_ALIGNMENT);

        String genreText = "Genre: " + (book.genre != null ? book.genre : "N/A");
        tagsRow2.add(createTagLabel(genreText, new Color(255, 193, 7)));

        tagsContainer.add(tagsRow1);
        tagsContainer.add(Box.createVerticalStrut(5));
        tagsContainer.add(tagsRow2);

        contentPanel.add(tagsContainer);
        contentPanel.add(Box.createVerticalStrut(20));

        // Store info (based on joined bookstore)
        JPanel storeContainer = new JPanel();
        storeContainer.setOpaque(false);
        storeContainer.setLayout(new BoxLayout(storeContainer, BoxLayout.Y_AXIS));
        storeContainer.setAlignmentX(Component.LEFT_ALIGNMENT);

        String storeName = book.storeName != null ? book.storeName : "Unknown store";
        String storeLocation = book.storeLocation != null ? book.storeLocation : "N/A";

        JLabel storeLabel = new JLabel("🏪 " + storeName);
        storeLabel.setFont(new Font(Font.DIALOG, Font.BOLD, 14));
        storeLabel.setForeground(TEXT_DARK);

        JLabel locationLabel = new JLabel("📍 " + storeLocation);
        locationLabel.setFont(new Font(Font.DIALOG, Font.PLAIN, 13));
        locationLabel.setForeground(TEXT_LIGHT);

        JLabel addressLabel = new JLabel("🗺️ " + storeLocation);
        addressLabel.setFont(new Font(Font.DIALOG, Font.PLAIN, 12));
        addressLabel.setForeground(TEXT_LIGHT);

        storeContainer.add(storeLabel);
        storeContainer.add(Box.createVerticalStrut(6));
        storeContainer.add(locationLabel);
        storeContainer.add(Box.createVerticalStrut(6));
        storeContainer.add(addressLabel);

        contentPanel.add(storeContainer);
        contentPanel.add(Box.createVerticalGlue());
        contentWrapper.add(contentPanel, BorderLayout.NORTH);

        root.add(leftPanel, BorderLayout.WEST);
        root.add(contentWrapper, BorderLayout.CENTER);

        // BOTTOM BAR: Reservation toggle + Close
        JPanel bottomBar = new JPanel(new BorderLayout());
        bottomBar.setBorder(new EmptyBorder(10, 25, 15, 25));
        bottomBar.setBackground(Color.WHITE);

        JLabel tipLabel = new JLabel("Reserve now and pick up in-store within 2 weeks.");
        tipLabel.setFont(new Font("Arial", Font.ITALIC, 11));
        tipLabel.setForeground(TEXT_LIGHT);
        tipLabel.setHorizontalAlignment(SwingConstants.CENTER);

        JPanel actionsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actionsPanel.setOpaque(false);

        final boolean[] hasReservation = {hasActiveReservationForBook(book)};
        JButton toggleReservationBtn = new JButton() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                Color bg;
                if (!hasReservation[0]) {
                    bg = ACCENT_GREEN;
                    if (getModel().isPressed()) bg = ACCENT_GREEN.darker();
                    else if (getModel().isRollover()) bg = ACCENT_GREEN.brighter();
                } else {
                    bg = new Color(220, 53, 69);
                    if (getModel().isPressed()) bg = bg.darker();
                    else if (getModel().isRollover()) bg = bg.brighter();
                }

                g2d.setColor(bg);
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);

                g2d.setColor(Color.WHITE);
                g2d.setFont(getFont());
                FontMetrics fm = g2d.getFontMetrics();
                String text = getText();
                int x = (getWidth() - fm.stringWidth(text)) / 2;
                int y = (getHeight() + fm.getAscent()) / 2 - 2;
                g2d.drawString(text, x, y);

                g2d.dispose();
            }
        };
        toggleReservationBtn.setFont(new Font("Arial", Font.BOLD, 13));
        toggleReservationBtn.setContentAreaFilled(false);
        toggleReservationBtn.setBorder(null);
        toggleReservationBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        toggleReservationBtn.setPreferredSize(new Dimension(150, 35));
        toggleReservationBtn.setText(hasReservation[0] ? "Cancel Reservation" : "Reserve Book");
        toggleReservationBtn.addActionListener(e -> {
            if (!hasReservation[0]) {
                ModernDialog.showInfo(dialog,
                        "This feature is only for demonstration.",
                        "Reservation Demo");
                createReservationForBook(book);
                hasReservation[0] = true;
                toggleReservationBtn.setText("Cancel Reservation");
            } else {
                boolean confirmed = ModernDialog.showConfirm(
                        dialog,
                        "Do you want to cancel your reservation for this book?",
                        "Cancel Reservation"
                );
                if (confirmed) {
                    cancelLastReservationForBook(book);
                    hasReservation[0] = false;
                    toggleReservationBtn.setText("Reserve Book");
                }
            }
            toggleReservationBtn.repaint();
        });

        JButton closeBtn = new JButton("Close") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color bg = PRIMARY_BLUE;
                if (getModel().isPressed()) bg = PRIMARY_BLUE.darker();
                else if (getModel().isRollover()) bg = PRIMARY_BLUE.brighter();
                g2d.setColor(bg);
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                g2d.setColor(Color.WHITE);
                g2d.setFont(getFont());
                FontMetrics fm = g2d.getFontMetrics();
                int x = (getWidth() - fm.stringWidth(getText())) / 2;
                int y = (getHeight() + fm.getAscent()) / 2 - 2;
                g2d.drawString(getText(), x, y);
                g2d.dispose();
            }
        };
        closeBtn.setFont(new Font("Arial", Font.BOLD, 13));
        closeBtn.setContentAreaFilled(false);
        closeBtn.setBorder(null);
        closeBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        closeBtn.setPreferredSize(new Dimension(90, 35));
        closeBtn.addActionListener(e -> dialog.dispose());

        actionsPanel.add(toggleReservationBtn);
        actionsPanel.add(closeBtn);

        bottomBar.add(tipLabel, BorderLayout.CENTER);
        bottomBar.add(actionsPanel, BorderLayout.EAST);

        root.add(bottomBar, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        dialog.setVisible(true);
    }

    // ============================================================
    //  RESERVATION LOGIC (adapted from BookstoresPanel)
    // ============================================================

    private boolean hasActiveReservationForBook(BookCardData book) {
        Integer storeId = (book.storeId > 0) ? book.storeId : null;

        Connection con = null;
        PreparedStatement pst = null;
        ResultSet rs = null;
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            con = DriverManager.getConnection(
                    "jdbc:mysql://localhost:3306/java_users_db", "root", "");
            StringBuilder sb = new StringBuilder(
                    "SELECT 1 FROM book_reservations " +
                    "WHERE book_id = ? AND status = 'ACTIVE' "
            );
            if (storeId != null) {
                sb.append("AND store_id = ? ");
            }
            sb.append("LIMIT 1");

            pst = con.prepareStatement(sb.toString());
            pst.setInt(1, book.id);
            if (storeId != null) {
                pst.setInt(2, storeId);
            }

            rs = pst.executeQuery();
            return rs.next();
        } catch (Exception ex) {
            ex.printStackTrace();
            return false;
        } finally {
            try {
                if (rs != null) rs.close();
                if (pst != null) pst.close();
                if (con != null) con.close();
            } catch (SQLException ignore) {}
        }
    }

    private void cancelLastReservationForBook(BookCardData book) {
        Integer storeId = (book.storeId > 0) ? book.storeId : null;

        Connection con = null;
        PreparedStatement selectPst = null;
        PreparedStatement updatePst = null;
        ResultSet rs = null;
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            con = DriverManager.getConnection(
                    "jdbc:mysql://localhost:3306/java_users_db", "root", "");
            StringBuilder sb = new StringBuilder(
                    "SELECT id FROM book_reservations " +
                    "WHERE book_id = ? AND status = 'ACTIVE' "
            );
            if (storeId != null) {
                sb.append("AND store_id = ? ");
            }
            sb.append("ORDER BY reserved_at DESC LIMIT 1");
            selectPst = con.prepareStatement(sb.toString());
            selectPst.setInt(1, book.id);
            if (storeId != null) {
                selectPst.setInt(2, storeId);
            }

            rs = selectPst.executeQuery();
            if (!rs.next()) {
                ModernDialog.showInfo(this,
                        "There is no active reservation to cancel for this book.",
                        "No Reservation Found");
                return;
            }

            int reservationId = rs.getInt("id");
            String updateSql = "UPDATE book_reservations SET status = 'CANCELLED' WHERE id = ?";
            updatePst = con.prepareStatement(updateSql);
            updatePst.setInt(1, reservationId);
            updatePst.executeUpdate();

            ModernDialog.showSuccess(this,
                    "Your last reservation for this book has been cancelled.",
                    "Reservation Cancelled");
        } catch (Exception ex) {
            ex.printStackTrace();
            ModernDialog.showError(this,
                    "We couldn't cancel the reservation right now.\nPlease try again later.",
                    "Cancellation Error");
        } finally {
            try {
                if (rs != null) rs.close();
                if (selectPst != null) selectPst.close();
                if (updatePst != null) updatePst.close();
                if (con != null) con.close();
            } catch (SQLException ignore) {}
        }
    }

    private void createReservationForBook(BookCardData book) {
        Integer storeId = (book.storeId > 0) ? book.storeId : null;

        Integer userId = null;
        if (profilePanel != null) {
            try {
                userId = profilePanel.getUserId();
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expires = now.plusWeeks(2);

        java.util.Date nowDate = java.util.Date
                .from(now.atZone(ZoneId.systemDefault()).toInstant());
        java.util.Date expiresDate = java.util.Date
                .from(expires.atZone(ZoneId.systemDefault()).toInstant());
        Connection con = null;
        PreparedStatement pst = null;
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            con = DriverManager.getConnection(
                    "jdbc:mysql://localhost:3306/java_users_db", "root", "");
            String sql = "INSERT INTO book_reservations " +
                    "(book_id, store_id, user_id, reserved_at, expires_at, status) " +
                    "VALUES (?, ?, ?, ?, ?, ?)";
            pst = con.prepareStatement(sql);
            pst.setInt(1, book.id);

            if (storeId != null) pst.setInt(2, storeId);
            else pst.setNull(2, java.sql.Types.INTEGER);

            if (userId != null) pst.setInt(3, userId);
            else pst.setNull(3, java.sql.Types.INTEGER);

            pst.setTimestamp(4, new java.sql.Timestamp(nowDate.getTime()));
            pst.setTimestamp(5, new java.sql.Timestamp(expiresDate.getTime()));
            pst.setString(6, "ACTIVE");

            pst.executeUpdate();

            DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MMM d, yyyy");
            String message = "Your reservation is recorded in the system and will be held until "
                    + expires.format(fmt) + ".";
            ModernDialog.showSuccess(this, message, "Reservation Recorded");
        } catch (Exception ex) {
            ex.printStackTrace();
            ModernDialog.showError(this,
                    "We couldn't save the reservation right now.\nPlease try again later.",
                    "Reservation Error");
        } finally {
            try {
                if (pst != null) pst.close();
                if (con != null) con.close();
            } catch (SQLException ignore) {}
        }
    }

    // ============================================================
    //  Helpers
    // ============================================================

    private JLabel createTagLabel(String text, Color color) {
        JLabel label = new JLabel(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int arc = 14;
                g2d.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 25));
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
                g2d.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 80));
                g2d.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
                g2d.dispose();
                super.paintComponent(g);
            }
        };
        label.setFont(new Font("Arial", Font.PLAIN, 11));
        label.setForeground(color.darker());
        label.setBorder(new EmptyBorder(3, 9, 3, 9));
        return label;
    }

    private void updateHeartLabel(JLabel heartLabel, boolean isFavorite) {
        heartLabel.setText("❤");
        if (isFavorite) {
            heartLabel.setForeground(Color.RED);
            heartLabel.setToolTipText("Remove from Favorites");
        } else {
            heartLabel.setForeground(new Color(200, 200, 200));
            heartLabel.setToolTipText("Add to Favorites");
        }
    }

    private void refreshHeader() {
        removeAll();
        add(createHeaderSection(), BorderLayout.NORTH);
        add(mainContentPanel, BorderLayout.CENTER);
        revalidate();
        repaint();
    }

    private void performSearch() {
        String searchText = searchField.getText().toLowerCase().trim();

        String placeholder1 = "search genres...";
        String placeholder2 = selectedGenre != null ? ("search books in " + selectedGenre + "...").toLowerCase() : "";

        if (searchText.equals(placeholder1) || searchText.equals(placeholder2)) {
            searchText = "";
        }

        if (selectedGenre == null) {
            // === GENRE SEARCH ===
            if (searchText.isEmpty()) {
                filteredGenres = new ArrayList<>(allGenres);
            } else {
                filteredGenres = new ArrayList<>();
                for (Genre genre : allGenres) {
                    if (genre.getName().toLowerCase().contains(searchText)) {
                        filteredGenres.add(genre);
                    }
                }
            }
            populateGenreGrid();
            updateGenreCount();
        } else {
            // === BOOK SEARCH (FIXED) ===
            // Re-render the book view passing the search text
            mainContentPanel.remove(1); // Remove current "BOOKS" card
            mainContentPanel.add(createBookResultsView(searchText), "BOOKS");
            mainCardLayout.show(mainContentPanel, "BOOKS");
            mainContentPanel.revalidate();
            mainContentPanel.repaint();
            
            // Refocus to keep typing
            searchField.requestFocusInWindow();
        }
    }

    private void updateGenreCount() {
        if (genreCountLabel != null) {
            genreCountLabel.setText("Showing " + filteredGenres.size() + " of " + allGenres.size() + " genres");
        }
    }

    // Helper method to find a font that supports emojis on this system
    private Font getEmojiFont(int style, int size) {
        String[] fontNames = {
                "Segoe UI Emoji",    // Windows 10/11
                "Apple Color Emoji", // macOS
                "Noto Color Emoji",  // Linux / Android
                "Segoe UI Symbol",   // Older Windows
                "SansSerif",         // Java default fallback
                "Dialog"             // Java logical font
        };
        for (String name : fontNames) {
            Font f = new Font(name, style, size);
            // Check if this font can actually display the books emoji
            if (f.canDisplay(0x1F4DA)) {
                return f;
            }
        }
        // Final fallback
        return new Font("Dialog", style, size);
    }

    // ============================================================
    //  Data Classes
    // ============================================================

    private static class Genre {
        private final String name;
        private final String icon;
        private final String colorCode;
        private final int bookCount;

        public Genre(String name, String icon, String colorCode, int bookCount) {
            this.name = name;
            this.icon = icon;
            this.colorCode = colorCode;
            this.bookCount = bookCount;
        }

        public String getName() { return name; }
        public String getIcon() { return icon; }
        public String getColorCode() { return colorCode; }
        public int getBookCount() { return bookCount; }
    }

    private static class BookCardData {
        int id;
        String title;
        String author;
        String priceDisplay;
        String colorHex;
        String imagePath;
        String genre;
        int stock;
        String condition;
        int storeId;
        String storeName;
        String storeLocation;

        public BookCardData(int id, String title, String author, String priceDisplay,
                            String colorHex, String imagePath, String genre,
                            int stock, String condition, int storeId,
                            String storeName, String storeLocation) {
            this.id = id;
            this.title = title;
            this.author = author;
            this.priceDisplay = priceDisplay;
            this.colorHex = colorHex;
            this.imagePath = imagePath;
            this.genre = genre;
            this.stock = stock;
            this.condition = condition;
            this.storeId = storeId;
            this.storeName = storeName;
            this.storeLocation = storeLocation;
        }
    }
}
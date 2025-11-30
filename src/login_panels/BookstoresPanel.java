package login_panels;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;
import javax.swing.plaf.basic.BasicScrollBarUI;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * QC Bookstores Directory with Fixed Navigation & DB-backed data
 * Updates: Fixed Emoji Font Rendering Issues.
 */
public class BookstoresPanel extends JPanel {

    // BookScout colors
    private final Color PRIMARY_BLUE = new Color(65, 105, 225);
    private final Color LIGHT_GRAY = new Color(248, 249, 250);
    private final Color CARD_WHITE = Color.WHITE;
    private final Color TEXT_DARK = new Color(52, 58, 64);
    private final Color TEXT_LIGHT = new Color(108, 117, 125);
    private final Color ACCENT_GREEN = new Color(40, 167, 69);
    private final Color CHAIN_COLOR = new Color(255, 193, 7);
    private final Color INDEPENDENT_COLOR = new Color(23, 162, 184);
    private final Color SUCCESS_GREEN = new Color(40, 167, 69);
    private final Color WARNING_ORANGE = new Color(255, 193, 7);

    private JTextField searchField;
    private JPanel storesContainer;
    private List<BookstoreInfo> allBookstores;
    private List<BookstoreInfo> filteredBookstores;
    private JLabel resultsCountLabel;
    private Map<Integer, List<BookInventory>> storeInventories;
    // key: store_id

    // Navigation state
    private CardLayout mainCardLayout;
    private JPanel mainContentPanel;
    private BookstoreInfo currentStore = null;
    private JPanel storeDirectoryPanel;
    private JPanel booksWrapperPanel;
    private final ProfilePanel profilePanel;
    private final Set<Integer> visitedStoreIds = new HashSet<>();

    public BookstoresPanel(ProfilePanel profilePanel) {
        this.profilePanel = profilePanel;
        // Initialize layout immediately
        setLayout(new BorderLayout());
        // Load data and build UI
        initializeData();
        initializeUI();
    }
    
    /**
     * PUBLIC REFRESH METHOD
     * Call this from your Dashboard when the user clicks the "Bookstores" tab.
     */
    public void refreshBookstoreData() {
        // 1. Reload data from DB
        initializeData();
        // 2. Reset search field
        if (searchField != null) {
            searchField.setText("Search bookstores or locations...");
            searchField.setForeground(TEXT_LIGHT);
        }
        
        // 3. Re-populate the list
        populateBookstores();
        // 4. Go to directory view
        showStoreDirectory();
        
        System.out.println("Bookstore Panel Refreshed");
    }

    // ------------------------------------------------------------
    //  DB-backed data loading
    // ------------------------------------------------------------

    private void initializeData() {
        allBookstores = new ArrayList<>();
        storeInventories = new HashMap<>();

        loadBookstoresFromDb();
        loadBooksFromDb();

        filteredBookstores = new ArrayList<>(allBookstores);
    }

    private void loadBookstoresFromDb() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection con = DriverManager.getConnection(
                    "jdbc:mysql://localhost:3306/java_users_db", "root", "");
            String sql = "SELECT id, name, type, location, landmark, description, specialties, type_color, image_path FROM bookstores";
            PreparedStatement pst = con.prepareStatement(sql);
            ResultSet rs = pst.executeQuery();

            while (rs.next()) {
                int id = rs.getInt("id");
                String name = rs.getString("name");
                String type = rs.getString("type");
                String location = rs.getString("location");
                String landmark = rs.getString("landmark");
                String description = rs.getString("description");
                String specialties = rs.getString("specialties");
                String typeColorHex = rs.getString("type_color");
                String imagePath = rs.getString("image_path");
                Color typeColor = parseColor(typeColorHex,
                        type != null && type.equalsIgnoreCase("CHAIN") ? CHAIN_COLOR : INDEPENDENT_COLOR);
                BookstoreInfo store = new BookstoreInfo(
                        id, name, type, location, landmark, description, specialties, typeColor, imagePath
                );
                allBookstores.add(store);
            }

            rs.close();
            pst.close();
            con.close();
        } catch (Exception e) {
            e.printStackTrace();
            // Only show error if panel is visible to avoid popup spam on startup
            if(this.isVisible()) {
                ModernDialog.showError(this, 
                    "Error loading bookstores from DB.\nUsing default in-memory data.", 
                    "Database Error");
            }
        }
    }

    private void loadBooksFromDb() {
        // Initialize empty list for each store
        for (BookstoreInfo store : allBookstores) {
            storeInventories.put(store.getId(), new ArrayList<>());
        }

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection con = DriverManager.getConnection(
                    "jdbc:mysql://localhost:3306/java_users_db", "root", "");
            // NOTE: image_path added here
            String sql = "SELECT id, store_id, title, author, price, stock, `condition`, genre, color_hex, image_path FROM books";
            PreparedStatement pst = con.prepareStatement(sql);
            ResultSet rs = pst.executeQuery();

            while (rs.next()) {
                int storeId = rs.getInt("store_id");
                int id = rs.getInt("id");
                String title = rs.getString("title");
                String author = rs.getString("author");
                BigDecimal price = rs.getBigDecimal("price");
                int stock = rs.getInt("stock");
                String condition = rs.getString("condition");
                String genre = rs.getString("genre");
                String colorHex = rs.getString("color_hex");
                String imagePath = rs.getString("image_path");
                String priceDisplay = "₱" + price.stripTrailingZeros().toPlainString();

                BookInventory book = new BookInventory(
                        id, title, author, priceDisplay, stock, condition, genre, colorHex, imagePath
                );
                storeInventories.computeIfAbsent(storeId, k -> new ArrayList<>()).add(book);
            }

            rs.close();
            pst.close();
            con.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private Color parseColor(String hex, Color fallback) {
        if (hex == null || hex.isEmpty()) return fallback;
        try {
            return Color.decode(hex);
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    // ------------------------------------------------------------
    //  UI initialization
    // ------------------------------------------------------------

    private void initializeUI() {
        this.removeAll();
        setBackground(LIGHT_GRAY);
        
        mainCardLayout = new CardLayout();
        mainContentPanel = new JPanel(mainCardLayout);
        mainContentPanel.setOpaque(true);
        mainContentPanel.setBackground(LIGHT_GRAY);
        // 1. Add the Directory (Store List)
        storeDirectoryPanel = createStoreDirectoryView();
        mainContentPanel.add(storeDirectoryPanel, "STORES_DIRECTORY");
        // 2. Add the Permanent Wrapper for Books
        booksWrapperPanel = new JPanel(new BorderLayout());
        booksWrapperPanel.setOpaque(true);
        booksWrapperPanel.setBackground(LIGHT_GRAY);
        // We add this to the CardLayout NOW, not later
        mainContentPanel.add(booksWrapperPanel, "STORE_BOOKS");
        add(mainContentPanel, BorderLayout.CENTER);

        showStoreDirectory();
    }

    private JPanel createStoreDirectoryView() {
        JPanel directoryPanel = new JPanel(new BorderLayout());
        directoryPanel.setOpaque(true);
        directoryPanel.setBackground(LIGHT_GRAY);
        directoryPanel.setBorder(new EmptyBorder(25, 30, 25, 30));

        directoryPanel.add(createHeaderSection(), BorderLayout.NORTH);

        // SCROLLPANE FIX FOR GHOSTING
        ModernScrollPane scrollPane = new ModernScrollPane(createMainContent());
        scrollPane.getVerticalScrollBar().setUnitIncrement(20);
        
        // Stops the ghost image when scrolling
        scrollPane.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
        scrollPane.getViewport().setOpaque(true);
        scrollPane.getViewport().setBackground(LIGHT_GRAY);
        
        directoryPanel.add(scrollPane, BorderLayout.CENTER);

        return directoryPanel;
    }

    private JPanel createStoreBooksView(BookstoreInfo store) {
        JPanel booksPanel = new JPanel(new BorderLayout());
        booksPanel.setOpaque(true);
        booksPanel.setBackground(LIGHT_GRAY);
        booksPanel.setBorder(new EmptyBorder(25, 30, 25, 30));

        booksPanel.add(createBooksHeaderSection(store), BorderLayout.NORTH);

        ModernScrollPane scrollPane = new ModernScrollPane(createBooksGridContent(store));
        scrollPane.getVerticalScrollBar().setUnitIncrement(20);
        // VITAL FIX for books view as well
        scrollPane.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
        scrollPane.getViewport().setOpaque(true);
        scrollPane.getViewport().setBackground(LIGHT_GRAY);
        booksPanel.add(scrollPane, BorderLayout.CENTER);

        return booksPanel;
    }

    private JPanel createBooksHeaderSection(BookstoreInfo store) {
        JPanel headerPanel = new JPanel();
        headerPanel.setOpaque(false);
        headerPanel.setLayout(new BoxLayout(headerPanel, BoxLayout.Y_AXIS));
        headerPanel.setBorder(new EmptyBorder(0, 0, 25, 0));

        JPanel titlePanel = new JPanel(new BorderLayout());
        titlePanel.setOpaque(false);
        JPanel leftSection = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        leftSection.setOpaque(false);

        JButton backButton = createBackButton();

        JPanel titleContent = new JPanel();
        titleContent.setOpaque(false);
        titleContent.setLayout(new BoxLayout(titleContent, BoxLayout.Y_AXIS));

        // UPDATED: Used Font.DIALOG to support emojis
        JLabel titleLabel = new JLabel("📚 " + store.getName());
        titleLabel.setFont(new Font(Font.DIALOG, Font.BOLD, 28)); 
        titleLabel.setForeground(TEXT_DARK);
        
        // UPDATED: Used Font.DIALOG to support emojis
        JLabel locationLabel = new JLabel("📍 " + store.getLandmark());
        locationLabel.setFont(new Font(Font.DIALOG, Font.PLAIN, 16));
        locationLabel.setForeground(TEXT_LIGHT);

        List<BookInventory> books = storeInventories.get(store.getId());
        int bookCount = books != null ? books.size() : 0;
        JLabel countLabel = new JLabel(bookCount + " books available");
        countLabel.setFont(new Font("Arial", Font.BOLD, 14));
        countLabel.setForeground(SUCCESS_GREEN);

        titleContent.add(titleLabel);
        titleContent.add(Box.createVerticalStrut(5));
        titleContent.add(locationLabel);
        titleContent.add(Box.createVerticalStrut(5));
        titleContent.add(countLabel);

        leftSection.add(backButton);
        leftSection.add(Box.createHorizontalStrut(15));
        leftSection.add(titleContent);

        titlePanel.add(leftSection, BorderLayout.WEST);
        headerPanel.add(titlePanel);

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

        backBtn.addActionListener(e -> showStoreDirectory());
        return backBtn;
    }

    private JPanel createBooksGridContent(BookstoreInfo store) {
        JPanel mainPanel = new JPanel();
        mainPanel.setOpaque(true);
        mainPanel.setBackground(LIGHT_GRAY);
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));
        
        JPanel storeInfoPanel = createStoreInfoSummary(store);
        mainPanel.add(storeInfoPanel);
        mainPanel.add(Box.createVerticalStrut(30));

        List<BookInventory> books = storeInventories.get(store.getId());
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
            for (BookInventory book : books) {
                booksGrid.add(createBookCard(book));
            }
            
            // Fill empty cells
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
            JPanel noBooksPanel = createNoBooksPanel();
            mainPanel.add(noBooksPanel);
        }

        return mainPanel;
    }

    private JPanel createStoreInfoSummary(BookstoreInfo store) {
        JPanel summaryPanel = new JPanel();
        summaryPanel.setBackground(CARD_WHITE);
        summaryPanel.setLayout(new BorderLayout(20, 15));
        summaryPanel.setBorder(new EmptyBorder(20, 25, 20, 25));

        JPanel infoPanel = new JPanel();
        infoPanel.setOpaque(false);
        infoPanel.setLayout(new BoxLayout(infoPanel, BoxLayout.Y_AXIS));
        
        JLabel descLabel = new JLabel(store.getDescription());
        descLabel.setFont(new Font("Arial", Font.PLAIN, 16));
        descLabel.setForeground(TEXT_DARK);
        descLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        // UPDATED: Font.DIALOG for emoji support
        JLabel specialtiesLabel = new JLabel("📚 Specializes in: " + store.getSpecialties());
        specialtiesLabel.setFont(new Font(Font.DIALOG, Font.PLAIN, 14));
        specialtiesLabel.setForeground(TEXT_LIGHT);
        specialtiesLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        // UPDATED: Font.DIALOG for emoji support
        JLabel addressLabel = new JLabel("📍 " + store.getLocation());
        addressLabel.setFont(new Font(Font.DIALOG, Font.PLAIN, 14));
        addressLabel.setForeground(TEXT_LIGHT);
        addressLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        infoPanel.add(descLabel);
        infoPanel.add(Box.createVerticalStrut(8));
        infoPanel.add(specialtiesLabel);
        infoPanel.add(Box.createVerticalStrut(5));
        infoPanel.add(addressLabel);
        summaryPanel.add(infoPanel, BorderLayout.CENTER);

        return summaryPanel;
    }

       private JPanel createBookCard(BookInventory book) {
       String source = (currentStore != null) ?
        currentStore.getName() : book.getGenre();
        FavoriteBook favBook = new FavoriteBook(
            book.getId(),
            currentStore != null ? currentStore.getId() : null,
            book.getTitle(),
            book.getAuthor(),
            source
        );
        FavoriteBooksManager favMgr = FavoriteBooksManager.getInstance();
        final boolean[] isFavorite = { favMgr.isFavorite(favBook) };

        JPanel card = new JPanel();
        card.putClientProperty("bookId", book.getId());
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
        // UPDATED: Using Dialog for reliable symbol rendering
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

        // --- FIX: Cover panel updated to prevent ghosting ---
        JPanel cover = new JPanel() {
            private volatile ImageIcon cachedImage = null;
            private volatile boolean imageLoaded = false;
            private volatile boolean isLoading = false;
            {
                loadImageInBackground();
            }
            
            private void loadImageInBackground() {
                String imagePath = book.getImagePath();
                if (imagePath != null && !imagePath.trim().isEmpty() && !isLoading) {
                    isLoading = true;
                    new Thread(() -> {
                        try {
                            java.net.URL url = getClass().getResource(imagePath);
                            if (url != null) {
                                ImageIcon loadedImage = new ImageIcon(url);
                                SwingUtilities.invokeLater(() -> {
                                    if (isDisplayable()) { 
                                        cachedImage = loadedImage;
                                        imageLoaded = true;
                                        revalidate();
                                        repaint();
                                    }
                                });
                            }
                        } catch (Exception ex) {
                            System.err.println("Error loading book image: " + imagePath + " - " + ex.getMessage());
                        } finally {
                            isLoading = false;
                        }
                    }, "BookImageLoader-" + book.getId()).start();
                }
            }
            
            @Override
            protected void paintComponent(Graphics g) {
                // FIX: Do NOT call super.paintComponent(g) for transparent panels with custom shapes
                // super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

                boolean drewImage = false;
                if (imageLoaded && cachedImage != null) {
                    Image img = cachedImage.getImage();
                    if (img != null) {
                        // Clip to rounded rect
                        g2d.setClip(new java.awt.geom.RoundRectangle2D.Float(
                                0, 0, getWidth(), getHeight(), 15, 15));
                        g2d.drawImage(img, 0, 0, getWidth(), getHeight(), this);
                        drewImage = true;
                    }
                }

                if (!drewImage) {
                    Color baseColor = parseColor(book.getColorHex(), PRIMARY_BLUE);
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
                    String genre = book.getGenre() != null ? book.getGenre().toUpperCase() : "BOOK";
                    int x = (getWidth() - fm.stringWidth(genre)) / 2;
                    g2d.drawString(genre, x, 25);
                    if (book.getStock() <= 2) {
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
        // FIX: Set Opaque to FALSE. This is critical for preventing ghost images.
        cover.setOpaque(false);
        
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
        String titleText = book.getTitle();
        String authorText = book.getAuthor();
        String priceText = book.getPrice();

        if (titleText == null) titleText = "Unknown Title";
        if (authorText == null) authorText = "Unknown Author";
        if (priceText == null) priceText = "Price N/A";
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
                showBookDetails(book);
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

    private JPanel createNoBooksPanel() {
        JPanel noBooksPanel = new JPanel();
        noBooksPanel.setOpaque(false);
        noBooksPanel.setLayout(new BoxLayout(noBooksPanel, BoxLayout.Y_AXIS));
        noBooksPanel.setBorder(new EmptyBorder(50, 20, 50, 20));

        JLabel noBooksIcon = new JLabel("📚");
        // UPDATED: Using helper method to find working emoji font
        noBooksIcon.setFont(getEmojiFont(Font.PLAIN, 48));
        noBooksIcon.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel noBooksText = new JLabel("No books available at this store");
        noBooksText.setFont(new Font("Arial", Font.PLAIN, 18));
        noBooksText.setForeground(TEXT_LIGHT);
        noBooksText.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel suggestionText = new JLabel("Please check back later or contact the store directly");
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

    private void showBookDetails(BookInventory book) {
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
                String imagePath = book.getImagePath();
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
                    Color baseColor = parseColor(book.getColorHex(), PRIMARY_BLUE);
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
                    String genre = book.getGenre() != null ? book.getGenre().toUpperCase() : "BOOK";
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
        JPanel contentWrapper = new JPanel(new BorderLayout());
        contentWrapper.setBackground(Color.WHITE);
        contentWrapper.setBorder(new EmptyBorder(25, 25, 25, 25));

        JPanel contentPanel = new JPanel();
        contentPanel.setOpaque(false);
        contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));

        String titleText = book.getTitle();
        if (titleText == null) titleText = "Unknown Title";
        String authorText = book.getAuthor();
        if (authorText == null) authorText = "Unknown Author";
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

        JPanel priceContainer = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        priceContainer.setOpaque(false);
        priceContainer.setAlignmentX(Component.LEFT_ALIGNMENT);
        String priceText = book.getPrice();
        if (priceText == null) priceText = "Price N/A";
        JLabel priceLabel = new JLabel(priceText);
        priceLabel.setFont(new Font("Arial", Font.BOLD, 22));
        priceLabel.setForeground(PRIMARY_BLUE);

        priceContainer.add(priceLabel);
        contentPanel.add(priceContainer);
        contentPanel.add(Box.createVerticalStrut(15));

        JPanel tagsContainer = new JPanel();
        tagsContainer.setOpaque(false);
        tagsContainer.setLayout(new BoxLayout(tagsContainer, BoxLayout.Y_AXIS));
        tagsContainer.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel tagsRow1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 5));
        tagsRow1.setOpaque(false);
        tagsRow1.setAlignmentX(Component.LEFT_ALIGNMENT);

        String stockStatus = book.getStock() > 5 ?
            "In Stock (" + book.getStock() + ")" :
            book.getStock() > 0 ?
            "Low Stock (" + book.getStock() + ")" : "Out of Stock";
        Color stockColor = book.getStock() > 0 ?
            SUCCESS_GREEN : new Color(220, 53, 69);
        tagsRow1.add(createTagLabel(stockStatus, stockColor));
        tagsRow1.add(Box.createHorizontalStrut(8));

        String condRaw = book.getCondition() != null ? book.getCondition() : "";
        condRaw = condRaw.replace("_", " ");
        String conditionText = condRaw.isEmpty()
                ?
                "Condition: Unknown"
                : "Condition: " + condRaw.substring(0, 1).toUpperCase() + condRaw.substring(1).toLowerCase();
        tagsRow1.add(createTagLabel(conditionText, new Color(108, 117, 125)));

        JPanel tagsRow2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 5));
        tagsRow2.setOpaque(false);
        tagsRow2.setAlignmentX(Component.LEFT_ALIGNMENT);
        String genreText = "Genre: " + (book.getGenre() != null ? book.getGenre() : "N/A");
        tagsRow2.add(createTagLabel(genreText, new Color(255, 193, 7)));

        tagsContainer.add(tagsRow1);
        tagsContainer.add(Box.createVerticalStrut(5));
        tagsContainer.add(tagsRow2);

        contentPanel.add(tagsContainer);
        contentPanel.add(Box.createVerticalStrut(20));

        JPanel storeContainer = new JPanel();
        storeContainer.setOpaque(false);
        storeContainer.setLayout(new BoxLayout(storeContainer, BoxLayout.Y_AXIS));
        storeContainer.setAlignmentX(Component.LEFT_ALIGNMENT);

        String storeName = currentStore != null ?
            currentStore.getName() : "Unknown store";
        String storeLandmark = currentStore != null ? currentStore.getLandmark() : "N/A";
        String storeLocation = currentStore != null ? currentStore.getLocation() : "N/A";
        
        // UPDATED: Using Font.DIALOG for emojis
        JLabel storeLabel = new JLabel("🏪 " + storeName);
        storeLabel.setFont(new Font(Font.DIALOG, Font.BOLD, 14));
        storeLabel.setForeground(TEXT_DARK);
        
        // UPDATED: Using Font.DIALOG for emojis
        JLabel landmarkLabel = new JLabel("📍 " + storeLandmark);
        landmarkLabel.setFont(new Font(Font.DIALOG, Font.PLAIN, 13));
        landmarkLabel.setForeground(TEXT_LIGHT);
        
        // UPDATED: Using Font.DIALOG for emojis
        JLabel locationLabel = new JLabel("🗺️ " + storeLocation);
        locationLabel.setFont(new Font(Font.DIALOG, Font.PLAIN, 12));
        locationLabel.setForeground(TEXT_LIGHT);

        storeContainer.add(storeLabel);
        storeContainer.add(Box.createVerticalStrut(6));
        storeContainer.add(landmarkLabel);
        storeContainer.add(Box.createVerticalStrut(6));
        storeContainer.add(locationLabel);

        contentPanel.add(storeContainer);
        contentPanel.add(Box.createVerticalGlue());
        // Place main content
        contentWrapper.add(contentPanel, BorderLayout.NORTH);
        root.add(leftPanel, BorderLayout.WEST);
        root.add(contentWrapper, BorderLayout.CENTER);
        // =====================================================
        // BOTTOM BAR: Toggle Reservation + Close + hint
        // =====================================================
        JPanel bottomBar = new JPanel(new BorderLayout());
        bottomBar.setBorder(new EmptyBorder(10, 25, 15, 25));
        bottomBar.setBackground(Color.WHITE);

        JLabel tipLabel = new JLabel("Reserve now and pick up in-store within 2 weeks.");
        tipLabel.setFont(new Font("Arial", Font.ITALIC, 11));
        tipLabel.setForeground(TEXT_LIGHT);
        tipLabel.setHorizontalAlignment(SwingConstants.CENTER);

        JPanel actionsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actionsPanel.setOpaque(false);
        // Determine initial state: does this book already have an ACTIVE reservation?
        final boolean[] hasReservation = { hasActiveReservationForBook(book) };
        // Single toggle button: Reserve / Cancel
        JButton toggleReservationBtn = new JButton() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                Color bg;
                if (!hasReservation[0]) {
                    // Reserve state: green
                    bg = ACCENT_GREEN;
                    if (getModel().isPressed()) bg = ACCENT_GREEN.darker();
                    else if (getModel().isRollover()) bg = ACCENT_GREEN.brighter();
                } else {
                    // Cancel state: red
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
        // Initial label based on DB state
        toggleReservationBtn.setText(hasReservation[0] ? "Cancel Reservation" : "Reserve Book");
        toggleReservationBtn.addActionListener(e -> {
            if (!hasReservation[0]) {
                // Reserve
                // MODIFIED: Use ModernDialog
                ModernDialog.showInfo(dialog, 
                    "This feature is only for demonstration.", 
                    "Reservation Demo");
                createReservationForBook(book);
                hasReservation[0] = true;
                toggleReservationBtn.setText("Cancel Reservation");
            } else {
                // Cancel
                // MODIFIED: Use ModernDialog for confirmation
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
        // Close button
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

    // Returns true if there's at least one ACTIVE reservation for this book (and store)
    private boolean hasActiveReservationForBook(BookInventory book) {
        Integer storeId = (currentStore != null) ?
        currentStore.getId() : null;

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
            pst.setInt(1, book.getId());
            if (storeId != null) {
                pst.setInt(2, storeId);
            }

            rs = pst.executeQuery();
            return rs.next();
            // true if at least one row
        } catch (Exception ex) {
            ex.printStackTrace();
            // On error, just say "no active reservation" so UI still works
            return false;
        } finally {
            try {
                if (rs != null) rs.close();
                if (pst != null) pst.close();
                if (con != null) con.close();
            } catch (SQLException ignore) {}
        }
    }
    
    // ------------------------------------------------------------
    //  Undo reservation: cancel the latest ACTIVE reservation
    //  for this book (and store, if known)
    // ------------------------------------------------------------
    private void cancelLastReservationForBook(BookInventory book) {
        Integer storeId = (currentStore != null) ?
        currentStore.getId() : null;

        Connection con = null;
        PreparedStatement selectPst = null;
        PreparedStatement updatePst = null;
        ResultSet rs = null;
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            con = DriverManager.getConnection(
                    "jdbc:mysql://localhost:3306/java_users_db", "root", "");
            // Find latest ACTIVE reservation for this book (and store if present)
            StringBuilder sb = new StringBuilder(
                    "SELECT id FROM book_reservations " +
                    "WHERE book_id = ? AND status = 'ACTIVE' "
            );
            if (storeId != null) {
                sb.append("AND store_id = ? ");
            }
            sb.append("ORDER BY reserved_at DESC LIMIT 1");
            selectPst = con.prepareStatement(sb.toString());
            selectPst.setInt(1, book.getId());
            if (storeId != null) {
                selectPst.setInt(2, storeId);
            }

            rs = selectPst.executeQuery();
            if (!rs.next()) {
                // MODIFIED: Use ModernDialog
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
            // MODIFIED: Use ModernDialog
            ModernDialog.showSuccess(this, 
                "Your last reservation for this book has been cancelled.", 
                "Reservation Cancelled");
        } catch (Exception ex) {
            ex.printStackTrace();
            // MODIFIED: Use ModernDialog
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

    public void showStoreDirectory() {
        currentStore = null;
        if (mainCardLayout != null && mainContentPanel != null) {
            mainCardLayout.show(mainContentPanel, "STORES_DIRECTORY");
            mainContentPanel.revalidate();
            mainContentPanel.repaint();
        }
    }

    public void showBookById(int bookId) {
        BookInventory targetBook = null;
        BookstoreInfo targetStore = null;

        for (BookstoreInfo store : allBookstores) {
            List<BookInventory> inventory = storeInventories.get(store.getId());
            if (inventory == null) continue;
            for (BookInventory book : inventory) {
                if (book.getId() == bookId) {
                    targetBook = book;
                    targetStore = store;
                    break;
                }
            }
            if (targetBook != null) break;
        }

        if (targetBook == null || targetStore == null) {
            // MODIFIED: Use ModernDialog
            ModernDialog.showError(this, 
                "The requested book could not be found.", 
                "Book Not Found");
            return;
        }

        showStoreBooksPage(targetStore);

        final BookInventory bookToHighlight = targetBook;
        SwingUtilities.invokeLater(() -> highlightBookCard(bookToHighlight));
    }

    public void showStoreById(int storeId) {
        BookstoreInfo targetStore = null;
        for (BookstoreInfo store : allBookstores) {
            if (store.getId() == storeId) {
                targetStore = store;
                break;
            }
        }

        if (targetStore != null) {
            showStoreBooksPage(targetStore);
        } else {
            System.err.println("Could not find bookstore with ID: " + storeId);
            showStoreDirectory();
        }
    }

    private void highlightBookCard(BookInventory targetBook) {
        SwingUtilities.invokeLater(() -> {
            for (Component comp : mainContentPanel.getComponents()) {
                if (comp.isVisible() && comp instanceof JPanel) {
                    searchForBookCardInComponent((JPanel) comp, targetBook);
                }
            }
        });
    }

    private void searchForBookCardInComponent(JPanel panel, BookInventory targetBook) {
        for (Component child : panel.getComponents()) {
            if (child instanceof JScrollPane sp) {
                JViewport vp = sp.getViewport();
                if (vp.getView() instanceof JPanel mainPanel) {
                    searchInMainPanel(mainPanel, targetBook, vp, sp);
                }
            } else if (child instanceof JPanel) {
                searchForBookCardInComponent((JPanel) child, targetBook);
            }
        }
    }

    private void searchInMainPanel(JPanel mainPanel, BookInventory targetBook, JViewport viewport, JScrollPane scrollPane) {
        for (Component comp : mainPanel.getComponents()) {
            if (comp instanceof JPanel gridWrapper) {
                for (Component gridChild : gridWrapper.getComponents()) {
                    if (gridChild instanceof 
                        JPanel booksGrid && booksGrid.getLayout() instanceof GridLayout) {
                        for (Component cardComp : booksGrid.getComponents()) {
                            if (cardComp instanceof JComponent card) {
                                Object bookId = card.getClientProperty("bookId");
                                if (Integer.valueOf(targetBook.getId()).equals(bookId)) {
                                    ensureCardFullyVisible(card, viewport, scrollPane);
                                    return;
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private void ensureCardFullyVisible(JComponent card, JViewport viewport, JScrollPane scrollPane) {
        SwingUtilities.invokeLater(() -> {
            try {
                Rectangle cardBounds = SwingUtilities.convertRectangle(card.getParent(), card.getBounds(), viewport.getView());
                Rectangle viewBounds = viewport.getViewRect();
            
                int cardCenterY = cardBounds.y + (cardBounds.height / 2);
                int viewCenterY = viewBounds.height / 2;
                int optimalY = Math.max(0, cardCenterY - viewCenterY);
                smoothScrollTo(scrollPane, optimalY);
            } catch (Exception e) {
                 System.err.println("Error ensuring card visibility: " + e.getMessage());
            }
        });
    }

    private void smoothScrollTo(JScrollPane scrollPane, int targetY) {
        JScrollBar vbar = scrollPane.getVerticalScrollBar();
        int startY = vbar.getValue();
        int distance = targetY - startY;
        if (Math.abs(distance) < 10) {
            vbar.setValue(targetY);
            return;
        }

        Timer scrollTimer = new Timer(20, null);
        final int[] step = {0};
        final int steps = 15;

        scrollTimer.addActionListener(e -> {
            step[0]++;
            double progress = (double) step[0] / steps;
            double easeProgress = 1 - Math.pow(1 - progress, 3);
            int currentY = startY + (int) (distance * easeProgress);
            vbar.setValue(currentY);
            if (step[0] >= steps) {
                scrollTimer.stop();
                vbar.setValue(targetY);
            }
        });
        scrollTimer.start();
    }

    public void showStoreBooksPage(BookstoreInfo store) {
        currentStore = store;
        if (profilePanel != null && store != null) {
            profilePanel.registerStoreVisit(store.getId());
        }
        
        // FIX: Aggressively remove the old panel
        // We use a list to avoid ConcurrentModificationException while iterating
        Component[] components = mainContentPanel.getComponents();
        List<Component> toRemove = new ArrayList<>();
        for(Component c : components) {
             if (c.getName() != null && c.getName().equals("STORE_BOOKS")) {
                 toRemove.add(c);
            }
        }
        for(Component c : toRemove) {
            mainContentPanel.remove(c);
        }

        // Force immediate revalidation to clear the visual tree
        mainContentPanel.revalidate();
        JPanel booksView = createStoreBooksView(store);
        booksView.setName("STORE_BOOKS");
        mainContentPanel.add(booksView, "STORE_BOOKS");
        
        mainCardLayout.show(mainContentPanel, "STORE_BOOKS");
        
        mainContentPanel.revalidate();
        mainContentPanel.repaint();
    }

    private JPanel createHeaderSection() {
        JPanel headerPanel = new JPanel();
        headerPanel.setOpaque(false);
        headerPanel.setLayout(new BoxLayout(headerPanel, BoxLayout.Y_AXIS));
        headerPanel.setBorder(new EmptyBorder(0, 0, 25, 0));

        JPanel titlePanel = new JPanel(new BorderLayout());
        titlePanel.setOpaque(false);
        JLabel titleLabel = new JLabel("QC Bookstores Directory");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 32));
        titleLabel.setForeground(TEXT_DARK);
        JLabel subtitleLabel = new JLabel("Find physical bookstores and browse their book inventory in Quezon City");
        subtitleLabel.setFont(new Font("Arial", Font.PLAIN, 16));
        subtitleLabel.setForeground(TEXT_LIGHT);
        JPanel titleContent = new JPanel();
        titleContent.setOpaque(false);
        titleContent.setLayout(new BoxLayout(titleContent, BoxLayout.Y_AXIS));
        titleContent.add(titleLabel);
        titleContent.add(Box.createVerticalStrut(8));
        titleContent.add(subtitleLabel);

        titlePanel.add(titleContent, BorderLayout.WEST);

        JPanel searchPanel = createSearchSection();
        resultsCountLabel = new JLabel();
        resultsCountLabel.setFont(new Font("Arial", Font.PLAIN, 14));
        resultsCountLabel.setForeground(TEXT_LIGHT);
        resultsCountLabel.setBorder(new EmptyBorder(15, 5, 0, 0));
        updateResultsCount();

        headerPanel.add(titlePanel);
        headerPanel.add(Box.createVerticalStrut(20));
        headerPanel.add(searchPanel);
        headerPanel.add(resultsCountLabel);
        return headerPanel;
    }

    private JPanel createSearchSection() {
        JPanel searchWrapper = new JPanel(new BorderLayout()) {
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
        searchWrapper.setOpaque(false);
        searchWrapper.setPreferredSize(new Dimension(400, 45));
        searchWrapper.setMaximumSize(new Dimension(400, 45));
        searchWrapper.setBorder(new EmptyBorder(5, 20, 5, 15));

        searchField = new JTextField("Search bookstores or locations...");
        searchField.setFont(new Font("Arial", Font.PLAIN, 14));
        searchField.setForeground(TEXT_LIGHT);
        searchField.setBorder(null);
        searchField.setOpaque(false);

        searchField.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusGained(java.awt.event.FocusEvent e) {
                if (searchField.getText().equals("Search bookstores or locations...")) {
                    searchField.setText("");
                    searchField.setForeground(TEXT_DARK);
                }
            }
            @Override
            public void focusLost(java.awt.event.FocusEvent e) {
                if (searchField.getText().isEmpty()) {
                    searchField.setText("Search bookstores or locations...");
                    searchField.setForeground(TEXT_LIGHT);
                }
            }
        });
        searchField.addKeyListener(new java.awt.event.KeyAdapter() {
            @Override
            public void keyReleased(java.awt.event.KeyEvent e) {
                performSearch();
            }
        });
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

        searchWrapper.add(searchField, BorderLayout.CENTER);
        searchWrapper.add(searchButton, BorderLayout.EAST);

        JPanel searchContainer = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        searchContainer.setOpaque(false);
        searchContainer.add(searchWrapper);

        return searchContainer;
    }

    private JPanel createMainContent() {
        JPanel mainPanel = new JPanel();
        mainPanel.setOpaque(false);
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));

        mainPanel.add(createQuickFiltersSection());
        mainPanel.add(Box.createVerticalStrut(25));

        storesContainer = new JPanel();
        storesContainer.setOpaque(false);
        storesContainer.setLayout(new BoxLayout(storesContainer, BoxLayout.Y_AXIS));

        populateBookstores();

        mainPanel.add(storesContainer);

        return mainPanel;
    }

    private JPanel createQuickFiltersSection() {
        JPanel filtersPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        filtersPanel.setOpaque(false);
        filtersPanel.setBorder(new EmptyBorder(0, 5, 0, 0));

        JLabel filtersLabel = new JLabel("Quick Filters:");
        filtersLabel.setFont(new Font("Arial", Font.BOLD, 14));
        filtersLabel.setForeground(TEXT_DARK);
        JButton allButton = createFilterButton("All Stores", "ALL");
        JButton chainButton = createFilterButton("Chain Stores", "CHAIN");
        JButton independentButton = createFilterButton("Independent", "INDEPENDENT");
        JButton mallButton = createFilterButton("In Malls", "MALL");

        filtersPanel.add(filtersLabel);
        filtersPanel.add(Box.createHorizontalStrut(15));
        filtersPanel.add(allButton);
        filtersPanel.add(Box.createHorizontalStrut(10));
        filtersPanel.add(chainButton);
        filtersPanel.add(Box.createHorizontalStrut(10));
        filtersPanel.add(independentButton);
        filtersPanel.add(Box.createHorizontalStrut(10));
        filtersPanel.add(mallButton);

        return filtersPanel;
    }

    private JButton createFilterButton(String text, String filterType) {
        JButton button = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                if (getModel().isPressed()) {
                    g2d.setColor(PRIMARY_BLUE);
                } else if (getModel().isRollover()) {
                    g2d.setColor(new Color(240, 248, 255));
                } else {
                    g2d.setColor(CARD_WHITE);
                }

                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
                g2d.setColor(new Color(220, 225, 230));
                g2d.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);

                g2d.setColor(getModel().isPressed() ? Color.WHITE : TEXT_DARK);
                g2d.setFont(getFont());
                FontMetrics fm = g2d.getFontMetrics();
                int x = (getWidth() - fm.stringWidth(getText())) / 2;
                int y = (getHeight() + fm.getAscent()) / 2 - 2;
                g2d.drawString(getText(), x, y);

                g2d.dispose();
            }
        };

        button.setFont(new Font("Arial", Font.PLAIN, 12));
        button.setPreferredSize(new Dimension(100, 32));
        button.setContentAreaFilled(false);
        button.setBorder(null);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.addActionListener(e -> applyFilter(filterType));

        return button;
    }

    private void populateBookstores() {
        // FIX: Clear existing components first to prevent duplication
        storesContainer.removeAll();
        for (BookstoreInfo store : filteredBookstores) {
            storesContainer.add(createBookstoreCard(store));
            storesContainer.add(Box.createVerticalStrut(15));
        }

        // Add glue at the end to push content to top
        storesContainer.add(Box.createVerticalGlue());
        // FIX: Revalidate and Repaint to update UI immediately
        storesContainer.revalidate();
        storesContainer.repaint();
        // Scroll to top after populating
        SwingUtilities.invokeLater(() -> {
            storesContainer.scrollRectToVisible(new Rectangle(0, 0, 1, 1));
        });
    }

    private JPanel createBookstoreCard(BookstoreInfo store) {
        JPanel card = new JPanel();
        card.setBackground(CARD_WHITE);
        card.setLayout(new BorderLayout(20, 15));
        card.setBorder(new EmptyBorder(25, 25, 25, 25));
        card.setCursor(new Cursor(Cursor.HAND_CURSOR));

        card.setPreferredSize(new Dimension(900, 180));
        card.setMinimumSize(new Dimension(900, 180));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 180));
        JPanel imagePanel = createStoreImagePanel(store);

        JPanel infoPanel = new JPanel(new BorderLayout());
        infoPanel.setOpaque(false);

        JPanel contentPanel = new JPanel();
        contentPanel.setOpaque(false);
        contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
        JPanel headerPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        headerPanel.setOpaque(false);
        headerPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel nameLabel = new JLabel(store.getName());
        nameLabel.setFont(new Font("Arial", Font.BOLD, 20));
        nameLabel.setForeground(TEXT_DARK);
        JLabel typeLabel = new JLabel(store.getType());
        typeLabel.setFont(new Font("Arial", Font.BOLD, 10));
        typeLabel.setForeground(Color.WHITE);
        typeLabel.setOpaque(true);
        typeLabel.setBackground(store.getTypeColor());
        typeLabel.setBorder(new EmptyBorder(2, 8, 2, 8));
        List<BookInventory> storeBooks = storeInventories.get(store.getId());
        int bookCount = storeBooks != null ? storeBooks.size() : 0;
        JLabel bookCountLabel = new JLabel(bookCount + " books");
        bookCountLabel.setFont(new Font("Arial", Font.BOLD, 10));
        bookCountLabel.setForeground(Color.WHITE);
        bookCountLabel.setOpaque(true);
        bookCountLabel.setBackground(SUCCESS_GREEN);
        bookCountLabel.setBorder(new EmptyBorder(2, 8, 2, 8));
        headerPanel.add(nameLabel);
        headerPanel.add(Box.createHorizontalStrut(15));
        headerPanel.add(typeLabel);
        headerPanel.add(Box.createHorizontalStrut(10));
        headerPanel.add(bookCountLabel);
        
        // UPDATED: Font.DIALOG for emoji support
        JLabel landmarkLabel = new JLabel("🏢 " + store.getLandmark());
        landmarkLabel.setFont(new Font(Font.DIALOG, Font.BOLD, 14));
        landmarkLabel.setForeground(PRIMARY_BLUE);
        landmarkLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        // UPDATED: Font.DIALOG for emoji support
        JLabel locationLabel = new JLabel("📍 " + store.getLocation());
        locationLabel.setFont(new Font(Font.DIALOG, Font.PLAIN, 14));
        locationLabel.setForeground(TEXT_LIGHT);
        locationLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        String description = store.getDescription();
        if (description.length() > 100) {
            description = description.substring(0, 97) + "...";
        }
        JLabel descLabel = new JLabel(description);
        descLabel.setFont(new Font("Arial", Font.PLAIN, 13));
        descLabel.setForeground(TEXT_LIGHT);
        descLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        // UPDATED: Font.DIALOG for emoji support
        JLabel specialtiesLabel = new JLabel("📚 " + store.getSpecialties());
        specialtiesLabel.setFont(new Font(Font.DIALOG, Font.PLAIN, 12));
        specialtiesLabel.setForeground(TEXT_LIGHT);
        specialtiesLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        contentPanel.add(headerPanel);
        contentPanel.add(Box.createVerticalStrut(8));
        contentPanel.add(landmarkLabel);
        contentPanel.add(Box.createVerticalStrut(5));
        contentPanel.add(locationLabel);
        contentPanel.add(Box.createVerticalStrut(8));
        contentPanel.add(descLabel);
        contentPanel.add(Box.createVerticalStrut(5));
        contentPanel.add(specialtiesLabel);

        infoPanel.add(contentPanel, BorderLayout.WEST);
        card.add(imagePanel, BorderLayout.WEST);
        card.add(infoPanel, BorderLayout.CENTER);

        card.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                card.setBackground(new Color(248, 250, 255));
            }
            @Override
            public void mouseExited(MouseEvent e) {
                card.setBackground(CARD_WHITE);
            }
            @Override
            public void mouseClicked(MouseEvent e) {
                showStoreBooksPage(store);
            }
        });
        return card;
    }

    private JPanel createStoreImagePanel(BookstoreInfo store) {
        JPanel imagePanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

                ImageIcon storeImage = loadStoreImage(store.getImagePath());
                if (storeImage != null) {
                    Image img = storeImage.getImage();
                    g2d.drawImage(img, 0, 0, getWidth(), getHeight(), this);
                    g2d.setColor(new Color(0, 0, 0, 30));
                    g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 15, 15);
                } else {
                    GradientPaint gradient = new GradientPaint(
                            0, 0, store.getTypeColor(),
                            getWidth(), getHeight(), store.getTypeColor().darker()
                    );
                    g2d.setPaint(gradient);
                    g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 15, 15);

                    g2d.setColor(Color.WHITE);
                    // UPDATED: Use helper method to find working emoji font
                    g2d.setFont(getEmojiFont(Font.PLAIN, 32));
                    String icon = getStoreIcon(store.getType());
                    FontMetrics fm = g2d.getFontMetrics();
                    int x = (getWidth() - fm.stringWidth(icon)) / 2;
                    int y = (getHeight() + fm.getAscent()) / 2 - 2;
                    g2d.drawString(icon, x, y);
                }

                g2d.setColor(new Color(220, 225, 230));
                g2d.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 15, 15);

                g2d.dispose();
            }
        };
        imagePanel.setPreferredSize(new Dimension(130, 130));
        imagePanel.setMinimumSize(new Dimension(130, 130));
        imagePanel.setMaximumSize(new Dimension(130, 130));

        return imagePanel;
    }
    
    private ImageIcon loadStoreImage(String imagePath) {
        if (imagePath == null || imagePath.isEmpty()) {
            return null;
        }
        try {
            java.net.URL imageUrl = getClass().getResource(imagePath);
            if (imageUrl != null) {
                ImageIcon originalIcon = new ImageIcon(imageUrl);
                Image scaledImage = originalIcon.getImage().getScaledInstance(120, 120, Image.SCALE_SMOOTH);
                return new ImageIcon(scaledImage);
            }
        } catch (Exception e) {
            System.err.println("Error loading store image: " + imagePath + " - " + e.getMessage());
        }
        return null;
    }

    private String getStoreIcon(String storeType) {
        if (storeType == null) return "🏪";
        switch (storeType) {
            case "CHAIN": return "🏬";
            case "INDEPENDENT": return "📚";
            default: return "🏪";
        }
    }

    private void performSearch() {
        String query = searchField.getText().toLowerCase().trim();
        if (query.isEmpty() || query.equals("search bookstores or locations...")) {
            filteredBookstores = new ArrayList<>(allBookstores);
        } else {
            filteredBookstores = new ArrayList<>();
            for (BookstoreInfo store : allBookstores) {
                if (store.getName().toLowerCase().contains(query) ||
                        store.getLocation().toLowerCase().contains(query) ||
                        store.getLandmark().toLowerCase().contains(query) ||
                        store.getSpecialties().toLowerCase().contains(query)) {
                    filteredBookstores.add(store);
                }
            }
        }
        populateBookstores();
        updateResultsCount();
    }

    private void applyFilter(String filterType) {
        switch (filterType) {
            case "ALL":
                filteredBookstores = new ArrayList<>(allBookstores);
                break;
            case "CHAIN":
                filteredBookstores = new ArrayList<>();
                for(BookstoreInfo s : allBookstores) { if("CHAIN".equals(s.getType())) filteredBookstores.add(s); }
                break;
            case "INDEPENDENT":
                filteredBookstores = new ArrayList<>();
                for(BookstoreInfo s : allBookstores) { if("INDEPENDENT".equals(s.getType())) filteredBookstores.add(s); }
                break;
            case "MALL":
                filteredBookstores = new ArrayList<>();
                for(BookstoreInfo s : allBookstores) { 
                    String loc = s.getLocation().toLowerCase();
                    if(loc.contains("sm ") || loc.contains("mall") || loc.contains("ayala") || loc.contains("gateway")) {
                        filteredBookstores.add(s);
                    }
                }
                break;
        }
        populateBookstores();
        updateResultsCount();
    }

    private void updateResultsCount() {
        if (resultsCountLabel != null) {
            resultsCountLabel.setText("Showing " + filteredBookstores.size() + " of " + allBookstores.size() + " bookstores in QC");
        }
    }

    // ------------------------------------------------------------
    //  Data classes
    // ------------------------------------------------------------

    private static class BookstoreInfo {
        private int id;
        private String name, type, location, landmark, description, specialties, imagePath;
        private Color typeColor;
        public BookstoreInfo(int id, String name, String type, String location, String landmark, String description, String specialties, Color typeColor, String imagePath) {
            this.id = id;
            this.name = name;
            this.type = type;
            this.location = location;
            this.landmark = landmark;
            this.description = description;
            this.specialties = specialties;
            this.typeColor = typeColor;
            this.imagePath = imagePath;
        }
        public int getId() { return id;
        }
        public String getName() { return name;
        }
        public String getType() { return type;
        }
        public String getLocation() { return location;
        }
        public String getLandmark() { return landmark;
        }
        public String getDescription() { return description;
        }
        public String getSpecialties() { return specialties;
        }
        public Color getTypeColor() { return typeColor;
        }
        public String getImagePath() { return imagePath;
        }
    }

    private static class BookInventory {
        private int id;
        private String title, author, price, condition, genre, colorHex, imagePath;
        private int stock;
        public BookInventory(int id, String title, String author, String price, int stock, String condition, String genre, String colorHex, String imagePath) {
            this.id = id;
            this.title = title;
            this.author = author;
            this.price = price;
            this.stock = stock;
            this.condition = condition;
            this.genre = genre;
            this.colorHex = colorHex;
            this.imagePath = imagePath;
        }
        public int getId() { return id;
        }
        public String getTitle() { return title;
        }
        public String getAuthor() { return author;
        }
        public String getPrice() { return price;
        }
        public int getStock() { return stock;
        }
        public String getCondition() { return condition;
        }
        public String getGenre() { return genre;
        }
        public String getColorHex() { return colorHex;
        }
        public String getImagePath() { return imagePath;
        }
    }
    
    // ------------------------------------------------------------
    //  Reservation logic: 2-week reservation saved to MySQL
    // ------------------------------------------------------------
    private void createReservationForBook(BookInventory book) {
        Integer storeId = (currentStore != null) ?
        currentStore.getId() : null;

        // Get user id from ProfilePanel if available
        Integer userId = null;
        if (profilePanel != null) {
            try {
                userId = profilePanel.getUserId();
            } catch (Exception ex) {
                // just in case, don't crash – leave userId null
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
            pst.setInt(1, book.getId());

            if (storeId != null) pst.setInt(2, storeId);
            else pst.setNull(2, java.sql.Types.INTEGER);

            if (userId != null) pst.setInt(3, userId);
            else pst.setNull(3, java.sql.Types.INTEGER);

            pst.setTimestamp(4, new java.sql.Timestamp(nowDate.getTime()));
            pst.setTimestamp(5, new java.sql.Timestamp(expiresDate.getTime()));
            pst.setString(6, "ACTIVE");

            pst.executeUpdate();
            if (profilePanel != null) {
                profilePanel.reloadReservationsFromDb();
            }


            DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MMM d, yyyy");
            String message = "Your reservation is recorded in the system and will be held until "
                    + expires.format(fmt) + ".";
            // MODIFIED: Use ModernDialog
            ModernDialog.showSuccess(this, message, "Reservation Recorded");
        } catch (Exception ex) {
            ex.printStackTrace();
            if (profilePanel != null) {
                profilePanel.reloadReservationsFromDb();
            }
            // MODIFIED: Use ModernDialog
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

    public void showBookDetailsByIds(int bookId, Integer storeId) {
        BookInventory targetBook = null;
        BookstoreInfo targetStore = null;

        // 1) If we know the storeId, search that store first
        if (storeId != null) {
            for (BookstoreInfo store : allBookstores) {
                if (store.getId() == storeId) {
                    targetStore = store;
                    List<BookInventory> inv = storeInventories.get(storeId);
                    if (inv != null) {
                        for (BookInventory b : inv) {
                            if (b.getId() == bookId) {
                                targetBook = b;
                                break;
                            }
                        }
                    }
                    break;
                }
            }
        }

        // 2) Fallback: search all stores if we didn’t find it (or storeId was null)
        if (targetBook == null) {
            for (BookstoreInfo store : allBookstores) {
                List<BookInventory> inv = storeInventories.get(store.getId());
                if (inv == null) continue;
                for (BookInventory b : inv) {
                    if (b.getId() == bookId) {
                        targetBook = b;
                        targetStore = store;
                        break;
                    }
                }
                if (targetBook != null) break;
            }
        }

        // 3) If still not found, show error
        if (targetBook == null || targetStore == null) {
            // MODIFIED: Use Mod ernDialog
            ModernDialog.showError(this, 
                "The details for this book could not be found.", 
                "Book Not Found");
            return;
        }

        // 4) Same behavior as clicking a book in the grid:
        //    navigate to the store’s books page, then open the book details dialog
        showStoreBooksPage(targetStore);
        showBookDetails(targetBook);
    }
    
    // ADDED: Helper method to find a font that supports emojis on this system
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
}
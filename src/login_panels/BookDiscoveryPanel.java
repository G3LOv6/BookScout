package login_panels;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Advanced Dashboard with smart book search - directly navigates to the exact book you want.
 * Clean navigation without popups or highlighting effects.
 * @author Exploosiv
 */
public class BookDiscoveryPanel extends JPanel {

    //<editor-fold desc="UI Colors and Fields">
    private final Color PRIMARY_BLUE = new Color(65, 105, 225);
    private final Color SECONDARY_BLUE = new Color(100, 149, 237);
    private final Color LIGHT_GRAY = new Color(248, 249, 250);
    private final Color CARD_WHITE = Color.WHITE;
    private final Color TEXT_DARK = new Color(52, 58, 64);
    private final Color TEXT_LIGHT = new Color(108, 117, 125);

    private final Homepage homepage;
    private final JTextField searchField;
    private final JWindow suggestionPopup;
    private final JList<BookResult> suggestionList;
    private final DefaultListModel<BookResult> suggestionModel;
    private final Timer typingTimer;
    //</editor-fold>

    // Enhanced BookResult with smart matching capabilities
    private static class BookResult {
        int id;
        String title;
        String author;
        String genre;
        double relevanceScore; // For smart ranking

        BookResult(int id, String title, String author, String genre) {
            this.id = id;
            this.title = title != null ? title : "";
            this.author = author != null ? author : "";
            this.genre = genre != null ? genre : "";
            this.relevanceScore = 0.0;
        }

        @Override
        public String toString() {
            return title + " — " + author;
        }
    }

 // Replace your constructor's main content section with this improved version

public BookDiscoveryPanel(Homepage homepage) {
    this.homepage = homepage;

    setBackground(LIGHT_GRAY);
    setLayout(new BorderLayout());
    setBorder(new EmptyBorder(25, 30, 25, 30));

    // --- Smart Search Setup ---
    this.suggestionModel = new DefaultListModel<>();
    this.searchField = createSearchField();
    this.suggestionList = createSuggestionList();
    this.suggestionPopup = createSuggestionPopup(suggestionList);
    this.typingTimer = new Timer(250, e -> loadSuggestions());
    this.typingTimer.setRepeats(false);

    add(createTopSection(), BorderLayout.NORTH);

    // --- FIXED: Better spacing for main content ---
    JPanel mainContent = new JPanel();
    mainContent.setOpaque(false);
    mainContent.setLayout(new BoxLayout(mainContent, BoxLayout.Y_AXIS));
    mainContent.add(Box.createVerticalStrut(20)); // Reduced top spacing
    mainContent.add(createFeaturedBanner());
    mainContent.add(Box.createVerticalStrut(35)); // Better spacing between sections
    mainContent.add(createPopularBooksSection());
    mainContent.add(Box.createVerticalStrut(20)); // Bottom padding
    add(mainContent, BorderLayout.CENTER);
}

    //<editor-fold desc="Smart Search UI and Logic">
    private JPanel createTopSection() {
        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setOpaque(false);
        topPanel.setBorder(new EmptyBorder(0, 0, 15, 0));
        JPanel searchPanel = createSearchPanel();
        JPanel searchWrapper = new JPanel(new FlowLayout(FlowLayout.CENTER));
        searchWrapper.setOpaque(false);
        searchWrapper.add(searchPanel);
        topPanel.add(searchWrapper, BorderLayout.CENTER);
        return topPanel;
    }

    private JTextField createSearchField() {
        JTextField field = new JTextField();
        field.setFont(new Font("Arial", Font.PLAIN, 14));
        field.putClientProperty("JTextField.placeholderText", "Search for any book - title, author, or genre...");
        field.setBorder(null);
        field.setOpaque(false);
        
        // Smart search on Enter
        field.addActionListener(e -> {
            hideSuggestionPopup();
            performSmartSearch();
        });

        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                Timer hideTimer = new Timer(200, ae -> hideSuggestionPopup());
                hideTimer.setRepeats(false);
                hideTimer.start();
            }
        });

        field.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { typingTimer.restart(); }
            @Override public void removeUpdate(DocumentEvent e) { typingTimer.restart(); }
            @Override public void changedUpdate(DocumentEvent e) { typingTimer.restart(); }
        });
        return field;
    }

    private JPanel createSearchPanel() {
        JPanel searchWrapper = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2d.setColor(CARD_WHITE);
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 30, 30);
                g2d.setColor(new Color(220, 225, 230));
                g2d.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 30, 30);
                g2d.dispose();
            }
        };
        searchWrapper.setOpaque(false);
        searchWrapper.setPreferredSize(new Dimension(450, 50));
        searchWrapper.setBorder(new EmptyBorder(8, 25, 8, 20));

        searchWrapper.add(searchField, BorderLayout.CENTER);

        JButton searchButton = new JButton() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2d.setColor(PRIMARY_BLUE);
                g2d.fillOval(2, 2, getWidth() - 4, getHeight() - 4);
                g2d.setColor(Color.WHITE);
                g2d.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2d.drawOval(10, 10, 12, 12);
                g2d.drawLine(19, 19, 26, 26);
                g2d.dispose();
            }
        };
        searchButton.setPreferredSize(new Dimension(38, 38));
        searchButton.setContentAreaFilled(false);
        searchButton.setBorder(null);
        searchButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        searchButton.addActionListener(e -> {
            hideSuggestionPopup();
            performSmartSearch();
        });

        searchWrapper.add(searchButton, BorderLayout.EAST);
        return searchWrapper;
    }
    
    private JList<BookResult> createSuggestionList() {
        JList<BookResult> list = new JList<>(suggestionModel);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setFont(new Font("Arial", Font.PLAIN, 14));
        list.setCellRenderer(new SmartSuggestionRenderer(searchField));
        
        list.setBackground(Color.WHITE);
        list.setSelectionBackground(new Color(65, 105, 225, 30));
        list.setSelectionForeground(TEXT_DARK);
        list.setBorder(null);
        list.setFixedCellHeight(70);
        
        // Instant navigation on selection
        list.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (list.getSelectedValue() != null) {
                    hideSuggestionPopup();
                    navigateToBook(list.getSelectedValue());
                }
            }
        });

        // Keyboard navigation
        list.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER && list.getSelectedValue() != null) {
                    hideSuggestionPopup();
                    navigateToBook(list.getSelectedValue());
                }
            }
        });
        
        return list;
    }

    private JWindow createSuggestionPopup(JList<BookResult> list) {
        JWindow popup = new JWindow(SwingUtilities.getWindowAncestor(this)) {
            @Override
            public void paint(Graphics g) {
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                // Modern shadow effect
                g2d.setColor(new Color(0, 0, 0, 15));
                g2d.fillRoundRect(3, 3, getWidth() - 3, getHeight() - 3, 18, 18);
                
                g2d.setColor(Color.WHITE);
                g2d.fillRoundRect(0, 0, getWidth() - 3, getHeight() - 3, 18, 18);
                
                g2d.setColor(new Color(200, 210, 220));
                g2d.drawRoundRect(0, 0, getWidth() - 4, getHeight() - 4, 18, 18);
                
                g2d.dispose();
                super.paint(g);
            }
        };
        
        popup.setType(Window.Type.POPUP);
        popup.setFocusableWindowState(false);
        
        JScrollPane scrollPane = new JScrollPane(list);
        scrollPane.getVerticalScrollBar().setUI(new ModernScrollBarUI());
        scrollPane.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        
        popup.add(scrollPane);
        return popup;
    }
    
    private void loadSuggestions() {
        String query = searchField.getText().trim();
        if (query.length() < 2) {
            hideSuggestionPopup();
            return;
        }

        List<BookResult> results = performIntelligentSearch(query, 6);
        suggestionModel.clear();
        results.forEach(suggestionModel::addElement);

        if (suggestionModel.isEmpty()) {
            hideSuggestionPopup();
        } else {
            showSuggestionPopup();
        }
    }
    
    // SMART SEARCH: Directly navigate to the best match
    private void performSmartSearch() {
        String query = searchField.getText().trim();
        if (query.isEmpty()) return;

        // Show loading indicator
        String originalText = query;
        searchField.setText("Searching...");
        searchField.setEnabled(false);

        // Perform search in background to avoid UI blocking
        SwingUtilities.invokeLater(() -> {
            try {
                List<BookResult> results = performIntelligentSearch(originalText, 1);

                if (results.isEmpty()) {
                    // Reset search field and show not found message
                    searchField.setText("");
                    searchField.setEnabled(true);
                    showNotFoundMessage(originalText);
                } else {
                    // Navigate directly to the best match
                    BookResult bestMatch = results.get(0);
                    searchField.setText(""); // Clear search field
                    searchField.setEnabled(true);
                    navigateToBook(bestMatch);
                }
            } catch (Exception e) {
                searchField.setText("");
                searchField.setEnabled(true);
                JOptionPane.showMessageDialog(this, 
                    "An error occurred while searching. Please try again.", 
                    "Search Error", 
                    JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    // INTELLIGENT SEARCH: Advanced ranking algorithm
    private List<BookResult> performIntelligentSearch(String query, int limit) {
        List<BookResult> results = new ArrayList<>();
        
        try (Connection con = getConnection()) {
            String[] queryWords = query.toLowerCase().trim().split("\\s+");
            String likePattern = "%" + String.join("%", queryWords) + "%";
            
            String sql = "SELECT id, title, author, genre FROM books " +
                         "WHERE (LOWER(title) LIKE ? OR LOWER(author) LIKE ? OR LOWER(genre) LIKE ?) " +
                         "AND NOT (title REGEXP '^[0-9 -]+$' AND author REGEXP '^[0-9 -]+$')";

            try (PreparedStatement pst = con.prepareStatement(sql)) {
                pst.setString(1, likePattern);
                pst.setString(2, likePattern);
                pst.setString(3, likePattern);

                try (ResultSet rs = pst.executeQuery()) {
                    while (rs.next()) {
                        BookResult book = new BookResult(
                            rs.getInt("id"), 
                            rs.getString("title"), 
                            rs.getString("author"), 
                            rs.getString("genre")
                        );
                        
                        // Calculate smart relevance score
                        book.relevanceScore = calculateRelevanceScore(book, query, queryWords);
                        results.add(book);
                    }
                }
            }
            
            // Sort by relevance score (highest first)
            results.sort((a, b) -> Double.compare(b.relevanceScore, a.relevanceScore));
            
            // Return top results
            return results.stream().limit(limit).collect(java.util.stream.Collectors.toList());
            
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        return results;
    }

    // SMART RELEVANCE SCORING
    private double calculateRelevanceScore(BookResult book, String originalQuery, String[] queryWords) {
        double score = 0.0;
        String query = originalQuery.toLowerCase();
        String title = book.title.toLowerCase();
        String author = book.author.toLowerCase();
        String genre = book.genre.toLowerCase();
        
        // Perfect matches get maximum score
        if (title.equals(query) || author.equals(query)) {
            return 1000.0;
        }
        
        // Exact substring matches get high scores
        if (title.contains(query)) score += 500.0;
        if (author.contains(query)) score += 400.0;
        if (genre.contains(query)) score += 200.0;
        
        // Word-by-word matching
        for (String word : queryWords) {
            if (title.contains(word)) score += 100.0;
            if (author.contains(word)) score += 80.0;
            if (genre.contains(word)) score += 40.0;
            
            // Bonus for words at the beginning
            if (title.startsWith(word)) score += 50.0;
            if (author.startsWith(word)) score += 40.0;
        }
        
        // Penalize longer titles (prefer shorter, more specific matches)
        score -= title.length() * 0.5;
        
        return score;
    }

    // CLEAN NAVIGATION WITH AUTO-SCROLL (NO HIGHLIGHTING OR TOASTS)
    private void navigateToBook(BookResult book) {
        if (homepage != null) {
            // Navigate to Bookstores page
            homepage.showPage("Bookstores");
            
            // Get the BookstoresPanel and use enhanced navigation
            BookstoresPanel bp = homepage.getBookstoresPanel();
            if (bp != null) {
                // Wait for page transition to complete, then navigate to book
                Timer navigationTimer = new Timer(300, e -> {
                    try {
                        // Use your existing method to show the book by ID
                        bp.showBookById(book.id);
                        
                        // Wait a bit more for the book page to load, then scroll to the book
                        Timer scrollTimer = new Timer(500, scrollEvent -> {
                            scrollToBook(bp, book);
                        });
                        scrollTimer.setRepeats(false);
                        scrollTimer.start();
                        
                    } catch (Exception ex) {
                        System.err.println("Error navigating to book: " + ex.getMessage());
                    }
                });
                navigationTimer.setRepeats(false);
                navigationTimer.start();
            }
        }
    }

    // CLEAN SCROLLING (NO HIGHLIGHTING)
    private void scrollToBook(BookstoresPanel bp, BookResult book) {
        SwingUtilities.invokeLater(() -> {
            try {
                // Find the book card in the UI
                Component bookCard = findBookCardComponent(bp, book.id);
                if (bookCard != null) {
                    // Scroll to the book card with smooth animation
                    scrollToComponentSmoothly(bookCard);
                } else {
                    // If we can't find the card, try to force scroll to top and search again
                    Timer retryTimer = new Timer(200, e -> {
                        Component retryCard = findBookCardComponent(bp, book.id);
                        if (retryCard != null) {
                            scrollToComponentSmoothly(retryCard);
                        }
                    });
                    retryTimer.setRepeats(false);
                    retryTimer.start();
                }
            } catch (Exception e) {
                System.err.println("Error scrolling to book: " + e.getMessage());
            }
        });
    }

    // SMOOTH SCROLLING TO COMPONENT
    private void scrollToComponentSmoothly(Component target) {
        SwingUtilities.invokeLater(() -> {
            try {
                // Find the scroll pane containing this component
                Container parent = target.getParent();
                JScrollPane scrollPane = null;
                
                while (parent != null && scrollPane == null) {
                    if (parent instanceof JScrollPane) {
                        scrollPane = (JScrollPane) parent;
                    } else if (parent.getParent() instanceof JViewport && 
                               parent.getParent().getParent() instanceof JScrollPane) {
                        scrollPane = (JScrollPane) parent.getParent().getParent();
                    }
                    parent = parent.getParent();
                }
                
                if (scrollPane != null) {
                    // Calculate target position to center the component
                    Rectangle targetBounds = target.getBounds();
                    Container view = (Container) scrollPane.getViewport().getView();
                    Rectangle viewBounds = scrollPane.getViewport().getViewRect();
                    
                    // Convert target bounds to view coordinates
                    Rectangle targetInView = SwingUtilities.convertRectangle(target.getParent(), targetBounds, view);
                    
                    // Calculate centered position
                    int targetY = targetInView.y - (viewBounds.height / 2) + (targetInView.height / 2);
                    targetY = Math.max(0, Math.min(targetY, view.getHeight() - viewBounds.height));
                    
                    // Smooth scroll animation
                    performSmoothScroll(scrollPane, targetY);
                }
            } catch (Exception e) {
                System.err.println("Error in smooth scrolling: " + e.getMessage());
            }
        });
    }

    // SMOOTH SCROLL ANIMATION
    private void performSmoothScroll(JScrollPane scrollPane, int targetY) {
        JScrollBar vbar = scrollPane.getVerticalScrollBar();
        int startY = vbar.getValue();
        int distance = targetY - startY;
        
        if (Math.abs(distance) < 10) {
            vbar.setValue(targetY);
            return;
        }
        
        Timer scrollTimer = new Timer(16, null); // 60 FPS
        final int[] step = {0};
        final int steps = 20; // Smooth animation over 20 steps
        
        scrollTimer.addActionListener(e -> {
            step[0]++;
            double progress = (double) step[0] / steps;
            
            // Easing function for smooth animation (ease-out cubic)
            double easeProgress = 1 - Math.pow(1 - progress, 3);
            int currentY = startY + (int) (distance * easeProgress);
            
            vbar.setValue(currentY);
            
            if (step[0] >= steps) {
                scrollTimer.stop();
                vbar.setValue(targetY); // Ensure exact final position
            }
        });
        
        scrollTimer.start();
    }

    // FIND BOOK CARD COMPONENT
    private Component findBookCardComponent(BookstoresPanel bp, int bookId) {
        return findComponentWithBookId(bp, bookId);
    }

    // RECURSIVE COMPONENT SEARCH
    private Component findComponentWithBookId(Container container, int bookId) {
        for (Component comp : container.getComponents()) {
            if (comp instanceof JComponent) {
                JComponent jcomp = (JComponent) comp;
                Object clientProperty = jcomp.getClientProperty("bookId");
                if (clientProperty != null && clientProperty.equals(bookId)) {
                    return comp;
                }
            }
            
            if (comp instanceof Container) {
                Component found = findComponentWithBookId((Container) comp, bookId);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private void showNotFoundMessage(String query) {
        JOptionPane.showMessageDialog(this, 
            "No books found matching: \"" + query + "\"\n" +
            "Try searching with different keywords or check spelling.", 
            "Book Not Found", 
            JOptionPane.INFORMATION_MESSAGE);
    }
    
    private void showSuggestionPopup() {
        if (!searchField.isShowing() || suggestionModel.isEmpty()) {
            hideSuggestionPopup();
            return;
        }
        
        Point p = searchField.getLocationOnScreen();
        int popupWidth = searchField.getParent().getWidth();
        int popupHeight = Math.min(280, suggestionModel.getSize() * 70 + 20);
        
        suggestionPopup.setLocation(p.x, p.y + searchField.getHeight() + 5);
        suggestionPopup.setSize(popupWidth, popupHeight);
        suggestionPopup.setVisible(true);
    }
    
    private void hideSuggestionPopup() {
        suggestionPopup.setVisible(false);
    }
    //</editor-fold>

    //<editor-fold desc="Enhanced Suggestion Renderer">
    private static class SmartSuggestionRenderer extends DefaultListCellRenderer {
        private final JTextField searchField;

        public SmartSuggestionRenderer(JTextField searchField) {
            this.searchField = searchField;
        }

        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
            JPanel panel = new JPanel(new BorderLayout());
            panel.setBorder(new EmptyBorder(8, 15, 8, 15));

            Color bgColor = isSelected ? new Color(65, 105, 225, 40) : Color.WHITE;
            panel.setBackground(bgColor);

            if (value instanceof BookResult book) {
                String query = searchField.getText();
                String textColor = isSelected ? "#1a365d" : "#2d3748";
                String mutedColor = isSelected ? "#4a5568" : "#718096";

                // Relevance indicator
                JLabel scoreLabel = new JLabel("★");
                scoreLabel.setFont(new Font("Arial", Font.BOLD, 16));
                scoreLabel.setForeground(new Color(255, 193, 7));
                
                JLabel mainLabel = new JLabel("<html><div style='width: 320px; color: " + textColor + ";'>" +
                                              "<b style='font-size: 15px;'>" + highlightText(book.title, query, isSelected) + "</b><br>" +
                                              "<span style='color: " + mutedColor + "; font-size: 13px;'>by " + highlightText(book.author, query, isSelected) + "</span>" +
                                              (book.genre.length() > 0 ? "<br><span style='color: " + mutedColor + "; font-size: 11px; font-style: italic;'>" + book.genre + "</span>" : "") +
                                              "</div></html>");
                
                panel.add(scoreLabel, BorderLayout.WEST);
                panel.add(mainLabel, BorderLayout.CENTER);
                
                // Quick preview arrow
                JLabel arrowLabel = new JLabel("→");
                arrowLabel.setFont(new Font("Arial", Font.BOLD, 16));
                arrowLabel.setForeground(isSelected ? new Color(65, 105, 225) : new Color(200, 200, 200));
                panel.add(arrowLabel, BorderLayout.EAST);
            }
            return panel;
        }

        private String highlightText(String text, String query, boolean isSelected) {
            if (text == null || query == null || query.trim().isEmpty()) {
                return text;
            }
            
            String lowerText = text.toLowerCase();
            String lowerQuery = query.toLowerCase();
            
            int index = lowerText.indexOf(lowerQuery);
            if (index != -1) {
                String match = text.substring(index, index + query.length());
                String highlightColor = isSelected ? "#3182ce" : "#2b6cb0";
                return text.substring(0, index) + 
                       "<span style='background-color: " + highlightColor + "; color: white; padding: 1px 3px; border-radius: 3px;'>" + 
                       match + "</span>" + 
                       text.substring(index + query.length());
            }
            return text;
        }
    }
    //</editor-fold>

    //<editor-fold desc="Database and UI Methods">
    private Connection getConnection() throws Exception {
        Class.forName("com.mysql.cj.jdbc.Driver");
        return DriverManager.getConnection("jdbc:mysql://localhost:3306/java_users_db", "root", "");
    }
    
   // Replace the createFeaturedBanner method with this corrected version

private JPanel createFeaturedBanner() {
    RoundedPanel banner = new RoundedPanel() {
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2d = (Graphics2D) g.create();
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            GradientPaint gradient = new GradientPaint(
                    0, 0, PRIMARY_BLUE,
                    getWidth(), getHeight(), SECONDARY_BLUE
            );
            g2d.setPaint(gradient);
            g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 25, 25);

            drawBackgroundPattern(g2d);
            g2d.dispose();
        }
    };

    banner.setLayout(new BorderLayout());
    banner.setBorder(new EmptyBorder(40, 45, 40, 45));
    banner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 220));

    JPanel contentPanel = new JPanel();
    contentPanel.setOpaque(false);
    contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));

    // RESTORED: Your original banner text
    JLabel mainTitle = new JLabel("FEATURED BOOKS");
    mainTitle.setFont(new Font("Arial", Font.BOLD, 32));
    mainTitle.setForeground(Color.WHITE);
    mainTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

    JLabel subTitle = new JLabel("THIS MONTH");
    subTitle.setFont(new Font("Arial", Font.BOLD, 32));
    subTitle.setForeground(Color.WHITE);
    subTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

    JLabel description = new JLabel("Discover books, compare prices, find bookstores");
    description.setFont(new Font("Arial", Font.PLAIN, 18));
    description.setForeground(new Color(255, 255, 255, 220));
    description.setAlignmentX(Component.LEFT_ALIGNMENT);

    // FIXED: Button now goes to Categories page as requested
    JButton ctaButton = new JButton("EXPLORE NOW") {
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2d = (Graphics2D) g.create();
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.setColor(Color.WHITE);
            g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 25, 25);
            g2d.setColor(PRIMARY_BLUE);
            g2d.setFont(getFont());
            FontMetrics fm = g2d.getFontMetrics();
            int x = (getWidth() - fm.stringWidth(getText())) / 2;
            int y = (getHeight() + fm.getAscent()) / 2 - 2;
            g2d.drawString(getText(), x, y);
            g2d.dispose();
        }
    };
    ctaButton.setFont(new Font("Arial", Font.BOLD, 15));
    ctaButton.setPreferredSize(new Dimension(160, 50));
    ctaButton.setMaximumSize(new Dimension(160, 50));
    ctaButton.setAlignmentX(Component.LEFT_ALIGNMENT);
    ctaButton.setContentAreaFilled(false);
    ctaButton.setBorder(null);
    ctaButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
    
    // FIXED: Now correctly navigates to Categories page
    ctaButton.addActionListener(e -> {
        if (homepage != null) homepage.showPage("Genres");
    });

    contentPanel.add(mainTitle);
    contentPanel.add(subTitle);
    contentPanel.add(Box.createVerticalStrut(20));
    contentPanel.add(description);
    contentPanel.add(Box.createVerticalStrut(30));
    contentPanel.add(ctaButton);

    banner.add(contentPanel, BorderLayout.WEST);
    return banner;
}

    private void drawBackgroundPattern(Graphics2D g2d) {
        g2d.setColor(new Color(255, 255, 255, 10));
        g2d.setStroke(new BasicStroke(2));
        for (int i = 0; i < 8; i++) {
            int x = getWidth() - 200 + i * 30;
            int y = 20 + i * 25;
            g2d.drawOval(x, y, 40, 40);
            g2d.drawOval(x + 60, y + 15, 25, 25);
        }
    }

// Replace your createPopularBooksSection method with this properly spaced version

// Update the createPopularBooksSection method for better spacing

private JPanel createPopularBooksSection() {
    JPanel section = new JPanel();
    section.setOpaque(false);
    section.setLayout(new BoxLayout(section, BoxLayout.Y_AXIS));

    JPanel headerPanel = new JPanel(new BorderLayout());
    headerPanel.setOpaque(false);
    headerPanel.setBorder(new EmptyBorder(0, 5, 25, 5));

    JLabel popularLabel = new JLabel("Popular Bookstores");
    popularLabel.setFont(new Font("Arial", Font.BOLD, 28));
    popularLabel.setForeground(TEXT_DARK);

    JLabel viewAllLabel = new JLabel("View all →");
    viewAllLabel.setFont(new Font("Arial", Font.PLAIN, 16));
    viewAllLabel.setForeground(PRIMARY_BLUE);
    viewAllLabel.setCursor(new Cursor(Cursor.HAND_CURSOR));

    viewAllLabel.addMouseListener(new MouseAdapter() {
        @Override
        public void mouseClicked(MouseEvent e) {
            if (homepage != null) homepage.showPage("Bookstores");
        }

        @Override
        public void mouseEntered(MouseEvent e) {
            viewAllLabel.setText("<html><u>View all →</u></html>");
        }

        @Override
        public void mouseExited(MouseEvent e) {
            viewAllLabel.setText("View all →");
        }
    });

    headerPanel.add(popularLabel, BorderLayout.WEST);
    headerPanel.add(viewAllLabel, BorderLayout.EAST);

    // FIXED: Use GridLayout for perfect consistency
    JPanel gridWrapper = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 0)); // Consistent spacing
    gridWrapper.setOpaque(false);
    gridWrapper.setMaximumSize(new Dimension(Integer.MAX_VALUE, 320)); // Accommodate new size

    List<StoreCardData> stores = loadTopBookstores(4);
    if (stores.isEmpty()) {
        JLabel empty = new JLabel("No bookstores found.");
        empty.setFont(new Font("Arial", Font.ITALIC, 14));
        empty.setForeground(TEXT_LIGHT);
        gridWrapper.add(empty);
    } else {
        for (StoreCardData store : stores) {
            gridWrapper.add(createStoreCard(store));
        }
    }

    section.add(headerPanel);
    section.add(gridWrapper);
    return section;
}
// Also update your createStoreCard method for better proportions

    private static class StoreCardData {
        int id; String name, location, themeColorHex, imagePath;
        StoreCardData(int id, String name, String location, String themeColorHex, String imagePath) {
            this.id = id; this.name = name; this.location = location; this.themeColorHex = themeColorHex; this.imagePath = imagePath;
        }
    }

    private List<StoreCardData> loadTopBookstores(int limit) {
        List<StoreCardData> list = new ArrayList<>();
        try (Connection con = getConnection()) {
            String sql = "SELECT id, name, location FROM bookstores ORDER BY id LIMIT ?";
            try (PreparedStatement pst = con.prepareStatement(sql)) {
                pst.setInt(1, limit);
                try (ResultSet rs = pst.executeQuery()) {
                    while (rs.next()) {
                        int id = rs.getInt("id");
                        String name = rs.getString("name");
                        String location = rs.getString("location");
                        String color = "#4169E1";

                        String imagePath = null;
                        int index = list.size();
                        switch (index) {
                            case 0 -> imagePath = "/login_panels/roelsbookshop.jpg";
                            case 1 -> imagePath = "/login_panels/nationalbookstore.jpg";
                            case 2 -> imagePath = "/login_panels/fullybooked.jpg";
                        }

                        list.add(new StoreCardData(id, name, location, color, imagePath));
                    }
                }
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        return list;
    }

 // Replace your createStoreCard method with this version that enforces consistent sizing

private JPanel createStoreCard(StoreCardData store) {
    // FIXED: Create wrapper panel with FIXED size to enforce consistency
    JPanel cardWrapper = new JPanel();
    cardWrapper.setOpaque(false);
    cardWrapper.setLayout(new BorderLayout());
    cardWrapper.setPreferredSize(new Dimension(200, 300)); // FIXED: Consistent wrapper size
    cardWrapper.setMinimumSize(new Dimension(200, 300));
    cardWrapper.setMaximumSize(new Dimension(200, 300));
    
    JPanel card = new JPanel();
    card.setOpaque(false);
    card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
    card.setCursor(new Cursor(Cursor.HAND_CURSOR));

    MouseAdapter storeClickListener = new MouseAdapter() {
        @Override
        public void mouseClicked(MouseEvent e) {
            if (homepage != null) {
                homepage.showPage("Bookstores");
                BookstoresPanel bp = homepage.getBookstoresPanel();
                if (bp != null) {
                    SwingUtilities.invokeLater(() -> bp.showStoreById(store.id));
                }
            }
        }
    };

    // FIXED: Enforce EXACT size for all covers
    RoundedPanel cover = new RoundedPanel() {
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2d = (Graphics2D) g.create();
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

            boolean imageDrawnSuccessfully = false;
            if (store.imagePath != null && !store.imagePath.trim().isEmpty()) {
                try {
                    java.net.URL imageUrl = getClass().getResource(store.imagePath);
                    if (imageUrl != null) {
                        ImageIcon icon = new ImageIcon(imageUrl);
                        Image img = icon.getImage();
                        if (img.getWidth(null) > 0 && img.getHeight(null) > 0) {
                            // FIXED: Force exact clipping to maintain size
                            g2d.setClip(new java.awt.geom.RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 15, 15));
                            g2d.drawImage(img, 0, 0, getWidth(), getHeight(), this);
                            imageDrawnSuccessfully = true;
                        }
                    }
                } catch (Exception ex) {
                    System.err.println("ERROR loading image: " + store.imagePath + " - " + ex.getMessage());
                }
            }

            // ALWAYS draw background regardless of image success
            if (!imageDrawnSuccessfully) {
                Color base = Color.decode(store.themeColorHex != null ? store.themeColorHex : "#4169E1");
                GradientPaint gradient = new GradientPaint(0, 0, base.brighter(), getWidth(), getHeight(), base.darker());
                g2d.setPaint(gradient);
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 15, 15);
                
                // Add store icon or text for failed images
                g2d.setColor(Color.WHITE);
                g2d.setFont(new Font("Arial", Font.BOLD, 12));
                FontMetrics fm = g2d.getFontMetrics();
                String displayText = store.name.toUpperCase();
                if (displayText.length() > 12) {
                    displayText = displayText.substring(0, 12) + "...";
                }
                int x = (getWidth() - fm.stringWidth(displayText)) / 2;
                int y = (getHeight() + fm.getAscent()) / 2 - 2;
                g2d.drawString(displayText, x, y);
            }
            g2d.dispose();
        }
    };
    
    // CRITICAL: Set EXACT same size for ALL covers
    cover.setPreferredSize(new Dimension(200, 240)); // BIGGER and CONSISTENT
    cover.setMinimumSize(new Dimension(200, 240));
    cover.setMaximumSize(new Dimension(200, 240));
    cover.setAlignmentX(Component.CENTER_ALIGNMENT);
    cover.addMouseListener(storeClickListener);

    // FIXED: Consistent text container
    JPanel textContainer = new JPanel();
    textContainer.setOpaque(false);
    textContainer.setLayout(new BoxLayout(textContainer, BoxLayout.Y_AXIS));
    textContainer.setPreferredSize(new Dimension(200, 50)); // FIXED height for text
    textContainer.setMinimumSize(new Dimension(200, 50));
    textContainer.setMaximumSize(new Dimension(200, 50));

    JLabel titleLabel = new JLabel("<html><div style='text-align: center; width: 190px;'>" + store.name + "</div></html>");
    titleLabel.setFont(new Font("Arial", Font.BOLD, 13));
    titleLabel.setForeground(TEXT_DARK);
    titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
    titleLabel.setHorizontalAlignment(SwingConstants.CENTER);

    JLabel locationLabel = new JLabel("<html><div style='text-align: center; width: 190px;'>" + store.location + "</div></html>");
    locationLabel.setFont(new Font("Arial", Font.PLAIN, 11));
    locationLabel.setForeground(TEXT_LIGHT);
    locationLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
    locationLabel.setHorizontalAlignment(SwingConstants.CENTER);

    textContainer.add(titleLabel);
    textContainer.add(Box.createVerticalStrut(3));
    textContainer.add(locationLabel);

    card.add(cover);
    card.add(Box.createVerticalStrut(8));
    card.add(textContainer);

    card.addMouseListener(storeClickListener);
    
    // Add card to wrapper
    cardWrapper.add(card, BorderLayout.CENTER);
    
    return cardWrapper; // Return the wrapper instead of card
}

    private static class RoundedPanel extends JPanel {
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
        }
    }
    //</editor-fold>
}
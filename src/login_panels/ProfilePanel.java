package login_panels;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

// Assumes ModernScrollBarUI, FavoriteBook, FavoriteBooksManager, ModernDialog are in package

public class ProfilePanel extends JPanel implements ThemeManager.ThemeListener {

    private final ThemeManager themeManager = ThemeManager.getInstance();
    private final int userId;
    private final String userEmail;

    // Reference to bookstores panel so we can open Book Details from favorites/reservations
    private BookstoresPanel bookstoresPanel;
    
    // Modern colors
    private final Color ACCENT_BLUE = new Color(99, 102, 241);
    private final Color SOFT_GREEN = new Color(16, 185, 129);
    private final Color WARM_GRAY = new Color(107, 114, 128);
    private final Color BOOK_ORANGE = new Color(249, 115, 22);
    
    // Profile data
    private String fullName;
    private String nickName;
    private String email;
    private String gender;
    private LocalDate joinDate;
    private int storesVisited;
    private String profileImagePath;
    private BufferedImage profileImage;
    private List<FavoriteBook> favoriteBooks;
    
    // UI Components
    private JTextField fullNameField;
    private JTextField nickNameField;
    private JComboBox<String> genderComboBox;
    private JButton editButton;
    private JLabel nameDisplayLabel;
    private JLabel nicknameDisplayLabel;
    private JLabel storesVisitedLabel;
    private JPanel profileImagePanel;
    private JLabel favoriteBooksCountLabel;
    private JLabel reservationsCountLabel;
    private boolean isEditing = false;

    // Animation
    private Timer fadeTimer;
    private float fadeOpacity = 0f;
    
    // Gender options
    private final String[] GENDER_OPTIONS = {
            "Prefer not to say",
            "Male",
            "Female",
            "Non-binary",
            "Other"
    };

    // ------------------------------------------------------------
    //  Constructor and wiring
    // ------------------------------------------------------------

    public ProfilePanel(int userId, String userEmail) {
        this.userId = userId;
        this.userEmail = userEmail;
        this.email = userEmail;
        this.favoriteBooks = new ArrayList<>();

        themeManager.addThemeListener(this);
        initializeAnimations();
        loadProfileFromDb();
        
        // Load favorites
        FavoriteBooksManager favMgr = FavoriteBooksManager.getInstance();
        favoriteBooks.clear();
        favoriteBooks.addAll(favMgr.getFavorites());

        initializeUI();
        applyCurrentTheme();
        startFadeInAnimation();
        
        // Initial sync of reservations
        reloadReservationsFromDb();
    }

    public void setBookstoresPanel(BookstoresPanel bookstoresPanel) {
        this.bookstoresPanel = bookstoresPanel;
    }

    public int getUserId() {
        return userId;
    }

    public void refreshProfileData() {
        reloadFavoritesFromManager();
        reloadReservationsFromDb();
    }

    // ------------------------------------------------------------
    //  Store visits
    // ------------------------------------------------------------

    public void registerStoreVisit(int storeId) {
        try (Connection con = getConnection()) {
            String checkSql = "SELECT 1 FROM user_store_visits WHERE user_id = ? AND store_id = ? LIMIT 1";
            try (PreparedStatement check = con.prepareStatement(checkSql)) {
                check.setInt(1, userId);
                check.setInt(2, storeId);
                try (ResultSet rs = check.executeQuery()) {
                    if (rs.next()) {
                        return;
                    }
                }
            }

            String insertSql = "INSERT INTO user_store_visits (user_id, store_id) VALUES (?, ?)";
            try (PreparedStatement ins = con.prepareStatement(insertSql)) {
                ins.setInt(1, userId);
                ins.setInt(2, storeId);
                ins.executeUpdate();
            }

            storesVisited++;
            if (storesVisitedLabel != null) {
                storesVisitedLabel.setText(String.valueOf(storesVisited));
            }
            saveProfileToDb();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ------------------------------------------------------------
    //  Favorites reload
    // ------------------------------------------------------------

   public void reloadFavoritesFromManager() {
        FavoriteBooksManager favMgr = FavoriteBooksManager.getInstance();
        favoriteBooks.clear();
        favoriteBooks.addAll(favMgr.getFavorites());

        if (favoriteBooksCountLabel != null) {
            favoriteBooksCountLabel.setText(String.valueOf(favoriteBooks.size()));
        }
        
        // NOTE: We do NOT call populateFavoritesUI() here anymore because
        // favorites are shown in a dialog, not on the main panel.
    }
   
    // ------------------------------------------------------------
    //  DB helpers
    // ------------------------------------------------------------

    private Connection getConnection() throws Exception {
        Class.forName("com.mysql.cj.jdbc.Driver");
        return DriverManager.getConnection(
                "jdbc:mysql://localhost:3306/java_users_db", "root", ""
        );
    }

    private void loadProfileFromDb() {
        fullName = userEmail;
        nickName = "BookScout Explorer";
        gender = "Prefer not to say";
        joinDate = LocalDate.now();
        storesVisited = 0;
        profileImagePath = null;
        try (Connection con = getConnection()) {
            String sql = "SELECT full_name, nick_name, gender, join_date, stores_visited, profile_image_path FROM user_profiles WHERE user_id = ?";
            try (PreparedStatement pst = con.prepareStatement(sql)) {
                pst.setInt(1, userId);
                try (ResultSet rs = pst.executeQuery()) {
                    if (rs.next()) {
                        fullName = rs.getString("full_name");
                        nickName = rs.getString("nick_name");
                        gender = rs.getString("gender");
                        Date date = rs.getDate("join_date");
                        if (date != null) {
                            joinDate = date.toLocalDate();
                        }
                        storesVisited = rs.getInt("stores_visited");
                        profileImagePath = rs.getString("profile_image_path");
                    } else {
                        String insertSql = "INSERT INTO user_profiles (user_id, full_name, nick_name, gender, join_date, stores_visited, profile_image_path) VALUES (?,?,?,?,?,?,?)";
                        try (PreparedStatement ins = con.prepareStatement(insertSql)) {
                            ins.setInt(1, userId);
                            ins.setString(2, fullName);
                            ins.setString(3, nickName);
                            ins.setString(4, gender);
                            ins.setDate(5, java.sql.Date.valueOf(joinDate));
                            ins.setInt(6, storesVisited);
                            ins.setString(7, profileImagePath);
                            ins.executeUpdate();
                        }
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            ModernDialog.showError(this, "Error loading profile from database: " + e.getMessage(), "Database Error");
        }

        loadProfileImageFromPathOrDefault();
    }

    private void saveProfileToDb() {
        try (Connection con = getConnection()) {
            String sql = "UPDATE user_profiles SET full_name=?, nick_name=?, gender=?, join_date=?, stores_visited=?, profile_image_path=? WHERE user_id=?";
            try (PreparedStatement pst = con.prepareStatement(sql)) {
                pst.setString(1, fullName);
                pst.setString(2, nickName);
                pst.setString(3, gender);
                pst.setDate(4, java.sql.Date.valueOf(joinDate));
                pst.setInt(5, storesVisited);
                pst.setString(6, profileImagePath);
                pst.setInt(7, userId);
                pst.executeUpdate();
            }
        } catch (Exception e) {
            e.printStackTrace();
            ModernDialog.showError(this, "Error saving profile to database: " + e.getMessage(), "Database Error");
        }
    }

    // ------------------------------------------------------------
    //  Reservations view
    // ------------------------------------------------------------

    private static class UserReservation {
        int id;
        int bookId;
        Integer storeId; 
        String bookTitle;
        String storeName;
        Timestamp reservedAt;
        Timestamp expiresAt;
        String status;
    }

    private int countUserReservations() {
        int count = 0;
        try (Connection con = getConnection()) {
            // Count ONLY active reservations
            String sql = "SELECT COUNT(*) AS c FROM book_reservations WHERE user_id = ? AND status = 'ACTIVE'";
            try (PreparedStatement pst = con.prepareStatement(sql)) {
                pst.setInt(1, userId);
                try (ResultSet rs = pst.executeQuery()) {
                    if (rs.next()) {
                        count = rs.getInt("c");
                    }
                }
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            System.err.println("Error counting reservations: " + ex.getMessage());
        }
        return count;
    }

    private List<UserReservation> loadUserReservations() {
        List<UserReservation> list = new ArrayList<>();
        try (Connection con = getConnection()) {
            String sql =
                    "SELECT br.id, br.book_id, br.store_id, " +
                            "       b.title AS book_title, bs.name AS store_name, " +
                            "       br.reserved_at, br.expires_at, br.status " +
                            "FROM book_reservations br " +
                            "LEFT JOIN books b ON br.book_id = b.id " +
                            "LEFT JOIN bookstores bs ON br.store_id = bs.id " +
                            "WHERE br.user_id = ? AND br.status = 'ACTIVE' " + 
                            "ORDER BY br.reserved_at DESC";
            try (PreparedStatement pst = con.prepareStatement(sql)) {
                pst.setInt(1, userId);
                try (ResultSet rs = pst.executeQuery()) {
                    while (rs.next()) {
                        UserReservation r = new UserReservation();
                        r.id = rs.getInt("id");
                        r.bookId = rs.getInt("book_id");
                        int storeIdVal = rs.getInt("store_id");
                        r.storeId = rs.wasNull() ? null : storeIdVal;
                        r.bookTitle = rs.getString("book_title");
                        r.storeName = rs.getString("store_name");
                        r.reservedAt = rs.getTimestamp("reserved_at");
                        r.expiresAt = rs.getTimestamp("expires_at");
                        r.status = rs.getString("status");
                        list.add(r);
                    }
                }
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            ModernDialog.showError(this, "Error loading reservations: " + ex.getMessage(), "Database Error");
        }
        return list;
    }

    private void showMyReservations() {
        reloadReservationsFromDb();
        List<UserReservation> reservations = loadUserReservations();
        JDialog dialog = new JDialog(
                (Frame) SwingUtilities.getWindowAncestor(this),
                "My Reservations",
                true
        );
        dialog.setSize(600, 500);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout());
        dialog.getContentPane().setBackground(Color.WHITE);

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Color.WHITE);
        header.setBorder(new EmptyBorder(20, 25, 10, 25));

        JLabel title = new JLabel("My Reservations");
        title.setFont(new Font("Arial", Font.BOLD, 22));
        title.setForeground(new Color(30, 41, 59));
        JLabel count = new JLabel(reservations.size() + " active");
        count.setFont(new Font("Arial", Font.BOLD, 13));
        count.setForeground(ACCENT_BLUE);

        header.add(title, BorderLayout.WEST);
        header.add(count, BorderLayout.EAST);
        dialog.add(header, BorderLayout.NORTH);
        
        // Content
        JPanel listPanel = new JPanel();
        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));
        listPanel.setBackground(new Color(248, 250, 252));
        listPanel.setBorder(new EmptyBorder(15, 15, 15, 15));

        if (reservations.isEmpty()) {
            JPanel empty = new JPanel();
            empty.setOpaque(false);
            empty.setLayout(new BoxLayout(empty, BoxLayout.Y_AXIS));

            JLabel icon = new JLabel("📅");
            // Fixed: Use Emoji Font
            icon.setFont(getEmojiFont(Font.PLAIN, 42));
            icon.setAlignmentX(Component.CENTER_ALIGNMENT);
            JLabel msg = new JLabel("You have no active reservations.");
            msg.setFont(new Font("Arial", Font.BOLD, 16));
            msg.setForeground(new Color(148, 163, 184));
            msg.setAlignmentX(Component.CENTER_ALIGNMENT);

            empty.add(Box.createVerticalStrut(40));
            empty.add(icon);
            empty.add(Box.createVerticalStrut(10));
            empty.add(msg);

            listPanel.add(empty);
        } else {
            DateTimeFormatter dtFmt = DateTimeFormatter.ofPattern("MMM d, yyyy h:mm a");
            DateTimeFormatter dFmt = DateTimeFormatter.ofPattern("MMM d, yyyy");

            for (UserReservation r : reservations) {
                JPanel card = new JPanel() {
                    @Override
                    protected void paintComponent(Graphics g) {
                        Graphics2D g2d = (Graphics2D) g.create();
                        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        g2d.setColor(Color.WHITE);
                        g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                        g2d.setColor(new Color(226, 232, 240));
                        g2d.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                        g2d.dispose();
                    }
                };
                card.setOpaque(false);
                card.setBorder(new EmptyBorder(12, 14, 12, 14));
                card.setLayout(new BorderLayout(10, 0));
                card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 90));

                JLabel icon = new JLabel("📖");
                // Fixed: Use Emoji Font
                icon.setFont(getEmojiFont(Font.PLAIN, 26));
                card.add(icon, BorderLayout.WEST);

                JPanel text = new JPanel();
                text.setOpaque(false);
                text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
                String bookTitle = r.bookTitle != null ? r.bookTitle : "Unknown book";
                String storeName = r.storeName != null ? r.storeName : "Unknown store";

                JLabel titleLbl = new JLabel(bookTitle);
                titleLbl.setFont(new Font("Arial", Font.BOLD, 15));
                titleLbl.setForeground(new Color(30, 41, 59));
                
                JLabel storeLbl = new JLabel("📍 " + storeName);
                // Fixed: Use Emoji Font for PIN
                storeLbl.setFont(getEmojiFont(Font.PLAIN, 12)); 
                storeLbl.setForeground(new Color(100, 116, 139));
                
                String reservedStr = r.reservedAt != null ? r.reservedAt.toLocalDateTime().format(dtFmt) : "N/A";
                String expiresStr = r.expiresAt != null ? r.expiresAt.toLocalDateTime().toLocalDate().format(dFmt) : "N/A";
                JLabel datesLbl = new JLabel("Reserved: " + reservedStr + "   •   Expires: " + expiresStr);
                datesLbl.setFont(new Font("Arial", Font.PLAIN, 11));
                datesLbl.setForeground(new Color(148, 163, 184));

                text.add(titleLbl);
                text.add(Box.createVerticalStrut(3));
                text.add(storeLbl);
                text.add(Box.createVerticalStrut(3));
                text.add(datesLbl);

                card.add(text, BorderLayout.CENTER);
                // Status pill
                JLabel statusLbl = new JLabel(r.status != null ? r.status : "UNKNOWN");
                statusLbl.setFont(new Font("Arial", Font.BOLD, 11));
                statusLbl.setBorder(new EmptyBorder(4, 10, 4, 10));
                statusLbl.setOpaque(true);
                // Default style (for ACTIVE)
                statusLbl.setBackground(new Color(220, 252, 231));
                statusLbl.setForeground(new Color(22, 163, 74));

                card.add(statusLbl, BorderLayout.EAST);
                
                card.setCursor(new Cursor(Cursor.HAND_CURSOR));
                card.addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseClicked(MouseEvent e) {
                        if (bookstoresPanel != null && r.bookId != 0) {
                            bookstoresPanel.showBookDetailsByIds(r.bookId, r.storeId);
                            reloadReservationsFromDb(); 
                            dialog.dispose();
                            showMyReservations(); 
                        } else if (bookstoresPanel == null) {
                            ModernDialog.showError(ProfilePanel.this, "Bookstores panel is not available.", "Error");
                        } else {
                            ModernDialog.showInfo(ProfilePanel.this, "This reservation has no book ID.", "No Book ID");
                        }
                    }
                });
                listPanel.add(card);
                listPanel.add(Box.createVerticalStrut(8));
            }
        }

        JScrollPane scroll = new JScrollPane(listPanel);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUI(new ModernScrollBarUI());
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        dialog.add(scroll, BorderLayout.CENTER);
        
        // Footer
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.CENTER));
        footer.setBackground(Color.WHITE);
        footer.setBorder(new EmptyBorder(12, 0, 12, 0));

        JButton close = new JButton("Close");
        close.setFont(new Font("Arial", Font.BOLD, 14));
        close.setForeground(Color.WHITE);
        close.setBackground(new Color(100, 116, 139));
        close.setFocusPainted(false);
        close.setBorder(new EmptyBorder(8, 26, 8, 26));
        close.setOpaque(true);
        close.addActionListener(e -> {
            dialog.dispose();
            reloadReservationsFromDb(); 
        });
        footer.add(close);
        dialog.add(footer, BorderLayout.SOUTH);

        dialog.setVisible(true);
    }

    // ------------------------------------------------------------
    //  Profile image
    // ------------------------------------------------------------

    private void loadProfileImageFromPathOrDefault() {
        if (profileImagePath != null && !profileImagePath.isEmpty()) {
            try {
                java.net.URL url = getClass().getResource(profileImagePath);
                if (url != null) {
                    profileImage = ImageIO.read(url);
                    return;
                }
            } catch (Exception e) {
                System.err.println("Error loading profile image: " + e.getMessage());
            }
        }
        createDefaultProfileImage();
    }

    private void createDefaultProfileImage() {
        try {
            profileImage = new BufferedImage(200, 200, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2d = profileImage.createGraphics();
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.setComposite(AlphaComposite.Clear);
            g2d.fillRect(0, 0, 200, 200);
            g2d.setComposite(AlphaComposite.Src);

            GradientPaint gradient = new GradientPaint(0, 0, ACCENT_BLUE, 200, 200, SOFT_GREEN);
            g2d.setPaint(gradient);
            g2d.fillOval(0, 0, 200, 200);

            g2d.setColor(Color.WHITE);
            g2d.setFont(new Font("Arial", Font.BOLD, 60));
            FontMetrics fm = g2d.getFontMetrics();
            String initials = getInitials(fullName);
            int x = (200 - fm.stringWidth(initials)) / 2;
            int y = (200 + fm.getAscent()) / 2 - 5;
            g2d.drawString(initials, x, y);
            g2d.dispose();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private String getInitials(String name) {
        if (name == null || name.trim().isEmpty()) return "BS";
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        } else {
            return (parts[0].charAt(0) + "" + parts[parts.length - 1].charAt(0)).toUpperCase();
        }
    }

    private void changeProfileImage() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Select Profile Image");
        fileChooser.setFileFilter(new FileNameExtensionFilter("Image Files", "jpg", "jpeg", "png", "gif"));
        if (fileChooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                File selectedFile = fileChooser.getSelectedFile();
                BufferedImage newImage = ImageIO.read(selectedFile);
                if (newImage != null) {
                    BufferedImage circularImage = new BufferedImage(200, 200, BufferedImage.TYPE_INT_ARGB);
                    Graphics2D g2d = circularImage.createGraphics();
                    g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    g2d.setComposite(AlphaComposite.Clear);
                    g2d.fillRect(0, 0, 200, 200);
                    g2d.setComposite(AlphaComposite.Src);
                    g2d.setClip(new java.awt.geom.Ellipse2D.Float(0, 0, 200, 200));
                    g2d.drawImage(newImage, 0, 0, 200, 200, null);
                    g2d.dispose();
                    profileImage = circularImage;

                    File resourcesDir = new File("src/resources/profile_images");
                    if (!resourcesDir.exists()) {
                        resourcesDir.mkdirs();
                    }
                    File targetFile = new File(resourcesDir, "user_" + userId + ".png");
                    ImageIO.write(circularImage, "PNG", targetFile);

                    profileImagePath = "/resources/profile_images/user_" + userId + ".png";
                    saveProfileToDb();
                    profileImagePanel.repaint();
                    ModernDialog.showSuccess(this, "Profile image updated successfully!", "Success");
                } else {
                    ModernDialog.showError(this, "Invalid image file format.", "Error");
                }
            } catch (Exception e) {
                ModernDialog.showError(this, "Error loading image: " + e.getMessage(), "Error");
            }
        }
    }

    // ------------------------------------------------------------
    //  Animation
    // ------------------------------------------------------------

    private void initializeAnimations() {
        fadeTimer = new Timer(20, e -> {
            fadeOpacity += 0.05f;
            if (fadeOpacity >= 1f) {
                fadeOpacity = 1f;
                fadeTimer.stop();
            }
            repaint();
        });
    }

    private void startFadeInAnimation() {
        fadeOpacity = 0f;
        fadeTimer.start();
    }

    // ------------------------------------------------------------
    //  UI initialization
    // ------------------------------------------------------------

    private void initializeUI() {
        setBackground(themeManager.getBackgroundColor());
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(25, 25, 25, 25));

        JPanel mainContainer = createMainContainer();
        JScrollPane scrollPane = new JScrollPane(mainContainer);
        scrollPane.setBorder(null);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.getVerticalScrollBar().setUI(new ModernScrollBarUI());
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        add(scrollPane, BorderLayout.CENTER);
    }

    private JPanel createMainContainer() {
        JPanel container = new JPanel();
        container.setOpaque(false);
        container.setLayout(new BoxLayout(container, BoxLayout.Y_AXIS));

        container.add(createHeroSection());
        container.add(Box.createVerticalStrut(35));
        container.add(createStatsSection());
        container.add(Box.createVerticalStrut(35));
        container.add(createProfileFormSection());

        return container;
    }

    private JPanel createHeroSection() {
        JPanel heroContainer = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                GradientPaint gradient = new GradientPaint(
                        0, 0, new Color(255, 235, 200),
                        getWidth(), getHeight(), new Color(255, 220, 170)
                );
                g2d.setPaint(gradient);
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
                g2d.dispose();
                super.paintComponent(g);
            }
        };

        heroContainer.setOpaque(false);
        heroContainer.setLayout(new BorderLayout());
        heroContainer.setBorder(new EmptyBorder(40, 40, 40, 40));
        heroContainer.setPreferredSize(new Dimension(0, 180));

        JPanel contentPanel = new JPanel(new BorderLayout(30, 0));
        contentPanel.setOpaque(false);

        contentPanel.add(createFunctionalProfileImage(), BorderLayout.WEST);
        contentPanel.add(createProfileInfoSection(), BorderLayout.CENTER);
        contentPanel.add(createActionSection(), BorderLayout.EAST);

        heroContainer.add(contentPanel, BorderLayout.CENTER);

        return heroContainer;
    }

    private JPanel createFunctionalProfileImage() {
        JPanel imageContainer = new JPanel();
        imageContainer.setOpaque(false);
        imageContainer.setLayout(new BorderLayout());
        imageContainer.setPreferredSize(new Dimension(120, 120));

        profileImagePanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                int size = 100;
                int x = (getWidth() - size) / 2;
                int y = (getHeight() - size) / 2;
                g2d.setColor(Color.WHITE);
                g2d.setStroke(new BasicStroke(4f));
                g2d.drawOval(x - 4, y - 4, size + 8, size + 8);
                if (profileImage != null) {
                    java.awt.geom.Ellipse2D.Float circle = new java.awt.geom.Ellipse2D.Float(x, y, size, size);
                    g2d.setClip(circle);
                    Image scaledImage = profileImage.getScaledInstance(size, size, Image.SCALE_SMOOTH);
                    g2d.drawImage(scaledImage, x, y, size, size, null);
                    g2d.setClip(null);
                } else {
                    GradientPaint avatarGradient = new GradientPaint(
                            x, y, new Color(99, 102, 241),
                            x + size, y + size, new Color(16, 185, 129)
                    );
                    g2d.setPaint(avatarGradient);
                    g2d.fillOval(x, y, size, size);
                    g2d.setColor(Color.WHITE);
                    g2d.setFont(new Font("Arial", Font.BOLD, 28));
                    FontMetrics fm = g2d.getFontMetrics();
                    String initials = getInitials(fullName);
                    int textX = x + (size - fm.stringWidth(initials)) / 2;
                    int textY = y + (size + fm.getAscent()) / 2 - 2;
                    g2d.drawString(initials, textX, textY);
                }

                if (getClientProperty("showHover") == Boolean.TRUE) {
                    java.awt.geom.Ellipse2D.Float circle = new java.awt.geom.Ellipse2D.Float(x, y, size, size);
                    g2d.setClip(circle);
                    g2d.setColor(new Color(0, 0, 0, 25));
                    g2d.fillOval(x, y, size, size);
                    g2d.setClip(null);
                    g2d.setColor(Color.WHITE);
                    g2d.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    int iconSize = 20;
                    int iconX = x + (size - iconSize) / 2;
                    int iconY = y + (size - iconSize) / 2;
                    g2d.drawRoundRect(iconX - 3, iconY + 2, iconSize + 6, iconSize - 4, 4, 4);
                    g2d.drawOval(iconX + 2, iconY + 4, iconSize - 4, iconSize - 8);
                    g2d.drawRoundRect(iconX + 2, iconY - 1, iconSize - 4, 4, 2, 2);
                }
                g2d.dispose();
            }
        };

        profileImagePanel.setPreferredSize(new Dimension(120, 120));
        profileImagePanel.setOpaque(false);
        profileImagePanel.setCursor(new Cursor(Cursor.HAND_CURSOR));
        profileImagePanel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                profileImagePanel.putClientProperty("showHover", true);
                profileImagePanel.repaint();
            }

            // --- FIX IS HERE: Public visibility explicitly declared ---
            @Override
            public void mouseExited(MouseEvent e) {
                profileImagePanel.putClientProperty("showHover", false);
                profileImagePanel.repaint();
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                changeProfileImage();
            }
        });
        imageContainer.add(profileImagePanel, BorderLayout.CENTER);
        return imageContainer;
    }

    private JPanel createProfileInfoSection() {
        JPanel infoPanel = new JPanel();
        infoPanel.setOpaque(false);
        infoPanel.setLayout(new BoxLayout(infoPanel, BoxLayout.Y_AXIS));
        infoPanel.setBorder(new EmptyBorder(20, 0, 0, 0));

        nameDisplayLabel = new JLabel(fullName);
        nameDisplayLabel.setFont(new Font("Arial", Font.BOLD, 32));
        nameDisplayLabel.setForeground(new Color(45, 55, 72));
        nameDisplayLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        nicknameDisplayLabel = new JLabel("@" + nickName.toLowerCase().replace(" ", ""));
        nicknameDisplayLabel.setFont(new Font("Arial", Font.PLAIN, 16));
        nicknameDisplayLabel.setForeground(new Color(113, 128, 150));
        nicknameDisplayLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        String joinDateStr = joinDate.format(DateTimeFormatter.ofPattern("MMMM yyyy"));
        JLabel memberLabel = new JLabel("Member since " + joinDateStr);
        memberLabel.setFont(new Font("Arial", Font.PLAIN, 14));
        memberLabel.setForeground(new Color(113, 128, 150));
        memberLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel statsLabel = new JLabel(favoriteBooks.size() + " favorite books • " + storesVisited + " stores visited");
        statsLabel.setFont(new Font("Arial", Font.PLAIN, 14));
        statsLabel.setForeground(new Color(113, 128, 150));
        statsLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        infoPanel.add(nameDisplayLabel);
        infoPanel.add(Box.createVerticalStrut(5));
        infoPanel.add(nicknameDisplayLabel);
        infoPanel.add(Box.createVerticalStrut(12));
        infoPanel.add(memberLabel);
        infoPanel.add(Box.createVerticalStrut(5));
        infoPanel.add(statsLabel);

        return infoPanel;
    }

    private JPanel createActionSection() {
        JPanel actionPanel = new JPanel();
        actionPanel.setOpaque(false);
        actionPanel.setLayout(new BorderLayout());
        actionPanel.setPreferredSize(new Dimension(150, 120));

        editButton = new JButton(isEditing ? "Save Changes" : "Edit Profile") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color bgColor = new Color(99, 102, 241);
                if (getModel().isPressed()) {
                    bgColor = new Color(79, 70, 229);
                } else if (getModel().isRollover()) {
                    bgColor = new Color(124, 58, 237);
                }

                g2d.setColor(new Color(0, 0, 0, 8));
                g2d.fillRoundRect(1, 2, getWidth() - 1, getHeight() - 2, 12, 12);

                g2d.setColor(bgColor);
                g2d.fillRoundRect(0, 0, getWidth(), getHeight() - 1, 12, 12);

                g2d.setColor(Color.WHITE);
                g2d.setFont(getFont());
                FontMetrics fm = g2d.getFontMetrics();
                int x = (getWidth() - fm.stringWidth(getText())) / 2;
                int y = (getHeight() + fm.getAscent()) / 2 - 2;
                g2d.drawString(getText(), x, y);
                g2d.dispose();
            }
        };

        editButton.setFont(new Font("Arial", Font.BOLD, 14));
        editButton.setPreferredSize(new Dimension(130, 40));
        editButton.setContentAreaFilled(false);
        editButton.setBorder(null);
        editButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        editButton.addActionListener(this::toggleEditMode);

        actionPanel.add(editButton, BorderLayout.NORTH);

        return actionPanel;
    }

    private JPanel createStatsSection() {
        JPanel statsContainer = new JPanel(new GridLayout(1, 3, 24, 0));
        statsContainer.setOpaque(false);

        storesVisitedLabel = new JLabel(String.valueOf(storesVisited));
        favoriteBooksCountLabel = new JLabel(String.valueOf(favoriteBooks.size()));
        reservationsCountLabel = new JLabel(String.valueOf(countUserReservations()));
        statsContainer.add(createFunctionalStatCard("🏪", storesVisitedLabel, "Stores Visited", SOFT_GREEN, null));
        statsContainer.add(createFunctionalStatCard("📚", favoriteBooksCountLabel, "Favorite Books", BOOK_ORANGE, this::manageFavoriteBooks));
        statsContainer.add(createFunctionalStatCard("📅", reservationsCountLabel, "My Reservations", ACCENT_BLUE, this::showMyReservations));
        return statsContainer;
    }

    private JPanel createFunctionalStatCard(String icon, JLabel valueLabel, String title, Color accentColor, Runnable clickAction) {
        JPanel card = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2d.setColor(new Color(255, 255, 255, 80));
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);

                g2d.setColor(new Color(255, 255, 255, 60));
                g2d.setStroke(new BasicStroke(1f));
                g2d.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);
                GradientPaint accentGradient = new GradientPaint(
                        0, getHeight() - 4, accentColor,
                        getWidth(), getHeight() - 4, accentColor.brighter()
                );
                g2d.setPaint(accentGradient);
                g2d.fillRoundRect(0, getHeight() - 4, getWidth(), 4, 0, 0);

                g2d.dispose();
                super.paintComponent(g);
            }
        };
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(32, 28, 28, 28));
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));

        if (clickAction != null) {
            card.setCursor(new Cursor(Cursor.HAND_CURSOR));
            card.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    clickAction.run();
                }
            });
        }

        JPanel iconWrapper = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int size = 45;
                int x = (getWidth() - size) / 2;
                int y = (getHeight() - size) / 2;
                g2d.setColor(new Color(accentColor.getRed(), accentColor.getGreen(), accentColor.getBlue(), 20));
                g2d.fillRoundRect(x, y, size, size, 12, 12);
                g2d.dispose();
                super.paintComponent(g);
            }
        };
        iconWrapper.setOpaque(false);
        iconWrapper.setPreferredSize(new Dimension(70, 50));
        iconWrapper.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel iconLabel = new JLabel(icon, SwingConstants.CENTER);
        // Fixed: Use Emoji Font
        iconLabel.setFont(getEmojiFont(Font.PLAIN, 22));
        iconWrapper.add(iconLabel);

        valueLabel.setFont(new Font("Arial", Font.BOLD, 24));
        valueLabel.setForeground(accentColor);
        valueLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        valueLabel.setHorizontalAlignment(SwingConstants.CENTER);

        JLabel titleLabel = new JLabel(title, SwingConstants.CENTER);
        titleLabel.setFont(new Font("Arial", Font.PLAIN, 13));
        titleLabel.setForeground(new Color(108, 117, 125));
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        card.add(iconWrapper);
        card.add(Box.createVerticalStrut(8));
        card.add(valueLabel);
        card.add(Box.createVerticalStrut(5));
        card.add(titleLabel);

        return card;
    }

    private JPanel createProfileFormSection() {
        JPanel formCard = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                GradientPaint gradient = new GradientPaint(
                        0, 0, Color.WHITE,
                        0, getHeight(), new Color(248, 250, 252)
                );
                g2d.setPaint(gradient);
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);

                g2d.setColor(new Color(226, 232, 240));
                g2d.setStroke(new BasicStroke(1f));
                g2d.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);

                g2d.dispose();
                super.paintComponent(g);
            }
        };
        formCard.setOpaque(false);
        formCard.setBorder(new EmptyBorder(32, 40, 32, 40));
        formCard.setLayout(new BoxLayout(formCard, BoxLayout.Y_AXIS));
        JLabel headerLabel = new JLabel("Personal Information");
        headerLabel.setFont(new Font("Arial", Font.BOLD, 24));
        headerLabel.setForeground(new Color(30, 41, 59));
        headerLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel subtitleLabel = new JLabel("Update your personal details and preferences");
        subtitleLabel.setFont(new Font("Arial", Font.PLAIN, 14));
        subtitleLabel.setForeground(new Color(100, 116, 139));
        subtitleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        formCard.add(headerLabel);
        formCard.add(Box.createVerticalStrut(5));
        formCard.add(subtitleLabel);
        formCard.add(Box.createVerticalStrut(30));
        JPanel formGrid = new JPanel(new GridLayout(2, 2, 24, 24));
        formGrid.setOpaque(false);
        JPanel fullNamePanel = createModernFormField("Full Name", fullName, "Enter your full name");
        fullNameField = getTextFieldFromPanel(fullNamePanel);

        JPanel nickNamePanel = createModernFormField("Display Name", nickName, "Your public display name");
        nickNameField = getTextFieldFromPanel(nickNamePanel);

        JPanel genderPanel = createModernGenderField("Gender", gender);
        genderComboBox = getComboBoxFromPanel(genderPanel);
        JPanel joinDatePanel = createReadOnlyField(
                "Member Since",
                joinDate.format(DateTimeFormatter.ofPattern("MMMM yyyy"))
        );
        formGrid.add(fullNamePanel);
        formGrid.add(nickNamePanel);
        formGrid.add(genderPanel);
        formGrid.add(joinDatePanel);
        formCard.add(formGrid);

        return formCard;
    }

    private JPanel createModernGenderField(String label, String selectedValue) {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setOpaque(false);

        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Arial", Font.BOLD, 13));
        lbl.setForeground(new Color(71, 85, 105));

        JComboBox<String> comboBox = new JComboBox<>(GENDER_OPTIONS);
        comboBox.setFont(new Font("Arial", Font.PLAIN, 14));
        comboBox.setSelectedItem(selectedValue);

        comboBox.setEditable(false);
        comboBox.setEnabled(false);

        comboBox.setOpaque(true);
        comboBox.setBackground(Color.WHITE);
        comboBox.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(203, 213, 225)),
                BorderFactory.createEmptyBorder(8, 12, 8, 28)
        ));
        comboBox.setFocusable(false);

        comboBox.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                JLabel lbl = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                lbl.setFont(new Font("Arial", Font.PLAIN, 14));
                if (index >= 0) {
                    lbl.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
                    if (isSelected) {
                        lbl.setBackground(new Color(229, 231, 235));
                        lbl.setForeground(new Color(31, 41, 55));
                    } else {
                        lbl.setBackground(Color.WHITE);
                        lbl.setForeground(new Color(51, 65, 85));
                    }
                } else {
                    lbl.setOpaque(false);
                    lbl.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
                    lbl.setForeground(new Color(51, 65, 85));
                }
                return lbl;
            }
        });

        comboBox.setUI(new javax.swing.plaf.basic.BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                JButton button = new JButton() {
                    @Override
                    protected void paintComponent(Graphics g) {
                        Graphics2D g2d = (Graphics2D) g.create();
                        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        int w = getWidth();
                        int h = getHeight();
                        int s = 4;
                        int cx = w / 2;
                        int cy = h / 2;
                        Color arrowColor = comboBox.isEnabled() ? new Color(148, 163, 184) : new Color(209, 213, 219);
                        g2d.setColor(arrowColor);
                        g2d.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                        g2d.drawLine(cx - s, cy - 2, cx, cy + 2);
                        g2d.drawLine(cx, cy + 2, cx + s, cy - 2);
                        g2d.dispose();
                    }
                };
                button.setBorder(null);
                button.setContentAreaFilled(false);
                button.setFocusable(false);
                button.setOpaque(false);
                button.setPreferredSize(new Dimension(20, 0));
                return button;
            }

            @Override
            public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) {}
        });
        panel.add(lbl, BorderLayout.NORTH);
        panel.add(comboBox, BorderLayout.CENTER);
        return panel;
    }

    private JComboBox<String> getComboBoxFromPanel(JPanel panel) {
        for (Component c : panel.getComponents()) {
            if (c instanceof JComboBox) return (JComboBox<String>) c;
        }
        return null;
    }

    private void toggleEditMode(ActionEvent e) {
        isEditing = !isEditing;
        if (fullNameField != null) fullNameField.setEnabled(isEditing);
        if (nickNameField != null) nickNameField.setEnabled(isEditing);
        if (genderComboBox != null) {
            genderComboBox.setEnabled(isEditing);
            genderComboBox.setBackground(Color.WHITE);
            genderComboBox.repaint();
        }

        editButton.setText(isEditing ? "Save Changes" : "Edit Profile");
        if (isEditing) {
            fullNameField.requestFocusInWindow();
        } else {
            if (validateInputs()) {
                fullName = fullNameField.getText().trim();
                nickName = nickNameField.getText().trim();
                if (genderComboBox != null) {
                    gender = (String) genderComboBox.getSelectedItem();
                }

                saveProfileToDb();
                if (nameDisplayLabel != null) nameDisplayLabel.setText(fullName);
                if (nicknameDisplayLabel != null) {
                    nicknameDisplayLabel.setText("@" + nickName.toLowerCase().replace(" ", ""));
                }

                if (profileImagePath == null || profileImagePath.isEmpty()) {
                    createDefaultProfileImage();
                    profileImagePanel.repaint();
                }
                ModernDialog.showSuccess(this, "Profile updated successfully!", "Success");
            } else {
                isEditing = true;
                editButton.setText("Save Changes");
            }
        }
        repaint();
    }

    private void manageFavoriteBooks() {
        JDialog dialog = new JDialog(
                (Frame) SwingUtilities.getWindowAncestor(this),
                "My Favorite Books",
                true
        );
        dialog.setSize(450, 600);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout());
        dialog.getContentPane().setBackground(Color.WHITE);

        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(Color.WHITE);
        headerPanel.setBorder(new EmptyBorder(20, 25, 20, 25));
        JLabel titleLabel = new JLabel("Reading List");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 22));
        titleLabel.setForeground(new Color(30, 41, 59));
        JLabel countLabel = new JLabel(favoriteBooks.size() + " Books");
        countLabel.setFont(new Font("Arial", Font.BOLD, 14));
        countLabel.setForeground(BOOK_ORANGE);

        headerPanel.add(titleLabel, BorderLayout.WEST);
        headerPanel.add(countLabel, BorderLayout.EAST);
        dialog.add(headerPanel, BorderLayout.NORTH);
        JPanel listPanel = new JPanel();
        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));
        listPanel.setBackground(new Color(248, 250, 252));
        listPanel.setBorder(new EmptyBorder(15, 15, 15, 15));
        if (favoriteBooks.isEmpty()) {
            listPanel.add(createEmptyStatePanel());
        } else {
            for (FavoriteBook book : favoriteBooks) {
                listPanel.add(createBookItemPanel(book, dialog, countLabel));
                listPanel.add(Box.createVerticalStrut(10));
            }
        }

        JScrollPane scroll = new JScrollPane(listPanel);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUI(new ModernScrollBarUI());
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        dialog.add(scroll, BorderLayout.CENTER);
        JPanel footerPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        footerPanel.setBackground(Color.WHITE);
        footerPanel.setBorder(new EmptyBorder(15, 0, 15, 0));
        JButton closeBtn = new JButton("Close");
        closeBtn.setFont(new Font("Arial", Font.BOLD, 14));
        closeBtn.setForeground(Color.WHITE);
        closeBtn.setBackground(new Color(100, 116, 139));
        closeBtn.setFocusPainted(false);
        closeBtn.setBorder(new EmptyBorder(10, 30, 10, 30));
        closeBtn.setOpaque(true);
        closeBtn.addActionListener(e -> dialog.dispose());

        footerPanel.add(closeBtn);
        dialog.add(footerPanel, BorderLayout.SOUTH);

        dialog.setVisible(true);
    }

    private JPanel createBookItemPanel(FavoriteBook book, JDialog parentDialog, JLabel countLabelToUpdate) {
        JPanel panel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2d.setColor(Color.WHITE);
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 15, 15);
                g2d.setColor(new Color(226, 232, 240));
                g2d.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 15, 15);
                g2d.dispose();
            }
        };
        panel.setOpaque(false);
        panel.setLayout(new BorderLayout(15, 0));
        panel.setBorder(new EmptyBorder(15, 15, 15, 15));
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 90));

        JLabel iconLabel = new JLabel("📖");
        // Fixed: Use Emoji Font
        iconLabel.setFont(getEmojiFont(Font.PLAIN, 30));
        panel.add(iconLabel, BorderLayout.WEST);

        JPanel textPanel = new JPanel(new GridLayout(2, 1));
        textPanel.setOpaque(false);
        JLabel titleLabel = new JLabel(book.getTitle());
        titleLabel.setFont(new Font("Arial", Font.BOLD, 15));
        titleLabel.setForeground(new Color(30, 41, 59));

        JLabel authorLabel = new JLabel(book.getAuthor());
        authorLabel.setFont(new Font("Arial", Font.PLAIN, 13));
        authorLabel.setForeground(new Color(100, 116, 139));

        textPanel.add(titleLabel);
        textPanel.add(authorLabel);
        panel.add(textPanel, BorderLayout.CENTER);

        JButton removeBtn = new JButton("×");
        removeBtn.setFont(new Font("Arial", Font.BOLD, 20));
        removeBtn.setForeground(new Color(239, 68, 68));
        removeBtn.setBorderPainted(false);
        removeBtn.setContentAreaFilled(false);
        removeBtn.setFocusPainted(false);
        removeBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        removeBtn.setToolTipText("Remove from favorites");
        removeBtn.addActionListener(e -> {
            boolean confirm = ModernDialog.showConfirm(parentDialog,
                    "Remove '" + book.getTitle() + "' from favorites?",
                    "Confirm Removal");

            if (confirm) {
                FavoriteBooksManager.getInstance().removeFavorite(book);
                favoriteBooks.remove(book);

                if (favoriteBooksCountLabel != null) {
                    favoriteBooksCountLabel.setText(String.valueOf(favoriteBooks.size()));
                }
                
                if (countLabelToUpdate != null) {
                    countLabelToUpdate.setText(favoriteBooks.size() + " Books");
                }

                parentDialog.dispose();
                manageFavoriteBooks(); 
            }
        });
        panel.add(removeBtn, BorderLayout.EAST);

        panel.setCursor(new Cursor(Cursor.HAND_CURSOR));
        panel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getSource() == removeBtn) return;

                if (bookstoresPanel == null) {
                    ModernDialog.showError(ProfilePanel.this, 
                        "Navigation Error: Bookstores panel is not connected. Please go to the Bookstores tab and back.", 
                        "System Error");
                    return;
                }

                if (book.getBookId() == 0) {
                    ModernDialog.showInfo(ProfilePanel.this,
                        "Details unavailable. The book ID is missing.",
                        "Data Error");
                    return;
                }

                parentDialog.dispose();
                
                SwingUtilities.invokeLater(() -> {
                    try {
                        bookstoresPanel.showBookDetailsByIds(book.getBookId(), book.getStoreId());
                    } catch (Exception ex) {
                        ex.printStackTrace();
                        ModernDialog.showError(ProfilePanel.this,
                            "Error opening book details: " + ex.getMessage(),
                            "Navigation Error");
                    }
                });
            }
        });
        
        return panel;
    }

    private JPanel createEmptyStatePanel() {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        JLabel icon = new JLabel("📚");
        // Fixed: Use Emoji Font
        icon.setFont(getEmojiFont(Font.PLAIN, 48));
        icon.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel msg = new JLabel("No favorite books yet");
        msg.setFont(new Font("Arial", Font.BOLD, 16));
        msg.setForeground(new Color(148, 163, 184));
        msg.setAlignmentX(Component.CENTER_ALIGNMENT);

        panel.add(Box.createVerticalStrut(50));
        panel.add(icon);
        panel.add(Box.createVerticalStrut(15));
        panel.add(msg);

        return panel;
    }

    private boolean validateInputs() {
        if (fullNameField.getText().trim().isEmpty()) {
            ModernDialog.showError(this, "Full name cannot be empty", "Validation Error");
            return false;
        }
        return true;
    }

    private JPanel createModernFormField(String label, String value, String placeholder) {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setOpaque(false);

        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Arial", Font.BOLD, 13));
        lbl.setForeground(new Color(71, 85, 105));

        JTextField field = new JTextField(value);
        field.setFont(new Font("Arial", Font.PLAIN, 14));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(203, 213, 225)),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)
        ));
        field.setEnabled(false);
        field.setDisabledTextColor(new Color(51, 65, 85));

        panel.add(lbl, BorderLayout.NORTH);
        panel.add(field, BorderLayout.CENTER);
        return panel;
    }

    private JTextField getTextFieldFromPanel(JPanel panel) {
        for (Component c : panel.getComponents()) {
            if (c instanceof JTextField) return (JTextField) c;
        }
        return null;
    }

    private JPanel createReadOnlyField(String label, String value) {
        JPanel panel = createModernFormField(label, value, "");
        getTextFieldFromPanel(panel).setBackground(new Color(241, 245, 249));
        return panel;
    }

    private void applyCurrentTheme() {
        setBackground(themeManager.getBackgroundColor());
        repaint();
    }

    @Override
    public void onThemeChanged(boolean isDarkMode) {
        applyCurrentTheme();
    }

    public void reloadReservationsFromDb() {
        if (reservationsCountLabel != null) {
            reservationsCountLabel.setText(String.valueOf(countUserReservations()));
        }
    }
    
    // ------------------------------------------------------------
    //  Helper: Get Emoji Safe Font
    // ------------------------------------------------------------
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
            if (f.canDisplay(0x1F4DA)) { // Check for book emoji
                return f;
            }
        }
        return new Font("Dialog", style, size);
    }
}
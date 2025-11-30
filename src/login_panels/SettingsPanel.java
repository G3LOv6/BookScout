package login_panels;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.sql.*;
import org.mindrot.jbcrypt.BCrypt;


// Assumes ModernDialog and ModernScrollPane are in the same package
// import login_panels.ModernDialog;
// import login_panels.ModernScrollPane;

/**
 * Modern Settings Panel for BookScout - Change Password & Delete Account
 * Updated: Uses ModernDialog instead of JOptionPane.
 */
public class SettingsPanel extends JPanel {

    // Theme manager instance
    private final ThemeManager themeManager = ThemeManager.getInstance();

    // Current logged-in user
    private final int userId;
    private final String userEmail;

    // UI Components
    private JPasswordField currentPasswordField;
    private JPasswordField newPasswordField;
    private JPasswordField confirmPasswordField;
    private JLabel passwordStrengthLabel;

    public SettingsPanel(int userId, String userEmail) {
        this.userId = userId;
        this.userEmail = userEmail;
        initializeUI();
    }

    // ============================================================
    //  DB helper
    // ============================================================

    private Connection getConnection() throws Exception {
        Class.forName("com.mysql.cj.jdbc.Driver");
        return DriverManager.getConnection(
                "jdbc:mysql://localhost:3306/java_users_db", "root", "");
    }

    // ============================================================
    //  UI
    // ============================================================

    private void initializeUI() {
        setBackground(themeManager.getBackgroundColor());
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(30, 40, 30, 40));

        // Header
        add(createHeaderSection(), BorderLayout.NORTH);

        // Main content
        ModernScrollPane scrollPane = new ModernScrollPane(createMainContent());
        // Optional: set ModernScrollBarUI if you want consistency
        // scrollPane.getVerticalScrollBar().setUI(new ModernScrollBarUI());
        add(scrollPane, BorderLayout.CENTER);
    }

    private JPanel createHeaderSection() {
        JPanel headerPanel = new JPanel();
        headerPanel.setOpaque(false);
        headerPanel.setLayout(new BoxLayout(headerPanel, BoxLayout.Y_AXIS));
        headerPanel.setBorder(new EmptyBorder(0, 0, 35, 0));

        String displayName = (userEmail != null) ? userEmail : "BookScout user";

        JLabel welcomeLabel = new JLabel("Welcome back, " + displayName + "!");
        welcomeLabel.setFont(new Font("Arial", Font.PLAIN, 16));
        welcomeLabel.setForeground(themeManager.getTextColorLight());
        welcomeLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel titleLabel = new JLabel("Settings");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 36));
        titleLabel.setForeground(themeManager.getTextColorDark());
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel subtitleLabel = new JLabel("Manage your BookScout account and security");
        subtitleLabel.setFont(new Font("Arial", Font.PLAIN, 18));
        subtitleLabel.setForeground(themeManager.getTextColorLight());
        subtitleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        headerPanel.add(welcomeLabel);
        headerPanel.add(Box.createVerticalStrut(8));
        headerPanel.add(titleLabel);
        headerPanel.add(Box.createVerticalStrut(12));
        headerPanel.add(subtitleLabel);

        return headerPanel;
    }

    private JPanel createMainContent() {
        JPanel mainPanel = new JPanel();
        mainPanel.setOpaque(false);
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));

        // Security Settings
        mainPanel.add(createSecuritySection());
        mainPanel.add(Box.createVerticalStrut(30));

        // Account Management
        mainPanel.add(createAccountSection());

        return mainPanel;
    }

    private JPanel createSecuritySection() {
        // Use a rounded panel helper if available, or basic JPanel
        JPanel section = new JPanel() {
             @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2d.setColor(Color.WHITE);
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
                g2d.dispose();
            }
        };
        section.setOpaque(false);
        section.setBorder(new EmptyBorder(40, 45, 40, 45));
        section.setLayout(new BoxLayout(section, BoxLayout.Y_AXIS));

        JPanel headerPanel = createSectionHeader("🔒", "Security", "Keep your account safe and secure");
        section.add(headerPanel);
        section.add(Box.createVerticalStrut(25));

        JPanel passwordPanel = createPasswordChangeForm();
        section.add(passwordPanel);

        return section;
    }

    private JPanel createPasswordChangeForm() {
        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));

        JLabel formTitle = new JLabel("Change Password");
        formTitle.setFont(new Font("Arial", Font.BOLD, 18));
        formTitle.setForeground(themeManager.getTextColorDark());
        formTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        form.add(formTitle);
        form.add(Box.createVerticalStrut(20));

        // Current password
        JPanel currentPassPanel = createPasswordField("Current Password", "Enter your current password");
        form.add(currentPassPanel);
        currentPasswordField = (JPasswordField) ((JPanel) currentPassPanel.getComponent(2)).getComponent(0);

        form.add(Box.createVerticalStrut(20));

        // New password
        JPanel newPassPanel = createPasswordField("New Password", "Enter your new password");
        form.add(newPassPanel);
        newPasswordField = (JPasswordField) ((JPanel) newPassPanel.getComponent(2)).getComponent(0);

        // Strength label
        passwordStrengthLabel = new JLabel("");
        passwordStrengthLabel.setFont(new Font("Arial", Font.PLAIN, 14));
        passwordStrengthLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

      

        form.add(Box.createVerticalStrut(8));
        form.add(passwordStrengthLabel);
        form.add(Box.createVerticalStrut(15));

        // Confirm password
        JPanel confirmPassPanel = createPasswordField("Confirm Password", "Confirm your new password");
        form.add(confirmPassPanel);
        confirmPasswordField = (JPasswordField) ((JPanel) confirmPassPanel.getComponent(2)).getComponent(0);

        form.add(Box.createVerticalStrut(25));

        JButton changeBtn = createModernButton("Update Password", ThemeManager.PRIMARY_BLUE, 180, 45);
        changeBtn.addActionListener(this::changePassword);
        changeBtn.setAlignmentX(Component.LEFT_ALIGNMENT);

        form.add(changeBtn);

        return form;
    }

    private JPanel createPasswordField(String label, String placeholder) {
        JPanel fieldPanel = new JPanel();
        fieldPanel.setOpaque(false);
        fieldPanel.setLayout(new BoxLayout(fieldPanel, BoxLayout.Y_AXIS));
        fieldPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel fieldLabel = new JLabel(label);
        fieldLabel.setFont(new Font("Arial", Font.BOLD, 15));
        fieldLabel.setForeground(themeManager.getTextColorDark());
        fieldLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        fieldPanel.add(fieldLabel);
        fieldPanel.add(Box.createVerticalStrut(8));

        JPanel inputWrapper = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                Color bgColor = themeManager.isDarkMode()
                        ? new Color(60, 65, 70)
                        : new Color(250, 251, 252);
                g2d.setColor(bgColor);
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);

                Color borderColor = themeManager.isDarkMode()
                        ? new Color(80, 85, 90)
                        : new Color(220, 225, 230);
                g2d.setColor(borderColor);
                g2d.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);

                g2d.dispose();
            }
        };
        inputWrapper.setOpaque(false);
        inputWrapper.setPreferredSize(new Dimension(350, 50));
        inputWrapper.setMaximumSize(new Dimension(350, 50));
        inputWrapper.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPasswordField passwordField = new JPasswordField();
        passwordField.setFont(new Font("Arial", Font.PLAIN, 15));
        passwordField.setBorder(new EmptyBorder(15, 20, 15, 20));
        passwordField.setOpaque(false);
        passwordField.setForeground(themeManager.getTextColorDark());

        inputWrapper.add(passwordField, BorderLayout.CENTER);
        fieldPanel.add(inputWrapper);

        return fieldPanel;
    }

  

    private int calculatePasswordStrength(String password) {
        int score = 0;
        if (password.length() >= 8) score++;
        if (password.matches(".*[a-z].*")) score++;
        if (password.matches(".*[A-Z].*")) score++;
        if (password.matches(".*\\d.*")) score++;
        if (password.matches(".*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>\\/?].*")) score++;
        return Math.min(score, 4);
    }

    private JPanel createAccountSection() {
        // Use a rounded panel helper if available, or basic JPanel
        JPanel section = new JPanel() {
             @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2d.setColor(Color.WHITE);
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
                g2d.dispose();
            }
        };
        section.setOpaque(false);
        section.setBorder(new EmptyBorder(40, 45, 40, 45));
        section.setLayout(new BoxLayout(section, BoxLayout.Y_AXIS));

        JPanel headerPanel = createSectionHeader("⚠️", "Danger Zone", "Irreversible account actions");
        section.add(headerPanel);
        section.add(Box.createVerticalStrut(25));

        JPanel deletePanel = new JPanel();
        deletePanel.setOpaque(false);
        deletePanel.setLayout(new BoxLayout(deletePanel, BoxLayout.Y_AXIS));

        JLabel deleteTitle = new JLabel("Delete Account");
        deleteTitle.setFont(new Font("Arial", Font.BOLD, 18));
        deleteTitle.setForeground(ThemeManager.DANGER_RED);
        deleteTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel deleteDesc = new JLabel(
                "<html><div style='width: 400px;'>Once you delete your account, there's no going back. " +
                        "All your data, favorites, and profile information will be permanently removed.</div></html>");
        deleteDesc.setFont(new Font("Arial", Font.PLAIN, 15));
        deleteDesc.setForeground(themeManager.getTextColorLight());
        deleteDesc.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton deleteBtn = createModernButton("Delete My Account", ThemeManager.DANGER_RED, 200, 45);
        deleteBtn.addActionListener(this::deleteAccount);
        deleteBtn.setAlignmentX(Component.LEFT_ALIGNMENT);

        deletePanel.add(deleteTitle);
        deletePanel.add(Box.createVerticalStrut(10));
        deletePanel.add(deleteDesc);
        deletePanel.add(Box.createVerticalStrut(20));
        deletePanel.add(deleteBtn);

        section.add(deletePanel);

        return section;
    }

    // ============================================================
    //  Visual helpers
    // ============================================================

    private JPanel createSectionHeader(String icon, String title, String description) {
        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));

        JPanel titlePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        titlePanel.setOpaque(false);

        JLabel iconLabel = new JLabel(icon);
        iconLabel.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 24));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 24));
        titleLabel.setForeground(themeManager.getTextColorDark());

        titlePanel.add(iconLabel);
        titlePanel.add(Box.createHorizontalStrut(12));
        titlePanel.add(titleLabel);

        JLabel descLabel = new JLabel(description);
        descLabel.setFont(new Font("Arial", Font.PLAIN, 16));
        descLabel.setForeground(themeManager.getTextColorLight());
        descLabel.setBorder(new EmptyBorder(0, 36, 0, 0));

        header.add(titlePanel);
        header.add(Box.createVerticalStrut(8));
        header.add(descLabel);

        return header;
    }

    private JButton createModernButton(String text, Color bgColor, int width, int height) {
        JButton button = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                Color currentColor = bgColor;
                if (getModel().isPressed()) {
                    currentColor = bgColor.darker();
                } else if (getModel().isRollover()) {
                    currentColor = new Color(
                            Math.min(255, bgColor.getRed() + 20),
                            Math.min(255, bgColor.getGreen() + 20),
                            Math.min(255, bgColor.getBlue() + 20)
                    );
                }

                g2d.setColor(currentColor);
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);

                g2d.setColor(Color.WHITE);
                g2d.setFont(getFont());
                FontMetrics fm = g2d.getFontMetrics();
                int x = (getWidth() - fm.stringWidth(getText())) / 2;
                int y = (getHeight() + fm.getAscent()) / 2 - 2;
                g2d.drawString(getText(), x, y);

                g2d.dispose();
            }
        };

        button.setFont(new Font("Arial", Font.BOLD, 15));
        button.setPreferredSize(new Dimension(width, height));
        button.setMaximumSize(new Dimension(width, height));
        button.setContentAreaFilled(false);
        button.setBorder(null);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));

        return button;
    }

    // ============================================================
    //  Actions
    // ============================================================

private void changePassword(ActionEvent e) {
    String currentPass = new String(currentPasswordField.getPassword());
    String newPass = new String(newPasswordField.getPassword());
    String confirmPass = new String(confirmPasswordField.getPassword());

    if (currentPass.isEmpty() || newPass.isEmpty() || confirmPass.isEmpty()) {
        ModernDialog.showError(this, "Please fill in all password fields.", "Missing Input");
        return;
    }

    if (!newPass.equals(confirmPass)) {
        ModernDialog.showError(this, "New passwords do not match.", "Mismatch");
        return;
    }

    if (newPass.length() < 8) {
        ModernDialog.showError(this, "Password must be at least 8 characters long.", "Weak Password");
        return;
    }

    if (calculatePasswordStrength(newPass) < 2) {
        ModernDialog.showError(this, "Password is too weak. Please choose a stronger password.", "Weak Password");
        return;
    }

    boolean confirmed = ModernDialog.showConfirm(
            this,
            "Are you sure you want to change your password?",
            "Confirm Password Change"
    );

    if (!confirmed) return;

    try (Connection con = getConnection()) {

        // STEP 1 — Get stored hashed password
        String dbHash = null;
        String checkSql = "SELECT password FROM users WHERE id = ?";
        try (PreparedStatement pst = con.prepareStatement(checkSql)) {
            pst.setInt(1, userId);
            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    dbHash = rs.getString("password");
                }
            }
        }

        if (dbHash == null) {
            ModernDialog.showError(this, "User not found. Please log in again.", "Error");
            return;
        }

        // STEP 2 — Validate current password using BCrypt
        if (!BCrypt.checkpw(currentPass, dbHash)) {
            ModernDialog.showError(this, "Current password is incorrect.", "Incorrect Password");
            return;
        }

        // STEP 3 — Hash new password
        String hashedNewPassword = BCrypt.hashpw(newPass, BCrypt.gensalt());

        // STEP 4 — Update new hashed password
        String updateSql = "UPDATE users SET password = ? WHERE id = ?";
        try (PreparedStatement upd = con.prepareStatement(updateSql)) {
            upd.setString(1, hashedNewPassword);
            upd.setInt(2, userId);
            upd.executeUpdate();
        }

        ModernDialog.showSuccess(this, "Password updated successfully!", "Success");

        currentPasswordField.setText("");
        newPasswordField.setText("");
        confirmPasswordField.setText("");
        passwordStrengthLabel.setText("");

    } catch (Exception ex) {
        ex.printStackTrace();
        ModernDialog.showError(this, "Error updating password: " + ex.getMessage(), "Database Error");
    }
}


    private void deleteAccount(ActionEvent e) {
        // ---------- Modern first warning dialog using ModernDialog.showConfirm ----------
        
        // NOTE: ModernDialog.showConfirm is a simple Yes/No. If you want the complex
        // "bullet points" warning, you can either stick to the custom JDialog implementation 
        // you had before, OR adapt ModernDialog to handle HTML (it usually does with JLabels).
        // Below, I kept the custom dialog logic because it's very specific, 
        // but updated the final success/error messages to ModernDialog.
        
        JDialog warnDialog = new JDialog(
                (Frame) SwingUtilities.getWindowAncestor(this),
                "Delete Account",
                true
        );
        warnDialog.setSize(520, 300);
        warnDialog.setLocationRelativeTo(this);
        warnDialog.setResizable(false);

        JPanel root = new JPanel(new BorderLayout(20, 20));
        root.setBorder(new EmptyBorder(20, 24, 20, 24));
        root.setBackground(themeManager.isDarkMode()
                ? new Color(31, 41, 55)
                : Color.WHITE);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);

        JLabel iconLabel = new JLabel("⚠️");
        iconLabel.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 32));
        iconLabel.setBorder(new EmptyBorder(0, 0, 0, 10));

        JLabel titleLabel = new JLabel("Delete your BookScout account?");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 18));
        titleLabel.setForeground(ThemeManager.DANGER_RED);

        top.add(iconLabel, BorderLayout.WEST);
        top.add(titleLabel, BorderLayout.CENTER);
        root.add(top, BorderLayout.NORTH);

        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));

        JLabel desc1 = new JLabel("This action is permanent and cannot be undone.");
        
        desc1.setFont(new Font("Arial", Font.PLAIN, 14));
        desc1.setForeground(themeManager.getTextColorLight());

      JLabel bullets = new JLabel(
        "<html>" +
                "<div style='width:380px;'>" +
                "The following data will be removed:<br>" +
                "&nbsp;&nbsp;• Profile information<br>" +
                "&nbsp;&nbsp;• Favorite books<br>" +
                "&nbsp;&nbsp;• Store visit history<br>" +
                "&nbsp;&nbsp;• Reservation books<br>" +
                "&nbsp;&nbsp;• Account login" +
                "</div>" +
                "</html>"
      );
      bullets.setForeground(themeManager.getTextColorLight());
      bullets.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel hint = new JLabel("You’ll be asked to type \"DELETE ACCOUNT\" to confirm.");
        hint.setFont(new Font("Arial", Font.ITALIC, 12));
        hint.setForeground(themeManager.getTextColorLight());

       center.add(desc1);
       center.add(Box.createVerticalStrut(10));
       center.add(bullets);
       center.add(Box.createVerticalStrut(10));
       center.add(hint);
       center.add(Box.createVerticalGlue());

        root.add(center, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        bottom.setOpaque(false);

        final boolean[] confirmedFirstStep = {false};

        JButton cancelBtn = createModernButton("Cancel", new Color(148, 163, 184), 100, 38);
        JButton continueBtn = createModernButton("Continue", ThemeManager.DANGER_RED, 120, 38);

        cancelBtn.addActionListener(ev -> warnDialog.dispose());
        continueBtn.addActionListener(ev -> {
            confirmedFirstStep[0] = true;
            warnDialog.dispose();
        });

        bottom.add(cancelBtn);
        bottom.add(continueBtn);
        root.add(bottom, BorderLayout.SOUTH);

        warnDialog.setContentPane(root);
        warnDialog.setVisible(true);

        if (!confirmedFirstStep[0]) {
            return;
        }

        // ---------- Second step: confirmation input ----------
        String input = JOptionPane.showInputDialog(
                this,
                "Please type \"DELETE ACCOUNT\" to confirm:",
                "Final Confirmation",
                JOptionPane.WARNING_MESSAGE
        );

        if (input == null || !input.equals("DELETE ACCOUNT")) {
            ModernDialog.showError(this, "Incorrect confirmation text. Account deletion cancelled.", "Cancelled");
            return;
        }

        // ---------- Actual DB deletion ----------
        try (Connection con = getConnection()) {
            con.setAutoCommit(false);

            try {
                // Deleting related data first
                try (PreparedStatement pst = con.prepareStatement("DELETE FROM user_favorite_books WHERE user_id = ?")) {
                    pst.setInt(1, userId);
                    pst.executeUpdate();
                }
                try (PreparedStatement pst = con.prepareStatement("DELETE FROM user_store_visits WHERE user_id = ?")) {
                    pst.setInt(1, userId);
                    pst.executeUpdate();
                } catch (SQLException ignore) {} // Table might not exist
                
                try (PreparedStatement pst = con.prepareStatement("DELETE FROM book_reservations WHERE user_id = ?")) {
                    pst.setInt(1, userId);
                    pst.executeUpdate();
                }
                try (PreparedStatement pst = con.prepareStatement("DELETE FROM user_profiles WHERE user_id = ?")) {
                    pst.setInt(1, userId);
                    pst.executeUpdate();
                }

                // Finally delete the user
                try (PreparedStatement pst = con.prepareStatement("DELETE FROM users WHERE id = ?")) {
                    pst.setInt(1, userId);
                    pst.executeUpdate();
                }

                con.commit();

                // REPLACED: JOptionPane with ModernDialog
                ModernDialog.showSuccess(
                        this,
                        "Your account has been deleted.\nYou will be logged out now.",
                        "Account Deleted"
                );

                Window window = SwingUtilities.getWindowAncestor(this);
                if (window != null) {
                    window.dispose();
                }
                // If you have a login frame, you can reopen it here:
                // new LoginFrame().setVisible(true);

            } catch (Exception ex) {
                con.rollback();
                throw ex;
            } finally {
                con.setAutoCommit(true);
            }

        } catch (Exception ex) {
            ex.printStackTrace();
            ModernDialog.showError(this, "Error deleting account: " + ex.getMessage(), "Database Error");
        }
    }
}
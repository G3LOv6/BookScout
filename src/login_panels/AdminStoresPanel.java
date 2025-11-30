package login_panels;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.table.*;
import java.awt.*;
import java.sql.*;

public class AdminStoresPanel extends JPanel {

    // Design system (match AdminHomepage)
    private final Color BG_LIGHT       = new Color(248, 250, 252);
    private final Color CARD_WHITE     = Color.WHITE;
    private final Color TEXT_DARK      = new Color(17, 24, 39);
    private final Color TEXT_MUTED     = new Color(107, 114, 128);
    private final Color PRIMARY_BLUE   = new Color(65, 105, 225);   // royal blue
    private final Color PRIMARY_BLUE_SOFT  = new Color(230, 238, 255);
    private final Color BORDER_LIGHT   = new Color(229, 231, 235);
    private final Color DANGER_RED     = new Color(239, 68, 68);
    private final Color WARNING_AMBER  = new Color(245, 158, 11);

    private JTable storesTable;
    private DefaultTableModel storesModel;

    // Input fields
    private JTextField nameField;
    private JComboBox<String> typeCombo;
    private JTextField locationField;
    private JTextField landmarkField;
    private JTextField specialtiesField;
    private JComboBox<String> typeColorCombo;   // modern color dropdown
    private JTextField imagePathField;
    private JTextArea descriptionArea;
    private JTextField filterField;

    // For editing
    private Integer selectedStoreId = null;

    public AdminStoresPanel() {
        setLayout(new BorderLayout(15, 15));
        setOpaque(false);
        setBorder(new EmptyBorder(20, 25, 20, 25));
        setBackground(BG_LIGHT);

        add(createHeader(), BorderLayout.NORTH);
        add(createCenter(), BorderLayout.CENTER);
        add(createActionsBar(), BorderLayout.SOUTH);

        loadStores();
    }

    // ============================================================
    //  HEADER
    // ============================================================

    private JComponent createHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Bookstores");
        title.setFont(new Font("SansSerif", Font.BOLD, 24));
        title.setForeground(TEXT_DARK);

        JLabel subtitle = new JLabel("View and manage all partner bookstores in the directory.");
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 13));
        subtitle.setForeground(TEXT_MUTED);

        left.add(title);
        left.add(Box.createVerticalStrut(4));
        left.add(subtitle);

        // Right: search/filter
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);

        filterField = new JTextField("Search by name or location...");
        filterField.setPreferredSize(new Dimension(260, 34));
        styleSearchField(filterField);

        JButton clearFilterBtn = createPillButton("Clear", WARNING_AMBER, true);
        clearFilterBtn.addActionListener(e -> {
            filterField.setText("");
            applyFilter("");
        });

        filterField.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override public void focusGained(java.awt.event.FocusEvent e) {
                if ("Search by name or location...".equals(filterField.getText())) {
                    filterField.setText("");
                    filterField.setForeground(TEXT_DARK);
                }
            }
            @Override public void focusLost(java.awt.event.FocusEvent e) {
                if (filterField.getText().trim().isEmpty()) {
                    filterField.setText("Search by name or location...");
                    filterField.setForeground(TEXT_MUTED);
                    applyFilter("");
                }
            }
        });
        filterField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            private void changed() {
                String text = filterField.getText();
                if ("Search by name or location...".equals(text)) {
                    applyFilter("");
                } else {
                    applyFilter(text);
                }
            }
            public void insertUpdate(javax.swing.event.DocumentEvent e) { changed(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { changed(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { changed(); }
        });

        right.add(filterField);
        right.add(clearFilterBtn);

        header.add(left, BorderLayout.WEST);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private void styleSearchField(JTextField field) {
        field.setFont(new Font("SansSerif", Font.PLAIN, 13));
        field.setForeground(TEXT_MUTED);
        field.setBackground(CARD_WHITE);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_LIGHT),
                new EmptyBorder(6, 10, 6, 10)
        ));
    }

    private void applyFilter(String text) {
        TableRowSorter<TableModel> sorter = new TableRowSorter<>(storesModel);
        storesTable.setRowSorter(sorter);
        if (text == null || text.isBlank()) {
            sorter.setRowFilter(null);
        } else {
            sorter.setRowFilter(RowFilter.regexFilter("(?i)" + text.trim(), 1, 3)); // name or location
        }
    }

    // ============================================================
    //  CENTER (TABLE + FORM)
    // ============================================================

    private JComponent createCenter() {
        JPanel center = new JPanel(new BorderLayout(15, 15));
        center.setOpaque(false);

        // Table
        storesModel = new DefaultTableModel(
                new Object[]{"ID", "Name", "Type", "Location", "Landmark"},
                0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        storesTable = new JTable(storesModel);
        storesTable.setRowHeight(28);
        storesTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        storesTable.getTableHeader().setReorderingAllowed(false);

        styleTable(storesTable);

        // when row selected, load into form
        storesTable.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            int viewRow = storesTable.getSelectedRow();
            if (viewRow == -1) {
                selectedStoreId = null;
                clearForm();
                return;
            }
            int modelRow = storesTable.convertRowIndexToModel(viewRow);

            selectedStoreId = (Integer) storesModel.getValueAt(modelRow, 0);
            String name     = (String) storesModel.getValueAt(modelRow, 1);
            String type     = (String) storesModel.getValueAt(modelRow, 2);
            String location = (String) storesModel.getValueAt(modelRow, 3);
            String landmark = (String) storesModel.getValueAt(modelRow, 4);

            nameField.setText(name);
            typeCombo.setSelectedItem(type);
            locationField.setText(location);
            landmarkField.setText(landmark);

            // Load specialties, description, type_color, image_path from DB (no strict requirement)
            loadExtraStoreFields(selectedStoreId);
        });

        JScrollPane tableScroll = new JScrollPane(storesTable);
        tableScroll.getViewport().setBackground(Color.WHITE);
        tableScroll.setBorder(BorderFactory.createEmptyBorder());
        // modern scrollbars
        if (tableScroll.getVerticalScrollBar() != null) {
            tableScroll.getVerticalScrollBar().setUI(new ModernScrollBarUI());
        }
        if (tableScroll.getHorizontalScrollBar() != null) {
            tableScroll.getHorizontalScrollBar().setUI(new ModernScrollBarUI());
        }

        JPanel tableCard = new ModernCard();
        tableCard.setLayout(new BorderLayout());
        JLabel tableTitle = new JLabel("Stores Overview");
        tableTitle.setFont(new Font("SansSerif", Font.BOLD, 15));
        tableTitle.setForeground(TEXT_DARK);
        tableTitle.setBorder(new EmptyBorder(0, 0, 10, 0));

        tableCard.add(tableTitle, BorderLayout.NORTH);
        tableCard.add(tableScroll, BorderLayout.CENTER);

        center.add(tableCard, BorderLayout.CENTER);
        center.add(createFormCard(), BorderLayout.EAST);

        return center;
    }

    private JPanel createFormCard() {
        JPanel formCard = new ModernCard();
        formCard.setLayout(new BorderLayout());
        formCard.setPreferredSize(new Dimension(330, 0));

        JPanel inner = new JPanel();
        inner.setOpaque(false);
        inner.setLayout(new BoxLayout(inner, BoxLayout.Y_AXIS));

        JLabel formTitle = new JLabel("Store Details");
        formTitle.setFont(new Font("SansSerif", Font.BOLD, 16));
        formTitle.setForeground(TEXT_DARK);
        formTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        nameField       = new JTextField();

        // Type dropdown (modern minimalist)
        typeCombo       = new JComboBox<>(new String[]{"CHAIN", "INDEPENDENT"});
        styleModernCombo(typeCombo, "Select type...");

        locationField   = new JTextField();
        landmarkField   = new JTextField();
        specialtiesField= new JTextField();

        // Type color dropdown (from provided palette)
        String[] colors = {
                "#0D6EFD", "#0054D2", "#1D4ED8", "#2563EB", "#3B82F6", "#60A5FA", "#93C5FD", "#A7C7E7",
                "#1E293B", "#0F172A", "#334155", "#475569", "#64748B", "#94A3B8",
                "#14B8A6", "#0D9488", "#99F6E4",
                "#6366F1", "#4F46E5", "#C7D2FE",
                "#F43F5E", "#FB7185", "#FECDD3",
                "#F59E0B", "#FBBF24", "#FDE68A",
                "#10B981", "#34D399", "#6EE7B7",
                "#111827", "#1F2937", "#E5E7EB", "#F3F4F6", "#F9FAFB",
                "#FFFFFF", "#000000", "#333333"
        };
        typeColorCombo  = new JComboBox<>(colors);
        styleModernColorCombo(typeColorCombo, "Select type color...");

        imagePathField  = new JTextField("/login_panels/example.jpg");
        descriptionArea = new JTextArea(3, 20);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);

        inner.add(formTitle);
        inner.add(Box.createVerticalStrut(10));
        inner.add(labeledField("Name", nameField));
        inner.add(Box.createVerticalStrut(8));
        inner.add(labeledField("Type", typeCombo));
        inner.add(Box.createVerticalStrut(8));
        inner.add(labeledField("Location", locationField));
        inner.add(Box.createVerticalStrut(8));
        inner.add(labeledField("Landmark", landmarkField));
        inner.add(Box.createVerticalStrut(8));
        inner.add(labeledField("Specialties", specialtiesField));
        inner.add(Box.createVerticalStrut(8));
        inner.add(labeledField("Type Color", typeColorCombo));
        inner.add(Box.createVerticalStrut(8));
        inner.add(labeledField("Image Path", imagePathField));
        inner.add(Box.createVerticalStrut(8));

        JLabel descLabel = new JLabel("Description");
        descLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        descLabel.setForeground(TEXT_MUTED);
        descLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JScrollPane descScroll = new JScrollPane(descriptionArea);
        descScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        descScroll.setBorder(BorderFactory.createLineBorder(BORDER_LIGHT));
        if (descScroll.getVerticalScrollBar() != null) {
            descScroll.getVerticalScrollBar().setUI(new ModernScrollBarUI());
        }
        if (descScroll.getHorizontalScrollBar() != null) {
            descScroll.getHorizontalScrollBar().setUI(new ModernScrollBarUI());
        }

        inner.add(descLabel);
        inner.add(Box.createVerticalStrut(4));
        inner.add(descScroll);
        inner.add(Box.createVerticalGlue());

        formCard.add(inner, BorderLayout.CENTER);
        return formCard;
    }

    private JPanel labeledField(String label, JComponent field) {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        JLabel l = new JLabel(label);
        l.setFont(new Font("SansSerif", Font.BOLD, 12));
        l.setForeground(TEXT_MUTED);

        if (field instanceof JTextField || field instanceof JComboBox) {
            field.setAlignmentX(Component.LEFT_ALIGNMENT);
            field.setPreferredSize(new Dimension(Short.MAX_VALUE, 30));
            field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
            field.setMinimumSize(new Dimension(0, 30));
            field.setFont(new Font("SansSerif", Font.PLAIN, 13));
            if (field instanceof JTextField tf) {
                tf.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(BORDER_LIGHT),
                        new EmptyBorder(6, 10, 6, 10)
                ));
            }
        }

        panel.add(l);
        panel.add(Box.createVerticalStrut(3));
        panel.add(field);
        return panel;
    }

    private void styleTable(JTable table) {
        table.setFont(new Font("SansSerif", Font.PLAIN, 13));
        table.setForeground(TEXT_DARK);
        table.setBackground(CARD_WHITE);
        table.setFillsViewportHeight(true);
        table.setRowHeight(26);
        table.setShowHorizontalLines(false);
        table.setShowVerticalLines(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setSelectionBackground(PRIMARY_BLUE_SOFT);
        table.setSelectionForeground(TEXT_DARK);

        JTableHeader header = table.getTableHeader();
        header.setFont(new Font("SansSerif", Font.BOLD, 12));
        header.setForeground(TEXT_MUTED);
        header.setBackground(new Color(248, 250, 252));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_LIGHT));
    }

    // ============================================================
    //  MODERN MINIMALIST COMBOBOXES
    // ============================================================

    private void styleModernCombo(JComboBox<?> combo, String placeholder) {
        combo.setFont(new Font("SansSerif", Font.PLAIN, 13));
        combo.setBackground(CARD_WHITE);
        combo.setForeground(TEXT_DARK);
        combo.setFocusable(false);
        combo.setOpaque(false);
        combo.setBorder(new RoundedBorder(BORDER_LIGHT, 10));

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
                        g2.setColor(new Color(148, 163, 184));
                        g2.drawLine(x, y, x + size / 2, y + size / 2);
                        g2.drawLine(x + size / 2, y + size / 2, x + size, y);
                        g2.dispose();
                    }
                };
                button.setBorder(BorderFactory.createEmptyBorder());
                button.setContentAreaFilled(false);
                button.setFocusPainted(false);
                return button;
            }

            @Override
            public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(CARD_WHITE);
                g2.fillRoundRect(bounds.x, bounds.y, bounds.width, bounds.height, 10, 10);
                g2.dispose();
            }
        });

        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                    JList<?> list, Object value, int index,
                    boolean isSelected, boolean cellHasFocus) {

                JLabel lbl = (JLabel) super.getListCellRendererComponent(
                        list, value, index, isSelected, cellHasFocus);

                lbl.setFont(new Font("SansSerif", Font.PLAIN, 13));
                lbl.setBorder(new EmptyBorder(3, 10, 3, 10));

                boolean isPlaceholder = (placeholder != null &&
                        index == -1 && combo.getSelectedIndex() == -1);

                if (isPlaceholder) {
                    lbl.setText(placeholder);
                    lbl.setForeground(TEXT_MUTED);
                } else {
                    lbl.setForeground(TEXT_DARK);
                }

                if (isSelected && index >= 0) {
                    lbl.setBackground(PRIMARY_BLUE_SOFT);
                    lbl.setForeground(TEXT_DARK);
                } else if (index >= 0) {
                    lbl.setBackground(Color.WHITE);
                }

                return lbl;
            }
        });

        // apply modern scrollbar to popup list
        combo.addPopupMenuListener(new javax.swing.event.PopupMenuListener() {
            @Override public void popupMenuWillBecomeVisible(javax.swing.event.PopupMenuEvent e) {
                Object comp = combo.getUI().getAccessibleChild(combo, 0);
                if (comp instanceof JPopupMenu popup) {
                    JScrollPane scroll = findScrollPane(popup);
                    if (scroll != null) {
                        if (scroll.getVerticalScrollBar() != null) {
                            scroll.getVerticalScrollBar().setUI(new ModernScrollBarUI());
                        }
                        if (scroll.getHorizontalScrollBar() != null) {
                            scroll.getHorizontalScrollBar().setUI(new ModernScrollBarUI());
                        }
                    }
                }
            }
            @Override public void popupMenuWillBecomeInvisible(javax.swing.event.PopupMenuEvent e) {}
            @Override public void popupMenuCanceled(javax.swing.event.PopupMenuEvent e) {}
        });
    }

    // Color combo: shows a small color chip + hex text
    private void styleModernColorCombo(JComboBox<String> combo, String placeholder) {
        styleModernCombo(combo, placeholder);

        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                    JList<?> list, Object value, int index,
                    boolean isSelected, boolean cellHasFocus) {

                JLabel lbl = (JLabel) super.getListCellRendererComponent(
                        list, value, index, isSelected, cellHasFocus);

                lbl.setFont(new Font("SansSerif", Font.PLAIN, 13));
                lbl.setBorder(new EmptyBorder(3, 10, 3, 10));

                boolean isPlaceholder = (placeholder != null &&
                        index == -1 && combo.getSelectedIndex() == -1);

                if (isPlaceholder) {
                    lbl.setText(placeholder);
                    lbl.setForeground(TEXT_MUTED);
                    lbl.setIcon(null);
                } else {
                    String hex = value != null ? value.toString() : "";
                    lbl.setText(hex);
                    lbl.setForeground(TEXT_DARK);
                    lbl.setIcon(new ColorIcon(hex, 16, 10, BORDER_LIGHT));
                }

                if (isSelected && index >= 0) {
                    lbl.setBackground(PRIMARY_BLUE_SOFT);
                    lbl.setForeground(TEXT_DARK);
                } else if (index >= 0) {
                    lbl.setBackground(Color.WHITE);
                }

                return lbl;
            }
        });
    }

    private JScrollPane findScrollPane(Container c) {
        for (Component child : c.getComponents()) {
            if (child instanceof JScrollPane sp) {
                return sp;
            } else if (child instanceof Container cc) {
                JScrollPane result = findScrollPane(cc);
                if (result != null) return result;
            }
        }
        return null;
    }

    // Rounded border for combos
    private static class RoundedBorder implements javax.swing.border.Border {
        private final Color color;
        private final int arc;

        RoundedBorder(Color color, int arc) {
            this.color = color;
            this.arc = arc;
        }

        @Override
        public Insets getBorderInsets(Component c) {
            return new Insets(4, 8, 4, 8);
        }

        @Override
        public boolean isBorderOpaque() {
            return false;
        }

        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.drawRoundRect(x, y, width - 1, height - 1, arc, arc);
            g2.dispose();
        }
    }

    // small color square icon for color dropdown
    private static class ColorIcon implements Icon {
        private final Color color;
        private final int width;
        private final int height;
        private final Color borderColor;

        ColorIcon(String hex, int width, int height, Color borderColor) {
            Color c;
            try {
                c = Color.decode(hex);
            } catch (Exception e) {
                c = Color.LIGHT_GRAY;
            }
            this.color = c;
            this.width = width;
            this.height = height;
            this.borderColor = borderColor;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.fillRoundRect(x, y, width, height, 6, 6);
            g2.setColor(borderColor);
            g2.drawRoundRect(x, y, width, height, 6, 6);
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return width;
        }

        @Override
        public int getIconHeight() {
            return height;
        }
    }

    // Simple card with soft shadow
    private static class ModernCard extends JPanel {
        ModernCard() {
            setOpaque(false);
            setBorder(new EmptyBorder(16, 18, 18, 18));
        }
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(15, 23, 42, 15));
            g2.fillRoundRect(2, 4, getWidth() - 4, getHeight() - 4, 14, 14);
            g2.setColor(Color.WHITE);
            g2.fillRoundRect(0, 0, getWidth() - 4, getHeight() - 4, 14, 14);
            g2.dispose();
        }
    }

    // ============================================================
    //  BOTTOM ACTION BAR
    // ============================================================

    private JPanel createActionsBar() {
        JPanel actions = new JPanel(new BorderLayout());
        actions.setOpaque(false);
        actions.setBorder(new EmptyBorder(8, 0, 0, 0));

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        right.setOpaque(false);

        JButton addBtn    = createPillButton("Add Store", PRIMARY_BLUE, false);
        JButton updateBtn = createPillButton("Update Selected", PRIMARY_BLUE, true);
        JButton deleteBtn = createPillButton("Delete Selected", DANGER_RED, false);

        addBtn.addActionListener(e -> addStore());
        updateBtn.addActionListener(e -> updateStore());
        deleteBtn.addActionListener(e -> deleteStore());

        right.add(addBtn);
        right.add(updateBtn);
        right.add(deleteBtn);

        actions.add(right, BorderLayout.EAST);
        return actions;
    }

    private JButton createPillButton(String text, Color color, boolean outline) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                Color base = outline ? new Color(color.getRed(), color.getGreen(), color.getBlue(), 26) : color;
                Color fill;
                if (getModel().isPressed()) fill = base.darker();
                else if (getModel().isRollover()) fill = base.brighter();
                else fill = base;

                g2.setColor(fill);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                if (outline) {
                    g2.setColor(color);
                    g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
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
        btn.setFocusPainted(false);
        btn.setContentAreaFilled(false);
        btn.setBorder(new EmptyBorder(6, 16, 6, 16));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    // ============================================================
    //  DB OPERATIONS
    // ============================================================

    public void loadStores() {
        storesModel.setRowCount(0);

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection con = DriverManager.getConnection(
                    "jdbc:mysql://localhost:3306/java_users_db", "root", "");

            String sql = "SELECT id, name, type, location, landmark FROM bookstores ORDER BY id ASC";
            PreparedStatement pst = con.prepareStatement(sql);
            ResultSet rs = pst.executeQuery();

            while (rs.next()) {
                storesModel.addRow(new Object[]{
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getString("type"),
                        rs.getString("location"),
                        rs.getString("landmark")
                });
            }

            rs.close();
            pst.close();
            con.close();
        } catch (Exception e) {
            e.printStackTrace();
            ModernDialog.showError(this,
                    "Error loading bookstores: " + e.getMessage(),
                    "Error");
        }
    }

    private void addStore() {
        String name        = nameField.getText().trim();
        String type        = (String) typeCombo.getSelectedItem();
        String location    = locationField.getText().trim();
        String landmark    = landmarkField.getText().trim();
        String desc        = descriptionArea.getText().trim();
        String specialties = specialtiesField.getText().trim();
        String typeColor   = (String) typeColorCombo.getSelectedItem();
        String imagePath   = imagePathField.getText().trim();

        // keep add strict if you want, or relax — here we keep minimal rules
        if (name.isEmpty()) {
            ModernDialog.showWarning(this, "Name is required.", "Validation");
            return;
        }
        if (location.isEmpty()) {
            ModernDialog.showWarning(this, "Location is required.", "Validation");
            return;
        }

        if (typeColor != null && (!typeColor.startsWith("#") || typeColor.length() != 7)) {
            ModernDialog.showWarning(this,
                    "Type color must be in format #RRGGBB.",
                    "Validation");
            return;
        }

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection con = DriverManager.getConnection(
                    "jdbc:mysql://localhost:3306/java_users_db", "root", "");

            String sql = "INSERT INTO bookstores " +
                    "(name, type, location, landmark, description, specialties, type_color, image_path) " +
                    "VALUES (?,?,?,?,?,?,?,?)";
            PreparedStatement pst = con.prepareStatement(sql);
            pst.setString(1, name);
            pst.setString(2, type);          // may be null
            pst.setString(3, location);
            pst.setString(4, landmark);
            pst.setString(5, desc);
            pst.setString(6, specialties);
            pst.setString(7, typeColor);
            pst.setString(8, imagePath.isEmpty() ? null : imagePath);

            pst.executeUpdate();
            pst.close();
            con.close();

            ModernDialog.showSuccess(this,
                    "Bookstore added successfully.",
                    "Store Created");

            clearForm();
            loadStores();

        } catch (Exception e) {
            e.printStackTrace();
            ModernDialog.showError(this,
                    "Error adding bookstore: " + e.getMessage(),
                    "Error");
        }
    }

    private void updateStore() {
        if (selectedStoreId == null) {
            ModernDialog.showInfo(this,
                    "Select a store from the table to update.",
                    "No Selection");
            return;
        }

        String name        = nameField.getText().trim();
        String type        = (String) typeCombo.getSelectedItem();
        String location    = locationField.getText().trim();
        String landmark    = landmarkField.getText().trim();
        String desc        = descriptionArea.getText().trim();
        String specialties = specialtiesField.getText().trim();
        String typeColor   = (String) typeColorCombo.getSelectedItem();
        String imagePath   = imagePathField.getText().trim();

        // Very relaxed rules (like books update)
        if (name.isEmpty()) {
            ModernDialog.showWarning(this,
                    "Name is required.",
                    "Validation");
            return;
        }
        if (location.isEmpty()) {
            ModernDialog.showWarning(this,
                    "Location is required.",
                    "Validation");
            return;
        }

        if (typeColor != null && (!typeColor.startsWith("#") || typeColor.length() != 7)) {
            ModernDialog.showWarning(this,
                    "Type color must be in format #RRGGBB.",
                    "Validation");
            return;
        }

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection con = DriverManager.getConnection(
                    "jdbc:mysql://localhost:3306/java_users_db", "root", "");

            String sql = "UPDATE bookstores SET " +
                    "name=?, type=?, location=?, landmark=?, description=?, " +
                    "specialties=?, type_color=?, image_path=? " +
                    "WHERE id=?";
            PreparedStatement pst = con.prepareStatement(sql);
            pst.setString(1, name);
            pst.setString(2, type); // can be null
            pst.setString(3, location);
            pst.setString(4, landmark);
            pst.setString(5, desc);
            pst.setString(6, specialties);
            pst.setString(7, typeColor);
            pst.setString(8, imagePath.isEmpty() ? null : imagePath);
            pst.setInt(9, selectedStoreId);

            pst.executeUpdate();
            pst.close();
            con.close();

            ModernDialog.showSuccess(this,
                    "Bookstore updated successfully.",
                    "Store Updated");

            clearForm();
            loadStores();

        } catch (Exception e) {
            e.printStackTrace();
            ModernDialog.showError(this,
                    "Error updating bookstore: " + e.getMessage(),
                    "Error");
        }
    }

    private void loadExtraStoreFields(int storeId) {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection con = DriverManager.getConnection(
                    "jdbc:mysql://localhost:3306/java_users_db", "root", "");

            String sql = "SELECT description, specialties, type_color, image_path " +
                         "FROM bookstores WHERE id = ?";
            PreparedStatement pst = con.prepareStatement(sql);
            pst.setInt(1, storeId);
            ResultSet rs = pst.executeQuery();

            if (rs.next()) {
                String desc        = rs.getString("description");
                String specialties = rs.getString("specialties");
                String typeColor   = rs.getString("type_color");
                String imagePath   = rs.getString("image_path");

                descriptionArea.setText(desc != null ? desc : "");
                specialtiesField.setText(specialties != null ? specialties : "");

                if (typeColor != null) {
                    typeColorCombo.setSelectedItem(typeColor);
                } else {
                    typeColorCombo.setSelectedIndex(-1);
                }

                imagePathField.setText(imagePath != null ? imagePath : "");
            }

            rs.close();
            pst.close();
            con.close();
        } catch (Exception e) {
            // not critical, just log and keep going
            e.printStackTrace();
        }
    }

    private void clearForm() {
        nameField.setText("");
        typeCombo.setSelectedIndex(-1);
        locationField.setText("");
        landmarkField.setText("");
        specialtiesField.setText("");
        typeColorCombo.setSelectedIndex(-1);
        imagePathField.setText("/login_panels/example.jpg");
        descriptionArea.setText("");

        selectedStoreId = null;
        if (storesTable != null) {
            storesTable.clearSelection();
        }
    }

    private void deleteStore() {
        int row = storesTable.getSelectedRow();
        if (row == -1) {
            ModernDialog.showInfo(this,
                    "Select a store to delete.",
                    "No Selection");
            return;
        }

        int modelRow = storesTable.convertRowIndexToModel(row);
        int id = (Integer) storesModel.getValueAt(modelRow, 0);

        boolean confirm = ModernDialog.showConfirm(this,
                "Delete selected store (ID " + id + ")?\nAll its books will also be deleted.",
                "Confirm Delete");
        if (!confirm) return;

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection con = DriverManager.getConnection(
                    "jdbc:mysql://localhost:3306/java_users_db", "root", "");

            String sql = "DELETE FROM bookstores WHERE id=?";
            PreparedStatement pst = con.prepareStatement(sql);
            pst.setInt(1, id);
            pst.executeUpdate();

            pst.close();
            con.close();

            clearForm();
            loadStores();

        } catch (Exception e) {
            e.printStackTrace();
            ModernDialog.showError(this,
                    "Error deleting bookstore: " + e.getMessage(),
                    "Error");
        }
    }
}
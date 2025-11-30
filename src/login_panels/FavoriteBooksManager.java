package login_panels;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class FavoriteBooksManager {

    private static FavoriteBooksManager instance;

    private final int userId;
    private final List<FavoriteBook> favorites = new ArrayList<>();

    // --- Singleton per user ---
    public static synchronized void initForUser(int userId) {
        instance = new FavoriteBooksManager(userId);
    }

    public static synchronized FavoriteBooksManager getInstance() {
        if (instance == null) {
            throw new IllegalStateException("FavoriteBooksManager not initialized. Call initForUser(userId) after login.");
        }
        return instance;
    }

    private FavoriteBooksManager(int userId) {
        this.userId = userId;
        loadFromDatabase();
    }

    // --- DB connection helper ---
    private Connection getConnection() throws Exception {
        Class.forName("com.mysql.cj.jdbc.Driver");
        return DriverManager.getConnection(
                "jdbc:mysql://localhost:3306/java_users_db", "root", "");
    }

    // --- Load all favorites for this user ---
    private void loadFromDatabase() {
        favorites.clear();
        try (Connection con = getConnection()) {
            // UPDATED SQL: Now selecting book_id and store_id
            String sql = "SELECT book_id, store_id, title, author, genre " +
                         "FROM user_favorite_books " +
                         "WHERE user_id = ? " +
                         "ORDER BY created_at DESC";
            
            try (PreparedStatement pst = con.prepareStatement(sql)) {
                pst.setInt(1, userId);
                try (ResultSet rs = pst.executeQuery()) {
                    while (rs.next()) {
                        // 1. Get the IDs from the database
                        int bId = rs.getInt("book_id");
                        
                        // Handle store_id carefully because it can be null
                        Integer sId = (Integer) rs.getObject("store_id");
                        if (rs.wasNull()) sId = null;

                        String title = rs.getString("title");
                        String author = rs.getString("author");
                        String genre = rs.getString("genre");

                        // 2. CRITICAL FIX: Use the constructor that accepts IDs
                        FavoriteBook fb = new FavoriteBook(bId, sId, title, author, genre);
                        
                        favorites.add(fb);
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Error loading favorite books from DB: " + e.getMessage());
        }
    }

    // --- Public API ---
    public synchronized List<FavoriteBook> getFavorites() {
        return new ArrayList<>(favorites);
    }

    public synchronized boolean isFavorite(FavoriteBook book) {
        for (FavoriteBook fb : favorites) {
            // Optimized check: If both have IDs, match by ID
            if (fb.getBookId() != 0 && book.getBookId() != 0) {
                if (fb.getBookId() == book.getBookId()) return true;
            }
            
            // Fallback check: Match by Title+Author (for older data or robustness)
            if (fb.getTitle().equalsIgnoreCase(book.getTitle())
                    && fb.getAuthor().equalsIgnoreCase(book.getAuthor())) {
                return true;
            }
        }
        return false;
    }

    public synchronized void addFavorite(FavoriteBook book) {
        if (isFavorite(book)) {
            return;
        }
        favorites.add(book);
        saveToDatabase(book);
    }

    public synchronized void removeFavorite(FavoriteBook book) {
        // Remove from memory list based on ID or Title
        favorites.removeIf(fb -> {
            if (fb.getBookId() != 0 && book.getBookId() != 0) {
                return fb.getBookId() == book.getBookId();
            }
            return fb.getTitle().equalsIgnoreCase(book.getTitle());
        });
        
        deleteFromDatabase(book);
    }

    // --- DB writes ---
    private void saveToDatabase(FavoriteBook book) {
        try (Connection con = getConnection()) {
            // UPDATED SQL: Insert the IDs
            String sql = "INSERT INTO user_favorite_books (user_id, book_id, store_id, title, author, genre) " +
                         "VALUES (?,?,?,?,?,?)";
            try (PreparedStatement pst = con.prepareStatement(sql)) {
                pst.setInt(1, userId);
                pst.setInt(2, book.getBookId()); // Save the Book ID
                
                if (book.getStoreId() != null) {
                    pst.setInt(3, book.getStoreId());
                } else {
                    pst.setNull(3, Types.INTEGER);
                }
                
                pst.setString(4, book.getTitle());
                pst.setString(5, book.getAuthor());
                pst.setString(6, book.getGenre());
                pst.executeUpdate();
            }
        } catch (Exception e) {
            System.err.println("Error saving favorite book to DB: " + e.getMessage());
        }
    }

    private void deleteFromDatabase(FavoriteBook book) {
        try (Connection con = getConnection()) {
            // Better deletion logic: Delete by ID if we have it
            String sql;
            if (book.getBookId() != 0) {
                sql = "DELETE FROM user_favorite_books WHERE user_id = ? AND book_id = ?";
            } else {
                sql = "DELETE FROM user_favorite_books WHERE user_id = ? AND title = ? AND author = ?";
            }
            
            try (PreparedStatement pst = con.prepareStatement(sql)) {
                pst.setInt(1, userId);
                if (book.getBookId() != 0) {
                    pst.setInt(2, book.getBookId());
                } else {
                    pst.setString(2, book.getTitle());
                    pst.setString(3, book.getAuthor());
                }
                pst.executeUpdate();
            }
        } catch (Exception e) {
            System.err.println("Error deleting favorite book from DB: " + e.getMessage());
        }
    }
}
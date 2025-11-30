package login_panels;

public class FavoriteBook {
    // Keep these public so FavoriteBooksManager still works
    public String title;
    public String author;
    public String genre; // you were using this for selectedGenre / store info

    // NEW: IDs used only by UI (ProfilePanel / BookstoresPanel)
    private int bookId;          // 0 if unknown
    private Integer storeId;     // null if unknown

    // Existing constructor (DB‑backed favorites)
    public FavoriteBook(String title, String author, String genre) {
        this.title = title;
        this.author = author;
        this.genre = genre;
    }

    // NEW convenience constructor when we know ids
    public FavoriteBook(int bookId, Integer storeId, String title, String author, String genre) {
        this.title = title;
        this.author = author;
        this.genre = genre;
        this.bookId = bookId;
        this.storeId = storeId;
    }

    // NEW id getters
    public int getBookId() {
        return bookId;
    }

    public Integer getStoreId() {
        return storeId;
    }

    public void setBookId(int bookId) {
        this.bookId = bookId;
    }

    public void setStoreId(Integer storeId) {
        this.storeId = storeId;
    }

    // Existing/compatible getters
    public String getTitle() {
        return this.title != null ? this.title : "Unknown Title";
    }

    public String getAuthor() {
        return this.author != null ? this.author : "Unknown Author";
    }

    public String getStore() {
        // you used genre to store store-info; keep that behavior
        return this.genre != null ? this.genre : "";
    }

    public String getGenre() {
        return this.genre != null ? this.genre : "";
    }

    // Setter methods
    public void setTitle(String title) {
        this.title = title;
    }

    public void setAuthor(String author) {
        this.author = author;
    }

    public void setGenre(String genre) {
        this.genre = genre;
    }

    // For comparing books (used by FavoriteBooksManager)
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;

        FavoriteBook that = (FavoriteBook) obj;
        if (this.title == null || that.title == null) return false;
        if (this.author == null || that.author == null) return false;

        return this.title.equals(that.title) && this.author.equals(that.author);
    }

    @Override
    public int hashCode() {
        int result = title != null ? title.hashCode() : 0;
        result = 31 * result + (author != null ? author.hashCode() : 0);
        return result;
    }

    @Override
    public String toString() {
        String result = getTitle() + " by " + getAuthor();
        if (genre != null && !genre.isEmpty()) {
            result += " (" + genre + ")";
        }
        return result;
    }
}
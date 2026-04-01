package database;

import java.sql.*;

public class DatabaseManager {

    private static final String URL  = "jdbc:postgresql://localhost:5432/music_streaming";
    private static final String USER = "postgres";
    private static final String PASS = "parola_ta_aici"; // pune parola setata la instalare

    private Connection connection;

    public void connect() throws SQLException {
        connection = DriverManager.getConnection(URL, USER, PASS);
        System.out.println("Conectat la PostgreSQL!");
    }

    public void disconnect() throws SQLException {
        if (connection != null && !connection.isClosed()) {
            connection.close();
            System.out.println("Deconectat.");
        }
    }

    // -------------------------------------------------------
    // CITIRE: top piese globale
    // -------------------------------------------------------
    public void afiseazaTopPiese(int numar) throws SQLException {
        String sql = """
            SELECT p.titlu, u.nume AS artist, p.durata, p.ascultari_globale
            FROM piese p
            JOIN utilizatori u ON p.artist_id = u.id
            ORDER BY p.ascultari_globale DESC
            LIMIT ?
            """;
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, numar);
            ResultSet rs = stmt.executeQuery();
            System.out.println("\n*** TOP " + numar + " PIESE GLOBALE ***");
            int i = 1;
            while (rs.next()) {
                int durata = rs.getInt("durata");
                System.out.printf("%2d. %-30s | %-20s | %d:%02d | %d ascultari%n",
                        i++,
                        rs.getString("titlu"),
                        rs.getString("artist"),
                        durata / 60, durata % 60,
                        rs.getInt("ascultari_globale")
                );
            }
        }
    }

    // -------------------------------------------------------
    // SCRIERE: inregistreaza o ascultare
    // -------------------------------------------------------
    public void inregistreazaAscultare(String ascultatorId, String pieseId) throws SQLException {
        // Incrementeaza ascultarile globale
        String sqlGlobal = "UPDATE piese SET ascultari_globale = ascultari_globale + 1 WHERE id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sqlGlobal)) {
            stmt.setString(1, pieseId);
            stmt.executeUpdate();
        }

        // Adauga/actualizeaza istoricul ascultatorului
        String sqlIstoric = """
            INSERT INTO istoric_ascultari (ascultator_id, piesa_id, numar_ascultari)
            VALUES (?, ?, 1)
            ON CONFLICT (ascultator_id, piesa_id)
            DO UPDATE SET numar_ascultari = istoric_ascultari.numar_ascultari + 1
            """;
        try (PreparedStatement stmt = connection.prepareStatement(sqlIstoric)) {
            stmt.setString(1, ascultatorId);
            stmt.setString(2, pieseId);
            stmt.executeUpdate();
        }

        System.out.println("Ascultare inregistrata in DB: ascultator=" + ascultatorId + ", piesa=" + pieseId);
    }

    // -------------------------------------------------------
    // CITIRE: top artisti dupa streams
    // -------------------------------------------------------
    public void afiseazaTopArtisti(int numar) throws SQLException {
        String sql = """
            SELECT u.nume, a.gen, COALESCE(SUM(p.ascultari_globale), 0) AS total_streams
            FROM utilizatori u
            JOIN artisti a ON u.id = a.utilizator_id
            LEFT JOIN piese p ON u.id = p.artist_id
            GROUP BY u.id, u.nume, a.gen
            ORDER BY total_streams DESC
            LIMIT ?
            """;
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, numar);
            ResultSet rs = stmt.executeQuery();
            System.out.println("\n*** TOP " + numar + " ARTISTI ***");
            int i = 1;
            while (rs.next()) {
                System.out.printf("%d. %-20s | %-15s | %d streams%n",
                        i++,
                        rs.getString("nume"),
                        rs.getString("gen"),
                        rs.getInt("total_streams")
                );
            }
        }
    }
}

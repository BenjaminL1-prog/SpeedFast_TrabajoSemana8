package dao;

import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ConexionDBTest {

    @Test
    void exigeUsuarioYContrasena() {
        assertThrows(SQLException.class, () -> ConexionDB.cargarConfiguracion(Map.of()));
        assertThrows(SQLException.class, () -> ConexionDB.cargarConfiguracion(Map.of(
                "SPEEDFAST_DB_USER", "cuenta_prueba")));
    }

    @Test
    void utilizaUrlLocalPorDefectoYCredencialesExternas() throws SQLException {
        // Valores ficticios de prueba, no son credenciales de una base real.
        var config = ConexionDB.cargarConfiguracion(Map.of(
                "SPEEDFAST_DB_USER", "cuenta_prueba",
                "SPEEDFAST_DB_PASSWORD", "valor-de-prueba"));
        assertEquals("jdbc:mysql://localhost:3306/speedfast_db", config.url());
        assertEquals("cuenta_prueba", config.usuario());
        assertEquals("valor-de-prueba", config.contrasena());
        assertFalse(config.toString().contains(config.contrasena()));
    }

    @Test
    void permiteUrlAlternativaDeMySQL() throws SQLException {
        var config = ConexionDB.cargarConfiguracion(Map.of(
                "SPEEDFAST_DB_URL", "jdbc:mysql://localhost:3307/desarrollo",
                "SPEEDFAST_DB_USER", "cuenta_prueba",
                "SPEEDFAST_DB_PASSWORD", "valor-de-prueba"));
        assertEquals("jdbc:mysql://localhost:3307/desarrollo", config.url());
    }

    @Test
    void rechazaUrlNoSoportadaYValoresVacios() {
        assertThrows(SQLException.class, () -> ConexionDB.cargarConfiguracion(Map.of(
                "SPEEDFAST_DB_URL", "jdbc:postgresql://localhost/pruebas",
                "SPEEDFAST_DB_USER", "cuenta_prueba",
                "SPEEDFAST_DB_PASSWORD", "valor-de-prueba")));
        assertThrows(SQLException.class, () -> ConexionDB.cargarConfiguracion(Map.of(
                "SPEEDFAST_DB_USER", "cuenta_prueba", "SPEEDFAST_DB_PASSWORD", " ")));
    }
}

package dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Map;

/** Abre conexiones JDBC sin almacenar credenciales en el código fuente. */
public final class ConexionDB {

    private static final String URL_LOCAL = "jdbc:mysql://localhost:3306/speedfast_db";

    private ConexionDB() {
    }

    public static Connection conectar() throws SQLException {
        Configuracion config = cargarConfiguracion(System.getenv());
        return DriverManager.getConnection(config.url(), config.usuario(), config.contrasena());
    }

    static Configuracion cargarConfiguracion(Map<String, String> entorno) throws SQLException {
        String url = entorno.getOrDefault("SPEEDFAST_DB_URL", URL_LOCAL);
        if (url.isBlank() || !url.startsWith("jdbc:mysql://")) {
            throw new SQLException("SPEEDFAST_DB_URL debe ser una URL JDBC de MySQL válida.");
        }

        String usuario = variableObligatoria(entorno, "SPEEDFAST_DB_USER");
        String contrasena = variableObligatoria(entorno, "SPEEDFAST_DB_PASSWORD");
        return new Configuracion(url, usuario, contrasena);
    }

    private static String variableObligatoria(Map<String, String> entorno, String nombre)
            throws SQLException {
        String valor = entorno.get(nombre);
        if (valor == null || valor.isBlank()) {
            throw new SQLException("Falta la variable de entorno " + nombre + ".");
        }
        return valor;
    }

    // Evitar que el toString generado por record muestre una contraseña.
    record Configuracion(String url, String usuario, String contrasena) {
        @Override
        public String toString() {
            return "Configuracion[credenciales ocultas]";
        }
    }
}

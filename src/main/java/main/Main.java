package main;

import dao.ConexionDB;
import view.VentanaPrincipal;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.sql.Connection;
import java.sql.SQLException;

public class Main {

    public static void main(String[] args) {
        // Comprobar la conexión antes de abrir las ventanas de gestión.
        try (Connection conexion = ConexionDB.conectar()) {
            // La conexión se cierra; cada DAO abrirá la suya cuando la necesite.
        } catch (SQLException e) {
            String mensaje = "No se pudo conectar a MySQL.\n"
                    + "Revisa que el servidor esté activo y que las variables "
                    + "SPEEDFAST_DB_URL, SPEEDFAST_DB_USER y SPEEDFAST_DB_PASSWORD estén configuradas.";
            System.err.println(mensaje.replace('\n', ' '));
            if (!java.awt.GraphicsEnvironment.isHeadless()) {
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(
                        null, mensaje, "Configuración de SpeedFast", JOptionPane.ERROR_MESSAGE));
            }
            return;
        }

        SwingUtilities.invokeLater(() -> {
            VentanaPrincipal ventana = new VentanaPrincipal();
            ventana.setVisible(true);
        });
    }
}

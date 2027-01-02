package view;

import controller.ControladorPedidos;
import dao.PedidoDAO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.HashSet;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "SPEEDFAST_GUI_TEST", matches = "true")
class InterfazIT {
    @Test
    @Timeout(60)
    void abreVentanasConDatosDeDemostracion() throws Exception {
        assertFalse(GraphicsEnvironment.isHeadless());
        assertTrue(new PedidoDAO().readAll().stream().anyMatch(p ->
                "Dirección ficticia A".equals(p.getDireccionEntrega())),
                "Los datos demo deben conservar los acentos UTF-8");
        ControladorPedidos controlador = new ControladorPedidos();
        revisar("menu", () -> new VentanaPrincipal(controlador));
        revisar("registro", () -> new VentanaRegistroPedido(controlador));
        revisar("listado", () -> new VentanaListaPedidos(controlador));
        revisar("pedidos", () -> new VentanaGestionPedidos());
        revisar("repartidores", () -> new VentanaGestionRepartidores());
        revisar("entregas", () -> new VentanaGestionEntregas());
    }

    private void revisar(String nombre, Supplier<JFrame> crear) throws Exception {
        AtomicReference<JFrame> referencia = new AtomicReference<>();
        try {
            SwingUtilities.invokeAndWait(() -> {
                JFrame ventana = crear.get();
                referencia.set(ventana);
                ventana.setLocationRelativeTo(null);
                ventana.setVisible(true);
                assertTrue(ventana.isShowing(), nombre);
                assertTrue(ventana.getContentPane().getComponentCount() > 0, nombre);
            });
            Robot robot = new Robot();
            robot.waitForIdle();
            robot.delay(250);
            AtomicReference<Rectangle> bounds = new AtomicReference<>();
            SwingUtilities.invokeAndWait(() -> bounds.set(referencia.get().getBounds()));
            BufferedImage captura = robot.createScreenCapture(bounds.get());
            HashSet<Integer> colores = new HashSet<>();
            for (int y = 0; y < captura.getHeight(); y += 5) {
                for (int x = 0; x < captura.getWidth(); x += 5) colores.add(captura.getRGB(x, y));
            }
            assertTrue(colores.size() > 5, "Ventana vacía: " + nombre);
            Path salida = Path.of("target", "gui-capturas", nombre + ".png");
            Files.createDirectories(salida.getParent());
            assertTrue(ImageIO.write(captura, "png", salida.toFile()));
            System.out.println("GUI_OK: " + nombre);
        } finally {
            if (referencia.get() != null) SwingUtilities.invokeAndWait(() -> referencia.get().dispose());
        }
    }
}

package dao;

import model.Entrega;
import model.EstadoPedido;
import model.Pedido;
import model.PedidoComida;
import model.Repartidor;
import model.ZonaDeCarga;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** Pruebas de integración para una instancia MySQL aislada de desarrollo. */
class PersistenciaIT {

    @BeforeAll
    static void verificarEntornoAislado() throws Exception {
        assertEquals("true", System.getenv("SPEEDFAST_INTEGRATION_TEST"),
                "Las pruebas de integración solo deben ejecutarse en una base de pruebas aislada.");
        try (Connection conexion = ConexionDB.conectar()) {
            assertTrue(conexion.isValid(5));
        }
    }

    @Test
    void creaConsultaActualizaYEliminaLasTresEntidades() {
        String etiqueta = "IT-" + UUID.randomUUID();
        RepartidorDAO repartidorDAO = new RepartidorDAO();
        PedidoDAO pedidoDAO = new PedidoDAO();
        EntregaDAO entregaDAO = new EntregaDAO();

        Repartidor repartidor = new Repartidor(etiqueta, new ZonaDeCarga());
        Pedido pedido = new PedidoComida(0, etiqueta, 0);
        Entrega entrega = null;

        try {
            assertTrue(repartidorDAO.create(repartidor), "Crear repartidor");
            assertTrue(repartidor.getId() > 0);
            assertTrue(repartidorDAO.readAll().stream().anyMatch(r ->
                    r.getId() == repartidor.getId() && etiqueta.equals(r.getNombre())));

            repartidor.setNombre(etiqueta + "-editado");
            assertTrue(repartidorDAO.update(repartidor), "Actualizar repartidor");
            assertTrue(repartidorDAO.readAll().stream().anyMatch(r ->
                    r.getId() == repartidor.getId() && repartidor.getNombre().equals(r.getNombre())));

            assertTrue(pedidoDAO.create(pedido), "Crear pedido");
            assertTrue(pedido.getIdPedido() > 0);
            assertTrue(pedidoDAO.readAll().stream().anyMatch(p ->
                    p.getIdPedido() == pedido.getIdPedido() && p instanceof PedidoComida
                            && p.getEstado() == EstadoPedido.PENDIENTE));

            pedido.setDireccionEntrega(etiqueta + "-editado");
            pedido.setEstado(EstadoPedido.EN_REPARTO);
            assertTrue(pedidoDAO.update(pedido), "Actualizar pedido");
            assertTrue(pedidoDAO.readAll().stream().anyMatch(p ->
                    p.getIdPedido() == pedido.getIdPedido()
                            && pedido.getDireccionEntrega().equals(p.getDireccionEntrega())
                            && p.getEstado() == EstadoPedido.EN_REPARTO));

            LocalDate fecha = LocalDate.of(2026, 1, 1);
            LocalTime hora = LocalTime.of(12, 0);
            entrega = new Entrega(pedido.getIdPedido(), repartidor.getId(), fecha, hora);
            assertTrue(entregaDAO.create(entrega), "Crear entrega");
            assertTrue(entrega.getId() > 0);
            final int idEntrega = entrega.getId();
            assertTrue(entregaDAO.readAll().stream().anyMatch(e -> e.getId() == idEntrega
                    && e.getFecha().equals(fecha) && e.getHora().equals(hora)
                    && e.getIdPedido() == pedido.getIdPedido()
                    && e.getIdRepartidor() == repartidor.getId()));

            LocalTime horaEditada = LocalTime.of(13, 30);
            entrega.setHora(horaEditada);
            assertTrue(entregaDAO.update(entrega), "Actualizar entrega");
            assertTrue(entregaDAO.readAll().stream().anyMatch(e ->
                    e.getId() == idEntrega && e.getHora().equals(horaEditada)));

            assertTrue(pedidoDAO.actualizarEstado(pedido.getIdPedido(), "ENTREGADO"));
            assertTrue(pedidoDAO.readAll().stream().anyMatch(p ->
                    p.getIdPedido() == pedido.getIdPedido() && p.getEstado() == EstadoPedido.ENTREGADO));

            // Liberar primero la dependencia entre las tres entidades.
            assertTrue(entregaDAO.delete(idEntrega), "Eliminar entrega");
            assertFalse(entregaDAO.readAll().stream().anyMatch(e -> e.getId() == idEntrega));
            entrega = null;

            int idPedido = pedido.getIdPedido();
            assertTrue(pedidoDAO.delete(idPedido), "Eliminar pedido");
            assertFalse(pedidoDAO.readAll().stream().anyMatch(p -> p.getIdPedido() == idPedido));
            pedido.setIdPedido(0);

            int idRepartidor = repartidor.getId();
            assertTrue(repartidorDAO.delete(idRepartidor), "Eliminar repartidor");
            assertFalse(repartidorDAO.readAll().stream().anyMatch(r -> r.getId() == idRepartidor));
            repartidor.setId(0);
        } finally {
            // Limpiar solo los registros que esta prueba creó.
            if (entrega != null && entrega.getId() > 0) entregaDAO.delete(entrega.getId());
            if (pedido.getIdPedido() > 0) pedidoDAO.delete(pedido.getIdPedido());
            if (repartidor.getId() > 0) repartidorDAO.delete(repartidor.getId());
        }
    }
}

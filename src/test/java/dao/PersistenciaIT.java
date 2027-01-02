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
import java.util.concurrent.*;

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
        Pedido pedido = new PedidoComida(0, etiqueta, 3.25);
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
                            && p.getEstado() == EstadoPedido.PENDIENTE && p.getDistanciaKm() == 3.25));

            pedido.setDireccionEntrega(etiqueta + "-editado");
            pedido.setDistanciaKm(7.80);
            assertTrue(pedidoDAO.update(pedido), "Actualizar pedido");
            assertTrue(pedidoDAO.readAll().stream().anyMatch(p ->
                    p.getIdPedido() == pedido.getIdPedido()
                            && pedido.getDireccionEntrega().equals(p.getDireccionEntrega())
                            && p.getEstado() == EstadoPedido.PENDIENTE && p.getDistanciaKm() == 7.80));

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

            assertFalse(pedidoDAO.update(pedido), "No se edita un pedido entregado");
            assertFalse(pedidoDAO.delete(pedido.getIdPedido()), "No se elimina un pedido entregado");
            assertTrue(pedidoDAO.readAll().stream().anyMatch(p ->
                    p.getIdPedido() == pedido.getIdPedido() && p.getEstado() == EstadoPedido.ENTREGADO));

            // Liberar primero la dependencia entre las tres entidades.
            assertTrue(entregaDAO.delete(idEntrega), "Eliminar entrega");
            assertFalse(entregaDAO.readAll().stream().anyMatch(e -> e.getId() == idEntrega));
            entrega = null;
            assertEquals(EstadoPedido.PENDIENTE, estado(pedido.getIdPedido()));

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

    @Test
    void revierteEstadoSiFallaLaEntrega() {
        Pedido pedido = new PedidoComida(0, "IT-" + UUID.randomUUID(), 4);
        PedidoDAO pedidos = new PedidoDAO();
        EntregaDAO entregas = new EntregaDAO();
        assertTrue(pedidos.create(pedido));
        try {
            // El repartidor no existe: la clave foránea rechaza el INSERT
            // después de que la transacción intenta actualizar el estado.
            Entrega invalida = nuevaEntrega(pedido.getIdPedido(), -1);
            assertFalse(entregas.create(invalida));
            assertEquals(0, invalida.getId());
            assertEquals(EstadoPedido.PENDIENTE, estado(pedido.getIdPedido()));
            assertTrue(entregas.readAll().stream().noneMatch(e -> e.getIdPedido() == pedido.getIdPedido()));
        } finally {
            limpiar(pedido, null);
        }
    }

    @Test
    void rechazaUnaSimulacionConDatosDesactualizados() {
        Pedido pedido = new PedidoComida(0, "IT-" + UUID.randomUUID(), 4);
        Repartidor repartidor = new Repartidor("IT-" + UUID.randomUUID(), new ZonaDeCarga());
        PedidoDAO pedidos = new PedidoDAO();
        try {
            assertTrue(pedidos.create(pedido));
            assertTrue(new RepartidorDAO().create(repartidor));
            Pedido original = pedidos.listarPendientes().stream()
                    .filter(p -> p.getIdPedido() == pedido.getIdPedido()).findFirst().orElseThrow();
            pedido.setDistanciaKm(5.5);
            assertTrue(pedidos.update(pedido));
            EntregaDAO entregas = new EntregaDAO();
            assertFalse(entregas.confirmarSimulacion(nuevaEntrega(pedido.getIdPedido(), repartidor.getId()), original));
            assertEquals(EstadoPedido.PENDIENTE, estado(pedido.getIdPedido()));
            assertTrue(entregas.confirmarSimulacion(nuevaEntrega(pedido.getIdPedido(), repartidor.getId()), pedido));
            assertEquals(EstadoPedido.ENTREGADO, estado(pedido.getIdPedido()));
        } catch (Exception e) {
            fail(e);
        } finally {
            limpiar(pedido, repartidor);
        }
    }

    @Test
    void dosConfirmacionesConcurrentesSoloProducenUnaEntrega() throws Exception {
        Pedido pedido = new PedidoComida(0, "IT-" + UUID.randomUUID(), 5);
        Repartidor repartidor = new Repartidor("IT-" + UUID.randomUUID(), new ZonaDeCarga());
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            assertTrue(new PedidoDAO().create(pedido));
            assertTrue(new RepartidorDAO().create(repartidor));
            CountDownLatch inicio = new CountDownLatch(1);
            Callable<Boolean> tarea = () -> {
                inicio.await();
                return new EntregaDAO().create(nuevaEntrega(pedido.getIdPedido(), repartidor.getId()));
            };
            Future<Boolean> a = executor.submit(tarea);
            Future<Boolean> b = executor.submit(tarea);
            inicio.countDown();
            assertNotEquals(a.get(10, TimeUnit.SECONDS), b.get(10, TimeUnit.SECONDS));
            assertEquals(1, new EntregaDAO().readAll().stream()
                    .filter(e -> e.getIdPedido() == pedido.getIdPedido()).count());
            assertEquals(EstadoPedido.ENTREGADO, estado(pedido.getIdPedido()));
        } finally {
            executor.shutdownNow();
            limpiar(pedido, repartidor);
        }
    }

    @Test
    void repartidorConfirmaEntregaDesdeLaCola() throws Exception {
        Pedido pedido = new PedidoComida(0, "IT-" + UUID.randomUUID(), 1.25);
        ZonaDeCarga zona = new ZonaDeCarga();
        Repartidor repartidor = new Repartidor("IT-" + UUID.randomUUID(), zona);
        ExecutorService executor = Executors.newSingleThreadExecutor();
        try {
            assertTrue(new PedidoDAO().create(pedido));
            assertTrue(new RepartidorDAO().create(repartidor));
            zona.agregarPedido(pedido);
            executor.submit(repartidor).get(10, TimeUnit.SECONDS);
            assertEquals(EstadoPedido.ENTREGADO, pedido.getEstado());
            assertEquals(EstadoPedido.ENTREGADO, estado(pedido.getIdPedido()));
            assertEquals(1, new EntregaDAO().readAll().stream()
                    .filter(e -> e.getIdPedido() == pedido.getIdPedido()).count());
        } finally {
            executor.shutdownNow();
            limpiar(pedido, repartidor);
        }
    }

    private Entrega nuevaEntrega(int pedido, int repartidor) {
        return new Entrega(pedido, repartidor, LocalDate.of(2026, 1, 1), LocalTime.NOON);
    }

    private EstadoPedido estado(int id) {
        return new PedidoDAO().readAll().stream().filter(p -> p.getIdPedido() == id)
                .findFirst().orElseThrow().getEstado();
    }

    private void limpiar(Pedido pedido, Repartidor repartidor) {
        if (pedido.getIdPedido() > 0) {
            EntregaDAO entregas = new EntregaDAO();
            for (Entrega entrega : entregas.readAll()) {
                if (entrega.getIdPedido() == pedido.getIdPedido()) entregas.delete(entrega.getId());
            }
            new PedidoDAO().delete(pedido.getIdPedido());
        }
        if (repartidor != null && repartidor.getId() > 0) new RepartidorDAO().delete(repartidor.getId());
    }
}

package model;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class ZonaDeCargaTest {

    @Test
    void retiraPedidoPendienteYActualizaEstado() {
        ZonaDeCarga zona = new ZonaDeCarga();
        Pedido pedido = new PedidoComida(1, "Demo", 2);
        zona.agregarPedido(pedido);
        assertSame(pedido, zona.retirarPedido());
        assertEquals(EstadoPedido.EN_REPARTO, pedido.getEstado());
        assertNull(zona.retirarPedido());
    }

    @Test
    void entregaCadaPedidoUnaSolaVezEnMemoria() throws Exception {
        ZonaDeCarga zona = new ZonaDeCarga();
        int cantidad = 24;
        for (int id = 1; id <= cantidad; id++) {
            zona.agregarPedido(new PedidoExpress(id, "Demo", 2));
        }

        Callable<List<Integer>> trabajador = () -> {
            List<Integer> retirados = new ArrayList<>();
            Pedido pedido;
            while ((pedido = zona.retirarPedido()) != null) {
                retirados.add(pedido.getIdPedido());
                assertEquals(EstadoPedido.EN_REPARTO, pedido.getEstado());
            }
            return retirados;
        };

        ExecutorService executor = Executors.newFixedThreadPool(4);
        try {
            List<Future<List<Integer>>> resultados = executor.invokeAll(
                    List.of(trabajador, trabajador, trabajador, trabajador), 5, TimeUnit.SECONDS);
            List<Integer> retirados = new ArrayList<>();
            for (Future<List<Integer>> resultado : resultados) {
                assertFalse(resultado.isCancelled(), "El trabajador excedió el tiempo de prueba");
                retirados.addAll(resultado.get());
            }
            Set<Integer> unicos = new HashSet<>(retirados);
            assertEquals(cantidad, retirados.size());
            assertEquals(cantidad, unicos.size());
            assertTrue(zona.getPedidos().isEmpty());
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void noRetiraUnPedidoQueYaFueEntregado() {
        ZonaDeCarga zona = new ZonaDeCarga();
        Pedido pedido = new PedidoComida(1, "Demo", 2);
        pedido.setEstado(EstadoPedido.ENTREGADO);
        zona.agregarPedido(pedido);
        assertNull(zona.retirarPedido());
    }
}

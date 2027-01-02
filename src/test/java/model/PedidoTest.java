package model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PedidoTest {

    @Test
    void calculaTiempoDeComida() {
        assertEquals(15, new PedidoComida(1, "Demo", 0).calcularTiempoEntrega());
        assertEquals(25, new PedidoComida(2, "Demo", 5).calcularTiempoEntrega());
    }

    @Test
    void calculaTiempoDeEncomienda() {
        assertEquals(20, new PedidoEncomienda(1, "Demo", 0).calcularTiempoEntrega());
        assertEquals(26, new PedidoEncomienda(2, "Demo", 4).calcularTiempoEntrega());
    }

    @Test
    void aplicaRecargoSoloPorEncimaDeCincoKilometros() {
        assertEquals(10, new PedidoExpress(1, "Demo", 5).calcularTiempoEntrega());
        assertEquals(15, new PedidoExpress(2, "Demo", 5.01).calcularTiempoEntrega());
    }

    @Test
    void nuevoPedidoComienzaPendiente() {
        assertEquals(EstadoPedido.PENDIENTE, new PedidoComida(1, "Demo", 1).getEstado());
    }

    @Test
    void rechazaDistanciasInvalidas() {
        for (double invalida : new double[]{-1, Double.NaN, Double.POSITIVE_INFINITY, 1.001, 10000000}) {
            assertThrows(IllegalArgumentException.class, () -> new PedidoComida(0, "Demo", invalida));
        }
        Pedido pedido = new PedidoComida(0, "Demo", 1.25);
        assertThrows(IllegalArgumentException.class, () -> pedido.setDistanciaKm(-2));
        assertEquals(1.25, pedido.getDistanciaKm());
    }
}

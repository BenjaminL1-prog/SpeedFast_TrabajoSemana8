package controller;

import dao.PedidoDAO;
import dao.RepartidorDAO;
import model.Pedido;
import model.PedidoComida;
import model.PedidoEncomienda;
import model.PedidoExpress;
import model.Repartidor;
import model.ZonaDeCarga;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ControladorPedidos {

    private final PedidoDAO pedidoDAO = new PedidoDAO();
    private final RepartidorDAO repartidorDAO = new RepartidorDAO();
    private ExecutorService executor;

    public enum ResultadoInicio {
        INICIADO, EN_CURSO, SIN_PEDIDOS, SIN_REPARTIDORES, ERROR_CONSULTA
    }

    public boolean agregarPedido(String direccion, String tipo, double distanciaKm) {
        if (direccion == null || direccion.isBlank() || tipo == null) return false;
        Pedido nuevoPedido = switch (tipo.toUpperCase(Locale.ROOT)) {
            case "COMIDA" -> new PedidoComida(0, direccion, distanciaKm);
            case "ENCOMIENDA" -> new PedidoEncomienda(0, direccion, distanciaKm);
            case "EXPRESS" -> new PedidoExpress(0, direccion, distanciaKm);
            default -> null;
        };
        return nuevoPedido != null && pedidoDAO.guardar(nuevoPedido);
    }

    public ArrayList<Pedido> listarPedidosDesdeDB() {
        return new ArrayList<>(pedidoDAO.listarTodos());
    }

    /** Cada lote obtiene datos frescos; no se permite lanzar otro lote en paralelo. */
    public synchronized ResultadoInicio iniciarEntregas() {
        if (executor != null && !executor.isTerminated()) {
            return ResultadoInicio.EN_CURSO;
        }
        List<Pedido> pendientes;
        List<Repartidor> repartidores;
        try {
            pendientes = pedidoDAO.listarPendientes();
            repartidores = repartidorDAO.listarDisponibles();
        } catch (SQLException e) {
            System.err.println("No se pudieron consultar los datos del reparto: " + e.getSQLState());
            return ResultadoInicio.ERROR_CONSULTA;
        }
        if (pendientes.isEmpty()) return ResultadoInicio.SIN_PEDIDOS;
        if (repartidores.isEmpty()) return ResultadoInicio.SIN_REPARTIDORES;

        ZonaDeCarga zona = new ZonaDeCarga();
        pendientes.forEach(zona::agregarPedido);
        executor = Executors.newFixedThreadPool(Math.min(repartidores.size(), pendientes.size()));
        for (Repartidor repartidor : repartidores) {
            repartidor.setZonaDeCarga(zona);
            executor.submit(repartidor);
        }
        executor.shutdown();
        return ResultadoInicio.INICIADO;
    }
}

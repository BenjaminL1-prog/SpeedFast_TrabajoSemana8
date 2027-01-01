package model;

import dao.EntregaDAO;

import java.time.LocalDate;
import java.time.LocalTime;

public class Repartidor implements Runnable {

    private int id;
    private String nombre;
    private ZonaDeCarga zonaDeCarga;

    public Repartidor(
            String nombre,
            ZonaDeCarga zonaDeCarga
    ) {

        this.nombre = nombre;
        this.zonaDeCarga = zonaDeCarga;
    }

    public Repartidor(
            int id,
            String nombre,
            ZonaDeCarga zonaDeCarga
    ) {

        this.id = id;
        this.nombre = nombre;
        this.zonaDeCarga = zonaDeCarga;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public ZonaDeCarga getZonaDeCarga() {
        return zonaDeCarga;
    }

    public void setZonaDeCarga(ZonaDeCarga zonaDeCarga) {
        this.zonaDeCarga = zonaDeCarga;
    }

    @Override
    public void run() {
        EntregaDAO entregaDAO = new EntregaDAO();
        while (!Thread.currentThread().isInterrupted()) {
            Pedido pedido = zonaDeCarga.retirarPedido();
            if (pedido == null) return;
            try {
                // Retardo de demostración: el tiempo estimado es informativo.
                Thread.sleep(2000);
                java.time.LocalDateTime ahora = java.time.LocalDateTime.now();
                Entrega entrega = new Entrega(pedido.getIdPedido(), id,
                        ahora.toLocalDate(), ahora.toLocalTime());
                if (entregaDAO.confirmarSimulacion(entrega, pedido)) {
                    pedido.setEstado(EstadoPedido.ENTREGADO);
                    System.out.println("Entrega confirmada del pedido #" + pedido.getIdPedido());
                } else {
                    // No reintentar indefinidamente. El siguiente lote consulta MySQL otra vez.
                    pedido.setEstado(EstadoPedido.PENDIENTE);
                    System.err.println("No se confirmó el pedido #" + pedido.getIdPedido());
                }
            } catch (InterruptedException e) {
                pedido.setEstado(EstadoPedido.PENDIENTE);
                Thread.currentThread().interrupt();
                return;
            }
        }
    }
}

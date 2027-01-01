package dao;

import model.Entrega;
import model.Pedido;
import model.PedidoComida;
import model.PedidoEncomienda;
import model.PedidoExpress;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class EntregaDAO {

    /**
     * Registra la entrega y actualiza el pedido en una sola transacción.
     * El UPDATE condicional bloquea la fila y evita completar dos veces el pedido.
     */
    public boolean create(Entrega entrega) {
        return confirmar(entrega, null);
    }

    public boolean confirmarSimulacion(Entrega entrega, Pedido original) {
        if (original == null || original.getIdPedido() != entrega.getIdPedido()) return false;
        return confirmar(entrega, original);
    }

    private boolean confirmar(Entrega entrega, Pedido original) {
        String estado = "UPDATE pedido SET estado = 'ENTREGADO' WHERE id = ? ";
        if (original == null) {
            estado += "AND estado IN ('PENDIENTE', 'EN_REPARTO')";
        } else {
            estado += "AND estado = 'PENDIENTE' AND BINARY direccion = BINARY ? AND tipo = ? AND distancia_km = ?";
        }
        String insertar = "INSERT INTO entrega (id_pedido, id_repartidor, fecha, hora) VALUES (?, ?, ?, ?)";
        try (Connection conexion = ConexionDB.conectar()) {
            conexion.setAutoCommit(false);
            try (PreparedStatement cambiarEstado = conexion.prepareStatement(estado);
                 PreparedStatement sentencia = conexion.prepareStatement(insertar, Statement.RETURN_GENERATED_KEYS)) {
                cambiarEstado.setInt(1, entrega.getIdPedido());
                if (original != null) {
                    String tipo = original instanceof PedidoComida ? "COMIDA"
                            : original instanceof PedidoEncomienda ? "ENCOMIENDA"
                            : original instanceof PedidoExpress ? "EXPRESS" : "";
                    cambiarEstado.setString(2, original.getDireccionEntrega());
                    cambiarEstado.setString(3, tipo);
                    cambiarEstado.setDouble(4, original.getDistanciaKm());
                }
                if (cambiarEstado.executeUpdate() != 1) {
                    conexion.rollback();
                    return false;
                }
                sentencia.setInt(1, entrega.getIdPedido());
                sentencia.setInt(2, entrega.getIdRepartidor());
                sentencia.setDate(3, Date.valueOf(entrega.getFecha()));
                sentencia.setTime(4, Time.valueOf(entrega.getHora()));
                if (sentencia.executeUpdate() != 1) {
                    conexion.rollback();
                    return false;
                }
                int id;
                try (ResultSet claves = sentencia.getGeneratedKeys()) {
                    if (!claves.next()) {
                        conexion.rollback();
                        return false;
                    }
                    id = claves.getInt(1);
                }
                conexion.commit();
                entrega.setId(id);
                return true;
            } catch (SQLException | RuntimeException e) {
                conexion.rollback();
                throw e;
            }
        } catch (SQLException e) {
            System.err.println("No se pudo confirmar la entrega: " + e.getSQLState());
            return false;
        }
    }

    public boolean guardar(Entrega entrega) {
        return create(entrega);
    }

    public List<Entrega> readAll() {
        List<Entrega> entregas = new ArrayList<>();
        String sql = "SELECT id, id_pedido, id_repartidor, fecha, hora FROM entrega ORDER BY id";
        try (Connection conexion = ConexionDB.conectar();
             PreparedStatement sentencia = conexion.prepareStatement(sql);
             ResultSet resultado = sentencia.executeQuery()) {
            while (resultado.next()) {
                Entrega entrega = new Entrega(resultado.getInt("id_pedido"),
                        resultado.getInt("id_repartidor"), resultado.getDate("fecha").toLocalDate(),
                        resultado.getTime("hora").toLocalTime());
                entrega.setId(resultado.getInt("id"));
                entregas.add(entrega);
            }
        } catch (SQLException e) {
            System.err.println("No se pudieron listar las entregas: " + e.getSQLState());
        }
        return entregas;
    }

    /** Permite corregir datos de una entrega, no reasignarla a otro pedido. */
    public boolean update(Entrega entrega) {
        String sql = "UPDATE entrega SET id_repartidor = ?, fecha = ?, hora = ? WHERE id = ? AND id_pedido = ?";
        try (Connection conexion = ConexionDB.conectar();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setInt(1, entrega.getIdRepartidor());
            sentencia.setDate(2, Date.valueOf(entrega.getFecha()));
            sentencia.setTime(3, Time.valueOf(entrega.getHora()));
            sentencia.setInt(4, entrega.getId());
            sentencia.setInt(5, entrega.getIdPedido());
            return sentencia.executeUpdate() == 1;
        } catch (SQLException e) {
            System.err.println("No se pudo actualizar la entrega: " + e.getSQLState());
            return false;
        }
    }

    /** Al eliminar una entrega, el pedido vuelve a estar pendiente. */
    public boolean delete(int id) {
        try (Connection conexion = ConexionDB.conectar()) {
            conexion.setAutoCommit(false);
            try (PreparedStatement consulta = conexion.prepareStatement(
                         "SELECT id_pedido FROM entrega WHERE id = ?");
                 PreparedStatement estado = conexion.prepareStatement(
                         "UPDATE pedido SET estado = 'PENDIENTE' WHERE id = ? AND estado = 'ENTREGADO'");
                 PreparedStatement borrar = conexion.prepareStatement(
                         "DELETE FROM entrega WHERE id = ? AND id_pedido = ?")) {
                consulta.setInt(1, id);
                int idPedido;
                try (ResultSet resultado = consulta.executeQuery()) {
                    if (!resultado.next()) {
                        conexion.rollback();
                        return false;
                    }
                    idPedido = resultado.getInt(1);
                }
                estado.setInt(1, idPedido);
                if (estado.executeUpdate() != 1) {
                    conexion.rollback();
                    return false;
                }
                borrar.setInt(1, id);
                borrar.setInt(2, idPedido);
                if (borrar.executeUpdate() != 1) {
                    conexion.rollback();
                    return false;
                }
                conexion.commit();
                return true;
            } catch (SQLException | RuntimeException e) {
                conexion.rollback();
                throw e;
            }
        } catch (SQLException e) {
            System.err.println("No se pudo eliminar la entrega: " + e.getSQLState());
            return false;
        }
    }
}

package dao;

import model.EstadoPedido;
import model.Pedido;
import model.PedidoComida;
import model.PedidoEncomienda;
import model.PedidoExpress;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class PedidoDAO {

    public boolean create(Pedido pedido) {
        String tipo = obtenerTipo(pedido);
        if (tipo == null || pedido.getEstado() != EstadoPedido.PENDIENTE) return false;

        String sql = "INSERT INTO pedido (direccion, tipo, distancia_km) VALUES (?, ?, ?)";
        try (Connection conexion = ConexionDB.conectar();
             PreparedStatement sentencia = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            sentencia.setString(1, pedido.getDireccionEntrega());
            sentencia.setString(2, tipo);
            sentencia.setDouble(3, pedido.getDistanciaKm());
            if (sentencia.executeUpdate() != 1) return false;
            try (ResultSet claves = sentencia.getGeneratedKeys()) {
                if (!claves.next()) return false;
                pedido.setIdPedido(claves.getInt(1));
                return true;
            }
        } catch (SQLException e) {
            System.err.println("No se pudo registrar el pedido: " + e.getSQLState());
            return false;
        }
    }

    public boolean guardar(Pedido pedido) {
        return create(pedido);
    }

    public List<Pedido> readAll() {
        try {
            return consultar("SELECT id, direccion, tipo, distancia_km, estado FROM pedido ORDER BY id");
        } catch (SQLException e) {
            System.err.println("No se pudieron listar los pedidos: " + e.getSQLState());
            return List.of();
        }
    }

    /** Una consulta fallida no equivale a que no haya pedidos pendientes. */
    public List<Pedido> listarPendientes() throws SQLException {
        return consultar("SELECT id, direccion, tipo, distancia_km, estado FROM pedido "
                + "WHERE estado = 'PENDIENTE' ORDER BY id");
    }

    private List<Pedido> consultar(String sql) throws SQLException {
        List<Pedido> pedidos = new ArrayList<>();
        try (Connection conexion = ConexionDB.conectar();
             PreparedStatement sentencia = conexion.prepareStatement(sql);
             ResultSet resultado = sentencia.executeQuery()) {
            while (resultado.next()) {
                int id = resultado.getInt("id");
                String direccion = resultado.getString("direccion");
                double distancia = resultado.getDouble("distancia_km");
                Pedido pedido = switch (resultado.getString("tipo")) {
                    case "COMIDA" -> new PedidoComida(id, direccion, distancia);
                    case "ENCOMIENDA" -> new PedidoEncomienda(id, direccion, distancia);
                    case "EXPRESS" -> new PedidoExpress(id, direccion, distancia);
                    default -> throw new SQLException("Tipo de pedido desconocido.");
                };
                pedido.setEstado(resultado.getString("estado"));
                pedidos.add(pedido);
            }
        }
        return pedidos;
    }

    public List<Pedido> listarTodos() {
        return readAll();
    }

    /** El estado cambia a través de las operaciones transaccionales de entrega. */
    public boolean update(Pedido pedido) {
        String tipo = obtenerTipo(pedido);
        if (tipo == null) return false;
        String sql = "UPDATE pedido SET direccion = ?, tipo = ?, distancia_km = ? "
                + "WHERE id = ? AND estado = 'PENDIENTE'";
        try (Connection conexion = ConexionDB.conectar();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, pedido.getDireccionEntrega());
            sentencia.setString(2, tipo);
            sentencia.setDouble(3, pedido.getDistanciaKm());
            sentencia.setInt(4, pedido.getIdPedido());
            return sentencia.executeUpdate() == 1;
        } catch (SQLException e) {
            System.err.println("No se pudo actualizar el pedido: " + e.getSQLState());
            return false;
        }
    }

    public boolean delete(int id) {
        String sql = "DELETE FROM pedido WHERE id = ? AND estado = 'PENDIENTE'";
        try (Connection conexion = ConexionDB.conectar();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setInt(1, id);
            return sentencia.executeUpdate() == 1;
        } catch (SQLException e) {
            System.err.println("No se pudo eliminar el pedido: " + e.getSQLState());
            return false;
        }
    }

    private String obtenerTipo(Pedido pedido) {
        if (pedido instanceof PedidoComida) return "COMIDA";
        if (pedido instanceof PedidoEncomienda) return "ENCOMIENDA";
        if (pedido instanceof PedidoExpress) return "EXPRESS";
        return null;
    }
}

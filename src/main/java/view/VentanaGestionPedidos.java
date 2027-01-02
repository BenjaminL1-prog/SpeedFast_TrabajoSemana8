package view;

import dao.PedidoDAO;

import model.Pedido;
import model.PedidoComida;
import model.PedidoEncomienda;
import model.PedidoExpress;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class VentanaGestionPedidos extends JFrame {

    private JTextField txtDireccion;
    private JComboBox<String> comboTipo;
    private JTextField txtDistancia;
    private JLabel estadoActual;

    private JTable tablaPedidos;
    private DefaultTableModel modeloTabla;

    private PedidoDAO pedidoDAO;

    public VentanaGestionPedidos() {

        pedidoDAO = new PedidoDAO();

        setTitle("Gestión de Pedidos");
        setSize(850, 500);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        crearInterfaz();
        cargarPedidos();
    }

    private void crearInterfaz() {

        JPanel panelPrincipal =
                new JPanel(new BorderLayout(10, 10));

        panelPrincipal.setBorder(
                BorderFactory.createEmptyBorder(
                        10,
                        10,
                        10,
                        10
                )
        );

        JPanel panelFormulario =
                new JPanel(
                        new GridLayout(5, 2, 5, 5)
                );

        JLabel lblDireccion =
                new JLabel("Dirección:");

        txtDireccion =
                new JTextField();

        JLabel lblTipo =
                new JLabel("Tipo:");

        comboTipo =
                new JComboBox<>(
                        new String[]{
                                "COMIDA",
                                "ENCOMIENDA",
                                "EXPRESS"
                        }
                );

        JLabel lblEstado =
                new JLabel("Estado:");

        estadoActual = new JLabel("PENDIENTE");
        txtDistancia = new JTextField();

        JButton btnRegistrar =
                new JButton("Registrar");

        JButton btnEditar =
                new JButton("Editar");

        JButton btnEliminar =
                new JButton("Eliminar");

        JButton btnLimpiar =
                new JButton("Limpiar");

        panelFormulario.add(lblDireccion);
        panelFormulario.add(txtDireccion);

        panelFormulario.add(lblTipo);
        panelFormulario.add(comboTipo);

        panelFormulario.add(lblEstado);
        panelFormulario.add(estadoActual);
        panelFormulario.add(new JLabel("Distancia (km):"));
        panelFormulario.add(txtDistancia);

        panelFormulario.add(btnRegistrar);
        panelFormulario.add(btnEditar);

        modeloTabla =
                new DefaultTableModel(
                        new Object[]{
                                "ID",
                                "Dirección",
                                "Tipo",
                                "Distancia (km)",
                                "Estado"
                        },
                        0
                ) {

                    @Override
                    public boolean isCellEditable(
                            int fila,
                            int columna
                    ) {
                        return false;
                    }
                };

        tablaPedidos =
                new JTable(modeloTabla);

        JScrollPane scroll =
                new JScrollPane(tablaPedidos);

        JPanel panelBotones =
                new JPanel(
                        new FlowLayout()
                );

        panelBotones.add(btnEliminar);
        panelBotones.add(btnLimpiar);

        panelPrincipal.add(
                panelFormulario,
                BorderLayout.NORTH
        );

        panelPrincipal.add(
                scroll,
                BorderLayout.CENTER
        );

        panelPrincipal.add(
                panelBotones,
                BorderLayout.SOUTH
        );

        add(panelPrincipal);

        btnRegistrar.addActionListener(e ->
                registrarPedido()
        );

        btnEditar.addActionListener(e ->
                editarPedido()
        );

        btnEliminar.addActionListener(e ->
                eliminarPedido()
        );

        btnLimpiar.addActionListener(e ->
                limpiarFormulario()
        );

        tablaPedidos
                .getSelectionModel()
                .addListSelectionListener(e -> {

                    if (!e.getValueIsAdjusting()) {

                        int fila =
                                tablaPedidos
                                        .getSelectedRow();

                        if (fila >= 0) {

                            cargarDatosFormulario(
                                    fila
                            );
                        }
                    }
                });
    }

    private void registrarPedido() {

        String direccion =
                txtDireccion.getText().trim();

        if (direccion.isEmpty()) {

            JOptionPane.showMessageDialog(
                    this,
                    "Debe ingresar una dirección.",
                    "Validación",
                    JOptionPane.WARNING_MESSAGE
            );

            return;
        }

        String tipo =
                comboTipo
                        .getSelectedItem()
                        .toString();

        Pedido pedido =
                crearPedido(
                        0,
                        direccion,
                        tipo
                );

        if (pedido == null) {

            JOptionPane.showMessageDialog(
                    this,
                    "Tipo o distancia no válidos. Ingrese hasta dos decimales.",
                    "Error",
                    JOptionPane.ERROR_MESSAGE
            );

            return;
        }

        boolean registrado =
                pedidoDAO.create(pedido);

        if (registrado) {

            JOptionPane.showMessageDialog(
                    this,
                    "Pedido registrado correctamente."
            );

            limpiarFormulario();
            cargarPedidos();

        } else {

            JOptionPane.showMessageDialog(
                    this,
                    "No se pudo registrar el pedido.",
                    "Error",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private void editarPedido() {

        int fila =
                tablaPedidos
                        .getSelectedRow();

        if (fila < 0) {

            JOptionPane.showMessageDialog(
                    this,
                    "Seleccione un pedido de la tabla.",
                    "Validación",
                    JOptionPane.WARNING_MESSAGE
            );

            return;
        }

        String direccion =
                txtDireccion.getText().trim();

        if (direccion.isEmpty()) {

            JOptionPane.showMessageDialog(
                    this,
                    "Debe ingresar una dirección.",
                    "Validación",
                    JOptionPane.WARNING_MESSAGE
            );

            return;
        }

        int id =
                Integer.parseInt(
                        modeloTabla
                                .getValueAt(
                                        fila,
                                        0
                                )
                                .toString()
                );

        String tipo =
                comboTipo
                        .getSelectedItem()
                        .toString();

        Pedido pedido =
                crearPedido(
                        id,
                        direccion,
                        tipo
                );

        if (pedido == null) {
            JOptionPane.showMessageDialog(this, "Ingrese una distancia no negativa, con hasta dos decimales.");
            return;
        }

        boolean actualizado =
                pedidoDAO.update(pedido);

        if (actualizado) {

            JOptionPane.showMessageDialog(
                    this,
                    "Pedido actualizado correctamente."
            );

            limpiarFormulario();
            cargarPedidos();

        } else {

            JOptionPane.showMessageDialog(
                    this,
                    "No se pudo actualizar el pedido. Solo se pueden editar pedidos pendientes.",
                    "Error",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private void eliminarPedido() {

        int fila =
                tablaPedidos
                        .getSelectedRow();

        if (fila < 0) {

            JOptionPane.showMessageDialog(
                    this,
                    "Seleccione un pedido de la tabla.",
                    "Validación",
                    JOptionPane.WARNING_MESSAGE
            );

            return;
        }

        int id =
                Integer.parseInt(
                        modeloTabla
                                .getValueAt(
                                        fila,
                                        0
                                )
                                .toString()
                );

        int confirmacion =
                JOptionPane.showConfirmDialog(
                        this,
                        "¿Está seguro de eliminar "
                                + "el pedido #" + id + "?",
                        "Confirmar eliminación",
                        JOptionPane.YES_NO_OPTION
                );

        if (confirmacion != JOptionPane.YES_OPTION) {
            return;
        }

        boolean eliminado =
                pedidoDAO.delete(id);

        if (eliminado) {

            JOptionPane.showMessageDialog(
                    this,
                    "Pedido eliminado correctamente."
            );

            limpiarFormulario();
            cargarPedidos();

        } else {

            JOptionPane.showMessageDialog(
                    this,
                    "No se pudo eliminar el pedido.\n"
                            + "Solo se pueden eliminar pedidos pendientes sin entrega asociada.",
                    "Error",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private void cargarPedidos() {

        modeloTabla.setRowCount(0);

        List<Pedido> pedidos =
                pedidoDAO.readAll();

        for (Pedido pedido : pedidos) {

            modeloTabla.addRow(
                    new Object[]{
                            pedido.getIdPedido(),
                            pedido.getDireccionEntrega(),
                            obtenerTipo(pedido),
                            pedido.getDistanciaKm(),
                            pedido.getEstado().name()
                    }
            );
        }
    }

    private void cargarDatosFormulario(
            int fila
    ) {

        txtDireccion.setText(
                modeloTabla
                        .getValueAt(
                                fila,
                                1
                        )
                        .toString()
        );

        comboTipo.setSelectedItem(
                modeloTabla
                        .getValueAt(
                                fila,
                                2
                        )
                        .toString()
        );

        txtDistancia.setText(modeloTabla.getValueAt(fila, 3).toString());
        estadoActual.setText(modeloTabla.getValueAt(fila, 4).toString());
    }

    private Pedido crearPedido(int id, String direccion, String tipo) {
        try {
            double distancia = Double.parseDouble(txtDistancia.getText().trim().replace(',', '.'));
            return switch (tipo) {
                case "COMIDA" -> new PedidoComida(id, direccion, distancia);
                case "ENCOMIENDA" -> new PedidoEncomienda(id, direccion, distancia);
                case "EXPRESS" -> new PedidoExpress(id, direccion, distancia);
                default -> null;
            };
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private String obtenerTipo(
            Pedido pedido
    ) {

        if (pedido instanceof PedidoComida) {
            return "COMIDA";
        }

        if (pedido instanceof PedidoEncomienda) {
            return "ENCOMIENDA";
        }

        if (pedido instanceof PedidoExpress) {
            return "EXPRESS";
        }

        return "DESCONOCIDO";
    }

    private void limpiarFormulario() {

        txtDireccion.setText("");

        comboTipo.setSelectedIndex(0);

        estadoActual.setText("PENDIENTE");
        txtDistancia.setText("");

        tablaPedidos.clearSelection();
    }
}
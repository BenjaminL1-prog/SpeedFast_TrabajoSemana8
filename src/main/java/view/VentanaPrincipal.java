package view;

import controller.ControladorPedidos;

import javax.swing.*;
import java.awt.*;

public class VentanaPrincipal extends JFrame {

    private ControladorPedidos controlador;

    public VentanaPrincipal() {

        this(new ControladorPedidos());
    }

    public VentanaPrincipal(ControladorPedidos controlador) {

        this.controlador = controlador;

        setTitle("SISTEMA DE REPARTOS SPEEDFAST");
        setSize(500, 450);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        inicializarComponentes();
    }

    private void inicializarComponentes() {

        setLayout(new BorderLayout());

        JLabel titulo = new JLabel(
                "SISTEMA DE REPARTOS SPEEDFAST",
                SwingConstants.CENTER
        );

        titulo.setFont(new Font("Arial", Font.BOLD, 22));

        add(titulo, BorderLayout.NORTH);

        JPanel panelBotones = new JPanel();

        panelBotones.setLayout(
                new GridLayout(6, 1, 10, 10)
        );

        JButton botonRegistrar =
                new JButton("Registrar pedido");

        JButton botonListar =
                new JButton("Listar pedidos");

        JButton botonEntregas =
                new JButton(
                        "Asignar repartidor / Iniciar entrega"
                );

        JButton botonRepartidores =
                new JButton(
                        "Gestionar repartidores"
                );

        JButton botonGestionPedidos =
                new JButton(
                        "Gestionar pedidos"
                );

        JButton botonGestionEntregas =
                new JButton(
                        "Gestionar entregas"
                );

        panelBotones.add(botonRegistrar);
        panelBotones.add(botonListar);
        panelBotones.add(botonEntregas);
        panelBotones.add(botonRepartidores);
        panelBotones.add(botonGestionPedidos);
        panelBotones.add(botonGestionEntregas);

        add(panelBotones, BorderLayout.CENTER);

        botonRegistrar.addActionListener(e -> {

            VentanaRegistroPedido ventana =
                    new VentanaRegistroPedido(controlador);

            ventana.setVisible(true);
        });

        botonListar.addActionListener(e -> {

            VentanaListaPedidos ventana =
                    new VentanaListaPedidos(controlador);

            ventana.setVisible(true);
        });

        botonEntregas.addActionListener(e -> {

            iniciarEntregas();
        });

        botonRepartidores.addActionListener(e -> {

            VentanaGestionRepartidores ventana =
                    new VentanaGestionRepartidores();

            ventana.setVisible(true);
        });

        botonGestionPedidos.addActionListener(e -> {

            VentanaGestionPedidos ventana =
                    new VentanaGestionPedidos();

            ventana.setVisible(true);
        });

        botonGestionEntregas.addActionListener(e -> {

            VentanaGestionEntregas ventana =
                    new VentanaGestionEntregas();

            ventana.setVisible(true);
        });
    }

    private void iniciarEntregas() {

        int respuesta = JOptionPane.showConfirmDialog(
                this,
                "¿Desea asignar repartidores e iniciar las entregas?",
                "Iniciar entregas",
                JOptionPane.YES_NO_OPTION
        );

        if (respuesta == JOptionPane.YES_OPTION) {

            ControladorPedidos.ResultadoInicio resultado = controlador.iniciarEntregas();
            String mensaje = switch (resultado) {
                case INICIADO -> "Las entregas han comenzado. Actualice la lista para ver los resultados.";
                case EN_CURSO -> "Ya hay una simulación de reparto en curso.";
                case SIN_PEDIDOS -> "No hay pedidos pendientes.";
                case SIN_REPARTIDORES -> "Registre un repartidor antes de iniciar.";
                case ERROR_CONSULTA -> "No se pudieron consultar los datos en MySQL.";
            };
            JOptionPane.showMessageDialog(this, mensaje, "Repartos",
                    resultado == ControladorPedidos.ResultadoInicio.ERROR_CONSULTA
                            ? JOptionPane.ERROR_MESSAGE : JOptionPane.INFORMATION_MESSAGE);
        }
    }
}
package com.bolivar.alumbrado.vista;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;

import com.bolivar.alumbrado.modelo.RegistroAlumbrado;
import com.bolivar.alumbrado.servicio.ServicioAnalisisAlumbrado;

public class VentanaPrincipal extends JFrame { // Clase que representa la ventana principal de la aplicación, con un menú lateral para navegar entre diferentes paneles (Dashboard, Municipios, Gráficos, Mapa, Reportes y Configuración), utilizando diseño moderno y consistente

    private final CardLayout cardLayout;
    private final JPanel panelContenedorVistas;
    private final List<BotonInteractivo> botonesMenu = new ArrayList<>();

    public VentanaPrincipal(List<RegistroAlumbrado> registros, List<String> nombresMunicipios,
                            Consumer<File> onImportarNuevoExcel) {
        ServicioAnalisisAlumbrado servicio = new ServicioAnalisisAlumbrado(registros);

        setTitle("Sistema de Información - Alumbrado Público Bolívar (2015 – 2025)");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1120, 700));
        setExtendedState(JFrame.MAXIMIZED_BOTH); // Inicia maximizada a pantalla completa
        setLayout(new BorderLayout());

        // 1. Barra superior azul oscuro
        JPanel barraSuperior = new JPanel(new BorderLayout());
        barraSuperior.setBackground(EstilosUI.AZUL_BARRA_SUPERIOR);
        barraSuperior.setBorder(new EmptyBorder(12, 20, 12, 20));

        JLabel lblAppTitulo = new JLabel("Alumbrado Público Bolívar   |   Sistema de Información 2015 – 2025");
        lblAppTitulo.setForeground(Color.WHITE);
        lblAppTitulo.setFont(new Font("Segoe UI", Font.BOLD, 16));

        JLabel lblEquipo = new JLabel("Fuente Oficial: SUI Superservicios");
        lblEquipo.setForeground(new Color(200, 225, 245));
        lblEquipo.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        barraSuperior.add(lblAppTitulo, BorderLayout.WEST);
        barraSuperior.add(lblEquipo, BorderLayout.EAST);
        add(barraSuperior, BorderLayout.NORTH);

        // 2. Menú lateral izquierdo
        JPanel menuLateral = new JPanel();
        menuLateral.setLayout(new BoxLayout(menuLateral, BoxLayout.Y_AXIS));
        menuLateral.setBackground(EstilosUI.AZUL_MENU_LATERAL);
        menuLateral.setPreferredSize(new Dimension(215, 0));
        menuLateral.setBorder(new EmptyBorder(20, 10, 20, 10));

        cardLayout = new CardLayout();
        panelContenedorVistas = new JPanel(cardLayout);

        panelContenedorVistas.add(new PanelDashboard(servicio), "INICIO");
        panelContenedorVistas.add(new PanelMunicipios(servicio, nombresMunicipios), "MUNICIPIOS");
        panelContenedorVistas.add(new PanelGraficos(servicio, nombresMunicipios), "GRAFICOS");
        panelContenedorVistas.add(new PanelMapaTerritorial(servicio), "MAPA");
        panelContenedorVistas.add(new PanelReportes(servicio, registros, nombresMunicipios, onImportarNuevoExcel), "REPORTES");
        panelContenedorVistas.add(new PanelConfiguracion(servicio, registros, onImportarNuevoExcel), "CONFIG");

        agregarBotonMenu(menuLateral, "Inicio (Dashboard)", "INICIO", true);
        agregarBotonMenu(menuLateral, "Consulta Municipios", "MUNICIPIOS", false);
        agregarBotonMenu(menuLateral, "Análisis Gráfico", "GRAFICOS", false);
        agregarBotonMenu(menuLateral, "Mapa Territorial", "MAPA", false);
        agregarBotonMenu(menuLateral, "Reportes y Exportación", "REPORTES", false);
        agregarBotonMenu(menuLateral, "Configuración", "CONFIG", false);

        add(menuLateral, BorderLayout.WEST);
        add(panelContenedorVistas, BorderLayout.CENTER);
    }

    private void agregarBotonMenu(JPanel menu, String texto, String vistaId, boolean activoInicial) {
        BotonInteractivo btn = new BotonInteractivo(
                texto,
                activoInicial ? EstilosUI.AZUL_MENU_ACTIVO : EstilosUI.AZUL_MENU_LATERAL,
                16,
                true
        );
        btn.setMaximumSize(new Dimension(195, 44));
        btn.setAlignmentX(Component.CENTER_ALIGNMENT);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setBorder(new EmptyBorder(0, 14, 0, 10));
        btn.setToolTipText("Ir a sección: " + texto);

        btn.addActionListener(e -> {
            for (BotonInteractivo b : botonesMenu) {
                b.setColorBase(EstilosUI.AZUL_MENU_LATERAL);
            }
            btn.setColorBase(EstilosUI.AZUL_MENU_ACTIVO);
            cardLayout.show(panelContenedorVistas, vistaId);
        });

        botonesMenu.add(btn);
        menu.add(btn);
        menu.add(Box.createVerticalStrut(8));
    }
}
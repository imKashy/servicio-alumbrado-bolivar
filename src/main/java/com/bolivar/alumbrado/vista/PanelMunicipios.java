package com.bolivar.alumbrado.vista;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;
import java.util.Set;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import com.bolivar.alumbrado.servicio.ResumenMunicipioPeriodo;
import com.bolivar.alumbrado.servicio.ServicioAnalisisAlumbrado;

public class PanelMunicipios extends JPanel { // Clase que representa un panel de análisis comparativo de facturación de alumbrado público por municipio, permitiendo al usuario seleccionar un municipio y un rango de años, y mostrando los resultados en una tabla con opciones para ver detalles adicionales

    private final ServicioAnalisisAlumbrado servicio;
    private final JComboBox<String> cmbMunicipio;
    private final JComboBox<Integer> cmbAnioInicio;
    private final JComboBox<Integer> cmbAnioFin;
    private final DefaultTableModel modeloTabla;
    private final JTable tabla;

    public PanelMunicipios(ServicioAnalisisAlumbrado servicio, List<String> nombresMunicipios) {
        this.servicio = servicio;
        setLayout(new BorderLayout(16, 16));
        setBackground(EstilosUI.FONDO_PRINCIPAL);
        setBorder(new EmptyBorder(20, 22, 20, 22));

        // Barra superior de filtros redondeada
        JPanel panelFiltros = EstilosUI.crearTarjetaModerna(new FlowLayout(FlowLayout.LEFT, 12, 4), 12);

        cmbMunicipio = new JComboBox<>();
        cmbMunicipio.addItem("Todos los municipios (9)");
        for (String m : nombresMunicipios) {
            cmbMunicipio.addItem(m);
        }

        cmbAnioInicio = new JComboBox<>();
        cmbAnioFin = new JComboBox<>();
        for (int y = 2015; y <= 2025; y++) {
            cmbAnioInicio.addItem(y);
            cmbAnioFin.addItem(y);
        }
        cmbAnioInicio.setSelectedItem(2015);
        cmbAnioFin.setSelectedItem(2025);

        BotonInteractivo btnConsultar = new BotonInteractivo("Consultar", EstilosUI.KPI_AZUL, 14, false);
        btnConsultar.addActionListener(e -> actualizarTabla());

        BotonInteractivo btnDetalle = new BotonInteractivo("Ver detalle anual y registros", EstilosUI.KPI_VERDE, 14, false);
        btnDetalle.addActionListener(e -> abrirDetalleSeleccionado());

        JLabel lblMuni = new JLabel("Municipio:");
        lblMuni.setFont(EstilosUI.FUENTE_MENU);
        JLabel lblIni = new JLabel("Año inicial:");
        lblIni.setFont(EstilosUI.FUENTE_MENU);
        JLabel lblFin = new JLabel("Año final:");
        lblFin.setFont(EstilosUI.FUENTE_MENU);

        panelFiltros.add(lblMuni);
        panelFiltros.add(cmbMunicipio);
        panelFiltros.add(lblIni);
        panelFiltros.add(cmbAnioInicio);
        panelFiltros.add(lblFin);
        panelFiltros.add(cmbAnioFin);
        panelFiltros.add(btnConsultar);
        panelFiltros.add(btnDetalle);

        add(panelFiltros, BorderLayout.NORTH);

        // Tarjeta contenedora de tabla
        JPanel cardTabla = EstilosUI.crearTarjetaModerna(new BorderLayout(0, 10), 14);
        JLabel lblTablaTit = new JLabel("Consolidado Comparativo por Municipio");
        lblTablaTit.setFont(EstilosUI.FUENTE_SECCION);
        lblTablaTit.setForeground(EstilosUI.TEXTO_OSCURO);
        cardTabla.add(lblTablaTit, BorderLayout.NORTH);

        String[] columnas = {
            "Código", "Municipio", "Facturación Inicial", "Facturación Final",
            "Total Período", "Promedio Anual", "Vigencias", "Variación Acumulada", "Participación"
        };

        // Guardamos tipos reales (Double / Integer) para que el RowSorter ordene numéricamente
        modeloTabla = new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int columnIndex) {
                return switch (columnIndex) {
                    case 2, 3, 4, 5, 7, 8 -> Double.class;
                    case 6 -> Integer.class;
                    default -> String.class;
                };
            }
        };

        tabla = new JTable(modeloTabla);
        tabla.setAutoCreateRowSorter(true);

        // Renderizadores visuales para mostrar moneda ($) y porcentajes (%) sin perder el tipo Double
        DefaultTableCellRenderer renderMoneda = new DefaultTableCellRenderer() {
            @Override
            protected void setValue(Object value) {
                setHorizontalAlignment(SwingConstants.RIGHT);
                if (value instanceof Double d) {
                    if (Double.isNaN(d)) {
                        setForeground(EstilosUI.TEXTO_SECUNDARIO);
                        setText("Sin datos");
                    } else {
                        setForeground(EstilosUI.TEXTO_OSCURO);
                        setText(EstilosUI.formatearMoneda(d));
                    }
                } else {
                    setText("");
                }
            }
        };

        DefaultTableCellRenderer renderVariacion = new DefaultTableCellRenderer() {
            @Override
            protected void setValue(Object value) {
                setHorizontalAlignment(SwingConstants.RIGHT);
                if (value instanceof Double d) {
                    if (Double.isNaN(d)) {
                        setText("N/A (sin base)");
                    } else {
                        setText(String.format("%+.2f%%", d));
                    }
                } else {
                    setText("");
                }
            }
        };

        DefaultTableCellRenderer renderParticipacion = new DefaultTableCellRenderer() {
            @Override
            protected void setValue(Object value) {
                setHorizontalAlignment(SwingConstants.RIGHT);
                setText(value instanceof Number n ? String.format("%.2f%%", n.doubleValue()) : "");
            }
        };

        DefaultTableCellRenderer renderCentrado = new DefaultTableCellRenderer();
        renderCentrado.setHorizontalAlignment(SwingConstants.CENTER);

        tabla.getColumnModel().getColumn(0).setCellRenderer(renderCentrado);
        tabla.getColumnModel().getColumn(2).setCellRenderer(renderMoneda);
        tabla.getColumnModel().getColumn(3).setCellRenderer(renderMoneda);
        tabla.getColumnModel().getColumn(4).setCellRenderer(renderMoneda);
        tabla.getColumnModel().getColumn(5).setCellRenderer(renderMoneda);
        tabla.getColumnModel().getColumn(6).setCellRenderer(renderCentrado);
        tabla.getColumnModel().getColumn(7).setCellRenderer(renderVariacion);
        tabla.getColumnModel().getColumn(8).setCellRenderer(renderParticipacion);

        JScrollPane scrollTabla = new JScrollPane(tabla);
        scrollTabla.setBorder(new EmptyBorder(0, 0, 0, 0));
        cardTabla.add(scrollTabla, BorderLayout.CENTER);

        add(cardTabla, BorderLayout.CENTER);
        actualizarTabla();
    }

    private void actualizarTabla() {
        int inicio = (Integer) cmbAnioInicio.getSelectedItem();
        int fin = (Integer) cmbAnioFin.getSelectedItem();
        if (inicio > fin) {
            JOptionPane.showMessageDialog(this, "El año inicial no puede ser mayor que el año final.", "Rango inválido", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String seleccionado = (String) cmbMunicipio.getSelectedItem();
        Set<String> filtroMuni = (seleccionado == null || seleccionado.startsWith("Todos"))
                ? Set.of()
                : Set.of(seleccionado);

        List<ResumenMunicipioPeriodo> lista = servicio.compararMunicipiosEnPeriodo(filtroMuni, inicio, fin);
        modeloTabla.setRowCount(0);

        for (ResumenMunicipioPeriodo r : lista) {
            // Si la variación acumulada es null, usamos Double.NaN (que siempre queda al final al ordenar)
            Double variacionAcumulada = r.getVariacionAcumulada();
            double varNumerica = variacionAcumulada != null ? variacionAcumulada : Double.NaN;

            modeloTabla.addRow(new Object[]{
                r.getMunicipio().getCodigoDane(),
                r.getMunicipio().getNombre(),
                r.getValorAnioInicial(),
                r.getValorAnioFinal(),
                r.getTotalAcumuladoPeriodo(),
                r.getPromedioAnual(),
                r.getVigenciasValidas(),
                varNumerica,
                r.getParticipacionGrupoPorcentaje()
            });
        }
    }

    private void abrirDetalleSeleccionado() {
        int filaVista = tabla.getSelectedRow();
        if (filaVista < 0) {
            JOptionPane.showMessageDialog(this, "Selecciona primero un municipio en la tabla.", "Aviso", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int filaModelo = tabla.convertRowIndexToModel(filaVista);
        String nombreMuni = (String) modeloTabla.getValueAt(filaModelo, 1);
        int inicio = (Integer) cmbAnioInicio.getSelectedItem();
        int fin = (Integer) cmbAnioFin.getSelectedItem();

        new DialogoDetalleMunicipio(SwingUtilities.getWindowAncestor(this), servicio, nombreMuni, inicio, fin).setVisible(true);
    }
}
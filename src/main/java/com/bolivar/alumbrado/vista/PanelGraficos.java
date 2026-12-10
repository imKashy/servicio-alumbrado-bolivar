package com.bolivar.alumbrado.vista;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.text.NumberFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.swing.Box;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.axis.CategoryAxis;
import org.jfree.chart.axis.CategoryLabelPositions;
import org.jfree.chart.labels.StandardCategoryToolTipGenerator;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.renderer.category.BarRenderer;
import org.jfree.chart.renderer.category.LineAndShapeRenderer;
import org.jfree.data.category.DefaultCategoryDataset;

import com.bolivar.alumbrado.servicio.ResumenAnualMunicipio;
import com.bolivar.alumbrado.servicio.ResumenMunicipioPeriodo;
import com.bolivar.alumbrado.servicio.ServicioAnalisisAlumbrado;

public class PanelGraficos extends JPanel { // Clase que representa un panel de gráficos interactivos para mostrar la evolución anual y la comparación entre municipios de Bolívar, con filtros de intervalo de años y selección de municipios, utilizando JFreeChart y diseño moderno

    private final ServicioAnalisisAlumbrado servicio;
    private final JComboBox<Integer> cmbAnioInicio;
    private final JComboBox<Integer> cmbAnioFin;
    private final Map<String, JCheckBox> checksMunicipios = new LinkedHashMap<>();
    private final JPanel contenedorLineas;
    private final JPanel contenedorBarras;

    public PanelGraficos(ServicioAnalisisAlumbrado servicio, List<String> municipios) {
        this.servicio = servicio;

        setLayout(new BorderLayout(16, 16));
        setBackground(EstilosUI.FONDO_PRINCIPAL);
        setBorder(new EmptyBorder(20, 22, 20, 22));

        // 1. Panel superior de filtros redondeado
        JPanel panelControles = EstilosUI.crearTarjetaModerna(new BorderLayout(10, 10), 14);

        JPanel filaTiempo = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 2));
        filaTiempo.setOpaque(false);

        cmbAnioInicio = new JComboBox<>();
        cmbAnioFin = new JComboBox<>();
        for (int y = 2015; y <= 2025; y++) {
            cmbAnioInicio.addItem(y);
            cmbAnioFin.addItem(y);
        }
        cmbAnioInicio.setSelectedItem(2015);
        cmbAnioFin.setSelectedItem(2025);

        BotonInteractivo btnGenerar = new BotonInteractivo("Actualizar gráficos", EstilosUI.KPI_AZUL, 14, false);
        btnGenerar.addActionListener(e -> refrescarGraficos());

        BotonInteractivo btnTodos = new BotonInteractivo("Marcar todos", EstilosUI.KPI_VERDE, 14, false);
        btnTodos.addActionListener(e -> {
            checksMunicipios.values().forEach(cb -> cb.setSelected(true));
            refrescarGraficos();
        });

        BotonInteractivo btnNinguno = new BotonInteractivo("Desmarcar todos", new Color(113, 128, 150), 14, false);
        btnNinguno.addActionListener(e -> checksMunicipios.values().forEach(cb -> cb.setSelected(false)));

        JLabel lblIni = new JLabel("Intervalo — Año inicial:");
        lblIni.setFont(EstilosUI.FUENTE_MENU);
        JLabel lblFin = new JLabel("Año final:");
        lblFin.setFont(EstilosUI.FUENTE_MENU);

        filaTiempo.add(lblIni);
        filaTiempo.add(cmbAnioInicio);
        filaTiempo.add(lblFin);
        filaTiempo.add(cmbAnioFin);
        filaTiempo.add(btnGenerar);
        filaTiempo.add(Box.createHorizontalStrut(10));
        filaTiempo.add(btnTodos);
        filaTiempo.add(btnNinguno);

        JPanel filaMunicipios = new JPanel(new GridLayout(2, 5, 8, 4));
        filaMunicipios.setOpaque(false);
        for (String muni : municipios) {
            JCheckBox cb = new JCheckBox(muni, true);
            cb.setOpaque(false);
            cb.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            cb.setToolTipText("Municipio: " + muni + " (Bolívar)");
            cb.setCursor(new Cursor(Cursor.HAND_CURSOR));
            cb.addActionListener(e -> refrescarGraficos());
            checksMunicipios.put(muni, cb);
            filaMunicipios.add(cb);
        }

        panelControles.add(filaTiempo, BorderLayout.NORTH);
        panelControles.add(filaMunicipios, BorderLayout.CENTER);
        add(panelControles, BorderLayout.NORTH);

        // 2. Centro con los 2 gráficos redondeados lado a lado
        JPanel gridGraficos = new JPanel(new GridLayout(1, 2, 16, 0));
        gridGraficos.setOpaque(false);

        contenedorLineas = EstilosUI.crearTarjetaModerna(new BorderLayout(), 12);
        contenedorBarras = EstilosUI.crearTarjetaModerna(new BorderLayout(), 12);

        gridGraficos.add(contenedorLineas);
        gridGraficos.add(contenedorBarras);
        add(gridGraficos, BorderLayout.CENTER);

        refrescarGraficos();
    }

    private Set<String> obtenerMunicipiosSeleccionados() {
        Set<String> seleccionados = new LinkedHashSet<>();
        for (Map.Entry<String, JCheckBox> entry : checksMunicipios.entrySet()) {
            if (entry.getValue().isSelected()) {
                seleccionados.add(entry.getKey());
            }
        }
        return seleccionados;
    }

    private void refrescarGraficos() {
        int inicio = (Integer) cmbAnioInicio.getSelectedItem();
        int fin = (Integer) cmbAnioFin.getSelectedItem();
        if (inicio > fin) {
            JOptionPane.showMessageDialog(this, "El año inicial no puede ser mayor que el año final.",
                    "Intervalo inválido", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Set<String> seleccionados = obtenerMunicipiosSeleccionados();
        if (seleccionados.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Selecciona al menos un municipio para visualizar en los gráficos.",
                    "Sin selección", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        // 1. Gráfico de líneas
        DefaultCategoryDataset datasetLineas = new DefaultCategoryDataset();
        for (String muni : seleccionados) {
            List<ResumenAnualMunicipio> serie = servicio.calcularEvolucionAnualMunicipio(muni, inicio, fin);
            for (ResumenAnualMunicipio a : serie) {
                datasetLineas.addValue(a.getFacturacionTotal() / 1_000_000.0, muni, String.valueOf(a.getAnio()));
            }
        }

        JFreeChart lineChart = ChartFactory.createLineChart(
                "Evolución anual (" + inicio + " - " + fin + ")",
                "Vigencia",
                "Millones de pesos ($)",
                datasetLineas,
                PlotOrientation.VERTICAL,
                true, true, false
        );
        lineChart.setBackgroundPaint(EstilosUI.BLANCO_TARJETA);
        lineChart.getTitle().setFont(EstilosUI.FUENTE_SUBTITULO);
        lineChart.getTitle().setPaint(EstilosUI.TEXTO_OSCURO);

        CategoryPlot plotLineas = lineChart.getCategoryPlot();
        plotLineas.setBackgroundPaint(EstilosUI.BLANCO_TARJETA);
        plotLineas.setOutlineVisible(false);
        plotLineas.setRangeGridlinePaint(EstilosUI.BORDE_SUAVE);

        LineAndShapeRenderer lineRenderer = (LineAndShapeRenderer) plotLineas.getRenderer();
        lineRenderer.setDefaultShapesVisible(true);
        lineRenderer.setDefaultToolTipGenerator(new StandardCategoryToolTipGenerator(
                "{0} ({1}): ${2} millones", NumberFormat.getNumberInstance()
        ));

        contenedorLineas.removeAll();
        ChartPanel panelLineas = new ChartPanel(lineChart);
        panelLineas.setDisplayToolTips(true);
        panelLineas.setOpaque(false);
        contenedorLineas.add(panelLineas, BorderLayout.CENTER);

        // 2. Gráfico de barras
        List<ResumenMunicipioPeriodo> ranking = servicio.compararMunicipiosEnPeriodo(seleccionados, inicio, fin);
        DefaultCategoryDataset datasetBarras = new DefaultCategoryDataset();
        for (ResumenMunicipioPeriodo r : ranking) {
            datasetBarras.addValue(r.getTotalAcumuladoPeriodo() / 1_000_000.0, "Facturación", r.getMunicipio().getNombre());
        }

        String tituloBarras = (inicio == fin)
                ? "Comparación entre municipios (" + inicio + ")"
                : "Facturación acumulada (" + inicio + " - " + fin + ")";

        JFreeChart barChart = ChartFactory.createBarChart(
                tituloBarras,
                "Municipio",
                "Millones de pesos ($)",
                datasetBarras,
                PlotOrientation.VERTICAL,
                false, true, false
        );
        barChart.setBackgroundPaint(EstilosUI.BLANCO_TARJETA);
        barChart.getTitle().setFont(EstilosUI.FUENTE_SUBTITULO);
        barChart.getTitle().setPaint(EstilosUI.TEXTO_OSCURO);

        CategoryPlot plotBarras = barChart.getCategoryPlot();
        plotBarras.setBackgroundPaint(EstilosUI.BLANCO_TARJETA);
        plotBarras.setOutlineVisible(false);
        plotBarras.setRangeGridlinePaint(EstilosUI.BORDE_SUAVE);

        CategoryAxis domainAxis = plotBarras.getDomainAxis();
        domainAxis.setCategoryLabelPositions(CategoryLabelPositions.UP_45);
        domainAxis.setMaximumCategoryLabelWidthRatio(0.95f);

        BarRenderer barRenderer = (BarRenderer) plotBarras.getRenderer();
        barRenderer.setSeriesPaint(0, EstilosUI.KPI_AZUL);
        barRenderer.setDefaultToolTipGenerator(new StandardCategoryToolTipGenerator(
                "{1}: ${2} millones", NumberFormat.getNumberInstance()
        ));

        contenedorBarras.removeAll();
        ChartPanel panelBarras = new ChartPanel(barChart);
        panelBarras.setDisplayToolTips(true);
        panelBarras.setOpaque(false);
        contenedorBarras.add(panelBarras, BorderLayout.CENTER);

        contenedorLineas.revalidate();
        contenedorLineas.repaint();
        contenedorBarras.revalidate();
        contenedorBarras.repaint();
    }
}
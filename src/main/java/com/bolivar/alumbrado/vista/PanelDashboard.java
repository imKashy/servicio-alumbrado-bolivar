package com.bolivar.alumbrado.vista;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.renderer.category.LineAndShapeRenderer;
import org.jfree.data.category.DefaultCategoryDataset;

import com.bolivar.alumbrado.servicio.ResumenAnualMunicipio;
import com.bolivar.alumbrado.servicio.ResumenMunicipioPeriodo;
import com.bolivar.alumbrado.servicio.ServicioAnalisisAlumbrado;

public class PanelDashboard extends JPanel { // Clase que representa el panel principal del dashboard, mostrando KPIs globales, evolución histórica de facturación y un mapa interactivo de los municipios de Bolívar, con diseño moderno y consistente

    public PanelDashboard(ServicioAnalisisAlumbrado servicio) {
        setLayout(new BorderLayout(16, 16));
        setBackground(EstilosUI.FONDO_PRINCIPAL);
        setBorder(new EmptyBorder(20, 22, 20, 22));

        // 1. Encabezado + 4 Tarjetas KPI modernas
        JPanel panelSuperior = new JPanel(new BorderLayout(0, 14));
        panelSuperior.setOpaque(false);

        JPanel panelTitulo = new JPanel(new GridLayout(2, 1, 0, 2));
        panelTitulo.setOpaque(false);
        JLabel lblTitulo = new JLabel("Bienvenido al sistema de información");
        lblTitulo.setFont(EstilosUI.FUENTE_TITULO_APP);
        lblTitulo.setForeground(EstilosUI.TEXTO_OSCURO);
        JLabel lblSub = new JLabel("Análisis histórico de facturación de energía para alumbrado público en Bolívar (2015 – 2025) | Fuente: SUI");
        lblSub.setFont(EstilosUI.FUENTE_NORMAL);
        lblSub.setForeground(EstilosUI.TEXTO_SECUNDARIO);
        panelTitulo.add(lblTitulo);
        panelTitulo.add(lblSub);
        panelSuperior.add(panelTitulo, BorderLayout.NORTH);

        List<ResumenMunicipioPeriodo> ranking = servicio.compararMunicipiosEnPeriodo(Set.of(), 2015, 2025);
        Map<Integer, Double> serieGrupo = servicio.calcularEvolucionTotalGrupo(Set.of(), 2015, 2025);

        double granTotal = ranking.stream().mapToDouble(ResumenMunicipioPeriodo::getTotalAcumuladoPeriodo).sum();
        int anioPico = 2025;
        double valorPico = 0;
        for (Map.Entry<Integer, Double> e : serieGrupo.entrySet()) {
            if (e.getValue() > valorPico) {
                valorPico = e.getValue();
                anioPico = e.getKey();
            }
        }

        double sumaVariaciones = 0;
        int conteoVar = 0;
        for (ResumenMunicipioPeriodo r : ranking) {
            List<ResumenAnualMunicipio> anual = servicio.calcularEvolucionAnualMunicipio(r.getMunicipio().getNombre(), 2015, 2025);
            for (ResumenAnualMunicipio a : anual) {
                if (a.getVariacionPorcentualAnual() != null) {
                    sumaVariaciones += a.getVariacionPorcentualAnual();
                    conteoVar++;
                }
            }
        }
        double varPromedio = conteoVar > 0 ? (sumaVariaciones / conteoVar) : 0;

        JPanel gridKpis = new JPanel(new GridLayout(1, 4, 15, 0));
        gridKpis.setOpaque(false);
        gridKpis.add(EstilosUI.crearTarjetaKPI(
                "Total municipios",
                new JLabel(String.valueOf(ranking.size())),
                new JLabel("Subregión Loba - Bolívar"),
                EstilosUI.KPI_AZUL));
        gridKpis.add(EstilosUI.crearTarjetaKPI(
                "Facturación total del grupo",
                new JLabel(EstilosUI.formatearMoneda(granTotal)),
                new JLabel("Acumulado 2015 – 2025"),
                EstilosUI.KPI_VERDE));
        gridKpis.add(EstilosUI.crearTarjetaKPI(
                "Variación promedio anual",
                new JLabel(String.format("%+.2f%%", varPromedio)),
                new JLabel("Promedio interanual válido"),
                EstilosUI.KPI_MORADO));
        gridKpis.add(EstilosUI.crearTarjetaKPI(
                "Año de mayor facturación",
                new JLabel(String.valueOf(anioPico)),
                new JLabel(EstilosUI.formatearMoneda(valorPico)),
                EstilosUI.KPI_NARANJA));

        panelSuperior.add(gridKpis, BorderLayout.CENTER);
        add(panelSuperior, BorderLayout.NORTH);

        // 2. Centro: Gráfico de evolución + Mapa interactivo de municipios
        JPanel panelCentro = new JPanel(new GridLayout(1, 2, 16, 0));
        panelCentro.setOpaque(false);

        panelCentro.add(crearPanelGraficoEvolucion(serieGrupo));
        panelCentro.add(crearPanelMapaCompacto(servicio, ranking));

        add(panelCentro, BorderLayout.CENTER);
    }

    private JPanel crearPanelGraficoEvolucion(Map<Integer, Double> serieGrupo) {
        DefaultCategoryDataset dataset = new DefaultCategoryDataset();
        for (Map.Entry<Integer, Double> entry : serieGrupo.entrySet()) {
            dataset.addValue(entry.getValue() / 1_000_000.0, "Facturación Grupo", String.valueOf(entry.getKey()));
        }

        JFreeChart chart = ChartFactory.createLineChart(
                "Evolución de la facturación total (grupo)",
                "Vigencia",
                "Millones de pesos ($)",
                dataset,
                PlotOrientation.VERTICAL,
                false, true, false
        );
        chart.setBackgroundPaint(EstilosUI.BLANCO_TARJETA);
        chart.getTitle().setFont(EstilosUI.FUENTE_SUBTITULO);
        chart.getTitle().setPaint(EstilosUI.TEXTO_OSCURO);

        CategoryPlot plot = chart.getCategoryPlot();
        plot.setBackgroundPaint(EstilosUI.BLANCO_TARJETA);
        plot.setOutlineVisible(false);
        plot.setRangeGridlinePaint(EstilosUI.BORDE_SUAVE);

        LineAndShapeRenderer renderer = (LineAndShapeRenderer) plot.getRenderer();
        renderer.setSeriesPaint(0, EstilosUI.KPI_AZUL);
        renderer.setSeriesStroke(0, new BasicStroke(2.8f));
        renderer.setDefaultShapesVisible(true);

        JPanel tarjeta = EstilosUI.crearTarjetaModerna(new BorderLayout(), 12);
        ChartPanel chartPanel = new ChartPanel(chart);
        chartPanel.setOpaque(false);
        tarjeta.add(chartPanel, BorderLayout.CENTER);
        return tarjeta;
    }

    private JPanel crearPanelMapaCompacto(ServicioAnalisisAlumbrado servicio, List<ResumenMunicipioPeriodo> ranking) {
        JPanel contenedor = EstilosUI.crearTarjetaModerna(new BorderLayout(8, 10), 14);

        JLabel lblTitulo = new JLabel("Municipios del grupo (Clic en un marcador para ver detalles)");
        lblTitulo.setFont(EstilosUI.FUENTE_SECCION);
        lblTitulo.setForeground(EstilosUI.TEXTO_OSCURO);
        contenedor.add(lblTitulo, BorderLayout.NORTH);

        Map<String, Double> valores = new HashMap<>();
        for (ResumenMunicipioPeriodo r : ranking) {
            valores.put(r.getMunicipio().getNombre(), r.getTotalAcumuladoPeriodo());
        }

        MapaBolivarCanvas mapa = new MapaBolivarCanvas(true);
        mapa.setDatos(valores, null, null);
        mapa.setOnMunicipioClick(muni -> {
            DialogoDetalleMunicipio dlg = new DialogoDetalleMunicipio(
                    SwingUtilities.getWindowAncestor(this), servicio, muni, 2015, 2025);
            dlg.setVisible(true);
        });

        contenedor.add(mapa, BorderLayout.CENTER);
        return contenedor;
    }
}
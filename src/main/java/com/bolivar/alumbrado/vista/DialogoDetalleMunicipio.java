package com.bolivar.alumbrado.vista;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.util.List;
import java.util.Set;

import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

import com.bolivar.alumbrado.modelo.RegistroAlumbrado;
import com.bolivar.alumbrado.servicio.ResumenAnualMunicipio;
import com.bolivar.alumbrado.servicio.ResumenMunicipioPeriodo;
import com.bolivar.alumbrado.servicio.ServicioAnalisisAlumbrado;

public class DialogoDetalleMunicipio extends JDialog { // Clase que representa un diálogo modal para mostrar el detalle de un municipio específico, incluyendo KPIs, evolución anual y registros mensuales, con diseño moderno y consistente

    public DialogoDetalleMunicipio(Window owner, ServicioAnalisisAlumbrado servicio, String nombreMunicipio, int anioInicio, int anioFin) {
        super(owner, "Detalle del Municipio: " + nombreMunicipio + " (" + anioInicio + " – " + anioFin + ")", ModalityType.APPLICATION_MODAL);
        setSize(940, 580);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout(14, 14));
        getContentPane().setBackground(EstilosUI.FONDO_PRINCIPAL);

        List<ResumenMunicipioPeriodo> resumenList = servicio.compararMunicipiosEnPeriodo(Set.of(nombreMunicipio), anioInicio, anioFin);
        List<ResumenAnualMunicipio> evolucion = servicio.calcularEvolucionAnualMunicipio(nombreMunicipio, anioInicio, anioFin);
        List<RegistroAlumbrado> registrosCrudos = servicio.filtrarRegistros(Set.of(nombreMunicipio), anioInicio, anioFin);

        // 1. Encabezado con tarjetas resumen redondeadas
        JPanel panelSuperior = new JPanel(new BorderLayout(10, 12));
        panelSuperior.setBackground(EstilosUI.FONDO_PRINCIPAL);
        panelSuperior.setBorder(new EmptyBorder(16, 18, 4, 18));

        String codigoDane = evolucion.isEmpty() ? "N/A" : evolucion.get(0).getMunicipio().getCodigoDane();
        JLabel lblTitulo = new JLabel("Código DANE: " + codigoDane + "   |   Municipio: " + nombreMunicipio + " (Bolívar)");
        lblTitulo.setFont(EstilosUI.FUENTE_SUBTITULO);
        lblTitulo.setForeground(EstilosUI.AZUL_OSCURO_HEADER);
        panelSuperior.add(lblTitulo, BorderLayout.NORTH);

        if (!resumenList.isEmpty()) {
            ResumenMunicipioPeriodo r = resumenList.get(0);
            JPanel gridKpis = new JPanel(new GridLayout(1, 4, 12, 0));
            gridKpis.setOpaque(false);
            gridKpis.add(EstilosUI.crearTarjetaKPIDestacada("Facturación Total Período", EstilosUI.formatearMoneda(r.getTotalAcumuladoPeriodo()), null, EstilosUI.KPI_AZUL));
            gridKpis.add(EstilosUI.crearTarjetaKPIDestacada("Promedio Anual (" + r.getVigenciasValidas() + " vig.)", EstilosUI.formatearMoneda(r.getPromedioAnual()), null, EstilosUI.KPI_VERDE));
            gridKpis.add(EstilosUI.crearTarjetaKPIDestacada("Variación Acumulada", r.getVariacionAcumuladaFormateada(), null, EstilosUI.KPI_MORADO));
            gridKpis.add(EstilosUI.crearTarjetaKPIDestacada("Registros Reportados", registrosCrudos.size() + " meses", null, EstilosUI.KPI_NARANJA));
            panelSuperior.add(gridKpis, BorderLayout.CENTER);
        }
        add(panelSuperior, BorderLayout.NORTH);

        // 2. Pestañas dentro de una tarjeta moderna redondeada
        JPanel envoltorioTabs = new JPanel(new BorderLayout());
        envoltorioTabs.setOpaque(false);
        envoltorioTabs.setBorder(new EmptyBorder(0, 18, 18, 18));

        JPanel cardTabs = EstilosUI.crearTarjetaModerna(new BorderLayout(), 10);
        JTabbedPane tabs = new JTabbedPane();

        DefaultTableModel modAnual = new DefaultTableModel(
                new String[]{"Vigencia", "Meses Reportados", "Consumo (kWh)", "Facturación Consumo", "Facturación Total", "Variación Anual"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        for (ResumenAnualMunicipio a : evolucion) {
            modAnual.addRow(new Object[]{
                a.getAnio(),
                a.getMesesReportados(),
                EstilosUI.formatearNumero(a.getConsumoTotalKwh()),
                EstilosUI.formatearMoneda(a.getFacturacionConsumo()),
                EstilosUI.formatearMoneda(a.getFacturacionTotal()),
                a.getVariacionFormateada()
            });
        }
        JTable tblAnual = new JTable(modAnual);
        JScrollPane scrollAnual = new JScrollPane(tblAnual);
        scrollAnual.setBorder(new EmptyBorder(0, 0, 0, 0));
        tabs.addTab("Evolución Anual (" + evolucion.size() + " vigencias)", scrollAnual);

        DefaultTableModel modCrudos = new DefaultTableModel(
                new String[]{"Período", "Empresa Comercializadora", "Tipo Usuario", "Suscriptores", "Consumo (kWh)", "Facturación Total"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        for (RegistroAlumbrado reg : registrosCrudos) {
            modCrudos.addRow(new Object[]{
                reg.getPeriodoTexto(),
                reg.getEmpresa(),
                reg.getTipoUsuario(),
                reg.getNumeroSuscriptores(),
                EstilosUI.formatearNumero(reg.getConsumoTotalKwh()),
                EstilosUI.formatearMoneda(reg.getFacturacionTotal())
            });
        }
        JTable tblCrudos = new JTable(modCrudos);
        JScrollPane scrollCrudos = new JScrollPane(tblCrudos);
        scrollCrudos.setBorder(new EmptyBorder(0, 0, 0, 0));
        tabs.addTab("Registros Mensuales Fuente (" + registrosCrudos.size() + ")", scrollCrudos);

        cardTabs.add(tabs, BorderLayout.CENTER);
        envoltorioTabs.add(cardTabs, BorderLayout.CENTER);
        add(envoltorioTabs, BorderLayout.CENTER);
    }
}
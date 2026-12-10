package com.bolivar.alumbrado.vista;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.text.NumberFormat;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

import com.bolivar.alumbrado.modelo.RegistroAlumbrado;
import com.bolivar.alumbrado.servicio.ServicioAnalisisAlumbrado;

public class PanelMapaTerritorial extends JPanel { // Clase que representa un panel interactivo con un mapa territorial de Bolívar, mostrando los 9 municipios estudiados, con pines pulsantes, leyenda, resumen de facturación y consumo, y opciones de zoom y filtrado por vigencia, utilizando diseño moderno y consistente

    private final ServicioAnalisisAlumbrado servicio;
    private final MapaBolivarCanvas mapaCanvas;
    private final JComboBox<String> cmbVigencia;

    private final JLabel lblMuniActivo;
    private final JLabel lblFacturacionMuni;
    private final JLabel lblConsumoMuni;
    private final JLabel lblRegistrosMuni;

    private final NumberFormat formatoMoneda;
    private final NumberFormat formatoEntero;

    public PanelMapaTerritorial(ServicioAnalisisAlumbrado servicio) {
        this.servicio = servicio;

        this.formatoMoneda = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-CO"));
        this.formatoMoneda.setMaximumFractionDigits(0);
        this.formatoEntero = NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-CO"));

        setLayout(new BorderLayout(16, 16));
        setBackground(EstilosUI.FONDO_PRINCIPAL);
        setBorder(new EmptyBorder(18, 20, 18, 20));

        // 1. Barra superior redondeada
        JPanel barraSuperior = EstilosUI.crearTarjetaModerna(new BorderLayout(12, 8), 14);

        JPanel bloqueTitulo = new JPanel();
        bloqueTitulo.setOpaque(false);
        bloqueTitulo.setLayout(new BoxLayout(bloqueTitulo, BoxLayout.Y_AXIS));

        JLabel lblTituloMapa = new JLabel("Mapa Territorial de Bolívar (Subregión Estudiada)");
        lblTituloMapa.setFont(EstilosUI.FUENTE_SUBTITULO);
        lblTituloMapa.setForeground(EstilosUI.TEXTO_OSCURO);

        JLabel lblSubMapa = new JLabel("Haz clic sobre cualquier marcador municipal para inspeccionar su historial.");
        lblSubMapa.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblSubMapa.setForeground(EstilosUI.TEXTO_SECUNDARIO);

        bloqueTitulo.add(lblTituloMapa);
        bloqueTitulo.add(lblSubMapa);

        JPanel controles = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        controles.setOpaque(false);

        mapaCanvas = new MapaBolivarCanvas(false);
        mapaCanvas.setOnMunicipioClick(this::abrirDetalleMunicipio);

        BotonInteractivo btnVerBolivar = new BotonInteractivo("Ver Bolívar completo", EstilosUI.AZUL_MENU_LATERAL, 14, false);
        BotonInteractivo btnEnfocarSubregion = new BotonInteractivo("Enfocar 9 municipios", EstilosUI.KPI_NARANJA, 14, false);

        btnVerBolivar.addActionListener(e -> mapaCanvas.restablecerVista());
        btnEnfocarSubregion.addActionListener(e -> mapaCanvas.enfocarSubregionEstudiada());

        cmbVigencia = new JComboBox<>();
        cmbVigencia.addItem("Todos los años (2015–2025)");
        for (int y = 2025; y >= 2015; y--) {
            cmbVigencia.addItem(String.valueOf(y));
        }
        cmbVigencia.addActionListener(e -> actualizarMapa());

        controles.add(btnVerBolivar);
        controles.add(btnEnfocarSubregion);
        JLabel lblVig = new JLabel("Vigencia:");
        lblVig.setFont(EstilosUI.FUENTE_MENU);
        controles.add(lblVig);
        controles.add(cmbVigencia);

        barraSuperior.add(bloqueTitulo, BorderLayout.WEST);
        barraSuperior.add(controles, BorderLayout.EAST);
        add(barraSuperior, BorderLayout.NORTH);

        // 2. Centro: Tarjeta del mapa + Panel lateral
        JPanel centro = new JPanel(new BorderLayout(16, 0));
        centro.setOpaque(false);

        JPanel marcoMapa = EstilosUI.crearTarjetaModerna(new BorderLayout(), 8);
        marcoMapa.add(mapaCanvas, BorderLayout.CENTER);
        centro.add(marcoMapa, BorderLayout.CENTER);

        // 3. Panel lateral derecho
        JPanel panelLateral = new JPanel();
        panelLateral.setLayout(new BoxLayout(panelLateral, BoxLayout.Y_AXIS));
        panelLateral.setOpaque(false);
        panelLateral.setPreferredSize(new Dimension(295, 0));

        // Tarjeta Leyenda
        JPanel cardLeyenda = EstilosUI.crearTarjetaModerna(null, 16);
        cardLeyenda.setLayout(new BoxLayout(cardLeyenda, BoxLayout.Y_AXIS));
        cardLeyenda.setMaximumSize(new Dimension(295, 175));

        JLabel titLeyenda = new JLabel("LEYENDA DEL MAPA");
        titLeyenda.setFont(EstilosUI.FUENTE_KPI_TITULO);
        titLeyenda.setForeground(EstilosUI.TEXTO_SECUNDARIO);
        cardLeyenda.add(titLeyenda);
        cardLeyenda.add(Box.createVerticalStrut(10));
        cardLeyenda.add(crearItemLeyenda(new Color(217, 119, 6), "Municipios de Bolívar (9)"));
        cardLeyenda.add(Box.createVerticalStrut(8));
        cardLeyenda.add(crearItemLeyenda(new Color(20, 83, 105), "Municipio seleccionado"));
        cardLeyenda.add(Box.createVerticalStrut(10));

        JLabel notaZoom = new JLabel("<html><small style='color:#5C5349;'>Arrastra con el mouse para mover y usa la rueda para acercar.</small></html>");
        cardLeyenda.add(notaZoom);

        // Tarjeta Resumen Departamental / Municipal
        JPanel cardResumen = EstilosUI.crearTarjetaModerna(null, 16);
        cardResumen.setLayout(new BoxLayout(cardResumen, BoxLayout.Y_AXIS));
        cardResumen.setMaximumSize(new Dimension(295, 290));

        JLabel titResumen = new JLabel("CONSOLIDADO EN VIGENCIA");
        titResumen.setFont(EstilosUI.FUENTE_KPI_TITULO);
        titResumen.setForeground(EstilosUI.TEXTO_SECUNDARIO);

        lblMuniActivo = new JLabel("9 municipios de Bolívar");
        lblMuniActivo.setFont(EstilosUI.FUENTE_SECCION);
        lblMuniActivo.setForeground(EstilosUI.AZUL_MENU_LATERAL);

        lblFacturacionMuni = new JLabel("$0");
        lblFacturacionMuni.setFont(new Font("Segoe UI", Font.BOLD, 19));
        lblFacturacionMuni.setForeground(EstilosUI.KPI_VERDE);

        lblConsumoMuni = new JLabel("0 kWh");
        lblConsumoMuni.setFont(new Font("Segoe UI", Font.BOLD, 16));
        lblConsumoMuni.setForeground(EstilosUI.KPI_AZUL);

        lblRegistrosMuni = new JLabel("0 cortes auditados");
        lblRegistrosMuni.setFont(EstilosUI.FUENTE_NORMAL);
        lblRegistrosMuni.setForeground(EstilosUI.TEXTO_SECUNDARIO);

        cardResumen.add(titResumen);
        cardResumen.add(Box.createVerticalStrut(6));
        cardResumen.add(lblMuniActivo);
        cardResumen.add(Box.createVerticalStrut(12));
        cardResumen.add(new JLabel("Facturación Total:"));
        cardResumen.add(lblFacturacionMuni);
        cardResumen.add(Box.createVerticalStrut(10));
        cardResumen.add(new JLabel("Consumo Total:"));
        cardResumen.add(lblConsumoMuni);
        cardResumen.add(Box.createVerticalStrut(10));
        cardResumen.add(lblRegistrosMuni);

        panelLateral.add(cardLeyenda);
        panelLateral.add(Box.createVerticalStrut(14));
        panelLateral.add(cardResumen);
        panelLateral.add(Box.createVerticalGlue());

        centro.add(panelLateral, BorderLayout.EAST);
        add(centro, BorderLayout.CENTER);

        actualizarMapa();
    }

    private JPanel crearItemLeyenda(Color color, String texto) {
        JPanel fila = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        fila.setOpaque(false);
        JPanel circulo = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color);
                g2.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
                g2.setColor(Color.WHITE);
                g2.drawOval(0, 0, getWidth() - 1, getHeight() - 1);
                g2.dispose();
            }
        };
        circulo.setOpaque(false);
        circulo.setPreferredSize(new Dimension(14, 14));
        JLabel lbl = new JLabel(texto);
        lbl.setFont(EstilosUI.FUENTE_NORMAL);
        fila.add(circulo);
        fila.add(lbl);
        return fila;
    }

    private void actualizarMapa() {
        int[] rango = obtenerRangoAniosSeleccionado();
        List<RegistroAlumbrado> filtrados = servicio.filtrarRegistros(Set.of(), rango[0], rango[1]);

        Map<String, Double> fact = new HashMap<>();
        Map<String, Double> cons = new HashMap<>();
        Map<String, Integer> regs = new HashMap<>();

        double totalFact = 0;
        double totalKwh = 0;
        int totalRegs = 0;

        for (RegistroAlumbrado r : filtrados) {
            String muni = r.getMunicipio().getNombre();
            fact.merge(muni, r.getFacturacionTotal(), Double::sum);
            cons.merge(muni, r.getConsumoTotalKwh(), Double::sum);
            regs.merge(muni, 1, Integer::sum);

            totalFact += r.getFacturacionTotal();
            totalKwh += r.getConsumoTotalKwh();
            totalRegs++;
        }

        mapaCanvas.setDatos(fact, cons, regs);
        lblFacturacionMuni.setText(formatoMoneda.format(totalFact));
        lblConsumoMuni.setText(formatoEntero.format(totalKwh) + " kWh");
        lblRegistrosMuni.setText(formatoEntero.format(totalRegs) + " cortes auditados");
    }

    private int[] obtenerRangoAniosSeleccionado() {
        Object sel = cmbVigencia.getSelectedItem();
        if (sel == null || sel.toString().startsWith("Todos")) {
            return new int[]{2015, 2025};
        }
        int anio = Integer.parseInt(sel.toString());
        return new int[]{anio, anio};
    }

    private void abrirDetalleMunicipio(String nombreMunicipio) {
        int[] rango = obtenerRangoAniosSeleccionado();
        new DialogoDetalleMunicipio(
                SwingUtilities.getWindowAncestor(this),
                servicio,
                nombreMunicipio,
                rango[0],
                rango[1]
        ).setVisible(true);
    }
}
package com.bolivar.alumbrado.vista;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.text.NumberFormat;
import java.util.Locale;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;

public class EstilosUI { // Clase que define los estilos visuales globales de la aplicación, incluyendo colores institucionales, tipografías unificadas y métodos para crear tarjetas modernas y KPI con diseño consistente

    // Paleta institucional moderna
    public static final Color AZUL_BARRA_SUPERIOR = new Color(19, 49, 92);     // #13315C
    public static final Color AZUL_OSCURO_HEADER  = new Color(19, 49, 92);
    public static final Color AZUL_MENU_LATERAL   = new Color(20, 83, 105);    // #145369 Petróleo
    public static final Color AZUL_MENU_ACTIVO    = new Color(30, 117, 147);   // #1E7593
    public static final Color AZUL_HOVER_MENU     = new Color(30, 117, 147);
    public static final Color FONDO_PRINCIPAL     = new Color(244, 246, 249);  // Gris-azul suave
    public static final Color BLANCO_TARJETA      = new Color(255, 255, 255);
    public static final Color BORDE_SUAVE         = new Color(224, 230, 237);
    public static final Color TEXTO_OSCURO        = new Color(35, 31, 27);
    public static final Color TEXTO_SECUNDARIO    = new Color(92, 83, 73);

    // Colores KPI
    public static final Color KPI_AZUL            = new Color(20, 83, 105);
    public static final Color KPI_VERDE           = new Color(30, 107, 82);    // #1E6B52 Esmeralda
    public static final Color KPI_NARANJA         = new Color(200, 138, 30);   // #C88A1E Dorado
    public static final Color KPI_MORADO          = new Color(91, 75, 138);

    // Tipografías unificadas
    public static final Font FUENTE_TITULO_APP    = new Font("Segoe UI", Font.BOLD, 19);
    public static final Font FUENTE_SUBTITULO     = new Font("Segoe UI", Font.BOLD, 15);
    public static final Font FUENTE_SECCION       = new Font("Segoe UI", Font.BOLD, 14);
    public static final Font FUENTE_MENU          = new Font("Segoe UI", Font.BOLD, 13);
    public static final Font FUENTE_NORMAL        = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font FUENTE_KPI_VALOR     = new Font("Segoe UI", Font.BOLD, 21);
    public static final Font FUENTE_KPI_TITULO    = new Font("Segoe UI", Font.BOLD, 11);

    private static final Locale LOCALE_COLOMBIA = Locale.forLanguageTag("es-CO");

    public static void configurarEstilosGlobales() {
        UIManager.put("defaultFont", FUENTE_NORMAL);
        UIManager.put("Panel.background", FONDO_PRINCIPAL);

        // Redondeo global de controles FlatLaf
        UIManager.put("Button.arc", 14);
        UIManager.put("Component.arc", 14);
        UIManager.put("TextComponent.arc", 14);
        UIManager.put("CheckBox.arc", 6);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.width", 10);
        UIManager.put("TabbedPane.tabArc", 12);

        // Estilo moderno para tablas
        UIManager.put("TableHeader.font", new Font("Segoe UI", Font.BOLD, 12));
        UIManager.put("TableHeader.background", new Color(238, 242, 246));
        UIManager.put("TableHeader.foreground", TEXTO_OSCURO);
        UIManager.put("TableHeader.height", 36);
        UIManager.put("Table.rowHeight", 32);
        UIManager.put("Table.showHorizontalLines", true);
        UIManager.put("Table.showVerticalLines", false);
        UIManager.put("Table.gridColor", new Color(235, 239, 244));
        UIManager.put("Table.selectionBackground", new Color(224, 240, 246));
        UIManager.put("Table.selectionForeground", TEXTO_OSCURO);
    }

    /**
     * Crea una tarjeta blanca con esquinas redondeadas (radio 18px) y sombra sutil.
     */
    public static JPanel crearTarjetaModerna(LayoutManager layout, int padding) {
        JPanel card = new JPanel(layout) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                g2.setColor(new Color(20, 35, 55, 12));
                g2.fillRoundRect(1, 3, w - 2, h - 3, 20, 20);
                g2.setColor(getBackground());
                g2.fillRoundRect(0, 0, w - 1, h - 2, 18, 18);
                g2.setColor(BORDE_SUAVE);
                g2.drawRoundRect(0, 0, w - 1, h - 2, 18, 18);
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBackground(BLANCO_TARJETA);
        card.setBorder(new EmptyBorder(padding, padding, padding, padding));
        return card;
    }

    /**
     * Crea una tarjeta KPI blanca redondeada con barra de acento lateral.
     */
    public static JPanel crearTarjetaKPI(String titulo, JLabel lblValor, JLabel lblSubtitulo, Color colorAcento) {
        JPanel card = crearTarjetaModerna(new BorderLayout(8, 6), 16);

        JPanel barraSuperior = new JPanel(new BorderLayout(8, 0));
        barraSuperior.setOpaque(false);

        JPanel pillColor = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(colorAcento);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 6, 6));
                g2.dispose();
            }
        };
        pillColor.setOpaque(false);
        pillColor.setPreferredSize(new Dimension(5, 20));

        JLabel lblTit = new JLabel(titulo.toUpperCase());
        lblTit.setFont(FUENTE_KPI_TITULO);
        lblTit.setForeground(TEXTO_SECUNDARIO);

        barraSuperior.add(pillColor, BorderLayout.WEST);
        barraSuperior.add(lblTit, BorderLayout.CENTER);

        lblValor.setFont(FUENTE_KPI_VALOR);
        lblValor.setForeground(colorAcento);

        lblSubtitulo.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblSubtitulo.setForeground(TEXTO_SECUNDARIO);

        card.add(barraSuperior, BorderLayout.NORTH);
        card.add(lblValor, BorderLayout.CENTER);
        card.add(lblSubtitulo, BorderLayout.SOUTH);
        return card;
    }

    /**
     * Crea una tarjeta KPI redondeada con fondo de color sólido (ideal para diálogos o encabezados).
     */
    public static JPanel crearTarjetaKPIDestacada(String titulo, String valor, String subtitulo, Color colorFondo) {
        JPanel card = new JPanel(new BorderLayout(4, 4)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(colorFondo);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(12, 14, 12, 14));

        JLabel lblTit = new JLabel(titulo.toUpperCase());
        lblTit.setFont(FUENTE_KPI_TITULO);
        lblTit.setForeground(new Color(230, 242, 255));

        JLabel lblVal = new JLabel(valor);
        lblVal.setFont(new Font("Segoe UI", Font.BOLD, 17));
        lblVal.setForeground(Color.WHITE);

        card.add(lblTit, BorderLayout.NORTH);
        card.add(lblVal, BorderLayout.CENTER);

        if (subtitulo != null && !subtitulo.isBlank()) {
            JLabel lblSub = new JLabel(subtitulo);
            lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            lblSub.setForeground(new Color(215, 232, 248));
            card.add(lblSub, BorderLayout.SOUTH);
        }
        return card;
    }

    public static String formatearMoneda(double valor) {
        NumberFormat nf = NumberFormat.getCurrencyInstance(LOCALE_COLOMBIA);
        nf.setMaximumFractionDigits(0);
        return nf.format(valor);
    }

    public static String formatearNumero(double valor) {
        NumberFormat nf = NumberFormat.getNumberInstance(LOCALE_COLOMBIA);
        nf.setMaximumFractionDigits(0);
        return nf.format(valor);
    }
}
package com.bolivar.alumbrado.vista;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.HeadlessException;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.function.Consumer;

import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.border.EmptyBorder;

import com.bolivar.alumbrado.datos.ExportadorCSV;
import com.bolivar.alumbrado.modelo.FuenteInformacion;
import com.bolivar.alumbrado.modelo.RegistroAlumbrado;
import com.bolivar.alumbrado.servicio.ServicioAnalisisAlumbrado;

public class PanelConfiguracion extends JPanel { // Clase que representa un panel de configuración del sistema, mostrando información de la fuente oficial de datos, auditoría de calidad y trazabilidad, con opciones para importar un nuevo Excel y exportar la base depurada en CSV

    public PanelConfiguracion(ServicioAnalisisAlumbrado servicio, List<RegistroAlumbrado> registros, Consumer<File> onImportarNuevoExcel) {
        setLayout(new BorderLayout(16, 16));
        setBackground(EstilosUI.FONDO_PRINCIPAL);
        setBorder(new EmptyBorder(20, 22, 20, 22));

        JLabel lblTitulo = new JLabel("Configuración del Sistema y Trazabilidad de Datos");
        lblTitulo.setFont(EstilosUI.FUENTE_TITULO_APP);
        lblTitulo.setForeground(EstilosUI.TEXTO_OSCURO);
        add(lblTitulo, BorderLayout.NORTH);

        JPanel gridCards = new JPanel(new GridLayout(1, 2, 16, 0));
        gridCards.setOpaque(false);

        // Tarjeta izquierda: Documentación de Fuente Oficial (RF-12) y Gestión (RF-08)
        JPanel cardFuente = EstilosUI.crearTarjetaModerna(new BorderLayout(10, 12), 18);

        JLabel lblF = new JLabel("Fuente Oficial y Administración de Datos (RF-08 / RF-12)");
        lblF.setFont(EstilosUI.FUENTE_SUBTITULO);
        lblF.setForeground(EstilosUI.TEXTO_OSCURO);
        cardFuente.add(lblF, BorderLayout.NORTH);

        FuenteInformacion fuente = registros.get(0).getFuente();
        JTextArea infoFuente = new JTextArea();
        infoFuente.setEditable(false);
        infoFuente.setLineWrap(true);
        infoFuente.setWrapStyleWord(true);
        infoFuente.setOpaque(false);
        infoFuente.setFont(EstilosUI.FUENTE_NORMAL);
        infoFuente.setForeground(EstilosUI.TEXTO_OSCURO);
        infoFuente.setText(
                "• Entidad responsable: " + fuente.getEntidadResponsable() + "\n\n" +
                "• Reporte consultado: " + fuente.getNombreReporte() + "\n\n" +
                "• Portal oficial SUI: " + fuente.getUrlOrigen() + "\n\n" +
                "• Archivo local cargado: " + fuente.getArchivoLocal() + "\n\n" +
                "• Fecha de extracción/carga: " + fuente.getFechaConsulta() + "\n\n" +
                "• Registros válidos en memoria: " + registros.size() + " registros mensuales depurados."
        );

        JScrollPane scrollFuente = new JScrollPane(infoFuente);
        scrollFuente.setBorder(new EmptyBorder(0, 0, 0, 0));
        scrollFuente.setOpaque(false);
        scrollFuente.getViewport().setOpaque(false);
        cardFuente.add(scrollFuente, BorderLayout.CENTER);

        JPanel panelBotones = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        panelBotones.setOpaque(false);

        BotonInteractivo btnCargarExcel = new BotonInteractivo("Importar nuevo Excel SUI (Admin)", EstilosUI.KPI_AZUL, 14, false); // Botón para importar un nuevo archivo Excel del SUI, protegido por clave de administrador (RF-08)
        btnCargarExcel.addActionListener(e -> {
            String clave = JOptionPane.showInputDialog(this,
                    "Ingrese la clave de administrador (admin2026) para reemplazar la fuente de datos:",
                    "Control de acceso (RF-08)", JOptionPane.QUESTION_MESSAGE);
            if ("admin2026".equals(clave)) {
                JFileChooser chooser = new JFileChooser();
                if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                    onImportarNuevoExcel.accept(chooser.getSelectedFile());
                }
            } else if (clave != null) {
                JOptionPane.showMessageDialog(this, "Clave incorrecta.", "Acceso denegado", JOptionPane.ERROR_MESSAGE);
            }
        });

        BotonInteractivo btnGuardarCsv = new BotonInteractivo("Exportar Base Depurada (.csv)", EstilosUI.KPI_VERDE, 14, false); // Botón para exportar la base de datos depurada en formato CSV, incluyendo todos los registros válidos y su trazabilidad (RF-09)
        btnGuardarCsv.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setSelectedFile(new File("alumbrado_bolivar_depurado.csv"));
            if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                try {
                    new ExportadorCSV().exportarRegistrosDepurados(registros, chooser.getSelectedFile().getAbsolutePath());
                    JOptionPane.showMessageDialog(this, "Archivo CSV guardado exitosamente.");
                } catch (HeadlessException | IOException ex) {
                    JOptionPane.showMessageDialog(this, "Error al guardar CSV: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        panelBotones.add(btnCargarExcel);
        panelBotones.add(btnGuardarCsv);
        cardFuente.add(panelBotones, BorderLayout.SOUTH);

        // Tarjeta derecha: Auditoría de Calidad y Datos Faltantes (RF-09 / RF-11)
        JPanel cardAuditoria = EstilosUI.crearTarjetaModerna(new BorderLayout(10, 12), 18);

        JLabel lblA = new JLabel("Auditoría de Cobertura y Datos Faltantes (RF-11)");
        lblA.setFont(EstilosUI.FUENTE_SUBTITULO);
        lblA.setForeground(EstilosUI.TEXTO_OSCURO);
        cardAuditoria.add(lblA, BorderLayout.NORTH);

        JTextArea infoAuditoria = new JTextArea();
        infoAuditoria.setEditable(false);
        infoAuditoria.setLineWrap(true);
        infoAuditoria.setWrapStyleWord(true);
        infoAuditoria.setOpaque(false);
        infoAuditoria.setFont(EstilosUI.FUENTE_NORMAL);
        infoAuditoria.setForeground(EstilosUI.TEXTO_OSCURO);

        StringBuilder sb = new StringBuilder();
        sb.append("Regla de integridad: El sistema diferencia explícitamente entre un valor reportado en $0 y una vigencia/mes sin reporte en el SUI.\n\n");
        for (String h : servicio.auditarDatosFaltantes(2015, 2025)) {
            sb.append("• ").append(h).append("\n\n");
        }
        infoAuditoria.setText(sb.toString());
        infoAuditoria.setCaretPosition(0);

        JScrollPane scrollAud = new JScrollPane(infoAuditoria);
        scrollAud.setBorder(new EmptyBorder(0, 0, 0, 0));
        scrollAud.setOpaque(false);
        scrollAud.getViewport().setOpaque(false);
        cardAuditoria.add(scrollAud, BorderLayout.CENTER);

        gridCards.add(cardFuente);
        gridCards.add(cardAuditoria);
        add(gridCards, BorderLayout.CENTER);
    }
}
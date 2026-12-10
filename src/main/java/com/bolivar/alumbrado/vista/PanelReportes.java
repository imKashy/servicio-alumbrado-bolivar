package com.bolivar.alumbrado.vista;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.io.File;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

import com.bolivar.alumbrado.datos.ExportadorCSV;
import com.bolivar.alumbrado.datos.GeneradorReportes;
import com.bolivar.alumbrado.modelo.FuenteInformacion;
import com.bolivar.alumbrado.modelo.RegistroAlumbrado;
import com.bolivar.alumbrado.servicio.ResumenMunicipioPeriodo;
import com.bolivar.alumbrado.servicio.ServicioAnalisisAlumbrado;

public class PanelReportes extends JPanel { //Clase que representa un panel de generación de reportes, permitiendo al usuario seleccionar el alcance (municipio o grupo completo) y el intervalo de años, con opciones para exportar en PDF, Excel o CSV, y un historial de descargas recientes

    private final ServicioAnalisisAlumbrado servicio;
    private final List<RegistroAlumbrado> registros;
    private final JComboBox<String> cmbAlcance;
    private final JComboBox<Integer> cmbAnioInicio;
    private final JComboBox<Integer> cmbAnioFin;
    private final DefaultTableModel modeloHistorial;
    private final GeneradorReportes generador = new GeneradorReportes();

    public PanelReportes(ServicioAnalisisAlumbrado servicio, List<RegistroAlumbrado> registros, List<String> municipios, Consumer<File> onImportarNuevoExcel) {
        this.servicio = servicio;
        this.registros = registros;

        setLayout(new BorderLayout(16, 16));
        setBackground(EstilosUI.FONDO_PRINCIPAL);
        setBorder(new EmptyBorder(20, 22, 20, 22));

        // 1. Panel superior de parámetros del reporte redondeado
        JPanel panelParametros = EstilosUI.crearTarjetaModerna(new FlowLayout(FlowLayout.LEFT, 12, 4), 12);

        cmbAlcance = new JComboBox<>();
        cmbAlcance.addItem("Todos los municipios (Grupo completo)");
        for (String m : municipios) {
            cmbAlcance.addItem(m);
        }

        cmbAnioInicio = new JComboBox<>();
        cmbAnioFin = new JComboBox<>();
        for (int y = 2015; y <= 2025; y++) {
            cmbAnioInicio.addItem(y);
            cmbAnioFin.addItem(y);
        }
        cmbAnioInicio.setSelectedItem(2015);
        cmbAnioFin.setSelectedItem(2025);

        BotonInteractivo btnActualizarDatos = new BotonInteractivo("Actualizar fuente Excel (RF-08)", EstilosUI.AZUL_MENU_LATERAL, 14, false);
        btnActualizarDatos.addActionListener(e -> solicitarImportacionExcel(onImportarNuevoExcel));

        JLabel lblAlc = new JLabel("Alcance:");
        lblAlc.setFont(EstilosUI.FUENTE_MENU);
        JLabel lblDes = new JLabel("Desde:");
        lblDes.setFont(EstilosUI.FUENTE_MENU);
        JLabel lblHas = new JLabel("Hasta:");
        lblHas.setFont(EstilosUI.FUENTE_MENU);

        panelParametros.add(lblAlc);
        panelParametros.add(cmbAlcance);
        panelParametros.add(lblDes);
        panelParametros.add(cmbAnioInicio);
        panelParametros.add(lblHas);
        panelParametros.add(cmbAnioFin);
        panelParametros.add(btnActualizarDatos);

        add(panelParametros, BorderLayout.NORTH);

        // 2. Centro: Tarjetas de exportación + Historial de reportes generados
        JPanel centro = new JPanel(new BorderLayout(16, 16));
        centro.setOpaque(false);

        JPanel gridTarjetas = new JPanel(new GridLayout(1, 3, 16, 0));
        gridTarjetas.setOpaque(false);
        gridTarjetas.add(crearTarjetaExportacion(
                "Informe Analítico en PDF",
                "Incluye indicadores calculados, tabla comparativa, trazabilidad SUI y advertencias de datos faltantes.",
                "Descargar PDF",
                new Color(185, 45, 45),
                () -> exportar("PDF")
        ));
        gridTarjetas.add(crearTarjetaExportacion(
                "Libro de Resultados Excel (.xlsx)",
                "Exporta los indicadores consolidados por municipio listos para auditoría o tabulación.",
                "Descargar Excel",
                EstilosUI.KPI_VERDE,
                () -> exportar("XLSX")
        ));
        gridTarjetas.add(crearTarjetaExportacion(
                "Base de Datos Depurada (.csv)",
                "Exporta los registros limpios filtrados o el resumen tabular separado por punto y coma.",
                "Descargar CSV",
                EstilosUI.KPI_MORADO,
                () -> exportar("CSV")
        ));

        centro.add(gridTarjetas, BorderLayout.NORTH);

        // Tabla de historial de descargas redondeada
        JPanel panelHistorial = EstilosUI.crearTarjetaModerna(new BorderLayout(8, 10), 14);

        JLabel lblHist = new JLabel("Historial de reportes generados en esta sesión");
        lblHist.setFont(EstilosUI.FUENTE_SECCION);
        lblHist.setForeground(EstilosUI.TEXTO_OSCURO);
        panelHistorial.add(lblHist, BorderLayout.NORTH);

        modeloHistorial = new DefaultTableModel(
                new String[]{"Fecha y Hora", "Formato", "Alcance", "Período", "Archivo Guardado"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable tblHistorial = new JTable(modeloHistorial);
        JScrollPane scrollHist = new JScrollPane(tblHistorial);
        scrollHist.setBorder(new EmptyBorder(0, 0, 0, 0));
        panelHistorial.add(scrollHist, BorderLayout.CENTER);

        centro.add(panelHistorial, BorderLayout.CENTER);
        add(centro, BorderLayout.CENTER);
    }

    private JPanel crearTarjetaExportacion(String titulo, String descripcion, String textoBoton, Color colorBoton, Runnable accion) {
        JPanel card = EstilosUI.crearTarjetaModerna(new BorderLayout(10, 12), 18);

        JLabel lblTit = new JLabel(titulo);
        lblTit.setFont(EstilosUI.FUENTE_SUBTITULO);
        lblTit.setForeground(EstilosUI.TEXTO_OSCURO);

        JTextArea txtDesc = new JTextArea(descripcion);
        txtDesc.setEditable(false);
        txtDesc.setLineWrap(true);
        txtDesc.setWrapStyleWord(true);
        txtDesc.setOpaque(false);
        txtDesc.setFont(EstilosUI.FUENTE_NORMAL);
        txtDesc.setForeground(EstilosUI.TEXTO_SECUNDARIO);

        BotonInteractivo btn = new BotonInteractivo(textoBoton, colorBoton, 14, false);
        btn.addActionListener(e -> accion.run());

        card.add(lblTit, BorderLayout.NORTH);
        card.add(txtDesc, BorderLayout.CENTER);
        card.add(btn, BorderLayout.SOUTH);
        return card;
    }

    private void exportar(String formato) {
        int inicio = (Integer) cmbAnioInicio.getSelectedItem();
        int fin = (Integer) cmbAnioFin.getSelectedItem();
        if (inicio > fin) {
            JOptionPane.showMessageDialog(this, "El año inicial no puede ser mayor que el año final.", "Rango inválido", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String alcance = (String) cmbAlcance.getSelectedItem();
        Set<String> filtroMuni = (alcance == null || alcance.startsWith("Todos")) ? Set.of() : Set.of(alcance);

        JFileChooser chooser = new JFileChooser();
        String extension = formato.toLowerCase();
        chooser.setSelectedFile(new File("reporte_alumbrado_" + inicio + "_" + fin + "." + extension));

        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;

        File archivo = chooser.getSelectedFile();
        if (!archivo.getName().toLowerCase().endsWith("." + extension)) {
            archivo = new File(archivo.getAbsolutePath() + "." + extension);
        }

        try {
            List<ResumenMunicipioPeriodo> resumen = servicio.compararMunicipiosEnPeriodo(filtroMuni, inicio, fin);
            FuenteInformacion fuente = registros.get(0).getFuente();

            switch (formato) {
                case "PDF" -> generador.exportarInformePDF(
                        servicio, resumen, servicio.auditarDatosFaltantes(inicio, fin), fuente, inicio, fin, archivo.getAbsolutePath());
                case "XLSX" -> generador.exportarResumenExcel(
                        servicio, resumen, fuente, inicio, fin, archivo.getAbsolutePath());
                case "CSV" -> {
                    if (filtroMuni.isEmpty() && inicio == 2015 && fin == 2025) {
                        new ExportadorCSV().exportarRegistrosDepurados(registros, archivo.getAbsolutePath());
                    } else {
                        generador.exportarResumenCSV(resumen, archivo.getAbsolutePath());
                    }
                }
            }

            modeloHistorial.addRow(new Object[]{
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")),
                formato,
                alcance,
                inicio + " - " + fin,
                archivo.getAbsolutePath()
            });

            JOptionPane.showMessageDialog(this, "Reporte generado correctamente en:\n" + archivo.getAbsolutePath(),
                    "Exportación exitosa", JOptionPane.INFORMATION_MESSAGE);

        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error al generar reporte:\n" + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void solicitarImportacionExcel(Consumer<File> onImportarNuevoExcel) {
        String clave = JOptionPane.showInputDialog(this,
                "Control de acceso (RF-08): Ingrese la clave de administrador para actualizar datos:",
                "Validación de seguridad", JOptionPane.QUESTION_MESSAGE);

        if (clave == null) return;
        if (!clave.equals("admin2026")) {
            JOptionPane.showMessageDialog(this, "Clave incorrecta. No se modificaron los datos.",
                    "Acceso denegado", JOptionPane.ERROR_MESSAGE);
            return;
        }

        JFileChooser chooser = new JFileChooser();
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            onImportarNuevoExcel.accept(chooser.getSelectedFile());
        }
    }
}
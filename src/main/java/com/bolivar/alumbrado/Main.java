package com.bolivar.alumbrado;

/**
 *
 * @author Isaac Dariel Varela Moreno - 6902610001
 * @author David Alejandro Espinoza Ortiz - 6902510009
 * @author Diego Luis Albarracin - 6902510039
 */

import java.io.File;
import java.io.IOException;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

import com.bolivar.alumbrado.datos.LectorExcelSUI;
import com.bolivar.alumbrado.modelo.RegistroAlumbrado;
import com.bolivar.alumbrado.vista.EstilosUI;
import com.bolivar.alumbrado.vista.VentanaPrincipal;
import com.formdev.flatlaf.FlatLightLaf;

public class Main {
    private static VentanaPrincipal ventanaActual; // Variable para almacenar la instancia actual de VentanaPrincipal

    public static void main(String[] args) {
        FlatLightLaf.setup();
        EstilosUI.configurarEstilosGlobales();

        SwingUtilities.invokeLater(() -> {
            File archivoInicial = localizarArchivoExcel();
            if (archivoInicial != null) {
                abrirAplicacionConArchivo(archivoInicial);
            }
        });
    }

    private static File localizarArchivoExcel() { // Método para localizar el archivo Excel descargado del SUI (O3ExportXLS.xlsx)
        String[] rutasPosibles = {
            "datos/O3ExportXLS.xlsx",
            "sistema-alumbrado-bolivar/datos/O3ExportXLS.xlsx"
        };
        for (String ruta : rutasPosibles) {
            File f = Paths.get(ruta).toFile();
            if (f.exists()) return f;
        }

        JOptionPane.showMessageDialog(null,
                "Selecciona el archivo Excel descargado del SUI (O3ExportXLS.xlsx).",
                "Seleccionar base de datos", JOptionPane.INFORMATION_MESSAGE);
        JFileChooser chooser = new JFileChooser();
        if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
            return chooser.getSelectedFile();
        }
        return null;
    }

    private static void abrirAplicacionConArchivo(File archivoExcel) { // Método para abrir la aplicación con el archivo Excel seleccionado en caso de no localizarlo automaticamente
        try {
            LectorExcelSUI lector = new LectorExcelSUI();
            List<RegistroAlumbrado> registros = lector.cargarDesdeExcel(archivoExcel.getAbsolutePath());
            List<String> municipios = new ArrayList<>(lector.getMunicipiosCargados().keySet());

            if (ventanaActual != null) {
                ventanaActual.dispose();
            }
            ventanaActual = new VentanaPrincipal(registros, municipios, Main::abrirAplicacionConArchivo);
            ventanaActual.setVisible(true);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(null,
                    "Error al cargar el archivo Excel:\n" + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
package com.bolivar.alumbrado.datos;

import java.io.FileInputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import com.bolivar.alumbrado.modelo.FuenteInformacion;
import com.bolivar.alumbrado.modelo.Municipio;
import com.bolivar.alumbrado.modelo.RegistroAlumbrado;

public class LectorExcelSUI { // Clase para leer y procesar el archivo Excel descargado del SUI (O3ExportXLS.xlsx) y convertirlo en una lista de registros de alumbrado público

    private static final Map<String, Integer> MESES_ES = Map.ofEntries( // Mapeo de abreviaturas de meses en español a números de mes
        Map.entry("ene", 1), Map.entry("feb", 2), Map.entry("mar", 3),
        Map.entry("abr", 4), Map.entry("may", 5), Map.entry("jun", 6),
        Map.entry("jul", 7), Map.entry("ago", 8), Map.entry("sep", 9),
        Map.entry("oct", 10), Map.entry("nov", 11), Map.entry("dic", 12)
    );

    private final Map<String, Municipio> cacheMunicipios = new LinkedHashMap<>(); // Cache para almacenar los municipios ya procesados y evitar duplicados
    private final List<String> advertenciasValidacion = new ArrayList<>(); // Lista para almacenar advertencias de validación durante la carga del archivo Excel

    public List<RegistroAlumbrado> cargarDesdeExcel(String rutaArchivo) throws IOException { // Método principal para cargar los registros de alumbrado público desde el archivo Excel y devolverlos como una lista de objetos RegistroAlumbrado
        List<RegistroAlumbrado> registros = new ArrayList<>();
        cacheMunicipios.clear();
        advertenciasValidacion.clear();

        FuenteInformacion fuente = new FuenteInformacion(
            "Facturación y Consumo Energía Eléctrica - Alumbrado Público (2015-2025)",
            "Superintendencia de Servicios Públicos Domiciliarios (SUI)",
            "https://sui.superservicios.gov.co/Reportes-del-Sector/Energia",
            LocalDate.now(),
            rutaArchivo
        );

        try (FileInputStream fis = new FileInputStream(rutaArchivo); Workbook workbook = new XSSFWorkbook(fis)) { // Abrir el archivo Excel y procesar la primera hoja (Sheet 0) que contiene los datos de facturación y consumo de alumbrado público

            Sheet hoja = workbook.getSheetAt(0);
            DataFormatter formatter = new DataFormatter();

            String ultimoMesTexto = null;
            String ultimoMunicipioTexto = null;
            Set<String> llavesUnicas = new HashSet<>();

            // Las filas 0 y 1 son encabezados OLAP; los datos empiezan en la fila índice 2
            for (int i = 2; i <= hoja.getLastRowNum(); i++) {
                Row fila = hoja.getRow(i);
                if (fila == null) continue;

                String celdaMes = obtenerTextoCelda(fila.getCell(0), formatter);
                String celdaMuni = obtenerTextoCelda(fila.getCell(1), formatter);
                String empresa = obtenerTextoCelda(fila.getCell(2), formatter);
                String tipoUsuario = obtenerTextoCelda(fila.getCell(3), formatter);
                String estrato = obtenerTextoCelda(fila.getCell(4), formatter);

                // Forward-fill para celdas combinadas vacías
                if (!celdaMes.isEmpty()) {
                    ultimoMesTexto = celdaMes;
                }
                if (!celdaMuni.isEmpty()) {
                    ultimoMunicipioTexto = celdaMuni;
                }

                if (ultimoMesTexto == null || ultimoMunicipioTexto == null) continue;

                // Ignorar filas resumen "Suma" del reporte OLAP
                if (ultimoMunicipioTexto.equalsIgnoreCase("Suma") || empresa.equalsIgnoreCase("Suma")) {
                    continue;
                }

                int[] anioMes = parsearMesAnio(ultimoMesTexto);
                int anio = anioMes[0];
                int mes = anioMes[1];

                Municipio municipio = cacheMunicipios.computeIfAbsent(
                    ultimoMunicipioTexto.toUpperCase(),
                    Municipio::new
                );

                int suscriptores = (int) obtenerValorNumerico(fila.getCell(5));
                double consumoKwh = obtenerValorNumerico(fila.getCell(6));
                double facturacionConsumo = obtenerValorNumerico(fila.getCell(7));
                double facturacionTotal = obtenerValorNumerico(fila.getCell(8));

                // Validación de duplicados (RF-09)
                String llave = anio + "-" + mes + "|" + municipio.getNombre() + "|" + empresa + "|" + tipoUsuario;
                if (!llavesUnicas.add(llave)) {
                    advertenciasValidacion.add("Fila " + (i + 1) + ": Registro duplicado omitido -> " + llave);
                    continue;
                }

                // Registro de valores atípicos (consumo 0 o facturación negativa por reliquidación)
                if (facturacionTotal < 0) {
                    advertenciasValidacion.add("Fila " + (i + 1) + ": Facturación total negativa ($"
                        + facturacionTotal + ") en " + municipio.getNombre() + " (" + ultimoMesTexto + ")");
                }

                registros.add(new RegistroAlumbrado(
                    municipio, anio, mes, empresa, tipoUsuario, estrato,
                    suscriptores, consumoKwh, facturacionConsumo, facturacionTotal, fuente
                ));
            }
        }
        return registros;
    }

    public Map<String, Municipio> getMunicipiosCargados() { // Método para obtener un mapa de los municipios cargados desde el archivo Excel, con la clave siendo el nombre del municipio en mayúsculas y el valor siendo el objeto Municipio correspondiente
        return Collections.unmodifiableMap(cacheMunicipios);
    }

    public List<String> getAdvertenciasValidacion() { // Método para obtener la lista de advertencias de validación generadas durante la carga del archivo Excel, como registros duplicados o valores atípicos
        return Collections.unmodifiableList(advertenciasValidacion);
    }

    private String obtenerTextoCelda(Cell celda, DataFormatter formatter) { // Método auxiliar para obtener el texto de una celda, manejando celdas nulas y formateando el valor según el tipo de celda
        if (celda == null) return "";
        return formatter.formatCellValue(celda).trim();
    }

    private double obtenerValorNumerico(Cell celda) { // Método auxiliar para obtener el valor numérico de una celda, manejando celdas nulas y celdas con texto que representan números
        if (celda == null) return 0.0;
        if (celda.getCellType() == CellType.NUMERIC) {
            return celda.getNumericCellValue();
        }
        String texto = celda.toString().trim().replace(",", ".");
        if (texto.isEmpty()) return 0.0;
        return Double.parseDouble(texto);
    }

    private int[] parsearMesAnio(String texto) { // Método auxiliar para parsear un texto de mes y año en formato "mes / año" y devolver un arreglo con el año y el número de mes correspondiente
        // Formato esperado: "ene / 2015"
        String[] partes = texto.toLowerCase().split("/");
        String mesAbrev = partes[0].trim();
        int anio = Integer.parseInt(partes[1].trim());
        Integer mes = MESES_ES.get(mesAbrev);
        if (mes == null) {
            throw new IllegalArgumentException("Mes no reconocido en Excel: " + texto);
        }
        return new int[]{anio, mes};
    }
}
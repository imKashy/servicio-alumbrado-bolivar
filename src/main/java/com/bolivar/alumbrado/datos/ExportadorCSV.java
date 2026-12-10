package com.bolivar.alumbrado.datos;

import java.io.BufferedWriter;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

import com.bolivar.alumbrado.modelo.RegistroAlumbrado;

public class ExportadorCSV {

    public void exportarRegistrosDepurados(List<RegistroAlumbrado> registros, String rutaCsv) throws IOException { // Método para exportar los registros depurados a un archivo CSV
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(rutaCsv), StandardCharsets.UTF_8))) {

            writer.write("codigo_dane;municipio;departamento;anio;mes;empresa;tipo_usuario;estrato;suscriptores;consumo_kwh;facturacion_consumo;facturacion_total;fuente;fecha_consulta");
            writer.newLine();

            for (RegistroAlumbrado r : registros) { // Iterar sobre cada registro y escribirlo en el archivo CSV
                String linea = String.format(Locale.US,
                    "%s;%s;%s;%d;%d;%s;%s;%s;%d;%.2f;%.2f;%.2f;%s;%s",
                    r.getMunicipio().getCodigoDane(),
                    r.getMunicipio().getNombre(),
                    r.getMunicipio().getDepartamento(),
                    r.getAnio(),
                    r.getMes(),
                    r.getEmpresa(),
                    r.getTipoUsuario(),
                    r.getEstrato(),
                    r.getNumeroSuscriptores(),
                    r.getConsumoTotalKwh(),
                    r.getFacturacionConsumo(),
                    r.getFacturacionTotal(),
                    r.getFuente().getNombreReporte(),
                    r.getFuente().getFechaConsulta()
                );
                writer.write(linea);
                writer.newLine();
            }
        }
    }
}
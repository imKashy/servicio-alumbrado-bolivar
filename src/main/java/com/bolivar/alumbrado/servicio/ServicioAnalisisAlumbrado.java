package com.bolivar.alumbrado.servicio;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;

import com.bolivar.alumbrado.modelo.Municipio;
import com.bolivar.alumbrado.modelo.RegistroAlumbrado;

public class ServicioAnalisisAlumbrado { // Clase que proporciona servicios de análisis de registros de alumbrado público, incluyendo filtrado, cálculo de evolución anual, comparación territorial y auditoría de datos faltantes

    private final List<RegistroAlumbrado> registros;

    public ServicioAnalisisAlumbrado(List<RegistroAlumbrado> registros) {
        this.registros = new ArrayList<>(registros);
    }

    // RF-01, RF-02, RF-03, RF-06, RF-07: Consulta detallada filtrada
    public List<RegistroAlumbrado> filtrarRegistros(Set<String> nombresMunicipios, int anioInicio, int anioFin) { // Método que filtra los registros de alumbrado público según un conjunto de nombres de municipios y un rango de años, devolviendo una lista ordenada por año, mes y nombre del municipio
        return registros.stream()
                .filter(r -> r.getAnio() >= anioInicio && r.getAnio() <= anioFin)
                .filter(r -> nombresMunicipios == null || nombresMunicipios.isEmpty()
                        || nombresMunicipios.contains(r.getMunicipio().getNombre()))
                .sorted(Comparator.comparingInt(RegistroAlumbrado::getAnio)
                        .thenComparingInt(RegistroAlumbrado::getMes)
                        .thenComparing(r -> r.getMunicipio().getNombre()))
                .collect(Collectors.toList());
    }

    // 6.1 y 6.2: Evolución anual de un municipio con variación porcentual Vt
    public List<ResumenAnualMunicipio> calcularEvolucionAnualMunicipio(String nombreMunicipio, int anioInicio, int anioFin) { // Método que calcula la evolución anual de los registros de alumbrado público para un municipio específico en un rango de años, devolviendo una lista de resúmenes anuales con el consumo total, facturación y variación porcentual anual
        List<RegistroAlumbrado> filtrados = filtrarRegistros(Set.of(nombreMunicipio.toUpperCase()), anioInicio, anioFin);
        if (filtrados.isEmpty()) return Collections.emptyList();

        Municipio municipio = filtrados.get(0).getMunicipio();
        Map<Integer, List<RegistroAlumbrado>> porAnio = filtrados.stream()
                .collect(Collectors.groupingBy(RegistroAlumbrado::getAnio, TreeMap::new, Collectors.toList()));

        List<ResumenAnualMunicipio> resultado = new ArrayList<>();
        Double facturacionAnterior = null;
        Integer anioAnterior = null;

        for (Map.Entry<Integer, List<RegistroAlumbrado>> entry : porAnio.entrySet()) { // Itera sobre cada año y sus registros correspondientes, calculando el número de meses distintos reportados, la suma de consumo y facturación, y determinando la variación porcentual anual en comparación con el año anterior
            int anio = entry.getKey();
            List<RegistroAlumbrado> regsAnio = entry.getValue();

            int mesesDistintos = (int) regsAnio.stream().map(RegistroAlumbrado::getMes).distinct().count();
            double sumaKwh = regsAnio.stream().mapToDouble(RegistroAlumbrado::getConsumoTotalKwh).sum();
            double sumaFactConsumo = regsAnio.stream().mapToDouble(RegistroAlumbrado::getFacturacionConsumo).sum();
            double sumaFactTotal = regsAnio.stream().mapToDouble(RegistroAlumbrado::getFacturacionTotal).sum();

            Double vt = null;
            String nota;

            if (facturacionAnterior == null) {
                nota = "Año base";
            } else if (anioAnterior != null && anio - anioAnterior > 1) {
                nota = "Sin vigencia previa (" + (anio - 1) + ")";
            } else if (facturacionAnterior == 0) {
                nota = "No calculable (base $0)";
            } else {
                vt = ((sumaFactTotal - facturacionAnterior) / facturacionAnterior) * 100.0;
                nota = "OK";
            }

            resultado.add(new ResumenAnualMunicipio(
                    municipio, anio, mesesDistintos, sumaKwh, sumaFactConsumo, sumaFactTotal, vt, nota
            ));

            facturacionAnterior = sumaFactTotal;
            anioAnterior = anio;
        }
        return resultado;
    }

    // Evolución anual agregada de todo el grupo (para la gráfica de líneas del Dashboard)
    public Map<Integer, Double> calcularEvolucionTotalGrupo(Set<String> nombresMunicipios, int anioInicio, int anioFin) {
        List<RegistroAlumbrado> filtrados = filtrarRegistros(nombresMunicipios, anioInicio, anioFin);
        return filtrados.stream()
                .collect(Collectors.groupingBy(
                        RegistroAlumbrado::getAnio,
                        TreeMap::new,
                        Collectors.summingDouble(RegistroAlumbrado::getFacturacionTotal)
                ));
    }

    // 6.3, 6.4, 6.5 y 6.6: Comparación territorial entre municipios para un intervalo
    public List<ResumenMunicipioPeriodo> compararMunicipiosEnPeriodo(Set<String> nombresMunicipios, int anioInicio, int anioFin) {
        List<RegistroAlumbrado> filtrados = filtrarRegistros(nombresMunicipios, anioInicio, anioFin);
        double granTotalGrupo = filtrados.stream().mapToDouble(RegistroAlumbrado::getFacturacionTotal).sum();

        Set<String> municipiosUnicos = filtrados.stream()
                .map(r -> r.getMunicipio().getNombre())
                .collect(Collectors.toCollection(TreeSet::new));

        List<ResumenMunicipioPeriodo> comparativo = new ArrayList<>();

        for (String nombreMuni : municipiosUnicos) { // Itera sobre cada municipio único y calcula la evolución anual de facturación, total acumulado, promedio anual, vigencias válidas, variación acumulada y participación en el grupo, creando un resumen para cada municipio
            List<ResumenAnualMunicipio> serieAnual = calcularEvolucionAnualMunicipio(nombreMuni, anioInicio, anioFin);
            if (serieAnual.isEmpty()) continue;

            Municipio muni = serieAnual.get(0).getMunicipio();
            Map<Integer, Double> mapaAnioValor = serieAnual.stream()
                    .collect(Collectors.toMap(ResumenAnualMunicipio::getAnio, ResumenAnualMunicipio::getFacturacionTotal));

            double totalMuni = serieAnual.stream().mapToDouble(ResumenAnualMunicipio::getFacturacionTotal).sum();
            int vigenciasValidas = serieAnual.size();
            double promedioAnual = totalMuni / vigenciasValidas;

            Double valInicio = mapaAnioValor.get(anioInicio);
            Double valFin = mapaAnioValor.get(anioFin);

            Double va = null;
            String notaVa;
            if (valInicio == null || valFin == null) {
                notaVa = "No calculable (falta " + (valInicio == null ? anioInicio : anioFin) + ")";
            } else if (valInicio == 0) {
                notaVa = "No calculable (base $0)";
            } else {
                va = ((valFin - valInicio) / valInicio) * 100.0;
                notaVa = "OK";
            }

            double participacion = (granTotalGrupo > 0) ? (totalMuni / granTotalGrupo) * 100.0 : 0.0;

            comparativo.add(new ResumenMunicipioPeriodo( // Crea un objeto ResumenMunicipioPeriodo para cada municipio con los valores calculados y lo agrega a la lista comparativo
                    muni,
                    anioInicio,
                    anioFin,
                    valInicio != null ? valInicio : Double.NaN,
                    valFin != null ? valFin : Double.NaN,
                    totalMuni,
                    promedioAnual,
                    vigenciasValidas,
                    va,
                    notaVa,
                    participacion
            ));
        }

        // Ordenar de mayor a menor facturación total acumulada (ranking 6.6)
        comparativo.sort(Comparator.comparingDouble(ResumenMunicipioPeriodo::getTotalAcumuladoPeriodo).reversed());
        return comparativo;
    }

    // RF-11: Identificación de datos faltantes y cobertura incompleta
    public List<String> auditarDatosFaltantes(int anioInicio, int anioFin) {
        List<String> hallazgos = new ArrayList<>();

        Map<String, List<RegistroAlumbrado>> porMunicipio = registros.stream()
                .collect(Collectors.groupingBy(r -> r.getMunicipio().getNombre(), TreeMap::new, Collectors.toList()));

        for (Map.Entry<String, List<RegistroAlumbrado>> entry : porMunicipio.entrySet()) { // Itera sobre cada municipio y sus registros correspondientes, verificando la cobertura de años y meses reportados, y registrando hallazgos sobre periodos faltantes o cobertura incompleta
            String muni = entry.getKey();
            List<RegistroAlumbrado> regs = entry.getValue();

            Set<String> periodosPresentes = regs.stream()
                    .map(RegistroAlumbrado::getPeriodoTexto)
                    .collect(Collectors.toSet());

            int minAnio = regs.stream().mapToInt(RegistroAlumbrado::getAnio).min().orElse(anioInicio);
            int maxAnio = regs.stream().mapToInt(RegistroAlumbrado::getAnio).max().orElse(anioFin);

            if (minAnio > anioInicio) {
                hallazgos.add(String.format("%s: Sin reportes entre %d y %d (inicia cobertura en %d).",
                        muni, anioInicio, minAnio - 1, minAnio));
            }

            List<String> mesesFaltantesEnCobertura = new ArrayList<>();
            for (int y = Math.max(anioInicio, minAnio); y <= Math.min(anioFin, maxAnio); y++) {
                for (int m = 1; m <= 12; m++) {
                    String p = String.format("%04d-%02d", y, m);
                    if (!periodosPresentes.contains(p)) {
                        mesesFaltantesEnCobertura.add(p);
                    }
                }
            }

            if (!mesesFaltantesEnCobertura.isEmpty()) {
                hallazgos.add(String.format("%s: %d mes(es) sin reporte dentro de su rango (%d-%d) -> %s",
                        muni, mesesFaltantesEnCobertura.size(), minAnio, maxAnio, mesesFaltantesEnCobertura));
            }
        }
        return hallazgos;
    }
}
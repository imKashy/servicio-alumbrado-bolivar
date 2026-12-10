package com.bolivar.alumbrado.servicio;

import com.bolivar.alumbrado.modelo.Municipio;

public class ResumenAnualMunicipio { // Clase que representa un resumen anual de los registros de alumbrado público para un municipio específico, incluyendo el año, el número de meses reportados, el consumo total en kWh, la facturación por consumo, la facturación total, la variación porcentual anual y una nota sobre la variación
    private final Municipio municipio;
    private final int anio;
    private final int mesesReportados;
    private final double consumoTotalKwh;
    private final double facturacionConsumo;
    private final double facturacionTotal;
    private final Double variacionPorcentualAnual; // null si no existe año anterior o fue 0
    private final String notaVariacion;

    public ResumenAnualMunicipio(Municipio municipio, int anio, int mesesReportados, double consumoTotalKwh, double facturacionConsumo, double facturacionTotal, Double variacionPorcentualAnual, String notaVariacion) {
        this.municipio = municipio;
        this.anio = anio;
        this.mesesReportados = mesesReportados;
        this.consumoTotalKwh = consumoTotalKwh;
        this.facturacionConsumo = facturacionConsumo;
        this.facturacionTotal = facturacionTotal;
        this.variacionPorcentualAnual = variacionPorcentualAnual;
        this.notaVariacion = notaVariacion;
    }

    public Municipio getMunicipio() { return municipio; }
    public int getAnio() { return anio; }
    public int getMesesReportados() { return mesesReportados; }
    public double getConsumoTotalKwh() { return consumoTotalKwh; }
    public double getFacturacionConsumo() { return facturacionConsumo; }
    public double getFacturacionTotal() { return facturacionTotal; }
    public Double getVariacionPorcentualAnual() { return variacionPorcentualAnual; }
    public String getNotaVariacion() { return notaVariacion; }

    public String getVariacionFormateada() {
        if (variacionPorcentualAnual == null) {
            return notaVariacion;
        }
        return String.format("%+.2f%%", variacionPorcentualAnual);
    }
}
package com.bolivar.alumbrado.servicio;

import com.bolivar.alumbrado.modelo.Municipio;

public class ResumenMunicipioPeriodo { // Clase que representa un resumen de los registros de alumbrado público para un municipio específico en un período determinado, incluyendo el año inicial y final consultado, los valores correspondientes a esos años, el total acumulado del período, el promedio anual, el número de vigencias válidas, la variación acumulada y la participación del municipio en el grupo
    private final Municipio municipio;
    private final int anioInicialConsultado;
    private final int anioFinalConsultado;
    private final double valorAnioInicial;
    private final double valorAnioFinal;
    private final double totalAcumuladoPeriodo;
    private final double promedioAnual;
    private final int vigenciasValidas;
    private final Double variacionAcumulada; // null si falta año inicial o final
    private final String notaVariacionAcumulada;
    private final double participacionGrupoPorcentaje;

    public ResumenMunicipioPeriodo(Municipio municipio, int anioInicialConsultado, int anioFinalConsultado, double valorAnioInicial, double valorAnioFinal, double totalAcumuladoPeriodo, double promedioAnual, int vigenciasValidas, Double variacionAcumulada, String notaVariacionAcumulada, double participacionGrupoPorcentaje) {
        this.municipio = municipio;
        this.anioInicialConsultado = anioInicialConsultado;
        this.anioFinalConsultado = anioFinalConsultado;
        this.valorAnioInicial = valorAnioInicial;
        this.valorAnioFinal = valorAnioFinal;
        this.totalAcumuladoPeriodo = totalAcumuladoPeriodo;
        this.promedioAnual = promedioAnual;
        this.vigenciasValidas = vigenciasValidas;
        this.variacionAcumulada = variacionAcumulada;
        this.notaVariacionAcumulada = notaVariacionAcumulada;
        this.participacionGrupoPorcentaje = participacionGrupoPorcentaje;
    }

    public Municipio getMunicipio() { return municipio; }
    public int getAnioInicialConsultado() { return anioInicialConsultado; }
    public int getAnioFinalConsultado() { return anioFinalConsultado; }
    public double getValorAnioInicial() { return valorAnioInicial; }
    public double getValorAnioFinal() { return valorAnioFinal; }
    public double getTotalAcumuladoPeriodo() { return totalAcumuladoPeriodo; }
    public double getPromedioAnual() { return promedioAnual; }
    public int getVigenciasValidas() { return vigenciasValidas; }
    public Double getVariacionAcumulada() { return variacionAcumulada; }
    public String getNotaVariacionAcumulada() { return notaVariacionAcumulada; }
    public double getParticipacionGrupoPorcentaje() { return participacionGrupoPorcentaje; }

    public String getVariacionAcumuladaFormateada() {
        if (variacionAcumulada == null) {
            return notaVariacionAcumulada;
        }
        return String.format("%+.2f%%", variacionAcumulada);
    }
}
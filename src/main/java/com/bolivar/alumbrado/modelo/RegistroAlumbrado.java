package com.bolivar.alumbrado.modelo;

public class RegistroAlumbrado { // Clase que representa un registro de alumbrado público con sus atributos
    private final Municipio municipio;
    private final int anio;
    private final int mes;
    private final String empresa;
    private final String tipoUsuario;
    private final String estrato;
    private final int numeroSuscriptores;
    private final double consumoTotalKwh;
    private final double facturacionConsumo;
    private final double facturacionTotal;
    private final FuenteInformacion fuente;
    private final boolean esCalculado;

    public RegistroAlumbrado(Municipio municipio, int anio, int mes, String empresa, String tipoUsuario, String estrato, int numeroSuscriptores, double consumoTotalKwh, double facturacionConsumo, double facturacionTotal, FuenteInformacion fuente) {
        this.municipio = municipio;
        this.anio = anio;
        this.mes = mes;
        this.empresa = empresa;
        this.tipoUsuario = tipoUsuario;
        this.estrato = estrato;
        this.numeroSuscriptores = numeroSuscriptores;
        this.consumoTotalKwh = consumoTotalKwh;
        this.facturacionConsumo = facturacionConsumo;
        this.facturacionTotal = facturacionTotal;
        this.fuente = fuente;
        this.esCalculado = false;
    }

    public Municipio getMunicipio() { return municipio; }
    public int getAnio() { return anio; }
    public int getMes() { return mes; }
    public String getEmpresa() { return empresa; }
    public String getTipoUsuario() { return tipoUsuario; }
    public String getEstrato() { return estrato; }
    public int getNumeroSuscriptores() { return numeroSuscriptores; }
    public double getConsumoTotalKwh() { return consumoTotalKwh; }
    public double getFacturacionConsumo() { return facturacionConsumo; }
    public double getFacturacionTotal() { return facturacionTotal; }
    public FuenteInformacion getFuente() { return fuente; }
    public boolean isEsCalculado() { return esCalculado; }

    public String getPeriodoTexto() {
        return String.format("%04d-%02d", anio, mes);
    }

    @Override
    public String toString() {
        return String.format("[%s] %-18s | %-46s | Susc: %d | kWh: %,.0f | Fact. Total: $%,.2f", getPeriodoTexto(), municipio.getNombre(), empresa, numeroSuscriptores, consumoTotalKwh, facturacionTotal);
    }
}
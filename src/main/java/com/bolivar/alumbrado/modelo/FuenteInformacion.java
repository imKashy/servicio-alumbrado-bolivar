package com.bolivar.alumbrado.modelo;

import java.time.LocalDate;

public class FuenteInformacion { // Clase que representa la fuente de información de los registros de alumbrado público, incluyendo el nombre del reporte, la entidad responsable, la URL de origen, la fecha de consulta y el archivo local donde se encuentra almacenada la información
    private final String nombreReporte;
    private final String entidadResponsable;
    private final String urlOrigen;
    private final LocalDate fechaConsulta;
    private final String archivoLocal;

    public FuenteInformacion(String nombreReporte, String entidadResponsable, String urlOrigen, LocalDate fechaConsulta, String archivoLocal) {
        this.nombreReporte = nombreReporte;
        this.entidadResponsable = entidadResponsable;
        this.urlOrigen = urlOrigen;
        this.fechaConsulta = fechaConsulta;
        this.archivoLocal = archivoLocal;
    }

    public String getNombreReporte() { return nombreReporte; }
    public String getEntidadResponsable() { return entidadResponsable; }
    public String getUrlOrigen() { return urlOrigen; }
    public LocalDate getFechaConsulta() { return fechaConsulta; }
    public String getArchivoLocal() { return archivoLocal; }

    @Override
    public String toString() {
        return nombreReporte + " (" + entidadResponsable + " - Consulta: " + fechaConsulta + ")";
    }
}
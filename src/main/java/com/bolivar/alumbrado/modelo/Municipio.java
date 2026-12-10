package com.bolivar.alumbrado.modelo;

import java.util.Map;
import java.util.Objects;

public class Municipio { // Clase que representa un municipio con su código DANE, nombre y departamento. Incluye un mapa estático de códigos DANE para municipios específicos del departamento de Bolívar, Colombia
    private final String codigoDane;
    private final String nombre;
    private final String departamento;

    private static final Map<String, String> CODIGOS_DANE_BOLIVAR = Map.of( // Mapa estático que asocia nombres de municipios del departamento de Bolívar con sus respectivos códigos DANE
        "ALTOS DEL ROSARIO", "13030",
        "BARRANCO DE LOBA", "13074",
        "EL PENON", "13268",
        "HATILLO DE LOBA", "13300",
        "MARGARITA", "13440",
        "REGIDOR", "13580",
        "RIO VIEJO", "13600",
        "SAN FERNANDO", "13650",
        "SAN MARTIN DE LOBA", "13667"
    );

    public Municipio(String nombre) {
        this.nombre = nombre.trim().toUpperCase();
        this.departamento = "Bolívar";
        this.codigoDane = CODIGOS_DANE_BOLIVAR.getOrDefault(this.nombre, "13000");
    }

    public String getCodigoDane() { return codigoDane; }
    public String getNombre() { return nombre; }
    public String getDepartamento() { return departamento; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Municipio)) return false;
        Municipio that = (Municipio) o;
        return Objects.equals(nombre, that.nombre);
    }

    @Override
    public int hashCode() {
        return Objects.hash(nombre);
    }

    @Override
    public String toString() {
        return codigoDane + " - " + nombre + " (" + departamento + ")";
    }
}
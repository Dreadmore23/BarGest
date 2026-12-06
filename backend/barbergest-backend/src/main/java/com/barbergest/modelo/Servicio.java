package com.barbergest.modelo;

import java.math.BigDecimal;

/**
 * Modelo que representa los servicios de BarberGest.
 */
public class Servicio {

    private int idServicio;
    private String nombre;
    private String descripcion;
    private int duracion;
    private BigDecimal precio;

    // Constructor.
    public Servicio(int idServicio, String nombre,
                    String descripcion, int duracion,
                    BigDecimal precio) {

        this.idServicio = idServicio;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.duracion = duracion;
        this.precio = precio;
    }

    public int getIdServicio() {
        return idServicio;
    }

    public String getNombre() {
        return nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public int getDuracion() {
        return duracion;
    }

    public BigDecimal getPrecio() {
        return precio;
    }
}
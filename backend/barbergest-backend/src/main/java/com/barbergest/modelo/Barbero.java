package com.barbergest.modelo;

//Modelo que representa los datos de un barbero.

public class Barbero {

    private int idBarbero;
    private String nombre;
    private String telefono;

    // Constructor.
    public Barbero(int idBarbero, String nombre, String telefono) {

        this.idBarbero = idBarbero;
        this.nombre = nombre;
        this.telefono = telefono;
    }

    // Obtener ID del barbero.
    public int getIdBarbero() {
        return idBarbero;
    }

    // Obtener nombre del barbero.
    public String getNombre() {
        return nombre;
    }

    // Obtener teléfono del barbero.
    public String getTelefono() {
        return telefono;
    }
}
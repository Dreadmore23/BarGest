package com.barbergest.modelo;

/**
 * Modelo que representa las citas de BarberGest.
 */
public class Cita {

    private int idCita;
    private int idCliente;
    private int idBarbero;
    private int idServicio;

    private String cliente;
    private String barbero;
    private String servicio;

    private String fecha;
    private String hora;
    private String estado;

    // Constructor.
    public Cita(
            int idCita,
            int idCliente,
            int idBarbero,
            int idServicio,
            String cliente,
            String barbero,
            String servicio,
            String fecha,
            String hora,
            String estado) {

        this.idCita = idCita;
        this.idCliente = idCliente;
        this.idBarbero = idBarbero;
        this.idServicio = idServicio;
        this.cliente = cliente;
        this.barbero = barbero;
        this.servicio = servicio;
        this.fecha = fecha;
        this.hora = hora;
        this.estado = estado;
    }

    public int getIdCita() {
        return idCita;
    }

    public int getIdCliente() {
        return idCliente;
    }

    public int getIdBarbero() {
        return idBarbero;
    }

    public int getIdServicio() {
        return idServicio;
    }

    public String getCliente() {
        return cliente;
    }

    public String getBarbero() {
        return barbero;
    }

    public String getServicio() {
        return servicio;
    }

    public String getFecha() {
        return fecha;
    }

    public String getHora() {
        return hora;
    }

    public String getEstado() {
        return estado;
    }
}
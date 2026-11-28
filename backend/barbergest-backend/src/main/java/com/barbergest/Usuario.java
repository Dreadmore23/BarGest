package com.barbergest;

//Modelo que representa un usuario del sistema.//

public class Usuario {

    private int idUsuario;
    private String nombreUsuario;
    private String contrasenaHash;

    // Constructor del modelo Usuario.
    public Usuario(int idUsuario, String nombreUsuario,
                   String contrasenaHash) {

        this.idUsuario = idUsuario;
        this.nombreUsuario = nombreUsuario;
        this.contrasenaHash = contrasenaHash;
    }

    public int getIdUsuario() {
        return idUsuario;
    }

    public String getNombreUsuario() {
        return nombreUsuario;
    }

    public String getContrasenaHash() {
        return contrasenaHash;
    }
}
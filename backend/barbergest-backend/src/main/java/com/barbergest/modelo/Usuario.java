package com.barbergest.modelo;
public class Usuario {
    private final int idUsuario;
    private final String nombreUsuario, contrasenaHash, rol;
    private final Integer idBarbero;
    private final boolean activo;
    public Usuario(int idUsuario, String nombreUsuario, String contrasenaHash, String rol, Integer idBarbero, boolean activo) {
        this.idUsuario=idUsuario; this.nombreUsuario=nombreUsuario; this.contrasenaHash=contrasenaHash;
        this.rol=rol; this.idBarbero=idBarbero; this.activo=activo;
    }
    public int getIdUsuario(){return idUsuario;}
    public String getNombreUsuario(){return nombreUsuario;}
    public String getContrasenaHash(){return contrasenaHash;}
    public String getRol(){return rol;}
    public Integer getIdBarbero(){return idBarbero;}
    public boolean isActivo(){return activo;}
    public boolean isAdmin(){return "ADMIN".equals(rol);}
}

package com.barbergest;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.dao.DataIntegrityViolationException;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Date;
import java.sql.Time;

import java.util.List;
import java.util.Map;
import java.util.Objects;

public class CitaDAO {

    private final JdbcTemplate jdbcTemplate =
            ConexionBD.obtenerJdbcTemplate();

    private final TransactionTemplate transaccion =
            new TransactionTemplate(
                new DataSourceTransactionManager(
                    Objects.requireNonNull(
                        jdbcTemplate.getDataSource()
                    )
                )
            );

    public CitaDAO() {

        transaccion.setIsolationLevel(
            TransactionDefinition.ISOLATION_READ_COMMITTED
        );
    }

    // Excepcion para identificar conflictos de horario.
    public static class HorarioOcupadoException
            extends RuntimeException {

        public HorarioOcupadoException() {
            super("El barbero ya tiene una cita en ese horario");
        }
    }

    // API - Consultar todas las citas.
    public List<Cita> obtenerCitas() {

        return jdbcTemplate.query(
            "CALL listar_citas()",
            (rs, rowNum) -> convertirCita(rs)
        );
    }

    // API - Consultar una cita por su ID.
    public Cita buscarCitaPorId(int id) {

        List<Cita> citas = jdbcTemplate.query(
            "CALL buscar_cita_por_id(?)",
            (rs, rowNum) -> convertirCita(rs),
            id
        );

        return citas.isEmpty() ? null : citas.get(0);
    }

    // API - Consultar historial.
    public List<Cita> obtenerHistorial(
            Integer idCliente, String estado) {

        return jdbcTemplate.query(
            "CALL consultar_historial(?, ?)",
            (rs, rowNum) -> convertirCita(rs),
            idCliente, estado
        );
    }

    // API - Consultar disponibilidad de un horario.
    public Map<String, Object> obtenerDisponibilidad(
            int idBarbero,
            int idServicio,
            String fecha,
            String hora,
            Integer excluirCita) {

        List<Map<String, Object>> resultados =
            jdbcTemplate.query(
                "CALL consultar_disponibilidad(?, ?, ?, ?, ?)",
                (rs, rowNum) -> Map.<String, Object>of(
                    "idBarbero", rs.getInt("id_barbero"),
                    "idServicio", rs.getInt("id_servicio"),
                    "duracion", rs.getInt("duracion"),
                    "fecha", rs.getString("fecha"),
                    "hora", rs.getString("hora"),
                    "disponible", rs.getBoolean("disponible")
                ),
                idBarbero,
                idServicio,
                Date.valueOf(fecha),
                Time.valueOf(hora),
                excluirCita
            );

        return resultados.isEmpty()
            ? null : resultados.get(0);
    }

    // Convierte una fila de MySQL en un objeto Java.
    private Cita convertirCita(ResultSet rs)
            throws SQLException {

        return new Cita(
            rs.getInt("id_cita"),
            rs.getInt("id_cliente"),
            rs.getInt("id_barbero"),
            rs.getInt("id_servicio"),
            rs.getString("cliente"),
            rs.getString("barbero"),
            rs.getString("servicio"),
            rs.getString("fecha"),
            rs.getString("hora"),
            rs.getString("estado")
        );
    }

    // Bloquea temporalmente al barbero durante la reserva.
    private void bloquearBarbero(int idBarbero) {

        List<Integer> registros = jdbcTemplate.queryForList(
            "SELECT id_barbero FROM barbero "
                + "WHERE id_barbero = ? FOR UPDATE",
            Integer.class,
            idBarbero
        );

        if (registros.isEmpty()) {
            throw new DataIntegrityViolationException(
                "Barbero no encontrado"
            );
        }
    }

    // Protege la duracion del servicio durante la transaccion.
    private void bloquearServicio(int idServicio) {

        List<Integer> registros = jdbcTemplate.queryForList(
            "SELECT id_servicio FROM servicio "
                + "WHERE id_servicio = ? FOR SHARE",
            Integer.class,
            idServicio
        );

        if (registros.isEmpty()) {
            throw new DataIntegrityViolationException(
                "Servicio no encontrado"
            );
        }
    }

    // Comprueba que el horario solicitado este disponible.
    private void validarDisponibilidad(
            int idBarbero,
            int idServicio,
            String fecha,
            String hora,
            Integer excluirCita) {

        Map<String, Object> resultado =
            obtenerDisponibilidad(
                idBarbero, idServicio,
                fecha, hora, excluirCita
            );

        if (resultado == null) {
            throw new DataIntegrityViolationException(
                "Barbero o servicio no encontrado"
            );
        }

        if (!Boolean.TRUE.equals(
                resultado.get("disponible"))) {

            throw new HorarioOcupadoException();
        }
    }

    // API - Registrar una cita mediante una transaccion.
    public void registrarCitaAPI(
            int idCliente,
            int idBarbero,
            int idServicio,
            String fecha,
            String hora) {

        transaccion.executeWithoutResult(status -> {

            bloquearBarbero(idBarbero);
            bloquearServicio(idServicio);

            validarDisponibilidad(
                idBarbero, idServicio,
                fecha, hora, null
            );

            int filas = jdbcTemplate.update(
                "CALL registrar_cita(?, ?, ?, ?, ?)",
                idCliente,
                idBarbero,
                idServicio,
                Date.valueOf(fecha),
                Time.valueOf(hora)
            );

            if (filas <= 0) {
                throw new IllegalStateException(
                    "No se pudo registrar la cita"
                );
            }
        });
    }

    // API - Actualizar una cita mediante una transaccion.
    public int actualizarCitaAPI(
            int idCita,
            int idCliente,
            int idBarbero,
            int idServicio,
            String fecha,
            String hora,
            String estado) {

        return transaccion.execute(status -> {

            bloquearBarbero(idBarbero);
            bloquearServicio(idServicio);

            List<String> estados = jdbcTemplate.queryForList(
                "SELECT estado FROM cita "
                    + "WHERE id_cita = ? FOR UPDATE",
                String.class,
                idCita
            );

            if (estados.isEmpty()
                    || !"PROGRAMADA".equals(estados.get(0))) {
                return 0;
            }

            if ("PROGRAMADA".equals(estado)) {

                validarDisponibilidad(
                    idBarbero,
                    idServicio,
                    fecha,
                    hora,
                    idCita
                );
            }

            return jdbcTemplate.update(
                "CALL actualizar_cita(?, ?, ?, ?, ?, ?, ?)",
                idCita,
                idCliente,
                idBarbero,
                idServicio,
                Date.valueOf(fecha),
                Time.valueOf(hora),
                estado
            );
        });
    }

    // API - Cancelar una cita.
    public boolean cancelarCitaAPI(int id) {

        return jdbcTemplate.update(
            "CALL cancelar_cita(?)", id
        ) > 0;
    }

    // API - Eliminar una cita.
    public boolean eliminarCitaAPI(int id) {

        return jdbcTemplate.update(
            "CALL eliminar_cita(?)", id
        ) > 0;
    }

    // Metodos de compatibilidad para App.java.

    public void listarCitas() {

        System.out.println("=== LISTA DE CITAS ===");

        for (Cita cita : obtenerCitas()) {

            System.out.println(
                "ID: " + cita.getIdCita()
                + " | Cliente: " + cita.getCliente()
                + " | Barbero: " + cita.getBarbero()
                + " | Servicio: " + cita.getServicio()
                + " | Fecha: " + cita.getFecha()
                + " | Hora: " + cita.getHora()
                + " | Estado: " + cita.getEstado()
            );
        }
    }

    public void registrarCita(
            int idCliente, int idBarbero,
            int idServicio, String fecha, String hora) {

        registrarCitaAPI(
            idCliente, idBarbero,
            idServicio, fecha, hora
        );

        System.out.println("Cita registrada correctamente.");
    }

    public void actualizarCita(
            int idCita, int idCliente,
            int idBarbero, int idServicio,
            String fecha, String hora, String estado) {

        int filas = actualizarCitaAPI(
            idCita, idCliente, idBarbero,
            idServicio, fecha, hora, estado
        );

        System.out.println(
            filas > 0 ? "Cita actualizada."
                      : "Sin filas afectadas."
        );
    }

    public void cancelarCita(int id) {

        System.out.println(
            cancelarCitaAPI(id)
                ? "Cita cancelada."
                : "No se pudo cancelar."
        );
    }

    public void eliminarCita(int id) {

        System.out.println(
            eliminarCitaAPI(id)
                ? "Cita eliminada."
                : "No se pudo eliminar."
        );
    }
}
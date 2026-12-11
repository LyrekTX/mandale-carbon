package com.mandalecarbon.service;

import java.lang.management.ManagementFactory;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/** Estado operativo y respaldos programados de la aplicación. */
@Service
public class SistemaService {
    private static final Logger log = LoggerFactory.getLogger(SistemaService.class);
    private static final Pattern RUTA_SEGURA = Pattern.compile("[A-Za-z0-9_./\\\\:-]+");
    private static final DateTimeFormatter MARCA_TIEMPO = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
    private final JdbcTemplate jdbc;
    private final DataSource dataSource;
    private final String directorioRespaldo;
    private volatile String ultimoRespaldo = "Aún no se ha generado un respaldo desde esta instancia.";
    private volatile String estadoRespaldo = "PENDIENTE";

    public SistemaService(JdbcTemplate jdbc, DataSource dataSource,
            @Value("${app.backup.directory:./backups}") String directorioRespaldo) {
        this.jdbc = jdbc;
        this.dataSource = dataSource;
        this.directorioRespaldo = directorioRespaldo;
    }

    public Map<String, Object> estado() {
        Map<String, Object> estado = new LinkedHashMap<>();
        boolean baseDisponible;
        try (var conexion = dataSource.getConnection()) {
            baseDisponible = conexion.isValid(3);
        } catch (Exception ex) {
            baseDisponible = false;
            log.warn("system.database.health status=DOWN reason={}", ex.getClass().getSimpleName());
        }
        Runtime runtime = Runtime.getRuntime();
        long memoriaUsada = (runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024);
        long memoriaMaxima = runtime.maxMemory() / (1024 * 1024);
        long segundosActivo = ManagementFactory.getRuntimeMXBean().getUptime() / 1000;
        estado.put("aplicacion", "EN LÍNEA");
        estado.put("baseDatos", baseDisponible ? "CONECTADA" : "SIN CONEXIÓN");
        estado.put("baseDisponible", baseDisponible);
        estado.put("memoria", memoriaUsada + " MB / " + memoriaMaxima + " MB");
        estado.put("nucleos", runtime.availableProcessors());
        estado.put("tiempoActivo", duracion(segundosActivo));
        estado.put("ultimoRespaldo", ultimoRespaldo);
        estado.put("estadoRespaldo", estadoRespaldo);
        return estado;
    }

    @Scheduled(cron = "${app.backup.cron:0 0 2 * * *}")
    public void respaldoProgramado() {
        generarRespaldo("programado");
    }

    public synchronized String generarRespaldo(String origen) {
        try {
            String rutaConfigurada = Path.of(directorioRespaldo).resolve(
                    "bd_mandale_carbon_" + LocalDateTime.now().format(MARCA_TIEMPO) + ".bak")
                    .toString().replace('\\', '/');
            if (!RUTA_SEGURA.matcher(rutaConfigurada).matches()) {
                estadoRespaldo = "ERROR";
                ultimoRespaldo = "La ruta de respaldo contiene caracteres no permitidos.";
                log.error("maintenance.backup.failed reason=invalid_path configuredPath={}", directorioRespaldo);
                return ultimoRespaldo;
            }
            jdbc.execute("BACKUP DATABASE [bd_mandale_carbon] TO DISK = N'" + rutaConfigurada
                    + "' WITH COPY_ONLY, COMPRESSION, CHECKSUM, INIT");
            estadoRespaldo = "OK";
            ultimoRespaldo = rutaConfigurada + " · " + LocalDateTime.now();
            log.info("maintenance.backup.completed origin={} path={}", origen, rutaConfigurada);
            return "Respaldo generado correctamente: " + rutaConfigurada;
        } catch (Exception ex) {
            estadoRespaldo = "ERROR";
            ultimoRespaldo = ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
            log.error("maintenance.backup.failed origin={} error={}", origen, ex.getClass().getSimpleName());
            return "No se pudo generar el respaldo. Revisa la conexión y la ruta configurada.";
        }
    }

    private static String duracion(long segundos) {
        long horas = segundos / 3600;
        long minutos = (segundos % 3600) / 60;
        return horas + " h " + minutos + " min";
    }
}

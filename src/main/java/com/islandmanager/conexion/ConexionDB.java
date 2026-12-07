package com.islandmanager.conexion;

import com.islandmanager.excepciones.DAOException;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Centraliza la creación de conexiones JDBC a MySQL.
 * Los datos de acceso salen de variables de entorno o, si no están,
 * de db.properties en el classpath (src/main/resources/db.properties).
 * Ese archivo no se sube al repositorio: se copia desde db.properties.example.
 */
public final class ConexionDB {

    private static final String CLAVE_URL = "db.url";
    private static final String CLAVE_USER = "db.user";
    private static final String CLAVE_PASSWORD = "db.password";

    private static final Properties CONFIG = cargarConfiguracion();

    private ConexionDB() {
        // Clase utilitaria: no se instancia
    }

    private static Properties cargarConfiguracion() {
        Properties props = new Properties();
        // try-with-resources: el InputStream se cierra solo aunque ocurra un error
        try (InputStream in = ConexionDB.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Error al leer db.properties: " + e.getMessage(), e);
        }

        // Si la variable de entorno tiene valor, pisa la del archivo.
        aplicarVariableDeEntorno(props, CLAVE_URL, "ISLAND_DB_URL");
        aplicarVariableDeEntorno(props, CLAVE_USER, "ISLAND_DB_USER");
        aplicarVariableDeEntorno(props, CLAVE_PASSWORD, "ISLAND_DB_PASSWORD");

        if (enBlanco(props.getProperty(CLAVE_URL))
                || enBlanco(props.getProperty(CLAVE_USER))
                || props.getProperty(CLAVE_PASSWORD) == null) {
            throw new IllegalStateException(
                    "Faltan datos de conexión. Copiá src/main/resources/db.properties.example "
                            + "a db.properties y completá usuario y contraseña, "
                            + "o definí ISLAND_DB_URL, ISLAND_DB_USER e ISLAND_DB_PASSWORD.");
        }
        return props;
    }

    private static void aplicarVariableDeEntorno(Properties props, String clave, String variable) {
        String valor = System.getenv(variable);
        if (valor != null && !valor.isBlank()) {
            props.setProperty(clave, valor);
        }
    }

    private static boolean enBlanco(String valor) {
        return valor == null || valor.isBlank();
    }

    /**
     * Abre una nueva conexión. Quien la pide es responsable de cerrarla
     * (idealmente con try-with-resources).
     *
     * @return conexión abierta a la base island_manager
     * @throws DAOException si MySQL no está disponible o las credenciales son incorrectas
     */
    public static Connection getConexion() throws DAOException {
        try {
            return DriverManager.getConnection(
                    CONFIG.getProperty(CLAVE_URL),
                    CONFIG.getProperty(CLAVE_USER),
                    CONFIG.getProperty(CLAVE_PASSWORD));
        } catch (SQLException e) {
            throw new DAOException("No se pudo conectar a la base de datos: " + e.getMessage(), e);
        }
    }
}

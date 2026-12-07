package com.islandmanager.modelo;

import com.islandmanager.excepciones.DatoInvalidoException;

/**
 * Representa una zona o bioma geográfico dentro de la isla.
 * Define qué tipo de recurso abunda y calcula bonificaciones según el esfuerzo aplicado.
 * @version 1.0
 */
public class Ubicacion {

    // --- Atributos privados ---
    private final int id; // Coincide con el id de la tabla "ubicacion"
    private final String nombre;
    private final String recursoPrincipal;
    private final int cantidadBase;

    /**
     * Constructor para inicializar una ubicación de la isla.
     *
     * @param id               Identificador de la zona en la base de datos (1, 2, 3...).
     * @param nombre           Nombre de la zona (ej. "Bosque Nuboso", "Playa Arrecife").
     * @param recursoPrincipal Tipo de recurso característico de este lugar.
     * @param cantidadBase     Cantidad base obtenida al recolectar. Tiene que ser mayor a 0.
     */
    public Ubicacion(int id, String nombre, String recursoPrincipal, int cantidadBase) {
        if (id <= 0) {
            throw new DatoInvalidoException("El id de la ubicación debe ser mayor a 0");
        }
        if (nombre == null || nombre.trim().isEmpty()) {
            throw new DatoInvalidoException("El nombre de la ubicación no puede estar vacío");
        }
        if (recursoPrincipal == null || recursoPrincipal.trim().isEmpty()) {
            throw new DatoInvalidoException("El recurso principal no puede estar vacío");
        }
        if (cantidadBase <= 0) {
            throw new DatoInvalidoException("La cantidad base debe ser mayor a 0");
        }
        this.id = id;
        this.nombre = nombre.trim();
        this.recursoPrincipal = recursoPrincipal.trim();
        this.cantidadBase = cantidadBase;
    }

    /**
     * Calcula una cantidad adicional de recursos según la intensidad de la expedición.
     * Estructura de control: sentencia switch para determinar el bonus por intensidad.
     *
     * @param intensidad Nivel de esfuerzo (1: Ligero, 2: Moderado, 3: Exhaustivo).
     * @return Cantidad extra de recursos generada.
     */
    public int obtenerBonus(int intensidad) {
        int bonus;
        // --- estructura de control: switch para determinar el bonus según la intensidad
        switch (intensidad) {
            case 1:
                bonus = 5;
                break;
            case 2:
                bonus = 15;
                break;
            case 3:
                bonus = 30;
                break;
            default:
                bonus = 0;
                break;
        }

        return bonus;
    }

    // --- Getters ---

    public int getId() {
        return this.id;
    }

    public String getNombre() {
        return this.nombre;
    }

    public String getRecursoPrincipal() {
        return this.recursoPrincipal;
    }

    public int getCantidadBase() {
        return this.cantidadBase;
    }

    /**
     * Dos ubicaciones son la misma zona si comparten el id de la tabla ubicacion.
     * El id no cambia después de construir el objeto, así que el hash tampoco.
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Ubicacion other)) {
            return false;
        }
        return this.id == other.id;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(this.id);
    }

    /* toString() lo hereda toda clase de Object.
       Lo sobreescribimos (@Override) para devolver un texto legible con los datos
       de la ubicación (nombre, recurso principal y cantidad base), en lugar del
       nombre de la clase y un código hash. */
    @Override
    public String toString() {
        return this.nombre + " [Recurso principal: " + this.recursoPrincipal
                + ", Base: " + this.cantidadBase + " unidades]";
    }
}

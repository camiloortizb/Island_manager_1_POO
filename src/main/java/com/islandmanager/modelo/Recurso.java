package com.islandmanager.modelo;

import com.islandmanager.excepciones.DatoInvalidoException;

import java.util.Locale;

/**
 * Representa un recurso material o insumo dentro de la isla.
 * Aplica el principio de encapsulamiento mediante atributos privados y métodos de acceso.
 *
 * @version 1.0
 */
public class Recurso {

    // --- Atributos privados ---
    private int id;    // Clave primaria en la base de datos (0 = todavía no se guardó)
    private String nombre;
    private int cantidad;
    private int valor; // Valor unitario para el intercambio o trueque

    /**
     * Constructor usado al leer un recurso desde la base de datos.
     */
    public Recurso(int id, String nombre, int cantidad, int valor) {
        this(nombre, cantidad, valor);
        this.id = id;
    }

    /**
     * Constructor para inicializar un recurso con sus valores iniciales.
     * Los datos inválidos son un error de programación: se lanzan como unchecked.
     *
     * @param nombre   Nombre identificador del recurso (ej. Madera, Agua).
     * @param cantidad Cantidad disponible inicial. No puede ser negativa.
     * @param valor    Valor comercial por unidad. Tiene que ser >= 1.
     */
    public Recurso(String nombre, int cantidad, int valor) {
        if (nombre == null || nombre.trim().isEmpty()) {
            throw new DatoInvalidoException("El nombre del recurso no puede estar vacío");
        }
        if (cantidad < 0) {
            throw new DatoInvalidoException("La cantidad no puede ser negativa");
        }
        if (valor < 1) {
            throw new DatoInvalidoException("El valor debe ser >= 1");
        }
        this.nombre = nombre.trim();
        this.cantidad = cantidad;
        this.valor = valor;
    }

    /**
     * Incrementa la cantidad actual del recurso.
     * Estructura de control: valida que la cantidad a agregar sea positiva.
     *
     * @param cant Cantidad a sumar.
     */
    public void agregar(int cant) {
        if (cant > 0) {
            this.cantidad += cant;
        }
    }

    /**
     * Consume o descuenta una cantidad del recurso disponible.
     * Estructura de control: evalúa si hay stock suficiente antes de descontar.
     *
     * @param cant Cantidad que se desea consumir.
     * @return true si se pudo consumir; false si la cantidad no es positiva o supera el stock.
     */
    public boolean consumir(int cant) {
        if (cant > 0 && cant <= this.cantidad) {
            this.cantidad -= cant;
            return true;
        } else {
            return false;
        }
    }

    // --- Métodos Getters ---

    public int getId() {
        return this.id;
    }

    public String getNombre() {
        return this.nombre;
    }

    public int getCantidad() {
        return this.cantidad;
    }

    public int getValor() {
        return this.valor;
    }

    /**
     * Dos recursos son el mismo material si el nombre coincide, sin importar mayúsculas.
     * El inventario se apoya en esa idea cuando suma cantidades. La cantidad y el valor
     * no entran en la igualdad: describen el stock, no la identidad del material.
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Recurso other)) {
            return false;
        }
        return this.nombre.equalsIgnoreCase(other.nombre);
    }

    @Override
    public int hashCode() {
        // Locale.ROOT para que el hash no cambie según el idioma de la máquina.
        return this.nombre.toLowerCase(Locale.ROOT).hashCode();
    }

    @Override
    public String toString() {
        return this.nombre + ": " + this.cantidad + " unidades (Valor: " + this.valor + " c/u)";
    }
}

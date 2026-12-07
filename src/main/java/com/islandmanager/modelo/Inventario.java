package com.islandmanager.modelo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Administra la colección de recursos que posee el jugador o la base de la isla.
 * Demuestra la relación de agregación/composición con la clase Recurso y el uso de colecciones.
 *
 * @version 1.0
 */
public class Inventario {

    // Programamos contra la interfaz List; ArrayList es solo la implementación.
    private final List<Recurso> listaRecursos;

    /**
     * Constructor que inicializa la lista dinámica de recursos.
     */
    public Inventario() {
        this.listaRecursos = new ArrayList<>();
    }

    /**
     * Busca un recurso por su nombre dentro del inventario.
     * Estructuras de control: bucle for-each y condicional if.
     * Optional deja explícito que el recurso puede no estar: no se devuelve null.
     *
     * @param nombre Nombre del recurso a buscar.
     * @return Optional con el recurso, u Optional vacío si no está en el inventario.
     */
    public Optional<Recurso> buscarRecurso(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            return Optional.empty();
        }
        for (Recurso r : this.listaRecursos) {
            if (r.getNombre().equalsIgnoreCase(nombre)) {
                return Optional.of(r);
            }
        }
        return Optional.empty();
    }

    /**
     * Agrega un recurso al inventario. Si el recurso ya existía, suma la cantidad;
     * si no existía, lo añade a la lista.
     * Estructura de control: if-else para verificar existencia previa.
     *
     * @param nuevo Objeto Recurso que se desea agregar. Si es null, no hace nada.
     */
    public void agregarRecurso(Recurso nuevo) {
        if (nuevo == null) {
            return;
        }

        Optional<Recurso> existente = buscarRecurso(nuevo.getNombre());
        if (existente.isPresent()) {
            existente.get().agregar(nuevo.getCantidad());
        } else {
            this.listaRecursos.add(nuevo);
        }
    }

    /**
     * Imprime en pantalla el listado formateado de todos los recursos almacenados.
     * Es la vista de consola del inventario: el cálculo del valor está en calcularValorTotal().
     * Estructuras de control: if-else para verificar si está vacío y for-each para iterar.
     */
    public void mostrar() {
        System.out.println("\n+------------------------------------------------------+");
        System.out.println("|               INVENTARIO DE RECURSOS                 |");
        System.out.println("+------------------------------------------------------+");

        if (this.listaRecursos.isEmpty()) {
            System.out.println("|  (Inventario vacio. No posees recursos aun)          |");
        } else {
            for (Recurso r : this.listaRecursos) {
                System.out.printf("|  • %-12s : %4d unidades  (Valor: %3d c/u) |\n",
                        r.getNombre(), r.getCantidad(), r.getValor());
            }
        }
        System.out.println("+------------------------------------------------------+");
    }

    /**
     * Calcula el valor total del inventario (cantidad x valor de cada recurso).
     */
    public int calcularValorTotal() {
        int total = 0;
        for (Recurso r : this.listaRecursos) {
            total += r.getCantidad() * r.getValor();
        }
        return total;
    }

    // --- Getter de la lista ---
    /**
     * Devuelve una vista de solo lectura: desde afuera se puede recorrer la lista
     * pero no modificarla con add, remove o clear (se protege el encapsulamiento).
     * Si alguien intenta hacer clear() lanza UnsupportedOperationException.
     * Cada Recurso de la lista sigue siendo mutable con agregar() y consumir():
     * esa es la forma prevista de cambiar el stock, no un descuido del getter.
     */
    public List<Recurso> getListaRecursos() {
        return Collections.unmodifiableList(this.listaRecursos);
    }
}

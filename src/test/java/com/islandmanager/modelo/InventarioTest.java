package com.islandmanager.modelo;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InventarioTest {

    @Test
    void agregarSumaCantidadSiElRecursoYaExiste() {
        Inventario inventario = new Inventario();
        inventario.agregarRecurso(new Recurso("Agua", 10, 2));
        inventario.agregarRecurso(new Recurso("Agua", 5, 2));
        inventario.agregarRecurso(new Recurso("Madera", 4, 3));

        assertEquals(2, inventario.getListaRecursos().size());
        assertEquals(15, inventario.buscarRecurso("agua").orElseThrow().getCantidad());
        assertEquals(4, inventario.buscarRecurso("Madera").orElseThrow().getCantidad());
    }

    @Test
    void buscarRecursoInexistenteDevuelveOptionalVacio() {
        Inventario inventario = new Inventario();
        assertTrue(inventario.buscarRecurso("Hierro").isEmpty());
        assertTrue(inventario.buscarRecurso(null).isEmpty());
    }

    @Test
    void ignoraUnRecursoNulo() {
        Inventario inventario = new Inventario();
        inventario.agregarRecurso(null);
        assertTrue(inventario.getListaRecursos().isEmpty());
    }

    @Test
    void calcularValorTotalMultiplicaCantidadPorValor() {
        Inventario inventario = new Inventario();
        inventario.agregarRecurso(new Recurso("Agua", 15, 2));
        inventario.agregarRecurso(new Recurso("Comida", 10, 3));
        assertEquals(60, inventario.calcularValorTotal());
    }

    @Test
    void laListaDevueltaNoSePuedeModificar() {
        Inventario inventario = new Inventario();
        inventario.agregarRecurso(new Recurso("Piedra", 3, 4));
        List<Recurso> vista = inventario.getListaRecursos();
        assertThrows(UnsupportedOperationException.class, vista::clear);
        assertEquals(1, inventario.getListaRecursos().size());
    }
}

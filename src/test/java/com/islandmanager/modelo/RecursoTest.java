package com.islandmanager.modelo;

import com.islandmanager.excepciones.DatoInvalidoException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RecursoTest {

    @Test
    void construyeConDatosValidos() {
        Recurso recurso = new Recurso("Madera", 10, 3);
        assertEquals("Madera", recurso.getNombre());
        assertEquals(10, recurso.getCantidad());
        assertEquals(3, recurso.getValor());
        assertEquals(0, recurso.getId());
    }

    @Test
    void rechazaNombreVacioONulo() {
        assertThrows(DatoInvalidoException.class, () -> new Recurso("  ", 1, 1));
        assertThrows(DatoInvalidoException.class, () -> new Recurso(null, 1, 1));
    }

    @Test
    void rechazaCantidadNegativa() {
        DatoInvalidoException ex = assertThrows(DatoInvalidoException.class, () -> new Recurso("Piedra", -5, 4));
        assertTrue(ex.getMessage().contains("negativa"));
    }

    @Test
    void rechazaValorMenorAUno() {
        assertThrows(DatoInvalidoException.class, () -> new Recurso("Piedra", 1, 0));
    }

    @Test
    void agregarSoloSumaCantidadesPositivas() {
        Recurso recurso = new Recurso("Agua", 10, 2);
        recurso.agregar(5);
        recurso.agregar(0);
        recurso.agregar(-3);
        assertEquals(15, recurso.getCantidad());
    }

    @Test
    void consumirDescuentaSiAlcanza() {
        Recurso recurso = new Recurso("Comida", 10, 3);
        assertTrue(recurso.consumir(4));
        assertEquals(6, recurso.getCantidad());
        assertFalse(recurso.consumir(7));
        assertFalse(recurso.consumir(0));
        assertEquals(6, recurso.getCantidad());
    }

    @Test
    void dosRecursosConElMismoNombreSonIgualesSinImportarMayusculas() {
        Recurso a = new Recurso("Madera", 10, 3);
        Recurso b = new Recurso("madera", 4, 8);
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }

    @Test
    void toStringIncluyeNombreCantidadYValor() {
        String texto = new Recurso("Hierro", 2, 10).toString();
        assertTrue(texto.contains("Hierro"));
        assertTrue(texto.contains("2"));
        assertTrue(texto.contains("10"));
    }
}

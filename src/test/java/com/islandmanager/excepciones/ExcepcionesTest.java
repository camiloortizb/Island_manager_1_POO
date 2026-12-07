package com.islandmanager.excepciones;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExcepcionesTest {

    @Test
    void recursoInsuficienteGuardaLosDatosDelTrueque() {
        RecursoInsuficienteException ex = new RecursoInsuficienteException("Madera", 20, 5);
        assertEquals("Madera", ex.getRecurso());
        assertEquals(20, ex.getCantidadPedida());
        assertEquals(5, ex.getCantidadDisponible());
        assertTrue(ex.getMessage().contains("20"));
        assertTrue(ex.getMessage().contains("Madera"));
        assertEquals(Exception.class, ex.getClass().getSuperclass());
    }

    @Test
    void daoExceptionEsCheckedYConservaLaCausa() {
        IllegalStateException causa = new IllegalStateException("conexion");
        DAOException ex = new DAOException("no se pudo guardar", causa);
        assertEquals("no se pudo guardar", ex.getMessage());
        assertSame(causa, ex.getCause());
        assertEquals(Exception.class, ex.getClass().getSuperclass());
    }

    @Test
    void datoInvalidoEsUnchecked() {
        DatoInvalidoException ex = new DatoInvalidoException("edad");
        assertEquals("edad", ex.getMessage());
        assertTrue(ex instanceof RuntimeException);
    }
}

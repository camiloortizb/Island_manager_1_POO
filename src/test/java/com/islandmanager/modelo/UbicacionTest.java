package com.islandmanager.modelo;

import com.islandmanager.excepciones.DatoInvalidoException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UbicacionTest {

    @Test
    void construyeConDatosValidos() {
        Ubicacion ubicacion = new Ubicacion(2, "Bosque Nuboso", "Madera", 35);
        assertEquals(2, ubicacion.getId());
        assertEquals("Bosque Nuboso", ubicacion.getNombre());
        assertEquals("Madera", ubicacion.getRecursoPrincipal());
        assertEquals(35, ubicacion.getCantidadBase());
    }

    @Test
    void rechazaNombreORecursoVacios() {
        assertThrows(DatoInvalidoException.class, () -> new Ubicacion(1, "  ", "Agua", 20));
        assertThrows(DatoInvalidoException.class, () -> new Ubicacion(1, "Playa", null, 20));
    }

    @Test
    void rechazaCantidadBaseNoPositiva() {
        assertThrows(DatoInvalidoException.class, () -> new Ubicacion(1, "Playa", "Agua", 0));
        assertThrows(DatoInvalidoException.class, () -> new Ubicacion(1, "Playa", "Agua", -2));
        assertThrows(DatoInvalidoException.class, () -> new Ubicacion(0, "Playa", "Agua", 20));
    }

    @Test
    void bonusSegunIntensidad() {
        Ubicacion ubicacion = new Ubicacion(1, "Playa Arrecife", "Agua", 20);
        assertEquals(5, ubicacion.obtenerBonus(1));
        assertEquals(15, ubicacion.obtenerBonus(2));
        assertEquals(30, ubicacion.obtenerBonus(3));
        assertEquals(0, ubicacion.obtenerBonus(9));
    }

    @Test
    void igualdadPorId() {
        Ubicacion a = new Ubicacion(3, "Montaña Rocosa", "Piedra", 25);
        Ubicacion b = new Ubicacion(3, "Montaña Rocosa", "Piedra", 25);
        Ubicacion otra = new Ubicacion(1, "Playa Arrecife", "Agua", 20);
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(a, otra);
    }
}

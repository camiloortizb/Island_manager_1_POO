package com.islandmanager.modelo;

import com.islandmanager.excepciones.DatoInvalidoException;
import com.islandmanager.excepciones.RecursoInsuficienteException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JugadorTest {

    private Ubicacion bosque() {
        return new Ubicacion(2, "Bosque Nuboso", "Madera", 35);
    }

    private Ubicacion playa() {
        return new Ubicacion(1, "Playa Arrecife", "Agua", 20);
    }

    @Test
    void partidaNuevaArrancaConAguaYComidaYSinId() {
        Jugador jugador = new Jugador("Ana", 22, playa());
        assertEquals(0, jugador.getId());
        assertEquals("Ana", jugador.getNombre());
        assertEquals(22, jugador.getEdad());
        assertEquals(15, jugador.getInventario().buscarRecurso("Agua").orElseThrow().getCantidad());
        assertEquals(10, jugador.getInventario().buscarRecurso("Comida").orElseThrow().getCantidad());
        assertEquals(60, jugador.getInventario().calcularValorTotal());
    }

    @Test
    void rechazaNombreVacioEdadFueraDeRangoOUbicacionNula() {
        Ubicacion playa = playa();
        assertThrows(DatoInvalidoException.class, () -> new Jugador("  ", 20, playa));
        assertThrows(DatoInvalidoException.class, () -> new Jugador("Ana", 0, playa));
        assertThrows(DatoInvalidoException.class, () -> new Jugador("Ana", 121, playa));
        assertThrows(DatoInvalidoException.class, () -> new Jugador("Ana", 20, null));
    }

    @Test
    void setUbicacionNulaLanzaYNoCambiaLaZona() {
        Jugador jugador = new Jugador("Ana", 22, playa());
        assertThrows(DatoInvalidoException.class, () -> jugador.setUbicacion(null));
        assertEquals("Playa Arrecife", jugador.getUbicacion().getNombre());
    }

    @Test
    void recolectarSumaBaseMasBonus() {
        Jugador jugador = new Jugador("Ana", 22, bosque());
        String mensaje = jugador.recolectar(3);
        assertTrue(mensaje.contains("65"));
        assertTrue(mensaje.contains("Madera"));
        assertEquals(65, jugador.getInventario().buscarRecurso("Madera").orElseThrow().getCantidad());
        assertEquals(3, jugador.getInventario().buscarRecurso("Madera").orElseThrow().getValor());
    }

    @Test
    void setUbicacionDevuelveElMensajeYCambiaLaZona() {
        Jugador jugador = new Jugador("Ana", 22, playa());
        String mensaje = jugador.setUbicacion(bosque());
        assertEquals("Bosque Nuboso", jugador.getUbicacion().getNombre());
        assertTrue(mensaje.contains("Bosque Nuboso"));
    }

    @Test
    void negociarExitosoDescuentaYAgrega() throws RecursoInsuficienteException {
        Jugador jugador = new Jugador("Ana", 22, bosque());
        jugador.recolectar(3);
        jugador.negociar("Madera", 20, "Hierro", 10, 10);
        assertEquals(45, jugador.getInventario().buscarRecurso("Madera").orElseThrow().getCantidad());
        assertEquals(10, jugador.getInventario().buscarRecurso("Hierro").orElseThrow().getCantidad());
    }

    @Test
    void negociarSinStockLanzaRecursoInsuficienteYNoModifica() {
        Jugador jugador = new Jugador("Ana", 22, playa());
        RecursoInsuficienteException ex = assertThrows(RecursoInsuficienteException.class,
                () -> jugador.negociar("Hierro", 5, "Comida", 5, 3));
        assertEquals("Hierro", ex.getRecurso());
        assertEquals(5, ex.getCantidadPedida());
        assertEquals(0, ex.getCantidadDisponible());
        assertEquals(10, jugador.getInventario().buscarRecurso("Comida").orElseThrow().getCantidad());
    }

    @Test
    void negociarConCantidadNoPositivaEsDatoInvalidoYNoConsume() {
        Jugador jugador = new Jugador("Ana", 22, playa());
        assertThrows(DatoInvalidoException.class, () -> jugador.negociar("Agua", 0, "Madera", 5, 3));
        assertThrows(DatoInvalidoException.class, () -> jugador.negociar("Agua", -2, "Madera", 5, 3));
        assertThrows(DatoInvalidoException.class, () -> jugador.negociar("Agua", 5, "Madera", 0, 3));
        assertEquals(15, jugador.getInventario().buscarRecurso("Agua").orElseThrow().getCantidad());
    }

    @Test
    void negociarConValorInvalidoNoConsume() {
        Jugador jugador = new Jugador("Ana", 22, playa());
        assertThrows(DatoInvalidoException.class, () -> jugador.negociar("Agua", 5, "Madera", 5, 0));
        assertEquals(15, jugador.getInventario().buscarRecurso("Agua").orElseThrow().getCantidad());
        assertTrue(jugador.getInventario().buscarRecurso("Madera").isEmpty());
    }

    @Test
    void jugadoresGuardadosSeComparanPorId() {
        Inventario inventario = new Inventario();
        Jugador a = new Jugador(4, "Ana", 22, playa(), inventario);
        Jugador b = new Jugador(4, "Otro nombre", 40, bosque(), new Inventario());
        Jugador nuevo1 = new Jugador("Ana", 22, playa());
        Jugador nuevo2 = new Jugador("Ana", 22, playa());
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(nuevo1, nuevo2);
        assertNotEquals(nuevo1, a);
    }
}

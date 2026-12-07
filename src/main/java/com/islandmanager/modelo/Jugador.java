package com.islandmanager.modelo;

import com.islandmanager.excepciones.DatoInvalidoException;
import com.islandmanager.excepciones.RecursoInsuficienteException;

/**
 * Representa al usuario / superviviente que administra los recursos en la isla.
 * Demuestra relaciones de composición con Inventario y asociación con Ubicacion.
 *
 * @version 1.0
 */
public class Jugador {

    // --- Atributos privados ---
    private int id;                // Clave primaria en la base (0 = partida no guardada)
    private String nombre;
    private int edad;
    private Inventario inventario; // Relación de Composición (un Jugador posee un Inventario)
    private Ubicacion ubicacion;   // Relación de Asociación (un Jugador está en una Ubicacion)

    /**
     * Constructor usado por el DAO al recuperar una partida guardada:
     * recibe el inventario ya cargado desde la base, sin recursos iniciales.
     */
    public Jugador(int id, String nombre, int edad, Ubicacion ubicacion, Inventario inventario) {
        validarDatos(nombre, edad, ubicacion);
        this.id = id;
        this.nombre = nombre;
        this.edad = edad;
        this.ubicacion = ubicacion;
        this.inventario = (inventario != null) ? inventario : new Inventario();
    }

    /**
     * Constructor que crea al jugador, inicializa su inventario y le asigna su ubicación inicial.
     *
     * @param nombre           Nombre del superviviente.
     * @param edad             Edad del jugador.
     * @param ubicacionInicial Ubicación inicial donde establece su campamento.
     */
    public Jugador(String nombre, int edad, Ubicacion ubicacionInicial) {
        validarDatos(nombre, edad, ubicacionInicial);
        this.nombre = nombre;
        this.edad = edad;
        this.ubicacion = ubicacionInicial;
        this.inventario = new Inventario();

        // Recursos iniciales de supervivencia para comenzar la partida
        this.inventario.agregarRecurso(new Recurso("Agua", 15, 2));
        this.inventario.agregarRecurso(new Recurso("Comida", 10, 3));
    }

    /**
     * Recolecta recursos en la ubicación actual según la intensidad elegida.
     * Calcula la cantidad base más el bonus y lo guarda en el inventario.
     * No imprime: devuelve el texto para que Main (la vista) lo muestre.
     *
     * @param intensidad Nivel de intensidad de la expedición (1: Ligero, 2: Moderado, 3: Exhaustivo).
     * @return Mensaje con la zona, la cantidad obtenida, la base y el bonus.
     */
    public String recolectar(int intensidad) {
        String tipoRecurso = this.ubicacion.getRecursoPrincipal();
        int base = this.ubicacion.getCantidadBase();
        int bonus = this.ubicacion.obtenerBonus(intensidad);
        int totalRecolectado = base + bonus;

        // Determinamos un valor unitario referencial según el recurso
        int valorUnitario = 5;
        if (tipoRecurso.equalsIgnoreCase("Madera")) {
            valorUnitario = 3;
        } else if (tipoRecurso.equalsIgnoreCase("Piedra")) {
            valorUnitario = 4;
        } else if (tipoRecurso.equalsIgnoreCase("Hierro")) {
            valorUnitario = 10;
        }

        Recurso nuevo = new Recurso(tipoRecurso, totalRecolectado, valorUnitario);
        this.inventario.agregarRecurso(nuevo);

        return "\n>> ¡Recoleccion exitosa en " + this.ubicacion.getNombre() + "!\n"
                + ">> Has obtenido: " + totalRecolectado + " unidades de " + tipoRecurso
                + " (Base: " + base + " + Bonus: " + bonus + ").";
    }

    /**
     * Realiza un intercambio de trueque o comercio de recursos con mercaderes de la isla.
     * Estructura de control: valida cantidades y si el recurso a entregar alcanza.
     * Las cantidades no positivas son un dato inválido, no un "recurso insuficiente".
     *
     * @param recursoDar     Nombre del recurso que el jugador entrega.
     * @param cantDar        Cantidad que el jugador debe pagar.
     * @param recursoRecibir Nombre del recurso que el mercader entrega a cambio.
     * @param cantRecibir    Cantidad que el jugador recibe.
     * @param valorRecibir   Valor comercial asignado al nuevo recurso.
     * @throws RecursoInsuficienteException si no tiene el recurso o no le alcanza la cantidad.
     */
    public void negociar(String recursoDar, int cantDar, String recursoRecibir, int cantRecibir, int valorRecibir)
            throws RecursoInsuficienteException {
        if (recursoDar == null || recursoDar.isBlank() || recursoRecibir == null || recursoRecibir.isBlank()) {
            throw new DatoInvalidoException("El nombre del recurso del trueque no puede estar vacío");
        }
        if (cantDar <= 0 || cantRecibir <= 0) {
            throw new DatoInvalidoException("Las cantidades del trueque deben ser mayores a 0");
        }
        if (valorRecibir < 1) {
            throw new DatoInvalidoException("El valor del recurso recibido debe ser >= 1");
        }

        Recurso recursoPropio = this.inventario.buscarRecurso(recursoDar)
                .orElseThrow(() -> new RecursoInsuficienteException(recursoDar, cantDar, 0));

        // Primero se valida todo: si el consumo falla, el inventario queda como estaba.
        if (!recursoPropio.consumir(cantDar)) {
            throw new RecursoInsuficienteException(recursoDar, cantDar, recursoPropio.getCantidad());
        }

        this.inventario.agregarRecurso(new Recurso(recursoRecibir, cantRecibir, valorRecibir));
    }

    /**
     * Valida los datos obligatorios del jugador.
     * Lanza una excepción no verificada porque recibir datos inválidos es un error de programación.
     */
    private static void validarDatos(String nombre, int edad, Ubicacion ubicacion) {
        if (nombre == null || nombre.trim().isEmpty()) {
            throw new DatoInvalidoException("El nombre del jugador no puede estar vacío");
        }
        if (edad < 1 || edad > 120) {
            throw new DatoInvalidoException("La edad debe estar entre 1 y 120 (se recibió " + edad + ")");
        }
        if (ubicacion == null) {
            throw new DatoInvalidoException("El jugador debe tener una ubicación");
        }
    }

    /**
     * Cambia la ubicación actual del jugador a una nueva zona de la isla.
     * No imprime: devuelve el texto para que la vista lo muestre.
     *
     * @param nueva Nueva ubicación seleccionada. No puede ser null.
     * @return Mensaje de traslado.
     */
    public String setUbicacion(Ubicacion nueva) {
        if (nueva == null) {
            throw new DatoInvalidoException("El jugador debe tener una ubicación");
        }
        this.ubicacion = nueva;
        return ">> Te has trasladado a: " + nueva.getNombre();
    }

    /**
     * Muestra la ficha de estado general del jugador y delega la visualización del inventario.
     * Queda en el modelo como ayuda de la consola del trabajo práctico.
     */
    public void mostrarEstado() {
        System.out.println("\n========================================================");
        System.out.println("               ESTADO DEL SUPERVIVIENTE                 ");
        System.out.println("========================================================");
        System.out.println("  Nombre: " + this.nombre + " | Edad: " + this.edad + " años");
        System.out.println("  Ubicacion actual: " + this.ubicacion.getNombre());
        System.out.println("  Recurso abundante local: " + this.ubicacion.getRecursoPrincipal());

        // Delegación de llamada al objeto Inventario
        this.inventario.mostrar();
    }

    // --- Setters usados por el DAO y el CRUD ---

    public void setId(int id) {
        this.id = id;
    }

    public void setNombre(String nombre) {
        validarDatos(nombre, this.edad, this.ubicacion);
        this.nombre = nombre;
    }

    public void setEdad(int edad) {
        validarDatos(this.nombre, edad, this.ubicacion);
        this.edad = edad;
    }

    // --- Métodos Getters ---

    public int getId() {
        return this.id;
    }

    public String getNombre() {
        return this.nombre;
    }

    public int getEdad() {
        return this.edad;
    }

    /**
     * Devuelve el inventario del jugador (composición: no existe sin él).
     * Desde afuera se puede llamar a agregarRecurso o a mostrar. La lista cruda
     * no se puede alterar: getListaRecursos() es de solo lectura. Cada Recurso
     * sí se puede modificar con agregar() y consumir(), que son los métodos del dominio.
     */
    public Inventario getInventario() {
        return this.inventario;
    }

    public Ubicacion getUbicacion() {
        return this.ubicacion;
    }

    /**
     * Dos jugadores guardados son el mismo si comparten id.
     * Una partida nueva tiene id 0: no se la considera igual a otra partida nueva,
     * porque el 0 significa "todavía no está en la base", no una clave real.
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Jugador other)) {
            return false;
        }
        if (this.id == 0 || other.id == 0) {
            return false;
        }
        return this.id == other.id;
    }

    @Override
    public int hashCode() {
        // Si el id pasa de 0 al valor generado por MySQL, el hash cambia.
        // Por eso un Jugador no se usa como clave de un HashMap antes de guardarlo.
        return this.id == 0 ? System.identityHashCode(this) : Integer.hashCode(this.id);
    }

    @Override
    public String toString() {
        return "Jugador #" + this.id + " | " + this.nombre + " (" + this.edad + " años) | "
                + this.ubicacion.getNombre() + " | " + this.inventario.getListaRecursos().size()
                + " recursos, valor total: " + this.inventario.calcularValorTotal();
    }
}

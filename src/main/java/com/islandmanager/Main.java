package com.islandmanager;

import com.islandmanager.dao.JugadorDAO;
import com.islandmanager.dao.JugadorDAOImpl;
import com.islandmanager.excepciones.DAOException;
import com.islandmanager.excepciones.RecursoInsuficienteException;
import com.islandmanager.modelo.Jugador;
import com.islandmanager.modelo.Ubicacion;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Scanner;

/**
 * Clase principal que inicia y coordina el simulador Island Manager.
 * Maneja la interacción por consola con el usuario mediante Scanner,
 * instanciación de objetos y flujo general de decisiones.
 * Desde la versión 2.0 permite guardar la partida en MySQL a través del DAO.
 *
 * @version 2.0
 */
public class Main {

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        try {
            jugar(scanner);
        } catch (NoSuchElementException e) {
            // Entrada cerrada (por ejemplo Ctrl+D). No usamos System.exit:
            // así el finally alcanza a cerrar el Scanner.
            System.out.println("\n>> Entrada finalizada. Cerrando el simulador.");
        } finally {
            scanner.close();
        }
    }

    private static void jugar(Scanner scanner) {
        JugadorDAO jugadorDAO = new JugadorDAOImpl();

        // --- Bienvenida y Portada tipo Ventana de Consola ---
        System.out.println("************************************************************");
        System.out.println("*                                                          *");
        System.out.println("*            ----- ISLAND MANAGER -----                    *");
        System.out.println("*       Supervivencia, Gestion y Comercio en la Isla       *");
        System.out.println("*                                                          *");
        System.out.println("************************************************************");

        // --- Registro de datos del Jugador ---
        System.out.print("\nIngrese su nombre: ");
        String nombre = scanner.nextLine().trim();
        if (nombre.isEmpty()) {
            nombre = "Superviviente";
        }

        System.out.print("Ingrese su edad: ");
        int edad = leerEntero(scanner, 1, 120);

        // --- Catálogo de Ubicaciones Disponibles ---
        // Colección Map: la clave (Integer) es la opción del menú y el valor es la Ubicacion.
        // LinkedHashMap mantiene el orden de inserción, así el menú siempre sale ordenado.
        // Los ids coinciden con los registros de la tabla "ubicacion" (sql/island_manager.sql).
        Map<Integer, Ubicacion> ubicaciones = new LinkedHashMap<>();
        ubicaciones.put(1, new Ubicacion(1, "Playa Arrecife", "Agua", 20));
        ubicaciones.put(2, new Ubicacion(2, "Bosque Nuboso", "Madera", 35));
        ubicaciones.put(3, new Ubicacion(3, "Montaña Rocosa", "Piedra", 25));

        // --- Selección de Ubicación Inicial ---
        System.out.println("\nSeleccione donde desea establecer su campamento base:");
        for (Map.Entry<Integer, Ubicacion> entrada : ubicaciones.entrySet()) {
            Ubicacion u = entrada.getValue();
            System.out.println(entrada.getKey() + ". " + u.getNombre() + " (Recurso: " + u.getRecursoPrincipal() + ")");
        }
        System.out.print("Opcion (1-" + ubicaciones.size() + "): ");
        int opcionUbicacion = leerEntero(scanner, 1, ubicaciones.size());

        // --- Instanciación del Objeto Principal: Jugador ---
        Jugador jugador = new Jugador(nombre, edad, ubicaciones.get(opcionUbicacion));

        System.out.println("\n>> ¡Campamento establecido con exito!");
        System.out.println(">> Bienvenido a la isla, " + jugador.getNombre() + ".");

        // --- Bucle Principal del Simulador ---
        boolean ejecutando = true;

        while (ejecutando) {
            mostrarMenuPrincipal();
            System.out.print("Seleccione una accion (1-6): ");
            int opcion = leerEntero(scanner, 1, 6);

            switch (opcion) {
                case 1:
                    // --- Caso 1: Recolección ---
                    System.out.println("\n--- EXPEDICION DE RECOLECCION ---");
                    System.out.println("Ubicacion actual: " + jugador.getUbicacion().getNombre());
                    System.out.println("Elija la intensidad del trabajo:");
                    System.out.println("1. Ligero (+5 bonus)");
                    System.out.println("2. Moderado (+15 bonus)");
                    System.out.println("3. Exhaustivo (+30 bonus)");
                    System.out.print("Intensidad (1-3): ");
                    int intensidad = leerEntero(scanner, 1, 3);

                    System.out.println(jugador.recolectar(intensidad));
                    break;

                case 2:
                    // --- Caso 2: Negociación / Trueque ---
                    System.out.println("\n--- PUESTO DE COMERCIO Y TRUEQUE ---");
                    System.out.println("Ofertas de mercaderes locales:");
                    System.out.println("1. Entregar 20 de Madera -> Recibir 10 de Hierro");
                    System.out.println("2. Entregar 15 de Piedra -> Recibir 10 de Comida");
                    System.out.println("3. Entregar 10 de Agua   -> Recibir 15 de Madera");
                    System.out.println("4. Cancelar y volver");
                    System.out.print("Seleccione oferta (1-4): ");
                    int oferta = leerEntero(scanner, 1, 4);

                    // try-catch: si no alcanzan los recursos, el método lanza una excepción propia
                    try {
                        if (oferta == 1) {
                            jugador.negociar("Madera", 20, "Hierro", 10, 10);
                            informarTruequeExitoso("20 de Madera por 10 de Hierro");
                        } else if (oferta == 2) {
                            jugador.negociar("Piedra", 15, "Comida", 10, 4);
                            informarTruequeExitoso("15 de Piedra por 10 de Comida");
                        } else if (oferta == 3) {
                            jugador.negociar("Agua", 10, "Madera", 15, 3);
                            informarTruequeExitoso("10 de Agua por 15 de Madera");
                        } else {
                            System.out.println(">> Operacion cancelada. Regresando al menu.");
                        }
                    } catch (RecursoInsuficienteException e) {
                        System.out.println(">> Error en el trueque: " + e.getMessage() + ".");
                        System.out.println(">> Te faltan " + (e.getCantidadPedida() - e.getCantidadDisponible())
                                + " unidades de " + e.getRecurso() + ".");
                    }
                    break;

                case 3:
                    // --- Caso 3: Consulta de Estado e Inventario ---
                    jugador.mostrarEstado();
                    break;

                case 4:
                    // --- Caso 4: Cambiar de Ubicación ---
                    System.out.println("\n--- MAPA DE LA ISLA - VIAJAR ---");
                    for (Map.Entry<Integer, Ubicacion> entrada : ubicaciones.entrySet()) {
                        System.out.println(entrada.getKey() + ". Viajar a " + entrada.getValue().getNombre());
                    }
                    int quedarse = ubicaciones.size() + 1;
                    System.out.println(quedarse + ". Permanecer en el lugar actual");
                    System.out.print("Destino (1-" + quedarse + "): ");
                    int destino = leerEntero(scanner, 1, quedarse);

                    if (ubicaciones.containsKey(destino)) {
                        System.out.println(jugador.setUbicacion(ubicaciones.get(destino)));
                    } else {
                        System.out.println(">> Permaneces en " + jugador.getUbicacion().getNombre() + ".");
                    }
                    break;

                case 5:
                    // --- Caso 5: Guardar partida en MySQL ---
                    guardarPartida(jugadorDAO, jugador);
                    break;

                case 6:
                    // --- Caso 6: Salir del programa ---
                    System.out.println("\n========================================================");
                    System.out.println("Gracias por jugar a Island Manager. ¡Hasta la proxima!");
                    System.out.println("========================================================");
                    ejecutando = false;
                    break;

                default:
                    System.out.println(">> Opcion no valida.");
                    break;
            }
        }
    }

    /**
     * Guarda la partida: la primera vez inserta (CREATE) y las siguientes actualiza (UPDATE).
     * Si la base no está disponible, el juego sigue funcionando y solo se informa el error.
     */
    private static void guardarPartida(JugadorDAO dao, Jugador jugador) {
        try {
            if (jugador.getId() == 0) {
                dao.insertar(jugador);
                System.out.println(">> Partida guardada. Tu numero de partida es #" + jugador.getId() + ".");
            } else {
                dao.actualizar(jugador);
                System.out.println(">> Partida #" + jugador.getId() + " actualizada.");
            }
        } catch (DAOException e) {
            System.out.println(">> No se pudo guardar la partida: " + e.getMessage());
            System.out.println(">> Verifique que MySQL este iniciado y los datos de db.properties.");
        }
    }

    /**
     * Muestra las opciones principales del simulador.
     */
    private static void mostrarMenuPrincipal() {
        System.out.println("\n--------------------------------------------------------");
        System.out.println("                  MENU DE ACCIONES                      ");
        System.out.println("--------------------------------------------------------");
        System.out.println("1. Recolectar recursos en la zona actual");
        System.out.println("2. Negociar / Intercambiar recursos (Trueque)");
        System.out.println("3. Ver estado del superviviente e inventario");
        System.out.println("4. Cambiar de ubicacion");
        System.out.println("5. Guardar partida (MySQL)");
        System.out.println("6. Salir del simulador");
        System.out.println("--------------------------------------------------------");
    }

    /**
     * Imprime el resultado de una operación comercial exitosa.
     */
    private static void informarTruequeExitoso(String detalle) {
        System.out.println(">> ¡Negociacion exitosa! Intercambiaste: " + detalle + ".");
    }

    /**
     * Lee un número entero de la consola garantizando que sea válido y se encuentre en el rango permitido.
     * Captura NumberFormatException cuando el usuario escribió texto en lugar de un número.
     * NoSuchElementException (entrada cerrada, por ejemplo Ctrl+D) no se atrapa acá:
     * sube hasta main, que avisa y cierra el Scanner.
     *
     * @param scanner Objeto Scanner para lectura.
     * @param min     Valor mínimo permitido.
     * @param max     Valor máximo permitido.
     * @return Entero validado dentro del rango [min, max].
     */
    private static int leerEntero(Scanner scanner, int min, int max) {
        int valor;
        while (true) {
            try {
                String entrada = scanner.nextLine().trim();
                valor = Integer.parseInt(entrada);
                if (valor >= min && valor <= max) {
                    return valor;
                } else {
                    System.out.print(">> Ingrese un numero entre " + min + " y " + max + ": ");
                }
            } catch (NumberFormatException e) {
                System.out.print(">> Entrada invalida. Ingrese un numero valido: ");
            }
        }
    }
}

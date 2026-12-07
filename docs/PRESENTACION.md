# Island Manager — Guía para el final

Materia: Programación 2 / Programación Orientada a Objetos, UCES. Actividad 2.
Autores del proyecto: Camilo Ortiz y Georgina Traboni.
Este texto está para defender el trabajo en la oral: qué hace el programa, en qué archivo está cada cosa, y cómo se engancha con los temas de la materia. El README es el resumen de la entrega; acá está el detalle para hablarlo.

---

## 1. Objetivo

Island Manager simula a un superviviente en una isla. El jugador tiene nombre, edad, una zona y un inventario de recursos. Puede recolectar, trocar, viajar y guardar la partida.

La versión 1 era el modelo en memoria y el menú. La Actividad 2 le agrega persistencia: una base MySQL, una conexión JDBC, un DAO con interfaces, sentencias preparadas, transacciones y excepciones propias. El objetivo de la consigna es usar esas herramientas dentro del proyecto que ya veníamos haciendo, no armar un sistema nuevo con frameworks.

El juego sigue siendo explicable línea por línea. No hay Spring, ni Hibernate, ni un pool de conexiones. Hay clases, interfaces, colecciones, excepciones, JDBC y Maven.

---

## 2. Arquitectura por capas

El programa está partido en capas. Cada una conoce a la de abajo por una interfaz o por un método, y no al revés.

| Capa | Paquete | Responsabilidad |
|---|---|---|
| Vista / aplicación | `com.islandmanager` (`Main`, `MainCRUD`) | Lee el teclado, imprime, decide insertar o actualizar. |
| Dominio | `modelo` | Reglas del juego: validar, recolectar, trocar, calcular el valor. |
| Persistencia | `dao` | Traduce objetos a filas. SQL solo acá. |
| Infraestructura | `conexion` | Abre la conexión leyendo la configuración. |
| Errores de dominio y de datos | `excepciones` | Tres excepciones propias, para no tirar `Exception` pelada. |

`Main` depende de `JugadorDAO` (la interfaz), no de `JugadorDAOImpl`. La línea concreta es una sola: `JugadorDAO jugadorDAO = new JugadorDAOImpl();`. Si mañana hubiera otra implementación, el menú no cambia.

```mermaid
classDiagram
    direction TB

    class Main {
        +main(String[] args)
        -jugar(Scanner)
        -guardarPartida(JugadorDAO, Jugador)
        -leerEntero(Scanner, int, int) int
    }
    class MainCRUD {
        +main(String[] args)
        -borrarPorNombreExacto(JugadorDAO, String) int
    }
    class Jugador {
        -int id
        -String nombre
        -int edad
        -Inventario inventario
        -Ubicacion ubicacion
        +Jugador(String, int, Ubicacion)
        +Jugador(int, String, int, Ubicacion, Inventario)
        +recolectar(int) String
        +negociar(String, int, String, int, int)
        +setUbicacion(Ubicacion) String
        +mostrarEstado()
    }
    class Inventario {
        -List~Recurso~ listaRecursos
        +buscarRecurso(String) Optional~Recurso~
        +agregarRecurso(Recurso)
        +calcularValorTotal() int
        +getListaRecursos() List~Recurso~
        +mostrar()
    }
    class Recurso {
        -int id
        -String nombre
        -int cantidad
        -int valor
        +agregar(int)
        +consumir(int) boolean
        +equals(Object) boolean
        +hashCode() int
    }
    class Ubicacion {
        -int id
        -String nombre
        -String recursoPrincipal
        -int cantidadBase
        +obtenerBonus(int) int
        +equals(Object) boolean
        +hashCode() int
    }
    class GenericDAO~T~ {
        <<interface>>
        +insertar(T)
        +buscarPorId(int) Optional~T~
        +listarTodos() List~T~
        +actualizar(T)
        +eliminar(int)
    }
    class JugadorDAO {
        <<interface>>
        +buscarPorNombre(String) List~Jugador~
    }
    class JugadorDAOImpl {
        +insertar(Jugador)
        +actualizar(Jugador)
        +eliminar(int)
        +buscarPorId(int) Optional~Jugador~
        +listarTodos() List~Jugador~
        +buscarPorNombre(String) List~Jugador~
    }
    class ConexionDB {
        +getConexion() Connection
    }
    class DAOException
    class RecursoInsuficienteException
    class DatoInvalidoException

    Main --> Jugador
    Main --> JugadorDAO
    MainCRUD --> JugadorDAO
    MainCRUD --> ConexionDB
    Jugador *-- Inventario : composicion
    Jugador --> Ubicacion : asociacion
    Inventario o-- Recurso : 1 a N
    JugadorDAO --|> GenericDAO : T es Jugador
    JugadorDAOImpl ..|> JugadorDAO
    JugadorDAOImpl --> ConexionDB
    JugadorDAOImpl --> Jugador
    DAOException --|> Exception
    RecursoInsuficienteException --|> Exception
    DatoInvalidoException --|> RuntimeException
```

La estrella llena (`*--`) es composición: el inventario se crea con el jugador y no tiene sentido suelto. En la base eso se refleja con `ON DELETE CASCADE`: se borra el jugador y se van sus recursos. La flecha simple hacia `Ubicacion` es asociación: la zona existe en el catálogo aunque no haya jugadores ahí. El rombo vacío hacia `Recurso` es agregación: el inventario agrupa recursos; cada recurso también se puede construir solo (el DAO lo hace al leer una fila).

---

## 3. Archivo por archivo

### `pom.xml`

Proyecto Maven `com.islandmanager:island-manager:2.0`, empaquetado `jar`.

- `maven.compiler.release` = 17 y el `maven-compiler-plugin` 3.13.0 con `<release>17</release>`. Compila a Java 17 aunque la JDK de la máquina sea más nueva.
- `project.build.sourceEncoding` y `project.reporting.outputEncoding` en UTF-8. Por eso el código puede decir "años" y "Montaña".
- `exec.mainClass` = `com.islandmanager.MainCRUD`, en `<properties>`. El `exec-maven-plugin` 3.1.0 no tiene un `<mainClass>` clavado en `<configuration>`. `mvn exec:java` abre el CRUD. `mvn exec:java -Dexec.mainClass=com.islandmanager.Main` abre el juego, porque el `-D` pisa la propiedad.
- `maven-surefire-plugin` 3.5.2 corre JUnit 5.
- Dependencias: `mysql-connector-j` 8.4.0 (compilación) y `junit-jupiter` 5.11.4 (solo tests).

### `sql/island_manager.sql`

`DROP DATABASE IF EXISTS` y después crea `island_manager` en `utf8mb4`. Tres tablas:

- `ubicacion`: id, nombre único, recurso principal, cantidad base con `CHECK (cantidad_base > 0)`. Datos iniciales con los mismos id que usa `Main`: 1 Playa Arrecife (Agua, 20), 2 Bosque Nuboso (Madera, 35), 3 Montaña Rocosa (Piedra, 25).
- `jugador`: nombre, edad `CHECK (edad BETWEEN 1 AND 120)`, FK `ubicacion_id`.
- `recurso`: FK a `jugador` con `ON DELETE CASCADE`, `CHECK` de cantidad y valor, `UNIQUE (jugador_id, nombre)` para que un jugador no tenga dos filas del mismo material.

Volver a correr el script borra las partidas. Está avisado en el README. Sirve para dejar la base en cero antes de la demo.

### `src/main/resources/db.properties.example`

Plantilla de URL, usuario y contraseña. La copia local `db.properties` está en `.gitignore`. `ConexionDB` también acepta `ISLAND_DB_URL`, `ISLAND_DB_USER` e `ISLAND_DB_PASSWORD`, y si tienen valor pisan al archivo.

### `conexion/ConexionDB.java`

Clase `final` con constructor privado: no se instancia, se usa `ConexionDB.getConexion()`. Carga la configuración una sola vez en un `static final`. El `InputStream` va en try-with-resources. Si no hay datos suficientes, `IllegalStateException` con un mensaje que dice qué copiar o qué variable definir. La `SQLException` de `DriverManager` se convierte en `DAOException`, así el juego no importa JDBC para enterarse de que la base no está.

### `dao/GenericDAO.java`

Interfaz genérica. `T` es la entidad. Métodos: `insertar`, `buscarPorId` (devuelve `Optional<T>`), `listarTodos` (devuelve `List<T>`), `actualizar`, `eliminar`. Todos tiran `DAOException`. El genérico evita copiar cinco firmas por cada entidad. Hoy lo implementa una sola entidad, y eso alcanza para mostrar que `T` se reemplaza por `Jugador`.

### `dao/JugadorDAO.java`

`extends GenericDAO<Jugador>`. Agrega `buscarPorNombre(String texto)`. Herencia de interfaces: el contrato del CRUD más una búsqueda del dominio.

### `dao/JugadorDAOImpl.java`

La clase que hay que poder abrir en la oral.

Sentencias en constantes `private static final String`, todas con `?`.

- `insertar`: guarda el id que el objeto tenía, abre la conexión, `setAutoCommit(false)`, inserta el jugador con `RETURN_GENERATED_KEYS`, exige que venga un id mayor a 0, inserta los recursos en batch, `commit`. Si algo falla, `rollback` y `jugador.setId(idAnterior)`. En un alta, el id anterior es 0, así que `guardarPartida` va a volver a intentar un insert y no un update fantasma.
- `actualizar`: update del jugador; si no afecta filas, `DAOException`. Después borra los recursos de ese id y los vuelve a insertar. Todo en la misma transacción.
- `eliminar`: delete por id. Los recursos caen solos por el `ON DELETE CASCADE`. Si el id no existe, `DAOException`.
- `buscarPorId`, `listarTodos`, `buscarPorNombre`: try-with-resources. `buscarPorNombre` no acepta texto en blanco y escapa `%`, `_` y `\` porque en un `LIKE` siguen siendo comodines aunque el `PreparedStatement` haya separado el valor del SQL. La sentencia lleva `ESCAPE '\'`.
- `mapearJugador` arma la `Ubicacion` con las columnas del `JOIN` y después `cargarInventario` hace otro `SELECT` de recursos. Es una consulta extra por jugador (N+1). Con las pocas filas del trabajo no se nota. Se dejó así para que el mapeo se pueda leer de arriba a abajo.
- `cerrar` solo hace `close()`. No llama a `setAutoCommit(true)`: la especificación de JDBC dice que pasar `autoCommit` de `false` a `true` confirma la transacción que sigue abierta. Si el `rollback` hubiera fallado, esa llamada guardaría justo lo que se quería deshacer.
- Si el `rollback` o el `close` fallan, `java.util.logging.Logger` deja el mensaje y el stack. No se traga el error en silencio.

`insertarRecursos` no pide los id generados del batch. Un `Recurso` recién creado sigue con `id == 0` hasta que se lee de nuevo. No rompe el juego: `actualizar` borra y reinserta el inventario, y nadie usa `recurso.getId()` para decidir un update.

### `modelo/Recurso.java`

Encapsulamiento: atributos privados, cantidad solo por `agregar` y `consumir`. El constructor valida con `DatoInvalidoException` (nombre, cantidad ≥ 0, valor ≥ 1). `equals` y `hashCode` por nombre, ignorando mayúsculas (`Locale.ROOT` para que el hash no dependa del idioma de la máquina). Dos "Madera" son el mismo material aunque tengan distinto stock: el inventario se apoya en esa idea cuando suma cantidades.

### `modelo/Ubicacion.java`

Objeto de valor de una zona. Atributos `final`. El constructor valida id > 0, nombres no vacíos y cantidad base > 0, alineado con la tabla. `obtenerBonus` es el `switch` de la intensidad. `equals` / `hashCode` por id. El id se asigna en el constructor y no tiene setter, así que el contrato de `hashCode` se mantiene.

### `modelo/Inventario.java`

`private final List<Recurso> listaRecursos = new ArrayList<>()` dentro del constructor. `buscarRecurso` devuelve `Optional<Recurso>`. `agregarRecurso` suma si el nombre ya está. `getListaRecursos` devuelve `Collections.unmodifiableList`. `mostrar` imprime la tabla; `calcularValorTotal` solo calcula.

No redefinimos `equals` de `Inventario`. `Recurso.equals` mira el nombre y no la cantidad: si el inventario usara la igualdad de la lista, dos inventarios con "Madera" en distinta cantidad parecerían el mismo. Para el stock se usa `calcularValorTotal` y los getters, no `equals`.

### `modelo/Jugador.java`

Entidad central.

- Partida nueva: valida, crea el inventario (composición) y carga 15 de Agua y 10 de Comida. `id` queda en 0.
- Partida leída de la base: recibe id, datos, ubicación e inventario ya armado.
- `recolectar(int)` calcula base + bonus, elige el valor unitario con `if / else if`, agrega el recurso y devuelve el `String` del mensaje. `Main` lo imprime. El modelo no escribe en `System.out` en este método.
- `negociar(...)` valida primero (cantidades > 0, nombres, valor ≥ 1) con `DatoInvalidoException`. Recién después busca con `Optional.orElseThrow` y llama a `consumir`. Si el consumo falla, el stock no cambió. Si funciona, agrega lo recibido.
- `setUbicacion` rechaza `null` y devuelve el texto del traslado.
- `mostrarEstado` sigue imprimiendo: es la pantalla de la ficha, y le delega la tabla al inventario.
- `equals`: mismo id, y solo si los dos id son distintos de 0. Dos partidas sin guardar no son "la misma persona" por compartir el 0.

### `excepciones/DAOException.java`

Checked. Constructores `(String)` y `(String, Throwable)`. El segundo guarda la `SQLException` como causa (`getCause()`), para no perder el mensaje del motor.

### `excepciones/RecursoInsuficienteException.java`

Checked. El mensaje queda armado en el constructor: "Recurso insuficiente: se necesitan X de Y y solo hay Z". Los getters los usa `Main` para decir cuánto falta, sin parsear el texto.

### `excepciones/DatoInvalidoException.java`

Unchecked (`RuntimeException`). Un dato imposible (edad 200, cantidad negativa) es un error de quien llamó al constructor, no una situación normal del juego. El compilador no obliga a capturarla. `MainCRUD` igual la captura en la demo, para mostrar que se puede.

### `Main.java`

Flujo: portada, nombre, edad, mapa de zonas, alta del `Jugador`, bucle del menú.

El mapa es un `LinkedHashMap<Integer, Ubicacion>` para que el menú salga en el orden 1, 2, 3. Los id coinciden con el SQL. Están escritos en Java y también en el script: si se cambia un id en un solo lado, el `INSERT` del jugador choca con la FK. Se dejó así para que el juego abra sin base. La opción 5 es la única que necesita MySQL.

`guardarPartida`: id 0 → `insertar`; si no → `actualizar`. El `catch (DAOException)` imprime y no corta el proceso.

`leerEntero` captura `NumberFormatException`. `NoSuchElementException` no se atrapa ahí: sale del `while`, la agarra `main` y el `finally` cierra el `Scanner`. Antes había un `System.exit(0)`, que saltaba ese cierre.

### `MainCRUD.java`

Es el `main` que pide la consigna para probar la conexión y el CRUD (como mínimo dos instrucciones; acá están las cuatro operaciones, más búsquedas).

Orden: conectar e imprimir URL y motor; borrar Camilo y Georgina de corridas anteriores (comparación exacta del nombre, porque el `LIKE` es "contiene"); insertar a Camilo (recolecta y troca) y a Georgina; listar; buscar por id y mostrar inventario; buscar `"geo"`; subir la edad de Georgina, mudarla al bosque, recolectar y `actualizar`; borrar a los dos; forzar `DAOException`, `RecursoInsuficienteException`, `DatoInvalidoException` y `UnsupportedOperationException`.

Al terminar no deja filas de prueba. Los id de una segunda corrida no vuelven a 1: `AUTO_INCREMENT` no retrocede cuando se borra.

### Tests (`src/test/java`)

JUnit 5, sin base. 31 tests: constructores válidos e inválidos, bonus de la zona, `equals` / `hashCode`, inventario (suma, `Optional` vacío, lista no modificable, valor total), trueque exitoso, trueque sin stock, trueque con cantidad o valor inválido que no debe consumir, y el tipo de cada excepción (checked vs unchecked, causa de `DAOException`, getters de `RecursoInsuficienteException`).

`mvn test` no necesita MySQL. El CRUD se prueba con `MainCRUD`, que es lo que pide la consigna ("probar desde un archivo con Main").

---

## 4. Cómo entra cada tema de la materia

### Encapsulamiento

Los atributos de `Recurso`, `Jugador`, `Ubicacion` e `Inventario` son `private`. Desde afuera se entra por métodos. La cantidad de un recurso no tiene setter: `agregar` y `consumir` son los únicos que la cambian, y `consumir` puede negarse.

La lista del inventario se devuelve con `Collections.unmodifiableList`. `add` y `clear` desde afuera tiran `UnsupportedOperationException` (lo muestra `MainCRUD` y lo cubre `InventarioTest`).

Límite, para decirlo si lo preguntan: `getInventario()` devuelve el objeto inventario, y cada `Recurso` de la lista se puede `consumir` porque ese método es parte del dominio. No es una fotografía inmutable. La protección es "no me cambies la estructura de la lista por afuera". La mutación válida pasa por los métodos.

### Herencia

No hay una jerarquía grande de personajes. La herencia que sí está, y que la consigna pide via excepciones e interfaces:

- `DAOException` y `RecursoInsuficienteException` extienden `Exception`.
- `DatoInvalidoException` extiende `RuntimeException` (que a su vez extiende `Exception`).
- `JugadorDAO` extiende `GenericDAO<Jugador>`: hereda el contrato CRUD y agrega un método.
- `toString`, `equals` y `hashCode` se heredan de `Object` y se sobreescriben con `@Override`. Si no se sobreescribe `toString`, se ve `Ubicacion@1a2b3c`. Si no se sobreescribe `equals`, dos recursos "Madera" no son iguales.

`Ubicacion` y parte de `Jugador` también muestran composición y asociación, que en la materia se estudian al lado de la herencia: no todo se resuelve extendiendo una clase. Un jugador no "es" un inventario; "tiene" un inventario.

### Interfaces y genéricos

`GenericDAO<T>` es una interfaz con un parámetro de tipo. `JugadorDAO` la especializa en `Jugador`. `JugadorDAOImpl` implementa esa interfaz (`implements`), no la extiende: una clase implementa interfaces y extiende como mucho una clase.

El genérico se ve en el uso: `Optional<Jugador>`, `List<Recurso>`, `Map<Integer, Ubicacion>`, `GenericDAO<Jugador>`. El compilador impide meter un `Recurso` en un `List<Jugador>`. Sin genéricos, esas listas serían de `Object` y habría que castear.

`Main` programa contra la interfaz `JugadorDAO`. `Inventario` guarda un `List`, no un `ArrayList`, en el campo. La implementación (`ArrayList`, `JugadorDAOImpl`, `LinkedHashMap`) se elige en un solo lugar.

### Polimorfismo

El uso concreto: `JugadorDAO dao = new JugadorDAOImpl();`. El tipo de la variable es la interfaz; el objeto es la implementación. `insertar`, `listarTodos` y el resto se resuelven en `JugadorDAOImpl` en tiempo de ejecución. `MainCRUD.borrarPorNombreExacto` recibe `JugadorDAO`, no la clase concreta.

También está el polimorfismo de `Object`: `System.out.println(camilo)` llama al `toString` de `Jugador`, no al de `Object`. Y `assertEquals` de los tests usa el `equals` redefinido.

No hay varios hijos de una clase `Personaje` con un método abstracto `actuar()`. Si lo preguntan: el polimorfismo del trabajo está en la interfaz del DAO y en los métodos heredados de `Object`, que es lo que esta Actividad 2 incorpora. Inventar una jerarquía de biomas solo para "tener herencia" no aportaba al CRUD.

### Colecciones frente a primitivos, y autoboxing

`Inventario` necesita una lista que crece: `ArrayList`. Un `Recurso[]` obligaría a fijar el tamaño o a copiar el arreglo en cada alta.

`Main` usa `Map<Integer, Ubicacion>`. La clave es un objeto `Integer` porque las colecciones no guardan `int`. En `ubicaciones.put(1, playa)` el `1` (primitivo) se mete en un `Integer` solo: autoboxing. Cuando se lee y se asigna a un `int`, unboxing. Si el `Integer` fuera `null`, el unboxing tiraría `NullPointerException`. Por eso el id del jugador es un `int` con el convenio "0 = no guardado", y no un `Integer` nulo.

`LinkedHashMap` y no `HashMap`: el menú tiene que salir en el orden en que se cargaron las zonas. `HashMap` no promete orden.

`Optional` no es una colección, pero evita el `null` que antes devolvía `buscarRecurso`. `orElseThrow` en `negociar` convierte "no está" en `RecursoInsuficienteException`.

Comparación corta para la oral:

- Un `int` se compara con `==`. Siempre tiene valor. El 0 es un valor, no "ausente".
- Un objeto se compara con `equals`. Si no se redefine, `==` y `equals` miran si son el mismo objeto en memoria.
- Por eso `Recurso.equals` mira el nombre, `Ubicacion.equals` y `Jugador.equals` miran el id, y `hashCode` está alineado con eso. Si dos objetos son iguales, tienen el mismo hash. Al revés no es obligatorio: dos hashes iguales no garantizan `equals` verdadero.

### Excepciones checked y unchecked

Checked (`Exception`, pero no `RuntimeException`): el compilador obliga a `try/catch` o a declarar `throws`. En el proyecto: `DAOException`, `RecursoInsuficienteException`, y por debajo `SQLException` e `IOException`, que no salen de su capa.

Unchecked (`RuntimeException`): `DatoInvalidoException`, `NumberFormatException`, `NoSuchElementException`, `UnsupportedOperationException`, `IllegalStateException`.

Criterio que usamos: si puede pasar con el código bien escrito (se cayó MySQL, el jugador no tiene hierro), es checked y el llamador tiene que decidir. Si es un dato que el programa no debería haber fabricado (edad 200, valor 0), es unchecked.

`Main` en el trueque captura la checked y sigue el menú. En `guardarPartida` captura `DAOException` y sigue. `leerEntero` captura `NumberFormatException` y vuelve a pedir el número. `MainCRUD` muestra las cuatro con un mensaje `[... capturada]`.

También hay multi-catch (`DAOException | SQLException` al probar la conexión) y try-with-resources, que cierra solo aunque haya excepción. El `finally` de las transacciones cierra la conexión aunque el `commit` o el `rollback` hayan fallado.

### JDBC

JDBC es la API estándar para hablar con una base desde Java. Nosotros usamos `DriverManager.getConnection`, `Connection`, `PreparedStatement`, `ResultSet` y `Statement.RETURN_GENERATED_KEYS`. El driver concreto es `mysql-connector-j`, declarado en el `pom`: Maven lo baja y lo pone en el classpath. No está el jar commiteado en el repo.

La URL, el usuario y la clave no están en el código fuente. Salen de configuración. Cada método que necesita la base pide una conexión y la cierra. No hay una conexión global abierta todo el juego.

### PreparedStatement e inyección SQL

Una inyección es concatenar lo que escribió el usuario dentro del texto SQL. Si alguien busca `%' OR '1'='1`, un `Statement` armado con concatenación puede cambiar la consulta.

`PreparedStatement` manda el SQL con `?` y los valores aparte (`setString`, `setInt`). El motor no los interpreta como SQL. Todas las sentencias del DAO están escritas así.

Eso no convierte los comodines de `LIKE` en caracteres normales. `%` y `_` siguen significando "cualquier cosa" dentro del patrón. Por eso `buscarPorNombre` los escapa y la sentencia declara `ESCAPE '\'`. Buscar el carácter `%` encuentra solo los nombres que tienen un porcentaje, no todos los jugadores. Un texto en blanco ni siquiera llega a la base: tira `DAOException`.

### Transacciones: commit y rollback

Una transacción agrupa varios SQL para que se confirmen juntos o se deshagan juntos. Guardar un jugador sin su inventario dejaría la base inconsistente con el objeto.

`setAutoCommit(false)` abre ese modo. `commit()` confirma. `rollback()` vuelve al estado anterior al begin. En `insertar` y `actualizar` el jugador y los recursos van en la misma transacción.

Dos detalles que hay que poder decir:

1. El id autogenerado se copia al objeto en memoria antes del `commit`, porque hace falta para el `INSERT` de los recursos (la FK). Si el batch falla, el `rollback` borra la fila, y el `catch` devuelve el id anterior al objeto. La base y la memoria quedan las dos sin esa partida.
2. En el `finally` no se llama a `setAutoCommit(true)`. Ese llamado, con una transacción todavía abierta, la confirma. El cierre es `close()`. El `catch` cubre `SQLException` y también `RuntimeException`, para que un error inesperado también deshaga.

`eliminar` es un solo `DELETE`. La cascada de los recursos la hace el motor por la FK, dentro de esa misma sentencia. No necesita una transacción de varias operaciones.

### Patrón DAO

DAO (Data Access Object) separa el dominio del SQL. `Jugador` no sabe que existe MySQL. `JugadorDAOImpl` no decide las reglas del trueque. La interfaz es el contrato: el juego pide "guardá este jugador" y no arma el `INSERT`.

Beneficio concreto en este proyecto: `Main` y `MainCRUD` comparten la misma interfaz. La prueba de la consigna y el juego no duplican el SQL.

### Maven

Maven compila, baja dependencias, corre tests y puede ejecutar un `main`.

- `mvn -q compile` compila `src/main/java` a `target/classes` y copia `src/main/resources`.
- `mvn test` compila los tests y corre JUnit. Los tests del modelo no abren la base.
- `mvn exec:java` usa la propiedad `exec.mainClass`.

Las versiones de los plugins están escritas en el `pom` para que dos máquinas no dependan de la versión que traiga el super-POM de cada instalación de Maven. El encoding UTF-8 también está declarado: sin eso, en Windows a veces se rompen las tildes.

---

## 5. Mapeo de la consigna, punto por punto

La consigna pide investigar y actualizar el proyecto con estos puntos.

| Punto | Qué pide | Dónde mostrarlo en la oral |
|---|---|---|
| a | Manejo de excepciones (varias) | Las tres clases de `excepciones/`. `negociar` tira checked o unchecked según el caso. `Main` captura el trueque y el fallo de guardado. `leerEntero` captura `NumberFormatException`. `MainCRUD` tiene multi-catch y cuatro capturas al final. Try-with-resources en la conexión, en los `PreparedStatement` y en la lectura del properties. `finally` en las transacciones. |
| b | Al menos una colección | `List`/`ArrayList` en el inventario, `LinkedHashMap` en el menú, `List<Jugador>` en el DAO, `Optional` en las búsquedas, `unmodifiableList`. Comparar con `int` y con un arreglo, como en la sección 4. |
| c | Estructura DAO con Maven | `pom.xml` y el paquete `dao`. Mostrar que `Main` declara `JugadorDAO` y construye `JugadorDAOImpl`. |
| d | Base MySQL y tablas del proyecto | `sql/island_manager.sql`. Mostrar las tres tablas, la FK, el `CHECK` y el `ON DELETE CASCADE`. Relacionarlas con `Jugador`, `Ubicacion` y `Recurso`. |
| e | Conexión desde Java, probada desde un Main | `ConexionDB.getConexion()` y el primer bloque de `MainCRUD`, que imprime la URL y el motor. |
| f | Al menos una interfaz | `GenericDAO` y `JugadorDAO`. Alcanzaba con una; hay dos porque el CRUD genérico y la búsqueda por nombre no son la misma cosa. |
| g | CRUD con JDBC, probado desde un Main, por lo menos dos instrucciones | `JugadorDAOImpl` (las cuatro operaciones, con `PreparedStatement`) y `MainCRUD` (las ejecuta en orden). La opción 5 del juego usa insert y update. |

Criterios de evaluación de la consigna, en criollo:

- Procedimientos preparados y CRUD: toda sentencia del DAO es un `PreparedStatement`. `MainCRUD` hace alta, lectura, modificación y baja.
- Colecciones y primitivos: sección 4 de este documento y la 7.6 del README. `equals` / `hashCode` contra `==`.
- Actualización del proyecto: se adaptó el juego de la versión 1 (sigue el menú, se sumó guardar) en lugar de tirar un CRUD suelto sin dominio.
- Lenguaje de la materia: encapsulamiento, composición, asociación, interfaz, genérico, checked/unchecked, transacción, DAO.
- README: este repositorio. La sección 8 de uso de IA tiene que completarla el equipo antes de entregar.

---

## 6. Cambios de esta mejora, y por qué

Se partió de una revisión del código. Cada ítem se contrastó con el fuente. Lo que se aplicó es lo que se puede defender sin convertir el trabajo en un framework.

### Aplicadas

| Id | Qué se cambió | Por qué |
|---|---|---|
| A1 | En `insertar`, si falla algo después de asignar el id, el `rollback` deshace la fila y el objeto recupera el id anterior. Si MySQL no devuelve un id válido, se considera error y también se deshace. | Si el objeto se quedaba con un id de una fila que no existe, la próxima "Guardar partida" llamaba a `actualizar` y fallaba con "no existe". |
| A2 | El `catch` de `insertar` y `actualizar` también deshace ante una `RuntimeException`. `cerrar` ya no llama a `setAutoCommit(true)`. | Pasar `autoCommit` a `true` con la transacción abierta la confirma. Era lo contrario de "o se graba todo, o no se graba nada". |
| A3 | `db.properties` salió del repo (está en `.gitignore`). Quedó `db.properties.example`. `ConexionDB` lee variables de entorno y, si no están, el archivo. | Una clave en un repo público queda en el historial. La ejecución local sigue documentada: copiar el example, o exportar las tres variables. |
| A4 | `exec.mainClass` pasó a `<properties>`. Se sacó el `<mainClass>` fijo de la configuración del plugin. | Con el valor clavado en `<configuration>`, `-Dexec.mainClass=...Main` no abría el juego. Se verificó: pedir `Recurso` como main intenta ejecutar `Recurso`, no `MainCRUD`. |
| M1 | `Recurso`, `Ubicacion` y `setUbicacion(null)` lanzan `DatoInvalidoException`. Antes `Recurso` tapaba los datos con `Math.max` y `setUbicacion(null)` no hacía nada. | Una sola política: dato imposible = unchecked. Los `CHECK` del SQL y el modelo cuentan la misma regla. |
| M3 (parcial) | `recolectar` y `setUbicacion` devuelven el texto. `Main` y `MainCRUD` lo imprimen. | El cálculo queda en el modelo y el mensaje en la vista. `mostrar` y `mostrarEstado` siguen imprimiendo: son la pantalla de consola del práctico, y extraerlas a otra capa no lo pide la consigna. |
| M5 | `buscarRecurso` devuelve `Optional<Recurso>`. | Misma idea que `buscarPorId`: ausencia explícita, sin `null`. |
| M6 | `equals` / `hashCode` en `Recurso` (nombre), `Ubicacion` (id) y `Jugador` (id, si ya está guardado). | Para poder explicar por qué una colección de objetos necesita igualdad propia y un `int` se compara con `==`. |
| M7 | `Logger` de `java.util.logging` en el fallo de `rollback` y de `close`, con la excepción. | Sin dependencias nuevas. El stack no se pierde. |
| M9 | `buscarPorNombre` rechaza texto en blanco y escapa `%`, `_` y `\`. | El `PreparedStatement` frena la inyección; no frena los comodines del `LIKE`. |
| M10 | Compiler plugin 3.13.0, surefire 3.5.2, JUnit 5. 31 tests del modelo y de las excepciones. | El build queda repetible. Los tests no reemplazan a `MainCRUD`: la consigna pide probar el CRUD desde un `main`. |
| M11 | El README ya no apunta a un `docs/uml.png` que no estaba. El diagrama es Mermaid, en el README y en este archivo. | Una imagen rota en la entrega se ve enseguida. |
| B1 | El campo del inventario es `List<Recurso>`, no `ArrayList<Recurso>`. | Programar contra la interfaz. El getter ya devolvía `List`. |
| B3 | `MainCRUD` borra a Camilo y a Georgina al empezar y al terminar. | Antes cada corrida dejaba otra Georgina, y la demo de "registros restantes: 1" solo coincidía con una base vacía. Ahora, con la base recién creada, quedan 0. |
| B4 | Cantidad no positiva o valor inválido en `negociar` es `DatoInvalidoException`, y se valida antes de `consumir`. | Un 0 no es "recurso insuficiente". Y si se validara después de consumir, el trueque fallido dejaría el stock descontado. |
| B6 | Se sacó `System.exit` de `leerEntero`. La entrada cerrada sube a `main` y el `finally` cierra el `Scanner`. | `System.exit` cortaba el proceso antes del cierre ordenado. |
| B7 | El comentario de `Ubicacion.toString` hablaba de "los datos del recurso". Ahora describe la ubicación. | Era un comentario copiado. |
| B8 | "Montana Rocosa" pasó a "Montaña Rocosa" en `Main` y en el SQL. "anios" pasó a "años" en `toString` y en `mostrarEstado`. | El proyecto ya declara UTF-8. El resto de los textos del menú ("Opcion", "exito", "Gestion") se dejó como estaba para no reescribir toda la interfaz por una cuestión cosmética. |

### Salteadas, y por qué

| Id | Qué pedía la revisión | Por qué no se hizo |
|---|---|---|
| M2 | No exponer el `Inventario`, o devolver copias de cada `Recurso`. | `MainCRUD` muestra la ficha con `getInventario().mostrar()`. Una copia haría que `agregarRecurso` sobre lo devuelto no afecte la partida, y eso es más difícil de explicar que el diseño actual. La lista ya es de solo lectura. El javadoc de `getInventario` y de `getListaRecursos` dice el límite en voz alta: la estructura no se toca desde afuera; el stock se cambia con los métodos del dominio. |
| M4 | Un `UbicacionDAO` para no repetir las tres zonas en Java y en el SQL. | Si `Main` leyera las zonas al arrancar, el juego no abre sin MySQL. Hoy se puede jugar igual y solo la opción 5 necesita la base. El catálogo tiene tres filas fijas. `GenericDAO` ya se usa con `Jugador`. Un segundo DAO sería un plus, y acoplaría el arranque a la base: para esta defensa es contraproducente. |
| M6 en `Inventario` | `equals` / `hashCode` también ahí. | `Recurso.equals` ignora la cantidad. Un `equals` de inventario basado en la lista trataría como iguales dos stocks distintos del mismo material. Se explica en la oral en lugar de codificar una igualdad engañosa. |
| M8 | Un `JOIN` para no hacer una consulta de recursos por cada jugador. | Con dos filas no cambia la demo, y `mapearJugador` dejaría de leerse en orden. Si lo preguntan: es un N+1, se nota con muchos jugadores, y el arreglo sería un solo `SELECT` con `JOIN` agrupando en memoria por `jugador_id`. |
| B2 | Sacar `useSSL=false` y `allowPublicKeyRetrieval=true`. | En el MySQL 8 local del laboratorio esas opciones evitan un error de conexión. En un servidor remoto debilitarían el canal. Quedaron en el example, con un comentario que dice para qué sirven. |
| B5 | Pedir los id generados en el batch de recursos. | En el Connector/J, `getGeneratedKeys` después de `executeBatch` es frágil. El flujo real no usa ese id: `actualizar` borra y reinserta. Quedó documentado en el método. |
| B9 | Dejar de hacer `DROP DATABASE` al inicio del script. | Es el reset de la demo. El README avisa que borra las partidas. Un segundo script "crear si no existe" duplicaría el SQL sin pedirlo la consigna. |

---

## 7. Preguntas probables, con una respuesta corta

**¿Qué pasa si se cae la base a la mitad de guardar el inventario?**
El `catch` hace `rollback`. No queda el jugador sin recursos. En el alta, el objeto vuelve al id que tenía (0 si nunca se había guardado). `guardarPartida` muestra el error y el menú sigue.

**¿Por qué no ponés `setAutoCommit(true)` en el `finally`?**
Porque si la transacción sigue abierta, ese cambio la confirma. Yo ya hice `commit` o `rollback` en el camino normal. En el cierre solo hago `close()`, porque esta conexión no vuelve a un pool.

**¿El `PreparedStatement` me salva de cualquier cosa que escriba el usuario?**
Te salva de la inyección: el valor no se pega al texto SQL. En un `LIKE`, `%` y `_` siguen siendo comodines. Por eso los escapo y uso `ESCAPE`.

**¿Por qué `DAOException` es checked y `DatoInvalidoException` no?**
Que MySQL no responda puede pasar aunque el código esté bien, y quiero obligar a `Main` a decidir. Una edad de 200 no debería armarse: es un error de quien llamó al constructor, y heredar de `RuntimeException` no obliga a capturarla en cada método.

**¿Por qué `Optional` y no `null`?**
`null` se olvida y termina en `NullPointerException`. `Optional.empty()` obliga a `orElseThrow`, `ifPresent` o `isEmpty`. `buscarPorId` y `buscarRecurso` usan eso.

**¿Por qué un `ArrayList` y no un arreglo?**
El inventario crece cuando aparece un recurso nuevo. El arreglo tiene tamaño fijo. El campo está declarado como `List` para no atar el resto del código a `ArrayList`.

**¿Por qué `Integer` en el mapa si la opción es un número?**
`Map` no acepta `int`. El `1` que paso en `put` se boxea a `Integer`. Al leerlo a un `int`, se unboxea.

**¿Composición o asociación?**
Composición con el inventario: nace con el jugador y se borra con él (`ON DELETE CASCADE`). Asociación con la ubicación: la zona existe en el catálogo aunque nadie esté ahí.

**¿Para qué un `GenericDAO` si hay un solo DAO?**
Para que el CRUD sea un contrato reutilizable y `JugadorDAO` solo agregue lo propio del jugador (`buscarPorNombre`). `T` está usado: es `Jugador`. No hice un `UbicacionDAO` porque cargar las zonas desde la base al prender el juego lo dejaría inutilizable sin MySQL.

**¿Dónde están el usuario y la clave?**
En `db.properties`, que no se sube, o en las variables `ISLAND_DB_*`. En el repo está solo el example, con una clave de mentira para reemplazar. Una clave real en Git queda en el historial aunque después borres el archivo.

**¿Dos recursos con el mismo nombre y distinta cantidad son iguales?**
Sí, a propósito: son el mismo material. La cantidad es el stock, no la identidad. Por eso el inventario, cuando agregás madera de nuevo, suma en vez de meter otra fila. La base repite esa regla con `UNIQUE (jugador_id, nombre)`.

**¿Qué es el id 0?**
Un `int` no puede ser `null`. 0 significa "esta partida todavía no está en la base". `guardarPartida` elige `insertar` o `actualizar` con eso. Por eso, si el insert falla, hay que volver a poner 0.

**¿Qué hace Maven en este proyecto?**
Compila en Java 17, baja el driver de MySQL, corre los tests con Surefire y ejecuta el `main` que diga `exec.mainClass`.

**¿El `DROP DATABASE` no es peligroso?**
Sí, borra las partidas de `island_manager`. Es el script de reset, y el README lo dice. No lo corro en una base que tenga otra cosa.

**¿Los tests reemplazan al `MainCRUD`?**
No. Los tests cubren el modelo y las excepciones sin MySQL. La consigna pide probar la conexión y el CRUD desde un `main`. Eso es `MainCRUD`.

**¿Usaron inteligencia artificial?**
Leer la sección 8 del README, completada por el equipo. No inventar en el momento un uso que no esté escrito ahí. La consigna pide decir para qué se usó y qué se aprendió, si es que se usó.

---

## 8. Guion de la demo, paso a paso

Hacerlo en este orden. Si algo falla, el punto 4 (tests) y el punto 6 (juego sin guardar) igual se pueden mostrar.

1. **Mostrar el árbol.** `src/main/java` con modelo, dao, conexion y excepciones. `sql/island_manager.sql`. `pom.xml`. Aclarar que `db.properties` no está en Git: está el example.

2. **Abrir el diagrama** de la sección 2 de este archivo (o el del README) y nombrar composición, asociación y la interfaz del DAO. Treinta segundos, no leer todos los métodos.

3. **Base.** En una consola:
   ```bash
   mysql -u root -p < sql/island_manager.sql
   ```
   Decir en voz alta que el `DROP DATABASE` borra partidas anteriores. Mostrar las tres filas de `ubicacion` si piden la tabla: los id 1, 2 y 3 son los mismos que arma `Main`.

4. **Tests, sin base.**
   ```bash
   mvn test
   ```
   Tienen que pasar los 31. Decir: esto no toca MySQL; prueba validaciones, inventario, trueque y el tipo de cada excepción.

5. **CRUD.**
   ```bash
   mvn exec:java
   ```
   Recorrer la salida con el dedo: conexión, limpieza, insert de Camilo y Georgina, listado, búsqueda por id con la tabla del inventario, búsqueda por `geo`, update (31 años, bosque, 210 de valor), delete de los dos, `Registros restantes: 0`, y las cuatro excepciones capturadas. Si el `Motor:` dice otra versión, es lo que devuelve el servidor: el programa no la tiene escrita a fuego.

6. **Juego.**
   ```bash
   mvn exec:java -Dexec.mainClass=com.islandmanager.Main
   ```
   Nombre y edad, zona 2 (Bosque Nuboso), opción 1 con intensidad 3 (65 de madera), opción 2 oferta 1 (trueque por hierro), opción 3 (ficha: 22 años, 45 de madera, 10 de hierro), opción 5 (guardar; el número es 1 solo si la tabla estaba vacía), opción 6.

   Si sobra un minuto: volver a entrar, ir al trueque de madera sin haber recolectado, y mostrar que el juego no se corta y dice cuántas faltan.

   Si MySQL está apagado: la opción 5 imprime el error y el menú sigue. Eso también es parte del diseño. Decirlo, no esconderlo.

7. **Si piden código, abrir solo estos tres lugares, en este orden.**
   - `JugadorDAOImpl.insertar`: `setAutoCommit(false)`, id generado, batch, `commit`, y el `catch` que restaura el id.
   - `Jugador.negociar`: la validación de cantidades antes del `consumir`, y el `orElseThrow`.
   - `pom.xml`: la propiedad `exec.mainClass` y la dependencia de MySQL.

8. **Cerrar con una frase.** El juego modela al superviviente con objetos. La Actividad 2 guarda ese mismo objeto en MySQL, con un DAO, sentencias preparadas y una transacción que no deja al jugador a medias. Las excepciones separan "la base falló" de "este dato no tiene sentido".

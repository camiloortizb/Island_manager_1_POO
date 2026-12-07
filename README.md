# Island Manager — Simulador de Supervivencia y Comercio

> **Proyecto Completo Cuatrimestral (PCC) — Programación Orientada a Objetos en Java**
> **Evaluación:** Primer Parcial (Parte 1: Repositorio, Código y UML | Parte 2: Exposición en Aula)
> **Actividad 2:** JDBC, DAO con Maven, MySQL, manejo de excepciones y colecciones (ver secciones 7 y 8)
> **Autores:** Camilo Ortiz — Georgina Traboni
> **Lenguaje:** Java 17 · **Build:** Maven · **Base de datos:** MySQL 8 (el código también corre contra MariaDB 10.11)

Para defender el trabajo en el final, el detalle de cada clase y el guion de la demo están en [docs/PRESENTACION.md](docs/PRESENTACION.md).

---

## 1. Resumen y objetivo del proyecto

Island Manager es un simulador interactivo de supervivencia, administración y negociación de recursos, desarrollado bajo el paradigma de Programación Orientada a Objetos (POO) en Java.

El usuario asume el rol de un superviviente recién llegado a una isla. Con un menú de consola (`Scanner`) puede:

- Registrar sus datos (nombre y edad).
- Elegir el campamento inicial: Playa Arrecife, Bosque Nuboso o Montaña Rocosa.
- Administrar un inventario de recursos (Agua, Madera, Piedra, Comida, Hierro).
- Hacer expediciones de recolección. A más intensidad, más bonus.
- Intercambiar recursos con mercaderes (trueque).
- Cambiar de ubicación dentro de la isla.
- Guardar la partida en MySQL (desde la versión 2.0). Si la base no responde, el juego avisa y sigue.

El modelo valida datos inválidos con `DatoInvalidoException`. El trueque, si no alcanza el recurso, lanza `RecursoInsuficienteException`. La persistencia está en un DAO con `PreparedStatement` y transacciones.

---

## 2. Estructura del repositorio

```text
Island_manager_1_POO/
│
├── pom.xml
├── sql/
│   └── island_manager.sql
├── docs/
│   └── PRESENTACION.md                     # Guía para el final (diagrama, conceptos, guion)
├── src/main/resources/
│   └── db.properties.example               # Plantilla. db.properties NO se versiona
└── src/main/java/com/islandmanager/
    ├── Main.java                           # Juego por consola
    ├── MainCRUD.java                       # Prueba de conexión y CRUD
    ├── modelo/
    │   ├── Jugador.java
    │   ├── Inventario.java
    │   ├── Recurso.java
    │   └── Ubicacion.java
    ├── dao/
    │   ├── GenericDAO.java                 # Interfaz CRUD genérica
    │   ├── JugadorDAO.java
    │   └── JugadorDAOImpl.java
    ├── conexion/
    │   └── ConexionDB.java
    └── excepciones/
        ├── DAOException.java
        ├── RecursoInsuficienteException.java
        └── DatoInvalidoException.java

src/test/java/com/islandmanager/          # JUnit 5, sin MySQL
    ├── modelo/   JugadorTest, InventarioTest, RecursoTest, UbicacionTest
    └── excepciones/   ExcepcionesTest
```

`src/main/resources/db.properties` se crea en cada máquina copiando el example. Está en `.gitignore`.

---

## 3. Diagrama de clases

El diagrama vive en el repositorio (Mermaid) para que no dependa de una imagen suelta. La versión comentada, con los métodos que hay que poder explicar, está en [docs/PRESENTACION.md](docs/PRESENTACION.md).

```mermaid
classDiagram
    direction TB
    class Main
    class MainCRUD
    class Jugador
    class Inventario
    class Recurso
    class Ubicacion
    class GenericDAO~T~
    class JugadorDAO
    class JugadorDAOImpl
    class ConexionDB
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
    JugadorDAO --|> GenericDAO : extiende
    JugadorDAOImpl ..|> JugadorDAO : implementa
    JugadorDAOImpl --> ConexionDB
    DAOException --|> Exception
    RecursoInsuficienteException --|> Exception
    DatoInvalidoException --|> RuntimeException
```

Relaciones: composición `Jugador` → `Inventario` (el inventario nace con el jugador y en la base se borra en cascada), asociación `Jugador` → `Ubicacion`, agregación `Inventario` → `Recurso`. `JugadorDAO` extiende `GenericDAO<Jugador>`. `JugadorDAOImpl` implementa `JugadorDAO`. `DAOException` y `RecursoInsuficienteException` heredan de `Exception` (checked). `DatoInvalidoException` hereda de `RuntimeException` (unchecked).

---

## 4. Análisis de clases y conceptos de POO

El código de la aplicación (sin los tests) son **13 archivos Java: 11 clases y 2 interfaces**, en 5 paquetes.

| Paquete | Clases / interfaces | Cantidad |
|---|---|---|
| `com.islandmanager` | `Main`, `MainCRUD` | 2 clases |
| `modelo` | `Jugador`, `Inventario`, `Recurso`, `Ubicacion` | 4 clases |
| `dao` | `GenericDAO<T>`, `JugadorDAO` (interfaces), `JugadorDAOImpl` | 2 interfaces + 1 clase |
| `conexion` | `ConexionDB` | 1 clase |
| `excepciones` | `DAOException`, `RecursoInsuficienteException`, `DatoInvalidoException` | 3 clases |

Los tests suman 5 clases más (`JugadorTest`, `InventarioTest`, `RecursoTest`, `UbicacionTest`, `ExcepcionesTest`). No forman parte del modelo que se entrega como juego: cubren el dominio sin levantar MySQL.

En la versión 1 (Primer Parcial) el proyecto tenía 5 clases: las 4 de `modelo` y `Main`. En la Actividad 2 se sumaron `MainCRUD`, la capa DAO, la conexión y las excepciones propias.

### 4.1 Modelo

**`Recurso.java`**

- Atributos `private`: `id`, `nombre`, `cantidad`, `valor`. No hay setters de cantidad: cambia solo con `agregar(int)` y `consumir(int)`.
- `Recurso(String nombre, int cantidad, int valor)` lanza `DatoInvalidoException` si el nombre está vacío, la cantidad es negativa o el valor es menor a 1.
- `Recurso(int id, String nombre, int cantidad, int valor)` lo usa el DAO al leer de la base. Delega en el constructor anterior con `this(...)`.
- `agregar(int cant)` suma solo si `cant > 0`. `consumir(int cant)` devuelve `true` solo si `cant` es positiva y no supera el stock.
- `equals` / `hashCode`: dos recursos son el mismo material si el nombre coincide sin importar mayúsculas. La cantidad no entra en la igualdad.
- `toString()`: por ejemplo `Madera: 45 unidades (Valor: 3 c/u)`.

**`Inventario.java`**

- Campo `private final List<Recurso> listaRecursos`, creado como `new ArrayList<>()`. Se programa contra la interfaz `List`.
- `Optional<Recurso> buscarRecurso(String nombre)`: for-each con `equalsIgnoreCase`. Si no está, `Optional.empty()` (no `null`).
- `agregarRecurso(Recurso nuevo)`: ignora `null`. Si el nombre ya existe, suma la cantidad; si no, lo agrega a la lista.
- `mostrar()`: imprime la tabla (vista de consola). `calcularValorTotal()`: acumula `cantidad * valor`.
- `getListaRecursos()` devuelve `Collections.unmodifiableList(...)`. Un `clear()` desde afuera lanza `UnsupportedOperationException`. Cada `Recurso` de adentro sigue siendo mutable con `agregar` / `consumir`: esa es la vía del dominio para cambiar el stock. `Jugador.getInventario()` devuelve el inventario entero a propósito, para que el juego y el CRUD llamen a `mostrar()` y `agregarRecurso()`.

**`Ubicacion.java`**

- Atributos `private final`: `id`, `nombre`, `recursoPrincipal`, `cantidadBase`. Una vez creada no cambia.
- El constructor lanza `DatoInvalidoException` si el id no es mayor a 0, el nombre o el recurso principal están vacíos, o `cantidadBase` no es mayor a 0. Esas reglas acompañan los `CHECK` y los `NOT NULL` del SQL.
- `obtenerBonus(int intensidad)`: `switch` — 1 → +5, 2 → +15, 3 → +30, cualquier otro valor → 0.
- `equals` / `hashCode` por `id` (la zona de la tabla `ubicacion`). El id no se reasigna, así que el hash no cambia.

**`Jugador.java`**

- Composición con `Inventario`: lo crea el constructor de partida nueva. Asociación con `Ubicacion`: la zona actual, que se cambia con `setUbicacion`.
- `Jugador(String nombre, int edad, Ubicacion ubicacionInicial)`: partida nueva, `id == 0`, arranca con 15 de Agua (valor 2) y 10 de Comida (valor 3).
- `Jugador(int id, String nombre, int edad, Ubicacion ubicacion, Inventario inventario)`: lo usa el DAO para reconstruir una partida. Si el inventario viene `null`, crea uno vacío.
- `validarDatos` (privado, estático) lanza `DatoInvalidoException` si el nombre está vacío, la edad no está entre 1 y 120, o la ubicación es `null`. Lo usan los dos constructores, `setNombre` y `setEdad`.
- `String recolectar(int intensidad)`: base de la zona + bonus. El valor unitario sale de un `if-else if` (Madera 3, Piedra 4, Hierro 10, el resto 5). Agrega el recurso al inventario y **devuelve el texto**. No imprime: lo imprime `Main` o `MainCRUD`.
- `void negociar(String recursoDar, int cantDar, String recursoRecibir, int cantRecibir, int valorRecibir) throws RecursoInsuficienteException`. Si una cantidad no es positiva, el nombre está vacío o el valor recibido es menor a 1, lanza `DatoInvalidoException` **antes** de tocar el stock. Si el recurso no está, `RecursoInsuficienteException` con disponible 0. Si no alcanza, la misma excepción con la cantidad real. Si alcanza, descuenta y agrega lo recibido.
- `String setUbicacion(Ubicacion nueva)`: si `nueva` es `null`, `DatoInvalidoException`. Si no, cambia la zona y devuelve el mensaje de traslado.
- `mostrarEstado()` imprime la ficha y le delega la tabla a `inventario.mostrar()`.
- `equals` / `hashCode`: dos jugadores ya guardados (id distinto de 0) son el mismo si comparten id. Dos partidas nuevas (id 0) no se consideran iguales. El hash de una partida nueva usa la identidad del objeto; cuando MySQL asigna el id, el hash cambia. Por eso un `Jugador` no se usa como clave de un `HashMap` antes de guardarlo.
- `toString()`: `Jugador #1 | Camilo (24 años) | Bosque Nuboso | 4 recursos, valor total: 295`.

### 4.2 Excepciones propias

| Clase | Hereda de | Tipo | Uso |
|---|---|---|---|
| `DAOException` | `Exception` | checked | Envuelve `SQLException` (y la guarda como causa) para que el resto del programa no dependa de JDBC. También un texto de búsqueda vacío. |
| `RecursoInsuficienteException` | `Exception` | checked | La lanza `Jugador.negociar()`. Guarda `recurso`, `cantidadPedida` y `cantidadDisponible`. |
| `DatoInvalidoException` | `RuntimeException` | unchecked | Nombre vacío, edad fuera de rango, ubicación nula, cantidad negativa, valor menor a 1, cantidades de trueque no positivas. |

### 4.3 Conexión

**`ConexionDB.java`** — clase `final`, constructor privado.

Orden de lectura:

1. Si existe `db.properties` en el classpath, lo carga (try-with-resources sobre el `InputStream`).
2. Si están definidas y no vacías, pisan al archivo: `ISLAND_DB_URL`, `ISLAND_DB_USER`, `ISLAND_DB_PASSWORD`.
3. Si falta la URL, el usuario o la clave, lanza `IllegalStateException` indicando copiar el example o definir las variables.

`getConexion()` abre una conexión nueva con `DriverManager.getConnection(...)` y convierte la `SQLException` en `DAOException`. Quien la pide la cierra (try-with-resources, o `cerrar` en las transacciones).

### 4.4 Acceso a datos (DAO)

- `GenericDAO<T>`: `void insertar(T)`, `Optional<T> buscarPorId(int)`, `List<T> listarTodos()`, `void actualizar(T)`, `void eliminar(int)`. Todos declaran `throws DAOException`.
- `JugadorDAO extends GenericDAO<Jugador>` y agrega `List<Jugador> buscarPorNombre(String texto)`.
- `JugadorDAOImpl`: JDBC con `PreparedStatement`. `mapearJugador` arma la `Ubicacion` con el `JOIN`. `cargarInventario` lee los recursos de ese jugador. `insertar` y `actualizar` son transacciones: `setAutoCommit(false)`, `commit`, y `rollback` si hay `SQLException`, `DAOException` o cualquier `RuntimeException`.

Detalle del `insertar` que conviene poder explicar: el id generado se asigna al objeto recién cuando MySQL lo devuelve, y **si después falla el batch de recursos se hace rollback y se restaura el id anterior** (en un alta, vuelve a 0). Si no, `guardarPartida` vería un id distinto de 0 y la próxima vez llamaría a `actualizar` sobre una fila que no existe. `cerrar` hace `close()` y **no** llama a `setAutoCommit(true)`, porque ese cambio confirmaría una transacción que todavía estuviera abierta.

`buscarPorNombre` rechaza texto vacío y escapa `%`, `_` y `\` antes de armar el patrón del `LIKE` (`ESCAPE '\'`). El `PreparedStatement` evita la inyección; el escape evita que un `%` del usuario sea un comodín.

Los errores de rollback o de cierre se registran con `java.util.logging.Logger` (sin librerías extra), con la excepción como causa.

### 4.5 Programas principales

**`Main.java`** — el juego.

- Pide nombre y edad. Si el nombre queda vacío, usa `"Superviviente"`.
- Catálogo en un `LinkedHashMap<Integer, Ubicacion>`. La clave es la opción del menú. Los id 1, 2 y 3 coinciden con el `INSERT` del script. El juego arma este mapa en memoria para poder jugar aunque MySQL no esté levantado.
- `while (ejecutando)` con `switch` de 6 opciones: recolectar, trueque, ver estado, viajar, guardar, salir.
- El trueque captura `RecursoInsuficienteException` y muestra cuántas unidades faltan (`pedida - disponible`).
- `guardarPartida`: `insertar` si `jugador.getId() == 0`, si no `actualizar`. Si falla, captura `DAOException`, avisa y el juego sigue.
- `leerEntero`: `nextLine()` + `Integer.parseInt`, rango en un `while (true)`, captura `NumberFormatException`. Si se cierra la entrada (`NoSuchElementException`, por ejemplo Ctrl+D), la excepción sube a `main`, que avisa y cierra el `Scanner` en un `finally`. No usa `System.exit`.

**`MainCRUD.java`** — prueba de la Actividad 2.

Prueba la conexión (try-with-resources y multi-catch `DAOException | SQLException`) y después: limpieza de partidas de prueba anteriores llamadas exactamente Camilo o Georgina, CREATE (2 jugadores), READ (listar, por id, por nombre), UPDATE, DELETE de los dos. Al final fuerza 4 excepciones. La salida real está en la sección 6.2.

---

## 5. Cómo ejecutar

### 5.1 Requisitos

- JDK 17 o superior (compila con `--release 17`; en esta verificación se usó JDK 21).
- Maven 3.8 o superior.
- MySQL 8, con la base creada por `sql/island_manager.sql`.

### 5.2 Base de datos

```bash
mysql -u root -p < sql/island_manager.sql
```

El script empieza con `DROP DATABASE IF EXISTS island_manager`. Si lo volvés a correr, se borran las partidas guardadas.

### 5.3 Credenciales

No hay usuario ni contraseña en el repositorio. Copiá la plantilla y completá los datos de tu MySQL local:

```bash
cp src/main/resources/db.properties.example src/main/resources/db.properties
```

```properties
db.url=jdbc:mysql://localhost:3306/island_manager?useSSL=false&serverTimezone=America/Argentina/Buenos_Aires&allowPublicKeyRetrieval=true
db.user=root
db.password=LA_CLAVE_DE_TU_MYSQL
```

`useSSL=false` y `allowPublicKeyRetrieval=true` alcanzan para MySQL en localhost (típico de MySQL 8 en la máquina de cursada). En un servidor remoto conviene SSL.

Otra opción, sin archivo: exportar `ISLAND_DB_URL`, `ISLAND_DB_USER` e `ISLAND_DB_PASSWORD`. Si la variable tiene valor, pisa la del archivo.

Después de editar `db.properties` hay que volver a compilar (o correr con Maven, que copia `src/main/resources` a `target/classes`). `db.properties` está en `.gitignore`. No subas una clave real: aunque la saques del árbol, queda en el historial de Git.

### 5.4 Compilar, testear y correr

```bash
mvn -q compile
mvn test

# Prueba de conexión + CRUD. La clase por defecto es la propiedad exec.mainClass del pom.
mvn exec:java

# Juego por consola. -Dexec.mainClass pisa la propiedad.
mvn exec:java -Dexec.mainClass=com.islandmanager.Main
```

En `pom.xml`, `<exec.mainClass>com.islandmanager.MainCRUD</exec.mainClass>` está en `<properties>`, no dentro de `<configuration>` del plugin. Por eso el `-D` de la línea de comandos la reemplaza de verdad. También se puede abrir el proyecto en IntelliJ, NetBeans o Eclipse y ejecutar cada `main`.

Plugins con versión fija: `maven-compiler-plugin` 3.13.0 (`release` 17), `maven-surefire-plugin` 3.5.2, `exec-maven-plugin` 3.1.0. Dependencias: `mysql-connector-j` 8.4.0 y `junit-jupiter` 5.11.4 (scope `test`). Encoding de fuentes y de reportes: UTF-8.

---

## 6. Demostración de flujo en consola

### 6.1 Juego (`Main`)

Transcripción de una corrida real, con la base recién creada por el script:

```bash
printf 'Pepito Lopez\n22\n2\n1\n3\n2\n1\n3\n5\n6\n' | mvn -q exec:java -Dexec.mainClass=com.islandmanager.Main
```

El programa no hace eco del teclado: lo muestra la terminal. Acá lo tipeado queda en la misma línea que el prompt. El menú completo se imprime en cada vuelta del `while`. Abajo se muestra entero la primera vez; en las siguientes solo queda el prompt `Seleccione una accion (1-6):`, para poder leer la corrida. El resto de las líneas es la salida de esa ejecución.

```text
************************************************************
*                                                          *
*            ----- ISLAND MANAGER -----                    *
*       Supervivencia, Gestion y Comercio en la Isla       *
*                                                          *
************************************************************

Ingrese su nombre: Pepito Lopez
Ingrese su edad: 22

Seleccione donde desea establecer su campamento base:
1. Playa Arrecife (Recurso: Agua)
2. Bosque Nuboso (Recurso: Madera)
3. Montaña Rocosa (Recurso: Piedra)
Opcion (1-3): 2

>> ¡Campamento establecido con exito!
>> Bienvenido a la isla, Pepito Lopez.

--------------------------------------------------------
                  MENU DE ACCIONES
--------------------------------------------------------
1. Recolectar recursos en la zona actual
2. Negociar / Intercambiar recursos (Trueque)
3. Ver estado del superviviente e inventario
4. Cambiar de ubicacion
5. Guardar partida (MySQL)
6. Salir del simulador
--------------------------------------------------------
Seleccione una accion (1-6): 1

--- EXPEDICION DE RECOLECCION ---
Ubicacion actual: Bosque Nuboso
Elija la intensidad del trabajo:
1. Ligero (+5 bonus)
2. Moderado (+15 bonus)
3. Exhaustivo (+30 bonus)
Intensidad (1-3): 3

>> ¡Recoleccion exitosa en Bosque Nuboso!
>> Has obtenido: 65 unidades de Madera (Base: 35 + Bonus: 30).

Seleccione una accion (1-6): 2

--- PUESTO DE COMERCIO Y TRUEQUE ---
Ofertas de mercaderes locales:
1. Entregar 20 de Madera -> Recibir 10 de Hierro
2. Entregar 15 de Piedra -> Recibir 10 de Comida
3. Entregar 10 de Agua   -> Recibir 15 de Madera
4. Cancelar y volver
Seleccione oferta (1-4): 1
>> ¡Negociacion exitosa! Intercambiaste: 20 de Madera por 10 de Hierro.

Seleccione una accion (1-6): 3

========================================================
               ESTADO DEL SUPERVIVIENTE
========================================================
  Nombre: Pepito Lopez | Edad: 22 años
  Ubicacion actual: Bosque Nuboso
  Recurso abundante local: Madera

+------------------------------------------------------+
|               INVENTARIO DE RECURSOS                 |
+------------------------------------------------------+
|  • Agua         :   15 unidades  (Valor:   2 c/u) |
|  • Comida       :   10 unidades  (Valor:   3 c/u) |
|  • Madera       :   45 unidades  (Valor:   3 c/u) |
|  • Hierro       :   10 unidades  (Valor:  10 c/u) |
+------------------------------------------------------+

Seleccione una accion (1-6): 5
>> Partida guardada. Tu numero de partida es #1.

Seleccione una accion (1-6): 6

========================================================
Gracias por jugar a Island Manager. ¡Hasta la proxima!
========================================================
```

El `#1` sale si la tabla `jugador` está vacía y el `AUTO_INCREMENT` arranca en 1 (base recién creada). Si antes corriste `MainCRUD` u otra partida, el número sigue la secuencia y no vuelve a 1.

Si en el trueque no alcanza el recurso, el juego no se corta. Corrida real (Playa, oferta 1, sin madera):

```text
>> Error en el trueque: Recurso insuficiente: se necesitan 20 de Madera y solo hay 0.
>> Te faltan 20 unidades de Madera.
```

Si MySQL no está iniciado, la opción 5 imprime el mensaje de `DAOException` (en una corrida sin servidor fue `Communications link failure`) y esta línea:

```text
>> Verifique que MySQL este iniciado y los datos de db.properties.
```

El menú sigue. Cuentas de esa partida: Agua 15×2 + Comida 10×3 = 60 al empezar. En el Bosque, intensidad 3: base 35 + bonus 30 = 65 de Madera a valor 3. El trueque entrega 20 de Madera y recibe 10 de Hierro a valor 10. Quedan 45 de Madera. Valor total: 30 + 30 + 135 + 100 = 295.

### 6.2 Prueba de CRUD (`MainCRUD`)

Salida real con la base recién creada por el script (`Borrados: 0`, ids 1 y 2, al final 0 filas). La línea `Motor:` la arma el programa con `getDatabaseProductName()` y `getDatabaseProductVersion()`. En esta corrida el servidor se anunció como MariaDB 10.11 (el conector le antepone el prefijo de compatibilidad). Con MySQL 8 la misma línea dice `MySQL` y la versión que tengas instalada. El resto no depende del motor.

```text
=== PRUEBA DE CONEXION Y CRUD - ISLAND MANAGER ===

[OK] Conectado a: jdbc:mysql://localhost:3306/island_manager?useSSL=false&serverTimezone=America/Argentina/Buenos_Aires&allowPublicKeyRetrieval=true
     Motor: MySQL 5.5.5-10.11.14-MariaDB-0ubuntu0.24.04.1

--- Limpieza: borrar partidas de prueba anteriores (Camilo y Georgina) ---
Borrados: 0

--- CREATE: insertar jugadores ---

>> ¡Recoleccion exitosa en Bosque Nuboso!
>> Has obtenido: 65 unidades de Madera (Base: 35 + Bonus: 30).
Insertado -> Jugador #1 | Camilo (24 años) | Bosque Nuboso | 4 recursos, valor total: 295
Insertado -> Jugador #2 | Georgina (30 años) | Playa Arrecife | 2 recursos, valor total: 60

--- READ: listar todos ---
  Jugador #1 | Camilo (24 años) | Bosque Nuboso | 4 recursos, valor total: 295
  Jugador #2 | Georgina (30 años) | Playa Arrecife | 2 recursos, valor total: 60

--- READ: buscar por id 1 ---
  Jugador #1 | Camilo (24 años) | Bosque Nuboso | 4 recursos, valor total: 295

+------------------------------------------------------+
|               INVENTARIO DE RECURSOS                 |
+------------------------------------------------------+
|  • Agua         :   15 unidades  (Valor:   2 c/u) |
|  • Comida       :   10 unidades  (Valor:   3 c/u) |
|  • Madera       :   45 unidades  (Valor:   3 c/u) |
|  • Hierro       :   10 unidades  (Valor:  10 c/u) |
+------------------------------------------------------+

--- READ: buscar por nombre que contenga 'geo' ---
  Jugador #2 | Georgina (30 años) | Playa Arrecife | 2 recursos, valor total: 60

--- UPDATE: cambiar edad, ubicación e inventario de Georgina ---
>> Te has trasladado a: Bosque Nuboso

>> ¡Recoleccion exitosa en Bosque Nuboso!
>> Has obtenido: 50 unidades de Madera (Base: 35 + Bonus: 15).
Actualizado -> Jugador #2 | Georgina (31 años) | Bosque Nuboso | 3 recursos, valor total: 210

--- DELETE: eliminar a Camilo (id 1) ---
¿Sigue existiendo? false
--- DELETE: eliminar a Georgina (id 2) para no dejar datos de prueba ---
Registros restantes: 0

--- PRUEBAS DE EXCEPCIONES ---
[DAOException capturada] No existe un jugador con id 99999
[RecursoInsuficienteException capturada] Recurso insuficiente: se necesitan 5 de Hierro y solo hay 0
[DatoInvalidoException capturada] El nombre del jugador no puede estar vacío
[UnsupportedOperationException capturada] El inventario no se puede modificar por fuera de la clase Inventario.

=== FIN DE LA PRUEBA ===
```

Georgina actualizada: pasa a 31 años y al Bosque, recolecta con intensidad 2 (35 + 15 = 50 de Madera a valor 3). Valor: Agua 30 + Comida 30 + Madera 150 = 210. Tres recursos.

Si lo corrés de nuevo sin recrear la base, los id no vuelven a 1 (`AUTO_INCREMENT` sigue) y `Registros restantes` es 0 más cualquier jugador que no se llame exactamente Camilo o Georgina: el programa borra esas dos partidas de prueba al empezar y al terminar. `Borrados: 0` en la muestra es porque la tabla estaba vacía.

Si MySQL no está iniciado, imprime `[ERROR] No se pudo conectar a la base de datos: ...`, pide revisar el servidor y `db.properties`, y termina sin el CRUD.

---

## 7. Actividad 2 — Persistencia con JDBC, DAO, excepciones y colecciones

### 7.1 Consignas y dónde se cumplen

| Consigna | Dónde está |
|---|---|
| a. Manejo de excepciones (varias) | `excepciones/` (3 propias). Se lanzan en `Jugador.negociar()`, `Jugador.validarDatos()`, `Recurso`, `Ubicacion`, `ConexionDB.getConexion()` y `JugadorDAOImpl`. Se capturan en `Main` (trueque, `guardarPartida`; `leerEntero` captura `NumberFormatException`) y en `MainCRUD` (multi-catch y cuatro pruebas al final). |
| b. Al menos una colección | `List<Recurso>` (`ArrayList`) en `Inventario`, `LinkedHashMap<Integer, Ubicacion>` en `Main`, `List<Jugador>` en el DAO, `Optional` en `buscarPorId` y `buscarRecurso`. |
| c. Estructura DAO con Maven | `pom.xml` + paquete `dao/`: `GenericDAO`, `JugadorDAO`, `JugadorDAOImpl`. |
| d. Base MySQL con tablas del proyecto | `sql/island_manager.sql`: `ubicacion`, `jugador`, `recurso`. |
| e. Conexión desde Java probada desde un Main | `ConexionDB` + el primer bloque de `MainCRUD.main()`. |
| f. Al menos una interfaz | `GenericDAO.java` y `JugadorDAO.java`. |
| g. CRUD con JDBC probado desde un Main (mínimo 2 instrucciones) | `JugadorDAOImpl` + `MainCRUD`: insertar, listar, buscar por id, buscar por nombre, actualizar, eliminar. La opción 5 de `Main` usa `insertar` y `actualizar`. |

### 7.2 Base de datos MySQL

| Tabla | Campos | Relación |
|---|---|---|
| `ubicacion` | id, nombre, recurso_principal, cantidad_base | Catálogo de biomas (3 registros: Playa Arrecife, Bosque Nuboso, Montaña Rocosa) |
| `jugador` | id, nombre, edad, ubicacion_id, fecha_alta | FK a `ubicacion` |
| `recurso` | id, jugador_id, nombre, cantidad, valor | FK a `jugador` con `ON DELETE CASCADE`. `UNIQUE (jugador_id, nombre)` |

Los `CHECK` repiten reglas del modelo: edad entre 1 y 120, `cantidad >= 0`, `valor >= 1`, `cantidad_base > 0`.

### 7.3 Estructura DAO

`Main` solo conoce la interfaz: `JugadorDAO jugadorDAO = new JugadorDAOImpl();`. No arma SQL. Otra implementación podría cambiar el motor sin tocar el juego.

Hay un solo DAO de entidad (`JugadorDAO`). `GenericDAO<T>` igual se usa: `JugadorDAO` lo extiende con `T = Jugador` y suma `buscarPorNombre`. Las tres zonas no tienen DAO propio: son un catálogo fijo de tres filas, y el juego las construye en memoria para poder arrancar sin base. Cargarlas por JDBC al inicio haría que el menú no abra si MySQL está caído.

### 7.4 CRUD con JDBC (sentencias preparadas)

Todas las consultas usan `PreparedStatement` y `?`:

```java
PreparedStatement ps = con.prepareStatement(
        "UPDATE jugador SET nombre = ?, edad = ?, ubicacion_id = ? WHERE id = ?");
ps.setString(1, jugador.getNombre());
ps.setInt(2, jugador.getEdad());
```

Los valores viajan separados del texto de la sentencia: no se concatenan al SQL, así que no hay inyección. `executeUpdate()` para INSERT, UPDATE y DELETE. Si `actualizar` o `eliminar` no afectan filas, `DAOException("No existe un jugador con id ...")`. `executeQuery()` para los SELECT.

`insertar` usa `Statement.RETURN_GENERATED_KEYS`. Si la base no devuelve un id válido, lanza error y deshace la transacción. El inventario se manda con `addBatch()` / `executeBatch()`. Esos `Recurso` en memoria siguen con `id == 0` hasta que se vuelven a leer: `actualizar` borra el inventario y lo vuelve a insertar, y el juego no necesita el id del recurso.

`insertar` y `actualizar`: `setAutoCommit(false)`, trabajo, `commit()`. Ante `SQLException`, `DAOException` (en el update, si el id no existe) o `RuntimeException`, `rollback()` y, en el alta, el jugador recupera el id que tenía antes. `close()` va en el `finally`, sin `setAutoCommit(true)`.

### 7.5 Manejo de excepciones

| Excepción | Tipo | Dónde se usa |
|---|---|---|
| `DAOException` | checked | Envuelve `SQLException`. También texto de búsqueda vacío. Obliga a quien guarda o lee a contemplar el error. |
| `RecursoInsuficienteException` | checked | `negociar()` si no alcanza el recurso. `Main` informa cuánto falta. |
| `DatoInvalidoException` | unchecked | Validación de jugador, recurso, ubicación y cantidades del trueque. |
| `NumberFormatException` | unchecked | `leerEntero()` cuando el usuario escribe texto. |
| `NoSuchElementException` | unchecked | Entrada cerrada. Sube hasta `main`, que cierra el `Scanner`. |
| `UnsupportedOperationException` | unchecked | `clear()` sobre la lista que devuelve `getListaRecursos()`. |
| `SQLException` / `IOException` | checked | Las envuelven `DAOException` e `IllegalStateException`. No salen de la capa de conexión. |
| `IllegalStateException` | unchecked | Faltan datos de conexión (ni archivo completo ni variables de entorno). |

También hay try-with-resources (`Connection`, `PreparedStatement`, `ResultSet`, `InputStream`), multi-catch (`catch (DAOException | SQLException e)` en `MainCRUD`) y `finally` para cerrar la conexión de la transacción.

Checked: situaciones que pueden pasar con el código bien escrito (la base no responde, no alcanzan los recursos). El compilador obliga a manejarlas. Unchecked: datos que no deberían haber llegado (edad 200, cantidad negativa).

### 7.6 Colecciones y tipos primitivos

| Colección | Dónde | Por qué |
|---|---|---|
| `ArrayList<Recurso>` guardado como `List<Recurso>` | `Inventario` | Crece cuando aparece un recurso nuevo. La interfaz es `List`; `ArrayList` es la implementación. |
| `List<Jugador>` | `listarTodos()`, `buscarPorNombre()` | No se sabe de antemano cuántas filas vuelven. |
| `Map<Integer, Ubicacion>` (`LinkedHashMap`) | `Main` | La clave es la opción del menú. Mantiene el orden de inserción. |
| `Collections.unmodifiableList` | `Inventario.getListaRecursos()` | Vista de solo lectura. |
| `Optional<Jugador>` y `Optional<Recurso>` | `buscarPorId()`, `buscarRecurso()` | 0 o 1 resultado, sin `null`. `Optional` no es una `Collection`, pero es un contenedor. |

Las colecciones de `java.util` guardan objetos, no primitivos. El mapa usa `Integer`, no `int`. Java hace autoboxing en `ubicaciones.put(1, ...)` y unboxing en `ubicaciones.get(opcion)`.

En el modelo, `edad`, `cantidad`, `valor` e `id` son `int`: siempre tienen valor y las cuentas no pasan por un wrapper. `Jugador.id == 0` significa "partida todavía no guardada", porque un `int` no puede ser `null`.

| | Arreglo `int[]` | `ArrayList<Integer>` |
|---|---|---|
| Tamaño | Fijo al crearlo | Dinámico |
| Contenido | Primitivos | Objetos (wrappers) |
| Nulos | No admite `null`; el default es 0 | Admite `null` (un unboxing puede lanzar `NullPointerException`) |
| Igualdad | `==` compara el valor | `equals` (y en un `HashSet` / `HashMap`, también `hashCode`) |
| Métodos | `length` | `add`, `remove`, `contains`, `size`, etc. |

Por eso `Recurso`, `Ubicacion` y `Jugador` redefinen `equals` y `hashCode`. Dos `int` se comparan con `==`. Dos objetos, si no se redefine `equals`, se comparan por identidad (son el mismo objeto en memoria), no por "el mismo material" o "el mismo id".

---

## 8. Uso de Inteligencia Artificial

Completar esta sección con lo que hicieron Camilo y Georgina. No dejar los corchetes en la entrega.

- Para qué la usamos: [Completar]
- Qué herramientas usamos: [Completar]
- Qué le pedimos, y qué escribimos o corregimos nosotros: [Completar]
- Qué aprendimos: [Completar]

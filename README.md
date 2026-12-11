# PD7 – Actividad opcional (Opción 1): FILEY Stands con ORM (Hibernate) + Spring Boot

Este proyecto es el **mismo sistema de stands de la FILEY** del PD7 (MVC + JDBC + CRUD + Pagos),
pero con la capa de base de datos reescrita usando un **ORM (Hibernate, vía JPA)** y organizado con
**Spring Boot**. Las reglas de negocio, las excepciones y la demo en consola son las mismas; lo que cambia
es *cómo* se guardan y se leen los objetos.

> Idea central: en JDBC nosotros **armábamos y desarmábamos** cada objeto a mano
> (`rs.getString(...)` → `new Stand(...)` y `s.getPrecio()` → `ps.setDouble(...)`).
> Con un ORM **registramos las clases como entidades** y Hibernate hace esa traducción
> objeto ⇄ renglón por nosotros. Además consultamos con **HQL** (sobre clases y atributos)
> en lugar de SQL (sobre tablas y columnas).

---

## 1. Cómo ejecutarlo

Requisitos: **JDK 17+** y **Maven** (lo mismo que el proyecto original; en VS Code basta con el
*Extension Pack for Java*).

```bash
mvn spring-boot:run
```

1. Spring Boot arranca, Hibernate **crea las tablas a partir de las clases `@Entity`** y se carga `data.sql`.
2. Se ejecuta la **misma demo de consola** del proyecto JDBC (listas, CRUD, errores, pagos, resúmenes, notificaciones).
3. Al terminar, el programa **sigue corriendo como servidor web** en el puerto 8080:

| URL | Qué muestra |
|---|---|
| http://localhost:8080/api/stands | Todos los stands (JSON) |
| http://localhost:8080/api/stands?estado=DISPONIBLE | Stands filtrados con una consulta HQL |
| http://localhost:8080/api/editoriales | Editoriales |
| http://localhost:8080/api/reservaciones | Reservaciones (con su stand y editorial anidados) |
| http://localhost:8080/api/pagos | Pagos |
| http://localhost:8080/api/pagos/mes/2026/12 | Pagos de un mes |
| http://localhost:8080/api/editoriales/pagadas | Listado 1 del PD7 |
| http://localhost:8080/api/editoriales/saldos-pendientes | Listado 2 del PD7 |
| http://localhost:8080/h2-console | Consola de la BD (JDBC URL: `jdbc:h2:mem:filey`, usuario `sa`, sin contraseña) |

Registrar un pago por HTTP (pasa por las mismas validaciones que la consola):

```bash
curl -X POST http://localhost:8080/api/pagos -H "Content-Type: application/json" \
     -d '{"idPago":10,"idReservacion":3,"fechaPago":"2026-12-10","monto":500}'
```

**Despliegue como un solo archivo:**

```bash
mvn package
java -jar target/filey-stands-orm-1.0.jar
```

El `.jar` incluye todo (la aplicación, Hibernate, H2 y el servidor Tomcat), así que se puede correr en
cualquier máquina que tenga Java.

Para **ver el SQL que Hibernate genera** a partir del HQL, cambia en `application.properties`:
`spring.jpa.show-sql=true` (es buen material para el video).

---

## 2. Estructura: qué pasó con cada capa

```
src/main/java/mx/filey/
├── FileyApplication.java        ← antes Main.java (arranque) + creación de Configuracion
├── modelo/                      ← MISMAS clases, ahora anotadas con @Entity
│   ├── Stand, Editorial, Reservacion, Pago      (entidades)
│   ├── EstadoStand, Configuracion, ResumenPagoEditorial   (sin cambios)
│   └── ResumenReservacion       (nuevo: resultado de una consulta HQL)
├── repositorio/                 ← antes bd/*DAO.java  → ahora solo INTERFACES
├── servicio/                    ← antes controlador/*Controller.java (lógica de negocio)
├── vista/
│   ├── ConsolaVista.java        ← casi igual
│   └── DemoConsola.java         ← antes el cuerpo de Main.java
├── web/                         ← NUEVO: segunda vista (API REST en JSON)
└── excepciones/                 ← SIN cambios
src/main/resources/
├── application.properties       ← reemplaza db.properties
└── data.sql                     ← mismos datos; schema.sql ya NO existe
```

**¿Por qué "controlador" ahora se llama "servicio"?** En Spring, *controller* es la clase que recibe
peticiones HTTP (`web/FileyRestController`). La lógica de negocio va en clases `@Service`. El patrón MVC
se mantiene: Modelo = entidades, Vista = consola/JSON, Controlador = servicios + controlador REST.

### Lo que desapareció

| Archivo JDBC | Por qué ya no hace falta |
|---|---|
| `bd/ConexionBD.java` | Spring Boot crea y administra las conexiones (pool) con `application.properties` |
| `bd/InicializadorBD.java` | Hibernate crea las tablas (`ddl-auto=create-drop`) y Spring ejecuta `data.sql` |
| `schema.sql` | Las tablas salen de las anotaciones de las entidades |
| `bd/StandDAO.java` … `PagoDAO.java` (~460 líneas) | 4 interfaces de Spring Data JPA (~110 líneas en total, la mayoría comentarios) |

---

## 3. Antes y después (lo que hay que explicar en el video)

### 3.1 Registrar la entidad (mapeo objeto ⇄ tabla)

```java
// ANTES: clase simple + schema.sql + construir(ResultSet) en el DAO
return new Stand(rs.getString("id_stand"), rs.getString("dimensiones"),
        rs.getDouble("metros_cuadrados"), rs.getDouble("precio"),
        EstadoStand.valueOf(rs.getString("estado")));

// AHORA: la clase "se registra" con anotaciones y Hibernate hace la conversión
@Entity @Table(name = "stand")
public class Stand {
    @Id @Column(name = "id_stand") private String idStand;
    @Column(name = "metros_cuadrados") private double metrosCuadrados;
    @Enumerated(EnumType.STRING) private EstadoStand estado;   // texto <-> enum automático
    ...
}
```

### 3.2 Relaciones entre objetos en lugar de ids sueltos

```java
// ANTES (Reservacion)                  // AHORA
private String idStand;                 @ManyToOne @JoinColumn(name = "id_stand")
private String idEditorial;             private Stand stand;
                                        @ManyToOne @JoinColumn(name = "id_editorial")
                                        private Editorial editorial;
```

Antes, para imprimir el nombre de la editorial de una reservación había que hacer **otra consulta**
(`editorialController.buscarPorId(r.getIdEditorial())`). Ahora basta con navegar:
`r.getEditorial().getNombre()`; Hibernate hace el JOIN. Se ve en `NotificacionService`.

### 3.3 El DAO se vuelve una interfaz

```java
// ANTES: StandDAO con ~90 líneas (listarTodos, obtenerPorId, insertar, actualizar, eliminar, construir)
// AHORA:
public interface StandRepository extends JpaRepository<Stand, String> {
    List<Stand> findAllByOrderByIdStandAsc();                      // el NOMBRE se vuelve consulta
    @Query("SELECT s FROM Stand s WHERE s.estado = :estado ORDER BY s.idStand")
    List<Stand> buscarPorEstado(@Param("estado") EstadoStand estado);   // HQL
}
```

`findAll`, `findById`, `existsById`, `save`, `delete`, `deleteById` y `count` se heredan; **Spring genera
la implementación al arrancar**.

### 3.4 SQL vs HQL

| SQL (JDBC) | HQL (Hibernate) |
|---|---|
| `SELECT ... FROM pago WHERE id_reservacion = ?` | `SELECT p FROM Pago p WHERE p.reservacion.idReservacion = :id` |
| `ps.setDate(1, Date.valueOf(inicio))` | parámetro `LocalDate` directo |
| `WHERE estado = 'RESERVADO'` (texto) | `WHERE s.estado = :estado` (enum) |
| `LEFT JOIN (SELECT ... GROUP BY) p ON r.id_reservacion = p.id_reservacion` | `LEFT JOIN Pago p ON p.reservacion = r` (se comparan **objetos**) |
| `while (rs.next()) lista.add(new ...)` | `SELECT new mx.filey.modelo.ResumenReservacion(...)` |

**Resumen de pagos (listados del PD7):** el SQL original tenía dos niveles de agregación (primero por
reservación y luego por editorial). En la versión ORM, el HQL de `ReservacionRepository.resumenPorReservacion()`
calcula **costo y pagado por reservación** y `PagoService.resumenPorEditorial()` **agrupa por editorial con
Streams**. El resultado es el mismo: `saldo = costo − pagado`, sin saldos negativos.

### 3.5 Guardar sin escribir UPDATE (dirty checking)

```java
// StandService.cambiarEstado
Stand stand = exigirExistente(idStand);   // Hibernate lo leyó dentro de la transacción
stand.setEstado(nuevoEstado);             // ← no hay save() ni UPDATE
```

Como el objeto está **administrado** por Hibernate dentro de una transacción (`@Transactional`), al
terminar el método Hibernate detecta qué atributos cambiaron y genera el `UPDATE` solo. Lo mismo pasa
cuando un pago hace que el stand cambie entre `RESERVADO` y `OCUPADO`.

### 3.6 Transacciones

Cada servicio está anotado con `@Transactional(rollbackFor = FileyException.class)`. Por ejemplo, crear una
reservación **y** cambiar el stand a `RESERVADO` ocurren en una sola transacción: si algo falla a la mitad,
no se guarda nada. En la versión JDBC eran dos operaciones independientes.

### 3.7 Inyección de dependencias

```java
// ANTES (Main)                                   // AHORA
PagoController pc = new PagoController(config);   public PagoService(PagoRepository pagoRepository,
// y dentro: new PagoDAO(), new StandDAO()...                        ReservacionRepository reservacionRepository,
                                                                     Configuracion config) { ... }
```

Ninguna clase crea sus dependencias con `new`: Spring las crea una sola vez y las pasa por el constructor.

---

## 4. Qué se mantuvo igual

- Reglas de negocio: validaciones, conflictos, pagos que no exceden el saldo ni la fecha límite, porcentaje
  mínimo para pasar a `OCUPADO`, notificaciones.
- Paquete `excepciones` completo. En la API web, `ManejadorErrores` las convierte en respuestas HTTP
  (404 si no existe el registro, 400 en los demás casos).
- Datos de ejemplo y la secuencia de la demo, así que la salida de consola se puede comparar con la del
  proyecto JDBC.

### Ventajas y desventajas observadas

| Ventajas del ORM | Costos / cuidados |
|---|---|
| Mucho menos código repetitivo (sin `ResultSet`, sin `PreparedStatement`) | Hay "magia": hay que entender qué SQL se genera (`show-sql=true`) |
| Consultas con tipos de Java (enums, `LocalDate`, objetos) | Consultas muy complejas a veces quedan mejor en SQL nativo o en dos pasos |
| Relaciones navegables (`r.getEditorial()`) | Hay que cuidar cuándo se cargan las relaciones (EAGER/LAZY) |
| Transacciones y conexiones administradas | Las entidades necesitan un constructor vacío y quedan acopladas a anotaciones JPA |
| Cambiar de BD (H2 → MySQL) es cambiar `application.properties` y el conector | Curva de aprendizaje de Spring (anotaciones, inyección de dependencias) |

---

## 5. Guion sugerido para el video (3–5 min, conceptual)

1. **Problema (30 s):** mostrar `StandDAO.construir(ResultSet)` y un `insertar()` del proyecto JDBC: armado y
   desarmado manual.
2. **Qué es un ORM (40 s):** Hibernate traduce objetos ⇄ renglones. Mostrar `Stand` y `Reservacion` con
   `@Entity`, `@Id`, `@Column`, `@Enumerated` y `@ManyToOne`.
3. **Repositorios y HQL (60 s):** `StandRepository` como interfaz; un *query method* y un `@Query` en HQL.
   Comparar con el SQL del DAO. Mostrar el HQL del resumen con `SELECT new`.
4. **Spring Boot (60 s):** capas (`modelo` / `repositorio` / `servicio` / `vista` / `web`), inyección por
   constructor, `@Transactional`, dirty checking (`cambiarEstado` sin `save`), `application.properties` en
   lugar de `ConexionBD`.
5. **Demo (40 s):** `mvn spring-boot:run`; salida de consola igual que la del proyecto JDBC; abrir
   `/api/editoriales/saldos-pendientes` en el navegador; opcional `show-sql=true` para ver el SQL generado.
6. **Cierre (20 s):** ventajas y desventajas (tabla de la sección 4) y la **declaración de uso de IA**.

---

## 6. Divulgación transparente del uso de IA (full disclosure)

> **Completa esta sección con honestidad antes de entregar.** Describe solo lo que realmente pasó.

- **Herramienta usada:** Claude (Anthropic), modelo Claude Opus 5.5.
- **Para qué se usó:**
  - Explicar las tres opciones de la actividad y recomendar una.
  - Generar el código de este proyecto a partir del proyecto PD7 (JDBC) del equipo: entidades,
    repositorios, servicios, demo de consola, API REST y este README.
- **Qué hice yo:** _(ej. ejecutar el proyecto y comparar la salida con la versión JDBC, revisar y entender
  cada anotación, corregir X, probar los endpoints, grabar el video…)_
- **Qué verifiqué:** _(ej. que `mvn spring-boot:run` funciona, que las listas finales quedan igual que al
  inicio, que el POST de pagos rechaza montos mayores al saldo…)_
- **Cambios propios sobre lo generado:** _(si hubo)_

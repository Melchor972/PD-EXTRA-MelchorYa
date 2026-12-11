# PD7 – Actividad opcional: Sistema de stands FILEY con ORM (Hibernate) + Spring Boot

## Descripción de la tarea

Actividad opcional del PD7. Consiste en ponerse a prueba sobre la estructura ya conocida del sistema de
stands de la FILEY (no sobre el proyecto principal). Se parte de que ya conocemos el manejo básico con JDBC
y el armado y desarmado manual de objetos. Había tres opciones:

1. **Java:** explorar un ORM como Hibernate (registrar entidades y hacer consultas orientadas a objetos tipo
   HQL en lugar de construir y deconstruir objetos a mano) y ver cómo encaja con Spring Boot (capas, paquetes
   y despliegue).
2. **Python:** hacer un ejercicio equivalente portado a Python para contrastar el cambio y la estructura.
3. **Framework alternativo:** investigar otro framework como referencia para vinculación o proyectos futuros.

La entrega es un video breve y conceptual que explica qué hace y cómo funciona el código, con divulgación
transparente (full disclosure) del uso de IA.

## Opción elegida: Opción 1 (Java + Hibernate + Spring Boot)

Tomé el mismo sistema de stands del PD7 (MVC + JDBC + CRUD + pagos) y reemplacé la capa de base de datos:

- Las clases del modelo (`Stand`, `Editorial`, `Reservacion`, `Pago`) se registraron como **entidades JPA**
  con anotaciones (`@Entity`, `@Id`, `@Column`, `@ManyToOne`). Hibernate crea las tablas a partir de ellas,
  así que ya no existe `schema.sql`.
- La reservación y el pago guardan **referencias a objetos** (`Stand`, `Editorial`, `Reservacion`) en lugar
  de ids sueltos; Hibernate hace los JOIN.
- Los DAO de JDBC se volvieron **repositorios** (interfaces de Spring Data JPA). El CRUD se hereda y las
  consultas especiales están en **HQL**.
- Los controladores de lógica pasaron a ser **servicios** (`@Service`) con `@Transactional`, con las mismas
  reglas de negocio y las mismas excepciones.
- **Spring Boot** organiza las capas, inyecta las dependencias, configura la conexión con
  `application.properties` y agrega una vista web (API REST) además de la consola.

Para ejecutarlo: abrir el proyecto en VS Code y dar **Run** a `FileyApplication.java` (o `mvn spring-boot:run`).

## Video

https://alumnosuady-my.sharepoint.com/:v:/r/personal/a25216423_alumnos_uady_mx/_layouts/15/stream.aspx?id=%2Fpersonal%2Fa25216423%5Falumnos%5Fuady%5Fmx%2FDocuments%2FVideo%20explicacion%20PD%20EXTRA%2Emp4&share=cQrxWSSNLSfITp2W5v%2D0YmakEgUDVi5hfyp9NK1G%5FodSoaA9rA

## Requisitos

### Requisitos funcionales (RF)

- **RF-01. Persistencia con ORM:** el sistema debe guardar y leer stands, editoriales, reservaciones y pagos
  mediante Hibernate (JPA), sin construir objetos manualmente desde un `ResultSet`.
- **RF-02. Generación del esquema:** Hibernate debe crear las tablas a partir de las clases `@Entity` al
  arrancar, y `data.sql` debe cargar los datos de ejemplo.
- **RF-03. Gestión de stands:** listar, registrar, actualizar, cambiar de estado y eliminar stands; consultar
  stands por estado con HQL.
- **RF-04. Gestión de editoriales:** listar, registrar, actualizar y eliminar editoriales.
- **RF-05. Gestión de reservaciones:** crear reservaciones solo sobre stands DISPONIBLES (el stand pasa a
  RESERVADO), con costo total igual al precio del stand y fecha límite de pago; impedir borrar reservaciones
  con pagos.
- **RF-06. Pagos parciales (abonos):** registrar, actualizar y eliminar pagos, validando que no excedan el
  saldo pendiente ni la fecha límite. El stand cambia automáticamente entre RESERVADO y OCUPADO según el
  porcentaje mínimo pagado.
- **RF-07. Consultas de pagos:** listar los pagos de una reservación de una editorial y los pagos de un mes.
- **RF-08. Listados del PD7:** listar las editoriales que ya pagaron todo y las que tienen saldo pendiente,
  calculados con una consulta HQL.
- **RF-09. Notificaciones:** avisos de reservas por vencer, pronto pago y fechas límite con saldo pendiente.
- **RF-10. Demostración en consola:** al arrancar se ejecuta la misma demo del PD7 (listas, CRUD, errores,
  pagos, listados y notificaciones).
- **RF-11. API REST:** exponer las consultas y el registro de pagos por HTTP en formato JSON, traduciendo las
  excepciones del sistema a respuestas 404 o 400.

### Requisitos no funcionales (RNF)

- **RNF-01. Arquitectura en capas:** paquetes `modelo`, `repositorio`, `servicio`, `vista`, `web` y
  `excepciones`.
- **RNF-02. Inyección de dependencias:** ninguna clase crea sus dependencias con `new`; Spring las inyecta por
  constructor.
- **RNF-03. Transacciones:** cada operación de los servicios se ejecuta en una transacción; si se lanza una
  `FileyException` se hace rollback.
- **RNF-04. Configuración externalizada:** la conexión y las opciones de Hibernate se definen en
  `application.properties`.
- **RNF-05. Base de datos:** H2 en memoria, la misma del PD7, consultable desde `/h2-console`.
- **RNF-06. Compatibilidad:** Java 17 o superior, Maven y Spring Boot 3.5; ejecutable desde VS Code.
- **RNF-07. Despliegue:** `mvn package` genera un `.jar` ejecutable con todo incluido.

## Diagrama de clases
<img width="3337" height="1668" alt="diagrama_clases" src="https://github.com/user-attachments/assets/8c171722-7473-4538-8c1f-76a188769b22" />



## Diagrama entidad-relación

<img width="1959" height="536" alt="diagrama_er" src="https://github.com/user-attachments/assets/ec582f6e-e885-4d27-a645-ed6443691e74" />


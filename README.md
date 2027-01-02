# SpeedFast

Aplicación de escritorio para gestionar pedidos, repartidores y entregas de una
empresa de logística ficticia. Proyecto iniciado durante la carrera de Analista
Programador de Duoc UC y evolucionado como portafolio de desarrollo de software.

**Stack:** Java 21 · Swing · MySQL 8.0+ · JDBC · Maven · JUnit 5

## Funcionalidades

- Registro, consulta, actualización y eliminación de pedidos, repartidores y
  entregas mediante formularios Swing.
- Persistencia relacional con consultas parametrizadas
  (`PreparedStatement`) y clases DAO.
- Modelado de pedidos de comida, encomienda y express mediante herencia e
  interfaces. Cada tipo implementa su propio cálculo estimado de entrega.
- Simulación concurrente de reparto con `Runnable`, `ExecutorService`
  y una cola de pedidos sincronizada en memoria, cargada desde MySQL al iniciar cada lote.
- Registro de distancia (km, hasta dos decimales) y cálculo estimado según el tipo de pedido.
- Registro transaccional de entregas: el pedido solo se marca como entregado si
  también se registra la entrega. Una restricción única impide duplicados.
- Configuración externa de la conexión a MySQL, sin credenciales incrustadas.

## Arquitectura

```text
src/
├── main/java/
│   ├── main/         # Punto de entrada
│   ├── controller/   # Coordinación del flujo de pedidos
│   ├── dao/          # Acceso a datos JDBC y conexión
│   ├── model/        # Entidades, estados, cola y repartidores
│   ├── interfaces/   # Contratos de comportamiento
│   └── view/         # Interfaz gráfica Swing
└── test/java/        # Pruebas unitarias independientes de MySQL

database/
├── schema.sql       # Esquema de desarrollo
└── demo.sql         # Datos ficticios opcionales
pom.xml              # Dependencias y compilación reproducible
```

Relaciones de datos:

- Un repartidor puede estar asociado a varias entregas.
- Cada entrega referencia un pedido y un repartidor mediante claves foráneas;
  un pedido puede tener como máximo una entrega.
- El estado persistido se gestiona junto con la entrega. Los pedidos nuevos
  comienzan pendientes; solo se editan o eliminan mientras estén pendientes.
  Registrar una entrega manual o simulada los marca como entregados. Corregir
  una entrega permite editar repartidor, fecha y hora; eliminarla devuelve su
  pedido a pendiente. Para reasignar el pedido asociado, primero se elimina la
  entrega anterior.
- `EN_REPARTO` se usa en memoria durante la simulación, no como bloqueo duradero
  en MySQL. Los registros con ese estado provenientes de versiones anteriores
  pueden completarse manualmente.

## Ejecutar localmente

### Requisitos

- JDK 21 (o una versión posterior compatible).
- Maven 3.9+.
- MySQL Server 8.0 o posterior. Swing requiere un entorno gráfico para ejecutar
  la aplicación.

### 1. Preparar la base de datos

Clona el repositorio y abre una terminal desde su raíz:

```sh
git clone https://github.com/BenjaminL1-prog/SpeedFast_TrabajoSemana8.git
cd SpeedFast_TrabajoSemana8
```

En una instalación de desarrollo, ejecuta `database/schema.sql` con una cuenta
administrativa de MySQL. Puedes abrir el archivo en MySQL Workbench o utilizar
el cliente de línea de comandos desde la raíz del proyecto:

```sh
mysql -u root -p
```

Dentro de la consola de MySQL:

```sql
SOURCE database/schema.sql;
-- Opcional: datos de prueba, únicamente en una base de desarrollo.
SOURCE database/demo.sql;
```

El esquema es no destructivo: no contiene `DROP` ni elimina datos. Si ya
existe una base con ese nombre, revisa su estructura y respáldala antes de
usar los scripts; no son migraciones de una instalación anterior.

**Actualización desde una versión anterior:** la versión actual requiere
`pedido.distancia_km` y una restricción única en `entrega.id_pedido`.
No se aplica una migración automática. Para probar, usa una instancia MySQL
nueva y aislada. Si necesitas conservar datos anteriores, respáldalos y
revisa las entregas duplicadas y los estados inconsistentes antes de diseñar
y ejecutar una migración; no borres la base antigua.

### 2. Crear un usuario de aplicación

Utilizando tu cuenta administrativa de MySQL, crea una cuenta dedicada
(para MySQL 8.0.18+):

```sql
CREATE USER 'speedfast_app'@'localhost' IDENTIFIED BY RANDOM PASSWORD;
GRANT SELECT, INSERT, UPDATE, DELETE
ON speedfast_db.* TO 'speedfast_app'@'localhost';
```

Guarda la contraseña generada de manera privada. No subas la salida ni la clave
al repositorio. Si ya tienes una cuenta dedicada, reutilízala en lugar de crear
una duplicada. La aplicación no necesita permisos de administración.

### 3. Configurar la conexión

| Variable | Descripción |
| --- | --- |
| `SPEEDFAST_DB_URL` | URL JDBC; por defecto `jdbc:mysql://localhost:3306/speedfast_db` |
| `SPEEDFAST_DB_USER` | Usuario dedicado a la aplicación (obligatorio) |
| `SPEEDFAST_DB_PASSWORD` | Contraseña de ese usuario (obligatoria) |

En PowerShell (Windows), introduce la contraseña de manera interactiva:

```powershell
$env:SPEEDFAST_DB_USER = "speedfast_app"
$env:SPEEDFAST_DB_PASSWORD = [System.Net.NetworkCredential]::new("", (Read-Host "Contraseña MySQL" -AsSecureString)).Password
$env:SPEEDFAST_DB_URL = "jdbc:mysql://localhost:3306/speedfast_db"
```

En Bash:

```bash
export SPEEDFAST_DB_USER=speedfast_app
read -rs -p "Contraseña MySQL: " SPEEDFAST_DB_PASSWORD; echo
export SPEEDFAST_DB_PASSWORD
export SPEEDFAST_DB_URL=jdbc:mysql://localhost:3306/speedfast_db
```

Si utilizas IntelliJ IDEA, importa el `pom.xml` y configura las variables de
entorno en la configuración de ejecución de `main.Main`, sin compartir esa
configuración. El archivo `.env.example` es solo una referencia; Java no lo
carga automáticamente.

### 4. Compilar, probar y abrir la aplicación

```sh
mvn clean verify
mvn exec:java
```

La aplicación verifica la conexión antes de mostrar el menú principal. Para una
demostración, carga los datos ficticios y utiliza las ventanas de gestión para
registrar, consultar y simular repartos.

## Pruebas

```sh
mvn test
```

Las pruebas de JUnit no requieren una base de datos ni una interfaz gráfica:
cubren el cálculo polimórfico de tiempos, estados iniciales, retiro concurrente
de pedidos y validación de configuración de conexión.

La clase de integración `PersistenciaIT` verifica el ciclo CRUD de las
tres entidades, la persistencia de distancia, el rollback ante una clave
foránea inválida, la detección de pedidos modificados durante una simulación,
la confirmación concurrente sin duplicados y el flujo de un repartidor.
GitHub Actions la ejecuta con una base aislada y credenciales aleatorias de un solo uso.
Para ejecutarla localmente, configura una instancia de **pruebas aislada** y
sus variables de entorno, y ejecuta:

```powershell
$env:SPEEDFAST_INTEGRATION_TEST = "true"
mvn -Pintegration verify
```

CI también comprueba la apertura de ventanas con datos ficticios y Xvfb (pantalla virtual).
No la ejecutes contra datos reales. La prueba crea registros identificados y
elimina exclusivamente los registros que crea.

## Límites y próximos pasos

- La simulación usa un retardo fijo de dos segundos por pedido. El cálculo de
  minutos estimados es informativo.
- Cada lote trabaja con una instantánea de pedidos pendientes; los pedidos
  nuevos o modificados se retoman al comenzar otro lote. Un fallo de
  confirmación no se reintenta indefinidamente. Los datos se consultan
  nuevamente en MySQL en el siguiente lote.
- El estado `EN_REPARTO` no se persiste durante el retardo; la transacción y la
  clave única protegen la confirmación final incluso si se ejecutan varias
  instancias, pero no constituyen una asignación distribuida de repartidores.
- Las ventanas de gestión todavía realizan consultas JDBC sincrónicas. La CI comprueba
  que se abran las ventanas en una pantalla virtual y genera capturas; no sustituye
  una prueba completa de interacción en un equipo real.
- Los métodos originales de historial de las interfaces del modelo son
  demostrativos, no un registro persistente. No hay autenticación ni
  geolocalización, y las distancias se ingresan manualmente.

## Autor

Benjamín Lizama — estudiante de Analista Programador, Duoc UC (Chile).
[GitHub](https://github.com/BenjaminL1-prog)

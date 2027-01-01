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
  y una cola de pedidos sincronizada en memoria.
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
- Cada entrega referencia un pedido y un repartidor mediante claves foráneas.
- Los pedidos mantienen un tipo y un estado: pendiente, en reparto o entregado.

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

La prueba de integración `PersistenciaIT` verifica el ciclo CRUD de las
tres entidades mediante JDBC y el esquema MySQL publicado. GitHub Actions la
ejecuta con una base aislada y credenciales aleatorias de un solo uso.
Para ejecutarla localmente, configura una instancia de **pruebas aislada** y
sus variables de entorno, y ejecuta:

```powershell
$env:SPEEDFAST_INTEGRATION_TEST = "true"
mvn -Pintegration verify
```

No la ejecutes contra datos reales. La prueba crea registros identificados y
elimina exclusivamente los registros que crea.

## Límites y próximos pasos

- La simulación de entregas usa un retardo de demostración; todavía no emplea
  el cálculo de tiempos en tiempo real.
- La distancia solo pertenece al modelo en esta versión: falta persistirla y
  capturarla en los formularios.
- La sincronización de la cola se limita a una instancia de la aplicación.
  Pendiente un flujo transaccional para una entrega y su cambio de estado,
  y la sincronización de cambios desde los formularios.
- Pendiente validar el flujo de interfaz gráfica y ampliar las pruebas de
  reglas de negocio y transacciones.

## Autor

Benjamín Lizama — estudiante de Analista Programador, Duoc UC (Chile).
[GitHub](https://github.com/BenjaminL1-prog)

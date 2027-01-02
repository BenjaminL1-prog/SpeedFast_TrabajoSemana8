-- Datos ficticios, opcionales, para una base de desarrollo.
-- Ejecutar después de schema.sql. Repetir no duplica los registros de ejemplo.
SET NAMES utf8mb4;
USE speedfast_db;

INSERT INTO repartidor (nombre)
SELECT 'Repartidor Demo A' WHERE NOT EXISTS (
    SELECT 1 FROM repartidor WHERE nombre = 'Repartidor Demo A'
);
INSERT INTO repartidor (nombre)
SELECT 'Repartidor Demo B' WHERE NOT EXISTS (
    SELECT 1 FROM repartidor WHERE nombre = 'Repartidor Demo B'
);

INSERT INTO pedido (direccion, tipo, distancia_km, estado)
SELECT 'Dirección ficticia A', 'COMIDA', 3.50, 'PENDIENTE' WHERE NOT EXISTS (
    SELECT 1 FROM pedido WHERE direccion = 'Dirección ficticia A' AND tipo = 'COMIDA'
);
INSERT INTO pedido (direccion, tipo, distancia_km, estado)
SELECT 'Dirección ficticia B', 'ENCOMIENDA', 12.00, 'PENDIENTE' WHERE NOT EXISTS (
    SELECT 1 FROM pedido WHERE direccion = 'Dirección ficticia B' AND tipo = 'ENCOMIENDA'
);
INSERT INTO pedido (direccion, tipo, distancia_km, estado)
SELECT 'Dirección ficticia C', 'EXPRESS', 6.20, 'PENDIENTE' WHERE NOT EXISTS (
    SELECT 1 FROM pedido WHERE direccion = 'Dirección ficticia C' AND tipo = 'EXPRESS'
);

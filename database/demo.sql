-- Datos ficticios, opcionales, para una base de desarrollo.
-- Ejecutar después de schema.sql. Repetir no duplica los registros de ejemplo.
USE speedfast_db;

INSERT INTO repartidor (nombre)
SELECT 'Repartidor Demo A' WHERE NOT EXISTS (
    SELECT 1 FROM repartidor WHERE nombre = 'Repartidor Demo A'
);
INSERT INTO repartidor (nombre)
SELECT 'Repartidor Demo B' WHERE NOT EXISTS (
    SELECT 1 FROM repartidor WHERE nombre = 'Repartidor Demo B'
);

INSERT INTO pedido (direccion, tipo, estado)
SELECT 'Dirección ficticia A', 'COMIDA', 'PENDIENTE' WHERE NOT EXISTS (
    SELECT 1 FROM pedido WHERE direccion = 'Dirección ficticia A' AND tipo = 'COMIDA'
);
INSERT INTO pedido (direccion, tipo, estado)
SELECT 'Dirección ficticia B', 'ENCOMIENDA', 'PENDIENTE' WHERE NOT EXISTS (
    SELECT 1 FROM pedido WHERE direccion = 'Dirección ficticia B' AND tipo = 'ENCOMIENDA'
);
INSERT INTO pedido (direccion, tipo, estado)
SELECT 'Dirección ficticia C', 'EXPRESS', 'PENDIENTE' WHERE NOT EXISTS (
    SELECT 1 FROM pedido WHERE direccion = 'Dirección ficticia C' AND tipo = 'EXPRESS'
);

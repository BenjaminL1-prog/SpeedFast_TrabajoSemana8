-- SpeedFast | instalación de desarrollo en MySQL 8.0+.
-- No elimina tablas ni datos. En una instalación existente, revisar previamente
-- la estructura: CREATE TABLE IF NOT EXISTS no realiza migraciones.
CREATE DATABASE IF NOT EXISTS speedfast_db
    CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE speedfast_db;

CREATE TABLE IF NOT EXISTS repartidor (
    id INT PRIMARY KEY AUTO_INCREMENT,
    nombre VARCHAR(150) NOT NULL
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS pedido (
    id INT PRIMARY KEY AUTO_INCREMENT,
    direccion VARCHAR(255) NOT NULL,
    tipo ENUM('COMIDA', 'ENCOMIENDA', 'EXPRESS') NOT NULL,
    distancia_km DECIMAL(9,2) NOT NULL DEFAULT 0 CHECK (distancia_km >= 0),
    estado ENUM('PENDIENTE', 'EN_REPARTO', 'ENTREGADO') NOT NULL DEFAULT 'PENDIENTE',
    INDEX idx_pedido_estado (estado)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS entrega (
    id INT PRIMARY KEY AUTO_INCREMENT,
    id_pedido INT NOT NULL,
    id_repartidor INT NOT NULL,
    fecha DATE NOT NULL,
    hora TIME NOT NULL,
    CONSTRAINT fk_entrega_pedido FOREIGN KEY (id_pedido)
        REFERENCES pedido(id) ON DELETE RESTRICT,
    CONSTRAINT fk_entrega_repartidor FOREIGN KEY (id_repartidor)
        REFERENCES repartidor(id) ON DELETE RESTRICT,
    CONSTRAINT uq_entrega_pedido UNIQUE (id_pedido),
    INDEX idx_entrega_fecha (fecha)
) ENGINE = InnoDB;

-- =====================================================================
-- bd_usuario  ->  usuario-service (puerto 8081)
-- DDL + datos semilla. Idempotente: puede ejecutarse varias veces.
-- Compatible con MySQL 8 y MariaDB 10.4+.
-- =====================================================================
-- El cliente debe enviar el script en UTF-8 (tildes y ñ de los datos semilla)
SET NAMES utf8mb4;
CREATE DATABASE IF NOT EXISTS bd_usuario CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE bd_usuario;

CREATE TABLE IF NOT EXISTS usuarios (
  id        BIGINT       NOT NULL AUTO_INCREMENT,
  nombre    VARCHAR(120) NOT NULL,
  email     VARCHAR(150) NOT NULL,
  telefono  VARCHAR(20)  NULL,
  PRIMARY KEY (id),
  CONSTRAINT uk_usuarios_email UNIQUE (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Datos semilla (INSERT IGNORE evita duplicar por el email único)
INSERT IGNORE INTO usuarios (id, nombre, email, telefono) VALUES
  (1, 'Ana Torres',     'ana.torres@empresa.com',     '987111222'),
  (2, 'Luis Mendoza',   'luis.mendoza@empresa.com',   '987333444'),
  (3, 'Rosa Gutierrez', 'rosa.gutierrez@empresa.com', '987555666');

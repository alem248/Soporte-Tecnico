-- =====================================================================
-- bd_tecnico  ->  tecnico-service (puerto 8082)
-- DDL + datos semilla. Idempotente: puede ejecutarse varias veces.
-- Compatible con MySQL 8 y MariaDB 10.4+.
-- =====================================================================
-- El cliente debe enviar el script en UTF-8 (tildes y ñ de los datos semilla)
SET NAMES utf8mb4;
CREATE DATABASE IF NOT EXISTS bd_tecnico CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE bd_tecnico;

CREATE TABLE IF NOT EXISTS tecnicos (
  id            BIGINT       NOT NULL AUTO_INCREMENT,
  nombre        VARCHAR(120) NOT NULL,
  email         VARCHAR(150) NOT NULL,
  especialidad  VARCHAR(80)  NOT NULL,
  PRIMARY KEY (id),
  CONSTRAINT uk_tecnicos_email UNIQUE (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT IGNORE INTO tecnicos (id, nombre, email, especialidad) VALUES
  (1, 'Carlos Ramos',  'carlos.ramos@soporte.com',  'Redes'),
  (2, 'Elena Vargas',  'elena.vargas@soporte.com',  'Hardware'),
  (3, 'Jorge Salazar', 'jorge.salazar@soporte.com', 'Software');

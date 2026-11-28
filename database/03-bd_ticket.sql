-- =====================================================================
-- bd_ticket  ->  ticket-service (puerto 8083)
-- DDL + datos semilla. Idempotente: puede ejecutarse varias veces.
-- id_usuario e id_tecnico son referencias LÓGICAS (sin clave foránea):
-- cada base pertenece a un microservicio distinto y la existencia se valida
-- en tiempo de ejecución con OpenFeign contra usuario-service y tecnico-service.
-- Los ids semilla coinciden con 01-bd_usuario.sql y 02-bd_tecnico.sql.
-- =====================================================================
-- El cliente debe enviar el script en UTF-8 (tildes y ñ de los datos semilla)
SET NAMES utf8mb4;
CREATE DATABASE IF NOT EXISTS bd_ticket CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE bd_ticket;

CREATE TABLE IF NOT EXISTS tickets (
  id             BIGINT       NOT NULL AUTO_INCREMENT,
  id_usuario     BIGINT       NOT NULL,
  id_tecnico     BIGINT       NOT NULL,
  asunto         VARCHAR(150) NOT NULL,
  descripcion    TEXT         NOT NULL,
  prioridad      ENUM('ALTA','BAJA','MEDIA')            NOT NULL,
  estado         ENUM('ABIERTO','CERRADO','EN_PROCESO') NOT NULL,
  fecha_registro DATETIME(6)  NOT NULL,
  PRIMARY KEY (id),
  KEY idx_tickets_usuario (id_usuario),
  KEY idx_tickets_tecnico (id_tecnico),
  KEY idx_tickets_estado  (estado)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT IGNORE INTO tickets (id, id_usuario, id_tecnico, asunto, descripcion, prioridad, estado, fecha_registro) VALUES
  (1, 1, 1, 'Sin acceso a internet',       'La PC del área contable no navega desde esta mañana.', 'ALTA',  'ABIERTO',    '2026-11-20 09:15:00'),
  (2, 2, 2, 'Impresora no enciende',       'La impresora del segundo piso no responde.',           'MEDIA', 'EN_PROCESO', '2026-11-21 11:30:00'),
  (3, 3, 3, 'Error al abrir el ERP',       'El ERP muestra un error de licencia al iniciar.',      'ALTA',  'ABIERTO',    '2026-11-22 15:45:00'),
  (4, 1, 3, 'Instalar software ofimático', 'Se requiere instalar la suite ofimática en la laptop.', 'BAJA',  'CERRADO',    '2026-11-18 08:00:00');

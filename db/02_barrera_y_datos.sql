USE condominio_iot;

ALTER TABLE eventos_acceso
  ADD COLUMN codigo_leido varchar(50) COLLATE utf8mb3_spanish_ci DEFAULT NULL AFTER id_usuario;

DROP TABLE IF EXISTS barrera;
CREATE TABLE barrera (
  id_barrera int NOT NULL,
  estado enum('ABIERTA','CERRADA') COLLATE utf8mb3_spanish_ci NOT NULL DEFAULT 'CERRADA',
  comando enum('NINGUNO','ABRIR','CERRAR','PERMITIR','DENEGAR') COLLATE utf8mb3_spanish_ci NOT NULL DEFAULT 'NINGUNO',
  actualizado datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id_barrera)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_spanish_ci;

INSERT INTO barrera (id_barrera, estado, comando) VALUES (1, 'CERRADA', 'NINGUNO');

INSERT INTO departamentos (id_departamento, numero, torre, piso) VALUES
  (1, '101', 'A', 1),
  (2, '202', 'B', 2);

-- Claves de prueba: admin123 para administradores, oper123 para operadores
INSERT INTO usuarios (id_usuario, id_departamento, nombre, email, password_hash, estado) VALUES
  (1, 1, 'Gordolada', 'admin1@condominio.cl', '$2y$10$WoXeZZmdwydz6OLUOCVqleseBHWoexAXeiE4nPqNDWCpjMvJF264O', 'ACTIVO'),
  (2, 1, 'Oscar Pérez', 'oper1@condominio.cl', '$2y$10$kKE0YeHP1bGsP6rwj9GqmuZr0qVqQ20PkwD8Jv.vY/DL7wHVLDnXO', 'ACTIVO'),
  (3, 2, 'Beatriz Soto', 'admin2@condominio.cl', '$2y$10$WoXeZZmdwydz6OLUOCVqleseBHWoexAXeiE4nPqNDWCpjMvJF264O', 'ACTIVO');

INSERT INTO administradores (id_departamento, id_usuario) VALUES
  (1, 1),
  (2, 3);

-- Reemplazar por los UID reales de la tarjeta y el llavero (se ven en el Monitor Serie)
INSERT INTO sensores (codigo_sensor, tipo, estado, id_departamento, id_usuario) VALUES
  ('4094CDA3', 'TARJETA', 'ACTIVO', 1, 1),
  ('11223344', 'LLAVERO', 'ACTIVO', 1, 2);

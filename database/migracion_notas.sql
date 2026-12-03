-- ==========================================================
-- Manjar · migración: notas por platillo en los apartados
--
-- Qué hace:
--   * detalleapartado.NOTA : indicación del cliente para ese platillo ("sin cebolla", "poco picante"), hasta 120 caracteres.
--                            Las comandas ya tenían esta columna (detallecomanda.NOTA); ahora los apartados también.
--                            Las notas se ven en la cocina, con el mesero, en la caja y en la pantalla del dueño o gerente.
--
-- Cómo usarlo: ejecútalo sobre la base "manjar" ya creada con database/manjar.sql y DESPUÉS de las otras migraciones
-- (migracion_personalizacion.sql, migracion_operacion.sql, migracion_experiencia.sql y migracion_menudia.sql).
-- Se puede ejecutar de nuevo sin problema: solo agrega lo que falta. No se borra ni se cambia ningún dato.
-- ==========================================================

USE manjar;
SET NAMES utf8mb4;

-- ---------- detalleapartado.NOTA ----------
SET @existe = (SELECT COUNT(*) FROM information_schema.COLUMNS
               WHERE TABLE_SCHEMA = DATABASE() AND LOWER(TABLE_NAME) = 'detalleapartado' AND COLUMN_NAME = 'NOTA');
SET @sql = IF(@existe = 0,
    'ALTER TABLE `detalleapartado` ADD COLUMN `NOTA` varchar(120) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL',
    'SELECT ''detalleapartado.NOTA ya existe: sin cambios'' AS aviso');
PREPARE paso FROM @sql;
EXECUTE paso;
DEALLOCATE PREPARE paso;

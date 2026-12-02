-- ==========================================================
-- Manjar · migración: menú del día (desayuno y comida del día) y avance de cocina de los apartados
--
-- Qué hace:
--   * platillo.MENUDIA          : NULL = platillo normal; DESAYUNO o COMIDA = forma parte del desayuno o la comida del día.
--                                 Esos platillos salen destacados arriba del menú, con su foto, su horario y un botón para apartarlos.
--   * establecimiento.DESAYUNOINI / DESAYUNOFIN / COMIDAINI / COMIDAFIN
--                               : horario de cada servicio, en minutos desde la medianoche (420 = 07:00).
--                                 Si quedan vacíos se usa 07:00 a 12:00 para el desayuno y 13:00 a 17:00 para la comida.
--
-- Sobre los apartados: el avance de cocina usa un estado nuevo en apartado.ESTADO ("PREPARANDO", entre PAGADO y LISTO).
-- La columna ya es de texto (varchar), así que no hace falta cambiar nada en la tabla.
--
-- Cómo usarlo: ejecútalo sobre la base "manjar" ya creada con database/manjar.sql y DESPUÉS de las otras migraciones
-- (migracion_personalizacion.sql, migracion_operacion.sql y migracion_experiencia.sql).
-- Se puede ejecutar de nuevo sin problema: solo agrega lo que falta. No se borra ni se cambia ningún dato.
-- ==========================================================

USE manjar;
SET NAMES utf8mb4;

-- ---------- platillo.MENUDIA ----------
SET @existe = (SELECT COUNT(*) FROM information_schema.COLUMNS
               WHERE TABLE_SCHEMA = DATABASE() AND LOWER(TABLE_NAME) = 'platillo' AND COLUMN_NAME = 'MENUDIA');
SET @sql = IF(@existe = 0,
    'ALTER TABLE `platillo` ADD COLUMN `MENUDIA` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL AFTER `IMAGENURL`',
    'SELECT ''platillo.MENUDIA ya existe: sin cambios'' AS aviso');
PREPARE paso FROM @sql;
EXECUTE paso;
DEALLOCATE PREPARE paso;

-- ---------- establecimiento.DESAYUNOINI ----------
SET @existe = (SELECT COUNT(*) FROM information_schema.COLUMNS
               WHERE TABLE_SCHEMA = DATABASE() AND LOWER(TABLE_NAME) = 'establecimiento' AND COLUMN_NAME = 'DESAYUNOINI');
SET @sql = IF(@existe = 0,
    'ALTER TABLE `establecimiento` ADD COLUMN `DESAYUNOINI` int DEFAULT NULL',
    'SELECT ''establecimiento.DESAYUNOINI ya existe: sin cambios'' AS aviso');
PREPARE paso FROM @sql;
EXECUTE paso;
DEALLOCATE PREPARE paso;

-- ---------- establecimiento.DESAYUNOFIN ----------
SET @existe = (SELECT COUNT(*) FROM information_schema.COLUMNS
               WHERE TABLE_SCHEMA = DATABASE() AND LOWER(TABLE_NAME) = 'establecimiento' AND COLUMN_NAME = 'DESAYUNOFIN');
SET @sql = IF(@existe = 0,
    'ALTER TABLE `establecimiento` ADD COLUMN `DESAYUNOFIN` int DEFAULT NULL',
    'SELECT ''establecimiento.DESAYUNOFIN ya existe: sin cambios'' AS aviso');
PREPARE paso FROM @sql;
EXECUTE paso;
DEALLOCATE PREPARE paso;

-- ---------- establecimiento.COMIDAINI ----------
SET @existe = (SELECT COUNT(*) FROM information_schema.COLUMNS
               WHERE TABLE_SCHEMA = DATABASE() AND LOWER(TABLE_NAME) = 'establecimiento' AND COLUMN_NAME = 'COMIDAINI');
SET @sql = IF(@existe = 0,
    'ALTER TABLE `establecimiento` ADD COLUMN `COMIDAINI` int DEFAULT NULL',
    'SELECT ''establecimiento.COMIDAINI ya existe: sin cambios'' AS aviso');
PREPARE paso FROM @sql;
EXECUTE paso;
DEALLOCATE PREPARE paso;

-- ---------- establecimiento.COMIDAFIN ----------
SET @existe = (SELECT COUNT(*) FROM information_schema.COLUMNS
               WHERE TABLE_SCHEMA = DATABASE() AND LOWER(TABLE_NAME) = 'establecimiento' AND COLUMN_NAME = 'COMIDAFIN');
SET @sql = IF(@existe = 0,
    'ALTER TABLE `establecimiento` ADD COLUMN `COMIDAFIN` int DEFAULT NULL',
    'SELECT ''establecimiento.COMIDAFIN ya existe: sin cambios'' AS aviso');
PREPARE paso FROM @sql;
EXECUTE paso;
DEALLOCATE PREPARE paso;

SELECT 'Migración del menú del día lista' AS resultado;

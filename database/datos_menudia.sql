-- ==========================================================
-- Manjar · datos de ejemplo del menú del día (SOLO DESARROLLO, opcional)
--
-- Agrega a "Fonda Doña Lupe" un desayuno del día y una comida del día para ver cómo se muestran arriba del menú
-- y cómo se aparta cada uno dentro de su horario. Se puede ejecutar de nuevo sin duplicar nada.
--
-- Requiere: database/manjar.sql, las migraciones (incluida migracion_menudia.sql) y database/datos_prueba.sql.
-- No hace falta para usar el sistema: el dueño puede marcar cualquier platillo como "Desayuno del día" o
-- "Comida del día" desde Platillos, y elegir el horario en "Mi negocio".
-- ==========================================================

USE manjar;
SET NAMES utf8mb4;

INSERT INTO platillo (CATEGORIAID, ESTABLECIMIENTOID, Nombre, Descripcion, Precio, CantidadEstimada, CantidadRestante, Estado, COSTO, MENUDIA)
SELECT c.ID, c.ESTABLECIMIENTOID, 'Desayuno del día', 'Chilaquiles verdes con huevo, frijoles, café de olla y pan de yema', 75.00, 25, 25, 1, 30.00, 'DESAYUNO'
FROM categoria c JOIN establecimiento e ON e.ID = c.ESTABLECIMIENTOID
WHERE e.Nombre = 'Fonda Doña Lupe' AND c.Nombre = 'Platos fuertes'
AND NOT EXISTS (SELECT 1 FROM platillo p WHERE p.ESTABLECIMIENTOID = c.ESTABLECIMIENTOID AND p.Nombre = 'Desayuno del día');

INSERT INTO platillo (CATEGORIAID, ESTABLECIMIENTOID, Nombre, Descripcion, Precio, CantidadEstimada, CantidadRestante, Estado, COSTO, MENUDIA)
SELECT c.ID, c.ESTABLECIMIENTOID, 'Comida corrida del día', 'Sopa de fideo, arroz, guisado del día, tortillas y agua fresca', 90.00, 30, 30, 1, 38.00, 'COMIDA'
FROM categoria c JOIN establecimiento e ON e.ID = c.ESTABLECIMIENTOID
WHERE e.Nombre = 'Fonda Doña Lupe' AND c.Nombre = 'Platos fuertes'
AND NOT EXISTS (SELECT 1 FROM platillo p WHERE p.ESTABLECIMIENTOID = c.ESTABLECIMIENTOID AND p.Nombre = 'Comida corrida del día');

SELECT p.Nombre, p.MENUDIA FROM platillo p WHERE p.MENUDIA IS NOT NULL;

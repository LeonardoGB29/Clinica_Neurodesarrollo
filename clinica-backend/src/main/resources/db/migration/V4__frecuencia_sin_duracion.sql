-- ============================================================================
--  V4 – La frecuencia del ciclo indica solo las sesiones por semana
--  (la duración de cada sesión ya no forma parte del texto).
-- ============================================================================
UPDATE ciclo
SET frecuencia = '1 sesión / semana'
WHERE frecuencia = '1 sesión / semana · 45 min';

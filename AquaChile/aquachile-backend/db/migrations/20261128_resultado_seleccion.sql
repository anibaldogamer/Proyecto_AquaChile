-- Ejecutar en Supabase SQL Editor antes de iniciar el backend actualizado.
-- Mantiene solicitudes existentes; las antiguas finalizadas aparecerán como
-- "Decisión no registrada" hasta que se revisen manualmente.
BEGIN;

ALTER TABLE public.solicitud_evaluacion
    ADD COLUMN IF NOT EXISTS resultado_seleccion varchar(20);

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'solicitud_evaluacion_resultado_seleccion_chk'
          AND conrelid = 'public.solicitud_evaluacion'::regclass
    ) THEN
        ALTER TABLE public.solicitud_evaluacion
            ADD CONSTRAINT solicitud_evaluacion_resultado_seleccion_chk
            CHECK (resultado_seleccion IS NULL OR resultado_seleccion IN ('SELECCIONADO', 'NO_SELECCIONADO'));
    END IF;
END $$;

COMMIT;

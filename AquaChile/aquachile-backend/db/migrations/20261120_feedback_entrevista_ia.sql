-- Ejecutar en Supabase SQL Editor antes de iniciar el backend actualizado.
-- Los 8 logs existentes se conservan y se identifican como registros históricos.
BEGIN;

ALTER TABLE public.log_estado_solicitud
    ADD COLUMN IF NOT EXISTS comentario_evaluador text;

UPDATE public.log_estado_solicitud
SET comentario_evaluador = 'Registro histórico anterior a la captura obligatoria de comentarios.'
WHERE comentario_evaluador IS NULL;

ALTER TABLE public.log_estado_solicitud
    ALTER COLUMN comentario_evaluador SET NOT NULL;

ALTER TABLE public.log_estado_solicitud
    ADD COLUMN IF NOT EXISTS estado_analisis_ia varchar(24) NOT NULL DEFAULT 'HISTORICO',
    ADD COLUMN IF NOT EXISTS puntuacion_ia numeric(2, 1),
    ADD COLUMN IF NOT EXISTS resultado_ia jsonb;

ALTER TABLE public.log_estado_solicitud
    ALTER COLUMN estado_analisis_ia SET DEFAULT 'PENDIENTE';

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'log_estado_solicitud_puntuacion_ia_rango_chk'
          AND conrelid = 'public.log_estado_solicitud'::regclass
    ) THEN
        ALTER TABLE public.log_estado_solicitud
            ADD CONSTRAINT log_estado_solicitud_puntuacion_ia_rango_chk
            CHECK (puntuacion_ia IS NULL OR puntuacion_ia BETWEEN 1.0 AND 7.0);
    END IF;

    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'log_estado_solicitud_estado_analisis_ia_chk'
          AND conrelid = 'public.log_estado_solicitud'::regclass
    ) THEN
        ALTER TABLE public.log_estado_solicitud
            ADD CONSTRAINT log_estado_solicitud_estado_analisis_ia_chk
            CHECK (estado_analisis_ia IN (
                'HISTORICO', 'PENDIENTE', 'ANALIZANDO',
                'COMPLETADA', 'ERROR', 'SIN_EVIDENCIA'
            ));
    END IF;
END $$;

COMMIT;

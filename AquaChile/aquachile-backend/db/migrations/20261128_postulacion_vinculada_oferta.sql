-- Ejecutar en Supabase SQL Editor antes de desplegar el backend actualizado.
-- Las postulaciones antiguas se conservan con id_oferta NULL.
BEGIN;

ALTER TABLE public.postulacion_publica
    ADD COLUMN IF NOT EXISTS id_oferta bigint;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'postulacion_publica_id_oferta_fkey'
          AND conrelid = 'public.postulacion_publica'::regclass
    ) THEN
        ALTER TABLE public.postulacion_publica
            ADD CONSTRAINT postulacion_publica_id_oferta_fkey
            FOREIGN KEY (id_oferta) REFERENCES public.oferta_laboral(id_oferta)
            ON DELETE RESTRICT;
    END IF;
END $$;

CREATE INDEX IF NOT EXISTS postulacion_publica_id_oferta_idx
    ON public.postulacion_publica (id_oferta);

COMMIT;

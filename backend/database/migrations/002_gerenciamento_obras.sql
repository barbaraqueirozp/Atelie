BEGIN;

ALTER TABLE public.obra_arte
    DROP CONSTRAINT IF EXISTS check_obra_status;

ALTER TABLE public.obra_arte
    ADD CONSTRAINT check_obra_status
    CHECK (
        status IN (
            'disponivel',
            'vendida',
            'reservada',
            'em_analise',
            'excluida'
        )
    );

COMMIT;
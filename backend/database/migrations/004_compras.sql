BEGIN;

-- Identificacao de pagamentos simulados
ALTER TABLE public.transacao
ADD COLUMN IF NOT EXISTS pagamento_simulado
BOOLEAN NOT NULL DEFAULT FALSE;

-- Forma de recebimento da obra
ALTER TABLE public.transacao
ADD COLUMN IF NOT EXISTS tipo_recebimento
VARCHAR(20);

ALTER TABLE public.transacao
DROP CONSTRAINT IF EXISTS check_tipo_recebimento;

ALTER TABLE public.transacao
ADD CONSTRAINT check_tipo_recebimento
CHECK (tipo_recebimento IN ('entrega', 'retirada'));

-- Impede a compra da propria obra
ALTER TABLE public.transacao
DROP CONSTRAINT IF EXISTS check_transacao_participantes;

ALTER TABLE public.transacao
ADD CONSTRAINT check_transacao_participantes
CHECK (id_comprador <> id_vendedor);

-- Impede mais de uma compra nao cancelada por obra
CREATE UNIQUE INDEX IF NOT EXISTS uq_transacao_obra_ativa
ON public.transacao (id_obra)
WHERE status IS DISTINCT FROM 'cancelada';

-- Otimiza o historico de compras
CREATE INDEX IF NOT EXISTS idx_transacao_comprador
ON public.transacao (id_comprador, data_transacao DESC);

-- Otimiza o historico de vendas
CREATE INDEX IF NOT EXISTS idx_transacao_vendedor
ON public.transacao (id_vendedor, data_transacao DESC);

-- Permite apenas um endereco por transacao
CREATE UNIQUE INDEX IF NOT EXISTS uq_localizacao_transacao
ON public.localizacao_entrega (id_transacao);

-- Permite cadastrar endereco sem coordenadas GPS
ALTER TABLE public.localizacao_entrega
ALTER COLUMN latitude DROP NOT NULL;

ALTER TABLE public.localizacao_entrega
ALTER COLUMN longitude DROP NOT NULL;

COMMIT;

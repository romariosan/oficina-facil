ALTER TABLE oficina DROP CONSTRAINT IF EXISTS oficina_plano_chk;
ALTER TABLE oficina ADD CONSTRAINT oficina_plano_chk CHECK (plano IN ('GRATIS', 'PRO', 'EQUIPE'));

ALTER TABLE oficina ADD COLUMN IF NOT EXISTS plano_expira_em TIMESTAMP;
ALTER TABLE oficina ADD COLUMN IF NOT EXISTS metodo_assinatura_ativa VARCHAR(20);
ALTER TABLE oficina ADD COLUMN IF NOT EXISTS google_play_purchase_token TEXT;
ALTER TABLE oficina ADD COLUMN IF NOT EXISTS limite_usuarios INTEGER NOT NULL DEFAULT 1;
ALTER TABLE oficina ADD COLUMN IF NOT EXISTS limite_fotos_por_os INTEGER;

UPDATE oficina SET limite_fotos_por_os = 2 WHERE plano = 'GRATIS' AND limite_fotos_por_os IS NULL;
UPDATE oficina SET limite_usuarios = 5 WHERE plano = 'EQUIPE';

CREATE TABLE assinatura (
    id UUID PRIMARY KEY,
    oficina_id UUID NOT NULL REFERENCES oficina (id),
    plano_contratado VARCHAR(20) NOT NULL,
    ciclo VARCHAR(20) NOT NULL,
    valor NUMERIC(10, 2) NOT NULL,
    metodo_pagamento VARCHAR(20) NOT NULL,
    gateway_transaction_id VARCHAR(150) NOT NULL UNIQUE,
    status VARCHAR(20) NOT NULL,
    qr_code_base64 TEXT,
    pix_copia_cola TEXT,
    criado_em TIMESTAMP NOT NULL,
    pago_em TIMESTAMP,
    CONSTRAINT assinatura_plano_chk CHECK (plano_contratado IN ('PRO', 'EQUIPE')),
    CONSTRAINT assinatura_ciclo_chk CHECK (ciclo IN ('MENSAL', 'ANUAL')),
    CONSTRAINT assinatura_metodo_chk CHECK (metodo_pagamento IN ('PIX', 'GOOGLE_PLAY')),
    CONSTRAINT assinatura_status_chk CHECK (status IN ('PENDENTE', 'PAGO', 'EXPIRADO', 'CANCELADO', 'ESTORNADO'))
);

CREATE INDEX idx_assinatura_oficina ON assinatura (oficina_id, criado_em DESC);

CREATE TABLE usuario (
    id UUID PRIMARY KEY,
    oficina_id UUID NOT NULL REFERENCES oficina (id),
    nome VARCHAR(120) NOT NULL,
    email VARCHAR(180) NOT NULL UNIQUE,
    senha_hash VARCHAR(100) NOT NULL,
    papel VARCHAR(20) NOT NULL,
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    criado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT usuario_papel_chk CHECK (papel IN ('DONO', 'MEMBRO'))
);

CREATE INDEX idx_usuario_oficina ON usuario (oficina_id);

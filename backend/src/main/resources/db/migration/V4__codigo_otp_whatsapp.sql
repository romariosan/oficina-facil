CREATE TABLE codigo_otp (
    id UUID PRIMARY KEY,
    whatsapp VARCHAR(20) NOT NULL,
    finalidade VARCHAR(20) NOT NULL,
    nome VARCHAR(160),
    cidade VARCHAR(120),
    codigo_hash VARCHAR(100) NOT NULL,
    tentativas INT NOT NULL DEFAULT 0,
    utilizado BOOLEAN NOT NULL DEFAULT FALSE,
    criado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    expira_em TIMESTAMPTZ NOT NULL,
    CONSTRAINT codigo_otp_finalidade_chk CHECK (finalidade IN ('LOGIN', 'CADASTRO'))
);

CREATE INDEX idx_codigo_otp_whatsapp ON codigo_otp (whatsapp, finalidade, criado_em DESC);

CREATE UNIQUE INDEX uq_oficina_whatsapp
    ON oficina (telefone_whatsapp)
    WHERE telefone_whatsapp IS NOT NULL AND telefone_whatsapp <> '';

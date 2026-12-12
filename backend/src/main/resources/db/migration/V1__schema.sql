CREATE TABLE oficina (
    id UUID PRIMARY KEY,
    nome VARCHAR(160) NOT NULL,
    email VARCHAR(180) NOT NULL UNIQUE,
    senha_hash VARCHAR(100) NOT NULL,
    telefone_whatsapp VARCHAR(20),
    cidade VARCHAR(120),
    chave_pix VARCHAR(255),
    logo_url VARCHAR(500),
    plano VARCHAR(20) NOT NULL DEFAULT 'GRATIS',
    ultimo_numero_os BIGINT NOT NULL DEFAULT 0,
    criado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT oficina_plano_chk CHECK (plano IN ('GRATIS', 'PRO'))
);

CREATE TABLE cliente (
    id UUID PRIMARY KEY,
    oficina_id UUID NOT NULL REFERENCES oficina (id) ON DELETE CASCADE,
    nome VARCHAR(160) NOT NULL,
    whatsapp VARCHAR(20) NOT NULL,
    criado_em TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_cliente_oficina ON cliente (oficina_id);

CREATE TABLE veiculo (
    id UUID PRIMARY KEY,
    oficina_id UUID NOT NULL REFERENCES oficina (id) ON DELETE CASCADE,
    cliente_id UUID NOT NULL REFERENCES cliente (id) ON DELETE CASCADE,
    placa VARCHAR(8) NOT NULL,
    modelo VARCHAR(120),
    km_atual BIGINT,
    CONSTRAINT uq_veiculo_placa_oficina UNIQUE (oficina_id, placa)
);

CREATE INDEX idx_veiculo_placa_oficina ON veiculo (oficina_id, placa);

CREATE TABLE ordem_servico (
    id UUID PRIMARY KEY,
    oficina_id UUID NOT NULL REFERENCES oficina (id) ON DELETE CASCADE,
    veiculo_id UUID NOT NULL REFERENCES veiculo (id) ON DELETE RESTRICT,
    numero_os BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL,
    descricao_problema TEXT,
    valor_total NUMERIC(14, 2) NOT NULL DEFAULT 0,
    data_retorno_previsto DATE,
    motivo_retorno VARCHAR(255),
    lembrete_enviado BOOLEAN NOT NULL DEFAULT FALSE,
    criado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_os_numero_oficina UNIQUE (oficina_id, numero_os),
    CONSTRAINT os_status_chk CHECK (status IN ('ORCAMENTO', 'APROVADO', 'EM_SERVICO', 'CONCLUIDO', 'PAGO'))
);

CREATE INDEX idx_os_oficina_criado ON ordem_servico (oficina_id, criado_em DESC);
CREATE INDEX idx_os_retorno ON ordem_servico (oficina_id, data_retorno_previsto);

CREATE TABLE item_os (
    id UUID PRIMARY KEY,
    os_id UUID NOT NULL REFERENCES ordem_servico (id) ON DELETE CASCADE,
    tipo VARCHAR(20) NOT NULL,
    descricao VARCHAR(255) NOT NULL,
    quantidade NUMERIC(10, 2) NOT NULL DEFAULT 1,
    valor_unitario NUMERIC(14, 2) NOT NULL,
    CONSTRAINT item_os_tipo_chk CHECK (tipo IN ('PECA', 'SERVICO'))
);

CREATE INDEX idx_item_os ON item_os (os_id);

CREATE TABLE foto_os (
    id UUID PRIMARY KEY,
    os_id UUID NOT NULL REFERENCES ordem_servico (id) ON DELETE CASCADE,
    url_imagem VARCHAR(500) NOT NULL,
    legenda VARCHAR(255)
);

CREATE INDEX idx_foto_os ON foto_os (os_id);
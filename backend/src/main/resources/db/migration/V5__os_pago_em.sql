ALTER TABLE ordem_servico ADD COLUMN pago_em TIMESTAMPTZ;

UPDATE ordem_servico
SET pago_em = criado_em
WHERE status = 'PAGO' AND pago_em IS NULL;

CREATE INDEX idx_os_pago_em ON ordem_servico (oficina_id, pago_em);

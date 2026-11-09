-- Idempotência de POST /api/v1/partidas: chave opcional (UUID) enviada em Idempotency-Key.
-- Única por usuário; várias partidas sem chave (null) continuam permitidas.

alter table partidas add column chave_idempotencia varchar(36);

alter table partidas add constraint uk_partidas_usuario_chave unique (usuario_id, chave_idempotencia);

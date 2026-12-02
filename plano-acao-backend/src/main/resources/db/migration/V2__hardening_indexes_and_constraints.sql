-- Remove eventuais notificações duplicadas mantendo a mais recente
DELETE FROM notificacoes n1
USING notificacoes n2
WHERE n1.evento_id IS NOT NULL
  AND n1.usuario_id = n2.usuario_id
  AND n1.evento_id = n2.evento_id
  AND n1.tipo = n2.tipo
  AND n1.criada_em < n2.criada_em;

-- Garante unicidade em nível de banco contra race conditions no scheduler
CREATE UNIQUE INDEX IF NOT EXISTS uq_notificacoes_usuario_evento_tipo
    ON notificacoes (usuario_id, evento_id, tipo)
    WHERE evento_id IS NOT NULL;

-- Acelera listagem ordenada de usuários ativos
CREATE INDEX IF NOT EXISTS idx_usuarios_ativo_nome
    ON usuarios (ativo, nome);

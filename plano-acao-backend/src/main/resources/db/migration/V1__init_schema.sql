CREATE EXTENSION IF NOT EXISTS "pgcrypto";

CREATE TABLE usuarios (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    nome VARCHAR(120) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    senha_hash VARCHAR(255) NOT NULL,
    perfil VARCHAR(20) NOT NULL CHECK (perfil IN ('ADMIN', 'GESTOR', 'MEMBRO')),
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    criado_em TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE planos_anuais (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    ano INT NOT NULL UNIQUE,
    titulo VARCHAR(150) NOT NULL,
    descricao TEXT,
    status VARCHAR(20) NOT NULL CHECK (status IN ('RASCUNHO', 'ATIVO', 'ENCERRADO')),
    criado_em TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE eventos (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    plano_id UUID NOT NULL REFERENCES planos_anuais(id) ON DELETE CASCADE,
    titulo VARCHAR(180) NOT NULL,
    descricao TEXT,
    data_inicio TIMESTAMP NOT NULL,
    data_fim TIMESTAMP NOT NULL,
    status VARCHAR(25) NOT NULL CHECK (status IN ('PLANEJADO', 'EM_ANDAMENTO', 'CONCLUIDO', 'CANCELADO')),
    responsavel_id UUID NOT NULL REFERENCES usuarios(id),
    criado_por UUID NOT NULL REFERENCES usuarios(id),
    criado_em TIMESTAMP NOT NULL DEFAULT NOW(),
    atualizado_em TIMESTAMP NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_datas_evento CHECK (data_fim >= data_inicio)
);

CREATE TABLE anexos_evento (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    evento_id UUID NOT NULL REFERENCES eventos(id) ON DELETE CASCADE,
    etapa VARCHAR(20) NOT NULL CHECK (etapa IN ('PRE_EVENTO', 'POS_EVENTO')),
    nome_original VARCHAR(255) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    tamanho_bytes BIGINT NOT NULL,
    chave_storage VARCHAR(500) NOT NULL UNIQUE,
    enviado_por UUID NOT NULL REFERENCES usuarios(id),
    enviado_em TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE historico_alteracoes (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    entidade VARCHAR(50) NOT NULL,
    entidade_id UUID NOT NULL,
    campo VARCHAR(80) NOT NULL,
    valor_anterior TEXT,
    valor_novo TEXT,
    usuario_id UUID NOT NULL REFERENCES usuarios(id),
    alterado_em TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE notificacoes (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    usuario_id UUID NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE,
    evento_id UUID REFERENCES eventos(id) ON DELETE SET NULL,
    tipo VARCHAR(40) NOT NULL,
    mensagem TEXT NOT NULL,
    lida BOOLEAN NOT NULL DEFAULT FALSE,
    criada_em TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_eventos_plano_data ON eventos(plano_id, data_inicio);
CREATE INDEX idx_anexos_evento_etapa ON anexos_evento(evento_id, etapa);
CREATE INDEX idx_historico_entidade ON historico_alteracoes(entidade, entidade_id, alterado_em DESC);
CREATE INDEX idx_notificacoes_usuario_lida ON notificacoes(usuario_id, lida, criada_em DESC);

export type PerfilUsuario = 'ADMIN' | 'GESTOR' | 'MEMBRO';
export type StatusPlano = 'RASCUNHO' | 'ATIVO' | 'ENCERRADO';
export type StatusEvento = 'PLANEJADO' | 'EM_ANDAMENTO' | 'CONCLUIDO' | 'CANCELADO';
export type EtapaAnexo = 'PRE_EVENTO' | 'POS_EVENTO';
export type TipoPeriodo = 'ANUAL' | 'SEMESTRE' | 'TRIMESTRE' | 'BIMESTRE';

export interface ApiErrorResponse {
  timestamp: string;
  status: number;
  error: string;
  message: string;
  path: string;
  fieldErrors?: Record<string, string>;
}

export interface UsuarioResponse {
  id: string;
  nome: string;
  email: string;
  perfil: PerfilUsuario;
  ativo: boolean;
  criadoEm: string;
}

export interface UsuarioResumoResponse {
  id: string;
  nome: string;
  perfil: PerfilUsuario;
}

export interface AuthResponse {
  accessToken: string;
  tokenType: string;
  usuario: UsuarioResponse;
}

export interface LoginRequest {
  email: string;
  senha: string;
}

export interface RegisterRequest {
  nome: string;
  email: string;
  senha: string;
}

export interface AdminCreateUserRequest {
  nome: string;
  email: string;
  senha: string;
  perfil: PerfilUsuario;
}

export interface PlanoAnualRequest {
  ano: number;
  titulo: string;
  descricao?: string;
  status?: StatusPlano;
}

export interface PlanoAnualResponse {
  id: string;
  ano: number;
  titulo: string;
  descricao: string | null;
  status: StatusPlano;
  totalEventos: number;
  criadoEm: string;
}

export interface DashboardResumoResponse {
  ano: number;
  tipoPeriodo: TipoPeriodo;
  numeroPeriodo: number | null;
  totalCadastrados: number;
  jaOcorreram: number;
  vaoAcontecer: number;
  pendentesPosRelatorio: number;
}

export interface EventoRequest {
  planoId: string;
  titulo: string;
  descricao?: string;
  dataInicio: string;
  dataFim: string;
  status?: StatusEvento;
  responsavelId: string;
}

export interface EventoResponse {
  id: string;
  planoId: string;
  planoAno: number;
  planoStatus: StatusPlano;
  titulo: string;
  descricao: string | null;
  dataInicio: string;
  dataFim: string;
  status: StatusEvento;
  responsavelId: string;
  responsavelNome: string;
  criadoPorId: string;
  criadoPorNome: string;
  criadoEm: string;
  atualizadoEm: string;
}

export interface HistoricoAlteracaoResponse {
  id: string;
  entidade: string;
  entidadeId: string;
  campo: string;
  valorAnterior: string | null;
  valorNovo: string | null;
  usuarioId: string;
  usuarioNome: string;
  alteradoEm: string;
}

export interface AnexoResponse {
  id: string;
  eventoId: string;
  etapa: EtapaAnexo;
  nomeOriginal: string;
  contentType: string;
  tamanhoBytes: number;
  enviadoPorId: string;
  enviadoPorNome: string;
  enviadoEm: string;
}

export interface DownloadUrlResponse {
  anexoId: string;
  nomeOriginal: string;
  url: string;
  expiraEmSegundos: number;
}

export interface NotificacaoResponse {
  id: string;
  eventoId: string | null;
  eventoTitulo: string | null;
  tipo: string;
  mensagem: string;
  lida: boolean;
  criadaEm: string;
}

export interface FiltroPeriodo {
  ano: number;
  tipoPeriodo: TipoPeriodo;
  numeroPeriodo: number | null;
}

export const STATUS_EVENTO_LABELS: Record<StatusEvento, string> = {
  PLANEJADO: 'Planejado',
  EM_ANDAMENTO: 'Em andamento',
  CONCLUIDO: 'Concluído',
  CANCELADO: 'Cancelado'
};

export const STATUS_EVENTO_COLORS: Record<StatusEvento, string> = {
  PLANEJADO: '#0284c7',
  EM_ANDAMENTO: '#d97706',
  CONCLUIDO: '#16a34a',
  CANCELADO: '#dc2626'
};

export const STATUS_PLANO_LABELS: Record<StatusPlano, string> = {
  RASCUNHO: 'Rascunho',
  ATIVO: 'Ativo',
  ENCERRADO: 'Encerrado'
};

export const PERFIL_LABELS: Record<PerfilUsuario, string> = {
  ADMIN: 'Administrador',
  GESTOR: 'Gestor',
  MEMBRO: 'Membro'
};

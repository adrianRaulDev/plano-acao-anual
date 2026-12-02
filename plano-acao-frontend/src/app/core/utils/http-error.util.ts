import { HttpErrorResponse } from '@angular/common/http';
import { ApiErrorResponse } from '../models/api.models';

export function extrairMensagemErro(err: unknown, fallback = 'Ocorreu um erro ao comunicar com o servidor.'): string {
  if (err instanceof HttpErrorResponse) {
    if (err.status === 0) {
      return 'Não foi possível conectar ao back-end (http://localhost:8080). Verifique se a API Spring Boot está rodando.';
    }
    const body = err.error as ApiErrorResponse | string | null;
    if (body && typeof body === 'object') {
      if (body.fieldErrors && Object.keys(body.fieldErrors).length > 0) {
        const detalhes = Object.entries(body.fieldErrors)
          .map(([campo, msg]) => `${campo}: ${msg}`)
          .join(' | ');
        return `${body.message || 'Erro de validação'} (${detalhes})`;
      }
      if (body.message) {
        return body.message;
      }
    }
    if (err.status === 429) {
      return 'Muitas tentativas em sequência. Aguarde alguns segundos antes de tentar novamente.';
    }
    if (err.status === 403) {
      return 'Você não tem permissão para realizar esta ação.';
    }
    if (typeof body === 'string' && body.trim().length > 0) {
      return body;
    }
  }
  return fallback;
}

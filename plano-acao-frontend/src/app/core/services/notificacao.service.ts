import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { NotificacaoResponse } from '../models/api.models';

@Injectable({ providedIn: 'root' })
export class NotificacaoService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/notificacoes`;

  listar(apenasNaoLidas = false): Observable<NotificacaoResponse[]> {
    const params = new HttpParams().set('apenasNaoLidas', String(apenasNaoLidas));
    return this.http.get<NotificacaoResponse[]>(this.baseUrl, { params });
  }

  marcarComoLida(id: string): Observable<NotificacaoResponse> {
    return this.http.patch<NotificacaoResponse>(`${this.baseUrl}/${id}/lida`, {});
  }

  marcarTodasComoLidas(): Observable<{ atualizadas: number }> {
    return this.http.patch<{ atualizadas: number }>(`${this.baseUrl}/ler-todas`, {});
  }

  verificarPendencias(): Observable<{ geradas: number }> {
    return this.http.post<{ geradas: number }>(`${this.baseUrl}/verificar-pendencias`, {});
  }
}

import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  EventoRequest,
  EventoResponse,
  HistoricoAlteracaoResponse,
  StatusEvento,
  TipoPeriodo
} from '../models/api.models';

export interface EventoFiltroParams {
  planoId?: string | null;
  ano?: number | null;
  tipoPeriodo?: TipoPeriodo | null;
  numeroPeriodo?: number | null;
  inicio?: string | null;
  fim?: string | null;
  status?: StatusEvento | null;
}

@Injectable({ providedIn: 'root' })
export class EventoService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/eventos`;

  listar(filtros: EventoFiltroParams = {}): Observable<EventoResponse[]> {
    let params = new HttpParams();
    if (filtros.planoId) params = params.set('planoId', filtros.planoId);
    if (filtros.ano != null) params = params.set('ano', filtros.ano.toString());
    if (filtros.tipoPeriodo) params = params.set('tipoPeriodo', filtros.tipoPeriodo);
    if (filtros.tipoPeriodo && filtros.tipoPeriodo !== 'ANUAL' && filtros.numeroPeriodo != null) {
      params = params.set('numeroPeriodo', filtros.numeroPeriodo.toString());
    }
    if (filtros.inicio) params = params.set('inicio', filtros.inicio);
    if (filtros.fim) params = params.set('fim', filtros.fim);
    if (filtros.status) params = params.set('status', filtros.status);

    return this.http.get<EventoResponse[]>(this.baseUrl, { params });
  }

  buscarPorId(id: string): Observable<EventoResponse> {
    return this.http.get<EventoResponse>(`${this.baseUrl}/${id}`);
  }

  criar(payload: EventoRequest): Observable<EventoResponse> {
    return this.http.post<EventoResponse>(this.baseUrl, payload);
  }

  atualizar(id: string, payload: EventoRequest): Observable<EventoResponse> {
    return this.http.put<EventoResponse>(`${this.baseUrl}/${id}`, payload);
  }

  deletar(id: string): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }

  listarHistorico(id: string): Observable<HistoricoAlteracaoResponse[]> {
    return this.http.get<HistoricoAlteracaoResponse[]>(`${this.baseUrl}/${id}/historico`);
  }
}

import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { PlanoAnualRequest, PlanoAnualResponse, StatusPlano } from '../models/api.models';

@Injectable({ providedIn: 'root' })
export class PlanoAnualService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/planos`;

  listar(): Observable<PlanoAnualResponse[]> {
    return this.http.get<PlanoAnualResponse[]>(this.baseUrl);
  }

  criar(payload: PlanoAnualRequest): Observable<PlanoAnualResponse> {
    return this.http.post<PlanoAnualResponse>(this.baseUrl, payload);
  }

  atualizarStatus(id: string, status: StatusPlano): Observable<PlanoAnualResponse> {
    return this.http.patch<PlanoAnualResponse>(`${this.baseUrl}/${id}/status`, { status });
  }

  deletar(id: string): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }

  expurgar(id: string, anoConfirmacao: number): Observable<void> {
    return this.http.post<void>(`${this.baseUrl}/${id}/expurgar`, { anoConfirmacao });
  }
}

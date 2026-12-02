import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { AnexoResponse, DownloadUrlResponse, EtapaAnexo } from '../models/api.models';

@Injectable({ providedIn: 'root' })
export class AnexoService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = environment.apiUrl;

  listarPorEvento(eventoId: string): Observable<AnexoResponse[]> {
    return this.http.get<AnexoResponse[]>(`${this.baseUrl}/eventos/${eventoId}/anexos`);
  }

  upload(eventoId: string, etapa: EtapaAnexo, arquivo: File): Observable<AnexoResponse> {
    const formData = new FormData();
    formData.append('etapa', etapa);
    formData.append('arquivo', arquivo);
    return this.http.post<AnexoResponse>(`${this.baseUrl}/eventos/${eventoId}/anexos`, formData);
  }

  gerarLinkDownload(anexoId: string): Observable<DownloadUrlResponse> {
    return this.http.get<DownloadUrlResponse>(`${this.baseUrl}/anexos/${anexoId}/download`);
  }

  remover(anexoId: string): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/anexos/${anexoId}`);
  }
}

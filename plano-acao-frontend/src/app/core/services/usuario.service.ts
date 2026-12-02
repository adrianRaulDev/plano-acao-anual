import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  AdminCreateUserRequest,
  PerfilUsuario,
  UsuarioResponse,
  UsuarioResumoResponse
} from '../models/api.models';

@Injectable({ providedIn: 'root' })
export class UsuarioService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/usuarios`;

  listar(): Observable<UsuarioResumoResponse[]> {
    return this.http.get<UsuarioResumoResponse[]>(this.baseUrl);
  }

  listarGerenciar(): Observable<UsuarioResponse[]> {
    return this.http.get<UsuarioResponse[]>(`${this.baseUrl}/gerenciar`);
  }

  criarPorAdmin(payload: AdminCreateUserRequest): Observable<UsuarioResponse> {
    return this.http.post<UsuarioResponse>(this.baseUrl, payload);
  }

  atualizarPerfil(id: string, perfil: PerfilUsuario): Observable<UsuarioResponse> {
    return this.http.patch<UsuarioResponse>(`${this.baseUrl}/${id}/perfil`, { perfil });
  }

  atualizarStatus(id: string, ativo: boolean): Observable<UsuarioResponse> {
    return this.http.patch<UsuarioResponse>(`${this.baseUrl}/${id}/status`, { ativo });
  }

  redefinirSenha(id: string, novaSenha: string): Observable<void> {
    return this.http.patch<void>(`${this.baseUrl}/${id}/senha`, { novaSenha });
  }
}

import { Injectable, computed, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  AuthResponse,
  LoginRequest,
  RegisterRequest,
  UsuarioResponse
} from '../models/api.models';

const TOKEN_KEY = 'plano_acao_token';
const USER_KEY = 'plano_acao_user';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  private readonly baseUrl = `${environment.apiUrl}/auth`;

  private readonly _token = signal<string | null>(sessionStorage.getItem(TOKEN_KEY));
  private readonly _usuario = signal<UsuarioResponse | null>(this.carregarUsuarioLocal());

  readonly token = this._token.asReadonly();
  readonly usuario = this._usuario.asReadonly();
  readonly isAuthenticated = computed(() => !!this._token());
  readonly isAdmin = computed(() => this._usuario()?.perfil === 'ADMIN');
  readonly isGestorOuAdmin = computed(() => {
    const perfil = this._usuario()?.perfil;
    return perfil === 'ADMIN' || perfil === 'GESTOR';
  });

  login(payload: LoginRequest): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.baseUrl}/login`, payload).pipe(
      tap((res) => this.salvarSessao(res))
    );
  }

  register(payload: RegisterRequest): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.baseUrl}/register`, payload).pipe(
      tap((res) => this.salvarSessao(res))
    );
  }

  carregarPerfil(): Observable<UsuarioResponse> {
    return this.http.get<UsuarioResponse>(`${this.baseUrl}/me`).pipe(
      tap((user) => {
        this._usuario.set(user);
        sessionStorage.setItem(USER_KEY, JSON.stringify(user));
      })
    );
  }

  logout(redirecionar = true): void {
    sessionStorage.removeItem(TOKEN_KEY);
    sessionStorage.removeItem(USER_KEY);
    this._token.set(null);
    this._usuario.set(null);
    if (redirecionar) {
      this.router.navigate(['/auth']);
    }
  }

  private salvarSessao(res: AuthResponse): void {
    sessionStorage.setItem(TOKEN_KEY, res.accessToken);
    sessionStorage.setItem(USER_KEY, JSON.stringify(res.usuario));
    this._token.set(res.accessToken);
    this._usuario.set(res.usuario);
  }

  private carregarUsuarioLocal(): UsuarioResponse | null {
    try {
      const raw = sessionStorage.getItem(USER_KEY);
      return raw ? (JSON.parse(raw) as UsuarioResponse) : null;
    } catch {
      return null;
    }
  }
}

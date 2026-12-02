import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { NotificacaoService } from '../../core/services/notificacao.service';
import { NotificacaoResponse, PERFIL_LABELS } from '../../core/models/api.models';

@Component({
  selector: 'app-shell',
  standalone: true,
  imports: [CommonModule, RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './app-shell.component.html',
  styleUrl: './app-shell.component.scss'
})
export class AppShellComponent implements OnInit {
  readonly authService = inject(AuthService);
  private readonly notificacaoService = inject(NotificacaoService);

  readonly perfilLabels = PERFIL_LABELS;
  readonly menuAberto = signal(false);
  readonly painelNotificacoesAberto = signal(false);
  readonly notificacoes = signal<NotificacaoResponse[]>([]);
  readonly carregandoNotificacoes = signal(false);
  readonly verificandoPendencias = signal(false);

  readonly naoLidasCount = computed(() =>
    this.notificacoes().filter((n) => !n.lida).length
  );

  ngOnInit(): void {
    this.authService.carregarPerfil().subscribe({ error: () => {} });
    this.carregarNotificacoes();
  }

  carregarNotificacoes(): void {
    this.carregandoNotificacoes.set(true);
    this.notificacaoService.listar(false).subscribe({
      next: (lista) => {
        this.notificacoes.set(lista);
        this.carregandoNotificacoes.set(false);
      },
      error: () => this.carregandoNotificacoes.set(false)
    });
  }

  alternarNotificacoes(): void {
    const abrir = !this.painelNotificacoesAberto();
    this.painelNotificacoesAberto.set(abrir);
    if (abrir) {
      this.carregarNotificacoes();
    }
  }

  verificarPendenciasAgora(): void {
    this.verificandoPendencias.set(true);
    this.notificacaoService.verificarPendencias().subscribe({
      next: () => {
        this.verificandoPendencias.set(false);
        this.carregarNotificacoes();
      },
      error: () => this.verificandoPendencias.set(false)
    });
  }

  marcarLida(item: NotificacaoResponse): void {
    if (item.lida) return;
    this.notificacaoService.marcarComoLida(item.id).subscribe({
      next: (atualizada) => {
        this.notificacoes.update((lista) =>
          lista.map((n) => (n.id === atualizada.id ? atualizada : n))
        );
      }
    });
  }

  marcarTodasLidas(): void {
    this.notificacaoService.marcarTodasComoLidas().subscribe({
      next: () => {
        this.notificacoes.update((lista) => lista.map((n) => ({ ...n, lida: true })));
      }
    });
  }

  sair(): void {
    this.authService.logout(true);
  }
}

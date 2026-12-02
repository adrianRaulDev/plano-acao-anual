import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { DashboardService } from '../../core/services/dashboard.service';
import { EventoService } from '../../core/services/evento.service';
import {
  DashboardResumoResponse,
  EventoResponse,
  FiltroPeriodo,
  STATUS_EVENTO_LABELS
} from '../../core/models/api.models';
import { FiltroPeriodoComponent } from '../../shared/components/filtro-periodo/filtro-periodo.component';
import { EventoDetalheDrawerComponent } from '../eventos/evento-detalhe-drawer/evento-detalhe-drawer.component';
import { EventoFormModalComponent } from '../eventos/evento-form-modal/evento-form-modal.component';
import { extrairMensagemErro } from '../../core/utils/http-error.util';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [
    CommonModule,
    RouterLink,
    FiltroPeriodoComponent,
    EventoDetalheDrawerComponent,
    EventoFormModalComponent
  ],
  templateUrl: './dashboard.component.html',
  styleUrl: './dashboard.component.scss'
})
export class DashboardComponent implements OnInit {
  private readonly dashboardService = inject(DashboardService);
  private readonly eventoService = inject(EventoService);

  readonly statusLabels = STATUS_EVENTO_LABELS;

  readonly filtro = signal<FiltroPeriodo>({
    ano: new Date().getFullYear(),
    tipoPeriodo: 'ANUAL',
    numeroPeriodo: null
  });

  readonly resumo = signal<DashboardResumoResponse | null>(null);
  readonly eventosPeriodo = signal<EventoResponse[]>([]);
  readonly carregando = signal(false);
  readonly erro = signal<string | null>(null);

  readonly eventoSelecionado = signal<EventoResponse | null>(null);
  readonly modalAberto = signal(false);
  readonly eventoParaEditar = signal<EventoResponse | null>(null);

  readonly taxaRealizacao = computed(() => {
    const r = this.resumo();
    if (!r || r.totalCadastrados === 0) return 0;
    return Math.round((r.jaOcorreram / r.totalCadastrados) * 100);
  });

  ngOnInit(): void {
    this.carregarDados();
  }

  onFiltroChange(novoFiltro: FiltroPeriodo): void {
    this.filtro.set(novoFiltro);
    this.carregarDados();
  }

  carregarDados(): void {
    const f = this.filtro();
    this.carregando.set(true);
    this.erro.set(null);

    this.dashboardService.obterResumo(f).subscribe({
      next: (res) => {
        this.resumo.set(res);
        this.carregando.set(false);
      },
      error: (err) => {
        this.carregando.set(false);
        this.erro.set(extrairMensagemErro(err, 'Erro ao carregar indicadores do dashboard.'));
      }
    });

    this.eventoService.listar({
      ano: f.ano,
      tipoPeriodo: f.tipoPeriodo,
      numeroPeriodo: f.numeroPeriodo
    }).subscribe({
      next: (lista) => this.eventosPeriodo.set(lista),
      error: (err) => this.erro.set(extrairMensagemErro(err, 'Erro ao carregar eventos do período.'))
    });
  }

  abrirNovoEvento(): void {
    this.eventoParaEditar.set(null);
    this.modalAberto.set(true);
  }

  abrirEdicao(evento: EventoResponse): void {
    this.eventoSelecionado.set(null);
    this.eventoParaEditar.set(evento);
    this.modalAberto.set(true);
  }

  onEventoSalvo(evento: EventoResponse): void {
    this.modalAberto.set(false);
    this.eventoParaEditar.set(null);
    this.carregarDados();
    this.eventoSelecionado.set(evento);
  }

  onEventoExcluido(): void {
    this.eventoSelecionado.set(null);
    this.carregarDados();
  }
}

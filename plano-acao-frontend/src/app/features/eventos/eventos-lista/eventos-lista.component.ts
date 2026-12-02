import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { EventoService } from '../../../core/services/evento.service';
import { PlanoAnualService } from '../../../core/services/plano-anual.service';
import {
  EventoResponse,
  FiltroPeriodo,
  PlanoAnualResponse,
  STATUS_EVENTO_LABELS,
  StatusEvento
} from '../../../core/models/api.models';
import { FiltroPeriodoComponent } from '../../../shared/components/filtro-periodo/filtro-periodo.component';
import { EventoDetalheDrawerComponent } from '../evento-detalhe-drawer/evento-detalhe-drawer.component';
import { EventoFormModalComponent } from '../evento-form-modal/evento-form-modal.component';
import { extrairMensagemErro } from '../../../core/utils/http-error.util';

@Component({
  selector: 'app-eventos-lista',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    FiltroPeriodoComponent,
    EventoDetalheDrawerComponent,
    EventoFormModalComponent
  ],
  templateUrl: './eventos-lista.component.html',
  styleUrl: './eventos-lista.component.scss'
})
export class EventosListaComponent implements OnInit {
  private readonly eventoService = inject(EventoService);
  private readonly planoService = inject(PlanoAnualService);

  readonly statusLabels = STATUS_EVENTO_LABELS;

  readonly filtro = signal<FiltroPeriodo>({
    ano: new Date().getFullYear(),
    tipoPeriodo: 'ANUAL',
    numeroPeriodo: null
  });

  readonly planoId = signal<string>('');
  readonly statusFiltro = signal<StatusEvento | ''>('');
  readonly planos = signal<PlanoAnualResponse[]>([]);
  readonly eventos = signal<EventoResponse[]>([]);
  readonly carregando = signal(false);
  readonly erro = signal<string | null>(null);

  readonly eventoSelecionado = signal<EventoResponse | null>(null);
  readonly modalAberto = signal(false);
  readonly eventoParaEditar = signal<EventoResponse | null>(null);

  ngOnInit(): void {
    this.planoService.listar().subscribe({
      next: (lista) => this.planos.set(lista),
      error: () => {}
    });
    this.carregarEventos();
  }

  onFiltroPeriodoChange(novo: FiltroPeriodo): void {
    this.filtro.set(novo);
    this.carregarEventos();
  }

  carregarEventos(): void {
    const f = this.filtro();
    this.carregando.set(true);
    this.erro.set(null);

    this.eventoService.listar({
      planoId: this.planoId() || null,
      ano: f.ano,
      tipoPeriodo: f.tipoPeriodo,
      numeroPeriodo: f.numeroPeriodo,
      status: this.statusFiltro() || null
    }).subscribe({
      next: (lista) => {
        this.eventos.set(lista);
        this.carregando.set(false);
      },
      error: (err) => {
        this.carregando.set(false);
        this.erro.set(extrairMensagemErro(err, 'Erro ao listar eventos.'));
      }
    });
  }

  abrirNovoEvento(): void {
    this.eventoParaEditar.set(null);
    this.modalAberto.set(true);
  }

  abrirEdicao(ev: EventoResponse): void {
    this.eventoSelecionado.set(null);
    this.eventoParaEditar.set(ev);
    this.modalAberto.set(true);
  }

  onEventoSalvo(ev: EventoResponse): void {
    this.modalAberto.set(false);
    this.eventoParaEditar.set(null);
    this.carregarEventos();
    this.eventoSelecionado.set(ev);
  }

  onEventoExcluido(): void {
    this.eventoSelecionado.set(null);
    this.carregarEventos();
  }

  exportarCsv(): void {
    const lista = this.eventos();
    if (lista.length === 0) return;

    const cabecalho = ['Plano Ano', 'Título', 'Status', 'Início', 'Término', 'Responsável', 'Criado por'];
    const linhas = lista.map((e) => [
      String(e.planoAno),
      e.titulo,
      this.statusLabels[e.status],
      e.dataInicio,
      e.dataFim,
      e.responsavelNome,
      e.criadoPorNome
    ]);

    const escapar = (v: string) => {
      const seguro = /^[=+\-@\t\r]/.test(v) ? `'${v}` : v;
      return `"${seguro.replace(/"/g, '""')}"`;
    };
    const csv = '\uFEFF' + [cabecalho, ...linhas].map((row) => row.map(escapar).join(';')).join('\n');

    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    const f = this.filtro();
    link.href = url;
    link.download = `plano-acao-${f.ano}-${f.tipoPeriodo.toLowerCase()}.csv`;
    link.click();
    URL.revokeObjectURL(url);
  }

  imprimirRelatorio(): void {
    window.print();
  }
}

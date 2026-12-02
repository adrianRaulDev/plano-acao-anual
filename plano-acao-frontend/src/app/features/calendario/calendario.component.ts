import { Component, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FullCalendarModule } from '@fullcalendar/angular';
import { CalendarOptions, DatesSetArg, EventClickArg } from '@fullcalendar/core';
import dayGridPlugin from '@fullcalendar/daygrid';
import timeGridPlugin from '@fullcalendar/timegrid';
import listPlugin from '@fullcalendar/list';
import interactionPlugin, { DateClickArg } from '@fullcalendar/interaction';
import ptBrLocale from '@fullcalendar/core/locales/pt-br';

import { EventoService } from '../../core/services/evento.service';
import {
  EventoResponse,
  STATUS_EVENTO_COLORS,
  STATUS_EVENTO_LABELS
} from '../../core/models/api.models';
import { EventoFormModalComponent } from '../eventos/evento-form-modal/evento-form-modal.component';
import { EventoDetalheDrawerComponent } from '../eventos/evento-detalhe-drawer/evento-detalhe-drawer.component';
import { extrairMensagemErro } from '../../core/utils/http-error.util';

@Component({
  selector: 'app-calendario',
  standalone: true,
  imports: [
    CommonModule,
    FullCalendarModule,
    EventoFormModalComponent,
    EventoDetalheDrawerComponent
  ],
  templateUrl: './calendario.component.html',
  styleUrl: './calendario.component.scss'
})
export class CalendarioComponent {
  private readonly eventoService = inject(EventoService);

  readonly statusLabels = STATUS_EVENTO_LABELS;
  readonly statusColors = STATUS_EVENTO_COLORS;

  readonly eventosMap = new Map<string, EventoResponse>();
  readonly erro = signal<string | null>(null);
  readonly carregando = signal(false);

  readonly eventoSelecionado = signal<EventoResponse | null>(null);
  readonly modalAberto = signal(false);
  readonly eventoParaEditar = signal<EventoResponse | null>(null);
  readonly dataClicada = signal<string | null>(null);

  private intervaloAtual: { inicio: string; fim: string } | null = null;

  calendarOptions: CalendarOptions = {
    plugins: [dayGridPlugin, timeGridPlugin, listPlugin, interactionPlugin],
    locale: ptBrLocale,
    initialView: 'dayGridMonth',
    headerToolbar: {
      left: 'prev,next today',
      center: 'title',
      right: 'dayGridMonth,timeGridWeek,listMonth'
    },
    buttonText: {
      today: 'Hoje',
      month: 'Mês',
      week: 'Semana',
      list: 'Agenda'
    },
    height: 'auto',
    dayMaxEvents: 3,
    events: [],
    datesSet: (arg: DatesSetArg) => this.onDatesSet(arg),
    dateClick: (arg: DateClickArg) => this.onDateClick(arg),
    eventClick: (arg: EventClickArg) => this.onEventClick(arg)
  };

  abrirNovoEvento(dataPadrao: string | null = null): void {
    this.eventoParaEditar.set(null);
    this.dataClicada.set(dataPadrao);
    this.modalAberto.set(true);
  }

  abrirEdicao(evento: EventoResponse): void {
    this.eventoSelecionado.set(null);
    this.dataClicada.set(null);
    this.eventoParaEditar.set(evento);
    this.modalAberto.set(true);
  }

  onEventoSalvo(evento: EventoResponse): void {
    this.modalAberto.set(false);
    this.eventoParaEditar.set(null);
    this.recarregarIntervaloAtual();
    this.eventoSelecionado.set(evento);
  }

  onEventoExcluido(): void {
    this.eventoSelecionado.set(null);
    this.recarregarIntervaloAtual();
  }

  recarregarIntervaloAtual(): void {
    if (this.intervaloAtual) {
      this.buscarEventos(this.intervaloAtual.inicio, this.intervaloAtual.fim);
    }
  }

  private onDatesSet(arg: DatesSetArg): void {
    this.intervaloAtual = { inicio: arg.startStr, fim: arg.endStr };
    this.buscarEventos(arg.startStr, arg.endStr);
  }

  private onDateClick(arg: DateClickArg): void {
    this.abrirNovoEvento(arg.dateStr.slice(0, 10));
  }

  private onEventClick(arg: EventClickArg): void {
    const evento = this.eventosMap.get(arg.event.id);
    if (evento) {
      this.eventoSelecionado.set(evento);
    }
  }

  private buscarEventos(inicio: string, fim: string): void {
    this.carregando.set(true);
    this.erro.set(null);

    this.eventoService.listar({ inicio, fim }).subscribe({
      next: (lista) => {
        this.carregando.set(false);
        this.eventosMap.clear();
        lista.forEach((ev) => this.eventosMap.set(ev.id, ev));

        this.calendarOptions = {
          ...this.calendarOptions,
          events: lista.map((ev) => ({
            id: ev.id,
            title: ev.titulo,
            start: ev.dataInicio,
            end: ev.dataFim,
            backgroundColor: STATUS_EVENTO_COLORS[ev.status],
            borderColor: STATUS_EVENTO_COLORS[ev.status]
          }))
        };
      },
      error: (err) => {
        this.carregando.set(false);
        this.erro.set(extrairMensagemErro(err, 'Erro ao carregar eventos do calendário.'));
      }
    });
  }
}

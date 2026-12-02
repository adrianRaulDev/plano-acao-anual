import { Component, EventEmitter, Input, OnInit, Output, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../../core/auth/auth.service';
import { EventoService } from '../../../core/services/evento.service';
import { PlanoAnualService } from '../../../core/services/plano-anual.service';
import { UsuarioService } from '../../../core/services/usuario.service';
import {
  EventoResponse,
  PERFIL_LABELS,
  PlanoAnualResponse,
  StatusEvento,
  UsuarioResumoResponse
} from '../../../core/models/api.models';
import { extrairMensagemErro } from '../../../core/utils/http-error.util';

@Component({
  selector: 'app-evento-form-modal',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './evento-form-modal.component.html',
  styleUrl: './evento-form-modal.component.scss'
})
export class EventoFormModalComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly eventoService = inject(EventoService);
  private readonly planoService = inject(PlanoAnualService);
  private readonly usuarioService = inject(UsuarioService);
  readonly authService = inject(AuthService);

  @Input() evento: EventoResponse | null = null;
  @Input() dataInicialPadrao: string | null = null;
  @Output() fechado = new EventEmitter<void>();
  @Output() salvo = new EventEmitter<EventoResponse>();

  readonly perfilLabels = PERFIL_LABELS;
  readonly planos = signal<PlanoAnualResponse[]>([]);
  readonly usuarios = signal<UsuarioResumoResponse[]>([]);
  readonly carregandoPlanos = signal(true);
  readonly carregandoUsuarios = signal(true);
  readonly salvando = signal(false);
  readonly erro = signal<string | null>(null);

  readonly form = this.fb.nonNullable.group({
    planoId: ['', [Validators.required]],
    titulo: ['', [Validators.required, Validators.maxLength(180)]],
    descricao: [''],
    dataInicio: ['', [Validators.required]],
    dataFim: ['', [Validators.required]],
    status: ['PLANEJADO' as StatusEvento, [Validators.required]],
    responsavelId: ['', [Validators.required]]
  });

  ngOnInit(): void {
    const usuarioAtual = this.authService.usuario();

    if (this.evento) {
      this.form.patchValue({
        planoId: this.evento.planoId,
        titulo: this.evento.titulo,
        descricao: this.evento.descricao ?? '',
        dataInicio: this.paraInputDateTime(this.evento.dataInicio),
        dataFim: this.paraInputDateTime(this.evento.dataFim),
        status: this.evento.status,
        responsavelId: this.evento.responsavelId
      });
    } else {
      const baseData = this.dataInicialPadrao ?? this.hojeIsoDate();
      this.form.patchValue({
        dataInicio: `${baseData}T09:00`,
        dataFim: `${baseData}T10:00`,
        status: 'PLANEJADO',
        responsavelId: usuarioAtual?.id ?? ''
      });
    }

    if (!this.authService.isGestorOuAdmin()) {
      this.form.controls.responsavelId.disable();
    }

    this.planoService.listar().subscribe({
      next: (lista) => {
        this.planos.set(lista);
        this.carregandoPlanos.set(false);
        if (!this.evento && lista.length > 0 && !this.form.controls.planoId.value) {
          const editaveis = lista.filter((p) => p.status !== 'ENCERRADO');
          if (editaveis.length > 0) {
            const anoAtual = new Date().getFullYear();
            const preferido = editaveis.find((p) => p.ano === anoAtual) ?? editaveis[0];
            this.form.controls.planoId.setValue(preferido.id);
          }
        }
      },
      error: (err) => {
        this.carregandoPlanos.set(false);
        this.erro.set(extrairMensagemErro(err, 'Erro ao carregar planos anuais.'));
      }
    });

    this.usuarioService.listar().subscribe({
      next: (lista) => {
        this.usuarios.set(lista);
        this.carregandoUsuarios.set(false);
        if (!this.evento && !this.form.controls.responsavelId.value && lista.length > 0) {
          this.form.controls.responsavelId.setValue(lista[0].id);
        }
      },
      error: (err) => {
        this.carregandoUsuarios.set(false);
        this.erro.set(extrairMensagemErro(err, 'Erro ao carregar membros da equipe.'));
      }
    });
  }

  get possuiPlanoEditavel(): boolean {
    return this.planos().some((p) => p.status !== 'ENCERRADO');
  }

  get responsavelAusenteDaLista(): boolean {
    if (!this.evento) return false;
    return !this.usuarios().some((u) => u.id === this.evento?.responsavelId);
  }

  salvar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const raw = this.form.getRawValue();
    if (raw.dataFim < raw.dataInicio) {
      this.erro.set('A data/hora de término deve ser igual ou posterior à data/hora de início.');
      return;
    }

    const payload = {
      planoId: raw.planoId,
      titulo: raw.titulo.trim(),
      descricao: raw.descricao.trim() || undefined,
      dataInicio: this.normalizarSegundos(raw.dataInicio),
      dataFim: this.normalizarSegundos(raw.dataFim),
      status: raw.status,
      responsavelId: raw.responsavelId.trim()
    };

    this.salvando.set(true);
    this.erro.set(null);

    const req$ = this.evento
      ? this.eventoService.atualizar(this.evento.id, payload)
      : this.eventoService.criar(payload);

    req$.subscribe({
      next: (res) => {
        this.salvando.set(false);
        this.salvo.emit(res);
      },
      error: (err) => {
        this.salvando.set(false);
        this.erro.set(extrairMensagemErro(err, 'Não foi possível salvar o evento.'));
      }
    });
  }

  private paraInputDateTime(iso: string): string {
    return iso ? iso.slice(0, 16) : '';
  }

  private normalizarSegundos(valor: string): string {
    return valor.length === 16 ? `${valor}:00` : valor;
  }

  private hojeIsoDate(): string {
    const d = new Date();
    const pad = (n: number) => String(n).padStart(2, '0');
    return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
  }
}

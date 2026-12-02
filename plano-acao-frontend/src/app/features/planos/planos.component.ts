import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { AuthService } from '../../core/auth/auth.service';
import { PlanoAnualService } from '../../core/services/plano-anual.service';
import {
  PlanoAnualResponse,
  STATUS_PLANO_LABELS,
  StatusPlano
} from '../../core/models/api.models';
import { extrairMensagemErro } from '../../core/utils/http-error.util';

@Component({
  selector: 'app-planos',
  standalone: true,
  imports: [CommonModule, FormsModule, ReactiveFormsModule],
  templateUrl: './planos.component.html',
  styleUrl: './planos.component.scss'
})
export class PlanosComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly planoService = inject(PlanoAnualService);
  readonly authService = inject(AuthService);

  readonly statusLabels = STATUS_PLANO_LABELS;
  readonly planos = signal<PlanoAnualResponse[]>([]);
  readonly carregando = signal(false);
  readonly salvando = signal(false);
  readonly processandoId = signal<string | null>(null);
  readonly erro = signal<string | null>(null);
  readonly sucesso = signal<string | null>(null);

  // Modal de expurgo (ADMIN)
  readonly planoParaExpurgar = signal<PlanoAnualResponse | null>(null);
  readonly anoConfirmacaoInput = signal('');
  readonly expurgando = signal(false);
  readonly erroExpurgo = signal<string | null>(null);

  readonly form = this.fb.nonNullable.group({
    ano: [new Date().getFullYear(), [Validators.required, Validators.min(2000), Validators.max(2100)]],
    titulo: ['', [Validators.required, Validators.maxLength(150)]],
    descricao: [''],
    status: ['ATIVO' as StatusPlano, [Validators.required]]
  });

  ngOnInit(): void {
    this.carregarPlanos();
  }

  get confirmacaoAnoValida(): boolean {
    const alvo = this.planoParaExpurgar();
    if (!alvo) return false;
    return this.anoConfirmacaoInput().trim() === String(alvo.ano);
  }

  carregarPlanos(): void {
    this.carregando.set(true);
    this.planoService.listar().subscribe({
      next: (lista) => {
        this.planos.set(lista);
        this.carregando.set(false);
      },
      error: (err) => {
        this.carregando.set(false);
        this.erro.set(extrairMensagemErro(err, 'Erro ao carregar planos anuais.'));
      }
    });
  }

  criar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.salvando.set(true);
    this.erro.set(null);
    this.sucesso.set(null);

    const raw = this.form.getRawValue();
    this.planoService.criar({
      ano: Number(raw.ano),
      titulo: raw.titulo.trim(),
      descricao: raw.descricao.trim() || undefined,
      status: raw.status
    }).subscribe({
      next: (criado) => {
        this.salvando.set(false);
        this.sucesso.set(`Plano anual ${criado.ano} criado com sucesso.`);
        this.form.patchValue({ ano: criado.ano + 1, titulo: '', descricao: '', status: 'ATIVO' });
        this.carregarPlanos();
      },
      error: (err) => {
        this.salvando.set(false);
        this.erro.set(extrairMensagemErro(err, 'Não foi possível criar o plano anual.'));
      }
    });
  }

  alterarStatus(plano: PlanoAnualResponse, novoStatus: StatusPlano): void {
    if (plano.status === novoStatus) return;

    const mensagem = novoStatus === 'ENCERRADO'
      ? `Encerrar o ciclo ${plano.ano} ("${plano.titulo}")?\n\nEle ficará em modo somente leitura: os eventos e relatórios continuarão visíveis para consulta, mas não poderão ser criados, editados ou removidos.`
      : `Alterar o status do ciclo ${plano.ano} para ${this.statusLabels[novoStatus]}?`;

    if (!confirm(mensagem)) {
      this.carregarPlanos();
      return;
    }

    this.processandoId.set(plano.id);
    this.erro.set(null);
    this.sucesso.set(null);

    this.planoService.atualizarStatus(plano.id, novoStatus).subscribe({
      next: (atualizado) => {
        this.processandoId.set(null);
        this.planos.update((lista) =>
          lista.map((p) => (p.id === atualizado.id ? atualizado : p))
        );
        this.sucesso.set(`Ciclo ${atualizado.ano} atualizado para ${this.statusLabels[atualizado.status]}.`);
      },
      error: (err) => {
        this.processandoId.set(null);
        this.erro.set(extrairMensagemErro(err, 'Não foi possível alterar o status do ciclo.'));
        this.carregarPlanos();
      }
    });
  }

  excluirSeVazio(plano: PlanoAnualResponse): void {
    if (plano.totalEventos > 0) return;

    if (!confirm(`Excluir o ciclo vazio ${plano.ano} ("${plano.titulo}")? Esta ação não pode ser desfeita.`)) {
      return;
    }

    this.processandoId.set(plano.id);
    this.erro.set(null);
    this.sucesso.set(null);

    this.planoService.deletar(plano.id).subscribe({
      next: () => {
        this.processandoId.set(null);
        this.planos.update((lista) => lista.filter((p) => p.id !== plano.id));
        this.sucesso.set(`Ciclo ${plano.ano} excluído com sucesso.`);
      },
      error: (err) => {
        this.processandoId.set(null);
        this.erro.set(extrairMensagemErro(err, 'Não foi possível excluir o ciclo.'));
      }
    });
  }

  abrirModalExpurgo(plano: PlanoAnualResponse): void {
    this.planoParaExpurgar.set(plano);
    this.anoConfirmacaoInput.set('');
    this.erroExpurgo.set(null);
  }

  fecharModalExpurgo(): void {
    this.planoParaExpurgar.set(null);
    this.anoConfirmacaoInput.set('');
    this.erroExpurgo.set(null);
  }

  confirmarExpurgo(): void {
    const alvo = this.planoParaExpurgar();
    if (!alvo || !this.confirmacaoAnoValida) return;

    this.expurgando.set(true);
    this.erroExpurgo.set(null);
    this.erro.set(null);
    this.sucesso.set(null);

    this.planoService.expurgar(alvo.id, alvo.ano).subscribe({
      next: () => {
        this.expurgando.set(false);
        this.fecharModalExpurgo();
        this.planos.update((lista) => lista.filter((p) => p.id !== alvo.id));
        this.sucesso.set(
          `Ciclo ${alvo.ano} expurgado permanentemente junto com ${alvo.totalEventos} evento(s) e seus anexos.`
        );
      },
      error: (err) => {
        this.expurgando.set(false);
        this.erroExpurgo.set(extrairMensagemErro(err, 'Não foi possível expurgar o ciclo.'));
      }
    });
  }
}

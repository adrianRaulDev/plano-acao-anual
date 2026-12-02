import { Component, EventEmitter, Input, OnChanges, Output, SimpleChanges, computed, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { AuthService } from '../../../core/auth/auth.service';
import { AnexoService } from '../../../core/services/anexo.service';
import { EventoService } from '../../../core/services/evento.service';
import {
  AnexoResponse,
  EtapaAnexo,
  EventoResponse,
  HistoricoAlteracaoResponse,
  STATUS_EVENTO_LABELS
} from '../../../core/models/api.models';
import { extrairMensagemErro } from '../../../core/utils/http-error.util';

@Component({
  selector: 'app-evento-detalhe-drawer',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './evento-detalhe-drawer.component.html',
  styleUrl: './evento-detalhe-drawer.component.scss'
})
export class EventoDetalheDrawerComponent implements OnChanges {
  private readonly eventoService = inject(EventoService);
  private readonly anexoService = inject(AnexoService);
  readonly authService = inject(AuthService);

  @Input({ required: true }) evento!: EventoResponse;
  @Output() fechado = new EventEmitter<void>();
  @Output() editarSolicitado = new EventEmitter<EventoResponse>();
  @Output() excluido = new EventEmitter<string>();
  @Output() alterado = new EventEmitter<void>();

  readonly statusLabels = STATUS_EVENTO_LABELS;
  readonly extensoesAceitas = '.pdf,.doc,.docx,.xls,.xlsx,.ppt,.pptx,.csv,.txt,.png,.jpg,.jpeg,.webp';
  readonly aba = signal<'detalhes' | 'anexos' | 'historico'>('detalhes');

  readonly anexos = signal<AnexoResponse[]>([]);
  readonly carregandoAnexos = signal(false);
  readonly enviandoEtapa = signal<EtapaAnexo | null>(null);

  readonly historico = signal<HistoricoAlteracaoResponse[]>([]);
  readonly carregandoHistorico = signal(false);

  readonly excluindo = signal(false);
  readonly erro = signal<string | null>(null);
  readonly sucesso = signal<string | null>(null);

  readonly anexosPre = computed(() => this.anexos().filter((a) => a.etapa === 'PRE_EVENTO'));
  readonly anexosPos = computed(() => this.anexos().filter((a) => a.etapa === 'POS_EVENTO'));

  get planoEncerrado(): boolean {
    return this.evento.planoStatus === 'ENCERRADO';
  }

  get podeEditarOuAnexar(): boolean {
    if (this.planoEncerrado) return false;
    if (this.authService.isGestorOuAdmin()) return true;
    const uid = this.authService.usuario()?.id;
    return !!uid && (this.evento.responsavelId === uid || this.evento.criadoPorId === uid);
  }

  get podeExcluirEvento(): boolean {
    return !this.planoEncerrado && this.authService.isGestorOuAdmin();
  }

  podeRemoverAnexo(anexo: AnexoResponse): boolean {
    if (this.planoEncerrado) return false;
    if (this.authService.isGestorOuAdmin()) return true;
    return anexo.enviadoPorId === this.authService.usuario()?.id;
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['evento'] && this.evento) {
      this.erro.set(null);
      this.sucesso.set(null);
      this.carregarAnexos();
      this.carregarHistorico();
    }
  }

  selecionarAba(novaAba: 'detalhes' | 'anexos' | 'historico'): void {
    this.aba.set(novaAba);
    this.erro.set(null);
    if (novaAba === 'anexos') this.carregarAnexos();
    if (novaAba === 'historico') this.carregarHistorico();
  }

  carregarAnexos(): void {
    this.carregandoAnexos.set(true);
    this.anexoService.listarPorEvento(this.evento.id).subscribe({
      next: (lista) => {
        this.anexos.set(lista);
        this.carregandoAnexos.set(false);
      },
      error: (err) => {
        this.carregandoAnexos.set(false);
        this.erro.set(extrairMensagemErro(err, 'Erro ao carregar anexos.'));
      }
    });
  }

  carregarHistorico(): void {
    this.carregandoHistorico.set(true);
    this.eventoService.listarHistorico(this.evento.id).subscribe({
      next: (lista) => {
        this.historico.set(lista);
        this.carregandoHistorico.set(false);
      },
      error: (err) => {
        this.carregandoHistorico.set(false);
        this.erro.set(extrairMensagemErro(err, 'Erro ao carregar histórico.'));
      }
    });
  }

  onArquivoSelecionado(event: Event, etapa: EtapaAnexo): void {
    const input = event.target as HTMLInputElement;
    const arquivo = input.files?.[0];
    if (!arquivo) return;

    this.enviandoEtapa.set(etapa);
    this.erro.set(null);
    this.sucesso.set(null);

    this.anexoService.upload(this.evento.id, etapa, arquivo).subscribe({
      next: () => {
        this.enviandoEtapa.set(null);
        input.value = '';
        this.sucesso.set(`Arquivo "${arquivo.name}" anexado com sucesso.`);
        this.carregarAnexos();
        this.carregarHistorico();
        this.alterado.emit();
      },
      error: (err) => {
        this.enviandoEtapa.set(null);
        input.value = '';
        this.erro.set(extrairMensagemErro(err, 'Falha ao enviar arquivo.'));
      }
    });
  }

  baixarAnexo(anexo: AnexoResponse): void {
    this.erro.set(null);
    this.anexoService.gerarLinkDownload(anexo.id).subscribe({
      next: (res) => {
        if (!/^https?:\/\//i.test(res.url)) {
          this.erro.set('URL de download inválida.');
          return;
        }
        window.open(res.url, '_blank', 'noopener,noreferrer');
      },
      error: (err) => {
        this.erro.set(extrairMensagemErro(err, 'Não foi possível gerar o link de download.'));
      }
    });
  }

  removerAnexo(anexo: AnexoResponse): void {
    if (!confirm(`Remover o arquivo "${anexo.nomeOriginal}"?`)) return;
    this.erro.set(null);
    this.anexoService.remover(anexo.id).subscribe({
      next: () => {
        this.sucesso.set('Anexo removido.');
        this.carregarAnexos();
        this.carregarHistorico();
        this.alterado.emit();
      },
      error: (err) => {
        this.erro.set(extrairMensagemErro(err, 'Não foi possível remover o anexo.'));
      }
    });
  }

  excluirEvento(): void {
    if (!confirm(`Tem certeza que deseja excluir o evento "${this.evento.titulo}" e todos os seus anexos?`)) {
      return;
    }
    this.excluindo.set(true);
    this.eventoService.deletar(this.evento.id).subscribe({
      next: () => {
        this.excluindo.set(false);
        this.excluido.emit(this.evento.id);
      },
      error: (err) => {
        this.excluindo.set(false);
        this.erro.set(extrairMensagemErro(err, 'Erro ao excluir evento.'));
      }
    });
  }

  formatarTamanho(bytes: number): string {
    if (bytes < 1024) return `${bytes} B`;
    if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
    return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
  }
}

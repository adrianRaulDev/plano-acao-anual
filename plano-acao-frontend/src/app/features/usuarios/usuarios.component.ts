import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { AuthService } from '../../core/auth/auth.service';
import { UsuarioService } from '../../core/services/usuario.service';
import {
  PERFIL_LABELS,
  PerfilUsuario,
  UsuarioResponse
} from '../../core/models/api.models';
import { extrairMensagemErro } from '../../core/utils/http-error.util';

@Component({
  selector: 'app-usuarios',
  standalone: true,
  imports: [CommonModule, FormsModule, ReactiveFormsModule],
  templateUrl: './usuarios.component.html',
  styleUrl: './usuarios.component.scss'
})
export class UsuariosComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly usuarioService = inject(UsuarioService);
  readonly authService = inject(AuthService);

  readonly perfilLabels = PERFIL_LABELS;
  readonly perfis: PerfilUsuario[] = ['ADMIN', 'GESTOR', 'MEMBRO'];

  readonly usuarios = signal<UsuarioResponse[]>([]);
  readonly carregando = signal(false);
  readonly salvandoNovo = signal(false);
  readonly processandoId = signal<string | null>(null);
  readonly erro = signal<string | null>(null);
  readonly sucesso = signal<string | null>(null);

  // Filtros de visualização
  readonly busca = signal('');
  readonly filtroPerfil = signal<PerfilUsuario | ''>('');
  readonly filtroStatus = signal<'TODOS' | 'ATIVOS' | 'INATIVOS'>('TODOS');

  // Modal de redefinição de senha
  readonly usuarioRedefinirSenha = signal<UsuarioResponse | null>(null);
  readonly salvandoSenha = signal(false);
  readonly erroSenha = signal<string | null>(null);

  readonly novoUsuarioForm = this.fb.nonNullable.group({
    nome: ['', [Validators.required, Validators.maxLength(120)]],
    email: ['', [Validators.required, Validators.email, Validators.maxLength(150)]],
    senha: [
      '',
      [
        Validators.required,
        Validators.minLength(8),
        Validators.maxLength(100),
        Validators.pattern(/^(?=.*[A-Za-z])(?=.*\d).+$/)
      ]
    ],
    perfil: ['MEMBRO' as PerfilUsuario, [Validators.required]]
  });

  readonly senhaForm = this.fb.nonNullable.group({
    novaSenha: [
      '',
      [
        Validators.required,
        Validators.minLength(8),
        Validators.maxLength(100),
        Validators.pattern(/^(?=.*[A-Za-z])(?=.*\d).+$/)
      ]
    ]
  });

  readonly totalAtivos = computed(() => this.usuarios().filter((u) => u.ativo).length);
  readonly totalInativos = computed(() => this.usuarios().filter((u) => !u.ativo).length);
  readonly totalAdmins = computed(() =>
    this.usuarios().filter((u) => u.ativo && u.perfil === 'ADMIN').length
  );

  readonly usuariosFiltrados = computed(() => {
    const termo = this.busca().trim().toLowerCase();
    const perfil = this.filtroPerfil();
    const status = this.filtroStatus();

    return this.usuarios().filter((u) => {
      if (termo && !u.nome.toLowerCase().includes(termo) && !u.email.toLowerCase().includes(termo)) {
        return false;
      }
      if (perfil && u.perfil !== perfil) {
        return false;
      }
      if (status === 'ATIVOS' && !u.ativo) return false;
      if (status === 'INATIVOS' && u.ativo) return false;
      return true;
    });
  });

  ngOnInit(): void {
    this.carregarUsuarios();
  }

  carregarUsuarios(): void {
    this.carregando.set(true);
    this.erro.set(null);

    this.usuarioService.listarGerenciar().subscribe({
      next: (lista) => {
        this.usuarios.set(lista);
        this.carregando.set(false);
      },
      error: (err) => {
        this.carregando.set(false);
        this.erro.set(extrairMensagemErro(err, 'Erro ao carregar lista de usuários.'));
      }
    });
  }

  ehProprioUsuario(u: UsuarioResponse): boolean {
    return u.id === this.authService.usuario()?.id;
  }

  criarUsuario(): void {
    if (this.novoUsuarioForm.invalid) {
      this.novoUsuarioForm.markAllAsTouched();
      return;
    }

    this.salvandoNovo.set(true);
    this.erro.set(null);
    this.sucesso.set(null);

    const raw = this.novoUsuarioForm.getRawValue();
    this.usuarioService.criarPorAdmin({
      nome: raw.nome.trim(),
      email: raw.email.trim().toLowerCase(),
      senha: raw.senha,
      perfil: raw.perfil
    }).subscribe({
      next: (criado) => {
        this.salvandoNovo.set(false);
        this.sucesso.set(`Usuário "${criado.nome}" (${this.perfilLabels[criado.perfil]}) criado com sucesso.`);
        this.novoUsuarioForm.reset({ nome: '', email: '', senha: '', perfil: 'MEMBRO' });
        this.carregarUsuarios();
      },
      error: (err) => {
        this.salvandoNovo.set(false);
        this.erro.set(extrairMensagemErro(err, 'Não foi possível cadastrar o usuário.'));
      }
    });
  }

  alterarPerfil(usuario: UsuarioResponse, novoPerfil: PerfilUsuario): void {
    if (usuario.perfil === novoPerfil) return;

    const confirmou = confirm(
      `Alterar o perfil de "${usuario.nome}" de ${this.perfilLabels[usuario.perfil]} para ${this.perfilLabels[novoPerfil]}?`
    );
    if (!confirmou) {
      this.carregarUsuarios();
      return;
    }

    this.processandoId.set(usuario.id);
    this.erro.set(null);
    this.sucesso.set(null);

    this.usuarioService.atualizarPerfil(usuario.id, novoPerfil).subscribe({
      next: (atualizado) => {
        this.processandoId.set(null);
        this.usuarios.update((lista) =>
          lista.map((u) => (u.id === atualizado.id ? atualizado : u))
        );
        this.sucesso.set(`Perfil de "${atualizado.nome}" atualizado para ${this.perfilLabels[atualizado.perfil]}.`);
      },
      error: (err) => {
        this.processandoId.set(null);
        this.erro.set(extrairMensagemErro(err, 'Não foi possível alterar o perfil.'));
        this.carregarUsuarios();
      }
    });
  }

  alternarStatus(usuario: UsuarioResponse): void {
    const novoStatus = !usuario.ativo;
    const acao = novoStatus ? 'reativar' : 'desativar';
    if (!confirm(`Tem certeza que deseja ${acao} a conta de "${usuario.nome}"?`)) {
      return;
    }

    this.processandoId.set(usuario.id);
    this.erro.set(null);
    this.sucesso.set(null);

    this.usuarioService.atualizarStatus(usuario.id, novoStatus).subscribe({
      next: (atualizado) => {
        this.processandoId.set(null);
        this.usuarios.update((lista) =>
          lista.map((u) => (u.id === atualizado.id ? atualizado : u))
        );
        this.sucesso.set(
          `Conta de "${atualizado.nome}" ${atualizado.ativo ? 'reativada' : 'desativada'} com sucesso.`
        );
      },
      error: (err) => {
        this.processandoId.set(null);
        this.erro.set(extrairMensagemErro(err, 'Não foi possível alterar o status do usuário.'));
      }
    });
  }

  abrirModalSenha(usuario: UsuarioResponse): void {
    this.usuarioRedefinirSenha.set(usuario);
    this.erroSenha.set(null);
    this.senhaForm.reset({ novaSenha: '' });
  }

  fecharModalSenha(): void {
    this.usuarioRedefinirSenha.set(null);
    this.erroSenha.set(null);
  }

  confirmarRedefinicaoSenha(): void {
    const alvo = this.usuarioRedefinirSenha();
    if (!alvo) return;
    if (this.senhaForm.invalid) {
      this.senhaForm.markAllAsTouched();
      return;
    }

    this.salvandoSenha.set(true);
    this.erroSenha.set(null);

    this.usuarioService.redefinirSenha(alvo.id, this.senhaForm.controls.novaSenha.value).subscribe({
      next: () => {
        this.salvandoSenha.set(false);
        this.fecharModalSenha();
        this.sucesso.set(`Senha de "${alvo.nome}" redefinida com sucesso.`);
      },
      error: (err) => {
        this.salvandoSenha.set(false);
        this.erroSenha.set(extrairMensagemErro(err, 'Não foi possível redefinir a senha.'));
      }
    });
  }
}

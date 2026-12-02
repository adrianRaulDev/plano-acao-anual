import { Component, EventEmitter, Input, Output } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { FiltroPeriodo, TipoPeriodo } from '../../../core/models/api.models';

interface OpcaoNumero {
  valor: number;
  label: string;
}

@Component({
  selector: 'app-filtro-periodo',
  standalone: true,
  imports: [FormsModule],
  template: `
    <div class="filtro-bar">
      <div class="filtro-item">
        <label for="filtro-ano">Ano</label>
        <select id="filtro-ano" [ngModel]="filtro.ano" (ngModelChange)="alterarAno($event)">
          @for (ano of anosDisponiveis; track ano) {
            <option [ngValue]="ano">{{ ano }}</option>
          }
        </select>
      </div>

      <div class="filtro-item">
        <label for="filtro-tipo">Recorte</label>
        <select id="filtro-tipo" [ngModel]="filtro.tipoPeriodo" (ngModelChange)="alterarTipo($event)">
          <option value="ANUAL">Anual (Ano inteiro)</option>
          <option value="SEMESTRE">Semestre</option>
          <option value="TRIMESTRE">Trimestre</option>
          <option value="BIMESTRE">Bimestre</option>
        </select>
      </div>

      @if (filtro.tipoPeriodo !== 'ANUAL') {
        <div class="filtro-item">
          <label for="filtro-numero">Período</label>
          <select id="filtro-numero" [ngModel]="filtro.numeroPeriodo" (ngModelChange)="alterarNumero($event)">
            @for (op of opcoesNumero; track op.valor) {
              <option [ngValue]="op.valor">{{ op.label }}</option>
            }
          </select>
        </div>
      }
    </div>
  `,
  styles: [`
    .filtro-bar {
      display: flex;
      flex-wrap: wrap;
      align-items: flex-end;
      gap: 12px;
    }
    .filtro-item {
      display: flex;
      flex-direction: column;
      gap: 4px;
      min-width: 140px;

      label {
        font-size: 11.5px;
        font-weight: 600;
        color: var(--text-muted);
        text-transform: uppercase;
        letter-spacing: 0.04em;
      }

      select {
        padding: 7px 10px;
        border: 1px solid var(--border-strong);
        border-radius: var(--radius-sm);
        background: var(--surface);
        color: var(--text);
        font-weight: 500;
      }
    }
  `]
})
export class FiltroPeriodoComponent {
  @Input({ required: true }) filtro!: FiltroPeriodo;
  @Output() filtroChange = new EventEmitter<FiltroPeriodo>();

  readonly anosDisponiveis: number[];

  constructor() {
    const anoAtual = new Date().getFullYear();
    this.anosDisponiveis = [anoAtual - 1, anoAtual, anoAtual + 1, anoAtual + 2];
  }

  get opcoesNumero(): OpcaoNumero[] {
    switch (this.filtro.tipoPeriodo) {
      case 'SEMESTRE':
        return [
          { valor: 1, label: '1º Semestre (Jan–Jun)' },
          { valor: 2, label: '2º Semestre (Jul–Dez)' }
        ];
      case 'TRIMESTRE':
        return [
          { valor: 1, label: '1º Trimestre (Jan–Mar)' },
          { valor: 2, label: '2º Trimestre (Abr–Jun)' },
          { valor: 3, label: '3º Trimestre (Jul–Set)' },
          { valor: 4, label: '4º Trimestre (Out–Dez)' }
        ];
      case 'BIMESTRE':
        return [
          { valor: 1, label: '1º Bimestre (Jan–Fev)' },
          { valor: 2, label: '2º Bimestre (Mar–Abr)' },
          { valor: 3, label: '3º Bimestre (Mai–Jun)' },
          { valor: 4, label: '4º Bimestre (Jul–Ago)' },
          { valor: 5, label: '5º Bimestre (Set–Out)' },
          { valor: 6, label: '6º Bimestre (Nov–Dez)' }
        ];
      default:
        return [];
    }
  }

  alterarAno(ano: number): void {
    this.filtroChange.emit({ ...this.filtro, ano: Number(ano) });
  }

  alterarTipo(tipoPeriodo: TipoPeriodo): void {
    const numeroPeriodo = tipoPeriodo === 'ANUAL' ? null : 1;
    this.filtroChange.emit({ ...this.filtro, tipoPeriodo, numeroPeriodo });
  }

  alterarNumero(numeroPeriodo: number): void {
    this.filtroChange.emit({ ...this.filtro, numeroPeriodo: Number(numeroPeriodo) });
  }
}

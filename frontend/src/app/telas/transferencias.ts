import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Conta, Transferencia, TransferenciaInput } from '../modelos';
import { ApiService, hoje, mensagemDeErro } from '../servicos/api.service';

/** Lançamento de transferências entre contas. */
@Component({
  selector: 'app-transferencias',
  imports: [FormsModule, CurrencyPipe, DatePipe],
  template: `
    <h2>Transferências entre contas</h2>
    <p class="mudo">A transferência tira o valor de uma conta e coloca na outra. O saldo geral não muda.</p>

    <form class="painel" (ngSubmit)="transferir()">
      <div class="linha-form">
        <label>De (origem)
          <select name="origem" [(ngModel)]="form.contaOrigemId" required>
            <option [ngValue]="null" disabled>Selecione…</option>
            @for (c of contas(); track c.id) {
              <option [ngValue]="c.id">{{ c.nome }} — {{ c.saldoAtual | currency }}</option>
            }
          </select>
        </label>
        <span class="seta">→</span>
        <label>Para (destino)
          <select name="destino" [(ngModel)]="form.contaDestinoId" required>
            <option [ngValue]="null" disabled>Selecione…</option>
            @for (c of contas(); track c.id) {
              <option [ngValue]="c.id" [disabled]="c.id === form.contaOrigemId">{{ c.nome }} — {{ c.saldoAtual | currency }}</option>
            }
          </select>
        </label>
      </div>
      <div class="linha-form">
        <label>Valor (R$) <input type="number" name="valor" [(ngModel)]="form.valor" min="0.01" step="0.01" required /></label>
        <label>Data <input type="date" name="data" [(ngModel)]="form.data" required /></label>
        <label class="cresce">Descrição (opcional)
          <input name="descricao" [(ngModel)]="form.descricao" maxlength="120" placeholder="Ex.: guardar na poupança" />
        </label>
      </div>
      @if (erro()) { <p class="erro">{{ erro() }}</p> }
      @if (ok()) { <p class="ok">{{ ok() }}</p> }
      <button type="submit">Transferir</button>
    </form>

    <h3>Transferências feitas</h3>
    <table>
      <thead><tr><th>Data</th><th>Descrição</th><th>De</th><th>Para</th><th class="num">Valor</th><th></th></tr></thead>
      <tbody>
        @for (t of transferencias(); track t.id) {
          <tr>
            <td>{{ t.data | date: 'dd/MM/yyyy' }}</td>
            <td>{{ t.descricao }}</td>
            <td>{{ t.origem.nome }}</td>
            <td>{{ t.destino.nome }}</td>
            <td class="num">{{ t.valor | currency }}</td>
            <td class="acoes-linha"><button class="link perigo" (click)="excluir(t)">excluir</button></td>
          </tr>
        } @empty {
          <tr><td colspan="6" class="vazio">Nenhuma transferência ainda.</td></tr>
        }
      </tbody>
      @if (transferencias().length) {
        <tfoot><tr><td colspan="4">Total transferido</td><td class="num">{{ total() | currency }}</td><td></td></tr></tfoot>
      }
    </table>
  `,
})
export class Transferencias implements OnInit {
  private api = inject(ApiService);

  contas = signal<Conta[]>([]);
  transferencias = signal<Transferencia[]>([]);
  erro = signal('');
  ok = signal('');
  total = computed(() => this.transferencias().reduce((s, t) => s + t.valor, 0));

  form: TransferenciaInput = this.vazio();

  ngOnInit() {
    this.carregar();
  }

  carregar() {
    this.api.contas().subscribe((c) => this.contas.set(c));
    this.api.transferencias().subscribe({
      next: (t) => this.transferencias.set(t),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  transferir() {
    this.erro.set('');
    this.ok.set('');
    this.api.transferir(this.form).subscribe({
      next: (t) => {
        this.ok.set(`Transferido: ${t.origem.nome} → ${t.destino.nome}.`);
        this.form = this.vazio();
        this.carregar();
      },
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  excluir(t: Transferencia) {
    if (!confirm(`Excluir a transferência "${t.descricao}"? As duas transações dela serão removidas.`)) return;
    this.api.excluirTransferencia(t.id).subscribe({
      next: () => this.carregar(),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  private vazio(): TransferenciaInput {
    return { contaOrigemId: null, contaDestinoId: null, valor: null, data: hoje(), descricao: '' };
  }
}

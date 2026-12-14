import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Conta } from '../modelos';
import { ApiService, mensagemDeErro } from '../servicos/api.service';

/** Cadastro de contas (criar, editar, excluir). */
@Component({
  selector: 'app-contas',
  imports: [FormsModule, CurrencyPipe],
  template: `
    <div class="titulo">
      <h2>Contas</h2>
      <button (click)="novo()">+ Nova conta</button>
    </div>

    @if (form(); as f) {
      <form class="painel" (ngSubmit)="salvar()">
        <h3>{{ f.id ? 'Editar conta' : 'Nova conta' }}</h3>
        <div class="linha-form">
          <label class="cresce">Nome <input name="nome" [(ngModel)]="f.nome" maxlength="60" required placeholder="Ex.: Conta corrente" /></label>
          <label>Banco <input name="banco" [(ngModel)]="f.banco" maxlength="60" /></label>
        </div>
        <div class="linha-form">
          <label>Agência <input name="agencia" [(ngModel)]="f.agencia" maxlength="10" /></label>
          <label>Número <input name="numero" [(ngModel)]="f.numero" maxlength="20" /></label>
          <label>Saldo inicial (R$) <input type="number" name="saldoInicial" [(ngModel)]="f.saldoInicial" step="0.01" required /></label>
        </div>
        @if (erroForm()) { <p class="erro">{{ erroForm() }}</p> }
        <div class="acoes">
          <button type="submit">Salvar</button>
          <button type="button" class="secundario" (click)="form.set(null)">Cancelar</button>
        </div>
      </form>
    }

    @if (erro()) { <p class="erro">{{ erro() }}</p> }

    <table>
      <thead><tr><th>Nome</th><th>Banco</th><th>Agência / Número</th><th class="num">Saldo inicial</th><th class="num">Saldo atual</th><th></th></tr></thead>
      <tbody>
        @for (c of contas(); track c.id) {
          <tr>
            <td><strong>{{ c.nome }}</strong></td>
            <td>{{ c.banco || '—' }}</td>
            <td>{{ c.agencia || '—' }} / {{ c.numero || '—' }}</td>
            <td class="num">{{ c.saldoInicial | currency }}</td>
            <td class="num" [class.negativo]="(c.saldoAtual ?? 0) < 0"><strong>{{ c.saldoAtual | currency }}</strong></td>
            <td class="acoes-linha">
              <button class="link" (click)="editar(c)">editar</button>
              <button class="link perigo" (click)="excluir(c)">excluir</button>
            </td>
          </tr>
        } @empty {
          <tr><td colspan="6" class="vazio">Nenhuma conta cadastrada.</td></tr>
        }
      </tbody>
    </table>
  `,
})
export class Contas implements OnInit {
  private api = inject(ApiService);

  contas = signal<Conta[]>([]);
  form = signal<Partial<Conta> | null>(null);
  erro = signal('');
  erroForm = signal('');

  ngOnInit() {
    this.carregar();
  }

  carregar() {
    this.api.contas().subscribe({
      next: (c) => this.contas.set(c),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  novo() {
    this.erroForm.set('');
    this.form.set({ nome: '', banco: '', agencia: '', numero: '', saldoInicial: 0 });
  }

  editar(c: Conta) {
    this.erroForm.set('');
    this.form.set({ ...c });
  }

  salvar() {
    const f = this.form();
    if (!f) return;
    this.api.salvarConta(f).subscribe({
      next: () => { this.form.set(null); this.carregar(); },
      error: (e) => this.erroForm.set(mensagemDeErro(e)),
    });
  }

  excluir(c: Conta) {
    if (!confirm(`Excluir a conta "${c.nome}"?`)) return;
    this.erro.set('');
    this.api.excluirConta(c.id).subscribe({
      next: () => this.carregar(),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }
}

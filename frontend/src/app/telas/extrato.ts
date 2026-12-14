import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Conta, Extrato } from '../modelos';
import { ApiService, hoje, mensagemDeErro, primeiroDiaDoMes } from '../servicos/api.service';

/** Extrato de uma conta no período, como o do banco: saldo anterior, saldo linha a linha e saldo final. */
@Component({
  selector: 'app-extrato',
  imports: [FormsModule, CurrencyPipe, DatePipe],
  template: `
    <h2>Extrato</h2>
    <form class="filtros" (ngSubmit)="carregar()">
      <label>Conta
        <select name="conta" [(ngModel)]="contaId" (ngModelChange)="carregar()">
          @for (c of contas(); track c.id) { <option [ngValue]="c.id">{{ c.nome }}</option> }
        </select>
      </label>
      <label>De <input type="date" name="ini" [(ngModel)]="inicio" (change)="carregar()" /></label>
      <label>Até <input type="date" name="fim" [(ngModel)]="fim" (change)="carregar()" /></label>
    </form>

    @if (erro()) { <p class="erro">{{ erro() }}</p> }

    @if (extrato(); as ex) {
      <section class="destaques">
        <div class="destaque"><span>Saldo anterior</span><strong>{{ ex.saldoAnterior | currency }}</strong></div>
        <div class="destaque"><span>Entradas</span><strong class="positivo">{{ ex.totalEntradas | currency }}</strong></div>
        <div class="destaque"><span>Saídas</span><strong class="negativo">{{ ex.totalSaidas | currency }}</strong></div>
        <div class="destaque geral"><span>Saldo final</span>
          <strong [class.negativo]="ex.saldoFinal < 0">{{ ex.saldoFinal | currency }}</strong></div>
      </section>

      <table>
        <thead><tr><th>Data</th><th>Descrição</th><th>Categoria</th><th class="num">Valor</th><th class="num">Saldo</th></tr></thead>
        <tbody>
          <tr class="linha-saldo"><td></td><td colspan="3">Saldo anterior em {{ ex.inicio | date: 'dd/MM/yyyy' }}</td>
            <td class="num">{{ ex.saldoAnterior | currency }}</td></tr>
          @for (l of ex.lancamentos; track l.id) {
            <tr>
              <td>{{ l.data | date: 'dd/MM/yyyy' }}</td>
              <td>{{ l.descricao }} @if (l.transferenciaId) { <span class="etiqueta">transferência</span> }</td>
              <td>{{ l.categoria?.nome ?? '—' }}</td>
              <td class="num" [class.positivo]="l.tipo === 'ENTRADA'" [class.negativo]="l.tipo === 'SAIDA'">
                {{ l.tipo === 'SAIDA' ? '-' : '+' }}{{ l.valor | currency }}</td>
              <td class="num" [class.negativo]="l.saldo < 0">{{ l.saldo | currency }}</td>
            </tr>
          }
          <tr class="linha-saldo"><td></td><td colspan="3">Saldo em {{ ex.fim | date: 'dd/MM/yyyy' }}</td>
            <td class="num">{{ ex.saldoFinal | currency }}</td></tr>
        </tbody>
      </table>
    } @else if (contas().length === 0 && carregou()) {
      <p class="vazio">Cadastre uma conta para ver o extrato.</p>
    }
  `,
})
export class ExtratoTela implements OnInit {
  private api = inject(ApiService);

  contas = signal<Conta[]>([]);
  extrato = signal<Extrato | null>(null);
  erro = signal('');
  carregou = signal(false);

  contaId: number | null = null;
  inicio = primeiroDiaDoMes();
  fim = hoje();

  ngOnInit() {
    this.api.contas().subscribe({
      next: (c) => {
        this.contas.set(c);
        this.carregou.set(true);
        if (c.length) {
          this.contaId = c[0].id;
          this.carregar();
        }
      },
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  carregar() {
    if (!this.contaId) return;
    this.api.extrato(this.contaId, this.inicio, this.fim).subscribe({
      next: (ex) => { this.extrato.set(ex); this.erro.set(''); },
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }
}

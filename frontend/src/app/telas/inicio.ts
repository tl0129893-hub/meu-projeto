import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Resumo } from '../modelos';
import { ApiService, mensagemDeErro } from '../servicos/api.service';

/** Tela inicial: saldo de cada conta e saldo geral. */
@Component({
  selector: 'app-inicio',
  imports: [CurrencyPipe, DatePipe, RouterLink],
  template: `
    <h2>Início</h2>
    @if (erro()) { <p class="erro">{{ erro() }}</p> }

    @if (resumo(); as r) {
      <section class="destaques">
        <div class="destaque geral">
          <span>Saldo geral</span>
          <strong [class.negativo]="r.saldoGeral < 0">{{ r.saldoGeral | currency }}</strong>
          <small>soma de {{ r.contas.length }} conta(s)</small>
        </div>
        <div class="destaque">
          <span>Entradas em {{ r.inicioMes | date: 'MMMM' }}</span>
          <strong class="positivo">{{ r.entradasMes | currency }}</strong>
          <small>sem contar transferências</small>
        </div>
        <div class="destaque">
          <span>Saídas em {{ r.inicioMes | date: 'MMMM' }}</span>
          <strong class="negativo">{{ r.saidasMes | currency }}</strong>
          <small>sem contar transferências</small>
        </div>
      </section>

      <h3>Saldo por conta</h3>
      @if (r.contas.length === 0) {
        <p class="vazio">Nenhuma conta ainda. <a routerLink="/contas">Cadastre a primeira conta</a>.</p>
      }
      <section class="contas-grade">
        @for (c of r.contas; track c.id) {
          <a class="conta-cartao" routerLink="/transacoes" [queryParams]="{ contaId: c.id }">
            <span class="nome">{{ c.nome }}</span>
            <span class="banco">{{ c.banco || '—' }} {{ c.agencia ? '· ag. ' + c.agencia : '' }} {{ c.numero ? '· ' + c.numero : '' }}</span>
            <strong [class.negativo]="(c.saldoAtual ?? 0) < 0">{{ c.saldoAtual | currency }}</strong>
          </a>
        }
      </section>

      <div class="acoes">
        <a class="botao" routerLink="/transacoes" [queryParams]="{ novo: 1 }">+ Nova transação</a>
        <a class="botao secundario" routerLink="/transferencias">⇄ Transferir entre contas</a>
        <a class="botao secundario" routerLink="/extrato">Ver extrato</a>
      </div>
    } @else if (!erro()) {
      <p>Carregando…</p>
    }
  `,
})
export class Inicio implements OnInit {
  private api = inject(ApiService);
  resumo = signal<Resumo | null>(null);
  erro = signal('');

  ngOnInit() {
    this.api.resumo().subscribe({
      next: (r) => this.resumo.set(r),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }
}

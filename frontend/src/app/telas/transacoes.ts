import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { Categoria, Conta, FiltroTransacoes, Transacao, TransacaoInput } from '../modelos';
import { ApiService, hoje, mensagemDeErro, primeiroDiaDoMes } from '../servicos/api.service';

/** Lançamento de transações e listagem filtrada por conta, categoria, tipo e período. */
@Component({
  selector: 'app-transacoes',
  imports: [FormsModule, CurrencyPipe, DatePipe, RouterLink],
  template: `
    <div class="titulo">
      <h2>Transações</h2>
      <button (click)="novo()">+ Nova transação</button>
    </div>

    @if (form(); as f) {
      <form class="painel" (ngSubmit)="salvar()">
        <h3>{{ editandoId() ? 'Editar transação' : 'Nova transação' }}</h3>
        <div class="linha-form">
          <label>Tipo
            <select name="tipo" [(ngModel)]="f.tipo">
              <option value="SAIDA">Saída (despesa)</option>
              <option value="ENTRADA">Entrada (receita)</option>
            </select>
          </label>
          <label>Data <input type="date" name="data" [(ngModel)]="f.data" required /></label>
          <label>Valor (R$) <input type="number" name="valor" [(ngModel)]="f.valor" min="0.01" step="0.01" required /></label>
        </div>
        <label>Descrição <input name="descricao" [(ngModel)]="f.descricao" maxlength="120" required /></label>
        <div class="linha-form">
          <label>Conta
            <select name="conta" [(ngModel)]="f.contaId" required>
              <option [ngValue]="null" disabled>Selecione…</option>
              @for (c of contas(); track c.id) { <option [ngValue]="c.id">{{ c.nome }}</option> }
            </select>
          </label>
          <label>Categoria
            <select name="categoria" [(ngModel)]="f.categoriaId">
              <option [ngValue]="null">Sem categoria</option>
              @for (c of categorias(); track c.id) { <option [ngValue]="c.id">{{ c.nome }}</option> }
            </select>
          </label>
        </div>
        @if (erroForm()) { <p class="erro">{{ erroForm() }}</p> }
        <div class="acoes">
          <button type="submit">Salvar</button>
          <button type="button" class="secundario" (click)="form.set(null)">Cancelar</button>
        </div>
      </form>
    }

    <form class="filtros" (ngSubmit)="carregar()">
      <label>Conta
        <select name="fConta" [(ngModel)]="filtro.contaId" (ngModelChange)="carregar()">
          <option [ngValue]="null">Todas</option>
          @for (c of contas(); track c.id) { <option [ngValue]="c.id">{{ c.nome }}</option> }
        </select>
      </label>
      <label>Categoria
        <select name="fCategoria" [(ngModel)]="filtro.categoriaId" (ngModelChange)="carregar()">
          <option [ngValue]="null">Todas</option>
          @for (c of categorias(); track c.id) { <option [ngValue]="c.id">{{ c.nome }}</option> }
        </select>
      </label>
      <label>Tipo
        <select name="fTipo" [(ngModel)]="filtro.tipo" (ngModelChange)="carregar()">
          <option [ngValue]="null">Todos</option>
          <option value="ENTRADA">Entradas</option>
          <option value="SAIDA">Saídas</option>
        </select>
      </label>
      <label>De <input type="date" name="fIni" [(ngModel)]="filtro.inicio" (change)="carregar()" /></label>
      <label>Até <input type="date" name="fFim" [(ngModel)]="filtro.fim" (change)="carregar()" /></label>
      <button type="button" class="secundario" (click)="limparFiltros()">Limpar</button>
    </form>

    @if (erro()) { <p class="erro">{{ erro() }}</p> }

    <div class="totais">
      <span>{{ transacoes().length }} transação(ões)</span>
      <span class="positivo">Entradas: {{ totais().entradas | currency }}</span>
      <span class="negativo">Saídas: {{ totais().saidas | currency }}</span>
      <span>Resultado: <strong [class.negativo]="totais().resultado < 0">{{ totais().resultado | currency }}</strong></span>
    </div>

    <table>
      <thead>
        <tr><th>Data</th><th>Descrição</th><th>Conta</th><th>Categoria</th><th class="num">Valor</th><th></th></tr>
      </thead>
      <tbody>
        @for (t of transacoes(); track t.id) {
          <tr>
            <td>{{ t.data | date: 'dd/MM/yyyy' }}</td>
            <td>
              {{ t.descricao }}
              @if (t.transferenciaId) { <span class="etiqueta">transferência</span> }
            </td>
            <td>{{ t.conta.nome }}</td>
            <td>
              @if (t.categoria; as c) { <span class="bolinha" [style.background]="c.cor || '#999'"></span>{{ c.nome }} }
              @else { <span class="mudo">—</span> }
            </td>
            <td class="num" [class.positivo]="t.tipo === 'ENTRADA'" [class.negativo]="t.tipo === 'SAIDA'">
              {{ t.tipo === 'SAIDA' ? '-' : '+' }}{{ t.valor | currency }}
            </td>
            <td class="acoes-linha">
              @if (t.transferenciaId) {
                <a routerLink="/transferencias" title="Transferências são gerenciadas na tela de transferências">ver</a>
              } @else {
                <button class="link" (click)="editar(t)">editar</button>
              }
              <button class="link perigo" (click)="excluir(t)">excluir</button>
            </td>
          </tr>
        } @empty {
          <tr><td colspan="6" class="vazio">Nenhuma transação com esses filtros.</td></tr>
        }
      </tbody>
    </table>
  `,
})
export class Transacoes implements OnInit {
  private api = inject(ApiService);
  private rota = inject(ActivatedRoute);

  contas = signal<Conta[]>([]);
  categorias = signal<Categoria[]>([]);
  transacoes = signal<Transacao[]>([]);
  erro = signal('');

  form = signal<TransacaoInput | null>(null);
  editandoId = signal<number | null>(null);
  erroForm = signal('');

  filtro: FiltroTransacoes = { contaId: null, categoriaId: null, tipo: null, inicio: primeiroDiaDoMes(), fim: null };

  totais = computed(() => {
    let entradas = 0, saidas = 0;
    for (const t of this.transacoes()) {
      if (t.tipo === 'ENTRADA') entradas += t.valor; else saidas += t.valor;
    }
    return { entradas, saidas, resultado: entradas - saidas };
  });

  ngOnInit() {
    const q = this.rota.snapshot.queryParamMap;
    // Vindo do início (conta) ou das categorias: já abre filtrado, com todo o histórico.
    if (q.get('contaId')) this.filtro.contaId = Number(q.get('contaId'));
    if (q.get('categoriaId')) this.filtro.categoriaId = Number(q.get('categoriaId'));
    if (this.filtro.contaId || this.filtro.categoriaId) this.filtro.inicio = null;
    forkJoin([this.api.contas(), this.api.categorias()]).subscribe({
      next: ([contas, categorias]) => {
        this.contas.set(contas);
        this.categorias.set(categorias);
        if (q.get('novo')) this.novo();
      },
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
    this.carregar();
  }

  carregar() {
    this.api.transacoes(this.filtro).subscribe({
      // A API devolve da mais antiga para a mais nova; na tela mostramos a mais nova primeiro.
      next: (lista) => { this.transacoes.set(lista.reverse()); this.erro.set(''); },
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  limparFiltros() {
    this.filtro = { contaId: null, categoriaId: null, tipo: null, inicio: null, fim: null };
    this.carregar();
  }

  novo() {
    this.editandoId.set(null);
    this.erroForm.set('');
    this.form.set({
      data: hoje(), descricao: '', valor: null, tipo: 'SAIDA',
      contaId: this.filtro.contaId ?? this.contas()[0]?.id ?? null,
      categoriaId: this.filtro.categoriaId ?? null,
    });
  }

  editar(t: Transacao) {
    this.editandoId.set(t.id);
    this.erroForm.set('');
    this.form.set({
      data: t.data, descricao: t.descricao, valor: t.valor, tipo: t.tipo,
      contaId: t.conta.id, categoriaId: t.categoria?.id ?? null,
    });
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  salvar() {
    const f = this.form();
    if (!f) return;
    this.api.salvarTransacao(this.editandoId(), f).subscribe({
      next: () => { this.form.set(null); this.carregar(); },
      error: (e) => this.erroForm.set(mensagemDeErro(e)),
    });
  }

  excluir(t: Transacao) {
    const aviso = t.transferenciaId
      ? 'Esta transação faz parte de uma transferência. Excluir remove a transferência inteira (as duas contas). Continuar?'
      : `Excluir "${t.descricao}"?`;
    if (!confirm(aviso)) return;
    this.api.excluirTransacao(t.id).subscribe({
      next: () => this.carregar(),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }
}

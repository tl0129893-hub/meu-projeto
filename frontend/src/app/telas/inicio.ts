import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Icone } from '../componentes/icone';
import { Resumo } from '../modelos';
import { ApiService, hoje, mensagemDeErro } from '../servicos/api.service';
import { AuthService } from '../servicos/auth.service';

const MESES = ['Janeiro', 'Fevereiro', 'Março', 'Abril', 'Maio', 'Junho',
  'Julho', 'Agosto', 'Setembro', 'Outubro', 'Novembro', 'Dezembro'];

/** "2026-12" -> "Dezembro" (ou "Dezembro de 2025" se não for o ano atual). */
function nomeDoMes(mes: string, comAno = false): string {
  const [ano, m] = mes.split('-').map(Number);
  const nome = MESES[m - 1];
  return comAno || ano !== new Date().getFullYear() ? `${nome} de ${ano}` : nome;
}

/** Variação percentual de "anterior" para "atual"; null quando não dá para comparar. */
function variacao(atual: number, anterior: number): number | null {
  if (!anterior) return null;
  return Math.round(((atual - anterior) / Math.abs(anterior)) * 100);
}

/** Tela inicial: saldo geral, entradas e saídas do mês, saldo por conta e resumo mensal. */
@Component({
  selector: 'app-inicio',
  imports: [CurrencyPipe, FormsModule, RouterLink, Icone],
  template: `
    <header class="pagina-topo">
      <div>
        <h1>Olá, {{ primeiroNome() }}!</h1>
        <p class="subtitulo">Aqui está um resumo das suas finanças.</p>
      </div>
      <label class="seletor-mes">
        <app-icone nome="calendario" [tamanho]="18" />
        <select [ngModel]="mes()" (ngModelChange)="trocarMes($event)" aria-label="Mês do resumo">
          @for (m of opcoesMes; track m.valor) { <option [value]="m.valor">{{ m.texto }}</option> }
        </select>
        <app-icone nome="seta-baixo" [tamanho]="16" />
      </label>
    </header>

    @if (erro()) { <p class="erro">{{ erro() }}</p> }

    @if (resumo(); as r) {
      <section class="indicadores">
        <div class="indicador escuro">
          <span class="indicador-icone ouro"><app-icone nome="carteira" [tamanho]="28" [traco]="2" /></span>
          <div>
            <span class="indicador-rotulo">{{ ehMesAtual() ? 'Saldo geral' : 'Saldo geral no fim de ' + nomeMes() }}</span>
            <strong class="indicador-valor">{{ (ehMesAtual() ? r.saldoGeral : r.saldoGeralFimMes) | currency }}</strong>
            @if (variacaoSaldo() !== null) {
              <span class="indicador-variacao">
                <app-icone [nome]="variacaoSaldo()! >= 0 ? 'para-cima' : 'para-baixo'" [tamanho]="14" />
                {{ variacaoSaldo()! >= 0 ? '+' : '' }}{{ variacaoSaldo() }}% em relação ao mês passado
              </span>
            }
          </div>
        </div>

        <div class="indicador verde">
          <span class="indicador-icone circulo-verde"><app-icone nome="para-cima" [tamanho]="22" [traco]="2.4" /></span>
          <div>
            <span class="indicador-rotulo">Entradas em {{ nomeMes() }}</span>
            <strong class="indicador-valor">{{ r.entradasMes | currency }}</strong>
            @if (variacaoEntradas() !== null) {
              <span class="indicador-variacao" [class.bom]="variacaoEntradas()! >= 0" [class.ruim]="variacaoEntradas()! < 0">
                <app-icone [nome]="variacaoEntradas()! >= 0 ? 'para-cima' : 'para-baixo'" [tamanho]="14" />
                {{ variacaoEntradas()! >= 0 ? '+' : '' }}{{ variacaoEntradas() }}% vs. mês anterior
              </span>
            }
          </div>
        </div>

        <div class="indicador vermelho">
          <span class="indicador-icone circulo-vermelho"><app-icone nome="para-baixo" [tamanho]="22" [traco]="2.4" /></span>
          <div>
            <span class="indicador-rotulo">Saídas em {{ nomeMes() }}</span>
            <strong class="indicador-valor">{{ r.saidasMes | currency }}</strong>
            @if (variacaoSaidas() !== null) {
              <!-- Para saídas, gastar mais é ruim (vermelho) e gastar menos é bom (verde) -->
              <span class="indicador-variacao" [class.ruim]="variacaoSaidas()! > 0" [class.bom]="variacaoSaidas()! <= 0">
                <app-icone [nome]="variacaoSaidas()! > 0 ? 'para-cima' : 'para-baixo'" [tamanho]="14" />
                {{ variacaoSaidas()! > 0 ? '+' : '' }}{{ variacaoSaidas() }}% vs. mês anterior
              </span>
            }
          </div>
        </div>
      </section>

      <h2 class="secao-titulo"><app-icone nome="barras" [tamanho]="22" [traco]="2.6" /> Saldo por conta</h2>
      @if (r.contas.length === 0) {
        <p class="vazio-cartao">Nenhuma conta ainda. <a routerLink="/contas">Cadastre a primeira conta</a>.</p>
      }
      <section class="contas-grade">
        @for (c of r.contas; track c.id; let i = $index) {
          <a class="conta-cartao" routerLink="/transacoes" [queryParams]="{ contaId: c.id }" [attr.aria-label]="'Ver transações de ' + c.nome">
            <span class="conta-icone"><app-icone [nome]="i % 2 === 0 ? 'banco' : 'cartao'" [tamanho]="30" /></span>
            <span class="conta-info">
              <span class="conta-nome">{{ c.nome }}</span>
              <span class="conta-detalhe">
                @for (parte of detalheConta(c); track $index; let ultimo = $last) {
                  <span class="nowrap">{{ parte }}</span>@if (!ultimo) { • }
                }
              </span>
              <strong class="conta-saldo" [class.negativo]="(c.saldoAtual ?? 0) < 0">{{ c.saldoAtual | currency }}</strong>
            </span>
            <app-icone nome="seta-direita" [tamanho]="20" />
          </a>
        }
      </section>

      <h2 class="secao-titulo"><app-icone nome="pizza" [tamanho]="22" /> Resumo mensal</h2>
      <section class="resumo-mensal">
        <div class="grafico-cartao">
          <div class="grafico" role="img" [attr.aria-label]="descricaoGrafico()">
            @for (m of barras(); track m.mes) {
              <div class="grafico-mes">
                <div class="grafico-barras">
                  <span class="barra entrada" [style.height.%]="m.alturaEntradas" [title]="'Entradas: ' + (m.entradas | currency)"></span>
                  <span class="barra saida" [style.height.%]="m.alturaSaidas" [title]="'Saídas: ' + (m.saidas | currency)"></span>
                </div>
                <span class="grafico-rotulo" [class.atual]="m.mes === r.mes">{{ m.rotulo }}</span>
              </div>
            }
          </div>
        </div>
        <div class="legenda-cartao">
          <span><i class="ponto entrada"></i> Entradas</span>
          <span><i class="ponto saida"></i> Saídas</span>
        </div>
        <div class="dica-cartao">
          <app-icone nome="tendencia" [tamanho]="34" [traco]="1.6" />
          <h3>Mantenha suas finanças sempre no controle!</h3>
          <p>Organize, acompanhe e planeje melhor seu dinheiro.</p>
          <a class="botao-pilula" routerLink="/transacoes" [queryParams]="{ novo: 1 }">Nova transação <app-icone nome="mais" [tamanho]="16" [traco]="2.4" /></a>
        </div>
      </section>
    } @else if (!erro()) {
      <p class="carregando">Carregando…</p>
    }
  `,
})
export class Inicio implements OnInit {
  private api = inject(ApiService);
  private auth = inject(AuthService);

  resumo = signal<Resumo | null>(null);
  erro = signal('');
  mes = signal(hoje().slice(0, 7));

  /** Os últimos 12 meses para o seletor. */
  opcoesMes = Array.from({ length: 12 }, (_, i) => {
    const d = new Date();
    d.setDate(1);
    d.setMonth(d.getMonth() - i);
    const valor = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`;
    return { valor, texto: nomeDoMes(valor) };
  });

  primeiroNome = computed(() => (this.auth.usuario()?.nome ?? '').split(' ')[0] || 'Usuário');
  ehMesAtual = computed(() => this.mes() === hoje().slice(0, 7));
  nomeMes = computed(() => nomeDoMes(this.mes()));

  variacaoSaldo = computed(() => {
    const r = this.resumo();
    return r ? variacao(r.saldoGeralFimMes, r.saldoGeralInicioMes) : null;
  });
  variacaoEntradas = computed(() => {
    const r = this.resumo();
    return r ? variacao(r.entradasMes, r.entradasMesAnterior) : null;
  });
  variacaoSaidas = computed(() => {
    const r = this.resumo();
    return r ? variacao(r.saidasMes, r.saidasMesAnterior) : null;
  });

  /** Altura de cada barra em % da maior entrada/saída dos 6 meses. */
  barras = computed(() => {
    const h = this.resumo()?.historico ?? [];
    const maior = Math.max(1, ...h.flatMap((m) => [m.entradas, m.saidas]));
    return h.map((m) => ({
      ...m,
      rotulo: MESES[Number(m.mes.slice(5)) - 1].slice(0, 3),
      alturaEntradas: (m.entradas / maior) * 100,
      alturaSaidas: (m.saidas / maior) * 100,
    }));
  });

  descricaoGrafico = computed(() =>
    'Entradas e saídas dos últimos 6 meses: ' +
    this.barras().map((m) => `${nomeDoMes(m.mes, true)}, entradas ${m.entradas.toFixed(2)}, saídas ${m.saidas.toFixed(2)}`).join('; '),
  );

  ngOnInit() {
    this.carregar();
  }

  trocarMes(mes: string) {
    this.mes.set(mes);
    this.carregar();
  }

  detalheConta(c: { banco?: string | null; agencia?: string | null; numero?: string | null }) {
    const partes = [c.banco, c.agencia ? 'ag. ' + c.agencia : null, c.numero].filter((p): p is string => !!p);
    return partes.length ? partes : ['Sem dados do banco'];
  }

  private carregar() {
    this.api.resumo(this.mes()).subscribe({
      next: (r) => { this.resumo.set(r); this.erro.set(''); },
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }
}

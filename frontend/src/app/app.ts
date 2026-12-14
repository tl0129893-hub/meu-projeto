import { Component, inject, signal } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { Icone } from './componentes/icone';
import { Logo, Marca } from './componentes/logo';
import { AuthService } from './servicos/auth.service';

/** Layout: menu lateral azul-marinho (quando logado) + a tela da rota atual. */
@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, Icone, Logo, Marca],
  template: `
    @if (auth.usuario(); as u) {
      <div class="layout">
        <aside class="lateral">
          <a class="lateral-marca" routerLink="/inicio">
            <app-logo [altura]="64" variante="dourado" />
            <app-marca [tamanho]="22" />
          </a>
          <nav>
            @for (item of menu; track item.rota) {
              <a [routerLink]="item.rota" routerLinkActive="ativo">
                <app-icone [nome]="item.icone" [tamanho]="20" />
                <span>{{ item.texto }}</span>
              </a>
            }
          </nav>
          <div class="lateral-usuario">
            <button class="usuario-botao" (click)="menuAberto.set(!menuAberto())" [attr.aria-expanded]="menuAberto()">
              <span class="avatar"><app-icone nome="usuario" [tamanho]="18" /></span>
              <span class="usuario-nome">{{ u.nome }}</span>
              <app-icone nome="seta-baixo" [tamanho]="16" />
            </button>
            @if (menuAberto()) {
              <div class="usuario-menu">
                <span class="usuario-email">{{ u.email }}</span>
                <button (click)="menuAberto.set(false); auth.sair()"><app-icone nome="sair" [tamanho]="18" /> Sair</button>
              </div>
            }
          </div>
        </aside>
        <main class="conteudo">
          <div class="onda" aria-hidden="true"></div>
          <router-outlet />
        </main>
      </div>
    } @else {
      <router-outlet />
    }
  `,
})
export class App {
  protected auth = inject(AuthService);
  protected menuAberto = signal(false);
  protected menu = [
    { rota: '/inicio', texto: 'Início', icone: 'casa' },
    { rota: '/transacoes', texto: 'Transações', icone: 'transacoes' },
    { rota: '/transferencias', texto: 'Transferências', icone: 'transferencias' },
    { rota: '/extrato', texto: 'Extrato', icone: 'extrato' },
    { rota: '/contas', texto: 'Contas', icone: 'contas' },
    { rota: '/categorias', texto: 'Categorias', icone: 'categorias' },
  ];
}

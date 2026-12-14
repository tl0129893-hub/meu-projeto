import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from './servicos/auth.service';

/** Layout: barra de navegação (quando logado) + a tela da rota atual. */
@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    @if (auth.usuario(); as u) {
      <header class="topo">
        <a class="marca" routerLink="/inicio">💰 Meu Extrato</a>
        <nav>
          <a routerLink="/inicio" routerLinkActive="ativo">Início</a>
          <a routerLink="/transacoes" routerLinkActive="ativo">Transações</a>
          <a routerLink="/transferencias" routerLinkActive="ativo">Transferências</a>
          <a routerLink="/extrato" routerLinkActive="ativo">Extrato</a>
          <a routerLink="/contas" routerLinkActive="ativo">Contas</a>
          <a routerLink="/categorias" routerLinkActive="ativo">Categorias</a>
        </nav>
        <div class="usuario">
          <span title="{{ u.email }}">{{ u.nome }}</span>
          <button class="secundario" (click)="auth.sair()">Sair</button>
        </div>
      </header>
    }
    <main><router-outlet /></main>
  `,
})
export class App {
  protected auth = inject(AuthService);
}

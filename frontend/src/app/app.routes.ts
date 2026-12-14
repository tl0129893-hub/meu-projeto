import { Routes } from '@angular/router';
import { exigeLogin, somenteDeslogado } from './servicos/seguranca';

// Cada tela é carregada só quando é aberta (lazy loading).
export const routes: Routes = [
  { path: 'login', canActivate: [somenteDeslogado], loadComponent: () => import('./telas/login').then((m) => m.Login) },
  {
    path: '',
    canActivate: [exigeLogin],
    children: [
      { path: 'inicio', title: 'Início', loadComponent: () => import('./telas/inicio').then((m) => m.Inicio) },
      { path: 'transacoes', title: 'Transações', loadComponent: () => import('./telas/transacoes').then((m) => m.Transacoes) },
      { path: 'transferencias', title: 'Transferências', loadComponent: () => import('./telas/transferencias').then((m) => m.Transferencias) },
      { path: 'extrato', title: 'Extrato', loadComponent: () => import('./telas/extrato').then((m) => m.ExtratoTela) },
      { path: 'contas', title: 'Contas', loadComponent: () => import('./telas/contas').then((m) => m.Contas) },
      { path: 'categorias', title: 'Categorias', loadComponent: () => import('./telas/categorias').then((m) => m.Categorias) },
      { path: '', pathMatch: 'full', redirectTo: 'inicio' },
    ],
  },
  { path: '**', redirectTo: 'inicio' },
];

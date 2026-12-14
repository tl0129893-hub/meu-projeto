import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { ConfigLogin, Usuario } from '../modelos';

/**
 * Login e logout.
 * O backend devolve o JWT num cookie httpOnly: o Angular nunca vê o token.
 * Para saber se está logado, perguntamos ao backend (GET /api/auth/me).
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private http = inject(HttpClient);
  private router = inject(Router);

  /** Usuário logado, ou null. Os componentes reagem quando muda (signal). */
  readonly usuario = signal<Usuario | null>(null);
  private verificado = false;

  config() {
    return firstValueFrom(this.http.get<ConfigLogin>('/api/auth/config'));
  }

  /** Usado pelo guard das rotas: na primeira vez pergunta ao backend se o cookie ainda vale. */
  async estaLogado(): Promise<boolean> {
    if (!this.verificado) {
      this.verificado = true;
      try {
        this.usuario.set(await firstValueFrom(this.http.get<Usuario>('/api/auth/me')));
      } catch {
        this.usuario.set(null);
      }
    }
    return this.usuario() !== null;
  }

  async entrar(email: string, senha: string) {
    this.logado(await firstValueFrom(this.http.post<Usuario>('/api/auth/login', { email, senha })));
  }

  async cadastrar(nome: string, email: string, senha: string) {
    this.logado(await firstValueFrom(this.http.post<Usuario>('/api/auth/cadastro', { nome, email, senha })));
  }

  async entrarComGoogle(credential: string) {
    this.logado(await firstValueFrom(this.http.post<Usuario>('/api/auth/google', { credential })));
  }

  async entrarComoTeste() {
    this.logado(await firstValueFrom(this.http.post<Usuario>('/api/auth/teste', null)));
  }

  async sair() {
    try {
      await firstValueFrom(this.http.post('/api/auth/logout', null));
    } finally {
      this.sessaoEncerrada();
    }
  }

  /** Chamado também pelo interceptor quando a API responde 401. */
  sessaoEncerrada() {
    this.usuario.set(null);
    this.router.navigate(['/login']);
  }

  private logado(u: Usuario) {
    this.usuario.set(u);
    this.verificado = true;
    this.router.navigate(['/inicio']);
  }
}

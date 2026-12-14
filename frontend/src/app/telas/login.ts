import { Component, ElementRef, OnInit, inject, signal, viewChild } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { AuthService } from '../servicos/auth.service';
import { mensagemDeErro } from '../servicos/api.service';

declare const google: any; // biblioteca do botão "Fazer login com o Google" (carregada sob demanda)

@Component({
  selector: 'app-login',
  imports: [FormsModule],
  template: `
    <div class="login">
      <div class="cartao">
        <h1>💰 Meu Extrato</h1>
        <p class="sub">Gestão financeira: contas, categorias, transações e transferências.</p>

        <div class="abas">
          <button [class.ativa]="modo() === 'entrar'" (click)="modo.set('entrar'); erro.set('')">Entrar</button>
          <button [class.ativa]="modo() === 'cadastrar'" (click)="modo.set('cadastrar'); erro.set('')">Criar conta</button>
        </div>

        <form (ngSubmit)="enviar()">
          @if (modo() === 'cadastrar') {
            <label>Nome <input name="nome" [(ngModel)]="nome" required autocomplete="name" /></label>
          }
          <label>E-mail <input name="email" type="email" [(ngModel)]="email" required autocomplete="email" /></label>
          <label>Senha
            <input name="senha" type="password" [(ngModel)]="senha" required minlength="6"
                   [autocomplete]="modo() === 'entrar' ? 'current-password' : 'new-password'" />
          </label>
          @if (erro()) { <p class="erro">{{ erro() }}</p> }
          <button type="submit" [disabled]="carregando()">
            {{ modo() === 'entrar' ? 'Entrar' : 'Criar conta e entrar' }}
          </button>
        </form>

        @if (googleClientId() || loginTeste()) { <div class="ou">ou</div> }
        <div #botaoGoogle class="google"></div>
        @if (loginTeste()) {
          <button class="secundario largo" (click)="teste()" [disabled]="carregando()">Entrar como usuário de teste</button>
        }
      </div>
    </div>
  `,
})
export class Login implements OnInit {
  private auth = inject(AuthService);
  private botaoGoogle = viewChild.required<ElementRef<HTMLDivElement>>('botaoGoogle');

  modo = signal<'entrar' | 'cadastrar'>('entrar');
  erro = signal('');
  carregando = signal(false);
  googleClientId = signal<string | null>(null);
  loginTeste = signal(false);

  nome = '';
  email = '';
  senha = '';

  async ngOnInit() {
    try {
      const cfg = await this.auth.config();
      this.loginTeste.set(cfg.loginTeste);
      this.googleClientId.set(cfg.googleClientId);
      if (cfg.googleClientId) this.mostrarBotaoGoogle(cfg.googleClientId);
    } catch (e) {
      this.erro.set(mensagemDeErro(e));
    }
  }

  async enviar() {
    await this.executar(() =>
      this.modo() === 'entrar'
        ? this.auth.entrar(this.email, this.senha)
        : this.auth.cadastrar(this.nome, this.email, this.senha),
    );
  }

  teste() {
    return this.executar(() => this.auth.entrarComoTeste());
  }

  private async executar(acao: () => Promise<void>) {
    this.erro.set('');
    this.carregando.set(true);
    try {
      await acao();
    } catch (e) {
      this.erro.set(mensagemDeErro(e));
    } finally {
      this.carregando.set(false);
    }
  }

  /** Carrega o script do Google Identity Services e desenha o botão oficial. */
  private mostrarBotaoGoogle(clientId: string) {
    const desenhar = () => {
      google.accounts.id.initialize({
        client_id: clientId,
        callback: (r: { credential: string }) => this.executar(() => this.auth.entrarComGoogle(r.credential)),
      });
      google.accounts.id.renderButton(this.botaoGoogle().nativeElement, { theme: 'outline', size: 'large', locale: 'pt-BR' });
    };
    if (typeof google !== 'undefined') return desenhar();
    const script = document.createElement('script');
    script.src = 'https://accounts.google.com/gsi/client';
    script.async = true;
    script.onload = desenhar;
    document.head.appendChild(script);
  }
}

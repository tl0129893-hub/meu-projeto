import { Component, ElementRef, OnInit, inject, signal, viewChild } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Icone } from '../componentes/icone';
import { Logo, Marca } from '../componentes/logo';
import { AuthService } from '../servicos/auth.service';
import { mensagemDeErro } from '../servicos/api.service';

declare const google: any; // biblioteca do botão "Fazer login com o Google" (carregada sob demanda)

@Component({
  selector: 'app-login',
  imports: [FormsModule, Icone, Logo, Marca],
  template: `
    <div class="login-fundo">
      <div class="login-cartao">
        <!-- ondas decorativas (azul-marinho e dourado) -->
        <svg class="onda-topo" viewBox="0 0 200 120" preserveAspectRatio="none" aria-hidden="true">
          <path d="M60 0H200V120C170 70 150 40 110 32C85 27 70 15 60 0Z" fill="#142F4F" />
          <path d="M40 0C55 22 80 30 110 36C150 44 175 80 200 128" fill="none" stroke="#142F4F" stroke-width="1.2" opacity=".5" />
        </svg>
        <svg class="onda-base" viewBox="0 0 400 120" preserveAspectRatio="none" aria-hidden="true">
          <path d="M0 40C80 10 150 25 220 45C290 65 350 55 400 30V120H0Z" fill="#EBD3B0" />
          <path d="M0 70C90 40 160 55 230 72C300 89 355 82 400 60V120H0Z" fill="#142F4F" />
        </svg>

        <div class="login-conteudo">
          <div class="login-marca">
            <app-logo [altura]="104" variante="marinho" />
            <h1><app-marca [tamanho]="40" /></h1>
            <p>Controle suas finanças de forma simples e organizada.</p>
          </div>

          <div class="abas" role="tablist">
            <button role="tab" [class.ativa]="modo() === 'entrar'" [attr.aria-selected]="modo() === 'entrar'"
                    (click)="trocar('entrar')">Entrar</button>
            <button role="tab" [class.ativa]="modo() === 'cadastrar'" [attr.aria-selected]="modo() === 'cadastrar'"
                    (click)="trocar('cadastrar')">Criar conta</button>
          </div>

          <form (ngSubmit)="enviar()">
            @if (modo() === 'cadastrar') {
              <label class="campo">
                <app-icone nome="usuario" [tamanho]="20" />
                <input name="nome" [(ngModel)]="nome" required autocomplete="name" placeholder="Nome" aria-label="Nome" />
              </label>
            }
            <label class="campo">
              <app-icone nome="email" [tamanho]="20" />
              <input name="email" type="email" [(ngModel)]="email" required autocomplete="email" placeholder="E-mail" aria-label="E-mail" />
            </label>
            <label class="campo">
              <app-icone nome="cadeado" [tamanho]="20" />
              <input name="senha" type="password" [(ngModel)]="senha" required minlength="6" placeholder="Senha" aria-label="Senha"
                     [autocomplete]="modo() === 'entrar' ? 'current-password' : 'new-password'" />
            </label>
            @if (erro()) { <p class="erro">{{ erro() }}</p> }
            <button type="submit" class="botao-principal" [disabled]="carregando()">
              {{ modo() === 'entrar' ? 'Entrar' : 'Criar conta e entrar' }}
            </button>
          </form>

          @if (googleClientId() || loginTeste()) { <div class="ou"><span>ou</span></div> }
          <div #botaoGoogle class="google"></div>
          @if (loginTeste()) {
            <button class="botao-contorno" (click)="teste()" [disabled]="carregando()">
              <app-icone nome="usuario" [tamanho]="18" /> Entrar como usuário de teste
            </button>
          }
        </div>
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

  trocar(modo: 'entrar' | 'cadastrar') {
    this.modo.set(modo);
    this.erro.set('');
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

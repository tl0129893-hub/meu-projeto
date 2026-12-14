import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Categoria } from '../modelos';
import { ApiService, mensagemDeErro } from '../servicos/api.service';

/** Cadastro de categorias (criar, editar, excluir). */
@Component({
  selector: 'app-categorias',
  imports: [FormsModule, RouterLink],
  template: `
    <div class="titulo">
      <h2>Categorias</h2>
      <button (click)="novo()">+ Nova categoria</button>
    </div>

    @if (form(); as f) {
      <form class="painel" (ngSubmit)="salvar()">
        <h3>{{ f.id ? 'Editar categoria' : 'Nova categoria' }}</h3>
        <div class="linha-form">
          <label class="cresce">Nome <input name="nome" [(ngModel)]="f.nome" maxlength="60" required /></label>
          <label>Cor <input type="color" name="cor" [(ngModel)]="f.cor" /></label>
        </div>
        @if (erroForm()) { <p class="erro">{{ erroForm() }}</p> }
        <div class="acoes">
          <button type="submit">Salvar</button>
          <button type="button" class="secundario" (click)="form.set(null)">Cancelar</button>
        </div>
      </form>
    }

    @if (erro()) { <p class="erro">{{ erro() }}</p> }

    <table>
      <thead><tr><th>Categoria</th><th></th></tr></thead>
      <tbody>
        @for (c of categorias(); track c.id) {
          <tr>
            <td><span class="bolinha" [style.background]="c.cor || '#999'"></span>{{ c.nome }}</td>
            <td class="acoes-linha">
              <a routerLink="/transacoes" [queryParams]="{ categoriaId: c.id }">transações</a>
              <button class="link" (click)="editar(c)">editar</button>
              <button class="link perigo" (click)="excluir(c)">excluir</button>
            </td>
          </tr>
        } @empty {
          <tr><td colspan="2" class="vazio">Nenhuma categoria cadastrada.</td></tr>
        }
      </tbody>
    </table>
  `,
})
export class Categorias implements OnInit {
  private api = inject(ApiService);

  categorias = signal<Categoria[]>([]);
  form = signal<Partial<Categoria> | null>(null);
  erro = signal('');
  erroForm = signal('');

  ngOnInit() {
    this.carregar();
  }

  carregar() {
    this.api.categorias().subscribe({
      next: (c) => this.categorias.set(c),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }

  novo() {
    this.erroForm.set('');
    this.form.set({ nome: '', cor: '#1565c0' });
  }

  editar(c: Categoria) {
    this.erroForm.set('');
    this.form.set({ ...c, cor: c.cor || '#999999' });
  }

  salvar() {
    const f = this.form();
    if (!f) return;
    this.api.salvarCategoria(f).subscribe({
      next: () => { this.form.set(null); this.carregar(); },
      error: (e) => this.erroForm.set(mensagemDeErro(e)),
    });
  }

  excluir(c: Categoria) {
    if (!confirm(`Excluir a categoria "${c.nome}"?`)) return;
    this.erro.set('');
    this.api.excluirCategoria(c.id).subscribe({
      next: () => this.carregar(),
      error: (e) => this.erro.set(mensagemDeErro(e)),
    });
  }
}

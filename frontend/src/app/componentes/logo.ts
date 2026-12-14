import { Component, input } from '@angular/core';

let contador = 0;

/** Monograma geométrico ME; dourado no menu e marinho nas telas claras. */
@Component({
  selector: 'app-logo',
  template: `
    <svg [attr.height]="altura()" viewBox="0 0 120 120" role="img" aria-label="Monograma ME — MeuExtrato">
      <defs>
        <linearGradient [attr.id]="id" x1="0" y1="0" x2="1" y2="1">
          @if (variante() === 'dourado') {
            <stop offset="0" stop-color="#F0D4A5" />
            <stop offset="0.55" stop-color="#D9AD72" />
            <stop offset="1" stop-color="#B5843F" />
          } @else {
            <stop offset="0" stop-color="#294F75" />
            <stop offset="1" stop-color="#142F4F" />
          }
        </linearGradient>
      </defs>
      <!-- Monograma geométrico: o traço direito do M também forma a haste do E. -->
      <g [attr.stroke]="'url(#' + id + ')'" fill="none" stroke-width="7" stroke-linecap="round" stroke-linejoin="round">
        <path d="M14 99V22L49 61L84 22V99" />
        <path d="M84 61H108M84 80H103M84 99H108" />
      </g>
      <path d="M97 16L99.5 22.5L106 25L99.5 27.5L97 34L94.5 27.5L88 25L94.5 22.5Z"
            [attr.fill]="'url(#' + id + ')'" />
    </svg>
  `,
  styles: ':host { display: inline-flex; line-height: 0; }',
})
export class Logo {
  altura = input(64);
  variante = input<'dourado' | 'marinho'>('dourado');
  /** Id único do degradê: várias logos na mesma página não podem repetir o id. */
  protected id = `logo-grad-${++contador}`;
}

/** "MeuExtrato": "Meu" na cor do texto e "Extrato" em dourado. */
@Component({
  selector: 'app-marca',
  template: `<span class="marca-texto" [style.font-size.px]="tamanho()">Meu<span class="ouro">Extrato</span></span>`,
  styles: `
    .marca-texto { font-family: 'Poppins', sans-serif; font-weight: 600; letter-spacing: -0.01em; line-height: 1.1; }
    .ouro { color: var(--dourado-escuro, #C4934F); }
  `,
})
export class Marca {
  tamanho = input(24);
}

import { Component, input } from '@angular/core';

let contador = 0;

/**
 * Marca do Meu Extrato: monograma "ME" num oval, com uma estrela de 4 pontas.
 * variante "dourado" (para fundo azul-marinho) ou "marinho" (para fundo claro).
 */
@Component({
  selector: 'app-logo',
  template: `
    <svg [attr.height]="altura()" viewBox="0 0 100 150" role="img" aria-label="Meu Extrato">
      <defs>
        <linearGradient [attr.id]="id" x1="0" y1="0" x2="1" y2="1">
          @if (variante() === 'dourado') {
            <stop offset="0" stop-color="#EBCB94" />
            <stop offset="0.55" stop-color="#D9AD72" />
            <stop offset="1" stop-color="#A9773A" />
          } @else {
            <stop offset="0" stop-color="#1D3D63" />
            <stop offset="1" stop-color="#142F4F" />
          }
        </linearGradient>
      </defs>
      <rect x="5" y="4" width="90" height="142" rx="45" fill="none" [attr.stroke]="'url(#' + id + ')'" stroke-width="2.2" />
      <!-- letras altas e finas, como na marca: a fonte é esticada na vertical -->
      <g transform="scale(1 1.32)">
        <text x="48" y="64" text-anchor="middle" [attr.fill]="'url(#' + id + ')'"
              font-family="'Cormorant Garamond', Georgia, serif" font-size="60" font-weight="500">M</text>
        <text x="50" y="99" text-anchor="middle" [attr.fill]="'url(#' + id + ')'"
              font-family="'Cormorant Garamond', Georgia, serif" font-size="58" font-weight="500">E</text>
      </g>
      <path d="M79 47 80.5 52.5 86 54 80.5 55.5 79 61 77.5 55.5 72 54 77.5 52.5Z" [attr.fill]="'url(#' + id + ')'" />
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

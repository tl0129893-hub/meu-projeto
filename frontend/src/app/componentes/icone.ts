import { Component, computed, inject, input } from '@angular/core';
import { DomSanitizer } from '@angular/platform-browser';

/**
 * Ícones de traço (estilo "outline", 24×24) desenhados em SVG, sem biblioteca externa.
 * Uso: <app-icone nome="casa" [tamanho]="22" />
 */
const ICONES: Record<string, string> = {
  casa: '<path d="M3 10.5 12 3l9 7.5"/><path d="M5 9.5V20h14V9.5"/><path d="M10 20v-6h4v6"/>',
  transacoes: '<rect x="4" y="3" width="16" height="18" rx="2"/><path d="M8 8h8M8 12h8M8 16h5"/>',
  transferencias: '<path d="M8 3 4 7l4 4"/><path d="M4 7h16"/><path d="m16 21 4-4-4-4"/><path d="M20 17H4"/>',
  extrato: '<path d="M14 3H6a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V9z"/><path d="M14 3v6h6"/><path d="M8 13h8M8 17h8"/>',
  contas: '<rect x="2" y="5" width="20" height="14" rx="2"/><path d="M2 10h20"/>',
  cartao: '<rect x="2" y="5" width="20" height="14" rx="2"/><path d="M2 10h20M6 15h4"/>',
  categorias: '<path d="M12.6 2.6A2 2 0 0 0 11.2 2H4a2 2 0 0 0-2 2v7.2a2 2 0 0 0 .6 1.4l8.7 8.7a2.4 2.4 0 0 0 3.4 0l6.6-6.6a2.4 2.4 0 0 0 0-3.4z"/><circle cx="7.5" cy="7.5" r="1.5"/>',
  sair: '<path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/><path d="m16 17 5-5-5-5"/><path d="M21 12H9"/>',
  'seta-baixo': '<path d="m6 9 6 6 6-6"/>',
  'seta-direita': '<path d="m9 6 6 6-6 6"/>',
  email: '<rect x="2" y="4" width="20" height="16" rx="2"/><path d="m22 7-10 6L2 7"/>',
  cadeado: '<rect x="4" y="11" width="16" height="10" rx="2"/><path d="M8 11V7a4 4 0 0 1 8 0v4"/>',
  usuario: '<circle cx="12" cy="8" r="4"/><path d="M4 21a8 8 0 0 1 16 0"/>',
  carteira: '<path d="M19 7V5a2 2 0 0 0-2-2H5a2 2 0 0 0 0 4h14a1 1 0 0 1 1 1v4h-3a2 2 0 0 0 0 4h3v3a1 1 0 0 1-1 1H5a2 2 0 0 1-2-2V5"/>',
  'para-cima': '<path d="M12 19V5"/><path d="m5 12 7-7 7 7"/>',
  'para-baixo': '<path d="M12 5v14"/><path d="m19 12-7 7-7-7"/>',
  banco: '<path d="M3 21h18"/><path d="M4 10h16"/><path d="M6 10v8M10 10v8M14 10v8M18 10v8"/><path d="M12 3 3 8h18z"/>',
  calendario: '<rect x="3" y="4" width="18" height="18" rx="2"/><path d="M16 2v4M8 2v4M3 10h18"/>',
  barras: '<path d="M6 20v-6M12 20V8M18 20V4"/>',
  pizza: '<path d="M21 12A9 9 0 1 1 12 3v9z"/><path d="M15 3.5A9 9 0 0 1 20.5 9H15z"/>',
  tendencia: '<path d="m22 7-8.5 8.5-5-5L2 17"/><path d="M16 7h6v6"/>',
  mais: '<path d="M12 5v14M5 12h14"/>',
  escudo: '<path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/><path d="m9 12 2 2 4-4"/>',
};

@Component({
  selector: 'app-icone',
  template: `<svg [attr.width]="tamanho()" [attr.height]="tamanho()" viewBox="0 0 24 24" fill="none"
    stroke="currentColor" [attr.stroke-width]="traco()" stroke-linecap="round" stroke-linejoin="round"
    aria-hidden="true" [innerHTML]="svg()"></svg>`,
  styles: ':host { display: inline-flex; flex: none; line-height: 0; }',
})
export class Icone {
  private sanitizer = inject(DomSanitizer);
  nome = input.required<string>();
  tamanho = input(20);
  traco = input(1.8);
  // Os desenhos são constantes deste arquivo (nada vem do usuário), por isso é seguro liberá-los.
  svg = computed(() => this.sanitizer.bypassSecurityTrustHtml(ICONES[this.nome()] ?? ''));
}

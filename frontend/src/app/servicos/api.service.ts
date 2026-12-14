import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  Categoria, Conta, Extrato, FiltroTransacoes, Resumo, Transacao, TransacaoInput,
  Transferencia, TransferenciaInput,
} from '../modelos';

/**
 * Chamadas à API REST do Quarkus.
 * O JWT vai sozinho no cookie httpOnly: o navegador o envia em toda requisição
 * para o mesmo endereço, então aqui não há nenhum token para guardar ou enviar.
 */
@Injectable({ providedIn: 'root' })
export class ApiService {
  private http = inject(HttpClient);

  // ---- tela inicial
  resumo(mes?: string): Observable<Resumo> {
    return this.http.get<Resumo>('/api/resumo', { params: mes ? { mes } : {} });
  }

  // ---- contas
  contas(): Observable<Conta[]> {
    return this.http.get<Conta[]>('/api/contas');
  }
  salvarConta(c: Partial<Conta>): Observable<Conta> {
    return c.id ? this.http.put<Conta>(`/api/contas/${c.id}`, c) : this.http.post<Conta>('/api/contas', c);
  }
  excluirConta(id: number): Observable<void> {
    return this.http.delete<void>(`/api/contas/${id}`);
  }

  // ---- categorias
  categorias(): Observable<Categoria[]> {
    return this.http.get<Categoria[]>('/api/categorias');
  }
  salvarCategoria(c: Partial<Categoria>): Observable<Categoria> {
    return c.id
      ? this.http.put<Categoria>(`/api/categorias/${c.id}`, c)
      : this.http.post<Categoria>('/api/categorias', c);
  }
  excluirCategoria(id: number): Observable<void> {
    return this.http.delete<void>(`/api/categorias/${id}`);
  }

  // ---- transações (filtradas por conta, categoria, tipo e período)
  transacoes(filtro: FiltroTransacoes): Observable<Transacao[]> {
    let params = new HttpParams();
    for (const [chave, valor] of Object.entries(filtro)) {
      if (valor !== null && valor !== undefined && valor !== '') {
        params = params.set(chave, String(valor));
      }
    }
    return this.http.get<Transacao[]>('/api/transacoes', { params });
  }
  salvarTransacao(id: number | null, t: TransacaoInput): Observable<Transacao> {
    return id ? this.http.put<Transacao>(`/api/transacoes/${id}`, t) : this.http.post<Transacao>('/api/transacoes', t);
  }
  excluirTransacao(id: number): Observable<void> {
    return this.http.delete<void>(`/api/transacoes/${id}`);
  }

  // ---- transferências
  transferencias(): Observable<Transferencia[]> {
    return this.http.get<Transferencia[]>('/api/transferencias');
  }
  transferir(t: TransferenciaInput): Observable<Transferencia> {
    return this.http.post<Transferencia>('/api/transferencias', t);
  }
  excluirTransferencia(id: number): Observable<void> {
    return this.http.delete<void>(`/api/transferencias/${id}`);
  }

  // ---- extrato
  extrato(contaId: number, inicio: string, fim: string): Observable<Extrato> {
    return this.http.get<Extrato>('/api/extrato', { params: { contaId, inicio, fim } });
  }
}

/** Extrai a mensagem de erro que a API manda no formato {"mensagem": "..."}. */
export function mensagemDeErro(e: unknown): string {
  if (e instanceof HttpErrorResponse) {
    if (e.error?.mensagem) return e.error.mensagem;
    if (e.status === 0) return 'Não foi possível falar com o servidor. Ele está rodando?';
    return `Erro ${e.status}`;
  }
  return 'Erro inesperado.';
}

/** Data de hoje no formato yyyy-MM-dd (horário local). */
export function hoje(): string {
  const d = new Date();
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
}

export function primeiroDiaDoMes(): string {
  return hoje().slice(0, 8) + '01';
}

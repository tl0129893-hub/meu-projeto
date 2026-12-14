// Tipos que espelham o JSON da API Quarkus.

export interface Usuario {
  email: string;
  nome: string;
  foto: string | null;
}

export interface ConfigLogin {
  googleClientId: string | null;
  loginTeste: boolean;
}

export interface Conta {
  id: number;
  nome: string;
  banco?: string | null;
  agencia?: string | null;
  numero?: string | null;
  saldoInicial: number;
  saldoAtual?: number;
}

export interface Categoria {
  id: number;
  nome: string;
  cor?: string | null;
}

export type TipoTransacao = 'ENTRADA' | 'SAIDA';

export interface Transacao {
  id: number;
  data: string; // yyyy-MM-dd
  descricao: string;
  valor: number;
  tipo: TipoTransacao;
  conta: Conta;
  categoria: Categoria | null;
  transferenciaId: number | null;
}

export interface TransacaoInput {
  data: string;
  descricao: string;
  valor: number | null;
  tipo: TipoTransacao;
  contaId: number | null;
  categoriaId: number | null;
}

export interface Transferencia {
  id: number;
  data: string;
  descricao: string;
  valor: number;
  origem: Conta;
  destino: Conta;
}

export interface TransferenciaInput {
  contaOrigemId: number | null;
  contaDestinoId: number | null;
  valor: number | null;
  data: string;
  descricao: string;
}

export interface ResumoMes {
  mes: string; // yyyy-MM
  entradas: number;
  saidas: number;
}

export interface Resumo {
  contas: Conta[];
  saldoGeral: number;
  saldoGeralInicioMes: number;
  saldoGeralFimMes: number;
  mes: string; // yyyy-MM
  inicioMes: string;
  entradasMes: number;
  saidasMes: number;
  entradasMesAnterior: number;
  saidasMesAnterior: number;
  historico: ResumoMes[];
}

export interface LinhaExtrato {
  id: number;
  data: string;
  descricao: string;
  categoria: Categoria | null;
  tipo: TipoTransacao;
  valor: number;
  saldo: number;
  transferenciaId: number | null;
}

export interface Extrato {
  conta: Conta;
  inicio: string;
  fim: string;
  saldoAnterior: number;
  totalEntradas: number;
  totalSaidas: number;
  saldoFinal: number;
  lancamentos: LinhaExtrato[];
}

export interface FiltroTransacoes {
  contaId?: number | null;
  categoriaId?: number | null;
  tipo?: TipoTransacao | null;
  inicio?: string | null;
  fim?: string | null;
}

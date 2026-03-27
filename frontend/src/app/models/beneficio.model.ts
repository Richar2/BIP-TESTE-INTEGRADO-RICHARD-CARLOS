export interface Beneficio {
  id: number;
  nome: string;
  descricao: string;
  valor: number;
  ativo: boolean;
  version: number;
}

export interface BeneficioCreate {
  nome: string;
  descricao: string;
  valor: number;
  ativo: boolean;
}

export interface TransferenciaRequest {
  origemId: number;
  destinoId: number;
  valor: number;
  observacao?: string;
}

export interface TransferenciaResponse {
  id: number;
  origemId: number;
  origemNome: string;
  destinoId: number;
  destinoNome: string;
  valor: number;
  dataHora: string;
  status: string;
  observacao?: string;
}

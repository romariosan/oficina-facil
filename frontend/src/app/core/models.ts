export type StatusOs = 'ORCAMENTO' | 'APROVADO' | 'EM_SERVICO' | 'CONCLUIDO' | 'PAGO';
export type TipoItemOs = 'PECA' | 'SERVICO';

export interface Oficina {
  id: string;
  nome: string;
  email: string;
  telefoneWhatsapp?: string;
  cidade?: string;
  chavePix?: string;
  logoUrl?: string;
  plano: 'GRATIS' | 'PRO' | 'EQUIPE';
  planoExpiraEm?: string | null;
  limiteUsuarios?: number;
  limiteFotosPorOs?: number | null;
  logoNoPdf?: boolean;
  retornosLiberados?: boolean;
}

export interface AuthSession {
  token: string;
  oficina: Oficina;
}

export interface OtpPedido {
  validadeSegundos: number;
  reenviarEmSegundos: number;
  codigoSimulado?: string | null;
}

export interface Dashboard {
  osMesAtual: number;
  osAbertas: number;
  totalPendentePagamento: number;
  retornosVencendo: number;
  limiteGratisMes: number;
  osRestantesGratis: number;
  plano: string;
  diasParaVencerPlano?: number | null;
  mesAtual: string;
  faturadoMes: number;
  osPagasMes: number;
  ticketMedioMes: number;
}

export interface OsResumo {
  id: string;
  numeroOs: number;
  status: StatusOs;
  valorTotal: number;
  placa: string;
  modelo?: string;
  clienteNome: string;
  clienteWhatsapp: string;
  criadoEm: string;
  dataRetornoPrevisto?: string;
  lembreteEnviado: boolean;
}

export interface ItemOs {
  id?: string;
  tipo: TipoItemOs;
  descricao: string;
  quantidade: number;
  valorUnitario: number;
  subtotal?: number;
}

export interface OsDetalhe extends OsResumo {
  descricaoProblema?: string;
  motivoRetorno?: string;
  kmAtual?: number;
  itens: ItemOs[];
  fotos: { id: string; urlImagem: string; legenda?: string }[];
}

export interface VeiculoPlaca {
  veiculoId: string;
  placa: string;
  modelo?: string;
  kmAtual?: number;
  clienteId: string;
  clienteNome: string;
  clienteWhatsapp: string;
  historico: OsResumo[];
}

export interface ApiError {
  message: string;
  codigo?: string;
}
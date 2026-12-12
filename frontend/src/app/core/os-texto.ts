import { OsDetalhe, OsResumo } from './models';
import { formatarPlaca } from './placa.util';

export function moedaBr(valor: number): string {
  return valor.toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' });
}

export function formatarNomePessoa(valor: string): string {
  return valor
    .trim()
    .split(/\s+/)
    .filter(Boolean)
    .map((parte) => parte.charAt(0).toUpperCase() + parte.slice(1).toLowerCase())
    .join(' ');
}

export function textoOrcamentoWhatsapp(os: OsDetalhe, chavePix?: string | null): string {
  const nome = formatarNomePessoa(os.clienteNome);
  const itens = os.itens
    .map((i) => {
      const qtd = Number(i.quantidade);
      const prefixo = qtd !== 1 ? `${String(qtd).replace('.', ',')}× ` : '';
      return `• ${prefixo}${i.descricao} — ${moedaBr(i.subtotal ?? qtd * i.valorUnitario)}`;
    })
    .join('\n');
  const pix = chavePix?.trim()
    ? `\nPix: ${chavePix.trim()}\n`
    : '\n';
  return `Olá ${nome}! Segue o orçamento da OS #${os.numeroOs} (${formatarPlaca(os.placa)}${os.modelo ? ' · ' + os.modelo : ''}).

${itens}

Total: ${moedaBr(os.valorTotal)}
${pix}Qualquer dúvida, estamos por aqui.`;
}

export function textoRetornoWhatsapp(os: OsResumo): string {
  const nome = formatarNomePessoa(os.clienteNome);
  return `Olá ${nome}! Passando para lembrar da revisão do ${formatarPlaca(os.placa)}. Qualquer dia essa semana a gente encaixa.`;
}

import { Injectable } from '@angular/core';
// eslint-disable-next-line @typescript-eslint/no-explicit-any
import pdfMake from 'pdfmake/build/pdfmake';
// eslint-disable-next-line @typescript-eslint/no-explicit-any
import pdfFonts from 'pdfmake/build/vfs_fonts';
import { Oficina, OsDetalhe } from './models';
import { formatarPlaca } from './placa.util';
import { environment } from '../../environments/environment';

(pdfMake as any).vfs = (pdfFonts as any).pdfMake?.vfs ?? (pdfFonts as any).vfs;

@Injectable({ providedIn: 'root' })
export class PdfOsService {
  gerar(oficina: Oficina, os: OsDetalhe): void {
    void this.montar(oficina, os);
  }

  private async montar(oficina: Oficina, os: OsDetalhe) {
    let logo: string | undefined;
    if (oficina.plano !== 'GRATIS' && oficina.logoNoPdf !== false && oficina.logoUrl) {
      try {
        const resposta = await fetch(`${environment.apiUrl}${oficina.logoUrl}`);
        const blob = await resposta.blob();
        logo = await new Promise<string>((resolve) => {
          const reader = new FileReader();
          reader.onload = () => resolve(String(reader.result));
          reader.readAsDataURL(blob);
        });
      } catch {
        logo = undefined;
      }
    }
    const linhas = os.itens.map((i) => [
      i.tipo === 'PECA' ? 'Peça' : 'Serviço',
      i.descricao,
      String(i.quantidade),
      this.moeda(i.valorUnitario),
      this.moeda((i.subtotal ?? i.quantidade * i.valorUnitario)),
    ]);

    const doc = {
      pageMargins: [32, 40, 32, 48],
      content: [
        ...(logo ? [{ image: logo, width: 72, margin: [0, 0, 0, 8] }] : []),
        { text: oficina.nome, style: 'titulo' },
        { text: `OS #${os.numeroOs} · ${this.rotulo(os.status)}`, style: 'sub' },
        { text: `${os.clienteNome} · ${formatarPlaca(os.placa)} ${os.modelo ?? ''}`.trim(), margin: [0, 8, 0, 12] },
        os.descricaoProblema
          ? { text: `Problema: ${os.descricaoProblema}`, margin: [0, 0, 0, 12] }
          : {},
        {
          table: {
            widths: ['auto', '*', 'auto', 'auto', 'auto'],
            body: [
              ['Tipo', 'Descrição', 'Qtd', 'Unit.', 'Subtotal'],
              ...linhas,
            ],
          },
          layout: 'lightHorizontalLines',
        },
        { text: `Total: ${this.moeda(os.valorTotal)}`, style: 'total', margin: [0, 16, 0, 8] },
        oficina.chavePix
          ? {
              text: `Chave Pix (copie e pague): ${oficina.chavePix}`,
              style: 'pix',
              margin: [0, 12, 0, 0],
            }
          : { text: 'Solicite a chave Pix na oficina.', italics: true, margin: [0, 12, 0, 0] },
      ],
      styles: {
        titulo: { fontSize: 18, bold: true },
        sub: { fontSize: 10, color: '#555' },
        total: { fontSize: 14, bold: true },
        pix: { fontSize: 11, bold: true },
      },
    };

    const nome = `OS-${os.numeroOs}.pdf`;
    if (!environment.production && typeof window !== 'undefined') {
      (pdfMake as any).createPdf(doc).download(nome);
      return;
    }
    (pdfMake as any).createPdf(doc).download(nome);
  }

  private moeda(v: number): string {
    return v.toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' });
  }

  private rotulo(status: OsDetalhe['status']): string {
    const nomes: Record<OsDetalhe['status'], string> = {
      ORCAMENTO: 'Orçamento',
      APROVADO: 'Aprovado',
      EM_SERVICO: 'Em serviço',
      CONCLUIDO: 'Concluído',
      PAGO: 'Pago',
    };
    return nomes[status] ?? status;
  }
}
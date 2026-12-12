export function normalizarPlaca(valor: string): string {
  return valor.replace(/[^a-zA-Z0-9]/g, '').toUpperCase();
}

/** Máscara AAA-0000 (antiga) ou AAA-0A00 (Mercosul). */
export function formatarPlaca(valor: string): string {
  let limpo = '';
  for (const ch of normalizarPlaca(valor)) {
    const i = limpo.length;
    if (i >= 7) break;
    if (i < 3 && /[A-Z]/.test(ch)) limpo += ch;
    else if (i === 3 && /[0-9]/.test(ch)) limpo += ch;
    else if (i === 4 && /[A-Z0-9]/.test(ch)) limpo += ch;
    else if (i >= 5 && /[0-9]/.test(ch)) limpo += ch;
  }
  if (limpo.length <= 3) return limpo;
  return `${limpo.slice(0, 3)}-${limpo.slice(3)}`;
}

export function digitosWhatsapp(valor: string): string {
  let d = valor.replace(/\D/g, '');
  if (d.startsWith('55') && d.length > 11) {
    d = d.slice(2);
  }
  return d.slice(0, 11);
}

export function formatarWhatsapp(valor: string): string {
  const d = digitosWhatsapp(valor);
  if (d.length <= 2) return d;
  if (d.length <= 4) return `(${d.slice(0, 2)}) ${d.slice(2)}`;
  if (d.length <= 9) return `(${d.slice(0, 2)}) ${d.slice(2, 7)}-${d.slice(7)}`;
  return `(${d.slice(0, 2)}) ${d.slice(2, 7)}-${d.slice(7, 11)}`;
}
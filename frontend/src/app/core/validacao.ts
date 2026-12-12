import { AbstractControl, ValidationErrors, ValidatorFn, Validators } from '@angular/forms';
import { digitosWhatsapp, normalizarPlaca } from './placa.util';

export const LIMITE = {
  nome: 160,
  cidade: 120,
  email: 180,
  senhaMin: 6,
  senhaMax: 72,
  modelo: 120,
  item: 255,
  problema: 2000,
  motivo: 255,
  pix: 77,
  otp: 6,
  kmMax: 9_999_999,
  valorMax: 999_999.99,
  qtdMax: 9_999.99,
};

const NOME = /^[\p{L}\p{N}][\p{L}\p{N} .,'&/+-]{1,159}$/u;
const CIDADE = /^[\p{L}][\p{L} .'-]{1,119}$/u;
const MODELO = /^[\p{L}\p{N}][\p{L}\p{N} ./+-]{0,119}$/u;
const EMAIL = /^[A-Za-z0-9._%+\-]+@[A-Za-z0-9.\-]+\.[A-Za-z]{2,24}$/;
const OTP = /^\d{6}$/;
const UUID = /^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$/;
const EVP = /^[0-9a-fA-F]{32}$/;
const TEM_ALFA = /[\p{L}\p{N}]/u;

export function soDigitos(valor: string, max = 11): string {
  return (valor ?? '').replace(/\D/g, '').slice(0, max);
}

export function soAlfanumerico(valor: string, max: number): string {
  return (valor ?? '').replace(/[^\p{L}\p{N} .,'&/+\-]/gu, '').slice(0, max);
}

export function celularValido(valor: string): boolean {
  let d = (valor ?? '').replace(/\D/g, '');
  if (d.startsWith('55') && (d.length === 12 || d.length === 13)) d = d.slice(2);
  if (d.length === 10 && d.charAt(2) >= '6' && d.charAt(2) <= '9') {
    d = d.slice(0, 2) + '9' + d.slice(2);
  }
  if (d.length !== 11 || d.charAt(2) !== '9') return false;
  const ddd = Number(d.slice(0, 2));
  return ddd >= 11 && ddd <= 99;
}

export function placaValida(valor: string): boolean {
  const p = normalizarPlaca(valor);
  return /^[A-Z]{3}[0-9]{4}$/.test(p) || /^[A-Z]{3}[0-9][A-Z][0-9]{2}$/.test(p);
}

export function codigoOtpValido(valor: string): boolean {
  return OTP.test((valor ?? '').trim());
}

export function nomeValido(valor: string): boolean {
  const t = (valor ?? '').trim();
  return t.length >= 2 && t.length <= LIMITE.nome && NOME.test(t);
}

export function cidadeValida(valor: string): boolean {
  const t = (valor ?? '').trim();
  return !t || (t.length >= 2 && t.length <= LIMITE.cidade && CIDADE.test(t));
}

export function emailValido(valor: string): boolean {
  const t = (valor ?? '').trim();
  return t.length >= 6 && t.length <= LIMITE.email && EMAIL.test(t);
}

export function senhaValida(valor: string): boolean {
  const t = valor ?? '';
  return t.length >= LIMITE.senhaMin && t.length <= LIMITE.senhaMax;
}

export function modeloValido(valor: string): boolean {
  const t = (valor ?? '').trim();
  return !t || (t.length <= LIMITE.modelo && MODELO.test(t));
}

export function textoValido(valor: string, min: number, max: number): boolean {
  const t = (valor ?? '').trim();
  return t.length >= min && t.length <= max && TEM_ALFA.test(t);
}

export function chavePixValida(valor: string): boolean {
  const chave = (valor ?? '').trim();
  if (!chave) return true;
  if (chave.length > LIMITE.pix) return false;
  const digits = chave.replace(/\D/g, '');
  const soNumero = chave.replace(/[.\-/\s()]/g, '');
  if ((digits.length === 11 || digits.length === 14) && /^\d+$/.test(soNumero)) return true;
  if (celularValido(chave)) return true;
  if (chave.includes('@')) return emailValido(chave);
  return UUID.test(chave) || EVP.test(chave);
}

export function kmValido(valor: number | string | null | undefined): boolean {
  if (valor === null || valor === undefined || valor === '') return true;
  const n = Number(valor);
  return Number.isInteger(n) && n >= 0 && n <= LIMITE.kmMax;
}

export function dinheiroValido(valor: number | string | null | undefined): boolean {
  const n = Number(valor);
  return Number.isFinite(n) && n >= 0.01 && n <= LIMITE.valorMax;
}

export function fn(check: (v: string) => boolean): ValidatorFn {
  return (c: AbstractControl): ValidationErrors | null => {
    const v = c.value == null ? '' : String(c.value);
    if (!v.trim()) return null;
    return check(v) ? null : { formato: true };
  };
}

export const valNome = [Validators.required, Validators.minLength(2), Validators.maxLength(LIMITE.nome), fn(nomeValido)];
export const valCidade = [Validators.maxLength(LIMITE.cidade), fn(cidadeValida)];
export const valCelular = [Validators.required, fn(celularValido)];
export const valPlaca = [Validators.required, fn(placaValida)];
export const valModelo = [Validators.maxLength(LIMITE.modelo), fn(modeloValido)];
export const valEmail = [Validators.required, Validators.maxLength(LIMITE.email), fn(emailValido)];
export const valSenha = [Validators.required, Validators.minLength(LIMITE.senhaMin), Validators.maxLength(LIMITE.senhaMax)];
export const valItem = [Validators.required, Validators.minLength(2), Validators.maxLength(LIMITE.item)];
export const valValor = [Validators.required, Validators.min(0.01), Validators.max(LIMITE.valorMax)];
export const valQtd = [Validators.required, Validators.min(0.01), Validators.max(LIMITE.qtdMax)];
export const valKm = [Validators.min(0), Validators.max(LIMITE.kmMax), fn((v) => kmValido(v))];

export { digitosWhatsapp };

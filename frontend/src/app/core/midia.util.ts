import { environment } from '../../environments/environment';

/** A API grava caminho relativo (/api/media/...). O <img> precisa da URL completa. */
export function urlMidia(path?: string | null): string {
  if (!path) {
    return '';
  }
  if (/^https?:\/\//i.test(path) || path.startsWith('data:')) {
    return path;
  }
  const base = environment.apiUrl.replace(/\/$/, '');
  const rel = path.startsWith('/') ? path : `/${path}`;
  return `${base}${rel}`;
}

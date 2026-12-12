import 'zone.js';
import { platformBrowserDynamic } from '@angular/platform-browser-dynamic';
import { addIcons } from 'ionicons';
import { calendarOutline, closeOutline, homeOutline, personCircleOutline, searchOutline } from 'ionicons/icons';

import { AppModule } from './app/app.module';

addIcons({
  'home-outline': homeOutline,
  'calendar-outline': calendarOutline,
  'person-circle-outline': personCircleOutline,
  'search-outline': searchOutline,
  'close-outline': closeOutline,
});

/** Aplica o CSS do Ionic quando o Stencil não injeta o stylesheet. */
const cssNoHead = new Set<string>();

function garantirEstiloIonic(el: Element) {
  if (!el.tagName.toLowerCase().startsWith('ion-')) return;
  const ctor = (el as unknown as { constructor: { style?: { md?: string } } }).constructor;
  const css = ctor?.style?.md;
  if (!css) return;
  const tag = el.tagName.toLowerCase();
  try {
    if (css.startsWith('.') && !cssNoHead.has(tag)) {
      cssNoHead.add(tag);
      const style = document.createElement('style');
      style.textContent = css;
      document.head.appendChild(style);
    }
    const root = (el as HTMLElement).shadowRoot;
    if (!root || !css.includes(':host')) return;
    const atual = root.adoptedStyleSheets?.[0];
    if (atual && atual.cssRules.length > 0) return;
    const sheet = new CSSStyleSheet();
    sheet.replaceSync(css);
    root.adoptedStyleSheets = [sheet];
  } catch {
    /* o componente segue com o CSS global */
  }
}

function varrerEstilos() {
  document.querySelectorAll('ion-app *').forEach((el) => garantirEstiloIonic(el));
}

window.setTimeout(varrerEstilos, 50);
document.addEventListener('click', () => window.setTimeout(varrerEstilos, 60), true);

function ocultarSplashInicial(): void {
  const splash = document.getElementById('boot-splash');
  if (!splash) return;
  splash.classList.add('saindo');
  window.setTimeout(() => splash.remove(), 320);
}

platformBrowserDynamic().bootstrapModule(AppModule)
  .then(() => ocultarSplashInicial())
  .catch(err => console.log(err));

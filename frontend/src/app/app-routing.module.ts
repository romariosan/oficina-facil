import { NgModule } from '@angular/core';
import { PreloadAllModules, RouterModule, Routes } from '@angular/router';
import { authGuard } from './core/auth.guard';

const routes: Routes = [
  { path: 'login', loadChildren: () => import('./pages/login/login.module').then((m) => m.LoginPageModule) },
  { path: 'cadastro', loadChildren: () => import('./pages/cadastro/cadastro.module').then((m) => m.CadastroPageModule) },
  {
    path: 'nova-os',
    canActivate: [authGuard],
    loadChildren: () => import('./pages/nova-os/nova-os.module').then((m) => m.NovaOsPageModule),
  },
  {
    path: 'os/:id',
    canActivate: [authGuard],
    loadChildren: () => import('./pages/os-detalhe/os-detalhe.module').then((m) => m.OsDetalhePageModule),
  },
  {
    path: '',
    canActivate: [authGuard],
    loadChildren: () => import('./tabs/tabs.module').then((m) => m.TabsPageModule),
  },
];

@NgModule({
  imports: [RouterModule.forRoot(routes, { preloadingStrategy: PreloadAllModules })],
  exports: [RouterModule],
})
export class AppRoutingModule {}
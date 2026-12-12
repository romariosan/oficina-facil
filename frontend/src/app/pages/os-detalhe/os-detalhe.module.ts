import { NgModule } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { IonicModule } from '@ionic/angular/lazy';
import { RouterModule, Routes } from '@angular/router';
import { UpgradeModule } from '../../shared/upgrade.module';
import { OsDetalhePage } from './os-detalhe.page';

const routes: Routes = [{ path: '', component: OsDetalhePage }];

@NgModule({
  imports: [CommonModule, FormsModule, IonicModule, RouterModule.forChild(routes), UpgradeModule],
  declarations: [OsDetalhePage],
})
export class OsDetalhePageModule {}
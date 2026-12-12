import { NgModule } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule, ReactiveFormsModule } from '@angular/forms';
import { IonicModule } from '@ionic/angular/lazy';
import { RouterModule, Routes } from '@angular/router';
import { UpgradeModule } from '../../shared/upgrade.module';
import { NovaOsPage } from './nova-os.page';

const routes: Routes = [{ path: '', component: NovaOsPage }];

@NgModule({
  imports: [CommonModule, FormsModule, ReactiveFormsModule, IonicModule, RouterModule.forChild(routes), UpgradeModule],
  declarations: [NovaOsPage],
})
export class NovaOsPageModule {}
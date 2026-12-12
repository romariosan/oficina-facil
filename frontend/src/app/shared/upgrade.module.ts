import { CommonModule } from '@angular/common';
import { NgModule } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { IonicModule } from '@ionic/angular/lazy';
import { UpgradeProModalComponent } from './upgrade-pro.modal';

@NgModule({
  imports: [CommonModule, FormsModule, IonicModule],
  declarations: [UpgradeProModalComponent],
  exports: [UpgradeProModalComponent],
})
export class UpgradeModule {}

import { Injectable } from '@angular/core';
import { ModalController } from '@ionic/angular/lazy';
import { UpgradeProModalComponent } from '../shared/upgrade-pro.modal';

@Injectable({ providedIn: 'root' })
export class PlanoModalService {
  private aberto = false;

  constructor(private modalCtrl: ModalController) {}

  async abrir(): Promise<void> {
    if (this.aberto) return;
    this.aberto = true;
    try {
      const modal = await this.modalCtrl.create({
        component: UpgradeProModalComponent,
        cssClass: 'seja-pro-modal',
      });
      await modal.present();
      await modal.onDidDismiss();
    } finally {
      this.aberto = false;
    }
  }
}

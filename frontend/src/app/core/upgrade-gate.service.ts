import { Injectable } from '@angular/core';
import { ModalController } from '@ionic/angular/lazy';
import { Subject } from 'rxjs';
import { UpgradeProModalComponent } from '../shared/upgrade-pro.modal';

@Injectable({ providedIn: 'root' })
export class UpgradeGateService {
  private aberto = false;
  readonly liberou$ = new Subject<void>();

  constructor(private modalCtrl: ModalController) {}

  async abrir() {
    if (this.aberto) return;
    this.aberto = true;
    try {
      const modal = await this.modalCtrl.create({ component: UpgradeProModalComponent });
      await modal.present();
      const { data } = await modal.onDidDismiss<{ pago?: boolean }>();
      if (data?.pago) {
        this.liberou$.next();
      }
    } finally {
      this.aberto = false;
    }
  }
}

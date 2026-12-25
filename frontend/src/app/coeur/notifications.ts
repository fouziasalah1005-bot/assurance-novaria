import { Injectable, computed, inject, signal } from '@angular/core';
import { Api } from './api';
import { Auth } from './auth';
import { Notification } from './modeles';

@Injectable({ providedIn: 'root' })
export class Notifications {
  private readonly api = inject(Api);
  private readonly auth = inject(Auth);
  readonly liste = signal<Notification[]>([]);
  readonly nonLues = computed(() => this.liste().filter((n) => !n.lue).length);

  constructor() {
    void this.rafraichir();
    setInterval(() => {
      if (!document.hidden) void this.rafraichir();
    }, 5000);
  }

  async rafraichir(): Promise<void> {
    if (!this.auth.connecte()) return;
    try {
      this.liste.set(await this.api.lire<Notification[]>('communication/notifications'));
    } catch {
      // Service secondaire : son indisponibilité ne doit pas gêner la navigation
    }
  }

  async toutLire(): Promise<void> {
    if (this.nonLues() === 0) return;
    await this.api.envoyer('communication/notifications/lecture');
    this.liste.update((l) => l.map((n) => ({ ...n, lue: true })));
  }
}

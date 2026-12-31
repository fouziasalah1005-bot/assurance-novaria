import { Component, ElementRef, afterRenderEffect, inject, signal, viewChild } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService, messageErreur } from '../../core/services/api.service';
import { ReponseChatbot } from '../../core/models/modeles';

interface Bulle { moi: boolean; texte: string; action?: ReponseChatbot['action']; suggestions?: string[] }

@Component({
  selector: 'app-chatbot',
  imports: [FormsModule, RouterLink],
  template: `
    @if (ouvert()) {
      <section class="boite" aria-label="Assistant" (keydown.escape)="ouvert.set(false)">
        <header>
          <div><strong>Assistant Assurance IARD</strong><small>Réponses automatiques</small></div>
          <button (click)="ouvert.set(false)" aria-label="Fermer l'assistant">✕</button>
        </header>
        <div class="fil" #fil aria-live="polite">
          @for (b of bulles(); track $index) {
            <div class="bulle" [class.moi]="b.moi">{{ b.texte }}</div>
            @if (b.action; as a) {
              <a class="bouton compact" [routerLink]="a.lien" (click)="ouvert.set(false)">{{ a.libelle }}</a>
            }
            @for (s of b.suggestions ?? []; track s) {
              <button class="bouton compact" (click)="demander(s)">{{ s }}</button>
            }
          }
          @if (attente()) { <div class="bulle">…</div> }
        </div>
        <form (ngSubmit)="demander(question)">
          <input name="question" [(ngModel)]="question" maxlength="500" placeholder="Posez votre question" aria-label="Votre question" autocomplete="off" />
          <button class="bouton principal" [disabled]="attente() || !question.trim()">Envoyer</button>
        </form>
      </section>
    } @else {
      <button class="lanceur" (click)="ouvert.set(true)" aria-label="Une question ?"><span>Une question ?</span></button>
    }
  `,
  styles: `
    :host { position: fixed; right: 1.1rem; bottom: 1.1rem; z-index: 30; }
    .lanceur { border: 0; border-radius: 999px; background: var(--sapin-fonce); color: #fff; padding: .8rem 1.25rem; font-weight: 600;
      cursor: pointer; box-shadow: 0 6px 20px rgb(14 63 52 / .3); }
    .lanceur::before { content: ''; display: inline-block; width: .6rem; height: .6rem; border-radius: 50%; background: var(--safran); margin-right: .55rem; }
    @media (max-width: 860px) { .lanceur { width: 52px; height: 52px; padding: 0; } .lanceur span { display: none; } .lanceur::before { content: '?'; background: none; color: var(--safran); width: auto; height: auto; margin: 0; font: 700 1.4rem var(--titre); } }
    .boite { width: min(380px, calc(100vw - 2.2rem)); height: min(560px, calc(100dvh - 6rem)); background: var(--surface); border-radius: 16px;
      display: grid; grid-template-rows: auto 1fr auto; overflow: hidden; box-shadow: 0 16px 48px rgb(14 63 52 / .32); }
    header { background: var(--sapin-fonce); color: #fff; padding: .8rem 1rem; display: flex; justify-content: space-between; align-items: center; }
    header small { display: block; opacity: .8; }
    header button { background: none; border: 0; color: #fff; width: 40px; height: 40px; cursor: pointer; font-size: 1.05rem; }
    .fil { overflow-y: auto; padding: 1rem; display: flex; flex-direction: column; gap: .6rem; align-items: flex-start; }
    .bulle { background: var(--fond); padding: .6rem .85rem; border-radius: 12px 12px 12px 3px; max-width: 90%; white-space: pre-line; font-size: .94rem; }
    .bulle.moi { align-self: flex-end; background: var(--sapin); color: #fff; border-radius: 12px 12px 3px 12px; }
    form { display: flex; gap: .5rem; padding: .8rem; border-top: 1px solid var(--trait); }
  `,
})
export class Chatbot {
  private readonly api = inject(ApiService);
  private readonly fil = viewChild<ElementRef<HTMLElement>>('fil');
  readonly ouvert = signal(false);
  readonly attente = signal(false);
  readonly bulles = signal<Bulle[]>([{
    moi: false, texte: 'Bonjour ! Que souhaitez-vous savoir ?',
    suggestions: ['Où en est mon sinistre ?', 'Combien dois-je payer ?', 'Comment résilier ?'],
  }]);
  question = '';

  constructor() {
    afterRenderEffect(() => {
      this.bulles();
      const fil = this.fil()?.nativeElement;
      fil?.scrollTo({ top: fil.scrollHeight });
    });
  }

  async demander(question: string): Promise<void> {
    const texte = question.trim();
    if (!texte || this.attente()) return;
    this.question = '';
    this.ajouter({ moi: true, texte });
    this.attente.set(true);
    try {
      const r = await this.api.envoyer<ReponseChatbot>('communication/chatbot', { question: texte });
      this.ajouter({ moi: false, texte: r.texte, action: r.action, suggestions: r.suggestions });
    } catch (e) {
      this.ajouter({ moi: false, texte: messageErreur(e) });
    } finally {
      this.attente.set(false);
    }
  }

  private ajouter(bulle: Bulle): void {
    this.bulles.update((b) => [...b, bulle]);
  }
}

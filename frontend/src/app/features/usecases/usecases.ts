import { Component, DestroyRef, computed, effect, inject, input, signal, untracked } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';
import { FICHES } from './fiches';
import { Exemple } from './modele';

@Component({
  selector: 'app-usecases',
  imports: [RouterLink],
  template: `
    <div class="page">
        <article>
          <header>
            <h1>{{ fiche().titre }}</h1>
            <p>{{ fiche().apport }}</p>
          </header>
          <section class="besoin"><h2>Le besoin</h2><p>{{ fiche().metier }}</p></section>
          @if (fiche().exemples.length > 1) {
            <div class="exemples" role="group" aria-label="Exemples">
              @for (e of fiche().exemples; track e.titre) {
                <button [attr.aria-pressed]="$index === numero()" (click)="choisir($index)"><small>Exemple {{ $index + 1 }}</small>{{ e.titre }}</button>
              }
            </div>
          }
          @let e = exemple();
          <div class="corps">
            <div class="situation"><h3>{{ e.titre }}</h3><p><strong>{{ e.acteur }}.</strong> {{ e.situation }}</p></div>
            <ol class="schema" aria-label="Étapes du parcours">
              @for (n of e.schema; track n) { <li [class.allume]="$index === e.etapes[etape()].noeud">{{ n }}</li> }
            </ol>
            <div class="rangee entre"><h3>Déroulé</h3><button class="bouton compact" (click)="derouler()">{{ lecture() ? 'Mettre en pause' : 'Dérouler le scénario' }}</button></div>
            <ol class="deroule">
              @for (s of e.etapes; track s.titre) {
                <li [class.active]="$index === etape()"><button (click)="aller($index)" [attr.aria-current]="$index === etape() ? 'step' : null"><b>{{ $index + 1 }}</b><span><strong>{{ s.titre }}</strong>{{ s.detail }}<em><i>Règle métier</i>{{ s.metier }}</em></span></button></li>
              }
            </ol>
            <p class="alerte ok"><strong>Résultat.</strong> {{ e.resultat }}</p>
            <section class="lexique"><h3>Les mots du métier</h3><dl>@for (m of e.lexique; track m.terme) { <div><dt>{{ m.terme }}</dt><dd>{{ m.sens }}</dd></div> }</dl></section>
            <div class="essai"><a class="bouton principal" [routerLink]="e.ecran.lien" [queryParams]="e.ecran.params">{{ e.ecran.libelle }}</a></div>
          </div>
        </article>
    </div>
  `,
  styles: `
    ul { list-style: none; padding: 0; margin: 0; }
    article { background: var(--surface); border: 1px solid var(--trait); border-radius: 16px; overflow: hidden; }
    article > header { background: var(--sapin-fonce); color: #fff; padding: 1.8rem; display: grid; gap: .7rem; }
    header h1 { font-size: clamp(1.5rem, 1.2rem + 1vw, 2rem); }
    header p { max-width: 64ch; color: #d8e8e2; }
    .besoin { padding: 1.4rem 1.8rem; display: grid; gap: .5rem; border-bottom: 1px solid var(--trait); } .besoin h2 { font-size: 1.15rem; } .besoin p { max-width: 72ch; }
    .exemples { display: grid; grid-template-columns: 1fr 1fr; border-bottom: 1px solid var(--trait); }
    .exemples button { text-align: left; background: var(--fond); border: 0; border-bottom: 3px solid transparent; padding: .9rem 1.8rem; font-weight: 600; cursor: pointer; }
    .exemples button + button { border-left: 1px solid var(--trait); }
    .exemples button[aria-pressed=true] { background: var(--surface); border-bottom-color: var(--safran); }
    .exemples small { display: block; font-weight: 400; color: var(--encre-2); }
    .corps { padding: 1.8rem; display: grid; gap: 1.4rem; }
    .corps > * { min-width: 0; }
    .situation { display: grid; gap: .5rem; }
    .situation h3 { font-size: 1.35rem; }
    .situation p { max-width: 68ch; }
    .schema { list-style: none; margin: 0; padding: 0; display: flex; flex-wrap: wrap; gap: .7rem 0; }
    .schema li { display: flex; align-items: center; justify-content: center; text-align: center; flex: 1 1 120px; min-height: 62px; padding: .5rem .8rem; border: 1.5px solid var(--trait); border-radius: 10px; font-weight: 600; font-size: .9rem;
      position: relative; margin-right: 30px; transition: background .25s, border-color .25s; }
    .schema li:last-child { margin-right: 0; }
    .schema li:not(:last-child)::after { content: ''; position: absolute; left: calc(100% + 5px); top: 50%; width: 20px; height: 10px; transform: translateY(-50%); background: #8fa39b; clip-path: polygon(0 40%, 60% 40%, 60% 0, 100% 50%, 60% 100%, 60% 60%, 0 60%); }
    .schema li.allume { background: var(--safran); border-color: var(--safran); color: #2d2000; }
    .entre { justify-content: space-between; }
    .deroule { list-style: none; margin: 0; padding: 0; }
    .deroule button { display: flex; gap: 1rem; width: 100%; text-align: left; background: none; border: 0; border-radius: 10px; padding: .75rem .8rem; cursor: pointer; }
    .deroule button:hover { background: var(--fond); }
    .deroule b { flex: none; width: 1.9rem; height: 1.9rem; border-radius: 50%; display: grid; place-items: center; background: var(--fond); font-size: .9rem; }
    .deroule span { color: var(--encre-2); }
    .deroule strong { display: block; color: var(--encre); }
    .deroule .active button { background: var(--safran-pale); }
    .deroule .active b { background: var(--safran); }
    .deroule em { display: block; font-style: normal; margin-top: .45rem; padding-left: .8rem; border-left: 3px solid var(--sapin); color: var(--encre); font-size: .93rem; }
    .deroule i { display: block; font-style: normal; font-weight: 650; font-size: .84rem; color: var(--sapin); }
    .lexique { display: grid; gap: .8rem; }
    .lexique dl { margin: 0; display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 260px), 1fr)); gap: .8rem 1.6rem; }
    .lexique dt { font-weight: 650; } .lexique dd { margin: 0; color: var(--encre-2); font-size: .94rem; }
    .essai { border-top: 1px solid var(--trait); padding-top: 1.4rem; }
    @media (max-width: 1150px) {
      .corps, article > header, .besoin { padding: 1.2rem; } .exemples button { padding-inline: 1.2rem; }
    }
    @media (max-width: 560px) {
      .schema { flex-direction: column; gap: 26px; } .schema li { margin: 0; min-height: 48px; flex: none; }
      .schema li:not(:last-child)::after { left: 50%; top: calc(100% + 8px); transform: translateX(-50%) rotate(90deg); }
    }
  `,
})
export class UseCases {
  private readonly auth = inject(AuthService);
  readonly id = input<string>();

  /** Chaque espace n'a que ses propres fiches. */
  private readonly fiches = computed(() => FICHES[this.auth.role()]);
  readonly fiche = computed(() => this.fiches().find((f) => f.id === this.id()) ?? this.fiches()[0]);
  readonly numero = signal(0);
  readonly exemple = computed<Exemple>(() => this.fiche().exemples[this.numero()] ?? this.fiche().exemples[0]);
  readonly etape = signal(0);
  readonly lecture = signal(false);
  private horloge?: ReturnType<typeof setInterval>;

  constructor() {
    const routeur = inject(Router);
    effect(() => {
      const { id } = this.fiche();
      // Sans fiche, ou avec celle de l'autre espace : on ouvre la première du menu
      if (id !== this.id()) void routeur.navigate(['/use-cases', id], { replaceUrl: true });
      untracked(() => this.choisir(0));
    });
    inject(DestroyRef).onDestroy(() => clearInterval(this.horloge));
  }

  choisir(numero: number): void {
    this.pause();
    this.numero.set(numero);
    this.etape.set(0);
  }

  aller(etape: number): void {
    this.pause();
    this.etape.set(etape);
  }

  derouler(): void {
    if (this.lecture()) return this.pause();
    const derniere = this.exemple().etapes.length - 1;
    if (this.etape() === derniere) this.etape.set(0);
    this.lecture.set(true);
    this.horloge = setInterval(() => {
      this.etape.update((e) => e + 1);
      if (this.etape() >= derniere) this.pause();
    }, 2200);
  }

  private pause(): void {
    clearInterval(this.horloge);
    this.lecture.set(false);
  }
}

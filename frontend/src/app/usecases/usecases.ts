import { Component, DestroyRef, computed, effect, inject, input, signal, untracked } from '@angular/core';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { Auth, Role } from '../coeur/auth';
import { Exemple } from './modele';
import { REALISATIONS } from './realisations';

interface Resultat { statut: number; duree: number; corps: string }
const EXTRAIT_MAX = 1800;

@Component({
  selector: 'app-usecases',
  imports: [RouterLink],
  template: `
    <div class="page">
        <article>
          <header>
            <h1>{{ realisation().titre }}</h1>
            <p>{{ realisation().apport }}</p>
            <ul class="technos" aria-label="Technologies">@for (t of realisation().technologies; track t) { <li>{{ t }}</li> }</ul>
          </header>
          <p class="cv"><b>Ligne du CV</b>{{ realisation().cv }}</p>
          <div class="regards">
            <section><h2>Côté métier</h2><p>{{ realisation().metier }}</p></section>
            <section><h2>Côté technique</h2><p>{{ realisation().technique }}</p></section>
          </div>
          @if (realisation().notions; as notions) {
            <section class="notions"><h2>Une notion, un cas concret</h2>
              <dl>@for (n of notions; track n.terme) { <div><dt>{{ n.terme }}</dt><dd>{{ n.role }}</dd><dd class="cas"><b>Exemple</b>{{ n.cas }}</dd></div> }</dl>
            </section>
          }
          @if (realisation().exemples.length > 1) {
            <div class="exemples" role="group" aria-label="Exemples">
              @for (e of realisation().exemples; track e.titre) {
                <button [attr.aria-pressed]="$index === numero()" (click)="choisir($index)"><small>Exemple {{ $index + 1 }}</small>{{ e.titre }}</button>
              }
            </div>
          }
          @let e = exemple();
          <div class="corps">
            <div class="situation"><h3>{{ e.titre }}</h3><p><strong>{{ e.acteur }}.</strong> {{ e.situation }}</p></div>
            <ol class="schema" aria-label="Composants traversés">
              @for (n of e.schema; track n) { <li [class.allume]="$index === e.etapes[etape()].noeud">{{ n }}</li> }
            </ol>
            <div class="rangee entre"><h3>Déroulé</h3><button class="bouton compact" (click)="derouler()">{{ lecture() ? 'Mettre en pause' : 'Dérouler le scénario' }}</button></div>
            <ol class="deroule">
              @for (s of e.etapes; track s.titre) {
                <li [class.active]="$index === etape()"><button (click)="aller($index)" [attr.aria-current]="$index === etape() ? 'step' : null"><b>{{ $index + 1 }}</b><span><strong>{{ s.titre }}</strong>{{ s.detail }}@if (s.metier) { <em><i>Règle métier</i>{{ s.metier }}</em> }</span></button></li>
              }
            </ol>
            <p class="alerte ok"><strong>Résultat.</strong> {{ e.resultat }}</p>
            @if (e.lexique; as mots) {
              <section class="lexique"><h3>Les mots du métier</h3><dl>@for (m of mots; track m.terme) { <div><dt>{{ m.terme }}</dt><dd>{{ m.sens }}</dd></div> }</dl></section>
            }

            @if (e.ecran || e.direct) {
              <section class="essai"><h3>Essayer</h3>
                <div class="rangee">
                  @if (e.ecran; as ecran) {
                    @if (!autorise(ecran.role)) { <button class="bouton" (click)="changer(ecran.role!)">Se connecter comme {{ ecran.role === 'assure' ? 'assuré' : 'gestionnaire' }}</button><span class="petit doux">pour « {{ ecran.libelle }} »</span> }
                    @else if (externe(ecran.lien)) { <a class="bouton principal" [href]="ecran.lien" target="_blank" rel="noopener">{{ ecran.libelle }}</a> }
                    @else { <a class="bouton principal" [routerLink]="ecran.lien" [queryParams]="ecran.params">{{ ecran.libelle }}</a> }
                  }
                  @if (e.direct; as d) {
                    @if (autorise(d.role)) { <button class="bouton" [disabled]="occupe()" (click)="executer(e)">Exécuter l'appel réel</button> }
                    @else if (!e.ecran) { <button class="bouton" (click)="changer(d.role!)">Se connecter comme {{ d.role === 'assure' ? 'assuré' : 'gestionnaire' }} pour exécuter l'appel</button> }
                  }
                </div>
                @if (e.direct; as d) {
                  <p class="requete"><b>{{ d.requete.methode }}</b> {{ adresse(d.requete.url) }}</p>
                  @if (d.requete.attendu) { <p class="petit doux">Réponse attendue : {{ d.requete.attendu }}</p> }
                }
                @if (resultat(); as r) {
                  <div class="reponse" role="status"><p><strong [class.ko]="r.statut >= 400">{{ r.statut || 'Sans réponse' }}</strong> en {{ r.duree }} ms</p><pre tabindex="0">{{ r.corps }}</pre></div>
                }
              </section>
            }
            @if (e.code; as c) { <section class="source"><h3>Dans le code</h3><p class="fichier">{{ c.fichier }}</p><pre tabindex="0">{{ c.extrait }}</pre></section> }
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
    .technos { display: flex; flex-wrap: wrap; gap: .3rem 1.1rem; font-size: .9rem; font-weight: 600; color: var(--safran); }
    .cv { padding: 1rem 1.8rem; background: var(--sapin-pale); font-size: .95rem; }
    .cv b { display: block; color: var(--sapin); font-size: .87rem; }
    .regards { display: grid; grid-template-columns: 1fr 1fr; border-bottom: 1px solid var(--trait); }
    .regards section { padding: 1.4rem 1.8rem; display: grid; gap: .5rem; align-content: start; }
    .regards section + section { border-left: 1px solid var(--trait); }
    .regards h2 { font-size: 1.15rem; }
    .notions { padding: 1.4rem 1.8rem 1.8rem; display: grid; gap: 1rem; border-bottom: 1px solid var(--trait); }
    .notions h2 { font-size: 1.15rem; }
    .notions dl { margin: 0; display: grid; grid-template-columns: repeat(auto-fill, minmax(min(100%, 290px), 1fr)); gap: 1.3rem 1.8rem; }
    .notions dl div { display: grid; gap: .3rem; align-content: start; }
    .notions dt { font-weight: 650; color: var(--sapin); } .notions dd { margin: 0; font-size: .94rem; }
    .notions .cas { color: var(--encre-2); padding: .6rem .8rem; background: var(--fond); border-radius: 8px; }
    .notions .cas b { display: block; font-size: .84rem; color: var(--encre); }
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
    .essai, .source { display: grid; gap: .8rem; border-top: 1px solid var(--trait); padding-top: 1.4rem; }
    .essai > *, .source > * { min-width: 0; }
    .requete, .fichier { font: .87rem var(--code); overflow-wrap: anywhere; }
    .fichier { color: var(--encre-2); }
    .requete b { color: var(--sapin); }
    pre { margin: 0; padding: 1rem 1.1rem; background: #10221d; color: #e4efea; border-radius: 10px; overflow: auto; max-height: 340px; font: .85rem/1.55 var(--code); }
    .reponse { display: grid; gap: .5rem; }
    .reponse > * { min-width: 0; }
    .reponse strong { color: var(--sapin); }
    .reponse .ko { color: var(--rouge); }
    @media (max-width: 1150px) {
      .corps, article > header, .regards section, .notions { padding: 1.2rem; } .cv { padding-inline: 1.2rem; } .exemples button { padding-inline: 1.2rem; }
    }
    @media (max-width: 760px) { .regards { grid-template-columns: 1fr; } .regards section + section { border-left: 0; border-top: 1px solid var(--trait); } }
    @media (max-width: 560px) {
      .schema { flex-direction: column; gap: 26px; } .schema li { margin: 0; min-height: 48px; flex: none; }
      .schema li:not(:last-child)::after { left: 50%; top: calc(100% + 8px); transform: translateX(-50%) rotate(90deg); }
    }
  `,
})
export class UseCases {
  /** Documentation d'API ou outil hors de l'application Angular. */
  readonly externe = (lien: string): boolean => /^(\/api|https?:)/.test(lien);
  private readonly http = inject(HttpClient);
  private readonly auth = inject(Auth);
  readonly id = input<string>();

  readonly realisation = computed(() => REALISATIONS.find((r) => r.id === this.id()) ?? REALISATIONS[0]);
  readonly numero = signal(0);
  readonly exemple = computed<Exemple>(() => this.realisation().exemples[this.numero()] ?? this.realisation().exemples[0]);
  readonly etape = signal(0);
  readonly lecture = signal(false);
  readonly occupe = signal(false);
  readonly resultat = signal<Resultat | null>(null);
  private horloge?: ReturnType<typeof setInterval>;

  constructor() {
    effect(() => {
      this.realisation();
      untracked(() => this.choisir(0));
    });
    inject(DestroyRef).onDestroy(() => clearInterval(this.horloge));
  }

  choisir(numero: number): void {
    this.pause();
    this.numero.set(numero);
    this.etape.set(0);
    this.resultat.set(null);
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

  autorise(role?: Role): boolean {
    return !role || this.auth.role() === role;
  }

  changer(role: Role): void {
    // Keycloak garde la session : il faut se déconnecter pour changer de compte
    this.auth.changerDeCompte(role === 'assure' ? 'claire' : 'sophie', `/use-cases/${this.realisation().id}`);
  }

  adresse(url: string): string {
    return url.startsWith('/') ? url : `/api/${url}`;
  }

  async executer(exemple: Exemple): Promise<void> {
    const { methode, url, corps } = exemple.direct!.requete;
    this.occupe.set(true);
    const debut = performance.now();
    let statut: number;
    let contenu: unknown;
    try {
      const r = await firstValueFrom(this.http.request(methode, this.adresse(url), { body: corps, observe: 'response' }));
      statut = r.status;
      contenu = r.body;
    } catch (e) {
      statut = (e as HttpErrorResponse).status;
      contenu = (e as HttpErrorResponse).error;
    }
    const texte = JSON.stringify(contenu, null, 2) ?? '';
    const suite = texte.length > EXTRAIT_MAX ? '\n… (réponse abrégée)' : '';
    if (this.exemple() === exemple) {
      this.resultat.set({ statut, duree: Math.round(performance.now() - debut), corps: texte.slice(0, EXTRAIT_MAX) + suite });
    }
    this.occupe.set(false);
  }

  private pause(): void {
    clearInterval(this.horloge);
    this.lecture.set(false);
  }
}

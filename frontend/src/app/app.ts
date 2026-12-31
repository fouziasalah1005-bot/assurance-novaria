import { Component, ElementRef, HostListener, computed, inject, signal, viewChild } from '@angular/core';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { filter } from 'rxjs';
import { AuthService } from './core/services/auth.service';
import { JourPipe } from './shared/pipes/format';
import { NotificationService } from './core/services/notification.service';
import { Chatbot } from './shared/components/chatbot';
import { SOMMAIRE } from './features/usecases/sommaire';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, Chatbot, JourPipe],
  template: `
    <a class="evitement" href="#contenu">Aller au contenu</a>
    <div [class.coquille]="auth.connecte()" (keydown.escape)="echappe()">
      @if (auth.connecte()) {
        @if (menu()) { <div class="voile" (click)="menu.set(false)"></div> }
        <aside id="menu" class="lateral" [class.ouvert]="menu()">
          <a class="marque" routerLink="/"><img src="favicon.svg" alt="" width="32" height="32" />Assurance IARD</a>
          <nav aria-label="Navigation principale">
            @if (dansUseCases()) {
              <a routerLink="/"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M19 12H5M11 6l-6 6 6 6" /></svg>Quitter les fiches</a>
              <div class="fiches">
                <h2>{{ auth.gestionnaire() ? 'Use cases du gestionnaire' : 'Use cases de l’assuré' }}</h2>
                @for (f of sommaire(); track f.id) { <a [routerLink]="['/use-cases', f.id]" routerLinkActive="actif" ariaCurrentWhenActive="page">{{ f.titre }}</a> }
              </div>
            } @else {
              @for (o of onglets(); track o.lien) {
                <a [routerLink]="o.lien" routerLinkActive="actif" ariaCurrentWhenActive="page" [routerLinkActiveOptions]="{ exact: o.lien === '/' }">
                  <svg viewBox="0 0 24 24" aria-hidden="true"><path [attr.d]="o.icone" /></svg>{{ o.libelle }}</a>
              }
              <a routerLink="/use-cases" class="use-case">
                <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M9 18h6M10 21h4M12 3a6 6 0 0 0-3.6 10.8c.6.5.9 1.1.9 1.7h5.4c0-.6.3-1.2.9-1.7A6 6 0 0 0 12 3" /></svg>Use Case</a>
            }
          </nav>
        </aside>
      }
      <div class="zone">
        @if (auth.connecte()) {
          <header>
            <button #boutonMenu class="rond burger" (click)="basculerMenu()" [attr.aria-expanded]="menu()" aria-controls="menu" [attr.aria-label]="menu() ? 'Fermer le menu' : 'Ouvrir le menu'">
              <svg viewBox="0 0 24 24" aria-hidden="true"><path [attr.d]="menu() ? 'M6 6l12 12M18 6L6 18' : 'M4 7h16M4 12h16M4 17h16'" /></svg>
            </button>
            <a class="marque" routerLink="/"><img src="favicon.svg" alt="" width="30" height="30" />Assurance IARD</a>
            <div class="actions" #actions>
              <button #boutonNotifications class="rond" (click)="basculer('notifications')" [attr.aria-expanded]="panneau() === 'notifications'" aria-controls="notifications"
                [attr.aria-label]="'Notifications, ' + notifications.nonLues() + ' non lue(s)'">
                <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M6 9a6 6 0 0 1 12 0c0 6 2.5 7 2.5 7h-17S6 15 6 9M10 20a2.2 2.2 0 0 0 4 0" /></svg>
                @if (notifications.nonLues(); as n) { <b>{{ n }}</b> }
              </button>
              <button #boutonProfil class="profil" (click)="basculer('profil')" [attr.aria-expanded]="panneau() === 'profil'" aria-controls="profil" [attr.aria-label]="'Mon compte, ' + auth.nom()">
                <span class="avatar" aria-hidden="true">{{ auth.initiales() }}</span>
                <span class="identite"><strong>{{ auth.nom() }}</strong><small>{{ auth.gestionnaire() ? 'Gestionnaire' : 'Assuré' }}</small></span>
                <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M7 10l5 5 5-5" /></svg>
              </button>
              @if (panneau() === 'notifications') {
                <section id="notifications" class="panneau-haut notifications" aria-label="Notifications">
                  @for (n of notifications.liste(); track n.id) {
                    <a [routerLink]="n.lien ?? '/'" (click)="panneau.set('')">
                      <strong>{{ n.titre }}</strong><span>{{ n.message }}</span><small>{{ n.creeLe | jour: true }}</small>
                    </a>
                  } @empty { <p class="vide">Aucune notification pour le moment.</p> }
                </section>
              }
              @if (panneau() === 'profil') {
                <div id="profil" class="panneau-haut compte">
                  <p><strong>{{ auth.nom() }}</strong><small>{{ auth.email() }}</small></p>
                  <a routerLink="/profil"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8M4.5 20.5a7.5 7.5 0 0 1 15 0" /></svg>Mon profil</a>
                  <button (click)="auth.modifierProfil()"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 20h4L19 9l-4-4L4 16zM13 7l4 4" /></svg>Modifier mon profil</button>
                  <button class="sortie" (click)="auth.deconnecter()"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M10 4H5v16h5M15 8l4 4-4 4M19 12H9" /></svg>Se déconnecter</button>
                </div>
              }
            </div>
          </header>
        }
        <main id="contenu" tabindex="-1"><router-outlet /></main>
      </div>
    </div>
    @if (auth.connecte()) { <app-chatbot /> }
  `,
  styles: `
    .evitement { position: absolute; left: -999px; }
    .evitement:focus { left: 1rem; top: 1rem; z-index: 50; background: #fff; padding: .6rem 1rem; }
    .coquille { display: grid; grid-template-columns: 248px minmax(0, 1fr); align-items: start; }
    .zone { min-width: 0; }
    main:focus { outline: none; }
    svg { width: 21px; height: 21px; flex: none; fill: none; stroke: currentColor; stroke-width: 1.8; stroke-linecap: round; stroke-linejoin: round; }
    .marque { display: flex; align-items: center; gap: .65rem; font: 700 1.25rem var(--titre); text-decoration: none; }

    .lateral { position: sticky; top: 0; height: 100dvh; display: flex; flex-direction: column; background: var(--sapin-fonce); color: #fff; }
    .lateral .marque { color: #fff; padding: 1rem 1.3rem; min-height: 64px; }
    nav { flex: 1; overflow-y: auto; scrollbar-width: thin; scrollbar-color: rgb(255 255 255 / .35) transparent; padding: .6rem .8rem 1.2rem; display: grid; gap: .2rem; align-content: start; }
    nav a { display: flex; align-items: center; gap: .8rem; min-height: 46px; padding: 0 .85rem; border-radius: 9px; color: #cfe2db; text-decoration: none; font-weight: 600; font-size: .97rem; }
    nav a:hover { background: rgb(255 255 255 / .09); color: #fff; }
    nav a.actif { background: #fff; color: var(--sapin-fonce); }
    nav a.use-case { margin-top: .9rem; color: var(--safran); }
    .fiches { display: grid; gap: .05rem; }
    .fiches h2 { font: 600 .85rem var(--texte); color: var(--safran); margin: .9rem 0 .25rem .85rem; }
    .fiches a { min-height: 36px; font-size: .94rem; font-weight: 500; }
    .fiches a.actif { background: var(--safran); color: #2d2000; font-weight: 650; }

    header { position: sticky; top: 0; z-index: 20; min-height: 64px; display: flex; align-items: center; gap: .4rem; padding: 0 1.25rem; background: var(--surface); border-bottom: 1px solid var(--trait); }
    header .marque { display: none; color: var(--sapin-fonce); }
    .actions { position: relative; margin-left: auto; display: flex; align-items: center; gap: .5rem; }
    .rond { position: relative; width: 44px; height: 44px; border: 0; border-radius: 50%; background: none; color: var(--encre); cursor: pointer; display: grid; place-items: center; }
    .rond:hover, .rond[aria-expanded=true], .profil:hover, .profil[aria-expanded=true] { background: var(--sapin-pale); }
    .rond.burger { display: none; }
    .rond b { position: absolute; top: 3px; right: 1px; background: var(--rouge); color: #fff; border-radius: 99px; font-size: .72rem; min-width: 1.15rem; padding: 0 .25rem; line-height: 1.15rem; }
    .profil { display: flex; align-items: center; gap: .65rem; min-height: 48px; padding: .25rem .6rem .25rem .35rem; border: 0; border-radius: 99px; background: none; color: var(--encre); text-align: left; cursor: pointer; }
    .avatar { width: 38px; height: 38px; border-radius: 50%; display: grid; place-items: center; background: var(--sapin); color: #fff; font-weight: 650; font-size: .9rem; }
    .identite { display: grid; line-height: 1.25; } .identite strong { font-size: .93rem; } .identite small { color: var(--encre-2); }
    .panneau-haut { position: absolute; right: 0; top: calc(100% + .5rem); background: var(--surface); border: 1px solid var(--trait); border-radius: var(--rayon); box-shadow: 0 14px 34px rgb(14 63 52 / .22); }
    .compte { width: 270px; padding: .4rem; }
    .compte p { margin: 0 0 .4rem; padding: .7rem .8rem; border-bottom: 1px solid var(--trait); overflow-wrap: anywhere; }
    .compte small { display: block; color: var(--encre-2); }
    .compte a, .compte button { display: flex; align-items: center; gap: .75rem; width: 100%; min-height: 44px; padding: 0 .8rem; border: 0; border-radius: 8px; background: none; color: var(--encre); font-weight: 600; font-size: .95rem; text-decoration: none; cursor: pointer; }
    .compte a:hover, .compte button:hover { background: var(--sapin-pale); }
    .compte .sortie { color: var(--rouge); } .compte .sortie:hover { background: var(--rouge-pale); }
    .notifications { width: min(400px, calc(100vw - 2rem)); max-height: 80dvh; overflow-y: auto; }
    .notifications a { display: grid; gap: .1rem; padding: .8rem 1.1rem; border-bottom: 1px solid var(--trait); text-decoration: none; color: var(--encre); font-size: .92rem; }
    .notifications a:hover { background: var(--fond); }
    .notifications small, .notifications span { color: var(--encre-2); }
    .voile { display: none; }
    @media (max-width: 1000px) {
      .coquille { grid-template-columns: minmax(0, 1fr); }
      .rond.burger { display: grid; } header .marque { display: flex; } header { padding: 0 .8rem; }
      .lateral { display: none; position: fixed; left: 0; z-index: 40; width: min(290px, 85vw); box-shadow: 12px 0 34px rgb(14 63 52 / .35); }
      .lateral.ouvert { display: flex; }
      .voile { display: block; position: fixed; inset: 0; z-index: 30; background: rgb(14 36 30 / .5); }
    }
    @media (max-width: 620px) { .identite, .profil svg { display: none; } .profil { padding: .25rem; } }
  `,
})
export class App {
  readonly auth = inject(AuthService);
  readonly notifications = inject(NotificationService);
  /** Panneau ouvert dans la barre du haut : un seul à la fois. */
  readonly panneau = signal<'' | 'notifications' | 'profil'>('');
  private readonly actions = viewChild<ElementRef<HTMLElement>>('actions');
  private readonly boutonMenu = viewChild<ElementRef<HTMLElement>>('boutonMenu');
  private readonly boutonNotifications = viewChild<ElementRef<HTMLElement>>('boutonNotifications');
  private readonly boutonProfil = viewChild<ElementRef<HTMLElement>>('boutonProfil');
  /** Barre latérale dépliée, sur petit écran uniquement. */
  readonly menu = signal(false);
  readonly sommaire = computed(() => SOMMAIRE[this.auth.role()]);
  readonly dansUseCases = signal(false);
  readonly onglets = computed(() =>
    this.auth.gestionnaire()
      ? [
          { lien: '/', libelle: 'Pilotage', icone: 'M4 11l8-7 8 7v9h-5v-6H9v6H4z' }, { lien: '/contrats', libelle: 'Contrats', icone: 'M6 3h8l4 4v14H6zM14 3v4h4M9 12h6M9 16h6' }, { lien: '/sinistres', libelle: 'Sinistres', icone: 'M12 4l9 16H3zM12 10v4M12 17v.1' },
          { lien: '/quittances', libelle: 'Quittances', icone: 'M3 6h18v12H3zM3 10h18M7 15h3' }, { lien: '/traitements', libelle: 'Traitements', icone: 'M12 3l9 5-9 5-9-5zM3 12.5l9 5 9-5M3 17l9 5 9-5' },
        ]
      : [
          { lien: '/', libelle: 'Accueil', icone: 'M4 11l8-7 8 7v9h-5v-6H9v6H4z' }, { lien: '/devis', libelle: 'Mes devis', icone: 'M5 3h14v18H5zM8 7h8v3H8zM8.5 14v.1M12 14v.1M15.5 14v.1M8.5 17.5v.1M12 17.5v.1M15.5 17.5v.1' },
          { lien: '/contrats', libelle: 'Mes contrats', icone: 'M6 3h8l4 4v14H6zM14 3v4h4M9 12h6M9 16h6' }, { lien: '/sinistres', libelle: 'Mes sinistres', icone: 'M12 4l9 16H3zM12 10v4M12 17v.1' },
          { lien: '/quittances', libelle: 'Mes paiements', icone: 'M3 6h18v12H3zM3 10h18M7 15h3' },
        ],
  );

  constructor() {
    inject(Router).events.pipe(filter((e) => e instanceof NavigationEnd), takeUntilDestroyed()).subscribe((e) => {
      this.dansUseCases.set(e.urlAfterRedirects.startsWith('/use-cases'));
      this.fermer();
      // Une fiche ouverte par son adresse peut se trouver plus bas dans le menu
      setTimeout(() => {
        const fiche = document.querySelector<HTMLElement>('.fiches a.actif');
        const menu = fiche?.closest('nav');
        if (!fiche || !menu) return;
        const ecart = fiche.getBoundingClientRect().bottom - menu.getBoundingClientRect().bottom;
        if (ecart > 0) menu.scrollTop += ecart + 12;
      });
    });
  }

  /** Un clic en dehors referme le panneau ouvert. */
  @HostListener('document:click', ['$event'])
  clicExterieur(evenement: Event): void {
    if (this.panneau() && !this.actions()?.nativeElement.contains(evenement.target as Node)) this.panneau.set('');
  }

  /** Échap referme, puis rend le focus au bouton qui avait ouvert. */
  echappe(): void {
    const bouton = this.menu() ? this.boutonMenu() : this.panneau() === 'profil' ? this.boutonProfil() : this.panneau() ? this.boutonNotifications() : undefined;
    this.fermer();
    bouton?.nativeElement.focus();
  }

  fermer(): void {
    this.panneau.set('');
    this.menu.set(false);
  }

  basculerMenu(): void {
    this.panneau.set('');
    this.menu.update((m) => !m);
  }

  basculer(panneau: 'notifications' | 'profil'): void {
    this.menu.set(false);
    this.panneau.update((p) => (p === panneau ? '' : panneau));
    if (this.panneau() === 'notifications') void this.notifications.toutLire();
  }
}

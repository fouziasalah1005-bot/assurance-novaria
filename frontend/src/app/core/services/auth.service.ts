import { Injectable, computed, signal } from '@angular/core';
import Keycloak from 'keycloak-js';
import { effacerJetons, garderJetons, lireJetons } from '../storage/jetons.storage';

export type Role = 'assure' | 'gestionnaire';

/** Connexion OpenID Connect (Authorization Code + PKCE). Les jetons sont gardés dans le sessionStorage de l'onglet. */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly keycloak = new Keycloak({ url: `${location.origin}/auth`, realm: 'iard', clientId: 'iard-web' });
  private readonly _connecte = signal(false);
  readonly indisponible = signal(false);
  readonly connecte = this._connecte.asReadonly();
  readonly gestionnaire = computed(() => this.connecte() && this.keycloak.hasRealmRole('gestionnaire'));
  readonly role = computed<Role>(() => (this.gestionnaire() ? 'gestionnaire' : 'assure'));
  readonly nom = computed(() => (this.connecte() ? (this.keycloak.tokenParsed?.['name'] as string) : ''));
  readonly email = computed(() => (this.connecte() ? ((this.keycloak.tokenParsed?.['email'] as string) ?? '') : ''));
  readonly identifiant = computed(() => (this.connecte() ? (this.keycloak.tokenParsed?.['preferred_username'] as string) : ''));
  readonly initiales = computed(() => (this.nom() ?? '').split(' ').map((mot) => mot[0]).join('').slice(0, 2).toUpperCase());
  /** Résultat de la dernière modification faite chez Keycloak, transmis au retour sur l'application. */
  readonly modification = signal<{ action: string; reussie: boolean } | null>(null);
  readonly prenom = computed(() => (this.connecte() ? (this.keycloak.tokenParsed?.['given_name'] as string) : ''));

  async demarrer(): Promise<void> {
    this.keycloak.onActionUpdate = (statut, action) => this.modification.set({ action: action ?? '', reussie: statut === 'success' });
    this.keycloak.onAuthSuccess = () => garderJetons(this.keycloak);
    this.keycloak.onAuthRefreshSuccess = () => garderJetons(this.keycloak);
    this.keycloak.onAuthLogout = () => effacerJetons();
    const jetons = lireJetons();
    try {
      this._connecte.set(
        await this.keycloak.init({
          ...jetons,
          onLoad: 'check-sso',
          pkceMethod: 'S256',
          silentCheckSsoRedirectUri: `${location.origin}/silent-check-sso.html`,
          checkLoginIframe: false,
        }),
      );
    } catch {
      if (jetons) {
        // Jetons inutilisables : on repart sans eux, une seule fois puisqu'ils sont effacés.
        effacerJetons();
        location.reload();
        return;
      }
      this.indisponible.set(true);
    }
  }

  connecter(identifiant?: string, retour = '/'): void {
    void this.keycloak.login({ redirectUri: location.origin + retour, loginHint: identifiant, locale: 'fr' });
  }

  /** Ouvre le formulaire d'inscription de Keycloak : l'application ne voit jamais le mot de passe. */
  inscrire(retour = '/'): void {
    void this.keycloak.register({ redirectUri: location.origin + retour, locale: 'fr' });
  }

  /** Déconnecte puis rouvre la connexion avec un autre identifiant, en revenant à la même page. */
  changerDeCompte(identifiant: string, retour: string): void {
    const params = new URLSearchParams({ compte: identifiant, retour });
    effacerJetons();
    void this.keycloak.logout({ redirectUri: `${location.origin}/bienvenue?${params}` });
  }

  /** L'identité appartient à Keycloak : la modification se fait sur sa page sécurisée, puis revient au profil. */
  modifierProfil(): void {
    void this.keycloak.login({ action: 'UPDATE_PROFILE', redirectUri: `${location.origin}/profil`, locale: 'fr' });
  }

  changerMotDePasse(): void {
    void this.keycloak.login({ action: 'UPDATE_PASSWORD', redirectUri: `${location.origin}/profil`, locale: 'fr' });
  }

  deconnecter(): void {
    effacerJetons();
    void this.keycloak.logout({ redirectUri: `${location.origin}/bienvenue` });
  }

  async jeton(): Promise<string | undefined> {
    try {
      await this.keycloak.updateToken(30);
    } catch {
      this.connecter(undefined, location.pathname + location.search);
    }
    return this.keycloak.token;
  }
}

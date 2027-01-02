import { Injectable, computed, signal } from '@angular/core';
import Keycloak from 'keycloak-js';
import { effacerJetons, garderJetons, lireJetons } from '../storage/jetons.storage';

const ROLE = 'gestionnaire_sinistre';

/** Connexion OpenID Connect (Authorization Code + PKCE), sur un realm propre à Indemnia : aucun compte commun avec Novaria. */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private keycloak!: Keycloak;
  private readonly _connecte = signal(false);
  readonly indisponible = signal(false);
  readonly connecte = this._connecte.asReadonly();
  readonly autorise = computed(() => this.connecte() && this.keycloak.hasRealmRole(ROLE));
  readonly nom = computed(() => (this.connecte() ? (this.keycloak.tokenParsed?.['name'] as string) : ''));

  async demarrer(): Promise<void> {
    const jetons = lireJetons();
    try {
      const { authentification } = (await (await fetch('/configuration.json')).json()) as { authentification: string };
      this.keycloak = new Keycloak({ url: authentification, realm: 'indemnia', clientId: 'indemnia-web' });
      this.keycloak.onAuthSuccess = () => garderJetons(this.keycloak);
      this.keycloak.onAuthRefreshSuccess = () => garderJetons(this.keycloak);
      this.keycloak.onAuthLogout = () => effacerJetons();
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

  connecter(retour = '/'): void {
    void this.keycloak.login({ redirectUri: location.origin + retour, locale: 'fr' });
  }

  deconnecter(): void {
    effacerJetons();
    void this.keycloak.logout({ redirectUri: `${location.origin}/connexion` });
  }

  async jeton(): Promise<string | undefined> {
    try {
      await this.keycloak.updateToken(30);
    } catch {
      this.connecter(location.pathname + location.search);
    }
    return this.keycloak.token;
  }
}

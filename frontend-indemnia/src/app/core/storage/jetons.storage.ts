const CLE = 'indemnia.jetons';

/** Les trois jetons dont keycloak-js a besoin pour reprendre la session. */
export interface Jetons {
  token: string;
  refreshToken: string;
  idToken?: string;
}

/** Le sessionStorage est propre à l'onglet : les jetons survivent au rechargement, pas à la fermeture. */
export function garderJetons({ token, refreshToken, idToken }: Partial<Jetons>): void {
  if (token && refreshToken) {
    sessionStorage.setItem(CLE, JSON.stringify({ token, refreshToken, idToken }));
  }
}

export function lireJetons(): Jetons | null {
  try {
    const jetons = JSON.parse(sessionStorage.getItem(CLE) ?? 'null') as Partial<Jetons> | null;
    return jetons?.token && jetons.refreshToken ? (jetons as Jetons) : null;
  } catch {
    return null;
  }
}

export function effacerJetons(): void {
  sessionStorage.removeItem(CLE);
}

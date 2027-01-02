import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { firstValueFrom } from 'rxjs';

type Parametres = Record<string, string | number | boolean>;

@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);

  lire<T>(url: string, params: Parametres = {}): Promise<T> {
    const utiles = Object.fromEntries(Object.entries(params).filter(([, v]) => v !== ''));
    return firstValueFrom(this.http.get<T>(`/api/v1/${url}`, { params: utiles }));
  }

  telecharger(url: string): Promise<Blob> {
    return firstValueFrom(this.http.get(`/api/v1/${url}`, { responseType: 'blob' }));
  }

  envoyer<T>(url: string, corps: unknown = {}): Promise<T> {
    return firstValueFrom(this.http.post<T>(`/api/v1/${url}`, corps));
  }
}

/** Traduit une erreur technique ou métier (Problem Details) en phrase lisible. */
export function messageErreur(erreur: unknown): string {
  if (!(erreur instanceof HttpErrorResponse)) {
    return 'Une erreur inattendue est survenue. Réessayez.';
  }
  const probleme = erreur.error as { detail?: string; champs?: Record<string, string> } | null;
  if (probleme?.champs) {
    return `${probleme.detail} ${Object.values(probleme.champs).join('. ')}`;
  }
  if (erreur.status === 0 || erreur.status >= 502) {
    return 'Ce service ne répond pas pour le moment. Réessayez dans quelques instants.';
  }
  if (erreur.status === 429) {
    return 'Trop de demandes en peu de temps. Patientez une minute puis réessayez.';
  }
  if (erreur.status === 403) {
    return "Votre rôle ne permet pas d'effectuer cette action.";
  }
  return probleme?.detail ?? 'Une erreur inattendue est survenue. Réessayez.';
}

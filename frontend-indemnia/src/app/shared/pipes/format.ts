import { Pipe, PipeTransform } from '@angular/core';

const EUROS = new Intl.NumberFormat('fr-FR', { style: 'currency', currency: 'EUR' });
const JOUR = new Intl.DateTimeFormat('fr-FR', { day: 'numeric', month: 'short', year: 'numeric' });
const INSTANT = new Intl.DateTimeFormat('fr-FR', { day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit' });

@Pipe({ name: 'euros' })
export class EurosPipe implements PipeTransform {
  transform(valeur: number | null | undefined): string {
    return valeur == null ? '–' : EUROS.format(valeur);
  }
}

@Pipe({ name: 'jour' })
export class JourPipe implements PipeTransform {
  transform(valeur: string | null | undefined, avecHeure = false): string {
    if (!valeur) return '–';
    // Une date seule est interprétée en heure locale, sinon elle peut reculer d'un jour
    const date = new Date(valeur.length === 10 ? `${valeur}T00:00` : valeur);
    return (avecHeure ? INSTANT : JOUR).format(date);
  }
}

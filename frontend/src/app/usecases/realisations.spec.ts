import { REALISATIONS } from './realisations';
import { SOMMAIRE } from './sommaire';

describe('Use cases', () => {
  it('explique chaque ligne du CV côté métier et côté technique', () => {
    expect(REALISATIONS.every((r) => r.cv && r.metier && r.technique)).toBe(true);
  });

  it('liste chaque fiche une seule fois dans le menu', () => {
    const menu = SOMMAIRE.flatMap((g) => g.fiches.map((f) => f.id));
    expect([...menu].sort()).toEqual(REALISATIONS.map((r) => r.id).sort());
  });

  it('illustre chaque réalisation par un ou deux exemples', () => {
    for (const r of REALISATIONS) {
      expect(r.exemples.length, r.titre).toBeGreaterThanOrEqual(1);
      expect(r.exemples.length, r.titre).toBeLessThanOrEqual(2);
    }
    expect(new Set(REALISATIONS.map((r) => r.id)).size).toBe(REALISATIONS.length);
  });

  it('explique la règle métier à chaque étape des parcours d\'assurance', () => {
    for (const id of ['souscription', 'sinistres', 'impayes']) {
      const exemples = REALISATIONS.find((r) => r.id === id)!.exemples;
      expect(exemples.flatMap((e) => e.etapes).every((s) => !!s.metier), id).toBe(true);
      expect(exemples.every((e) => !!e.lexique?.length), id).toBe(true);
    }
  });

  it('illustre chaque notion de Spring Batch par un cas concret', () => {
    const notions = REALISATIONS.find((r) => r.id === 'spring-batch')!.notions!;
    expect(notions.every((n) => n.role && n.cas)).toBe(true);
    expect(new Set(notions.map((n) => n.terme)).size).toBe(notions.length);
  });

  it('relie chaque étape à un composant existant du schéma', () => {
    for (const e of REALISATIONS.flatMap((r) => r.exemples)) {
      expect(e.etapes.every((s) => s.noeud >= 0 && s.noeud < e.schema.length), e.titre).toBe(true);
      expect(new Set(e.etapes.map((s) => s.titre)).size, e.titre).toBe(e.etapes.length);
    }
  });
});

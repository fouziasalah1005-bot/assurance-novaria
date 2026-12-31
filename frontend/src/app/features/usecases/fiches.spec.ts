import { Role } from '../../core/services/auth.service';
import { FICHES } from './fiches';
import { SOMMAIRE } from './sommaire';

const ROLES: Role[] = ['assure', 'gestionnaire'];
const ECRANS_RESERVES: Record<Role, string[]> = { assure: ['/traitements'], gestionnaire: ['/souscription', '/devis', '/sinistres/declarer'] };

describe('Use cases', () => {
  for (const role of ROLES) {
    const exemples = FICHES[role].flatMap((f) => f.exemples);

    it(`${role} : le menu reprend chaque fiche, dans le même ordre`, () => {
      expect(SOMMAIRE[role].map((f) => [f.id, f.titre])).toEqual(FICHES[role].map((f) => [f.id, f.titre]));
    });

    it(`${role} : chaque étape a sa règle métier et sa place dans le schéma`, () => {
      for (const e of exemples) {
        expect(e.etapes.every((s) => s.metier && s.noeud >= 0 && s.noeud < e.schema.length), e.titre).toBe(true);
        expect(new Set(e.etapes.map((s) => s.titre)).size, e.titre).toBe(e.etapes.length);
        expect(e.lexique.length, e.titre).toBeGreaterThan(0);
      }
    });

    it(`${role} : aucun exemple n'ouvre un écran réservé à l'autre espace`, () => {
      expect(exemples.filter((e) => ECRANS_RESERVES[role].includes(e.ecran.lien))).toEqual([]);
    });
  }

  it('ne partage aucune fiche entre les deux espaces', () => {
    const ids = ROLES.flatMap((r) => FICHES[r].map((f) => f.id));
    expect(new Set(ids).size).toBe(ids.length);
  });

  it('parle du métier, pas de la technique', () => {
    expect(JSON.stringify(FICHES)).not.toMatch(/angular|spring|kafka|kong|docker|kubernetes|api\b|scrum|sprint|webhook|-service|postgres|batch/i);
  });
});

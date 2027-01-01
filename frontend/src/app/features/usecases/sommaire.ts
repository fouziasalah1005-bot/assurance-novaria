import { Role } from '../../core/services/auth.service';

/** Menu des use cases de chaque espace, séparé des fiches pour ne pas alourdir le premier chargement. */
export const SOMMAIRE: Record<Role, { id: string; titre: string }[]> = {
  assure: [
    { id: 'tarif', titre: 'Obtenir un prix' }, { id: 'souscription', titre: 'Souscrire un contrat' }, { id: 'avenant', titre: 'Modifier son contrat' },
    { id: 'sinistres', titre: 'Déclarer un sinistre' },
    { id: 'impayes', titre: 'Payer ses cotisations' }, { id: 'chatbot', titre: 'Poser une question' },
  ],
  gestionnaire: [
    { id: 'pilotage', titre: 'Suivre le portefeuille' }, { id: 'instruction', titre: 'Instruire un sinistre' },
    { id: 'quittancement', titre: 'Générer les quittances' },
  ],
};

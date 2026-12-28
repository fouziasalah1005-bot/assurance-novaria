import { EXEMPLES } from '../coeur/exemples';
import { Realisation } from './modele';

/** Une fiche par ligne du CV : le besoin métier, la réponse technique, puis un ou deux cas concrets. L'ordre du menu est dans sommaire.ts. */
export const REALISATIONS: Realisation[] = [
  {
    id: 'souscription', titre: 'Parcours de souscription',
    apport: 'De la première simulation au contrat signé : ce que fait l’assuré, et la règle d’assurance qui explique chaque étape.',
    cv: 'Parcours de souscription en ligne de bout en bout : devis, souscription, signature électronique',
    metier: 'L’assuré veut un prix clair et un contrat sans se déplacer. L’assureur veut écarter les risques hors critères, respecter son prix pendant 30 jours et garder une preuve de l’accord.',
    technique: 'souscription-service calcule le tarif et gère le devis. À l’acceptation, il appelle contrat-service en REST, qui crée le contrat et envoie le code de signature. L’adresse interne n’est pas exposée par Kong.',
    technologies: ['Angular', 'Spring Boot', 'PostgreSQL', 'Kafka'],
    exemples: [
      {
        titre: 'Assurer son logement', acteur: 'Claire, locataire',
        situation: 'Claire emménage dans un appartement de 45 m². Son propriétaire lui demande une attestation d’assurance : un locataire doit être assuré.',
        schema: ['Besoin', 'Tarif', 'Devis', 'Contrat', 'Signature'],
        etapes: [
          { noeud: 0, titre: 'Décrire le risque', detail: 'Appartement, locataire, 45 m², 12 000 € de biens, aucun sinistre sur 3 ans.',
            metier: 'L’assureur fixe son prix sur ces déclarations. Une fausse déclaration volontaire peut entraîner la nullité du contrat.' },
          { noeud: 1, titre: 'Vérifier que le risque est acceptable', detail: 'Son dossier respecte tous les critères, le calcul peut continuer.',
            metier: 'Refus en ligne au-delà de 300 m², à partir de 4 sinistres sur 3 ans, ou après une résiliation pour non-paiement dans les 24 derniers mois.' },
          { noeud: 1, titre: 'Choisir une formule', detail: 'Claire prend Confort : le vol est couvert, avec 200 € de franchise.',
            metier: 'Prix : 60 € de base + 99 € pour la surface + 5 € pour les biens, puis 5 % de frais mensuels et 9 % de taxes, soit 15,64 € par mois.' },
          { noeud: 2, titre: 'Enregistrer le devis', detail: 'Le devis reçoit un numéro et reste disponible dans « Mes devis ».',
            metier: 'Le devis engage l’assureur sur ce prix pendant 30 jours. Il n’engage pas Claire.' },
          { noeud: 3, titre: 'Vérifier et accepter', detail: 'Elle relit garanties et franchise, choisit la date de début et donne son IBAN.',
            metier: 'L’assuré doit être informé avant de s’engager. Le début se choisit entre aujourd’hui et dans 60 jours, et un devis ne crée qu’un seul contrat.' },
          { noeud: 4, titre: 'Signer avec un code', detail: 'Elle saisit le code à 6 chiffres reçu : le contrat passe de « À signer » à « Actif ».',
            metier: 'Le code prouve son accord : 10 minutes, 3 essais. Une signature tardive décale le début du contrat, car la garantie n’est jamais rétroactive.' },
        ],
        resultat: 'Le contrat est signé en ligne. Les services sinistres et quittances sont prévenus : Claire pourra déclarer un sinistre et sera facturée.',
        lexique: [
          { terme: 'Risque', sens: 'ce que l’on assure, avec tout ce qui peut provoquer un sinistre.' },
          { terme: 'Prime', sens: 'le prix de l’assurance, taxes comprises. On dit aussi cotisation.' },
          { terme: 'Garantie', sens: 'un évènement couvert par le contrat, comme le vol ou l’incendie.' },
          { terme: 'Franchise', sens: 'la part des dommages qui reste à la charge de l’assuré.' },
        ],
        code: {
          fichier: 'backend/souscription-service/src/main/java/fr/novaria/iard/souscription/service/SouscriptionService.java',
          extrait: `Devis source = devis.utiliser(demande.devisId(), assure);
ContratCreeDto contrat = contrats.creer(mapper.versDemandeContrat(source, ibanFin, demande.dateEffet()), assure);
source.setContratId(contrat.id());`,
        },
        ecran: { libelle: 'Vivre ce parcours prérempli', lien: '/souscription', params: { exemple: 'locataire' }, role: 'assure' },
        direct: { requete: { methode: 'POST', url: 'souscriptions/tarification', corps: EXEMPLES['locataire'] } },
      },
      {
        titre: 'Reprendre un devis, puis changer d’avis', acteur: 'Karim, jeune conducteur',
        situation: 'Karim a 20 ans et vient d’acheter une Clio. Il veut comparer avant de signer, et garder le droit de se raviser.',
        schema: ['Simulation', 'Devis', 'Contrat actif', 'Renonciation'],
        etapes: [
          { noeud: 0, titre: 'Simuler depuis l’accueil', detail: 'Il compare Au tiers, Tiers étendu et Tous risques.',
            metier: 'La responsabilité civile est obligatoire pour tout véhicule : elle est donc dans les trois formules. Son permis de 6 mois ajoute une surprime de 100 %.' },
          { noeud: 1, titre: 'Garder le devis', detail: 'Il enregistre « Tiers étendu » et quitte l’application pour réfléchir.',
            metier: 'Le prix est garanti 30 jours. Ensuite le devis expire et le tarif doit être recalculé.' },
          { noeud: 1, titre: 'Le reprendre plus tard', detail: 'Dans « Mes devis », il arrive directement au récapitulatif, avec ses réponses et son prix.',
            metier: 'Seul un devis valable peut être signé. Un devis déjà utilisé ne peut pas créer un deuxième contrat.' },
          { noeud: 2, titre: 'Signer', detail: 'Le contrat devient actif après la saisie du code.',
            metier: 'Le contrat engage alors les deux parties : l’assureur couvre, l’assuré paie.' },
          { noeud: 3, titre: 'Renoncer', detail: 'Trois jours après, il trouve une autre solution et renonce depuis la fiche du contrat.',
            metier: 'Un contrat vendu à distance ouvre 14 jours pour renoncer, sans motif. Après ce délai, il faut attendre un an pour résilier à tout moment.' },
        ],
        resultat: 'Le contrat prend fin le jour même, avec le motif « Renonciation dans les 14 jours ».',
        lexique: [
          { terme: 'Responsabilité civile', sens: 'elle paie les dommages causés aux autres, pas ceux de l’assuré.' },
          { terme: 'Surprime novice', sens: 'une majoration pour les jeunes permis, réduite chaque année puis supprimée après 3 ans.' },
          { terme: 'Renonciation', sens: 'l’annulation dans les 14 jours, à ne pas confondre avec la résiliation, qui vient plus tard.' },
        ],
        code: {
          fichier: 'backend/souscription-service/src/main/java/fr/novaria/iard/souscription/service/DevisService.java',
          extrait: `switch (statut(source, LocalDate.now(horloge))) {
    case TRANSFORME -> throw new DevisIndisponibleException("DEVIS_DEJA_UTILISE",
            "Ce devis a déjà donné lieu à un contrat.");
    case EXPIRE -> throw new DevisIndisponibleException("DEVIS_EXPIRE",
            "Ce devis a expiré : refaites une simulation pour obtenir un prix à jour.");
    case VALIDE -> { /* rattaché au contrat dès que celui-ci est créé */ }
}`,
        },
        ecran: { libelle: 'Ouvrir Mes devis', lien: '/devis', role: 'assure' },
        direct: { requete: { methode: 'GET', url: 'devis' }, role: 'assure' },
      },
    ],
  },
  {
    id: 'sinistres', titre: 'Gestion des sinistres',
    apport: 'De la déclaration à l’indemnité : comment l’assureur vérifie la garantie, évalue les dommages et décide.',
    cv: 'API de déclaration de sinistres, espace gestionnaire de pilotage des sinistres',
    metier: 'L’assuré doit déclarer vite et savoir où en est son dossier. Le gestionnaire doit vérifier la garantie, évaluer les dommages et justifier chaque décision.',
    technique: 'sinistre-service analyse la couverture sur sa copie locale du contrat. Le dossier est une machine à états : une transition interdite renvoie 422. Chaque étape publie un évènement Kafka.',
    technologies: ['Angular', 'Spring Boot', 'PostgreSQL', 'Kafka'],
    exemples: [
      {
        titre: 'Indemniser un dégât des eaux', acteur: 'Claire, assurée, puis Sophie, gestionnaire',
        situation: 'Une fuite abîme le parquet de Claire. Son contrat habitation Confort couvre le dégât des eaux, avec 200 € de franchise.',
        schema: ['Déclaration', 'Garantie', 'Instruction', 'Expertise', 'Indemnité'],
        etapes: [
          { noeud: 0, titre: 'Déclarer', detail: 'Claire indique la date, le lieu, les circonstances et un montant estimé de 1 300 €.',
            metier: 'L’assuré a 5 jours ouvrés pour déclarer, et 2 pour un vol. Un retard est signalé au gestionnaire, mais n’entraîne pas de refus automatique.' },
          { noeud: 1, titre: 'Vérifier la garantie', detail: 'L’application analyse le contrat et conclut « Garantie acquise ».',
            metier: 'Quatre contrôles à la date du sinistre : le contrat a commencé, il n’est pas terminé, il n’est pas suspendu, et la formule couvre cet évènement.' },
          { noeud: 2, titre: 'Instruire le dossier', detail: 'Sophie prend le dossier en charge et étudie les pièces.',
            metier: 'L’analyse automatique prépare le travail. La décision revient toujours à un gestionnaire.' },
          { noeud: 3, titre: 'Évaluer les dommages', detail: 'L’expert retient 1 200 € de dommages et 10 % de vétusté.',
            metier: 'L’assureur rembourse la valeur du bien au jour du sinistre : l’usure est déduite.' },
          { noeud: 4, titre: 'Calculer et verser', detail: 'Sophie accepte, puis indique que l’indemnité est versée. Claire est prévenue à chaque étape.',
            metier: '1 200 € − 10 % de vétusté = 1 080 €, moins 200 € de franchise, soit 880 €. Une indemnité n’est jamais négative.' },
        ],
        resultat: 'Claire reçoit 880 € et retrouve chaque étape, avec sa date, dans l’historique du dossier.',
        lexique: [
          { terme: 'Sinistre', sens: 'un évènement qui cause un dommage et peut faire jouer une garantie.' },
          { terme: 'Instruction', sens: 'l’étude du dossier par le gestionnaire avant sa décision.' },
          { terme: 'Vétusté', sens: 'la perte de valeur d’un bien à cause de son âge ou de son usure.' },
          { terme: 'Indemnité', sens: 'la somme versée à l’assuré pour réparer le dommage.' },
        ],
        code: {
          fichier: 'backend/sinistre-service/src/main/java/fr/novaria/iard/sinistre/service/InstructionService.java',
          extrait: `BigDecimal valeur = dommages.multiply(BigDecimal.valueOf(100L - vetuste))
        .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
return valeur.subtract(franchise).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);`,
        },
        ecran: { libelle: 'Déclarer un dégât des eaux', lien: '/sinistres/declarer', params: { exemple: 'degat-des-eaux' }, role: 'assure' },
        direct: { requete: { methode: 'GET', url: 'sinistres/types' } },
      },
      {
        titre: 'Refuser un vol non garanti', acteur: 'Karim, assuré « Au tiers », puis Sophie',
        situation: 'La voiture de Karim est volée. Sa formule « Au tiers » couvre les dommages causés aux autres, pas le vol.',
        schema: ['Déclaration', 'Garantie', 'Instruction', 'Refus motivé'],
        etapes: [
          { noeud: 0, titre: 'Déclarer le vol', detail: 'Karim déclare le lendemain, après avoir porté plainte.',
            metier: 'Le délai est de 2 jours ouvrés pour un vol. Le dépôt de plainte est demandé par l’assureur.' },
          { noeud: 1, titre: 'Constater l’absence de garantie', detail: 'L’analyse signale que la formule n’inclut pas la garantie vol.',
            metier: 'L’assureur ne paie que les évènements prévus au contrat. Une garantie absente ne peut pas être ajoutée après le sinistre.' },
          { noeud: 2, titre: 'Étudier quand même le dossier', detail: 'Le dossier apparaît « Garantie non acquise » dans le pilotage de Sophie.',
            metier: 'La déclaration est toujours enregistrée : l’assuré a droit à une réponse.' },
          { noeud: 3, titre: 'Refuser avec un motif', detail: 'Sophie explique sa décision. Sans motif, l’application bloque le refus.',
            metier: 'Accepter est impossible tant que la garantie n’est pas acquise, et un dossier refusé ne change plus d’état.' },
        ],
        resultat: 'Karim n’est pas indemnisé, mais il reçoit une décision claire et motivée.',
        lexique: [
          { terme: 'Garantie acquise', sens: 'le contrat couvrait bien cet évènement à la date du sinistre.' },
          { terme: 'Au tiers', sens: 'la formule minimale : elle répare les dommages causés aux autres.' },
          { terme: 'Date de survenance', sens: 'le jour où le sinistre a eu lieu, à distinguer du jour de déclaration.' },
        ],
        code: {
          fichier: 'backend/sinistre-service/src/main/java/fr/novaria/iard/sinistre/service/AnalyseCouvertureService.java',
          extrait: `if (suspenduLe(contrat, survenance)) {
    return "Garanties suspendues pour impayé à la date du sinistre.";
}
if (!Set.of(contrat.getGaranties().split(",")).contains(type.getGarantie())) {
    return "La formule souscrite n'inclut pas la garantie nécessaire (%s).".formatted(type.getLibelle());
}`,
        },
        ecran: { libelle: 'Voir les sinistres', lien: '/sinistres', role: 'gestionnaire' },
      },
    ],
  },
  {
    id: 'impayes', titre: 'Gestion des impayés',
    apport: 'Que se passe-t-il quand une cotisation n’est pas payée ? Une procédure par étapes, avec des délais qui protègent l’assuré.',
    cv: 'Pilotage du quittancement et règles de gestion métier',
    metier: 'L’assureur doit être payé, mais ne peut pas couper les garanties sans avertir. La procédure suit donc des délais précis : mise en demeure, suspension, puis résiliation.',
    technique: 'Un job Spring Batch examine les quittances chaque nuit. Il publie GARANTIES_SUSPENDUES sur Kafka ; contrat-service suspend le contrat, puis le rétablit après le paiement.',
    technologies: ['Spring Batch', 'Spring Boot', 'Kafka', 'PostgreSQL'],
    exemples: [
      {
        titre: 'Régulariser pour retrouver ses garanties', acteur: 'Karim, assuré auto',
        situation: 'Karim a oublié une échéance de 47,08 €. Il s’en rend compte quand ses garanties sont suspendues.',
        schema: ['Échéance', 'Mise en demeure', 'Suspension', 'Paiement'],
        etapes: [
          { noeud: 0, titre: 'L’échéance passe', detail: 'La quittance reste « À payer ». Rien d’autre ne change pour le moment.',
            metier: 'L’assuré dispose de 10 jours après l’échéance avant toute procédure.' },
          { noeud: 1, titre: 'Mise en demeure', detail: 'Le traitement de nuit fait avancer le dossier et prévient Karim.',
            metier: 'C’est un avertissement officiel, obligatoire avant toute sanction. Les garanties restent actives pendant 30 jours.' },
          { noeud: 2, titre: 'Suspension des garanties', detail: 'Le délai de 30 jours est dépassé : le contrat passe à « Suspendu ».',
            metier: 'Le contrat existe toujours et la cotisation reste due, mais un sinistre survenu pendant la suspension n’est pas garanti.' },
          { noeud: 3, titre: 'Paiement', detail: 'Karim règle depuis « Mes paiements » : le contrat redevient actif.',
            metier: 'Les garanties reprennent le lendemain, une fois toutes les quittances suspendues réglées. Un sinistre survenu avant reste non garanti, même s’il est déclaré après le paiement.' },
        ],
        resultat: 'Karim est de nouveau couvert, sans signer un nouveau contrat.',
        lexique: [
          { terme: 'Quittance', sens: 'le document qui indique la somme due pour une période du contrat.' },
          { terme: 'Échéance', sens: 'la date à laquelle la cotisation doit être payée.' },
          { terme: 'Mise en demeure', sens: 'le courrier officiel qui demande de payer dans un délai précis.' },
          { terme: 'Suspension', sens: 'l’arrêt temporaire des garanties, sans fin du contrat.' },
        ],
        code: {
          fichier: 'backend/quittance-service/src/main/java/fr/novaria/iard/quittance/service/QuittanceService.java',
          extrait: `if (suspendait && !quittances.existsByContratIdAndStatut(quittance.getContratId(),
        StatutQuittance.GARANTIES_SUSPENDUES)) {
    publier("IMPAYES_REGULARISES", quittance, jour);
}`,
        },
        ecran: { libelle: 'Ouvrir Mes paiements', lien: '/quittances', role: 'assure' },
        direct: { requete: { methode: 'GET', url: 'quittances?taille=5' }, role: 'assure' },
      },
      {
        titre: 'Aller jusqu’à la résiliation', acteur: 'Un assuré qui ne répond pas',
        situation: 'Malgré la mise en demeure puis la suspension, la cotisation n’est toujours pas payée.',
        schema: ['Suspension', 'Délai de 10 jours', 'Résiliation', 'Conséquences'],
        etapes: [
          { noeud: 0, titre: 'Garanties suspendues', detail: 'L’assuré n’est plus couvert, mais il peut encore payer en ligne.',
            metier: 'La suspension laisse une dernière chance de régulariser avant la fin du contrat.' },
          { noeud: 1, titre: 'Dernier délai', detail: 'Le traitement vérifie la date chaque nuit.',
            metier: 'La résiliation intervient plus de 10 jours après la suspension, soit au moins 50 jours après l’échéance.' },
          { noeud: 2, titre: 'Résiliation', detail: 'L’assureur met fin au contrat, avec le motif « Non-paiement ».',
            metier: 'Un dossier n’avance que d’une étape par traitement : même très en retard, il ne saute jamais un délai.' },
          { noeud: 3, titre: 'Après la résiliation', detail: 'Le paiement en ligne est bloqué : l’assuré doit contacter un gestionnaire.',
            metier: 'La dette reste due. Pendant 24 mois, cette résiliation empêche aussi une nouvelle souscription en ligne.' },
        ],
        resultat: 'Le contrat est terminé, et chaque délai a été respecté.',
        lexique: [
          { terme: 'Résiliation', sens: 'la fin définitive du contrat.' },
          { terme: 'Recouvrement', sens: 'les démarches pour obtenir le paiement d’une somme due.' },
          { terme: 'Régularisation', sens: 'le paiement en retard qui remet le dossier en ordre.' },
        ],
        code: {
          fichier: 'backend/quittance-service/src/main/java/fr/novaria/iard/quittance/service/RelanceService.java',
          extrait: `case GARANTIES_SUSPENDUES -> {
    if (jour.isAfter(quittance.getSuspendueLe().plusDays(JOURS_AVANT_RESILIATION))) {
        quittance.setStatut(StatutQuittance.RESILIATION);
        return true;
    }
}`,
        },
        ecran: { libelle: 'Voir le traitement des relances', lien: '/traitements', role: 'gestionnaire' },
      },
    ],
  },
  {
    id: 'api-rest', titre: 'API REST Spring Boot',
    apport: 'Les règles d’assurance sont appliquées côté serveur et exposées par des API claires, avec des erreurs compréhensibles.',
    cv: 'Développement des API REST avec Spring Boot : souscription, déclaration de sinistres, gestion des contrats',
    metier: 'Le prix et les refus engagent l’assureur : ils doivent être calculés au même endroit, quel que soit l’écran, et le refus doit être expliqué au client.',
    technique: 'Bean Validation contrôle la saisie (400), le service applique les règles métier (422), un @RestControllerAdvice met les erreurs au format Problem Details. JPA et Hibernate gèrent les données.',
    technologies: ['Spring Boot', 'Spring Data JPA', 'Hibernate', 'PostgreSQL'],
    exemples: [
      {
        titre: 'Tarifer un jeune conducteur', acteur: 'Karim, 20 ans, permis depuis 6 mois',
        situation: 'Karim veut assurer sa Clio. Le tarif doit refléter le risque sans pénaliser à vie.',
        schema: ['Navigateur', 'API souscriptions', 'Moteur de tarif'],
        etapes: [
          { noeud: 0, titre: 'Demande de prix', detail: 'POST /api/souscriptions/tarification avec le véhicule et le profil.' },
          { noeud: 1, titre: 'Validation', detail: 'Une saisie incorrecte est refusée avec un code 400 et la liste des champs.' },
          { noeud: 2, titre: 'Surprime novice', detail: '+100 % la 1re année de permis, +50 % la 2e, +25 % la 3e, puis plus rien.' },
        ],
        resultat: 'Le prix est renvoyé avec l’impact en euros de chaque critère.',
        code: {
          fichier: 'backend/souscription-service/src/main/java/fr/novaria/iard/souscription/service/TarificationService.java',
          extrait: `static BigDecimal surprimeNovice(LocalDate datePermis, LocalDate aujourdhui) {
    return new BigDecimal(switch (Period.between(datePermis, aujourdhui).getYears()) {
        case 0 -> "2.00";
        case 1 -> "1.50";
        case 2 -> "1.25";
        default -> "1.00";
    });
}`,
        },
        ecran: { libelle: 'Voir ce devis dans le parcours', lien: '/souscription', params: { exemple: 'novice' }, role: 'assure' },
        direct: { requete: { methode: 'POST', url: 'souscriptions/tarification', corps: EXEMPLES['novice'] } },
      },
      {
        titre: 'Refuser un risque hors critères', acteur: 'Un conducteur avec 1,80 de malus',
        situation: 'Au-delà de 1,50 de malus, la souscription en ligne n’est pas autorisée.',
        schema: ['Navigateur', 'API souscriptions', 'Moteur de tarif'],
        etapes: [
          { noeud: 0, titre: 'Demande de prix', detail: 'La saisie est valide : le malus maximal légal est de 3,50.' },
          { noeud: 2, titre: 'Règle de souscription', detail: 'Le moteur constate un malus supérieur à 1,50.' },
          { noeud: 1, titre: 'Réponse 422', detail: 'L’erreur suit le format standard Problem Details, avec un code métier et une phrase lisible.' },
        ],
        resultat: 'Le conducteur sait pourquoi il est refusé ; aucun devis n’est créé.',
        direct: { requete: { methode: 'POST', url: 'souscriptions/tarification', corps: EXEMPLES['malus'], attendu: '422' } },
        ecran: { libelle: 'Voir le refus dans le parcours', lien: '/souscription', params: { exemple: 'malus' }, role: 'assure' },
      },
    ],
  },
  {
    id: 'chatbot', titre: 'Chatbot pour les assurés',
    apport: 'Il répond aux questions fréquentes et consulte les dossiers de la personne connectée, sans envoyer de données à un service externe.',
    cv: 'Développement d’un chatbot pour répondre aux questions des assurés',
    metier: 'Beaucoup d’appels portent sur les mêmes questions : franchise, délais, suivi de dossier. Le chatbot y répond à toute heure et laisse les cas complexes aux conseillers.',
    technique: 'Les mots de la question sont nettoyés, pondérés par TF-IDF et comparés à une base de réponses. Sous un seuil de confiance, il propose des sujets. L’identité vient du jeton, jamais du texte saisi.',
    technologies: ['Spring Boot', 'Analyse de similarité', 'Angular'],
    exemples: [
      {
        titre: 'Expliquer une notion', acteur: 'Claire, assurée',
        situation: 'Claire ne comprend pas le mot « franchise » sur son contrat.',
        schema: ['Chatbot', 'communication-service', 'Base de réponses'],
        etapes: [
          { noeud: 0, titre: 'Question libre', detail: '« C’est quoi la franchise ? »' },
          { noeud: 1, titre: 'Reconnaissance du sujet', detail: 'Accents et mots vides retirés, chaque mot est pondéré selon sa rareté.' },
          { noeud: 2, titre: 'Réponse avec exemple', detail: 'Le texte est accompagné d’un bouton vers l’écran utile.' },
        ],
        resultat: 'Si la question n’est pas comprise, le chatbot le dit et propose des sujets au lieu d’inventer.',
        direct: { requete: { methode: 'POST', url: 'communication/chatbot', corps: { question: "C'est quoi la franchise ?" } } },
      },
      {
        titre: 'Suivre un dossier personnel', acteur: 'Claire, assurée',
        situation: 'Claire veut savoir où en est sa collision, sans appeler un conseiller.',
        schema: ['Chatbot', 'communication-service', 'Dossiers reçus par Kafka'],
        etapes: [
          { noeud: 0, titre: 'Question', detail: '« Où en est mon sinistre ? »' },
          { noeud: 1, titre: 'Identité', detail: 'L’identifiant vient du jeton de connexion, jamais de la question.' },
          { noeud: 2, titre: 'Lecture des statuts', detail: 'Seuls les dossiers de Claire sont consultés.' },
        ],
        resultat: 'Claire obtient l’état de ses dossiers. Demander la référence d’un autre assuré renvoie « introuvable ».',
        direct: { requete: { methode: 'POST', url: 'communication/chatbot', corps: { question: 'Où en est mon sinistre ?' } }, role: 'assure' },
      },
    ],
  },
  {
    id: 'micro-services', titre: 'Architecture micro-services',
    apport: 'Cinq services autonomes, chacun avec sa base de données : souscription, contrats, sinistres, quittances et communication.',
    cv: 'Conception et développement d’une architecture micro-services avec Spring Boot',
    metier: 'Souscription, contrats, sinistres et cotisations n’évoluent pas au même rythme. Une panne ou une livraison sur l’un ne doit pas arrêter les autres.',
    technique: 'Un service et une base PostgreSQL par domaine. REST quand la réponse est attendue tout de suite, Kafka quand elle peut suivre. Dans chaque service : controller, service, repository, DTO et mapper.',
    technologies: ['Java 21', 'Spring Boot', 'PostgreSQL', 'Kong'],
    exemples: [
      {
        titre: 'Déclarer pendant une panne', acteur: 'Claire, assurée',
        situation: 'Le service des contrats est en maintenance au moment où Claire subit un dégât des eaux.',
        schema: ['API sinistres', 'Copie locale des contrats', 'Base sinistre'],
        etapes: [
          { noeud: 1, titre: 'Avant la panne', detail: 'Chaque contrat signé a été recopié dans sinistre-service grâce à Kafka.' },
          { noeud: 0, titre: 'Pendant la panne', detail: 'L’API sinistres vérifie la couverture sur sa copie, sans appeler contrat-service.' },
          { noeud: 2, titre: 'Enregistrement', detail: 'La déclaration est conservée dans la base du service.' },
        ],
        resultat: 'La panne d’un service n’empêche pas l’API des sinistres d’accepter une déclaration.',
        code: {
          fichier: 'backend/sinistre-service/src/main/java/fr/novaria/iard/sinistre/kafka/ContratConsommateur.java',
          extrait: `@KafkaListener(topics = Topics.CONTRATS)
void recevoir(Evenement evenement) {
    contrats.synchroniser(lecteur.donnees(evenement, ContratEvenement.class), evenement.date());
}`,
        },
        ecran: { libelle: 'Déclarer un dégât des eaux', lien: '/sinistres/declarer', params: { exemple: 'degat-des-eaux' }, role: 'assure' },
      },
      {
        titre: 'Passer du devis au contrat', acteur: 'Claire, assurée',
        situation: 'Claire accepte son devis. Le prix et le devis relèvent de la souscription, la signature et la suite relèvent du contrat.',
        schema: ['souscription-service', 'Appel REST', 'contrat-service'],
        etapes: [
          { noeud: 0, titre: 'Contrôler la demande', detail: 'Devis encore valable, date de début et IBAN corrects : le devis est consommé.' },
          { noeud: 1, titre: 'Appeler contrat-service', detail: 'L’appel est synchrone : il transmet les conditions acceptées et attend la réponse, 5 secondes au plus.' },
          { noeud: 2, titre: 'Créer le contrat', detail: 'contrat-service l’enregistre « À signer » et envoie le code. Un second appel pour le même devis renvoie le même contrat.' },
        ],
        resultat: 'Si contrat-service est en panne, le devis reste valable. Le tarif peut évoluer sans toucher aux contrats signés : chaque contrat garde ses propres conditions.',
        code: {
          fichier: 'backend/contrat-service/src/main/java/fr/novaria/iard/contrat/service/ContratService.java',
          extrait: `Contrat contrat = contrats.findByDevisId(demande.devisId()).orElseGet(() -> enregistrer(demande, assure));
return new ContratCreeDto(contrat.getId(), contrat.getNumero());`,
        },
        ecran: { libelle: 'Vivre ce parcours prérempli', lien: '/souscription', params: { exemple: 'locataire' }, role: 'assure' },
        direct: { requete: { methode: 'GET', url: '/etat/souscription' } },
      },
    ],
  },
  {
    id: 'api-gateway', titre: 'API Gateway Kong',
    apport: 'Une seule adresse pour toute l’application : Kong vérifie le jeton Keycloak, oriente chaque appel et limite les abus.',
    cv: 'Architecture micro-services : point d’entrée unique et sécurité des API',
    metier: 'Les données d’assurance sont personnelles. L’entreprise veut un seul point de contrôle, et un service qui reste disponible même si un client appelle trop souvent.',
    technique: 'Kong applique CORS, vérification du JWT, rate limiting et routage par chemin. Il transmet X-User-Id et X-User-Role ; un filtre Spring Security en fait un objet Authentication.',
    technologies: ['Kong Gateway', 'JWT', 'CORS', 'Rate limiting', 'Spring Security'],
    exemples: [
      {
        titre: 'Vérifier et orienter une déclaration', acteur: 'Claire, assurée',
        situation: 'Claire déclare un sinistre. Son navigateur ne connaît qu’une adresse et ignore quel service répond.',
        schema: ['Navigateur', 'Kong', 'Filtre Spring Security', 'SinistreController'],
        etapes: [
          { noeud: 0, titre: 'Un seul point d’entrée', detail: 'La requête part vers /api/sinistres avec le jeton de Claire.' },
          { noeud: 1, titre: 'Jeton vérifié', detail: 'Kong contrôle la signature avec les clés de Keycloak, l’émetteur et l’expiration.' },
          { noeud: 1, titre: 'Identité transmise', detail: 'Le chemin désigne sinistre-service. Kong lui envoie X-User-Id et X-User-Role, avec un secret qui prouve leur origine.' },
          { noeud: 2, titre: 'Authentication construit', detail: 'Le filtre vérifie le secret, puis place l’utilisateur et son rôle dans le contexte de sécurité.' },
          { noeud: 3, titre: 'Droits appliqués', detail: 'Le service vérifie le rôle, et que le contrat appartient bien à Claire.' },
        ],
        resultat: 'Un jeton falsifié est arrêté à l’entrée. Un en-tête X-User-Id inventé par un client est effacé par Kong.',
        code: {
          fichier: 'backend/commun/src/main/java/fr/novaria/iard/commun/securite/PasserelleAuthenticationFilter.java',
          extrait: `if (vientDeLaPasserelle(requete) && StringUtils.hasText(requete.getHeader(ID))) {
    SecurityContext contexte = SecurityContextHolder.createEmptyContext();
    contexte.setAuthentication(authentification(requete));
    SecurityContextHolder.setContext(contexte);
}`,
        },
        ecran: { libelle: 'Ouvrir Kong Manager', lien: 'http://localhost:8102' },
      },
      {
        titre: 'Freiner un appelant abusif', acteur: 'Équipe technique',
        situation: 'Un script mal réglé envoie des centaines d’appels par minute à l’API des contrats.',
        schema: ['Script', 'Kong', 'contrat-service'],
        etapes: [
          { noeud: 0, titre: 'Rafale d’appels', detail: 'Le script dépasse 20 appels par seconde, ou 300 par minute, avec le même compte.' },
          { noeud: 1, titre: 'Blocage', detail: 'Kong répond 429 sans transmettre l’appel, jusqu’à la période suivante.' },
          { noeud: 2, titre: 'Service préservé', detail: 'contrat-service ne reçoit pas les appels en trop.' },
        ],
        resultat: 'Les autres utilisateurs ne sont pas touchés : chacun a son propre compteur. Chaque réponse indique le nombre d’appels restants.',
        code: {
          fichier: 'infra/kong/kong.yml',
          extrait: `      - name: rate-limiting
        config: { second: 20, minute: 300, policy: local, limit_by: credential }`,
        },
      },
    ],
  },
  {
    id: 'angular', titre: 'Interfaces Angular',
    apport: 'Un parcours guidé pour l’assuré et un tableau de bord pour le gestionnaire, dans la même application.',
    cv: 'Développement des interfaces Angular : parcours de souscription multi-étapes avec récapitulatif, espace gestionnaire de pilotage',
    metier: 'Un formulaire d’assurance trop long fait abandonner l’assuré. Le gestionnaire, lui, doit voir d’abord les dossiers qui attendent une décision.',
    technique: 'Composants standalone, état local avec les signals, pages chargées à la demande. Un intercepteur ajoute le jeton, des guards protègent les routes, mais les droits réels sont contrôlés par l’API.',
    technologies: ['Angular', 'TypeScript', 'Signals', 'RxJS'],
    exemples: [
      {
        titre: 'Souscrire en plusieurs étapes', acteur: 'Claire, assurée',
        situation: 'Claire veut connaître son prix avant de tout remplir, et relire ses choix avant de signer.',
        schema: ['Formulaire', 'Signal « demande »', 'API de tarification', 'Récapitulatif'],
        etapes: [
          { noeud: 0, titre: 'Avancer par étapes', detail: 'Cinq étapes courtes. Une saisie invalide bloque la suite et affiche ce qui manque.' },
          { noeud: 1, titre: 'Conserver les réponses', detail: 'Un signal garde la demande : revenir en arrière n’efface rien.' },
          { noeud: 2, titre: 'Afficher le prix en direct', detail: 'Le tarif est recalculé 350 ms après la dernière saisie. Une réponse trop ancienne est ignorée.' },
          { noeud: 3, titre: 'Relire avant de s’engager', detail: 'Garanties, franchise et prix sont rappelés, puis Claire accepte les conditions.' },
        ],
        resultat: 'Claire comprend son prix à chaque étape et signe en connaissance de cause.',
        code: {
          fichier: 'frontend/src/app/pages/souscription.ts',
          extrait: `clearTimeout(this.minuterie);
this.minuterie = setTimeout(() => void this.calculer(demande), 350);`,
        },
        ecran: { libelle: 'Ouvrir le parcours prérempli', lien: '/souscription', params: { exemple: 'locataire' }, role: 'assure' },
      },
      {
        titre: 'Piloter le portefeuille', acteur: 'Sophie, gestionnaire',
        situation: 'Sophie commence sa journée. Elle doit repérer les déclarations à traiter parmi tous les contrats.',
        schema: ['Route protégée', 'Quatre appels parallèles', 'Tableau de bord'],
        etapes: [
          { noeud: 0, titre: 'Ouvrir le bon espace', detail: 'Le menu et l’accueil dépendent du rôle contenu dans le jeton.' },
          { noeud: 1, titre: 'Charger les indicateurs', detail: 'Contrats, sinistres et quittances sont lus en parallèle, chacun auprès de son service.' },
          { noeud: 2, titre: 'Agir', detail: 'Les sinistres à prendre en charge sont listés en premier, avec un accès direct au dossier.' },
        ],
        resultat: 'Si un service est arrêté, les autres indicateurs restent affichés.',
        code: {
          fichier: 'frontend/src/app/pages/pilotage.ts',
          extrait: `readonly actifs = computed(() => this.contrats().filter((c) => c.statut === 'ACTIF')
  .reduce((t, c) => ({ nombre: t.nombre + c.nombre, primes: t.primes + c.primes }), { nombre: 0, primes: 0 }));`,
        },
        ecran: { libelle: 'Ouvrir le pilotage', lien: '/', role: 'gestionnaire' },
      },
    ],
  },
  {
    id: 'kafka', titre: 'Communication asynchrone Kafka',
    apport: 'Les services s’informent par évènements : chacun réagit à son rythme et aucun message n’est perdu.',
    cv: 'Communication asynchrone inter-services avec Apache Kafka : notification de sinistre',
    metier: 'Déclarer un sinistre doit être immédiat. Prévenir l’assuré et les gestionnaires peut suivre quelques secondes après, mais ne doit jamais être oublié.',
    technique: 'L’évènement est écrit dans la même transaction que le sinistre (outbox), puis publié. Les consommateurs sont idempotents, car un message peut arriver deux fois. Un message en erreur part dans un topic .DLT. Le cluster a 3 brokers et chaque topic 3 partitions, copiées 3 fois : la perte d’un broker n’arrête rien. Schema Registry garde les schémas Avro et refuse une version incompatible.',
    technologies: ['Apache Kafka', 'Spring Kafka', 'Schema Registry', 'Avro', 'Outbox transactionnel', 'Kafka UI'],
    exemples: [
      {
        titre: 'Notifier un sinistre', acteur: 'Claire puis Sophie',
        situation: 'Claire déclare un sinistre. Elle doit être rassurée et Sophie prévenue, sans ralentir la déclaration.',
        schema: ['sinistre-service', 'Table outbox', 'Topic iard.sinistres', 'communication-service'],
        etapes: [
          { noeud: 0, titre: 'Déclaration', detail: 'Le sinistre est enregistré en base.' },
          { noeud: 1, titre: 'Évènement dans la même transaction', detail: 'Si l’enregistrement échoue, aucun évènement ne part. Si Kafka est arrêté, il partira plus tard.' },
          { noeud: 2, titre: 'Publication', detail: 'L’identifiant du dossier sert de clé : ses évènements restent dans l’ordre.' },
          { noeud: 3, titre: 'Deux notifications', detail: 'Une pour Claire, une pour les gestionnaires. Un doublon éventuel est ignoré.' },
        ],
        resultat: 'La cloche de Claire et celle de Sophie s’allument quelques secondes après la déclaration.',
        code: {
          fichier: 'backend/commun/src/main/java/fr/novaria/iard/commun/kafka/PublicateurEvenements.java',
          extrait: `@Transactional(propagation = Propagation.MANDATORY)
public void publier(String topic, String type, String cle, Object donnees) {`,
        },
        ecran: { libelle: 'Voir les messages dans Kafka UI', lien: 'http://localhost:8091/ui/clusters/iard/all-topics/iard.sinistres/messages' },
        direct: { requete: { methode: 'GET', url: 'communication/evenements?topic=iard.sinistres&limite=1' }, role: 'gestionnaire' },
      },
      {
        titre: 'Suspendre un contrat impayé', acteur: 'Karim, assuré',
        situation: 'Karim n’a pas réglé une échéance malgré la mise en demeure envoyée il y a plus de 30 jours.',
        schema: ['quittance-service', 'Kafka', 'contrat-service', 'sinistre-service'],
        etapes: [
          { noeud: 0, titre: 'Relance', detail: 'Le traitement publie GARANTIES_SUSPENDUES sur le topic iard.quittances.' },
          { noeud: 2, titre: 'Suspension', detail: 'contrat-service suspend le contrat et publie à son tour CONTRAT_SUSPENDU.' },
          { noeud: 3, titre: 'Conséquence', detail: 'Un sinistre survenu après cette date sera analysé comme non garanti.' },
          { noeud: 1, titre: 'Retour à la normale', detail: 'Dès le paiement, IMPAYES_REGULARISES rétablit les garanties par le même chemin.' },
        ],
        resultat: 'Trois services restent cohérents sans s’appeler directement.',
        ecran: { libelle: 'Lancer les relances', lien: '/traitements', role: 'gestionnaire' },
      },
    ],
  },
  {
    id: 'spring-batch', titre: 'Traitement massif Spring Batch',
    apport: 'Des milliers de quittances et d’appels de cotisation générés par lots, avec reprise possible et suivi à l’écran.',
    cv: 'Traitement massif des quittances et génération des appels de cotisation avec Spring Batch',
    metier: 'Chaque mois, il faut appeler les cotisations de tout le portefeuille. Un oubli fait perdre de l’argent, un doublon provoque une réclamation.',
    technique: 'Un job, deux steps : génération par chunks de 500 (reader, processor, writer), puis bilan par tasklet. Retry sur erreur passagère, skip sur anomalie, reprise grâce au JobRepository.',
    technologies: ['Spring Batch', 'JDBC', 'PostgreSQL'],
    notions: [
      { terme: 'Job', role: 'Le traitement complet : une ou plusieurs steps, dans un ordre donné.', cas: 'Les quittances de janvier : générer, puis calculer le total.' },
      { terme: 'Step', role: 'Une étape du job, avec son statut et ses compteurs.', cas: 'La génération a réussi, le bilan a échoué : seul le bilan est rejoué.' },
      { terme: 'Chunk', role: 'Le nombre d’éléments traités puis validés dans une même transaction.', cas: '1 200 contrats donnent 3 lots : 500, 500 et 200. Une erreur dans le troisième n’annule pas les deux premiers.' },
      { terme: 'ItemReader', role: 'Lit les données, un élément à la fois.', cas: 'Il fournit les contrats actifs un par un, chargés par pages de 500 : la mémoire reste stable avec 5 000 contrats.' },
      { terme: 'ItemProcessor', role: 'Traite un élément : calcule, transforme ou écarte.', cas: 'Contrat trimestriel qui commence le 15 octobre : une quittance en janvier, rien en février.' },
      { terme: 'ItemWriter', role: 'Écrit tout le lot en une fois.', cas: 'Le lot de 500 contrats donne 180 quittances : elles partent en base ensemble, avec leurs appels de cotisation.' },
      { terme: 'Tasklet', role: 'Une action unique, sans lecture ni écriture par lots.', cas: 'Une fois les quittances créées, additionner leurs montants pour obtenir le total du mois.' },
      { terme: 'JobLauncher', role: 'Démarre un job avec ses paramètres.', cas: 'Sophie clique sur « Lancer » : l’écran répond tout de suite et le batch continue en arrière-plan.' },
      { terme: 'JobParameters', role: 'Les valeurs qui identifient le travail demandé.', cas: 'periode=2027-01 désigne janvier. Un lancement manuel ajoute l’heure, pour pouvoir recommencer.' },
      { terme: 'JobInstance', role: 'Le travail logique : un job et ses paramètres.', cas: '« Les quittances de janvier 2027 » : une seule instance, même s’il faut s’y reprendre à deux fois.' },
      { terme: 'JobExecution', role: 'Une tentative de l’instance.', cas: 'Janvier échoue à 2 h 01, puis réussit à 2 h 05 : une instance, deux exécutions.' },
      { terme: 'StepExecution', role: 'Une tentative de step, avec ses compteurs.', cas: '5 000 lus, 5 écartés, et le reste écrit ou sans échéance : Sophie vérifie qu’aucun contrat ne manque.' },
      { terme: 'JobRepository', role: 'La mémoire du batch, dans les tables BATCH_*.', cas: 'Le serveur redémarre en pleine nuit : la base sait quel est le dernier contrat traité.' },
      { terme: 'Retry', role: 'Rejouer après une erreur passagère.', cas: 'Un contrat est verrouillé par une autre requête : le lot attend 200 ms, puis passe au deuxième essai.' },
      { terme: 'Skip', role: 'Écarter une donnée fausse, sans arrêter le job.', cas: 'Un contrat a une échéance à 0 € : il est tracé pour correction, les autres sont facturés.' },
      { terme: 'Filtre', role: 'Ne rien produire, sans que ce soit une erreur.', cas: 'Contrat annuel déjà payé en juin : rien à facturer en janvier, le processor renvoie null.' },
      { terme: 'JobExecutionListener', role: 'Agit avant ou après le job : beforeJob et afterJob.', cas: 'Le job échoue : afterJob enregistre la cause, affichée à Sophie dans l’écran de suivi.' },
      { terme: 'StepExecutionListener', role: 'Agit avant ou après une step : beforeStep et afterStep.', cas: 'Avant une reprise, beforeStep remet à zéro le compteur de quittances créées.' },
      { terme: 'SkipListener', role: 'Prévenu à chaque élément écarté.', cas: 'Le numéro du contrat à 0 € est écrit dans les logs : on sait lequel corriger.' },
      { terme: 'Idempotence', role: 'Recommencer ne change pas le résultat.', cas: 'Janvier est lancé deux fois : la contrainte unique contrat + période empêche une deuxième quittance.' },
      { terme: 'CronJob', role: 'La ressource Kubernetes qui déclenche à heure fixe.', cas: 'Le 20 à 2 h, il appelle l’API, attend la fin du batch et passe en échec si le batch échoue.' },
    ],
    exemples: [
      {
        titre: 'Générer les quittances du mois', acteur: 'Sophie, gestionnaire',
        situation: 'Le 20 du mois, il faut préparer les cotisations du mois suivant pour tout le portefeuille.',
        schema: ['Lecture des contrats', 'Calcul des échéances', 'Écriture par lots de 500', 'Bilan (tasklet)'],
        etapes: [
          { noeud: 0, titre: 'Lire', detail: 'Les contrats actifs sont lus page par page, sans tout charger en mémoire.' },
          { noeud: 1, titre: 'Calculer', detail: 'Mensuel, trimestriel ou annuel : seuls les contrats ayant une échéance ce mois-ci sont retenus.' },
          { noeud: 1, titre: 'Isoler les anomalies', detail: 'Un montant incorrect est tracé et ignoré, le reste du lot continue.' },
          { noeud: 2, titre: 'Écrire', detail: 'Quittance et appel de cotisation sont créés ensemble. Une période déjà facturée est ignorée.' },
          { noeud: 3, titre: 'Faire le bilan', detail: 'Une fois tous les lots écrits, une tasklet calcule en une seule action le montant total du mois.' },
        ],
        resultat: 'Relancer le même mois crée 0 quittance : aucun assuré n’est facturé deux fois.',
        code: {
          fichier: 'backend/quittance-service/src/main/java/fr/novaria/iard/quittance/batch/config/GenerationQuittancesConfiguration.java',
          extrait: `.<ContratAFacturer, Quittance>chunk(TAILLE_LOT, tx)
.reader(reader)
.processor(processor)
.writer(writer)`,
        },
        ecran: { libelle: 'Lancer une génération', lien: '/traitements', role: 'gestionnaire' },
        direct: { requete: { methode: 'GET', url: 'quittances/traitements' }, role: 'gestionnaire' },
      },
      {
        titre: 'Reprendre après un incident', acteur: 'Sophie, gestionnaire',
        situation: 'Pendant la génération, la base se bloque un instant. Un autre jour, le traitement s’arrête au cinquième lot.',
        schema: ['Lots validés', 'Incident', 'JobRepository', 'Reprise'],
        etapes: [
          { noeud: 0, titre: 'Valider lot par lot', detail: 'Chaque lot de 500 contrats est enregistré avec la position de lecture.' },
          { noeud: 1, titre: 'Erreur passagère : retry', detail: 'Le lot est annulé puis rejoué, jusqu’à 3 essais, avec une pause de plus en plus longue.' },
          { noeud: 2, titre: 'Panne : l’échec est mémorisé', detail: 'L’exécution passe en échec. Les 4 premiers lots restent acquis.' },
          { noeud: 3, titre: 'Reprendre', detail: 'Le bouton « Reprendre » relance la même instance : la lecture repart au cinquième lot.' },
          { noeud: 2, titre: 'Arrêt brutal du service', detail: 'Sans lot validé depuis 2 minutes, l’exécution est clôturée puis reprise automatiquement.' },
        ],
        resultat: 'Le travail déjà fait n’est pas recommencé, et aucun assuré n’est oublié ni facturé deux fois.',
        code: {
          fichier: 'backend/quittance-service/src/main/java/fr/novaria/iard/quittance/batch/config/GenerationQuittancesConfiguration.java',
          extrait: `.retry(TransientDataAccessException.class)
.retryLimit(PolitiqueReessai.ESSAIS_MAX)
.backOffPolicy(PolitiqueReessai.attenteCroissante())`,
        },
        ecran: { libelle: 'Simuler un incident', lien: '/traitements', role: 'gestionnaire' },
      },
    ],
  },
  {
    id: 'batch-kubernetes', titre: 'Batch planifié sur Kubernetes',
    apport: 'Un CronJob déclenche le batch par une API. Plusieurs pods peuvent répondre, un seul lance le traitement.',
    cv: 'Traitement massif avec Spring Batch et déploiement sur cluster Kubernetes (K8s)',
    metier: 'Les quittances doivent partir chaque mois, une seule fois, même si un serveur tombe pendant la nuit.',
    technique: 'CronJob Kubernetes, API interne non exposée par Kong, verrou en base pris en une requête, JobRepository partagé entre les pods. Les horaires @Scheduled sont désactivés dans le cluster.',
    technologies: ['Kubernetes', 'Spring Batch', 'Spring Boot', 'PostgreSQL'],
    exemples: [
      {
        titre: 'Lancer une seule fois avec plusieurs pods', acteur: 'CronJob Kubernetes',
        situation: 'Le 20 du mois à 2 h, quittance-service tourne sur 3 pods. Avec un horaire dans le code, chacun voudrait lancer le batch.',
        schema: ['CronJob', 'Service', 'Un pod', 'Verrou en base', 'Spring Batch'],
        etapes: [
          { noeud: 0, titre: 'Déclencher', detail: 'Kubernetes crée un petit pod, qui appelle POST /interne/traitements/generation.' },
          { noeud: 1, titre: 'Choisir un pod', detail: 'Le Service transmet l’appel à l’un des 3 pods, peu importe lequel.' },
          { noeud: 3, titre: 'Prendre le verrou', detail: 'Une seule requête SQL : si deux pods essaient au même instant, un seul l’obtient.' },
          { noeud: 4, titre: 'Lancer le job', detail: 'Le job démarre pour le mois suivant, et l’API répond aussitôt avec le numéro d’exécution.' },
          { noeud: 2, titre: 'Suivre jusqu’à la fin', detail: 'Le CronJob demande l’état toutes les 10 secondes. N’importe quel pod sait répondre, car l’état est en base.' },
        ],
        resultat: 'Un appel répété renvoie la même exécution : rien n’est lancé ni facturé deux fois.',
        code: {
          fichier: 'k8s/base/quittance-cronjobs.yaml',
          extrait: `schedule: "0 2 20 * *"
timeZone: Europe/Paris
concurrencyPolicy: Forbid`,
        },
        ecran: { libelle: 'Voir les exécutions', lien: '/traitements', role: 'gestionnaire' },
      },
      {
        titre: 'Un pod s’arrête en plein batch', acteur: 'Kubernetes',
        situation: 'À 2 h 01, le pod qui génère les quittances est supprimé. Quatre lots sont déjà validés.',
        schema: ['Pod A', 'JobRepository', 'Pod B', 'CronJob'],
        etapes: [
          { noeud: 0, titre: 'Le pod disparaît', detail: 'Le lot en cours est annulé par la base. Les quatre premiers restent acquis.' },
          { noeud: 1, titre: 'L’arrêt est détecté', detail: 'Chaque pod surveille : aucun lot validé depuis 2 minutes, l’exécution est abandonnée.' },
          { noeud: 2, titre: 'Un autre pod reprend', detail: 'Il prend le verrou, clôture l’exécution, puis repart du cinquième lot.' },
          { noeud: 3, titre: 'Le CronJob ne perd pas le fil', detail: 'Il suit le travail demandé, pas le pod : il attend la fin de la reprise.' },
        ],
        resultat: 'Toutes les quittances sont créées, sans intervention et sans doublon.',
        code: {
          fichier: 'backend/quittance-service/src/main/java/fr/novaria/iard/quittance/repository/VerrouTraitementRepository.java',
          extrait: `insert into verrou_traitement (traitement, detenteur, expire_le)
values (:traitement, :detenteur, now() + make_interval(secs => :secondes))
on conflict (traitement) do update
    set detenteur = excluded.detenteur, expire_le = excluded.expire_le
    where verrou_traitement.expire_le < now()`,
        },
        ecran: { libelle: 'Simuler un incident', lien: '/traitements', role: 'gestionnaire' },
      },
    ],
  },
  {
    id: 'keycloak', titre: 'Authentification Keycloak',
    apport: 'Une connexion unique avec deux rôles, assuré et gestionnaire. Kong vérifie le jeton, chaque micro-service applique les droits.',
    cv: 'Authentification avec Spring Security, OpenID Connect (OAuth2) et Keycloak, rôles assuré et gestionnaire',
    metier: 'Un assuré ne doit voir que ses contrats. Un gestionnaire voit tout le portefeuille, mais ne signe pas à la place du client.',
    technique: 'Authorization Code Flow avec PKCE. Kong vérifie la signature du jeton avec les clés publiques de Keycloak. @PreAuthorize contrôle le rôle, puis le service contrôle le propriétaire du dossier.',
    technologies: ['Keycloak', 'OpenID Connect', 'OAuth2', 'Spring Security'],
    exemples: [
      {
        titre: 'Réserver le pilotage aux gestionnaires', acteur: 'Claire, assurée',
        situation: 'Claire tente d’appeler directement l’API des indicateurs du portefeuille.',
        schema: ['Navigateur', 'Keycloak', 'Kong', 'contrat-service'],
        etapes: [
          { noeud: 1, titre: 'Connexion', detail: 'Keycloak vérifie le mot de passe et remet un jeton signé, valable 5 minutes.' },
          { noeud: 0, titre: 'Appel de l’API', detail: 'Le jeton accompagne la requête dans l’en-tête Authorization.' },
          { noeud: 2, titre: 'Contrôle du jeton', detail: 'Kong vérifie la signature, puis transmet l’identifiant et le rôle.' },
          { noeud: 3, titre: 'Contrôle du rôle', detail: 'Le service compare ce rôle à celui que la page exige.' },
        ],
        resultat: 'Assuré : réponse 403. Gestionnaire : réponse 200. Masquer un bouton ne suffit pas, l’API est protégée.',
        code: {
          fichier: 'backend/contrat-service/src/main/java/fr/novaria/iard/contrat/controller/ContratController.java',
          extrait: `@PreAuthorize("hasRole('GESTIONNAIRE')")
@GetMapping("/indicateurs")`,
        },
        direct: { requete: { methode: 'GET', url: 'contrats/indicateurs', attendu: '403 pour un assuré, 200 pour un gestionnaire' } },
      },
      {
        titre: 'Cloisonner les dossiers', acteur: 'Karim, assuré',
        situation: 'Karim modifie l’adresse de la page pour tenter d’ouvrir le contrat de Claire.',
        schema: ['Navigateur', 'contrat-service', 'Base contrat'],
        etapes: [
          { noeud: 0, titre: 'Adresse modifiée', detail: 'Karim demande un identifiant de contrat qui n’est pas le sien.' },
          { noeud: 2, titre: 'Contrat trouvé', detail: 'Le contrat existe bien en base.' },
          { noeud: 1, titre: 'Propriétaire comparé', detail: 'L’identifiant du jeton ne correspond pas à celui du contrat.' },
        ],
        resultat: 'Réponse 404 : le service ne révèle même pas que ce contrat existe. Claire et Sophie, elles, peuvent l’ouvrir.',
        direct: { requete: { methode: 'GET', url: 'contrats/c0000000-0000-4000-8000-000000000001', attendu: '404 pour Karim, 200 pour Claire et Sophie' } },
      },
    ],
  },
  {
    id: 'openapi', titre: 'Documentation Swagger / OpenAPI',
    apport: 'La documentation est produite à partir du code : elle reste à jour et permet d’essayer les API.',
    cv: 'Documentation des API REST avec Swagger / OpenAPI',
    metier: 'Équipes front, partenaires et courtiers doivent pouvoir se brancher sans réunion, et savoir ce que signifie un refus.',
    technique: 'springdoc lit les contrôleurs, les DTO et leurs contraintes, puis génère le fichier OpenAPI et Swagger UI. Les adresses internes sont exclues avec @Hidden.',
    technologies: ['OpenAPI 3', 'Swagger UI', 'springdoc'],
    exemples: [
      {
        titre: 'Découvrir une API', acteur: 'Développeur Angular',
        situation: 'Un développeur doit intégrer la déclaration de sinistre sans attendre une réunion.',
        schema: ['Contrôleur Java', 'springdoc', 'Swagger UI'],
        etapes: [
          { noeud: 0, titre: 'Annotations', detail: 'Le résumé et les codes de réponse sont écrits à côté de la méthode.' },
          { noeud: 1, titre: 'Génération', detail: 'Les contraintes (obligatoire, longueur, bornes) sont lues directement dans le code.' },
          { noeud: 2, titre: 'Essai', detail: 'Le développeur colle un jeton et exécute la requête depuis la page.' },
        ],
        resultat: 'Une documentation par service : souscriptions, contrats, sinistres, quittances et communication.',
        code: {
          fichier: 'backend/sinistre-service/src/main/java/fr/novaria/iard/sinistre/controller/SinistreController.java',
          extrait: `@Operation(summary = "Déclarer un sinistre",
        description = "La couverture est analysée automatiquement puis un évènement Kafka est publié.")
@ApiResponse(responseCode = "422", description = "Date future ou type incompatible avec le contrat")`,
        },
        ecran: { libelle: 'Ouvrir Swagger UI (sinistres)', lien: '/api/sinistres/docs/ui' },
      },
      {
        titre: 'Partager le contrat d’interface', acteur: 'Partenaire externe',
        situation: 'Un partenaire veut générer son client d’API automatiquement.',
        schema: ['contrat-service', 'Fichier OpenAPI', 'Client généré'],
        etapes: [
          { noeud: 0, titre: 'Exposition', detail: 'Le service publie sa description au format JSON.' },
          { noeud: 1, titre: 'Téléchargement', detail: 'Le partenaire récupère le fichier à une adresse stable.' },
          { noeud: 2, titre: 'Génération', detail: 'Un outil comme OpenAPI Generator produit le code d’appel.' },
        ],
        resultat: 'Aucune spécification rédigée à la main, donc aucun écart avec le code.',
        direct: { requete: { methode: 'GET', url: 'contrats/docs/openapi' } },
      },
    ],
  },
  {
    id: 'tests', titre: 'Tests JUnit et Mockito',
    apport: 'Les règles de gestion sont vérifiées par des tests unitaires, et les échanges par des tests sur de vrais PostgreSQL et Kafka.',
    cv: 'Mise en place des tests unitaires et d’intégration des règles de gestion métier avec JUnit et Mockito',
    metier: 'Un jour d’écart sur un délai ou une erreur de franchise peut finir en litige. Chaque règle de gestion doit être prouvée avant la livraison.',
    technique: 'JUnit et Mockito testent les règles sans base ni réseau, avec une horloge fixe. Testcontainers démarre PostgreSQL et Kafka pour les tests d’intégration.',
    technologies: ['JUnit 5', 'Mockito', 'AssertJ', 'Testcontainers'],
    exemples: [
      {
        titre: 'Vérifier une règle sensible au temps', acteur: 'Développeur',
        situation: 'La renonciation est possible jusqu’au 14e jour inclus. Une erreur d’un jour serait un litige.',
        schema: ['Test JUnit', 'Classe Contrat'],
        etapes: [
          { noeud: 0, titre: 'Date maîtrisée', detail: 'La date est passée en paramètre : le test donne le même résultat chaque jour.' },
          { noeud: 1, titre: '14e jour', detail: 'La renonciation est acceptée.' },
          { noeud: 1, titre: '15e jour', detail: 'La renonciation est refusée.' },
        ],
        resultat: 'La limite exacte est protégée contre une régression.',
        code: {
          fichier: 'backend/contrat-service/src/test/java/fr/novaria/iard/contrat/service/CycleVieContratServiceTest.java',
          extrait: `assertThat(cycleVie.renonciationPossible(contrat, SIGNATURE.plusDays(14))).isTrue();
assertThat(cycleVie.renonciationPossible(contrat, SIGNATURE.plusDays(15))).isFalse();`,
        },
      },
      {
        titre: 'Isoler un service avec Mockito', acteur: 'Développeur',
        situation: 'Un contrat a deux impayés. En payer un seul ne doit pas rétablir les garanties.',
        schema: ['Test JUnit', 'QuittanceService', 'Simulacre Mockito'],
        etapes: [
          { noeud: 2, titre: 'Simuler', detail: 'Le dépôt simulé répond qu’il reste un impayé bloquant.' },
          { noeud: 1, titre: 'Agir', detail: 'Le test paie une quittance.' },
          { noeud: 0, titre: 'Vérifier', detail: 'Mockito confirme que l’évènement de rétablissement n’est jamais publié.' },
        ],
        resultat: 'La règle est testée en quelques millisecondes, sans base ni Kafka.',
        code: {
          fichier: 'backend/quittance-service/src/test/java/fr/novaria/iard/quittance/service/QuittanceServiceTest.java',
          extrait: `verify(publicateur, never()).publier(any(), eq("IMPAYES_REGULARISES"), any(), any());`,
        },
      },
    ],
  },
  {
    id: 'sonarqube', titre: 'Quality Gates SonarQube',
    apport: 'Le code est analysé à chaque modification, et la chaîne s’arrête si le seuil de qualité n’est pas atteint.',
    cv: 'Paramétrage des Quality Gates SonarQube et intégration dans la chaîne CI',
    metier: 'Un tarif ou une indemnité faux coûtent cher. Le Quality Gate empêche une règle non testée d’arriver en production.',
    technique: 'JaCoCo mesure la couverture, le scanner Maven envoie l’analyse, et sonar.qualitygate.wait fait échouer la CI si le seuil n’est pas atteint.',
    technologies: ['SonarQube', 'JaCoCo', 'Maven'],
    exemples: [
      {
        titre: 'Bloquer une régression de qualité', acteur: 'Équipe de développement',
        situation: 'Une modification ajoute une règle métier sans aucun test.',
        schema: ['Tests et couverture', 'Analyse SonarQube', 'Quality Gate', 'CI'],
        etapes: [
          { noeud: 0, titre: 'Mesurer', detail: 'JaCoCo enregistre les lignes exécutées par les tests.' },
          { noeud: 1, titre: 'Analyser', detail: 'SonarQube cherche bugs, failles et duplications.' },
          { noeud: 2, titre: 'Décider', detail: 'La couverture du nouveau code est inférieure au seuil : le Quality Gate passe au rouge.' },
          { noeud: 3, titre: 'Arrêter', detail: 'La CI attend ce verdict et échoue : les images ne sont pas publiées.' },
        ],
        resultat: 'Le problème est corrigé avant la fusion, quand il coûte le moins cher.',
        code: {
          fichier: 'backend/pom.xml',
          extrait: `<sonar.coverage.exclusions>**/*Application.java,**/config/**,**/demo/**</sonar.coverage.exclusions>
<sonar.qualitygate.wait>true</sonar.qualitygate.wait>`,
        },
      },
    ],
  },
  {
    id: 'docker-kubernetes', titre: 'Docker et Kubernetes',
    apport: 'Chaque service est livré dans une image identique partout ; Kubernetes les surveille et les adapte à la charge.',
    cv: 'Containerisation des micro-services avec Docker et déploiement sur cluster Kubernetes (K8s)',
    metier: 'Un assuré peut avoir un sinistre à toute heure. L’application doit rester disponible pendant une mise à jour et absorber un pic après une tempête.',
    technique: 'Image multi-stage, sans utilisateur root. Dans Kubernetes : Deployment avec rolling update, trois sondes, HPA de 2 à 5 pods, configuration en ConfigMap et Secret, variantes avec Kustomize.',
    technologies: ['Docker', 'Docker Compose', 'Kubernetes', 'Kustomize'],
    exemples: [
      {
        titre: 'Mettre à jour sans interruption', acteur: 'Équipe d’exploitation',
        situation: 'Une nouvelle version de contrat-service sort en pleine journée.',
        schema: ['Nouvelle image', 'Nouveau pod', 'Sonde readiness', 'Ancien pod'],
        etapes: [
          { noeud: 0, titre: 'Publier', detail: 'L’image porte l’identifiant du commit : on sait toujours ce qui tourne.' },
          { noeud: 1, titre: 'Démarrer', detail: 'Un pod supplémentaire est lancé à côté des anciens.' },
          { noeud: 2, titre: 'Vérifier', detail: 'Il ne reçoit du trafic que lorsque sa sonde répond.' },
          { noeud: 3, titre: 'Remplacer', detail: 'L’ancien pod termine ses requêtes puis s’arrête.' },
        ],
        resultat: 'Si la nouvelle version ne démarre pas, les anciennes continuent de servir.',
        code: {
          fichier: 'k8s/base/contrat-service.yaml',
          extrait: `rollingUpdate: { maxUnavailable: 0, maxSurge: 1 }`,
        },
      },
      {
        titre: 'Absorber un pic de déclarations', acteur: 'Kubernetes',
        situation: 'Après une tempête, les déclarations de sinistres se multiplient en quelques heures.',
        schema: ['Pic de requêtes', 'HorizontalPodAutoscaler', 'sinistre-service'],
        etapes: [
          { noeud: 0, titre: 'La charge monte', detail: 'L’utilisation du processeur dépasse 70 %.' },
          { noeud: 1, titre: 'Décision automatique', detail: 'Kubernetes ajoute des instances, de 2 jusqu’à 5.' },
          { noeud: 2, titre: 'Répartition', detail: 'Kafka partage aussi ses partitions entre les instances.' },
        ],
        resultat: 'Seul le service sous tension grandit, puis il revient à 2 instances.',
        code: {
          fichier: 'k8s/base/sinistre-service.yaml',
          extrait: `minReplicas: 2
maxReplicas: 5`,
        },
      },
    ],
  },
  {
    id: 'ci-cd', titre: 'Chaîne CI/CD GitHub Actions',
    apport: 'Build, tests, analyse, images Docker et déploiement s’enchaînent automatiquement à chaque modification.',
    cv: 'Maintenance et optimisation de la pipeline CI/CD GitHub Actions : build, tests, analyse statique, packaging Docker, déploiement',
    metier: 'Une évolution de tarif ou une correction doit arriver vite chez les clients, sans étape manuelle oubliée.',
    technique: 'Deux workflows. La CI contrôle chaque branche et chaque pull request : secrets, tests unitaires, tests d’intégration, puis couverture et SonarQube. La CD part du merge sur main : images multi-architecture étiquetées par commit, puis déploiement sur EKS avec Kustomize.',
    technologies: ['GitHub Actions', 'Gitleaks', 'SonarQube', 'Docker Hub', 'EKS'],
    exemples: [
      {
        titre: 'Valider une pull request', acteur: 'Développeur',
        situation: 'Un développeur propose une correction sur le calcul de l’indemnité.',
        schema: ['Gitleaks', 'Tests unitaires', 'Tests d’intégration', 'SonarQube'],
        etapes: [
          { noeud: 0, titre: 'Secrets', detail: 'Un mot de passe ou une clé dans un commit arrête tout, avant le premier test.' },
          { noeud: 1, titre: 'Tests unitaires', detail: 'Un job par module, en parallèle, sans base de données. Le front est vérifié en même temps.' },
          { noeud: 2, titre: 'Tests d’intégration', detail: 'Lancés seulement si tous les tests unitaires passent, avec de vrais PostgreSQL et Kafka.' },
          { noeud: 3, titre: 'Qualité', detail: 'La couverture des deux types de tests est réunie, puis SonarQube applique la barrière qualité.' },
        ],
        resultat: 'La relecture commence sur un code qui compile et dont les tests passent.',
        code: { fichier: '.github/workflows/ci.yml', extrait: `tests-integration:
  needs: tests-unitaires` },
      },
      {
        titre: 'Livrer après la fusion', acteur: 'Chaîne CI/CD',
        situation: 'La correction est fusionnée dans la branche principale.',
        schema: ['Merge sur main', 'Images Docker', 'Docker Hub', 'Cluster EKS'],
        etapes: [
          { noeud: 0, titre: 'Fusion', detail: 'Les contrôles ont été faits sur la pull request : la CD ne les relance pas.' },
          { noeud: 1, titre: 'Construction', detail: 'Les six images sont construites en parallèle, pour les processeurs amd64 et arm64.' },
          { noeud: 2, titre: 'Publication', detail: 'Elles sont envoyées au registre avec l’identifiant du commit.' },
          { noeud: 3, titre: 'Déploiement', detail: 'La chaîne attend que chaque service soit prêt, sinon elle signale l’échec.' },
        ],
        resultat: 'Le déploiement reste désactivé tant que le cluster cible n’est pas configuré dans GitHub.',
        code: { fichier: '.github/workflows/cd.yml', extrait: `platforms: linux/amd64,linux/arm64
tags: \${{ env.IMAGE_PREFIX }}\${{ matrix.image }}:sha-\${{ github.sha }}` },
      },
    ],
  },
  {
    id: 'supervision', titre: 'Supervision Logstash et Kibana',
    apport: 'Les logs des cinq services sont réunis au même endroit et reliés entre eux par un identifiant.',
    cv: 'Environnement technique : Logstash et Kibana',
    metier: 'Quand un assuré signale une erreur, le support doit comprendre ce qui s’est passé sans lui faire répéter toute sa démarche.',
    technique: 'Chaque service écrit ses logs en JSON. Logstash les collecte, Elasticsearch les indexe, Kibana les affiche. Un correlation ID relie toutes les lignes d’une même requête.',
    technologies: ['Logstash', 'Elasticsearch', 'Kibana', 'Logback'],
    exemples: [
      {
        titre: 'Retrouver une requête en erreur', acteur: 'Support technique',
        situation: 'Un assuré signale une erreur lors de sa signature. Cinq services écrivent des milliers de lignes.',
        schema: ['Requête', 'Logs JSON', 'Logstash', 'Kibana'],
        etapes: [
          { noeud: 0, titre: 'Identifier', detail: 'Chaque réponse porte un en-tête X-Correlation-Id.' },
          { noeud: 1, titre: 'Tracer', detail: 'Cet identifiant est ajouté à chaque ligne de log de la requête.' },
          { noeud: 2, titre: 'Centraliser', detail: 'Logstash reçoit les logs et les envoie à Elasticsearch.' },
          { noeud: 3, titre: 'Filtrer', detail: 'Une recherche sur l’identifiant isole les lignes concernées.' },
        ],
        resultat: 'Le même identifiant figure dans les évènements Kafka, ce qui relie la requête à ses effets.',
        code: {
          fichier: 'backend/commun/src/main/java/fr/novaria/iard/commun/config/CorrelationFiltre.java',
          extrait: `MDC.put(CLE, id);
reponse.setHeader(ENTETE, id);`,
        },
      },
    ],
  },
  {
    id: 'scrum', titre: 'Cérémonies Scrum',
    apport: 'Une même user story, suivie du sprint planning à la rétrospective.',
    cv: 'Participation aux cérémonies Scrum : sprint planning, daily, sprint review, rétrospective',
    metier: 'Les règles d’assurance sont complexes et changent. Montrer souvent le produit au métier évite de développer la mauvaise règle pendant des semaines.',
    technique: 'La user story est découpée en tâches back, front et tests. Elle est terminée quand la revue de code, les tests et le Quality Gate sont validés.',
    technologies: ['Scrum', 'User stories', 'Definition of Done'],
    exemples: [
      {
        titre: 'Livrer « Reprendre un devis »', acteur: 'Équipe Novaria, exemple fictif',
        situation: 'Des assurés abandonnent leur souscription parce qu’ils ne retrouvent pas leur devis. Le Product Owner en fait la priorité du sprint.',
        schema: ['Sprint planning', 'Daily', 'Sprint review', 'Rétrospective'],
        etapes: [
          { noeud: 0, titre: 'Planifier', detail: 'L’équipe clarifie la règle des 30 jours, découpe la story et l’estime.' },
          { noeud: 1, titre: 'Se coordonner', detail: 'En 15 minutes, un développeur signale que le devis expiré n’est pas prévu. Le point est réglé après le daily.' },
          { noeud: 2, titre: 'Montrer au métier', detail: 'Démonstration sur l’application. Le métier demande de pouvoir actualiser le prix d’un devis expiré.' },
          { noeud: 3, titre: 'S’améliorer', detail: 'L’équipe décide d’écrire les cas limites avec le métier avant chaque planning.' },
        ],
        resultat: 'La page « Mes devis » permet de reprendre un devis, et d’actualiser le prix quand il a expiré.',
        ecran: { libelle: 'Voir la fonctionnalité', lien: '/devis', role: 'assure' },
      },
    ],
  },
];

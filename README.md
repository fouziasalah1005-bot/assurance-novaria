# Novaria et Indemnia : assurance IARD

Deux applications séparées, reliées par Kafka uniquement :

- **Novaria** : devis, contrats, quittances et **déclaration** des sinistres, pour les assurés et les gestionnaires de contrats ;
- **Indemnia** : **gestion** des sinistres déclarés (étude, décision, indemnisation), pour les gestionnaires de sinistres.

Application de démonstration. Les assurés, les contrats et les tarifs sont fictifs. Ce n'est pas le site officiel de Direct Assurance.

## Démarrer

Seul Docker est nécessaire (environ 5 Go de mémoire libre).

```bash
docker compose up -d --build
```

Ouvrir ensuite http://localhost:4210 (Novaria) et http://localhost:4220 (Indemnia). Mot de passe de tous les comptes : `demo`.

| Compte | Application | Rôle | À voir |
|---|---|---|---|
| `claire` | Novaria | Assurée | Simulation, devis, souscription, signature, déclaration de sinistre |
| `karim` | Novaria | Assuré | Échéance impayée, sinistre non garanti |
| `sophie` | Novaria | Gestionnaire | Pilotage, contrats, Spring Batch |
| `nadia` | Indemnia | Gestionnaire de sinistres | Dossiers reçus, décision, indemnité |

Les comptes des deux applications sont séparés (deux realms Keycloak) : Claire et Nadia peuvent être connectées en même temps dans le même navigateur.

L'onglet **Use Case** déplie dans le menu les use cases métier de l'espace connecté, assuré ou gestionnaire : le besoin, puis un ou deux exemples avec la règle d'assurance de chaque étape.

Repartir de zéro (efface les données de démonstration) : `docker compose down -v`.

## Architecture

```
Novaria
Navigateur > Kong (API Gateway, :4210) > frontend (Angular, servi par Nginx)
                                       > souscription-service   > base souscription
                                       > contrat-service        > base contrat
                                       > sinistre-service       > base sinistre
                                       > quittance-service      > base quittance
                                       > communication-service  > base communication
                                       > Keycloak (/auth)

Indemnia
Navigateur > Kong (API Gateway, :4220) > frontend-indemnia (Angular, servi par Nginx)
                                       > indemnia-service       > base indemnia

souscription-service crée le contrat par un appel REST à contrat-service.
Les autres échanges passent par Kafka : iard.contrats, iard.sinistres, iard.quittances, iard.notifications
Novaria > iard.sinistres (SINISTRE_DECLARE) > Indemnia
Novaria < indemnia.decisions (DOSSIER_ACCEPTE, DOSSIER_REFUSE...) < Indemnia
```

### Kafka

| Choix | Valeur | Effet |
|---|---|---|
| Brokers | 3, en KRaft (sans ZooKeeper) | Un broker peut s'arrêter sans interruption |
| Partitions | 3 par topic | Jusqu'à 3 instances d'un service lisent en parallèle. La clé (identifiant du dossier) garde l'ordre |
| Copies | 3, dont 2 obligatoires (`min.insync.replicas=2`, `acks=all`) | Un message accepté survit à la perte d'un broker |
| Rétention | 30 jours (7 jours pour les notifications) | Un service longtemps arrêté rattrape un cycle complet de facturation |
| Format | Avro, un schéma par topic dans `backend/commun/src/main/resources/avro` | Un évènement hors contrat est refusé avant l'envoi |
| Schema Registry | Compatibilité `BACKWARD` | Un schéma qui casserait les consommateurs est refusé |
| Message illisible | Topic `.DLT` | La partition n'est jamais bloquée. Registre injoignable : le consommateur attend |

Faire évoluer un schéma : ajouter un champ facultatif, avec `"default": null`, et déployer les consommateurs en premier.
En développement, le producteur enregistre lui-même son schéma. En production, c'est plutôt à la CI de le faire (`auto.register.schemas=false`).

| Service | Responsabilité | API |
|---|---|---|
| `souscription-service` | Formules, tarification, devis, contrôle de la souscription | `/api/v1/souscriptions`, `/api/v1/devis` |
| `contrat-service` | Création du contrat, signature, avenants, renonciation, suspension, résiliation | `/api/v1/contrats` |
| `sinistre-service` | Déclaration, analyse de la garantie, suivi | `/api/v1/sinistres` |
| `quittance-service` | Quittancement (Spring Batch), paiements, impayés | `/api/v1/quittances` |
| `communication-service` | Notifications, chatbot, journal des évènements | `/api/v1/notifications`, `/api/v1/evenements`, `/api/v1/questions` |
| `indemnia-service` (Indemnia) | Étude du dossier, décision, indemnisation | `/api/v1/dossiers` |

Toutes les adresses suivent le même modèle : `/api/v1/<ressource au pluriel>`.

### Un sinistre, deux applications

1. L'assuré déclare dans Novaria : `POST /api/v1/sinistres`. sinistre-service analyse la garantie et publie `SINISTRE_DECLARE` avec tout le dossier.
2. Indemnia lit l'évènement et ouvre un dossier dans sa propre base. Elle n'appelle jamais Novaria.
3. Le gestionnaire de sinistres décide : `POST /api/v1/dossiers/{id}/decisions`. Indemnia publie `DOSSIER_<STATUT>` sur `indemnia.decisions`.
4. sinistre-service met à jour le suivi de l'assuré et publie `SINISTRE_<STATUT>`, que communication-service transforme en notification.

Une application arrêtée ne bloque pas l'autre : les évènements l'attendent dans Kafka. Un évènement reçu deux fois est ignoré.
Les deux applications partagent seulement la bibliothèque technique `backend/commun` : sécurité, outbox et schémas Avro des évènements échangés.

Du devis au contrat : quand l'assuré valide son devis, souscription-service appelle `POST /api/v1/contrats` sur contrat-service, qui crée le contrat à signer. Seul un service peut l'appeler : un navigateur reçoit 403. En cas de panne, l'assuré reçoit une erreur 503 et son devis reste valable.

Avenant : souscription-service recalcule le prix, puis appelle `POST /api/v1/contrats/{id}/avenants`. contrat-service garde l'avant et l'après dans la table `avenant` et publie `CONTRAT_MODIFIE`, lu par sinistre-, quittance- et communication-service. Un appel renvoyé porte le même identifiant : l'avenant n'est créé qu'une fois.

- `backend/commun` : sécurité, gestion des exceptions, outbox transactionnel, configuration Kafka, schémas Avro.
- `infra/` : routes Kong, bases, realms et thèmes Keycloak, Logstash, Kibana.
- `k8s/` : manifestes Kubernetes. `.github/workflows/ci.yml` contrôle chaque pull request, `cd.yml` prépare la livraison en intégration après le merge sur `main` (inactive par défaut).

### Signature avec Yousign (simulé)

`infra/yousign` remplace le prestataire : mêmes chemins, mêmes champs et même webhook signé que l'API v3 de Yousign, sans valeur juridique.

1. L'assuré clique sur « Signer avec Yousign ». contrat-service crée le PDF, puis fait quatre appels REST : créer la demande, joindre le PDF, ajouter le signataire, activer.
2. L'assuré signe sur la page du prestataire (http://localhost:8093), puis revient dans l'application.
3. Yousign appelle `POST /api/v1/contrats/webhooks/yousign`, sans jeton. contrat-service vérifie la signature HMAC-SHA256 du corps, active le contrat et publie `CONTRAT_SOUSCRIT`.

Un webhook falsifié reçoit 401, un webhook reçu deux fois est ignoré. En cas d'échec, le simulateur le renvoie jusqu'à 8 fois, avec des délais raccourcis.
Réglages : `YOUSIGN_ACTIF`, `YOUSIGN_URL`, `YOUSIGN_CLE_API`, `YOUSIGN_SECRET_WEBHOOK`, `YOUSIGN_URL_RETOUR`. Avec `YOUSIGN_ACTIF=false` (valeur par défaut, dont Kubernetes), le contrat se signe avec le code à 6 chiffres.

### Sécurité d'un appel /api/v1

| Étape | Où | Contrôle |
|---|---|---|
| 1. CORS | Kong | Origines autorisées |
| 2. Jeton | Kong, plugin `keycloak-jwt` | Signature RS256 avec les clés de Keycloak, émetteur, client, expiration ; sinon 401 |
| 3. Rate limiting | Kong | 20 appels par seconde et 300 par minute, par utilisateur et par service ; sinon 429 |
| 4. Routage | Kong | Le chemin désigne le service (`/api/v1/sinistres` > sinistre-service) |
| 5. Identité | Spring, `PasserelleAuthenticationFilter` | `X-User-Id` et `X-User-Role` deviennent un objet `Authentication` |
| 6. Droits | Spring, `SecuriteConfiguration`, `@PreAuthorize` et services | Rôle, propriétaire du dossier |

Sans compte, un visiteur peut seulement simuler un prix (`/api/v1/souscriptions/formules` et `/tarifications`), avec une limite par adresse. L'inscription, par adresse e-mail, se fait
sur la page de Keycloak et donne le rôle `assure`. Le devis simulé attend dans l'onglet, puis s'enregistre au retour. L'adresse e-mail n'est pas vérifiée : aucun serveur d'envoi.
Un realm déjà importé n'est pas mis à jour par `realm-iard.json` : y activer l'inscription, ou repartir d'une base Keycloak vide.

Kong efface les en-têtes `X-User-*` envoyés par un client. Les services n'acceptent ces en-têtes qu'avec le secret `PASSERELLE_SECRET`, partagé avec Kong :
le changer hors d'un poste de développement. Pour lancer un service hors de Docker, définir cette variable (`passerelle-local` par défaut dans Docker Compose).

### Couches de chaque service

`controller` > `service` > `repository` > base

| Paquet | Contenu |
|---|---|
| `controller` | Appels HTTP uniquement : reçoit et renvoie des DTO |
| `service` | Toute la logique métier et les transactions |
| `repository` | Toutes les requêtes : JPA, et JDBC pour les insertions par lots |
| `entity`, `enums` | Tables et listes de valeurs |
| `dto`, `mapper` | Objets échangés, et conversion entité / DTO / évènement |
| `exception` | Exceptions métier, traduites en HTTP par `GlobalExceptionHandler` (`@RestControllerAdvice`, dans `commun`) |
| `kafka`, `scheduler` | Points d'entrée asynchrones et planifiés, qui appellent un service |
| `batch` | quittance-service : `config`, `reader`, `processor`, `writer`, `tasklet`, `listener` |

## Règles métier

| Domaine | Règle |
|---|---|
| Tarif auto | Surprime novice +100 %, +50 %, +25 % ; refus si malus > 1,50 ou 3 sinistres responsables |
| Devis | Valable 30 jours, utilisable une seule fois |
| Signature | Chez Yousign (simulé), lien valable 7 jours. Sans Yousign : code à 6 chiffres, 10 minutes, 3 essais |
| Avenant | Contrat actif seulement ; prix recalculé ; garanties le lendemain ; montant dès la prochaine quittance créée. Un sinistre antérieur garde les anciennes garanties |
| Fin de contrat | Renonciation 14 jours ; résiliation après 1 an, effet 1 mois plus tard |
| Sinistre | Déclaration sous 2 jours ouvrés (vol) ou 5 ; indemnité = dommages - vétusté - franchise |
| Impayé | Mise en demeure à J+10, suspension 30 jours après, résiliation 10 jours après. Après paiement, garanties rétablies le lendemain, jamais pour le passé |

Simplifications : un avenant est validé en ligne, sans signature Yousign ni régularisation au prorata de la période déjà facturée ; signature, SMS et paiement sont simulés ; les jours fériés ne sont pas exclus des délais.

## Développer

```bash
cd backend && ./mvnw verify          # tests unitaires et d'intégration (Docker requis)
cd frontend && npm ci && npm test    # tests Angular
cd frontend && npm start             # http://localhost:4200, relié à l'application lancée par Docker
cd frontend-indemnia && npm start -- --port 4201
```

Documentation Swagger : http://localhost:4210/api/v1/contrats/docs/ui (remplacer `contrats` par `souscriptions`, `sinistres`, `quittances`, `notifications` ou `dossiers`).

### Outils d'administration (ce poste uniquement)

| Outil | Adresse | Accès |
|---|---|---|
| Kafka UI : brokers, topics (dont la rétention), messages, schémas | http://localhost:8091 | sans connexion |
| Schema Registry (API) | http://localhost:8092/subjects | sans connexion |
| Kong Manager | http://localhost:8102 (API : http://localhost:8101) | sans connexion |
| Keycloak, realm `iard` (Novaria) | http://localhost:8190/auth/admin/master/console/#/iard | `admin` / `admin` |
| Keycloak, realm `indemnia` | http://localhost:8190/auth/admin/master/console/#/indemnia | `admin` / `admin` |

Suivre un sinistre dans Kafka UI : topic `iard.sinistres`, onglet Messages, clé = identifiant du sinistre.
La réponse d'Indemnia se lit dans le topic `indemnia.decisions`, avec la même clé.

Routes et limites de Kong : `infra/kong/kong.yml`, puis `docker compose restart kong`.

## Options

**Logs dans Kibana** (2,5 Go de mémoire en plus), puis http://localhost:5611, vue « Logs IARD » :

```bash
SPRING_PROFILES_ACTIVE=logstash docker compose --profile elk up -d
# PowerShell : $env:SPRING_PROFILES_ACTIVE='logstash'; docker compose --profile elk up -d
```

**SonarQube** sur http://localhost:9010 : `docker compose --profile qualite up -d sonarqube`, créer un jeton, puis dans `backend` :
`./mvnw verify sonar:sonar -Dsonar.host.url=http://localhost:9010 -Dsonar.token=<jeton>`

**JaCoCo** : `./mvnw verify` réunit la couverture de tous les services dans `backend/couverture/target/site/jacoco-aggregate`. `docker compose --profile qualite up -d couverture` l'affiche sur http://localhost:9011. La CI joint le même rapport à chaque exécution (`rapport-jacoco`).

**Gitleaks** : premier job de la CI, il cherche des secrets dans les commits de la branche. Une fuite arrête toute la suite.

**CI** : `gitleaks`, puis tests unitaires, puis tests d'intégration, puis couverture et SonarQube. Pour activer l'analyse, définir dans GitHub la variable `SONAR_HOST_URL` et le secret `SONAR_TOKEN`.

### Du code au déploiement

```bash
git switch main && git pull                    # partir de la dernière version de main
git switch -c feature/SCRUM-123                # une branche par US
# ... développement et commits ...
git fetch origin && git rebase origin/main     # reprendre main, résoudre les conflits
git push --force-with-lease -u origin feature/SCRUM-123
gh pr create --base main                       # la pull request déclenche la CI
```

1. **CI** (`ci.yml`), à la création de la pull request : Gitleaks, tests unitaires, tests d'intégration, SonarQube.
2. **Revue de code** par le tech lead ou un développeur, puis merge dans `main`.
3. **CD** (`cd.yml`), au merge : une image Docker par service, poussée dans le registre avec le tag `sha-<commit>`.
4. **GitOps** : un job écrit ce tag (`newTag`) dans `k8s/overlays/integration/kustomization.yaml`, sur la branche `gitops/integration`. `main` est protégée et n'est jamais modifiée par un robot.
5. **Argo CD** (`k8s/argocd/integration.yaml`) voit le changement et déploie en intégration. GitHub n'a aucun accès au cluster.

### Déploiement continu

La CD est écrite mais **inactive** : elle est sautée tant que la variable GitHub `CD_ACTIVE` ne vaut pas `true`. Pour l'activer :

- dans GitHub : les secrets `DOCKERHUB_USERNAME` et `DOCKERHUB_TOKEN`, la variable `CD_ACTIVE`, et `INTEGRATION_HOTE` pour une adresse publique ;
- dans un cluster où Argo CD est installé, une seule fois :

```bash
# Les fichiers de Kong et Keycloak viennent de infra/ : Argo CD doit y avoir accès
kubectl -n argocd patch configmap argocd-cm --type merge -p '{"data":{"kustomize.buildOptions":"--load-restrictor LoadRestrictionsNone"}}'
# Les mots de passe ne sont pas dans Git
kubectl create namespace iard
kubectl -n iard create secret generic iard-secrets --from-env-file=k8s/overlays/local/secrets.env
kubectl apply -f k8s/argocd/integration.yaml
```

PostgreSQL, Kafka et Keycloak y tournent avec les comptes de démonstration : ne pas y mettre de vraies données.

**Kubernetes** : vérifier d'abord le cluster ciblé avec `kubectl config current-context`.

```bash
cp k8s/overlays/local/secrets.env.exemple k8s/overlays/local/secrets.env   # puis changer le mot de passe
kubectl kustomize k8s/overlays/local --load-restrictor LoadRestrictionsNone | kubectl apply -f -
```

**Batch planifié** : deux CronJobs (`k8s/base/quittance-cronjobs.yaml`) appellent l'API interne de quittance-service et attendent la fin du traitement.

| CronJob | Horaire (Europe/Paris) | Appel |
|---|---|---|
| `generation-quittances` | le 20 du mois à 2 h | `POST /api/v1/traitements/generations` |
| `relances-impayes` | chaque nuit à 3 h | `POST /api/v1/traitements/relances` |

- N'importe quel pod peut recevoir l'appel : le verrou (`verrou_traitement`) et l'état du batch sont en base. Un appel répété ne relance rien.
- Le batch échoue ou son pod s'arrête : il reprend au dernier lot validé, éventuellement sur un autre pod.
- `/api/v1/traitements` n'est pas routé par Kong et exige `PASSERELLE_SECRET`.
- Aucun horaire de batch dans le code Java : ils sont seulement dans les CronJobs. Avec Docker Compose, rien ne se lance tout seul : la génération se lance depuis l'écran « Traitements », les relances par l'API.

```bash
kubectl -n iard create job essai --from=cronjob/generation-quittances   # lancer sans attendre le 20
kubectl -n iard logs -f job/essai
```

L'overlay local suppose un contrôleur Ingress et les images `iard/*` présentes sur le cluster ; les adresses sont http://iard.localhost et http://indemnia.iard.localhost.

**GitHub Actions** : secrets `SONAR_TOKEN` et `SONAR_HOST_URL` pour l'analyse ; variable `DEPLOIEMENT_ACTIF=true` et secret `KUBE_CONFIG` pour le déploiement. Le namespace `iard` et le secret `iard-secrets` doivent exister sur le cluster.

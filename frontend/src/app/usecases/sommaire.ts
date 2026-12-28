/** Menu des use cases, séparé des fiches pour ne pas alourdir le premier chargement. */
export const SOMMAIRE = [
  { nom: 'Métier', fiches: [
    { id: 'souscription', titre: 'Souscription' }, { id: 'sinistres', titre: 'Sinistres' },
    { id: 'impayes', titre: 'Impayés' }, { id: 'chatbot', titre: 'Chatbot' },
  ] },
  { nom: 'Développement', fiches: [
    { id: 'micro-services', titre: 'Micro-services' }, { id: 'api-rest', titre: 'API REST' }, { id: 'angular', titre: 'Angular' },
    { id: 'kafka', titre: 'Kafka' }, { id: 'spring-batch', titre: 'Spring Batch' }, { id: 'batch-kubernetes', titre: 'Batch sur Kubernetes' },
  ] },
  { nom: 'Sécurité et API', fiches: [
    { id: 'keycloak', titre: 'Authentification' }, { id: 'api-gateway', titre: 'API Gateway Kong' }, { id: 'openapi', titre: 'Swagger / OpenAPI' },
  ] },
  { nom: 'Qualité et livraison', fiches: [
    { id: 'tests', titre: 'Tests' }, { id: 'sonarqube', titre: 'SonarQube' }, { id: 'ci-cd', titre: 'CI/CD' },
    { id: 'docker-kubernetes', titre: 'Docker et Kubernetes' }, { id: 'supervision', titre: 'Logstash et Kibana' }, { id: 'scrum', titre: 'Scrum' },
  ] },
];

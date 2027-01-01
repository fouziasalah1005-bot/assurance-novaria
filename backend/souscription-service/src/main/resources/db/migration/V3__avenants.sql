-- Réponses à jour de l'assuré après un avenant. Le devis d'origine, lui, ne change jamais.
create table risque_contrat (
    contrat_id  uuid primary key,
    assure_id   varchar(60) not null,
    demande     text        not null,
    avenants    int         not null,
    version     bigint      not null default 0
);

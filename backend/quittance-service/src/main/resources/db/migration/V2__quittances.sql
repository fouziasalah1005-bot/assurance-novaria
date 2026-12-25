-- Copie locale des contrats à facturer, alimentée par Kafka (topic iard.contrats)
create table contrat_a_facturer (
    id                uuid primary key,
    numero            varchar(20)    not null,
    assure_id         varchar(60)    not null,
    nom_assure        varchar(120)   not null,
    fractionnement    varchar(20)    not null,
    montant_echeance  numeric(10, 2) not null,
    date_effet        date           not null,
    date_fin          date,
    actif             boolean        not null,
    -- contrat fictif créé pour démontrer le traitement de masse
    charge            boolean        not null default false,
    maj_le            timestamptz    not null
);

create table quittance (
    id                   uuid primary key,
    numero               varchar(40)    not null unique,
    contrat_id           uuid           not null,
    numero_contrat       varchar(20)    not null,
    assure_id            varchar(60)    not null,
    nom_assure           varchar(120)   not null,
    periode_debut        date           not null,
    periode_fin          date           not null,
    date_echeance        date           not null,
    montant              numeric(10, 2) not null,
    statut               varchar(30)    not null,
    charge               boolean        not null default false,
    mise_en_demeure_le   date,
    suspendue_le         date,
    payee_le             date,
    version              bigint         not null default 0,
    -- Relancer le traitement ne peut jamais facturer deux fois la même période
    constraint uk_quittance_periode unique (contrat_id, periode_debut)
);
create index idx_quittance_assure on quittance (assure_id);
create index idx_quittance_statut on quittance (statut, date_echeance);

create table appel_cotisation (
    quittance_id  uuid primary key references quittance (id),
    objet         varchar(200)   not null,
    montant       numeric(10, 2) not null,
    a_payer_avant date           not null,
    genere_le     timestamptz    not null
);

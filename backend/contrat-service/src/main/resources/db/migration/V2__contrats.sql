create table devis (
    id                uuid primary key,
    reference         varchar(20)    not null unique,
    assure_id         varchar(60)    not null,
    produit           varchar(20)    not null,
    formule           varchar(20)    not null,
    fractionnement    varchar(20)    not null,
    objet_assure      varchar(200)   not null,
    demande           text           not null,
    prime_ttc         numeric(10, 2) not null,
    montant_echeance  numeric(10, 2) not null,
    cree_le           date           not null,
    expire_le         date           not null,
    transforme        boolean        not null default false,
    version           bigint         not null default 0
);
create index idx_devis_assure on devis (assure_id);

create table contrat (
    id                     uuid primary key,
    numero                 varchar(20)    not null unique,
    devis_id               uuid unique references devis (id),
    assure_id              varchar(60)    not null,
    nom_assure             varchar(120)   not null,
    produit                varchar(20)    not null,
    formule                varchar(20)    not null,
    fractionnement         varchar(20)    not null,
    objet_assure           varchar(200)   not null,
    prime_ttc              numeric(10, 2) not null,
    montant_echeance       numeric(10, 2) not null,
    franchise              numeric(10, 2) not null,
    iban_fin               varchar(4)     not null,
    date_effet             date           not null,
    date_fin               date,
    suspendu_depuis        date,
    statut                 varchar(30)    not null,
    motif_fin              varchar(40),
    signe_le               timestamptz,
    empreinte_signature    varchar(64),
    cree_le                timestamptz    not null,
    version                bigint         not null default 0
);
create index idx_contrat_assure on contrat (assure_id);
create index idx_contrat_statut on contrat (statut);

create table code_signature (
    contrat_id  uuid primary key references contrat (id),
    empreinte   varchar(100) not null,
    expire_le   timestamptz  not null,
    tentatives  int          not null
);

create sequence seq_devis start 1001;
create sequence seq_contrat start 1001;

-- Dossiers reçus de Novaria par Kafka (topic iard.sinistres). L'identifiant est celui du sinistre dans Novaria
create table dossier (
    id                  uuid primary key,
    numero              varchar(20)    not null unique,
    numero_contrat      varchar(20)    not null,
    nom_assure          varchar(120)   not null,
    type                varchar(60)    not null,
    date_survenance     date           not null,
    declare_le          date           not null,
    lieu                varchar(150)   not null,
    description         varchar(2000)  not null,
    montant_estime      numeric(10, 2) not null,
    franchise           numeric(10, 2) not null,
    garantie_acquise    boolean        not null,
    hors_delai          boolean        not null,
    analyse_couverture  varchar(300)   not null,
    statut              varchar(20)    not null,
    montant_expertise   numeric(10, 2),
    vetuste             int,
    montant_indemnise   numeric(10, 2),
    version             bigint         not null default 0
);
create index idx_dossier_statut on dossier (statut);

create table etape_dossier (
    dossier_id   uuid          not null references dossier (id),
    rang         int           not null,
    statut       varchar(20)   not null,
    date         timestamptz   not null,
    auteur       varchar(120)  not null,
    commentaire  varchar(1000) not null,
    primary key (dossier_id, rang)
);

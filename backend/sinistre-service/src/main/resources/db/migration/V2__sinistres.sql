-- Copie locale des contrats, alimentée par Kafka (topic iard.contrats)
create table contrat_projete (
    id               uuid primary key,
    numero           varchar(20)    not null,
    assure_id        varchar(60)    not null,
    nom_assure       varchar(120)   not null,
    produit          varchar(20)    not null,
    garanties        varchar(300)   not null,
    franchise        numeric(10, 2) not null,
    date_effet       date           not null,
    date_fin         date,
    suspendu_depuis  date,
    maj_le           timestamptz    not null
);

create table sinistre (
    id                  uuid primary key,
    numero              varchar(20)    not null unique,
    contrat_id          uuid           not null,
    numero_contrat      varchar(20)    not null,
    assure_id           varchar(60)    not null,
    nom_assure          varchar(120)   not null,
    type                varchar(40)    not null,
    date_survenance     date           not null,
    declare_le          date           not null,
    lieu                varchar(150)   not null,
    description         varchar(2000)  not null,
    montant_estime      numeric(10, 2) not null,
    franchise           numeric(10, 2) not null,
    garantie_acquise    boolean        not null,
    hors_delai          boolean        not null,
    explication         varchar(300)   not null,
    statut              varchar(20)    not null,
    montant_expertise   numeric(10, 2),
    vetuste             int,
    montant_indemnise   numeric(10, 2),
    version             bigint         not null default 0
);
create index idx_sinistre_assure on sinistre (assure_id);
create index idx_sinistre_statut on sinistre (statut);

create table etape_sinistre (
    sinistre_id  uuid          not null references sinistre (id),
    rang         int           not null,
    statut       varchar(20)   not null,
    date         timestamptz   not null,
    auteur       varchar(120)  not null,
    commentaire  varchar(1000) not null,
    primary key (sinistre_id, rang)
);

create sequence seq_sinistre start 1001;

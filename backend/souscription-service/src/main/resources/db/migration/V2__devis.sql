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
    contrat_id        uuid unique,
    version           bigint         not null default 0
);
create index idx_devis_assure on devis (assure_id);

create sequence seq_devis start 1001;

-- Un avenant modifie un contrat en cours. La table garde les conditions d'avant et d'après.
create table avenant (
    id                 uuid primary key,
    contrat_id         uuid           not null references contrat (id),
    rang               int            not null,
    date_effet         date           not null,
    ancienne_formule   varchar(40)    not null,
    nouvelle_formule   varchar(40)    not null,
    ancien_objet       varchar(200)   not null,
    nouvel_objet       varchar(200)   not null,
    ancienne_prime     numeric(10, 2) not null,
    nouvelle_prime     numeric(10, 2) not null,
    ancienne_echeance  numeric(10, 2) not null,
    nouvelle_echeance  numeric(10, 2) not null,
    cree_le            timestamptz    not null,
    unique (contrat_id, rang)
);

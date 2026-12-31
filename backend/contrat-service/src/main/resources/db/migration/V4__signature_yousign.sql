-- Signature confiée à Yousign. L'identifiant de la demande est celui donné par Yousign.
create table demande_signature (
    id            varchar(60)   primary key,
    contrat_id    uuid          not null references contrat (id),
    document_id   varchar(60)   not null,
    lien          varchar(500)  not null,
    empreinte     varchar(64)   not null,
    statut        varchar(20)   not null,
    cree_le       timestamptz   not null,
    expire_le     timestamptz   not null
);
create index idx_demande_signature_contrat on demande_signature (contrat_id);

alter table contrat add column signe_par_yousign boolean not null default false;

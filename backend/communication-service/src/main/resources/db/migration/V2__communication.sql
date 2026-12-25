create table notification (
    id               bigserial primary key,
    evenement_id     uuid          not null,
    -- identifiant d'un assuré, ou « gestionnaires » pour toute l'équipe
    destinataire     varchar(60)   not null,
    titre            varchar(200)  not null,
    message          varchar(1200) not null,
    lien             varchar(200),
    lue              boolean       not null default false,
    cree_le          timestamptz   not null,
    -- un évènement livré deux fois par Kafka ne notifie qu'une fois
    constraint uk_notification unique (evenement_id, destinataire)
);
create index idx_notification_destinataire on notification (destinataire, cree_le desc);

create table journal_evenement (
    evenement_id    uuid primary key,
    topic           varchar(100) not null,
    partition_no    int          not null,
    position        bigint       not null,
    cle             varchar(100) not null,
    type            varchar(60)  not null,
    correlation_id  varchar(64),
    contenu         text         not null,
    emis_le         timestamptz  not null,
    recu_le         timestamptz  not null
);
create index idx_journal_recu on journal_evenement (emis_le desc);

-- Dernier état connu des dossiers de l'assuré, pour les réponses personnalisées du chatbot
create table dossier (
    reference   varchar(40) primary key,
    nature      varchar(20)  not null,
    assure_id   varchar(60)  not null,
    libelle     varchar(250) not null,
    statut      varchar(40)  not null,
    maj_le      timestamptz  not null
);
create index idx_dossier_assure on dossier (assure_id, nature);

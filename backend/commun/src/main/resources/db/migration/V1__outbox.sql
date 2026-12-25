create table message_sortant (
    id       bigserial primary key,
    topic    varchar(100) not null,
    cle      varchar(100) not null,
    contenu  text         not null,
    cree_le  timestamptz  not null
);

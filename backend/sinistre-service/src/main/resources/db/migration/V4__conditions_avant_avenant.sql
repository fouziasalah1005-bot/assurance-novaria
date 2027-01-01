-- Garanties et franchise remplacées par un avenant : un sinistre survenu avant garde les anciennes conditions
create table conditions_contrat (
    contrat_id  uuid           not null references contrat_projete (id),
    garanties   varchar(300)   not null,
    franchise   numeric(10, 2) not null,
    jusqu_au    date           not null,
    primary key (contrat_id, jusqu_au)
);

-- Périodes de suspension terminées : un sinistre survenu pendant l'une d'elles reste non garanti après paiement
create table suspension_contrat (
    contrat_id  uuid not null references contrat_projete (id),
    debut       date not null,
    fin         date not null,
    primary key (contrat_id, debut, fin)
);

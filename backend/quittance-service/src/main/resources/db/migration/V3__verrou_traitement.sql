-- Un seul pod à la fois peut décider de lancer un traitement. La ligne disparaît dès que le lancement est enregistré.
create table verrou_traitement (
    traitement  varchar(100) primary key,
    detenteur   uuid        not null,
    -- Si le pod s'arrête avant de libérer le verrou, un autre peut le prendre après cette heure
    expire_le   timestamptz not null
);

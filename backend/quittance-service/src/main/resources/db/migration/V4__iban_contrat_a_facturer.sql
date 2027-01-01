-- Compte à prélever. Vide si l'IBAN a déjà été contrôlé à la souscription : il n'est alors ni transmis ni conservé
alter table contrat_a_facturer add column iban varchar(34);

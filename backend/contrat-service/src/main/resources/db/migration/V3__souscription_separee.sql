-- Les devis appartiennent désormais à souscription-service, qui a sa propre base.
-- Le contrat conserve les conditions souscrites : elles ne changent pas si le catalogue des formules évolue.
alter table contrat add column libelle_formule varchar(40);
alter table contrat add column garanties varchar(300);

update contrat set
    libelle_formule = case formule
        when 'TIERS' then 'Au tiers'
        when 'TIERS_PLUS' then 'Tiers étendu'
        when 'TOUS_RISQUES' then 'Tous risques'
        when 'ESSENTIEL' then 'Essentiel'
        when 'CONFORT' then 'Confort'
        when 'INTEGRAL' then 'Intégral'
    end,
    garanties = case formule
        when 'TIERS' then 'RESPONSABILITE_CIVILE,ASSISTANCE'
        when 'TIERS_PLUS' then 'RESPONSABILITE_CIVILE,BRIS_DE_GLACE,VOL,INCENDIE,CATASTROPHE_NATURELLE,ASSISTANCE'
        when 'TOUS_RISQUES' then 'RESPONSABILITE_CIVILE,BRIS_DE_GLACE,VOL,INCENDIE,DOMMAGES_TOUS_ACCIDENTS,CATASTROPHE_NATURELLE,ASSISTANCE'
        when 'ESSENTIEL' then 'RESPONSABILITE_CIVILE,INCENDIE,DEGAT_DES_EAUX,CATASTROPHE_NATURELLE'
        when 'CONFORT' then 'RESPONSABILITE_CIVILE,VOL,INCENDIE,DEGAT_DES_EAUX,CATASTROPHE_NATURELLE'
        when 'INTEGRAL' then 'RESPONSABILITE_CIVILE,BRIS_DE_GLACE,VOL,INCENDIE,DEGAT_DES_EAUX,CATASTROPHE_NATURELLE,ASSISTANCE'
    end;

alter table contrat alter column libelle_formule set not null;
alter table contrat alter column garanties set not null;

alter table contrat drop constraint contrat_devis_id_fkey;
drop table devis;
drop sequence seq_devis;

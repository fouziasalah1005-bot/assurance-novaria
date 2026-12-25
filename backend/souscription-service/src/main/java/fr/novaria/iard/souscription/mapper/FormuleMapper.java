package fr.novaria.iard.souscription.mapper;

import fr.novaria.iard.souscription.dto.FormuleDto;
import fr.novaria.iard.souscription.enums.Formule;
import org.springframework.stereotype.Component;

@Component
public class FormuleMapper {

    public FormuleDto versDto(Formule f) {
        return new FormuleDto(f, f.getProduit(), f.getLibelle(), f.getFranchise(), f.getGaranties());
    }
}

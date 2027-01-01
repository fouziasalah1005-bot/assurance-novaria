package fr.novaria.iard.contrat.dto;

/** Résultat d'une demande créée et activée chez Yousign. */
public record DemandeYousignDto(String demandeId, String documentId, String empreinteDocument, String lien) {
}

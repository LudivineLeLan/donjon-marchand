package fr.epsi.donjon_marchand.dto;

public record LigneCommandeDTO(
        Long objetId,
        String nomObjet,
        Integer quantite,
        Double prixUnitaire) {
}

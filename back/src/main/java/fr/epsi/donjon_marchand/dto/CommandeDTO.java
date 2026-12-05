package fr.epsi.donjon_marchand.dto;

import fr.epsi.donjon_marchand.entity.StatutCommande;
import java.time.LocalDateTime;
import java.util.List;

public record CommandeDTO(
        Long id,
        LocalDateTime dateCreation,
        StatutCommande statut,
        List<LigneCommandeDTO> lignes) {
}

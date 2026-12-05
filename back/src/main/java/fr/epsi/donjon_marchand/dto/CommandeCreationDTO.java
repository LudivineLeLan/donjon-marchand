package fr.epsi.donjon_marchand.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record CommandeCreationDTO(
        @NotEmpty List<@Valid LigneCommandeCreationDTO> lignes) {
}

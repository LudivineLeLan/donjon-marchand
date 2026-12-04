package fr.epsi.donjon_marchand.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record LigneCommandeCreationDTO(
        @NotNull Long objetId,
        @NotNull @Positive Integer quantite) {
}

package fr.epsi.donjon_marchand.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public record ObjetDTO(
        Long id,
        @NotBlank String nom,
        String description,
        @NotNull @Positive Double prix,
        @NotNull @PositiveOrZero Integer quantiteStock) {
}
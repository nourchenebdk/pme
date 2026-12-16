package fr.petitemaison.troc.annonce;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AnnonceRequete(
        @NotBlank @Size(max = 100) String titre,
        @NotBlank @Size(max = 1000) String description,
        @NotNull Categorie categorie,
        @NotNull TypeAnnonce type) {
}
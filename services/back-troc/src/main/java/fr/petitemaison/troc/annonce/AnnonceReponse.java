package fr.petitemaison.troc.annonce;

import java.time.Instant;

public record AnnonceReponse(Long id, String titre, String description,
                             Categorie categorie, TypeAnnonce type, Instant publieeLe) {

    static AnnonceReponse depuis(Annonce a) {
        return new AnnonceReponse(a.getId(), a.getTitre(), a.getDescription(),
                a.getCategorie(), a.getType(), a.getPublieeLe());
    }
}
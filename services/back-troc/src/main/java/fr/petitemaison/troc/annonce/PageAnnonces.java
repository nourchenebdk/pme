package fr.petitemaison.troc.annonce;

import java.util.List;

public record PageAnnonces(List<AnnonceReponse> contenu, int page, int taille, long total) {
}
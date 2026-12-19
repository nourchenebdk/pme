package fr.petitemaison.troc.evenement;

import fr.petitemaison.troc.annonce.Categorie;
import fr.petitemaison.troc.annonce.TypeAnnonce;

import java.time.Instant;

/**
 * Message envoyé dans Kafka quand une annonce est publiée.
 * Minimisation RGPD : ni description ni pseudo de l'auteur, seulement son identifiant opaque.
 */
public record AnnoncePubliee(Long id, String titre, Categorie categorie, TypeAnnonce type,
                             String auteurId, Instant publieeLe) {
}
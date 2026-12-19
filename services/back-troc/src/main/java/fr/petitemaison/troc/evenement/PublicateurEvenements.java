package fr.petitemaison.troc.evenement;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.databind.json.JsonMapper;

/**
 * Envoie dans Kafka les annonces publiées, au format JSON.
 */
@Component
public class PublicateurEvenements {

    public static final String TOPIC = "troc.annonce-publiee";

    private static final Logger log = LoggerFactory.getLogger(PublicateurEvenements.class);

    private final KafkaTemplate<String, String> kafka;
    private final JsonMapper json;

    public PublicateurEvenements(KafkaTemplate<String, String> kafka, JsonMapper json) {
        this.kafka = kafka;
        this.json = json;
    }

    // Appelé seulement APRÈS le commit en base : pas de message si l'enregistrement échoue.
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publier(AnnoncePubliee evenement) {
        // Clé = catégorie : les annonces d'une même catégorie restent dans l'ordre.
        kafka.send(TOPIC, evenement.categorie().name(), json.writeValueAsString(evenement))
                // Envoi asynchrone : on journalise un échec pour ne pas le perdre en silence.
                .whenComplete((resultat, erreur) -> {
                    if (erreur != null) {
                        log.error("Échec d'envoi Kafka pour l'annonce {}", evenement.id(), erreur);
                    }
                });
    }
}
package fr.petitemaison.troc.annonce;

import fr.petitemaison.troc.evenement.AnnoncePubliee;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AnnonceService {

    private final AnnonceRepository repository;
    private final ApplicationEventPublisher evenements;

    public AnnonceService(AnnonceRepository repository, ApplicationEventPublisher evenements) {
        this.repository = repository;
        this.evenements = evenements;
    }

    @Transactional
    public AnnonceReponse publier(AnnonceRequete requete, String auteurId) {
        Annonce annonce = new Annonce(requete.titre(), requete.description(),
                requete.categorie(), requete.type(), auteurId);
        Annonce enregistree = repository.save(annonce);
        // Envoyé dans Kafka seulement après le commit (voir PublicateurEvenements)
        evenements.publishEvent(new AnnoncePubliee(enregistree.getId(), enregistree.getTitre(),
                enregistree.getCategorie(), enregistree.getType(),
                enregistree.getAuteurId(), enregistree.getPublieeLe()));
        return AnnonceReponse.depuis(enregistree);
    }

    @Transactional(readOnly = true)
    public PageAnnonces lister(Categorie categorie, int page, int taille) {
        PageRequest pageRequest = PageRequest.of(page, taille);
        Page<Annonce> resultat = (categorie == null)
                ? repository.findByMasqueeFalseOrderByPublieeLeDesc(pageRequest)
                : repository.findByCategorieAndMasqueeFalseOrderByPublieeLeDesc(categorie, pageRequest);
        return new PageAnnonces(resultat.map(AnnonceReponse::depuis).getContent(),
                page, taille, resultat.getTotalElements());
    }

    @Transactional(readOnly = true)
    public AnnonceReponse lire(Long id) {
        return repository.findById(id)
                .filter(a -> !a.isMasquee())
                .map(AnnonceReponse::depuis)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Annonce introuvable"));
    }

    @Transactional
    public void masquer(Long id) {
        Annonce annonce = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Annonce introuvable"));
        annonce.masquer();
    }
}
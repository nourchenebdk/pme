package fr.petitemaison.troc.annonce;

import fr.petitemaison.troc.evenement.AnnoncePubliee;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnnonceServiceTest {

    @Mock
    AnnonceRepository repository;      // fausse base de données, contrôlée par le test

    @Mock
    ApplicationEventPublisher evenements;  // faux publicateur d'événements

    @InjectMocks
    AnnonceService service;            // le vrai service, branché sur la fausse base

    @Test
    void publier_enregistre_l_annonce_avec_l_auteur_du_jeton() {
        when(repository.save(any(Annonce.class))).thenAnswer(appel -> appel.getArgument(0));
        AnnonceRequete requete = new AnnonceRequete("Figurine Freddy", "Echange",
                Categorie.FIGURINE, TypeAnnonce.ECHANGE);

        AnnonceReponse reponse = service.publier(requete, "id-alice");

        assertThat(reponse.titre()).isEqualTo("Figurine Freddy");
        assertThat(reponse.categorie()).isEqualTo(Categorie.FIGURINE);
        verify(repository).save(argThat(a -> a.getAuteurId().equals("id-alice")));

        // L'événement est publié avec l'auteur et la catégorie
        ArgumentCaptor<AnnoncePubliee> evenement = ArgumentCaptor.forClass(AnnoncePubliee.class);
        verify(evenements).publishEvent(evenement.capture());
        assertThat(evenement.getValue().auteurId()).isEqualTo("id-alice");
        assertThat(evenement.getValue().categorie()).isEqualTo(Categorie.FIGURINE);
    }

    @Test
    void lire_une_annonce_masquee_renvoie_404() {
        Annonce annonce = new Annonce("t", "d", Categorie.BD, TypeAnnonce.DON, "id");
        annonce.masquer();
        when(repository.findById(1L)).thenReturn(Optional.of(annonce));

        assertThatThrownBy(() -> service.lire(1L))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode().value()).isEqualTo(404));
    }

    @Test
    void masquer_passe_l_annonce_a_masquee() {
        Annonce annonce = new Annonce("t", "d", Categorie.BD, TypeAnnonce.DON, "id");
        when(repository.findById(1L)).thenReturn(Optional.of(annonce));

        service.masquer(1L);

        assertThat(annonce.isMasquee()).isTrue();
    }

    @Test
    void masquer_une_annonce_inexistante_renvoie_404() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.masquer(99L))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode().value()).isEqualTo(404));
    }
}
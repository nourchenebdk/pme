package fr.petitemaison.troc.annonce;

import fr.petitemaison.troc.evenement.PublicateurEvenements;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Démarre toute l'application avec un vrai PostgreSQL créé par Testcontainers
@SpringBootTest(properties = "spring.datasource.url=jdbc:tc:postgresql:17-alpine:///troc")
@AutoConfigureMockMvc
class AnnonceApiIntegrationTest {

    @Autowired
    MockMvc mvc;               // envoie de fausses requêtes HTTP à l'application

    @Autowired
    AnnonceRepository repository;

    @MockitoBean
    KafkaTemplate<String, String> kafka;   // faux Kafka : pas besoin d'un vrai broker

    private static final String ANNONCE = """
            {"titre":"Figurine Freddy","description":"Echange","categorie":"FIGURINE","type":"ECHANGE"}""";

    // Le faux Kafka répond « envoyé » : évite un null dans whenComplete
    @BeforeEach
    void kafkaRepondOk() {
        when(kafka.send(anyString(), anyString(), anyString()))
                .thenReturn(CompletableFuture.completedFuture(null));
    }

    // Un faux jeton, comme ceux de Keycloak
    private RequestPostProcessor jeton(String sub, String role) {
        return jwt().jwt(j -> j.subject(sub)).authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Test
    void sans_jeton_la_requete_est_refusee() throws Exception {
        mvc.perform(get("/api/troc/annonces"))
           .andExpect(status().isUnauthorized());
    }

    @Test
    void un_membre_publie_puis_retrouve_son_annonce() throws Exception {
        mvc.perform(post("/api/troc/annonces").with(jeton("id-alice", "membre"))
                .contentType(MediaType.APPLICATION_JSON).content(ANNONCE))
           .andExpect(status().isCreated())
           .andExpect(jsonPath("$.titre").value("Figurine Freddy"))
           .andExpect(jsonPath("$.auteurId").doesNotExist());

        mvc.perform(get("/api/troc/annonces?categorie=FIGURINE").with(jeton("id-alice", "membre")))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$.contenu[0].titre").value("Figurine Freddy"));

        // Après le commit : message sur le bon topic, clé = catégorie, sans description ni pseudo (minimisation RGPD)
        ArgumentCaptor<String> valeur = ArgumentCaptor.forClass(String.class);
        verify(kafka).send(eq(PublicateurEvenements.TOPIC), eq("FIGURINE"), valeur.capture());
        assertThat(valeur.getValue())
                .contains("\"auteurId\":\"id-alice\"")
                .doesNotContain("description")
                .doesNotContain("pseudo");
    }

    @Test
    void un_titre_vide_est_refuse() throws Exception {
        mvc.perform(post("/api/troc/annonces").with(jeton("id-alice", "membre"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"titre\":\"\",\"description\":\"x\",\"categorie\":\"BD\",\"type\":\"DON\"}"))
           .andExpect(status().isBadRequest());
    }

    @Test
    void un_membre_ne_peut_pas_masquer() throws Exception {
        Long id = repository.save(new Annonce("t", "d", Categorie.BD, TypeAnnonce.DON, "id-x")).getId();
        mvc.perform(patch("/api/troc/annonces/" + id + "/masquer").with(jeton("id-alice", "membre")))
           .andExpect(status().isForbidden());
    }

    @Test
    void la_moderatrice_masque_une_annonce() throws Exception {
        Long id = repository.save(new Annonce("t", "d", Categorie.BD, TypeAnnonce.DON, "id-x")).getId();
        mvc.perform(patch("/api/troc/annonces/" + id + "/masquer").with(jeton("id-emilie", "moderateur")))
           .andExpect(status().isNoContent());
        mvc.perform(get("/api/troc/annonces/" + id).with(jeton("id-alice", "membre")))
           .andExpect(status().isNotFound());
    }
}
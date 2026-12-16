package fr.petitemaison.troc.annonce;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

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

    private static final String ANNONCE = """
            {"titre":"Figurine Freddy","description":"Echange","categorie":"FIGURINE","type":"ECHANGE"}""";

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
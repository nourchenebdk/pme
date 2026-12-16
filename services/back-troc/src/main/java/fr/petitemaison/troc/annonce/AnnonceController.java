package fr.petitemaison.troc.annonce;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

@RestController
@RequestMapping("/api/troc/annonces")
@Validated
public class AnnonceController {

    private final AnnonceService service;

    public AnnonceController(AnnonceService service) {
        this.service = service;
    }

    // US1 : publier
    @PostMapping
    public ResponseEntity<AnnonceReponse> publier(@Valid @RequestBody AnnonceRequete requete,
                                                  @AuthenticationPrincipal Jwt jwt) {
        AnnonceReponse cree = service.publier(requete, jwt.getSubject());
        return ResponseEntity.created(URI.create("/api/troc/annonces/" + cree.id())).body(cree);
    }

    // US2 : lister (filtre par catégorie facultatif)
    @GetMapping
    public PageAnnonces lister(@RequestParam(required = false) Categorie categorie,
                               @RequestParam(defaultValue = "0") @Min(0) int page,
                               @RequestParam(defaultValue = "20") @Min(1) @Max(50) int taille) {
        return service.lister(categorie, page, taille);
    }

    @GetMapping("/{id}")
    public AnnonceReponse lire(@PathVariable Long id) {
        return service.lire(id);
    }

    // US5 : masquer (modérateur uniquement, voir SecuriteConfig)
    @PatchMapping("/{id}/masquer")
    public ResponseEntity<Void> masquer(@PathVariable Long id) {
        service.masquer(id);
        return ResponseEntity.noContent().build();
    }
}
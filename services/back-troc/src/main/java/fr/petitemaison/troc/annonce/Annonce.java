package fr.petitemaison.troc.annonce;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "annonce")
public class Annonce {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String titre;

    @Column(nullable = false, length = 1000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Categorie categorie;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TypeAnnonce type;

    @Column(name = "auteur_id", nullable = false, length = 64)
    private String auteurId;

    @Column(nullable = false)
    private boolean masquee = false;

    @Column(name = "publiee_le", nullable = false)
    private Instant publieeLe;

    protected Annonce() {
        // exigé par JPA
    }

    public Annonce(String titre, String description, Categorie categorie,
                   TypeAnnonce type, String auteurId) {
        this.titre = titre;
        this.description = description;
        this.categorie = categorie;
        this.type = type;
        this.auteurId = auteurId;
        this.publieeLe = Instant.now();
    }

    public void masquer() {
        this.masquee = true;
    }

    public Long getId() { return id; }
    public String getTitre() { return titre; }
    public String getDescription() { return description; }
    public Categorie getCategorie() { return categorie; }
    public TypeAnnonce getType() { return type; }
    public String getAuteurId() { return auteurId; }
    public boolean isMasquee() { return masquee; }
    public Instant getPublieeLe() { return publieeLe; }
}
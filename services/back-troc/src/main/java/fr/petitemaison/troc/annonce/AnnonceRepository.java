package fr.petitemaison.troc.annonce;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AnnonceRepository extends JpaRepository<Annonce, Long> {

    Page<Annonce> findByMasqueeFalseOrderByPublieeLeDesc(Pageable pageable);

    Page<Annonce> findByCategorieAndMasqueeFalseOrderByPublieeLeDesc(Categorie categorie, Pageable pageable);
}
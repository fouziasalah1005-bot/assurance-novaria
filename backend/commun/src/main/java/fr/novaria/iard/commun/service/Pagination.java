package fr.novaria.iard.commun.service;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

/** Bornes communes à toutes les recherches : une page trop grande ne peut pas saturer le service. */
public final class Pagination {

    private static final int TAILLE_MAX = 100;

    private Pagination() {
    }

    public static PageRequest de(int page, int taille, Sort tri) {
        return PageRequest.of(Math.max(page, 0), Math.clamp(taille, 1, TAILLE_MAX), tri);
    }
}

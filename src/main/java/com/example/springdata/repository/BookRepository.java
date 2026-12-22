package com.example.springdata.repository;

import com.example.springdata.entity.Book;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * COMMENT CA MARCHE ?
 * -------------------
 * Spring Data lit le NOM de la methode et le decoupe :
 *
 *     findDistinctByPriceLessThanAndAuthorCountryOrderByTitleAsc
 *     |    |        |  |             |   |                |
 *     |    |        |  |             |   |                +-> tri
 *     |    |        |  |             |   +-> propriete traversee : author.country
 *     |    |        |  |             +-> AND
 *     |    |        |  +-> mot-cle : LessThan  (price < ?)
 *     |    |        +-> propriete : price
 *     |    +-> modificateur : Distinct
 *     +-> sujet : find (aussi read, get, query, count, exists, delete)
 *
 * Il genere alors le JPQL, puis le SQL. Aucune implementation a ecrire !
 */
public interface BookRepository extends JpaRepository<Book, Long> {

    // =====================================================================
    // 1. LES BASES
    // =====================================================================

    /** WHERE lower(title) LIKE lower('%?%') */
    List<Book> findByTitleContainingIgnoreCase(String fragment);

    /** WHERE price BETWEEN ? AND ? AND available = true ORDER BY price ASC */
    List<Book> findByPriceBetweenAndAvailableTrueOrderByPriceAsc(BigDecimal min, BigDecimal max);

    /** SELECT count(*) ... WHERE author_id = ? */
    long countByAuthorId(Long authorId);

    /** SELECT (count > 0) ... WHERE isbn = ? */
    boolean existsByIsbn(String isbn);

    /** Optional : 0 ou 1 resultat (exception s'il y en a plus d'un) */
    Optional<Book> findByIsbn(String isbn);

    // =====================================================================
    // 2. TRAVERSER LES RELATIONS (jointures automatiques)
    // =====================================================================

    /**
     * "AuthorLastName" => book.author.lastName (JOIN sur authors).
     * Astuce : on peut lever l'ambiguite avec un underscore : findByAuthor_LastName...
     */
    List<Book> findByAuthor_LastNameIgnoreCaseAndPublishedDateAfter(String lastName, LocalDate date);

    /**
     * Relation N-N + collection : livres appartenant a AU MOINS UNE des categories.
     * "Distinct" evite les doublons crees par la jointure.
     */
    List<Book> findDistinctByCategories_NameIn(Collection<String> categoryNames);

    // =====================================================================
    // 3. LIMITER ET TRIER
    // =====================================================================

    /** Les 3 livres les plus longs des auteurs d'un pays : LIMIT 3 */
    List<Book> findTop3ByAuthor_CountryIgnoreCaseOrderByPagesDesc(String country);

    /** Le livre le plus recent d'un auteur */
    Optional<Book> findFirstByAuthor_LastNameIgnoreCaseOrderByPublishedDateDesc(String lastName);

    // =====================================================================
    // 4. PAGINATION
    // =====================================================================

    /** Pageable = numero de page + taille + tri. Page contient aussi le total (requete count). */
    Page<Book> findByAvailableTrue(Pageable pageable);

    // =====================================================================
    // 5. LA METHODE COMPLEXE : tout combiner dans un seul nom
    // =====================================================================

    /**
     * Livres :
     *   - disponibles                        (AvailableTrue)
     *   - avec au moins N pages              (PagesGreaterThanEqual)
     *   - moins chers qu'un prix             (PriceLessThan)
     *   - dans l'une des categories donnees  (Categories_NameIn)
     *   - ecrits par un auteur d'un pays     (Author_CountryIgnoreCase)
     * tries par date de publication decroissante puis titre croissant.
     *
     * ATTENTION : And/Or sont evalues dans l'ordre sans parentheses possibles.
     * Pour une logique complexe avec parentheses -> @Query ou Specification.
     */
    List<Book>
    findDistinctByAvailableTrueAndPagesGreaterThanEqualAndPriceLessThanAndCategories_NameInAndAuthor_CountryIgnoreCaseOrderByPublishedDateDescTitleAsc(
            int minPages,
            BigDecimal maxPrice,
            Collection<String> categoryNames,
            String country);

    /** Exemple avec OR : WHERE language = ? OR title LIKE '?%' */
    List<Book> findByLanguageOrTitleStartingWithIgnoreCase(String language, String titlePrefix);

    // =====================================================================
    // 6. PROJECTIONS : ne recuperer que ce dont on a besoin
    // =====================================================================

    /** Retourne des BookSummary (title, price, author.lastName) au lieu d'entites completes */
    List<BookSummary> findByLanguageOrderByPriceDesc(String language);

    /** Projection dynamique : l'appelant choisit le type (Book.class, BookSummary.class...) */
    <T> List<T> findByAvailableTrue(Class<T> type);

    // =====================================================================
    // 7. QUAND LE NOM DEVIENT TROP LONG : @Query (JPQL)
    // =====================================================================

    /** JOIN FETCH : charge les livres ET leur auteur en une seule requete (evite le probleme N+1) */
    @Query("select b from Book b join fetch b.author where b.price > :min order by b.price desc")
    List<Book> findExpensiveWithAuthor(@Param("min") BigDecimal min);

    /** Recherche multi-criteres avec parametres optionnels (null = ignore le filtre) */
    @Query("""
            select distinct b from Book b
            left join b.categories c
            where (:category is null or c.name = :category)
              and (:maxPrice is null or b.price <= :maxPrice)
              and (:onlyAvailable = false or b.available = true)
            """)
    List<Book> search(@Param("category") String category,
                      @Param("maxPrice") BigDecimal maxPrice,
                      @Param("onlyAvailable") boolean onlyAvailable);

    /** SQL natif (specifique a la base) */
    @Query(value = "select * from books where extract(year from published_date) = :year",
            nativeQuery = true)
    List<Book> findPublishedInYear(@Param("year") int year);

    // =====================================================================
    // 8. MODIFICATIONS EN MASSE
    // =====================================================================

    /**
     * UPDATE en une seule requete. Retourne le nombre de lignes modifiees.
     * clearAutomatically = vide le cache de 1er niveau pour ne pas relire d'anciennes valeurs.
     * Doit etre appele dans une transaction.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Book b set b.price = b.price * (1 - :rate) where b.available = true and b.pages > :pages")
    int applyDiscount(@Param("rate") BigDecimal rate, @Param("pages") int pages);

    /**
     * DELETE derive : Spring charge d'abord les entites puis les supprime une a une
     * (les liaisons N-N sont donc nettoyees). Necessite une transaction.
     */
    long deleteByAvailableFalseAndPublishedDateBefore(LocalDate date);
}

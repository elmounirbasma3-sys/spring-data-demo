package com.example.springdata.repository;

import com.example.springdata.entity.Author;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;

public interface AuthorRepository extends JpaRepository<Author, Long> {

    List<Author> findByLastNameStartingWithIgnoreCase(String prefix);

    List<Author> findByCountryInOrderByLastNameAsc(Collection<String> countries);

    /** Auteurs ayant au moins un livre dont le prix depasse X (jointure sur la collection books) */
    List<Author> findDistinctByBooks_PriceGreaterThan(BigDecimal price);

    /** Navigation sur 2 niveaux : author -> books -> categories -> name */
    List<Author> findDistinctByBooks_Categories_Name(String categoryName);

    /**
     * Agregation : un query method ne sait pas faire GROUP BY / HAVING,
     * il faut donc passer par @Query + une projection.
     */
    @Query("""
            select a.lastName as lastName,
                   count(b)   as bookCount,
                   avg(b.price) as avgPrice
            from Author a left join a.books b
            group by a.id, a.lastName
            having count(b) >= :minBooks
            order by count(b) desc, a.lastName asc
            """)
    List<AuthorStats> statsForAuthorsWithAtLeast(@Param("minBooks") long minBooks);
}

package com.example.springdata;

import com.example.springdata.entity.Book;
import com.example.springdata.repository.AuthorRepository;
import com.example.springdata.repository.AuthorStats;
import com.example.springdata.repository.BookRepository;
import com.example.springdata.repository.CategoryRepository;
import com.example.springdata.service.QueryDemoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import(QueryDemoService.class)
class BookRepositoryTest {

    @Autowired BookRepository books;
    @Autowired AuthorRepository authors;
    @Autowired CategoryRepository categories;
    @Autowired QueryDemoService demo;

    @BeforeEach
    void setUp() {
        demo.seed();
    }

    @Test
    void titleContainingIgnoreCase() {
        assertThat(books.findByTitleContainingIgnoreCase("HARRY")).hasSize(3);
    }

    @Test
    void top3LongestBritishBooks() {
        List<Book> result = books.findTop3ByAuthor_CountryIgnoreCaseOrderByPagesDesc("uk");
        assertThat(result).extracting(Book::getTitle)
                .containsExactly("1984", "Harry Potter and the Prisoner of Azkaban", "Harry Potter and the Chamber of Secrets");
    }

    @Test
    void complexMethod() {
        List<Book> result = books
                .findDistinctByAvailableTrueAndPagesGreaterThanEqualAndPriceLessThanAndCategories_NameInAndAuthor_CountryIgnoreCaseOrderByPublishedDateDescTitleAsc(
                        200, new BigDecimal("16"), List.of("Roman", "Fantasy"), "france");

        // Francais + disponibles + >=200 pages + Roman : Les Miserables, Notre-Dame, La Peste
        assertThat(result).extracting(Book::getTitle)
                .containsExactly("La Peste", "Les Miserables", "Notre-Dame de Paris");
    }

    @Test
    void multiLevelJoin() {
        assertThat(authors.findDistinctByBooks_Categories_Name("Politique"))
                .extracting("lastName").containsExactlyInAnyOrder("Orwell");
    }

    @Test
    void aggregation() {
        List<AuthorStats> stats = authors.statsForAuthorsWithAtLeast(3);
        assertThat(stats).hasSize(1);
        assertThat(stats.get(0).getLastName()).isEqualTo("Rowling");
        assertThat(stats.get(0).getBookCount()).isEqualTo(3L);
    }

    @Test
    void derivedDelete() {
        long deleted = books.deleteByAvailableFalseAndPublishedDateBefore(LocalDate.of(1950, 1, 1));
        assertThat(deleted).isEqualTo(1); // Animal Farm
    }
}

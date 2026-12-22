package com.example.springdata.service;

import com.example.springdata.entity.Author;
import com.example.springdata.entity.Book;
import com.example.springdata.entity.Category;
import com.example.springdata.repository.AuthorRepository;
import com.example.springdata.repository.BookRepository;
import com.example.springdata.repository.BookSummary;
import com.example.springdata.repository.CategoryRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/**
 * Insere des donnees puis execute chaque query method en affichant le resultat.
 * @Transactional : necessaire ici car Book.author est LAZY (charge a la demande)
 * et car on utilise des requetes de modification.
 */
@Service
public class QueryDemoService {

    private final BookRepository books;
    private final AuthorRepository authors;
    private final CategoryRepository categories;

    public QueryDemoService(BookRepository books, AuthorRepository authors, CategoryRepository categories) {
        this.books = books;
        this.authors = authors;
        this.categories = categories;
    }

    /** Jeu de donnees reutilisable (aussi utilise par les tests). */
    @Transactional
    public void seed() {
        Author hugo = authors.save(new Author("Victor", "Hugo", "France"));
        Author camus = authors.save(new Author("Albert", "Camus", "France"));
        Author orwell = authors.save(new Author("George", "Orwell", "UK"));
        Author rowling = authors.save(new Author("J.K.", "Rowling", "UK"));

        Category roman = categories.save(new Category("Roman"));
        Category classique = categories.save(new Category("Classique"));
        Category sf = categories.save(new Category("Science-fiction"));
        Category fantasy = categories.save(new Category("Fantasy"));
        Category politique = categories.save(new Category("Politique"));

        books.saveAll(List.of(
                new Book("Les Miserables", "ISBN-001", bd("15.90"), 1500, LocalDate.of(1862, 1, 1), true, "fr", hugo, Set.of(roman, classique)),
                new Book("Notre-Dame de Paris", "ISBN-002", bd("12.50"), 940, LocalDate.of(1831, 1, 1), true, "fr", hugo, Set.of(roman, classique)),
                new Book("L'Etranger", "ISBN-003", bd("8.90"), 186, LocalDate.of(1942, 5, 1), true, "fr", camus, Set.of(roman, classique)),
                new Book("La Peste", "ISBN-004", bd("9.50"), 320, LocalDate.of(1947, 6, 10), true, "fr", camus, Set.of(roman)),
                new Book("1984", "ISBN-005", bd("10.00"), 328, LocalDate.of(1949, 6, 8), true, "en", orwell, Set.of(sf, politique)),
                new Book("Animal Farm", "ISBN-006", bd("7.50"), 112, LocalDate.of(1945, 8, 17), false, "en", orwell, Set.of(politique, classique)),
                new Book("Harry Potter and the Philosopher's Stone", "ISBN-007", bd("14.00"), 223, LocalDate.of(1997, 6, 26), true, "en", rowling, Set.of(fantasy)),
                new Book("Harry Potter and the Chamber of Secrets", "ISBN-008", bd("14.50"), 251, LocalDate.of(1998, 7, 2), true, "en", rowling, Set.of(fantasy)),
                new Book("Harry Potter and the Prisoner of Azkaban", "ISBN-009", bd("15.00"), 317, LocalDate.of(1999, 7, 8), false, "en", rowling, Set.of(fantasy))
        ));
    }

    @Transactional
    public void runAll() {
        seed();

        title("1. Recherche par titre (Containing + IgnoreCase)");
        print(books.findByTitleContainingIgnoreCase("harry"));

        title("2. Prix entre 9 et 15, disponibles, tries par prix");
        print(books.findByPriceBetweenAndAvailableTrueOrderByPriceAsc(bd("9"), bd("15")));

        title("3. Livres de Hugo publies apres 1800 (traversee de relation)");
        print(books.findByAuthor_LastNameIgnoreCaseAndPublishedDateAfter("hugo", LocalDate.of(1800, 1, 1)));

        title("4. Livres dans les categories Fantasy OU Science-fiction (N-N + Distinct)");
        print(books.findDistinctByCategories_NameIn(List.of("Fantasy", "Science-fiction")));

        title("5. Top 3 des livres les plus longs d'auteurs britanniques");
        print(books.findTop3ByAuthor_CountryIgnoreCaseOrderByPagesDesc("uk"));

        title("6. Dernier livre de Camus");
        books.findFirstByAuthor_LastNameIgnoreCaseOrderByPublishedDateDesc("camus")
                .ifPresentOrElse(b -> System.out.println("   " + b), () -> System.out.println("   aucun"));

        title("7. count / exists");
        Long hugoId = authors.findByLastNameStartingWithIgnoreCase("hu").get(0).getId();
        System.out.println("   Nombre de livres de Hugo : " + books.countByAuthorId(hugoId));
        System.out.println("   ISBN-001 existe ? " + books.existsByIsbn("ISBN-001"));

        title("8. Pagination : page 0, taille 3, tri par prix desc");
        Page<Book> page = books.findByAvailableTrue(PageRequest.of(0, 3, Sort.by("price").descending()));
        System.out.println("   Total elements=" + page.getTotalElements() + ", pages=" + page.getTotalPages());
        print(page.getContent());

        title("9. METHODE COMPLEXE : dispo + >=200 pages + <16 EUR + (Roman|Fantasy) + auteur francais");
        print(books.findDistinctByAvailableTrueAndPagesGreaterThanEqualAndPriceLessThanAndCategories_NameInAndAuthor_CountryIgnoreCaseOrderByPublishedDateDescTitleAsc(
                200, bd("16"), List.of("Roman", "Fantasy"), "france"));

        title("10. OR : langue = fr OU titre commence par 'harry'");
        print(books.findByLanguageOrTitleStartingWithIgnoreCase("fr", "harry"));

        title("11. Projection interface (title, price, author.lastName)");
        for (BookSummary s : books.findByLanguageOrderByPriceDesc("en")) {
            System.out.println("   " + s.getTitle() + " - " + s.getPrice() + " EUR - " + s.getAuthor().getLastName());
        }

        title("12. JPQL avec JOIN FETCH (prix > 12)");
        print(books.findExpensiveWithAuthor(bd("12")));

        title("13. Recherche multi-criteres facultatifs (categorie=Classique, sans prix max, dispo)");
        print(books.search("Classique", null, true));

        title("14. SQL natif : livres publies en 1949");
        print(books.findPublishedInYear(1949));

        title("15. Auteurs : agregation GROUP BY / HAVING (>= 2 livres)");
        authors.statsForAuthorsWithAtLeast(2).forEach(s ->
                System.out.printf("   %s : %d livres, prix moyen %.2f%n", s.getLastName(), s.getBookCount(), s.getAvgPrice()));

        title("16. Auteurs ayant ecrit un livre de la categorie Politique (2 niveaux de jointure)");
        authors.findDistinctByBooks_Categories_Name("Politique").forEach(a -> System.out.println("   " + a));

        title("17. UPDATE en masse : -10% sur les livres dispos de plus de 300 pages");
        int updated = books.applyDiscount(new BigDecimal("0.10"), 300);
        System.out.println("   " + updated + " livre(s) modifie(s)");
        print(books.findByTitleContainingIgnoreCase("Miserables"));

        title("18. DELETE derive : livres indisponibles publies avant 1950");
        System.out.println("   " + books.deleteByAvailableFalseAndPublishedDateBefore(LocalDate.of(1950, 1, 1)) + " livre(s) supprime(s)");
        System.out.println("   Reste : " + books.count() + " livres");
    }

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }

    private static void title(String text) {
        System.out.println();
        System.out.println("=== " + text);
    }

    private static void print(List<Book> list) {
        if (list.isEmpty()) {
            System.out.println("   (aucun resultat)");
        }
        list.forEach(b -> System.out.println("   " + b.getTitle() + " | " + b.getAuthor().getLastName()
                + " | " + b.getPrice() + " EUR | " + b.getPages() + "p | " + b.getPublishedDate()));
    }
}

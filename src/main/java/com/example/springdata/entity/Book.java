package com.example.springdata.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "books")
public class Book {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;

    @Column(unique = true)
    private String isbn;

    private BigDecimal price;
    private int pages;
    private LocalDate publishedDate;
    private boolean available;
    private String language;

    // Relation N-1 : plusieurs livres pour un auteur
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "author_id")
    private Author author;

    // Relation N-N : table de jointure books_categories
    @ManyToMany
    @JoinTable(
            name = "books_categories",
            joinColumns = @JoinColumn(name = "book_id"),
            inverseJoinColumns = @JoinColumn(name = "category_id"))
    private Set<Category> categories = new HashSet<>();

    protected Book() {
    }

    public Book(String title, String isbn, BigDecimal price, int pages,
                LocalDate publishedDate, boolean available, String language,
                Author author, Set<Category> categories) {
        this.title = title;
        this.isbn = isbn;
        this.price = price;
        this.pages = pages;
        this.publishedDate = publishedDate;
        this.available = available;
        this.language = language;
        this.author = author;
        this.categories = new HashSet<>(categories);
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getIsbn() { return isbn; }
    public BigDecimal getPrice() { return price; }
    public int getPages() { return pages; }
    public LocalDate getPublishedDate() { return publishedDate; }
    public boolean isAvailable() { return available; }
    public String getLanguage() { return language; }
    public Author getAuthor() { return author; }
    public Set<Category> getCategories() { return categories; }

    @Override
    public String toString() {
        return "Book{" + title + ", " + price + " EUR, " + pages + "p, " + publishedDate
                + ", available=" + available + "}";
    }
}

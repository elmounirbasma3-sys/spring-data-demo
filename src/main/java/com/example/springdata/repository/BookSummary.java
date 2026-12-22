package com.example.springdata.repository;

import java.math.BigDecimal;

/**
 * PROJECTION INTERFACE (fermee) : Spring Data ne selectionne que
 * les colonnes necessaires (title, price, author.lastName) au lieu de l'entite complete.
 */
public interface BookSummary {

    String getTitle();

    BigDecimal getPrice();

    // Projection imbriquee
    AuthorInfo getAuthor();

    interface AuthorInfo {
        String getLastName();
    }
}

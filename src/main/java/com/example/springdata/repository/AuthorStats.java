package com.example.springdata.repository;

/**
 * Projection pour une requete d'agregation (GROUP BY).
 * Les noms des getters doivent correspondre aux alias du @Query (as lastName, as bookCount...).
 */
public interface AuthorStats {

    String getLastName();

    Long getBookCount();

    Double getAvgPrice();
}

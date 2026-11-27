package it.gymac.repository;

import it.gymac.domain.FoodCategory;
import it.gymac.domain.FoodItem;

import java.util.List;
import java.util.Optional;

/**
 * Contratto repository per l'accesso e la gestione del database degli alimenti.
 */
public interface FoodRepository {

    List<FoodItem> findAll();

    Optional<FoodItem> findById(String id);

    List<FoodItem> search(String query, FoodCategory category);

    void save(FoodItem foodItem);

    boolean delete(String id);

    int count();
}

package it.gymac.domain;

import java.util.*;

/**
 * Snapshot immutabile dello stato applicativo multi-utente persistito in {@code user_data.json}.
 * Mantiene l'elenco degli utenti di riferimento salvati e l'ID dell'utente correntemente selezionato.
 */
public record UserDataState(
        String activeUserId,
        List<UserAccount> users
) {

    public UserDataState {
        if (users == null || users.isEmpty()) {
            users = List.of();
            activeUserId = null;
        } else {
            // Deduplica preservando l'ordine
            Map<String, UserAccount> ordered = new LinkedHashMap<>();
            for (UserAccount account : users) {
                if (account != null) {
                    ordered.put(account.id(), account);
                }
            }
            users = List.copyOf(ordered.values());
            if (activeUserId == null || !ordered.containsKey(activeUserId)) {
                activeUserId = users.isEmpty() ? null : users.get(0).id();
            }
        }
    }

    /**
     * Restituisce l'account dell'utente di riferimento attivo, oppure {@code null} se assente.
     */
    public UserAccount activeUser() {
        if (users.isEmpty()) {
            return null;
        }
        for (UserAccount u : users) {
            if (u.id().equals(activeUserId)) {
                return u;
            }
        }
        return users.get(0);
    }

    /**
     * Stato iniziale vuoto usato quando il file locale non esiste ancora.
     */
    public static UserDataState empty() {
        return new UserDataState(null, List.of());
    }
}

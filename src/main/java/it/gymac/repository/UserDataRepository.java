package it.gymac.repository;

import it.gymac.domain.UserDataState;

/**
 * Contratto repository per la persistenza locale dello stato utente
 * (profili biometrici, TDEE/piano calcolato e diario alimentare).
 */
public interface UserDataRepository {

    /**
     * Carica lo stato utente persistito su disco; restituisce {@link UserDataState#empty()} se assente.
     */
    UserDataState loadUserData();

    /**
     * Salva in modo atomico e immediato lo stato utente su file locale JSON.
     */
    void saveUserData(UserDataState state);
}

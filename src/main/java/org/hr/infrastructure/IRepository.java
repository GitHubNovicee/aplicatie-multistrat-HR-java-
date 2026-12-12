package org.hr.infrastructure;

import java.util.List;
import java.util.Optional;

/**
 * (Bonus Sprint 3) Contractul CRUD independent de Spring Data: repository JPA "complet", implementat manual
 * peste {@code EntityManager} (vezi {@link EntityRepositoryJPA}).
 */
public interface IRepository<T, ID> {
    /** INSERT: persista o entitate noua si returneaza-o cu id-ul atribuit. */
    T create(T entity);

    Optional<T> read(ID id);

    List<T> readAll();

    /** UPDATE: sincronizeaza starea unei entitati existente; versiune invechita => ConcurrentUpdateException. */
    T update(T entity);

    /** DELETE: @return true daca entitatea a existat si a fost stearsa. */
    boolean delete(ID id);

    long count();
}

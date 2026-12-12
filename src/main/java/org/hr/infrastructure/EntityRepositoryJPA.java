package org.hr.infrastructure;

import jakarta.persistence.EntityManager;
import jakarta.persistence.OptimisticLockException;
import org.hr.domain.common.BaseEntity;
import org.hibernate.StaleStateException;
import org.hr.domain.common.ConcurrentUpdateException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * (Bonus Sprint 3) Implementare JPA completa a {@link IRepository}: {@link EntityManager} injectat cu @Autowired,
 * operatiile CRUD scrise explicit (persist / find / merge / remove). Clasele concrete adauga doar interogarile
 * specifice agregatului lor.
 */
@Transactional
public abstract class EntityRepositoryJPA<T extends BaseEntity> implements IRepository<T, Long> {
    @Autowired
    protected EntityManager entityManager;

    private final Class<T> entityClass;

    protected EntityRepositoryJPA(Class<T> entityClass) {
        this.entityClass = entityClass;
    }

    @Override
    public T create(T entity) {
        if (entity.getId() != null)
            throw new IllegalArgumentException(entityClass.getSimpleName() + " is already persisted; use update()!");
        entityManager.persist(entity);
        entityManager.flush();
        return entity;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<T> read(Long id) {
        return Optional.ofNullable(entityManager.find(entityClass, id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<T> readAll() {
        return entityManager.createQuery("select e from " + entityClass.getSimpleName() + " e order by e.id", entityClass)
                .getResultList();
    }

    @Override
    public T update(T entity) {
        try {
            T merged = entityManager.merge(entity);
            entityManager.flush();
            return merged;
        } catch (OptimisticLockException | ObjectOptimisticLockingFailureException | StaleStateException e) {
            throw new ConcurrentUpdateException(entityClass.getSimpleName(), entity.getId(), entity.getVersion());
        }
    }

    @Override
    public boolean delete(Long id) {
        T entity = entityManager.find(entityClass, id);
        if (entity == null)
            return false;
        entityManager.remove(entity);
        entityManager.flush();
        return true;
    }

    @Override
    @Transactional(readOnly = true)
    public long count() {
        return entityManager.createQuery("select count(e) from " + entityClass.getSimpleName() + " e", Long.class)
                .getSingleResult();
    }
}

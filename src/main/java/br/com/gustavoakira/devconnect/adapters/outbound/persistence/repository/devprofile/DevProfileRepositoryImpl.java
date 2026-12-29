package br.com.gustavoakira.devconnect.adapters.outbound.persistence.repository.devprofile;

import br.com.gustavoakira.devconnect.adapters.outbound.exceptions.EntityNotFoundException;
import br.com.gustavoakira.devconnect.adapters.outbound.persistence.entity.DevProfileEntity;
import br.com.gustavoakira.devconnect.adapters.outbound.persistence.entity.UserEntity;
import br.com.gustavoakira.devconnect.adapters.outbound.persistence.mappers.DevProfileMapper;
import br.com.gustavoakira.devconnect.application.domain.DevProfile;
import br.com.gustavoakira.devconnect.application.domain.exceptions.BusinessException;
import br.com.gustavoakira.devconnect.application.domain.exceptions.ForbiddenException;
import br.com.gustavoakira.devconnect.application.repository.IDevProfileRepository;
import br.com.gustavoakira.devconnect.application.shared.PaginatedResult;
import br.com.gustavoakira.devconnect.application.usecases.devprofile.filters.DevProfileFilter;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Repository
public class DevProfileRepositoryImpl implements IDevProfileRepository {

    private final DevProfileMapper mapper;

    private final SpringDataPostgresDevProfileRepository springDataPostgresDevProfileRepository;

    private final EntityManager manager;

    public DevProfileRepositoryImpl(SpringDataPostgresDevProfileRepository springDataPostgresDevProfileRepository, DevProfileMapper mapper, EntityManager manager) {
        this.springDataPostgresDevProfileRepository = springDataPostgresDevProfileRepository;
        this.mapper = mapper;
        this.manager = manager;
    }


    @Override
    public DevProfile findById(Long id) throws EntityNotFoundException, BusinessException {
        return mapper.toDomain(springDataPostgresDevProfileRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("DevProfile not found with id: " + id)));
    }

    @Override
    @Transactional(readOnly = true)
    public DevProfile findByUserId(Long userId) throws EntityNotFoundException, BusinessException {
        final List<DevProfileEntity> matches = springDataPostgresDevProfileRepository.findTop2ByUserId(userId);
        if (matches.isEmpty()) {
            throw new EntityNotFoundException("DevProfile not found for current user");
        }
        if (matches.size() != 1) {
            throw new ForbiddenException("DevProfile cannot be resolved uniquely");
        }
        final DevProfile profile = mapper.toDomain(matches.getFirst());
        profile.updateStack(new ArrayList<>(profile.getStack()));
        return profile;
    }

    @Override
    public DevProfile save(DevProfile profile) throws BusinessException {
        final DevProfileEntity entity = mapper.toEntity(profile);
        return mapper.toDomain(springDataPostgresDevProfileRepository.save(entity));
    }



    @Override
    public DevProfile update(DevProfile profile) throws BusinessException {
        final DevProfileEntity entity = mapper.toEntity(profile);
        return mapper.toDomain(springDataPostgresDevProfileRepository.save(entity));
    }


    @Override
    public PaginatedResult<DevProfile> findAll(int page, int size) throws BusinessException {
        final Page<DevProfileEntity> devProfileEntities = springDataPostgresDevProfileRepository.findAll(Pageable.ofSize(size).withPage(page));
        final List<DevProfile> content = new ArrayList<>();
        for (DevProfileEntity entity : devProfileEntities.getContent()) {
            content.add(mapper.toDomain(entity));
        }
        return new PaginatedResult<>(
                content,
                page,
                size,
                devProfileEntities.getTotalElements()
        );
    }

    @Override
    public PaginatedResult<DevProfile> findAllWithFilter(DevProfileFilter filter, int page, int size) throws BusinessException {
        return findMatchingProfiles(filter, page, size, false);
    }

    @Override
    @Transactional(readOnly = true)
    public PaginatedResult<DevProfile> findActiveForDiscovery(DevProfileFilter filter, int page, int size) throws BusinessException {
        return findMatchingProfiles(filter, page, size, true);
    }

    private PaginatedResult<DevProfile> findMatchingProfiles(DevProfileFilter filter, int page, int size, boolean discovery) throws BusinessException {
        final CriteriaBuilder cb = manager.getCriteriaBuilder();
        final CriteriaQuery<DevProfileEntity> query = cb.createQuery(DevProfileEntity.class);
        final Root<DevProfileEntity> root = query.from(DevProfileEntity.class);

        final List<Predicate> predicates = buildPredicates(filter, cb, root);
        if (discovery) {
            predicates.add(activeUser(cb, query, root));
            // Multiple matching technologies must not consume multiple page slots.
            query.distinct(true).orderBy(cb.asc(root.get("id")));
        }
        query.where(cb.and(predicates.toArray(new Predicate[0])));

        final var typedQuery = manager.createQuery(query)
                .setFirstResult(page * size)
                .setMaxResults(size);

        final List<DevProfileEntity> results = typedQuery.getResultList();
        final CriteriaQuery<Long> countQuery = cb.createQuery(Long.class);
        final Root<DevProfileEntity> countRoot = countQuery.from(DevProfileEntity.class);
        final List<Predicate> countPredicates = buildPredicates(filter, cb, countRoot);
        if (discovery) {
            countPredicates.add(activeUser(cb, countQuery, countRoot));
        }
        countQuery.select(discovery ? cb.countDistinct(countRoot) : cb.count(countRoot))
                .where(cb.and(countPredicates.toArray(new Predicate[0])));
        final long totalElements = manager.createQuery(countQuery).getSingleResult();
        final List<DevProfile> content = new ArrayList<>();
        for (DevProfileEntity entity : results) {
            final DevProfile profile = mapper.toDomain(entity);
            if (discovery) {
                // Materialize the lazy collection before the read transaction ends.
                profile.updateStack(new ArrayList<>(profile.getStack()));
            }
            content.add(profile);
        }
        return new PaginatedResult<>(content, page, size, totalElements);
    }

    private Predicate activeUser(CriteriaBuilder cb, CriteriaQuery<?> query, Root<DevProfileEntity> profile) {
        final Subquery<Long> active = query.subquery(Long.class);
        final Root<UserEntity> user = active.from(UserEntity.class);
        active.select(user.get("id")).where(
                cb.equal(user.get("id"), profile.get("userId")),
                cb.isTrue(user.get("isActive")));
        return cb.exists(active);
    }

    private List<Predicate> buildPredicates(DevProfileFilter filter, CriteriaBuilder cb, Root<DevProfileEntity> root) {
        final List<Predicate> predicates = new ArrayList<>();

        if (filter.name() != null && !filter.name().isBlank()) {
            predicates.add(cb.like(cb.lower(root.get("name")), "%" + filter.name().toLowerCase() + "%"));
        }

        if (filter.city() != null && !filter.city().isBlank()) {
            predicates.add(cb.equal(cb.lower(root.get("address").get("city")), filter.city().toLowerCase()));
        }

        if (filter.stack() != null && !filter.stack().isEmpty()) {
            final Join<DevProfileEntity, String> techJoin = root.join("techStack");
            predicates.add(techJoin.in(filter.stack()));
        }

        return predicates;
    }
}

package com.frivlegion.platform.repository;

import com.frivlegion.platform.domain.PlayerGameStats;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;
import org.springframework.data.rest.core.annotation.RestResource;

import java.util.List;
import java.util.Optional;

@RepositoryRestResource(collectionResourceRel = "playerGameStats", path = "playerGameStats")
public interface PlayerGameStatsRepository extends CrudRepository<PlayerGameStats, Long>,
    PagingAndSortingRepository<PlayerGameStats, Long> {

    List<PlayerGameStats> findByPlayerId(Long playerId);

    List<PlayerGameStats> findByGameIdOrderByBestScoreDesc(String gameId);

    @RestResource(exported = false)
    Optional<PlayerGameStats> findByPlayerIdAndGameId(Long playerId, String gameId);

    @Override
    @RestResource(exported = false)
    <S extends PlayerGameStats> S save(S entity);

    @Override
    @RestResource(exported = false)
    <S extends PlayerGameStats> Iterable<S> saveAll(Iterable<S> entities);

    @Override
    @RestResource(exported = false)
    void deleteById(Long id);

    @Override
    @RestResource(exported = false)
    void delete(PlayerGameStats entity);

    @Override
    @RestResource(exported = false)
    void deleteAll();

    @Override
    @RestResource(exported = false)
    void deleteAll(Iterable<? extends PlayerGameStats> entities);

    @Override
    @RestResource(exported = false)
    void deleteAllById(Iterable<? extends Long> ids);
}

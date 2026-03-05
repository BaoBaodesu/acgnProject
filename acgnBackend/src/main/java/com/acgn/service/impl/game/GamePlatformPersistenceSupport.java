package com.acgn.service.impl.game;

import com.acgn.entity.Game;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import javax.sql.DataSource;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

@Component
@RequiredArgsConstructor
public class GamePlatformPersistenceSupport {

    private static final String TABLE_NAME = "game";
    private static final String COLUMN_NAME = "platform_codes";

    private final JdbcTemplate jdbcTemplate;
    private final DataSource dataSource;
    private final AtomicReference<Boolean> platformColumnAvailable = new AtomicReference<>();

    public Game populatePlatformCodes(Game game) {
        if (game == null) {
            return null;
        }
        populatePlatformCodes(Collections.singletonList(game));
        return game;
    }

    public List<Game> populatePlatformCodes(List<Game> games) {
        if (CollectionUtils.isEmpty(games) || !isPlatformColumnAvailable()) {
            return games;
        }
        List<Long> ids = games.stream()
                .map(Game::getId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (ids.isEmpty()) {
            return games;
        }
        String placeholders = ids.stream().map(id -> "?").collect(Collectors.joining(","));
        String sql = "SELECT id, platform_codes FROM game WHERE id IN (" + placeholders + ")";
        Map<Long, String> platformMap = jdbcTemplate.query(sql, ids.toArray(), rs -> {
            Map<Long, String> result = new HashMap<>();
            while (rs.next()) {
                result.put(rs.getLong("id"), rs.getString("platform_codes"));
            }
            return result;
        });
        for (Game game : games) {
            if (game == null || game.getId() == null) {
                continue;
            }
            game.setPlatformCodes(platformMap.get(game.getId()));
        }
        return games;
    }

    public void savePlatformCodes(Long gameId, Collection<String> platformCodes) {
        if (gameId == null || !isPlatformColumnAvailable()) {
            return;
        }
        jdbcTemplate.update(
                "UPDATE game SET platform_codes = ? WHERE id = ?",
                GamePlatformCatalog.joinCodes(platformCodes == null ? Collections.emptyList() : new ArrayList<>(platformCodes)),
                gameId
        );
    }

    public boolean isPlatformColumnAvailable() {
        Boolean cached = platformColumnAvailable.get();
        if (cached != null) {
            return cached;
        }
        boolean available = detectPlatformColumn();
        platformColumnAvailable.compareAndSet(null, available);
        return platformColumnAvailable.get();
    }

    private boolean detectPlatformColumn() {
        try (Connection connection = dataSource.getConnection()) {
            DatabaseMetaData metaData = connection.getMetaData();
            String catalog = connection.getCatalog();
            if (hasColumn(metaData, catalog, TABLE_NAME, COLUMN_NAME)) {
                return true;
            }
            return hasColumn(metaData, null, TABLE_NAME, COLUMN_NAME);
        } catch (Exception ex) {
            return false;
        }
    }

    private boolean hasColumn(DatabaseMetaData metaData, String catalog, String tableName, String columnName) throws Exception {
        try (ResultSet rs = metaData.getColumns(catalog, null, tableName, columnName)) {
            return rs.next();
        }
    }
}

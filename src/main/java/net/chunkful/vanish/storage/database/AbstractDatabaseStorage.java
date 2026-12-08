/*
 * vanish
 * Copyright (C) 2026 MCMDEV
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package net.chunkful.vanish.storage.database;

import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.LoadingCache;
import net.chunkful.vanish.storage.Storage;
import org.jetbrains.annotations.Blocking;

import java.io.Closeable;
import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

abstract class AbstractDatabaseStorage implements Storage, Closeable {

    private final LoadingCache<UUID, VanishRecord> cache;
    private final ExecutorService executorService;

    AbstractDatabaseStorage() {
        this.cache = Caffeine.newBuilder()
                .refreshAfterWrite(30, TimeUnit.MINUTES)
                .build(this::query);
        this.executorService = Executors.newSingleThreadExecutor(
                Thread.ofPlatform().name("vanish-db-", 0).daemon(true).factory()
        );

        this.executorService.submit(this::initialize);
    }

    @Blocking
    @Override
    public final void load(UUID uuid) {
        try {
            executorService.submit(() -> cache.put(uuid, query(uuid))).get();
        } catch (InterruptedException | ExecutionException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public final void unload(UUID uuid) {
        cache.invalidate(uuid);
    }

    @Override
    public final boolean isVanished(UUID uuid) {
        return cache.get(uuid).state();
    }

    @Override
    public final void setVanished(UUID uuid, boolean vanished) {
        cache.put(uuid, cache.get(uuid).withState(vanished));
        executorService.submit(() -> {
            if(!updateState(uuid, vanished)) {
                cache.put(uuid, cache.get(uuid).withState(!vanished));
            }
        });
    }

    @Override
    public final Integer getVanishLevelOverride(UUID uuid) {
        return cache.get(uuid).level();
    }

    @Override
    public final void setVanishLevelOverride(UUID uuid, Integer level) {
        VanishRecord previousVanishRecord = cache.get(uuid);
        cache.put(uuid, previousVanishRecord.withLevel(level));
        executorService.submit(() -> {
            if(!updateLevel(uuid, level)) {
                cache.put(uuid, previousVanishRecord);
            }
        });
    }

    abstract void initialize();

    abstract VanishRecord query(UUID uuid);

    abstract boolean updateState(UUID uuid, boolean vanished);

    abstract boolean updateLevel(UUID uuid, Integer level);

    @Override
    public void close() throws IOException {
        executorService.shutdown();
    }
}

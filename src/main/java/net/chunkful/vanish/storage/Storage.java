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

package net.chunkful.vanish.storage;

import java.util.UUID;

public interface Storage {

    void load(UUID uuid);

    void unload(UUID uuid);

    boolean isVanished(UUID uuid);

    void setVanished(UUID uuid, boolean vanished);

    Integer getVanishLevelOverride(UUID uuid);

    void setVanishLevelOverride(UUID uuid, Integer level);

    boolean supportsOfflinePlayers();

}

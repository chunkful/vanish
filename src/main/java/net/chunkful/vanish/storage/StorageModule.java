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

import jakarta.inject.Singleton;
import net.chunkful.vanish.VanishPlugin;
import net.chunkful.vanish.config.Config;
import net.chunkful.vanish.storage.database.SQLStorage;

public final class StorageModule {

    @Singleton
    public Storage storage(Config config, VanishPlugin vanishPlugin) {
        return switch (config.storageType()) {
            case PERSISTENT_DATA_CONTAINER -> new PersistentDataContainerStorage();
            case SQL -> new SQLStorage(config, vanishPlugin.getDataPath());
        };
    }

}

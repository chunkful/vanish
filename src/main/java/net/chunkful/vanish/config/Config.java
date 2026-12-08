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

package net.chunkful.vanish.config;

import java.net.URL;
import java.util.List;
import java.util.Map;
import java.util.Set;

import space.arim.dazzleconf.engine.Comments;
import space.arim.dazzleconf.engine.liaison.SubSection;

@Comments("Configuration file for mcmdev's vanish plugin")
public interface Config {

    default StorageType storageType() {
        return StorageType.PERSISTENT_DATA_CONTAINER;
    }

    default int maximumHidingLevel() {
        return 100;
    }

    default boolean vanishOnJoin() {
        return false;
    }

    default CommandHook vanishHooks() {
        return CommandHook.empty();
    }

    default CommandHook unvanishHooks() {
        return CommandHook.empty();
    }

    default CommandHook playerClickHook() {
        return CommandHook.of("inv %player_name%");
    }

    @Comments("Extra names for the /vanish command. Requires a restart.")
    default List<String> commandAliases() {
        return List.of("v");
    }

    default String vanishHostRegex() {
        return "vanish\\.localhost";
    }

    @SubSection
    default Messages messages() {
        return new Messages() {
        };
    }

    @SubSection
    default Storage storage() {
        return new Storage() {
        };
    }

    enum StorageType {
        PERSISTENT_DATA_CONTAINER,
        SQL;
    }

    interface Messages {

        default Message actionbar() {
            return Message.of("<aqua>You are invisible.");
        }

        default Message toggleOn() {
            return Message.of("<aqua>You are now invisible.");
        }

        default Message toggleOff() {
            return Message.of("<aqua>You are no longer invisible.");
        }

        default Message levelOverrideSet() {
            return Message.of("<aqua>Your level override has been set to <yellow><level></yellow>.");
        }

        default Message levelOverrideSetOthers() {
            return Message.of("<aqua>%player_name%'s level override has been set to <yellow><level></yellow>.");
        }

        default Message levelOverrideCleared() {
            return Message.of("<aqua>Your level override has been cleared.");
        }

        default Message levelOverrideClearedOthers() {
            return Message.of("<aqua>%player_name%'s level override has been cleared.");
        }

        default Message levelOverrideNotSet() {
            return Message.of("<red>You currently have no level override set.");
        }

        default Message levelOverrideNotSetOthers() {
            return Message.of("<red>%player_name% currently has no level override set.");
        }

        default Message fakeJoin() {
            return Message.of("<yellow>%player_name% joined the game</yellow>");
        }

        default Message fakeQuit() {
            return Message.of("<yellow>%player_name% left the game</yellow>");
        }

        default Message notifyJoin() {
            return Message.of("<aqua>%player_name% joined the game while invisible.</aqua>");
        }

        default Message notifyQuit() {
            return Message.of("<aqua>%player_name% left the game while invisible.</aqua>");
        }

        default Message notifyEnter() {
            return Message.of("<aqua>%player_name% is now invisible.</aqua>");
        }

        default Message notifyExit() {
            return Message.of("<aqua>%player_name% is no longer invisible.</aqua>");
        }

    }

    interface Storage {

        default String connectionString() {
            return "jdbc:mariadb://localhost:3306/vanish";
        }

        default String username() {
            return "vanish";
        }

        default String password() {
            return "vanish";
        }

        @Comments("Put additional Hikari properties here")
        default Map<String, String> properties() {
            return Map.of();
        }

    }

}

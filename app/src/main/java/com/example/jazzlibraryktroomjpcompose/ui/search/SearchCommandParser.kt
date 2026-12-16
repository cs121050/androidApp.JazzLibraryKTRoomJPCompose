package com.example.jazzlibraryktroomjpcompose.ui.search

import com.example.jazzlibraryktroomjpcompose.domain.models.PlaylistSpec
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.example.jazzlibraryktroomjpcompose.domain.repository.PlaylistRepository

sealed class SearchCommand {
    data class CreatePlaylists(val specs: List<PlaylistSpec>) : SearchCommand()
}

sealed class ParseResult {
    data class Success(val command: SearchCommand) : ParseResult()
    data class Failure(val error: String) : ParseResult()
    object NotACommand : ParseResult()
}

object SearchCommandParser {

    private const val MAX_PLAYLISTS_PER_BATCH = 100
    private const val MAX_VIDEOS_PER_PLAYLIST = 5000

    fun parse(raw: String): ParseResult {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("{")) return ParseResult.NotACommand

        val root: JsonObject = try {
            JsonParser.parseString(trimmed).asJsonObject
        } catch (e: Exception) {
            // Heuristic: more `{` than `}` means the JSON was truncated mid-command
            // (user pressed Enter too early). Genuinely corrupt JSON has balanced braces.
            val opens = trimmed.count { it == '{' }
            val closes = trimmed.count { it == '}' }
            return if (opens > closes) {
                ParseResult.Failure("This command is incomplete")
            } else {
                ParseResult.Failure("Invalid command: malformed JSON")
            }
        }

        val commandName = runCatching { root.get("command")?.asString }.getOrNull()
        if (commandName.isNullOrBlank()) {
            return ParseResult.Failure("Invalid command: missing 'command' field")
        }

        return when (commandName) {
            "createPlaylists" -> parseCreatePlaylists(root)
            else -> ParseResult.Failure("Unknown command: $commandName")
        }
    }

    private fun parseCreatePlaylists(root: JsonObject): ParseResult {
        val args = root.get("args")?.takeIf { it.isJsonObject }?.asJsonObject
            ?: return ParseResult.Failure("createPlaylists: missing 'args' object")

        val playlistsElement = args.get("playlists")
            ?: return ParseResult.Failure("createPlaylists: missing 'playlists' array")
        if (!playlistsElement.isJsonArray) {
            return ParseResult.Failure("createPlaylists: 'playlists' must be an array")
        }
        val arr = playlistsElement.asJsonArray
        if (arr.isEmpty()) {
            return ParseResult.Failure("createPlaylists: 'playlists' must not be empty")
        }
        if (arr.size() > MAX_PLAYLISTS_PER_BATCH) {
            return ParseResult.Failure("createPlaylists: too many playlists (max $MAX_PLAYLISTS_PER_BATCH)")
        }

        val specs = mutableListOf<PlaylistSpec>()
        for ((i, el) in arr.withIndex()) {
            if (!el.isJsonObject) {
                return ParseResult.Failure("createPlaylists: playlists[$i] must be an object")
            }
            val obj = el.asJsonObject

            val nameEl = obj.get("name")
                ?: return ParseResult.Failure("createPlaylists: playlists[$i] missing 'name'")
            if (!nameEl.isJsonPrimitive || !nameEl.asJsonPrimitive.isString) {
                return ParseResult.Failure("createPlaylists: playlists[$i].name must be a string")
            }
            val name = nameEl.asString.trim()
            if (name.isEmpty()) {
                return ParseResult.Failure("createPlaylists: playlists[$i].name must not be empty")
            }
            if (name.length > PlaylistRepository.MAX_NAME_LENGTH) {
                return ParseResult.Failure(
                    "createPlaylists: playlists[$i].name too long (max ${PlaylistRepository.MAX_NAME_LENGTH})"
                )
            }

            val videoIdsEl = obj.get("videoIds")
            val videoIds: List<Int> = if (videoIdsEl == null || videoIdsEl.isJsonNull) {
                emptyList()
            } else {
                if (!videoIdsEl.isJsonArray) {
                    return ParseResult.Failure("createPlaylists: playlists[$i].videoIds must be an array of integers")
                }
                val videoArr = videoIdsEl.asJsonArray
                if (videoArr.size() > MAX_VIDEOS_PER_PLAYLIST) {
                    return ParseResult.Failure("createPlaylists: playlists[$i].videoIds exceeds max ($MAX_VIDEOS_PER_PLAYLIST)")
                }
                val ids = mutableListOf<Int>()
                for (v in videoArr) {
                    if (!v.isJsonPrimitive || !v.asJsonPrimitive.isNumber) {
                        return ParseResult.Failure("createPlaylists: playlists[$i].videoIds must contain only integers")
                    }
                    val num = v.asJsonPrimitive.asNumber
                    val intVal = try {
                        num.toInt()
                    } catch (_: Exception) {
                        return ParseResult.Failure("createPlaylists: playlists[$i].videoIds contains a non-integer value")
                    }
                    ids.add(intVal)
                }
                ids
            }

            specs += PlaylistSpec(name, videoIds)
        }

        return ParseResult.Success(SearchCommand.CreatePlaylists(specs))
    }
}
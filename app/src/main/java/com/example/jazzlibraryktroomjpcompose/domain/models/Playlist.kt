package com.example.jazzlibraryktroomjpcompose.domain.models

data class PlaylistSummary(
    val id: Long,
    val name: String,
    val position: Int,
    val videoCount: Int
)

enum class PlaylistNameError {
    EMPTY,
    TOO_LONG,
    DUPLICATE
}

sealed interface PlaylistNameResult {
    data class Ok(val id: Long) : PlaylistNameResult
    data class Invalid(val error: PlaylistNameError) : PlaylistNameResult
}
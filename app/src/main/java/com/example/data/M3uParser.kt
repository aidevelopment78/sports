package com.example.data

import com.example.model.TvChannel
import java.security.MessageDigest

object M3uParser {

  private val attrRegex = Regex("""([a-zA-Z0-9_-]+)="([^"]*)"""")

  fun parse(
    content: String,
    sourceName: String,
    favoriteIds: Set<String> = emptySet(),
    isCustom: Boolean = false,
  ): List<TvChannel> {
    val channels = mutableListOf<TvChannel>()
    val lines = content.lineSequence().map { it.trim() }.toList()

    var pendingName: String? = null
    var pendingLogo: String? = null
    var pendingGroup: String? = null
    var pendingTvgId: String? = null

    for (line in lines) {
      if (line.isEmpty() || line == "#EXTM3U") continue

      when {
        line.startsWith("#EXTINF:", ignoreCase = true) -> {
          val commaIndex = line.lastIndexOf(',')
          val headerPart = if (commaIndex >= 0) line.substring(0, commaIndex) else line
          val rawName = if (commaIndex >= 0 && commaIndex + 1 < line.length) {
            line.substring(commaIndex + 1).trim()
          } else {
            ""
          }

          val attrs = mutableMapOf<String, String>()
          attrRegex.findAll(headerPart).forEach { match ->
            attrs[match.groupValues[1].lowercase()] = match.groupValues[2].trim()
          }

          pendingTvgId = attrs["tvg-id"]?.takeIf { it.isNotBlank() }
          pendingLogo = attrs["tvg-logo"]?.takeIf { it.startsWith("http", ignoreCase = true) }
          pendingGroup = attrs["group-title"]?.takeIf { it.isNotBlank() }
          pendingName =
            rawName.ifBlank { attrs["tvg-name"]?.takeIf { it.isNotBlank() } ?: "Live Channel" }
        }

        line.startsWith("#EXTGRP:", ignoreCase = true) -> {
          val grp = line.substringAfter(':').trim()
          if (grp.isNotBlank()) pendingGroup = grp
        }

        line.startsWith("#") -> {
          // Ignore other metadata directives such as #EXTVLCOPT
        }

        line.startsWith("http://", ignoreCase = true) ||
          line.startsWith("https://", ignoreCase = true) -> {
          val name = pendingName ?: extractFallbackName(line)
          val id = buildChannelId(pendingTvgId, name, line)
          val category = normalizeCategory(name, pendingGroup)
          channels.add(
            TvChannel(
              id = id,
              name = name,
              streamUrl = line,
              logoUrl = pendingLogo,
              category = category,
              playlistSource = sourceName,
              isCustom = isCustom,
              isFavorite = favoriteIds.contains(id),
            )
          )
          pendingName = null
          pendingLogo = null
          pendingGroup = null
          pendingTvgId = null
        }
      }
    }

    return channels.distinctBy { it.streamUrl }
  }

  private fun normalizeCategory(name: String, rawGroup: String?): String {
    val combined = "${name.lowercase()} ${rawGroup?.lowercase().orEmpty()}"
    return when {
      combined.contains("cricket") ||
        combined.contains("ipl") ||
        combined.contains("icc") ||
        combined.contains("psl") -> "Cricket"
      combined.contains("football") ||
        combined.contains("soccer") ||
        combined.contains("liga") ||
        combined.contains("uefa") ||
        combined.contains("premier") ||
        combined.contains("fifa") -> "Football"
      combined.contains("news") -> "News"
      combined.contains("sport") || combined.contains("racing") || combined.contains("fight") ->
        "Sports"
      !rawGroup.isNullOrBlank() -> rawGroup.split(';').firstOrNull()?.trim().orEmpty().ifBlank { "Sports" }
      else -> "Sports"
    }
  }

  private fun extractFallbackName(url: String): String {
    val segment = url.substringAfterLast('/').substringBefore('?').substringBefore('.')
    return segment.replace('-', ' ').replace('_', ' ').trim().ifBlank { "Live Stream" }
  }

  fun buildChannelId(tvgId: String?, name: String, url: String): String {
    val key = "${tvgId.orEmpty()}|$name|$url"
    val digest = MessageDigest.getInstance("SHA-256").digest(key.toByteArray())
    return digest.take(10).joinToString("") { "%02x".format(it) }
  }
}

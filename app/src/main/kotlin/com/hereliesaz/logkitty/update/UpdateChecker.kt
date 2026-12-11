package com.hereliesaz.logkitty.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.hereliesaz.aznavrail.updates.AzUpdateChannel
import com.hereliesaz.aznavrail.updates.AzUpdateChecker
import com.hereliesaz.aznavrail.updates.AzUpdateResult
import com.hereliesaz.aznavrail.updates.play.AzPlayUpdates
import com.hereliesaz.logkitty.BuildConfig
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/** Adapts the shared updater to LogKitty's existing update prompt and explicit debug channel. */
object UpdateChecker {
    enum class Source { PLAY, GITHUB }
    sealed interface Result {
        data object UpToDate : Result
        data class Failed(val source: Source) : Result
        /** [version] is null for Play, which only reports a version code. */
        data class Available(val source: Source, val version: String?, val url: String) : Result
    }

    private const val REPO = "HereLiesAz/LogKitty"
    private const val PLAY_PACKAGE = "com.android.vending"

    fun source(context: Context): Source =
        if (AzUpdateChecker.channel(context) == AzUpdateChannel.PLAY) Source.PLAY else Source.GITHUB

    suspend fun check(context: Context): Result = suspendCancellableCoroutine { continuation ->
        AzUpdateChecker.query(
            context, REPO, playSource = AzPlayUpdates,
            allowDebug = BuildConfig.DEBUG, includePrereleases = BuildConfig.DEBUG,
        ) { result -> if (continuation.isActive) continuation.resume(mapResult(result)) }
    }

    internal fun mapResult(result: AzUpdateResult): Result {
        val source = if (result.channel == AzUpdateChannel.PLAY) Source.PLAY else Source.GITHUB
        return when (result) {
            is AzUpdateResult.Available -> Result.Available(source, result.offer.version.takeUnless { source == Source.PLAY }, result.url)
            is AzUpdateResult.UpToDate -> Result.UpToDate
            is AzUpdateResult.Failed, is AzUpdateResult.Skipped -> Result.Failed(source)
        }
    }

    /** Opens the place the update lives: the Play listing or the GitHub release page. */
    fun open(context: Context, update: Result.Available) {
        val intents = when (update.source) {
            Source.PLAY -> listOf(
                Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${context.packageName}")).setPackage(PLAY_PACKAGE),
                Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=${context.packageName}")),
            )
            Source.GITHUB -> listOf(Intent(Intent.ACTION_VIEW, Uri.parse(update.url)))
        }
        for (intent in intents) {
            if (runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess) return
        }
    }

}

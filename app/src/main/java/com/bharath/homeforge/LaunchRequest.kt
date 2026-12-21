package com.bharath.homeforge

import android.content.Context
import android.content.Intent

/** What a notification or the widget asks the app to do when it opens. */
enum class LaunchRequest {
    START_WORKOUT, CHECK_IN;

    companion object {
        private const val EXTRA = "com.bharath.homeforge.REQUEST"

        /** Opens the app, reusing the running screen so a workout in progress isn't interrupted. */
        fun intent(context: Context, request: LaunchRequest?): Intent =
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .apply { if (request != null) putExtra(EXTRA, request.name) }

        fun from(intent: Intent?): LaunchRequest? =
            intent?.getStringExtra(EXTRA)?.let { name -> entries.find { it.name == name } }
    }
}

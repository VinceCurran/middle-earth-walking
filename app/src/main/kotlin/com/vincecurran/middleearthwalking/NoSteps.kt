package com.vincecurran.middleearthwalking

import android.content.Context
import android.os.Build
import android.os.UserManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Whether the app runs in the phone's first user profile, the one GrapheneOS calls Owner. */
internal fun inOwnerProfile(context: Context): Boolean =
    context.getSystemService(UserManager::class.java)?.isSystemUser ?: true

/**
 * What to check when Health Connect has no steps, likeliest first. In any profile but Owner, some phones count
 * steps only if an app in Owner may read them. That was seen on GrapheneOS.
 */
internal fun noStepsAdvice(ownerProfile: Boolean, sdk: Int): List<String> = buildList {
    if (!ownerProfile) {
        add(
            "You are in a second user profile. Some phones, such as those with GrapheneOS, count steps there only if " +
                "an app in the Owner profile may read them too. Switch to Owner, install this app there, open it and " +
                "allow step access. Then come back here, and keep the copy in Owner installed.",
        )
        add("Steps count only for the profile you are using, so stay in this one while you walk.")
    }
    if (sdk >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        add("Your phone counts steps itself once its system is up to date. Check for updates in your phone's settings.")
    } else {
        add("On this version of Android, a fitness app has to do the counting. Install one that writes steps to Health Connect.")
    }
    add("Steps can take a few minutes to arrive. Carry the phone on a short walk, then open this app again.")
}

@Composable
internal fun NoStepsCard(ownerProfile: Boolean, sdk: Int = Build.VERSION.SDK_INT) {
    var open by rememberSaveable { mutableStateOf(false) }
    Card(
        Modifier.fillMaxWidth().padding(bottom = 16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("No steps in the last day", style = MaterialTheme.typography.titleMedium)
            if (open) {
                noStepsAdvice(ownerProfile, sdk).forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
            } else {
                Text("If you have been walking, your phone may not be counting.", style = MaterialTheme.typography.bodyMedium)
            }
            TextButton({ open = !open }) { Text(if (open) "Hide" else "What to check") }
        }
    }
}

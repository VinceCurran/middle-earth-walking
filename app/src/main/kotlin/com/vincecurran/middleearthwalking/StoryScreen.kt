package com.vincecurran.middleearthwalking

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vincecurran.middleearthwalking.journey.Region
import com.vincecurran.middleearthwalking.journey.Story
import com.vincecurran.middleearthwalking.journey.StoryEvent
import com.vincecurran.middleearthwalking.journey.storyDate

/** What is happening in Middle-earth on [day] of the story, what just happened and what comes next. */
@Composable
fun StoryScreen(day: Int, modifier: Modifier = Modifier) {
    val moment = Story.around(day)
    val over = moment.comingUp.isEmpty() && moment.today.isEmpty()
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
        item {
            Text(
                if (over) "The quest is over" else "${storyDate(day)} in the story",
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
        }
        section("Just passed", moment.passed, day)
        if (!over) {
            section("Today", moment.today, day)
            if (moment.today.isEmpty()) {
                item { Heading("Today") }
                item { Text("A quiet day. Nothing is recorded.", Modifier.padding(bottom = 12.dp)) }
            }
        }
        section("Coming up", moment.comingUp, day)
        item { Heading("Latest from each region") }
        items(Region.entries) { region ->
            val event = moment.latest[region]
            Entry(region.title, event?.text ?: "No news yet.", event?.let { whenItHappens(it.day - day) })
        }
    }
}

private fun LazyListScope.section(title: String, events: List<StoryEvent>, day: Int) {
    if (events.isEmpty()) return
    item { Heading(title) }
    items(events) { Entry(it.region.title, it.text, if (it.day == day) null else whenItHappens(it.day - day)) }
}

private fun whenItHappens(days: Int): String = when {
    days == 0 -> "today"
    days == 1 -> "tomorrow"
    days == -1 -> "yesterday"
    days > 0 -> "in $days days"
    else -> "${-days} days ago"
}

@Composable
private fun Heading(title: String) {
    Text(
        title,
        Modifier.padding(top = 16.dp, bottom = 12.dp).semantics { heading() },
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable
private fun Entry(where: String, text: String, time: String?) {
    Column(Modifier.padding(bottom = 16.dp)) {
        Text(
            if (time == null) where else "$where, $time",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}

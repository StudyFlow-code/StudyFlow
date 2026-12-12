package com.studyflow.app.ui.debug.showcase

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import com.studyflow.app.ui.components.ButtonVariant
import com.studyflow.app.ui.components.SectionHeader
import com.studyflow.app.ui.components.StudyFlowButton
import com.studyflow.app.ui.components.StudyFlowCard
import com.studyflow.app.ui.components.StudyFlowHeroCard
import com.studyflow.app.ui.components.StudyFlowLoadingIndicator
import com.studyflow.app.ui.components.StudyFlowProgressBar
import com.studyflow.app.ui.components.StudyFlowProgressCard
import com.studyflow.app.ui.components.StudyFlowProgressRing
import com.studyflow.app.ui.components.StudyFlowTextField
import com.studyflow.app.ui.components.SubjectChip
import com.studyflow.app.ui.components.motionFloat
import com.studyflow.app.ui.theme.LocalMotionPolicy
import com.studyflow.app.ui.theme.MotionKind
import com.studyflow.app.ui.theme.MotionPolicy
import com.studyflow.app.ui.theme.StudyFlowTheme
import com.studyflow.app.ui.theme.SubjectColors

/** What the demo adds on top of the phone's real settings. It can only take motion away, never force it on. */
private enum class Simulated(val label: String, val reducedMotion: Boolean, val batterySaver: Boolean) {
    Nothing("Phone settings", false, false),
    Reduced("+ Reduced motion", true, false),
    Saver("+ Battery Saver", false, true),
    Both("+ Both", true, true),
}

private val DEMO_VALUES = listOf(0.15f, 0.65f, 1f, 0.35f)

/** DEBUG motion demonstration: the motion tokens and every animated component, under a chosen motion policy. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MotionDemo(copy: ShowcaseCopy, modifier: Modifier = Modifier) {
    val spacing = StudyFlowTheme.spacing
    val colors = StudyFlowTheme.colors
    val type = StudyFlowTheme.typography
    val phone = LocalMotionPolicy.current
    var simulated by rememberSaveable { mutableStateOf(Simulated.Nothing) }
    val policy = MotionPolicy(
        reducedMotion = phone.reducedMotion || simulated.reducedMotion,
        batterySaver = phone.batterySaver || simulated.batterySaver,
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Text("DEBUG motion demonstration", style = type.title, color = colors.textPrimary)
        Text(
            "Phone now: reduced motion ${onOff(phone.reducedMotion)}, Battery Saver ${onOff(phone.batterySaver)}. " +
                "Change either in the phone settings and this line follows.",
            style = type.caption,
            color = colors.textSecondary,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.xs)) {
            Simulated.entries.forEach {
                FilterChip(selected = it == simulated, onClick = { simulated = it }, label = { Text(it.label) })
            }
        }

        CompositionLocalProvider(LocalMotionPolicy provides policy) {
            Durations()
            PressFeedback(copy)
            Selection(copy)
            FieldStates(copy)
            ProgressChanges(copy)
            Loading(copy)
        }
    }
}

private fun onOff(value: Boolean) = if (value) "on" else "off"

@Composable
private fun Durations() {
    val motion = StudyFlowTheme.motion
    var atEnd by rememberSaveable { mutableStateOf(false) }
    SectionHeader("Durations", subtitle = "Fast and Normal are feedback; Emphasized and Ambient stop in Battery Saver.")
    StudyFlowButton("Play", { atEnd = !atEnd }, variant = ButtonVariant.Secondary)
    DurationTrack("Fast", motion.fastMillis, MotionKind.Feedback, atEnd)
    DurationTrack("Normal", motion.normalMillis, MotionKind.Feedback, atEnd)
    DurationTrack("Emphasized", motion.emphasizedMillis, MotionKind.Transition, atEnd)
    DurationTrack("Ambient", motion.ambientMillis, MotionKind.Transition, atEnd)
}

@Composable
private fun DurationTrack(name: String, millis: Int, kind: MotionKind, atEnd: Boolean) {
    val colors = StudyFlowTheme.colors
    val position = motionFloat(if (atEnd) 1f else 0f, kind, millis)
    Column {
        Text("$name · $millis ms", style = StudyFlowTheme.typography.micro, color = colors.textSecondary)
        Canvas(Modifier.fillMaxWidth().height(16.dp)) {
            val radius = size.height / 2f
            drawCircle(colors.primary, radius, Offset(radius + (size.width - 2f * radius) * position.value, radius))
        }
    }
}

@Composable
private fun PressFeedback(copy: ShowcaseCopy) {
    val colors = StudyFlowTheme.colors
    val type = StudyFlowTheme.typography
    SectionHeader("Press feedback", subtitle = "Press and hold.")
    StudyFlowButton(copy["btn_primary"], {})
    StudyFlowCard(Modifier.fillMaxWidth(), onClick = {}) {
        Text(copy["card_title"], style = type.sectionHeading, color = colors.textPrimary)
    }
    StudyFlowHeroCard(Modifier.fillMaxWidth(), onClick = {}) {
        Text(copy["hero_title"], style = type.sectionHeading, color = colors.textPrimary)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Selection(copy: ShowcaseCopy) {
    var selected by rememberSaveable { mutableIntStateOf(0) }
    SectionHeader("Chip selection")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(StudyFlowTheme.spacing.xs)) {
        repeat(3) { index ->
            SubjectChip(
                copy.subjects[index],
                SubjectColors[index],
                selected = index == selected,
                onClick = { selected = index },
            )
        }
    }
}

@Composable
private fun FieldStates(copy: ShowcaseCopy) {
    var value by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf(false) }
    SectionHeader("Text field", subtitle = "Tap the field to focus it.")
    StudyFlowTextField(
        value,
        { value = it },
        copy["f_label"],
        Modifier.fillMaxWidth(),
        placeholder = copy["f_ph"],
        supportingText = copy["f_hint"],
        errorText = if (error) copy["f_date_err"] else null,
    )
    StudyFlowButton("Toggle error", { error = !error }, variant = ButtonVariant.Secondary)
}

@Composable
private fun ProgressChanges(copy: ShowcaseCopy) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    val value = DEMO_VALUES[step % DEMO_VALUES.size]
    SectionHeader("Progress")
    StudyFlowButton("Change value", { step++ }, variant = ButtonVariant.Secondary)
    StudyFlowProgressBar(value)
    StudyFlowProgressRing(value)
    StudyFlowProgressCard(copy["card_title"], value, Modifier.fillMaxWidth())
}

@Composable
private fun Loading(copy: ShowcaseCopy) {
    var loading by rememberSaveable { mutableStateOf(false) }
    SectionHeader("Loading", subtitle = "The dots stay still with reduced motion or Battery Saver.")
    StudyFlowButton(
        copy["btn_primary"],
        { loading = true },
        Modifier.fillMaxWidth(),
        loading = loading,
        loadingDescription = copy["saving"],
    )
    StudyFlowButton("Stop loading", { loading = false }, variant = ButtonVariant.Text)
    StudyFlowLoadingIndicator(copy["loading"])
}

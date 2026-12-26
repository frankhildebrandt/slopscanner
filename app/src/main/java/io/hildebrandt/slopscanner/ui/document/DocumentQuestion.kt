package io.hildebrandt.slopscanner.ui.document

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import io.hildebrandt.slopscanner.R
import io.hildebrandt.slopscanner.document.renderText
import io.hildebrandt.slopscanner.model.ModelState
import io.hildebrandt.slopscanner.session.Activity
import io.hildebrandt.slopscanner.session.DocumentState
import io.hildebrandt.slopscanner.summary.Answer
import io.hildebrandt.slopscanner.summary.MAX_QUESTION_LENGTH

private const val MAX_LINES = 4

/** Lets the user ask the language model anything about the text, and shows its last answer. */
@Composable
fun DocumentQuestion(
    state: DocumentState,
    modelState: ModelState,
    onAsk: (question: String, language: String) -> Unit,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit,
) {
    val activity = state.activity
    val answer = state.answer
    val language = stringResource(R.string.prompt_language)
    when {
        state.markdown.isBlank() -> if (state.isIdle) Text(stringResource(R.string.no_text), Modifier.padding(24.dp))
        modelState != ModelState.Ready -> Column(Modifier.padding(24.dp), Arrangement.spacedBy(16.dp)) {
            ModelDownload(modelState, onDownload, onCancelDownload)
        }
        else -> Column(Modifier.fillMaxSize()) {
            QuestionField(isEnabled = state.isIdle) { onAsk(it, language) }
            if (activity is Activity.Answering) GrowingText(activity.progress.text, Modifier.fillMaxSize())
            else if (answer != null) WrittenAnswer(answer)
        }
    }
}

@Composable
private fun QuestionField(isEnabled: Boolean, onAsk: (String) -> Unit) {
    var question by rememberSaveable { mutableStateOf("") }
    val focus = LocalFocusManager.current
    val canAsk = isEnabled && question.isNotBlank()

    fun ask() {
        if (!canAsk) return
        focus.clearFocus()
        onAsk(question.trim())
    }

    Column(Modifier.padding(16.dp), Arrangement.spacedBy(8.dp), Alignment.End) {
        OutlinedTextField(
            value = question,
            onValueChange = { question = it.take(MAX_QUESTION_LENGTH) },
            modifier = Modifier.fillMaxWidth(),
            enabled = isEnabled,
            label = { Text(stringResource(R.string.own_question)) },
            keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences, imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions { ask() },
            maxLines = MAX_LINES,
        )
        Button(::ask, enabled = canAsk) { Text(stringResource(R.string.ask)) }
    }
}

/** Repeats the question, because the user may already be writing the next one. */
@Composable
private fun WrittenAnswer(answer: Answer) {
    val html = remember(answer) { renderText(answer.markdown) }
    Text(answer.question, Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.titleMedium)
    HtmlView(html, Modifier.fillMaxSize())
}

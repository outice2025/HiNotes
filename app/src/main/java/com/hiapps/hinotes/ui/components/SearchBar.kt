package com.hiapps.hinotes.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hiapps.hinotes.ui.icons.SymbolIcon
import com.hiapps.hinotes.ui.icons.Symbols

/**
 * The home screen's search field, with the screen's own action beside it.
 *
 * The field is a 56dp [BasicTextField] on a `surfaceContainerHigh` pill: no border and no
 * focus ring, because Material 3's outlined field reserves a stroke that reads as a permanent
 * highlight ring on a filled container. Content is centred with explicit padding rather than a
 * text field's internal insets, which keeps it on exactly the same axis as the button beside it
 * (also 56dp) - Material 3's `SearchBar` reserves extra room for its expanded results and so
 * sits off that axis.
 *
 * The button is described by its caller rather than named here, because the one place beside the
 * field holds whatever the screen is doing at the moment: settings while the list is being browsed,
 * and the pin of the selected notes once a long press has turned the page into a selection.
 *
 * @param actionIcon the glyph the button draws.
 * @param actionContentDescription what the button says it does, for a reader that cannot see it.
 * @param onActionClick what the button does.
 * @param actionFadeMillis how long the glyph takes to fade between two meanings; the caller shares
 *   this rate with the page's other fades.
 * @param focusEnabled whether the field may take focus; the home screen turns this off while a
 *   return is moving so the field cannot inherit the editor's text focus.
 */
@Composable
fun HomeSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    placeholder: String,
    actionIcon: Int,
    actionContentDescription: String,
    onActionClick: () -> Unit,
    actionFadeMillis: Int = ActionFadeMs,
    modifier: Modifier = Modifier,
    onClear: (() -> Unit)? = null,
    clearContentDescription: String? = null,
    focusEnabled: Boolean = true,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val textStyle = LocalTextStyle.current.copy(color = MaterialTheme.colorScheme.onSurface)
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    // Android 6 can hand the first focusable field focus when the window opens. Focus is only
    // legitimate here after a pointer touched the bar; anything else is cleared as soon as it
    // lands, before the IME can stay up over the home page.
    val userTouched = remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(SearchFieldHeight)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.changes.any { it.pressed }) userTouched.value = true
                    }
                }
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            modifier = Modifier
                .weight(1f)
                .height(SearchFieldHeight),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            onClick = onSearch,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 16.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SymbolIcon(
                    codepoint = Symbols.Search,
                    contentDescription = null,
                    size = 24.dp,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(12.dp))

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (query.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusProperties { canFocus = focusEnabled }
                            .onFocusChanged { state ->
                                if (state.isFocused) {
                                    if (!userTouched.value) {
                                        focusManager.clearFocus(force = true)
                                        keyboardController?.hide()
                                    }
                                } else {
                                    userTouched.value = false
                                }
                            },
                        textStyle = textStyle,
                        singleLine = true,
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        interactionSource = interactionSource,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                    )
                }

                if (query.isNotEmpty() && onClear != null) {
                    IconButton(
                        onClick = onClear,
                        modifier = Modifier.size(48.dp),
                    ) {
                        SymbolIcon(
                            codepoint = Symbols.Close,
                            contentDescription = clearContentDescription,
                            size = 20.dp,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.width(12.dp))

        // Same height and container colour as the field, so the two read as siblings on one line.
        Surface(
            onClick = onActionClick,
            modifier = Modifier.size(SearchFieldHeight),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                // The button changes meaning with the selection (settings -> pin, pinned ->
                // unpin), so its glyph fades from one to the next rather than snapping.
                Crossfade(
                    targetState = actionIcon to actionContentDescription,
                    animationSpec = tween(actionFadeMillis),
                ) { state ->
                    SymbolIcon(
                        codepoint = state.first,
                        contentDescription = state.second,
                        size = 24.dp,
                    )
                }
            }
        }
    }
}

/** Height shared by the search field and the button beside it, per the design. */
private val SearchFieldHeight = 56.dp

/** How long the action button takes to fade between its two meanings. */
private const val ActionFadeMs = 180

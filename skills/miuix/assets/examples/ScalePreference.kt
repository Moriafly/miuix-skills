package demo.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.*
import top.yukonga.miuix.kmp.preference.SliderPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val scaleRange = 80..110

@Composable
fun ScalePreference(
    percent: Int,
    page: Backdrop?,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var preview by remember(percent) { mutableIntStateOf(percent) }
    var editing by rememberSaveable { mutableStateOf(false) }
    val focus = remember { DialogFocus() }
    val draft = rememberTextFieldState()
    val dismiss = { editing = false }
    SliderPreference(
        modifier = modifier.then(focus.background).focusRequester(focus.trigger),
        title = "页面缩放",
        value = preview.toFloat(),
        valueText = "$preview%",
        valueRange = scaleRange.first.toFloat()..scaleRange.last.toFloat(),
        steps = scaleRange.last - scaleRange.first - 1,
        onValueChange = { preview = it.roundToInt() },
        // This setting keeps the last preview even if a drag is interrupted.
        onValueChangeFinished = { if (preview != percent) onChange(preview) },
        onClick = {
            draft.setTextAndPlaceCursorAtEnd(percent.toString())
            editing = true
        },
        holdDownState = editing,
    )
    GlassDialog(
        show = editing,
        backdrop = page,
        title = "页面缩放",
        onDismissRequest = dismiss,
        onDismissFinished = focus::restore,
    ) {
        val next = draft.text.toString().toIntOrNull()?.takeIf { it in scaleRange }
        focus.Panel(editing, dismiss, lastEnabled = next != null) {
            GlassTextField(
                state = draft,
                modifier = Modifier.focusRequester(focus.first),
                label = "输入整数百分比（80–110）",
                lineLimits = TextFieldLineLimits.SingleLine,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassDialogButton(
                    onClick = dismiss,
                    enabled = editing,
                    modifier = Modifier.weight(1f).focusRequester(focus.cancel),
                ) {
                    Text("取消", style = MiuixTheme.textStyles.button)
                }
                GlassDialogButton(
                    onClick = {
                        if (editing && next != null) {
                            dismiss()
                            if (next != percent) onChange(next)
                        }
                    },
                    enabled = editing && next != null,
                    modifier = Modifier.weight(1f).focusRequester(focus.last),
                    role = GlassDialogButtonRole.Primary,
                ) {
                    Text("确定", style = MiuixTheme.textStyles.button)
                }
            }
        }
    }
}

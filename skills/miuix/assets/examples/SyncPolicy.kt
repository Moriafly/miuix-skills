package demo.settings

import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.RadioButtonPreference

private val syncOptions = listOf(true, false)

@Composable
fun SyncPolicy(
    wifiOnly: Boolean,
    page: Backdrop?,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    val focus = remember { DialogFocus() }
    val dismiss = { open = false }
    ArrowPreference(
        modifier = modifier.then(focus.background).focusRequester(focus.trigger),
        title = "自动同步",
        summary = if (wifiOnly) "仅 Wi-Fi" else "所有网络",
        holdDownState = open,
        onClick = { open = true },
    )
    GlassDialog(
        show = open,
        backdrop = page,
        title = "自动同步",
        onDismissRequest = dismiss,
        onDismissFinished = focus::restore,
    ) {
        GlassCard(modifier = Modifier.selectableGroup()) {
            focus.Panel(open, dismiss, initial = if (wifiOnly) focus.first else focus.last) {
                for (wifi in syncOptions) {
                    RadioButtonPreference(
                        modifier = Modifier.focusRequester(if (wifi) focus.first else focus.last),
                        title = if (wifi) "仅 Wi-Fi" else "所有网络",
                        summary = if (wifi) null else "可能消耗移动数据",
                        selected = wifiOnly == wifi,
                        enabled = open,
                        onClick = {
                            if (open) {
                                dismiss()
                                if (wifiOnly != wifi) onChange(wifi)
                            }
                        },
                    )
                }
            }
        }
    }
}

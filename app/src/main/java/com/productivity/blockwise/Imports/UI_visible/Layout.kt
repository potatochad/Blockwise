//stuff that moves stuff into place

package com.productivity.blockwise.Imports.UI_visible

import com.productivity.blockwise.Imports.Utils.ToX.*
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.*
import com.productivity.blockwise.Imports.Utils.*

@Composable
fun Center(ui: uiColumn){
	LazzyColumn(Mod.maxS().center) { ui() }
}


@Composable
fun move(s: Any = 0, w: Any = 0, h: Any = 0) {
	val sDp = toDp(s)
	val wDp = toDp(w)
	val hDp = toDp(h)

	Spacer(
		modifier = if (sDp > 0.dp) {
			Mod.s(sDp)  // uniform size
		} else {
			Mod.w(wDp).h(hDp)
		}
	)
}


@Composable
fun End(mod: Mod = Mod, ui: ui) {
	Row(
		mod.maxW(),
		verticalAlignment = Alignment.CenterVertically,
		horizontalArrangement = Arrangement.End
	){
		ui()
		move(10)
	}
}
@Composable
fun RowScope.SafeEnd(ui: uiRow) {
    Spacer(modifier = Mod.weight(1f))
    ui()
}
@Composable
fun RowScope.SafeMaxW(ui: ui) {
    Box(Mod.weight(1f)) {
        ui()
    }
}
@Composable
fun RowScope.Weight(ui: uiRow){
	Row(Mod.weight(1f)) {
		ui()
	}
}







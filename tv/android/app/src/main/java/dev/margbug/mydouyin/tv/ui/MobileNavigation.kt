package dev.margbug.mydouyin.tv.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import dev.margbug.mydouyin.tv.R
import dev.margbug.mydouyin.tv.remote.UiIntent
import dev.margbug.mydouyin.tv.ui.theme.LocalAccent
import dev.margbug.mydouyin.tv.ui.theme.TvColors

/** Compact-width, touch-first navigation. The existing ViewModel owns all pages and playback. */
@Composable
internal fun MobileQuickNavigation(vm: AppViewModel) {
    fun open(page: Page) {
        vm.showPage(page)
        vm.intent(UiIntent.FocusedContent)
    }
    Row(
        Modifier.fillMaxWidth().background(TvColors.surface).padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        MobileNavItem("首页", R.drawable.ic_mobile_nav_home, vm.page == Page.FEED, Modifier.weight(1f)) { open(Page.FEED) }
        MobileNavItem("搜索", R.drawable.ic_mobile_nav_search, vm.page == Page.SEARCH, Modifier.weight(1f), description = "搜索") {
            if (vm.page != Page.SEARCH) {
                if (modeSupportsSearch(vm.mode, vm.modeInfo())) vm.openModeSearch() else vm.openGlobalSearch()
                vm.intent(UiIntent.FocusedContent)
            }
        }
        MobileNavItem("历史", R.drawable.ic_mobile_nav_history, vm.page == Page.HISTORY, Modifier.weight(1f)) { open(Page.HISTORY) }
        MobileNavItem("伴侣", R.drawable.ic_mobile_nav_companion, vm.page == Page.COMPANION, Modifier.weight(1f)) { open(Page.COMPANION) }
        MobileNavItem("设置", R.drawable.ic_mobile_nav_settings, vm.page == Page.SETTINGS, Modifier.weight(1f)) { open(Page.SETTINGS) }
    }
}

@Composable
private fun MobileNavItem(label: String, @DrawableRes iconRes: Int, selected: Boolean, modifier: Modifier, description: String? = null, onClick: () -> Unit) {
    val color = if (selected) LocalAccent.current else TvColors.textDim
    TvSurface(onClick = onClick, modifier = modifier.height(56.dp).then(
            if (description == null) Modifier else Modifier.semantics { contentDescription = description },
        ), shape = RoundedCornerShape(12.dp),
        container = if (selected) color.copy(alpha = 0.12f) else Color.Transparent) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Image(painterResource(iconRes), null, modifier = Modifier.size(22.dp), colorFilter = ColorFilter.tint(color))
            Text(label, color = color, style = MaterialTheme.typography.labelSmall,
                modifier = if (description == null) Modifier else Modifier.clearAndSetSemantics {},
            )
        }
    }
}

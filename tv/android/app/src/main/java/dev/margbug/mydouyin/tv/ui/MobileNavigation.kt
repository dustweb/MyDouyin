package dev.margbug.mydouyin.tv.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import dev.margbug.mydouyin.tv.R
import dev.margbug.mydouyin.tv.remote.UiIntent
import dev.margbug.mydouyin.tv.ui.theme.LocalAccent
import dev.margbug.mydouyin.tv.ui.theme.TvColors

/** Compact-width, touch-first navigation. The existing ViewModel owns all pages and playback. */
@Composable
internal fun MobileBrowseLayout(vm: AppViewModel, content: @Composable () -> Unit) {
    fun open(page: Page) {
        vm.showPage(page)
        vm.intent(UiIntent.FocusedContent)
    }
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TvSurface(
                onClick = { vm.intent(UiIntent.OpenModePicker) },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                container = Color.Transparent,
            ) {
                Row(Modifier.padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Image(painterResource(vm.mode.icon), null, Modifier.size(28.dp))
                    Text(vm.modeInfo().label + " ▾", style = MaterialTheme.typography.titleLarge, color = TvColors.text, maxLines = 1)
                }
            }
            if (vm.page == Page.FEED) PillButton("刷新", vm::refreshCurrentBrowseList)
        }
        if (vm.page == Page.FEED) {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(vm.channels.valueOrNull.orEmpty(), key = { it.id }) { tab ->
                    PillButton(tab.title, { vm.selectChannel(tab); vm.intent(UiIntent.FocusedContent) },
                        Modifier.heightIn(min = 44.dp), selected = vm.channelId == tab.id)
                }
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp)) {
            CompositionLocalProvider(LocalCompactTouch provides true, content = content)
        }
        Row(
            Modifier.fillMaxWidth().background(TvColors.surface).padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            MobileNavItem("首页", R.drawable.ic_mobile_nav_home, vm.page == Page.FEED, Modifier.weight(1f)) { open(Page.FEED) }
            MobileNavItem("搜索", R.drawable.ic_mobile_nav_search, vm.page == Page.SEARCH, Modifier.weight(1f)) {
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
}

@Composable
private fun MobileNavItem(label: String, @DrawableRes iconRes: Int, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val color = if (selected) LocalAccent.current else TvColors.textDim
    TvSurface(onClick = onClick, modifier = modifier.height(56.dp), shape = RoundedCornerShape(12.dp),
        container = if (selected) color.copy(alpha = 0.12f) else Color.Transparent) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Image(painterResource(iconRes), null, modifier = Modifier.size(22.dp), colorFilter = ColorFilter.tint(color))
            Text(label, color = color, style = MaterialTheme.typography.labelSmall)
        }
    }
}

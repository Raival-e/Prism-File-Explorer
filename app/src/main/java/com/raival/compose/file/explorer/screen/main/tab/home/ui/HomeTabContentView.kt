package com.raival.compose.file.explorer.screen.main.tab.home.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowOutward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.cheonjaeung.compose.grid.SimpleGridCells
import com.cheonjaeung.compose.grid.VerticalGrid
import com.google.gson.Gson
import com.raival.compose.file.explorer.App.Companion.globalClass
import com.raival.compose.file.explorer.App.Companion.logger
import com.raival.compose.file.explorer.R
import com.raival.compose.file.explorer.common.ui.Space
import com.raival.compose.file.explorer.screen.main.MainActivityManager
import com.raival.compose.file.explorer.screen.main.tab.files.FilesTab
import com.raival.compose.file.explorer.screen.main.tab.files.coil.canUseCoil
import com.raival.compose.file.explorer.screen.main.tab.files.holder.LocalFileHolder
import com.raival.compose.file.explorer.screen.main.tab.files.holder.StorageDevice
import com.raival.compose.file.explorer.screen.main.tab.files.holder.VirtualFileHolder
import com.raival.compose.file.explorer.screen.main.tab.files.holder.VirtualFileHolder.Companion.BOOKMARKS
import com.raival.compose.file.explorer.screen.main.tab.files.provider.StorageProvider
import com.raival.compose.file.explorer.screen.main.tab.files.ui.FileContentIcon
import com.raival.compose.file.explorer.screen.main.tab.home.HomeTab
import com.raival.compose.file.explorer.screen.main.tab.home.data.HomeLayout
import com.raival.compose.file.explorer.screen.main.tab.home.data.HomeSectionConfig
import com.raival.compose.file.explorer.screen.main.tab.home.data.HomeSectionType
import com.raival.compose.file.explorer.screen.main.tab.home.data.getDefaultHomeLayout
import com.raival.compose.file.explorer.screen.main.ui.SimpleNewTabViewItem
import com.raival.compose.file.explorer.screen.main.ui.StorageDeviceView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ColumnScope.HomeTabContentView(tab: HomeTab) {
    val mainActivityManager = globalClass.mainActivityManager
    val scope = rememberCoroutineScope()
    val enabledSections = remember { mutableStateListOf<HomeSectionConfig>() }

    LaunchedEffect(tab.id) {
        withContext(Dispatchers.IO) {
            async {
                tab.fetchRecentFiles()
            }
            async {
                tab.getPinnedFiles()
            }
            async {
                val config = try {
                    Gson().fromJson(
                        globalClass.preferencesManager.homeTabLayout,
                        HomeLayout::class.java
                    )
                } catch (e: Exception) {
                    logger.logError(e)
                    getDefaultHomeLayout()
                }.getSections().filter { it.isEnabled }.sortedBy { it.order }

                enabledSections.addAll(config)
            }
        }
    }

    if (tab.showCustomizeHomeTabDialog) {
        HomeLayoutSettingsScreen { sections ->
            tab.showCustomizeHomeTabDialog = false
            var isAllDisabled = false

            // Prevent disabling all sections
            if (sections.all { !it.isEnabled }) {
                isAllDisabled = true
            }

            sections.forEachIndexed { index, config ->
                config.order = index
            }

            enabledSections.apply {
                clear()
                if (isAllDisabled) {
                    addAll(getDefaultHomeLayout(true).getSections().filter { it.isEnabled }
                        .sortedBy { it.order })
                } else {
                    addAll(sections.filter { it.isEnabled }.sortedBy { it.order })
                }

            }

            scope.launch {
                if (isAllDisabled) {
                    globalClass.preferencesManager.homeTabLayout = Gson().toJson(
                        getDefaultHomeLayout(true)
                    )
                } else {
                    globalClass.preferencesManager.homeTabLayout = Gson().toJson(
                        HomeLayout(sections)
                    )
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        enabledSections.forEach { section ->
            when (section.type) {
                HomeSectionType.RECENT_FILES -> Unit
                HomeSectionType.CATEGORIES -> CategoriesSection(tab = tab)
                HomeSectionType.STORAGE -> HomeDashboardCard {
                    StorageSection(mainActivityManager = mainActivityManager)
                }
                HomeSectionType.BOOKMARKS -> {
                    if (globalClass.preferencesManager.bookmarks.isNotEmpty()) {
                        HomeDashboardCard {
                            BookmarksSection(mainActivityManager = mainActivityManager)
                        }
                    }
                }
                HomeSectionType.RECYCLE_BIN -> HomeDashboardCard {
                    RecycleBinSection(mainActivityManager = mainActivityManager)
                }
                HomeSectionType.JUMP_TO_PATH -> HomeDashboardCard {
                    JumpToPathSection(mainActivityManager = mainActivityManager)
                }
                HomeSectionType.PINNED_FILES -> {
                    if (tab.pinnedFiles.isNotEmpty()) {
                        HomeDashboardCard {
                            PinnedFilesSection(tab = tab, mainActivityManager = mainActivityManager)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeDashboardCard(content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, shape)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f), shape)
            .clip(shape)
            .padding(vertical = 8.dp)
    ) {
        content()
    }
}

@Composable
fun PinnedFilesSection(
    tab: HomeTab,
    mainActivityManager: MainActivityManager
) {
    val context = LocalContext.current
    val pinnedFiles = remember {
        mutableStateListOf<LocalFileHolder>().apply {
            addAll(tab.pinnedFiles)
        }
    }

    if (pinnedFiles.isNotEmpty()) {
        // Pinned files
        Text(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .padding(top = 12.dp, bottom = 8.dp),
            text = stringResource(R.string.pinned_files),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
        )

        Column(
            modifier = Modifier
                .animateContentSize()
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .background(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                )
                .border(
                    width = 0.5.dp,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    shape = RoundedCornerShape(18.dp)
                )
                .clip(RoundedCornerShape(18.dp))
        ) {
            pinnedFiles.forEachIndexed { index, it ->
                var showDeleteOption by remember(it.uid) { mutableStateOf(false) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .combinedClickable(
                                onClick = {
                                    if (showDeleteOption) {
                                        showDeleteOption = false
                                    } else if (it.isFile()) {
                                        it.open(
                                            context = context,
                                            anonymous = false,
                                            skipSupportedExtensions = !globalClass.preferencesManager.useBuiltInViewer,
                                            customMimeType = null
                                        )
                                    } else {
                                        mainActivityManager.replaceCurrentTabWith(FilesTab(it))
                                    }
                                },
                                onLongClick = {
                                    showDeleteOption = !showDeleteOption
                                }
                            )
                            .padding(12.dp)
                            .padding(end = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        var canUseCoil by remember(it.uid) {
                            mutableStateOf(canUseCoil(it))
                        }
                        if (canUseCoil) {
                            AsyncImage(
                                modifier = Modifier
                                    .size(45.dp)
                                    .clip(RoundedCornerShape(18.dp)),
                                model = ImageRequest
                                    .Builder(globalClass)
                                    .data(it)
                                    .build(),
                                filterQuality = FilterQuality.Low,
                                contentScale = ContentScale.Fit,
                                contentDescription = null,
                                onError = { canUseCoil = false }
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(45.dp)
                                    .clip(RoundedCornerShape(18.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                FileContentIcon(it)
                            }
                        }
                        Space(size = 8.dp)
                        Text(text = it.displayName)
                    }
                    AnimatedVisibility(visible = showDeleteOption) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(60.dp)
                                .background(color = MaterialTheme.colorScheme.errorContainer)
                                .clickable {
                                    pinnedFiles.remove(it)
                                    tab.removePinnedFile(it)
                                },
                        ) {
                            Icon(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .align(Alignment.Center),
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
                if (index != tab.pinnedFiles.lastIndex) HorizontalDivider(thickness = 0.5.dp)
            }
        }
    }
}

@Composable
private fun CategoriesSection(
    tab: HomeTab
) {
    // Quick access tiles
    Text(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp)
            .padding(top = 4.dp, bottom = 8.dp),
        text = stringResource(R.string.categories),
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onBackground,
        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
    )

    VerticalGrid(
        modifier = Modifier.fillMaxWidth(),
        columns = SimpleGridCells.Fixed(2)
    ) {
        tab.getMainCategories().forEach { category ->
            val categoryStyle = when (category.name.lowercase()) {
                "images" -> Color(0xFFFFF0E5) to Color(0xFFE88B43)
                "videos" -> Color(0xFFFFE9EB) to Color(0xFFE45B68)
                "audio" -> Color(0xFFF0EAFE) to Color(0xFF8C68D9)
                "documents" -> Color(0xFFE6F1FF) to Color(0xFF1677E8)
                "downloads" -> Color(0xFFE7F6EF) to Color(0xFF31996A)
                "apks" -> Color(0xFFF0F2F5) to Color(0xFF657181)
                else -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary
            }
            Card(
                modifier = Modifier
                    .padding(6.dp)
                    .fillMaxWidth()
                    .height(104.dp)
                    .clickable(onClick = category.onClick),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(categoryStyle.first, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = category.icon,
                            contentDescription = null,
                            tint = categoryStyle.second
                        )
                    }
                    Text(
                        modifier = Modifier.basicMarquee(),
                        text = category.name,
                        maxLines = 1,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun StorageSection(
    mainActivityManager: MainActivityManager
) {
    val storageList = remember { mutableStateListOf<StorageDevice>() }

    LaunchedEffect(Unit) {
        storageList.addAll(StorageProvider.getStorageDevices(globalClass))
    }

    // Storage options
    Text(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(top = 12.dp),
        text = stringResource(R.string.storage),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .background(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            )
            .border(
                width = 0.5.dp,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                shape = RoundedCornerShape(18.dp)
            )
            .clip(RoundedCornerShape(18.dp))
    ) {
        storageList.forEachIndexed { index, device ->
            StorageDeviceView(storageDevice = device) {
                mainActivityManager.replaceCurrentTabWith(FilesTab(device.contentHolder))
            }
            if (index != storageList.lastIndex) HorizontalDivider(thickness = 0.5.dp)
        }
    }
}

@Composable
private fun BookmarksSection(
    mainActivityManager: MainActivityManager
) {
    if (globalClass.preferencesManager.bookmarks.isNotEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .background(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                )
                .border(
                    width = 0.5.dp,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    shape = RoundedCornerShape(18.dp)
                )
                .clip(RoundedCornerShape(18.dp))
        ) {
            SimpleNewTabViewItem(
                title = stringResource(R.string.bookmarks),
                imageVector = Icons.Rounded.Bookmark
            ) {
                mainActivityManager.replaceCurrentTabWith(
                    FilesTab(VirtualFileHolder(BOOKMARKS))
                )
            }
        }
    }
}

@Composable
private fun RecycleBinSection(
    mainActivityManager: MainActivityManager
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .background(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            )
            .border(
                width = 0.5.dp,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                shape = RoundedCornerShape(18.dp)
            )
            .clip(RoundedCornerShape(18.dp))
    ) {
        SimpleNewTabViewItem(
            title = stringResource(R.string.recycle_bin),
            imageVector = Icons.Rounded.DeleteSweep
        ) {
            mainActivityManager.replaceCurrentTabWith(FilesTab(globalClass.recycleBinDir))
        }
    }
}

@Composable
private fun JumpToPathSection(
    mainActivityManager: MainActivityManager
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .background(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            )
            .border(
                width = 0.5.dp,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                shape = RoundedCornerShape(18.dp)
            )
            .clip(RoundedCornerShape(18.dp))
    ) {
        SimpleNewTabViewItem(
            title = stringResource(R.string.jump_to_path),
            imageVector = Icons.Rounded.ArrowOutward
        ) {
            mainActivityManager.toggleJumpToPathDialog(true)
        }
    }
}
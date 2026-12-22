package com.raival.compose.file.explorer.screen.main.ui

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddTask
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.EditAttributes
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.RemoveRedEye
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ViewComfy
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.raival.compose.file.explorer.App.Companion.globalClass
import com.raival.compose.file.explorer.R
import com.raival.compose.file.explorer.common.icons.PrismIcons
import com.raival.compose.file.explorer.common.icons.Upgrade
import com.raival.compose.file.explorer.screen.main.MainActivity
import com.raival.compose.file.explorer.screen.main.tab.files.FilesTab
import com.raival.compose.file.explorer.screen.main.tab.files.holder.LocalFileHolder
import com.raival.compose.file.explorer.screen.main.tab.files.holder.ZipFileHolder
import com.raival.compose.file.explorer.screen.main.tab.files.task.CompressTask
import com.raival.compose.file.explorer.screen.main.tab.files.task.CopyTask
import com.raival.compose.file.explorer.screen.main.tab.files.task.ExtractZipTask
import com.raival.compose.file.explorer.screen.main.tab.files.task.ExtractZipTaskParameters
import com.raival.compose.file.explorer.screen.main.tab.home.HomeTab
import com.raival.compose.file.explorer.screen.preferences.PreferencesActivity

@Composable
fun Toolbar(
    title: String,
    subtitle: String,
    onToggleAppInfoDialog: (Boolean) -> Unit,
    hasNewUpdate: Boolean
) {
    val currentFilesTab = globalClass.mainActivityManager.getActiveTab() as? FilesTab
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(color = MaterialTheme.colorScheme.surfaceContainer)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box {
            IconButton(onClick = { onToggleAppInfoDialog(true) }) {
                if (hasNewUpdate) {
                    Icon(
                        imageVector = PrismIcons.Upgrade,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                } else {
                    Icon(imageVector = Icons.Rounded.Menu, contentDescription = null)
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = title,
                fontSize = 22.sp,
                maxLines = 1,
                lineHeight = 26.sp,
                overflow = TextOverflow.Ellipsis
            )
            AnimatedVisibility(visible = subtitle.isNotEmpty()) {
                Text(
                    modifier = Modifier.alpha(0.7f),
                    text = subtitle,
                    fontSize = 13.sp,
                    maxLines = 1,
                    lineHeight = 18.sp,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (currentFilesTab != null) {
            IconButton(onClick = { currentFilesTab.toggleSearchPenal(true) }) {
                Icon(imageVector = Icons.Rounded.Search, contentDescription = stringResource(R.string.search))
            }
        }
        MoreOptionsButton()
    }
}

@Composable
fun MoreOptionsButton() {
    val mainActivityManager = globalClass.mainActivityManager
    val context = LocalContext.current
    var showOptionsMenu by remember { mutableStateOf(false) }
    val state by mainActivityManager.state.collectAsState()
    val activeTab = mainActivityManager.getActiveTab()
    val filesTab = activeTab as? FilesTab
    val selectedFiles = filesTab?.selectedFiles?.values?.toList().orEmpty()
    val canShareSelection = selectedFiles.isNotEmpty() &&
            selectedFiles.all { it is LocalFileHolder && it.isFile() }
    val canCompressSelection = selectedFiles.isNotEmpty() && filesTab?.activeFolder !is ZipFileHolder
    val allFilesSelected = filesTab != null &&
            filesTab.activeFolderContent.isNotEmpty() &&
            filesTab.selectedFiles.size == filesTab.activeFolderContent.size

    Box {
        IconButton(onClick = { showOptionsMenu = true }) {
            Icon(imageVector = Icons.Rounded.MoreVert, contentDescription = null)
        }

        DropdownMenu(
            expanded = showOptionsMenu,
            onDismissRequest = { showOptionsMenu = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            if (state.hasNewUpdate && globalClass.preferencesManager.hideToolbar) {
                DropdownMenuItem(
                    text = { Text(text = stringResource(R.string.new_update_available)) },
                    onClick = {
                        mainActivityManager.toggleAppInfoDialog(true)
                        showOptionsMenu = false
                    },
                    leadingIcon = {
                        Icon(imageVector = PrismIcons.Upgrade, contentDescription = null)
                    }
                )
            }

            if (filesTab != null) {
                DropdownMenuItem(
                    text = { Text(text = stringResource(R.string.task)) },
                    onClick = {
                        filesTab.toggleTasksPanel(true)
                        showOptionsMenu = false
                    },
                    leadingIcon = { Icon(imageVector = Icons.Rounded.AddTask, contentDescription = null) }
                )

                if (filesTab.activeFolder.canAddNewContent) {
                    DropdownMenuItem(
                        text = { Text(text = stringResource(R.string.create)) },
                        onClick = {
                            filesTab.toggleCreateNewFileDialog(true)
                            showOptionsMenu = false
                        },
                        leadingIcon = { Icon(imageVector = Icons.Rounded.Add, contentDescription = null) }
                    )
                }

                DropdownMenuItem(
                    text = { Text(text = stringResource(R.string.bookmarks)) },
                    onClick = {
                        filesTab.toggleBookmarksDialog(true)
                        showOptionsMenu = false
                    },
                    leadingIcon = { Icon(imageVector = Icons.Rounded.Bookmark, contentDescription = null) }
                )

                DropdownMenuItem(
                    text = { Text("New window") },
                    onClick = {
                        showOptionsMenu = false
                        context.startActivity(
                            Intent(context, MainActivity::class.java).addFlags(
                                Intent.FLAG_ACTIVITY_NEW_DOCUMENT or Intent.FLAG_ACTIVITY_MULTIPLE_TASK
                            )
                        )
                    },
                    leadingIcon = {
                        Icon(imageVector = Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null)
                    }
                )

                if (filesTab.activeFolder.canAddNewContent) {
                    DropdownMenuItem(
                        text = { Text("New folder") },
                        onClick = {
                            filesTab.toggleCreateNewFileDialog(true)
                            showOptionsMenu = false
                        },
                        leadingIcon = {
                            Icon(imageVector = Icons.Rounded.CreateNewFolder, contentDescription = null)
                        }
                    )
                }

                DropdownMenuItem(
                    text = { Text("Sort by…") },
                    onClick = {
                        filesTab.toggleSortingMenu(true)
                        showOptionsMenu = false
                    },
                    leadingIcon = {
                        Icon(imageVector = Icons.AutoMirrored.Rounded.Sort, contentDescription = null)
                    }
                )

                DropdownMenuItem(
                    text = { Text(if (allFilesSelected) "Unselect all" else "Select all") },
                    enabled = filesTab.activeFolderContent.isNotEmpty(),
                    onClick = {
                        if (allFilesSelected) {
                            filesTab.unselectAllFiles()
                        } else {
                            filesTab.unselectAllFiles(false)
                            filesTab.activeFolderContent.forEach { file ->
                                filesTab.selectedFiles[file.uniquePath] = file
                            }
                            filesTab.onSelectionChange()
                        }
                        showOptionsMenu = false
                    },
                    leadingIcon = {
                        Icon(imageVector = Icons.Rounded.SelectAll, contentDescription = null)
                    }
                )

                val selectedZip = selectedFiles.singleOrNull() as? LocalFileHolder
                if (selectedZip != null &&
                    selectedZip.extension.equals("zip", ignoreCase = true) &&
                    filesTab.activeFolder is LocalFileHolder
                ) {
                    DropdownMenuItem(
                        text = { Text("Extract here") },
                        onClick = {
                            globalClass.taskManager.addTaskAndRun(
                                ExtractZipTask(selectedZip),
                                ExtractZipTaskParameters(filesTab.activeFolder as LocalFileHolder)
                            )
                            filesTab.unselectAllFiles()
                            showOptionsMenu = false
                        },
                        leadingIcon = {
                            Icon(imageVector = Icons.Rounded.FolderOpen, contentDescription = null)
                        }
                    )
                }

                if (selectedFiles.isNotEmpty()) {
                    HorizontalDivider()

                    DropdownMenuItem(
                        text = { Text("Share") },
                        enabled = canShareSelection,
                        onClick = {
                            filesTab.shareSelectedFiles(context)
                            showOptionsMenu = false
                        },
                        leadingIcon = {
                            Icon(imageVector = Icons.Rounded.Share, contentDescription = null)
                        }
                    )

                    DropdownMenuItem(
                        text = { Text("Copy to…") },
                        onClick = {
                            globalClass.taskManager.addTask(
                                CopyTask(selectedFiles, deleteSourceFiles = false)
                            )
                            filesTab.unselectAllFiles()
                            showOptionsMenu = false
                        },
                        leadingIcon = {
                            Icon(imageVector = Icons.Rounded.FileCopy, contentDescription = null)
                        }
                    )

                    DropdownMenuItem(
                        text = { Text("Move to…") },
                        onClick = {
                            globalClass.taskManager.addTask(
                                CopyTask(selectedFiles, deleteSourceFiles = true)
                            )
                            filesTab.unselectAllFiles()
                            showOptionsMenu = false
                        },
                        leadingIcon = {
                            Icon(imageVector = Icons.Rounded.ContentCut, contentDescription = null)
                        }
                    )

                    DropdownMenuItem(
                        text = { Text("Compress") },
                        enabled = canCompressSelection,
                        onClick = {
                            val task = CompressTask(selectedFiles)
                            globalClass.taskManager.addTask(task, false)
                            filesTab.toggleCompressTaskDialog(task)
                            filesTab.unselectAllFiles()
                            showOptionsMenu = false
                        },
                        leadingIcon = {
                            Icon(imageVector = Icons.Rounded.Compress, contentDescription = null)
                        }
                    )

                    DropdownMenuItem(
                        text = { Text("Rename") },
                        onClick = {
                            filesTab.toggleRenameDialog(true)
                            showOptionsMenu = false
                        },
                        leadingIcon = {
                            Icon(imageVector = Icons.Rounded.DriveFileRenameOutline, contentDescription = null)
                        }
                    )

                    DropdownMenuItem(
                        text = { Text("Delete") },
                        onClick = {
                            filesTab.toggleDeleteConfirmationDialog(true)
                            showOptionsMenu = false
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    )
                }

                DropdownMenuItem(
                    text = { Text("Get info") },
                    onClick = {
                        filesTab.toggleFilePropertiesDialog(true)
                        showOptionsMenu = false
                    },
                    leadingIcon = {
                        Icon(imageVector = Icons.Rounded.Info, contentDescription = null)
                    }
                )

                HorizontalDivider()

                val showHiddenFiles = globalClass.preferencesManager.showHiddenFiles
                DropdownMenuItem(
                    text = {
                        Text(
                            text = if (showHiddenFiles) "Hide hidden files" else "Show hidden files"
                        )
                    },
                    onClick = {
                        globalClass.preferencesManager.showHiddenFiles = !showHiddenFiles
                        filesTab.onTabResumed()
                        showOptionsMenu = false
                    },
                    leadingIcon = {
                        Icon(imageVector = Icons.Rounded.RemoveRedEye, contentDescription = null)
                    },
                    trailingIcon = {
                        Icon(
                            imageVector = if (showHiddenFiles) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                            contentDescription = null
                        )
                    }
                )

                DropdownMenuItem(
                    text = { Text(text = stringResource(R.string.view_type)) },
                    onClick = {
                        filesTab.toggleViewConfigDialog(true)
                        showOptionsMenu = false
                    },
                    leadingIcon = {
                        Icon(imageVector = Icons.Rounded.ViewComfy, contentDescription = null)
                    }
                )
            }

            if (activeTab is HomeTab) {
                DropdownMenuItem(
                    text = { Text(text = stringResource(R.string.customize_home_tab)) },
                    onClick = {
                        activeTab.showCustomizeHomeTabDialog = true
                        showOptionsMenu = false
                    },
                    leadingIcon = {
                        Icon(imageVector = Icons.Rounded.EditAttributes, contentDescription = null)
                    }
                )
            }

            DropdownMenuItem(
                text = { Text(text = stringResource(R.string.manage_startup_tabs)) },
                onClick = {
                    mainActivityManager.toggleStartupTabsDialog(true)
                    showOptionsMenu = false
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.EditAttributes,
                        contentDescription = null
                    )
                }
            )

            DropdownMenuItem(
                text = { Text(text = stringResource(R.string.preferences)) },
                onClick = {
                    context.startActivity(Intent(context, PreferencesActivity::class.java))
                    showOptionsMenu = false
                },
                leadingIcon = {
                    Icon(imageVector = Icons.Rounded.Settings, contentDescription = null)
                }
            )

            if (globalClass.preferencesManager.hideToolbar) {
                DropdownMenuItem(
                    text = { Text(text = stringResource(R.string.about)) },
                    onClick = {
                        mainActivityManager.toggleAppInfoDialog(true)
                        showOptionsMenu = false
                    },
                    leadingIcon = {
                        Icon(imageVector = Icons.Rounded.Info, contentDescription = null)
                    }
                )
            }
        }
    }
}

package com.chandramawas.jeda.ui.apps

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.graphics.drawable.toBitmap
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.chandramawas.jeda.data.local.entity.TargetAppEntity
import com.chandramawas.jeda.data.repository.TelemetryRepository
import com.chandramawas.jeda.ui.theme.JedaCard
import com.chandramawas.jeda.ui.theme.JedaSpacing
import com.chandramawas.jeda.ui.theme.LocalJedaColors
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TargetAppUiItem(
    val packageName: String,
    val appLabel: String,
    val isMonitored: Boolean,
    val isDefault: Boolean,
    val isInstalled: Boolean,
    val existsInRoom: Boolean,
    val icon: ImageBitmap?,
)

data class TargetAppsUiState(
    val searchQuery: String = "",
    val defaultApps: List<TargetAppUiItem> = emptyList(),
    val otherInstalledApps: List<TargetAppUiItem> = emptyList(),
    val isLoadingInstalled: Boolean = true,
)

private data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val icon: ImageBitmap?,
)

@HiltViewModel
class TargetAppsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val telemetryRepository: TelemetryRepository,
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _installedApps = MutableStateFlow<Map<String, InstalledAppInfo>>(emptyMap())
    private val _isLoadingInstalled = MutableStateFlow(true)

    val uiState: StateFlow<TargetAppsUiState> = combine(
        telemetryRepository.observeTargetApps(),
        _installedApps,
        _searchQuery,
        _isLoadingInstalled,
    ) { roomApps, installedMap, query, isLoading ->
        val roomMap = roomApps.associateBy { it.packageName }
        val defaultEntities = if (roomApps.any { it.isDefault }) {
            val defaultOrder = TargetAppEntity.DEFAULT_APPS.mapIndexed { index, app -> app.packageName to index }.toMap()
            roomApps.filter { it.isDefault }
                .sortedBy { defaultOrder[it.packageName] ?: Int.MAX_VALUE }
        } else {
            TargetAppEntity.DEFAULT_APPS
        }

        val defaultPackageSet = defaultEntities.map { it.packageName }.toSet()

        val defaultItems = defaultEntities.map { entity ->
            val installed = installedMap[entity.packageName]
            TargetAppUiItem(
                packageName = entity.packageName,
                appLabel = entity.appLabel,
                isMonitored = roomMap[entity.packageName]?.isMonitored ?: entity.isMonitored,
                isDefault = true,
                isInstalled = installed != null,
                existsInRoom = roomMap.containsKey(entity.packageName),
                icon = installed?.icon,
            )
        }

        val otherPackages = (roomMap.keys + installedMap.keys) - defaultPackageSet
        val otherItems = otherPackages.mapNotNull { pkg ->
            val roomEntity = roomMap[pkg]
            val installed = installedMap[pkg]
            if (roomEntity == null && installed == null) {
                return@mapNotNull null
            }
            val label = installed?.label ?: roomEntity?.appLabel ?: pkg
            TargetAppUiItem(
                packageName = pkg,
                appLabel = label,
                isMonitored = roomEntity?.isMonitored ?: false,
                isDefault = false,
                isInstalled = installed != null,
                existsInRoom = roomEntity != null,
                icon = installed?.icon,
            )
        }.sortedBy { it.appLabel.lowercase() }

        val trimmed = query.trim()
        val matchesQuery: (TargetAppUiItem) -> Boolean = { item ->
            trimmed.isEmpty() ||
                item.appLabel.contains(trimmed, ignoreCase = true) ||
                item.packageName.contains(trimmed, ignoreCase = true)
        }

        TargetAppsUiState(
            searchQuery = query,
            defaultApps = defaultItems.filter(matchesQuery),
            otherInstalledApps = otherItems.filter(matchesQuery),
            isLoadingInstalled = isLoading,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = TargetAppsUiState(
            defaultApps = TargetAppEntity.DEFAULT_APPS.map {
                TargetAppUiItem(
                    packageName = it.packageName,
                    appLabel = it.appLabel,
                    isMonitored = it.isMonitored,
                    isDefault = true,
                    isInstalled = false,
                    existsInRoom = false,
                    icon = null,
                )
            },
        ),
    )

    init {
        loadInstalledApps()
    }

    private fun loadInstalledApps() {
        viewModelScope.launch(Dispatchers.IO) {
            val pm = context.packageManager
            val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(launcherIntent, 0)
            }
            val ownPackage = context.packageName
            val result = LinkedHashMap<String, InstalledAppInfo>()
            for (info in resolveInfos) {
                val pkg = info.activityInfo?.packageName ?: continue
                if (pkg == ownPackage || result.containsKey(pkg)) continue
                val label = runCatching { info.loadLabel(pm).toString() }
                    .getOrNull()
                    ?.takeIf { it.isNotBlank() }
                    ?: pkg
                val iconBitmap = runCatching {
                    info.loadIcon(pm).toBitmap(width = 96, height = 96).asImageBitmap()
                }.getOrNull()
                result[pkg] = InstalledAppInfo(
                    packageName = pkg,
                    label = label,
                    icon = iconBitmap,
                )
            }
            _installedApps.value = result
            _isLoadingInstalled.value = false
        }
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun toggleApp(item: TargetAppUiItem, enabled: Boolean) {
        viewModelScope.launch {
            if (item.existsInRoom) {
                telemetryRepository.setTargetAppMonitored(item.packageName, enabled)
            } else {
                telemetryRepository.upsertTargetApp(
                    TargetAppEntity(
                        packageName = item.packageName,
                        appLabel = item.appLabel,
                        isMonitored = enabled,
                        isDefault = item.isDefault,
                    ),
                )
            }
        }
    }
}

@Composable
fun TargetAppsScreen(
    viewModel: TargetAppsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = JedaSpacing.lg, vertical = JedaSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(JedaSpacing.md),
    ) {
        Text(
            text = "Aplikasi Pilihan",
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(
            text = "Pilih aplikasi yang ingin kamu beri pengingat jeda saat terlalu lama menggulir.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedTextField(
            value = uiState.searchQuery,
            onValueChange = viewModel::onSearchQueryChanged,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Cari nama atau paket aplikasi...") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Cari",
                )
            },
            trailingIcon = {
                if (uiState.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { viewModel.onSearchQueryChanged("") }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Hapus pencarian",
                        )
                    }
                }
            },
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(JedaSpacing.sm),
            contentPadding = PaddingValues(bottom = JedaSpacing.md),
        ) {
            if (uiState.defaultApps.isNotEmpty()) {
                item(key = "header_default") {
                    Text(
                        text = "Aplikasi Populer",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = JedaSpacing.xs),
                    )
                }
                items(uiState.defaultApps, key = { "default_${it.packageName}" }) { app ->
                    TargetAppRow(
                        app = app,
                        onToggle = { enabled -> viewModel.toggleApp(app, enabled) },
                    )
                }
            }

            if (uiState.otherInstalledApps.isNotEmpty()) {
                item(key = "header_other") {
                    Text(
                        text = "Aplikasi Terpasang Lainnya",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = JedaSpacing.sm),
                    )
                }
                items(uiState.otherInstalledApps, key = { "other_${it.packageName}" }) { app ->
                    TargetAppRow(
                        app = app,
                        onToggle = { enabled -> viewModel.toggleApp(app, enabled) },
                    )
                }
            }

            if (uiState.defaultApps.isEmpty() && uiState.otherInstalledApps.isEmpty()) {
                item(key = "empty_search") {
                    JedaCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = if (uiState.isLoadingInstalled) {
                                "Sedang memuat daftar aplikasi di perangkatmu..."
                            } else {
                                "Tidak ada aplikasi yang cocok dengan pencarianmu."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(JedaSpacing.md),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TargetAppRow(
    app: TargetAppUiItem,
    onToggle: (Boolean) -> Unit,
) {
    val jedaColors = LocalJedaColors.current
    JedaCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = JedaSpacing.md, vertical = JedaSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(JedaSpacing.md),
        ) {
            if (app.icon != null) {
                Image(
                    bitmap = app.icon,
                    contentDescription = app.appLabel,
                    modifier = Modifier
                        .size(JedaSpacing.xl + JedaSpacing.sm)
                        .clip(MaterialTheme.shapes.small),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(JedaSpacing.xl + JedaSpacing.sm)
                        .clip(CircleShape)
                        .background(jedaColors.frictionLowBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = app.appLabel.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                        style = MaterialTheme.typography.titleMedium,
                        color = jedaColors.frictionLow,
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.appLabel,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val statusText = when {
                    app.isMonitored && app.isInstalled -> "Pengingat jeda aktif"
                    app.isMonitored && !app.isInstalled -> "Pengingat aktif • Belum terpasang"
                    !app.isMonitored && app.isInstalled -> "Tidak dipantau"
                    else -> "Tidak dipantau • Belum terpasang"
                }
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Switch(
                checked = app.isMonitored,
                onCheckedChange = onToggle,
            )
        }
    }
}

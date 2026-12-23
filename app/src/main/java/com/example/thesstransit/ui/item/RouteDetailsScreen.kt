package com.example.thesstransit.ui.item

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.drawable.BitmapDrawable
import android.util.TypedValue
import android.view.ViewGroup.LayoutParams
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.drawable.toDrawable
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.thesstransit.R
import com.example.thesstransit.ui.components.ScreenHeader
import com.example.thesstransit.ui.data.SavedLocations
import com.example.thesstransit.ui.viewModels.FavoritesViewModel
import com.example.thesstransit.ui.viewModels.LanguageViewModel
import com.example.thesstransit.ui.viewModels.RouteDetailsViewModel
import io.gitlab.mitsiosm.oseth.Oseth
import io.gitlab.mitsiosm.oseth.data.Route
import io.gitlab.mitsiosm.oseth.data.RouteId
import io.gitlab.mitsiosm.oseth.data.Stop
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

private fun formatDay(context: Context, day: LocalDate): String {
    return when(day.dayOfWeek) {
        DayOfWeek.MONDAY -> context.getString(R.string.day_mon)
        DayOfWeek.TUESDAY -> context.getString(R.string.day_tue)
        DayOfWeek.WEDNESDAY -> context.getString(R.string.day_wed)
        DayOfWeek.THURSDAY -> context.getString(R.string.day_thu)
        DayOfWeek.FRIDAY -> context.getString(R.string.day_fri)
        DayOfWeek.SATURDAY -> context.getString(R.string.day_sat)
        DayOfWeek.SUNDAY -> context.getString(R.string.day_sun)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RouteDetailsScreen(
    route: Route,
    onBackClick: () -> Unit,
    onStopClick: (Stop) -> Unit,
    viewModel: RouteDetailsViewModel = viewModel()
) {
    val context = LocalContext.current
    val api = remember(viewModel.currentLanguage) {
        Oseth(context, language = viewModel.currentLanguage)
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var expanded by remember { mutableStateOf(false) }

    val favoritesViewModel: FavoritesViewModel = viewModel()
    val favorites by favoritesViewModel.favorites.collectAsState()

    val languageViewModel: LanguageViewModel = viewModel()
    val language by languageViewModel.language.collectAsState()

    val directions = remember(route.id, language) {
        val tripsA = try {
            api.getTripsFromRoute(route.id).map { Pair(it, route.id) }
        } catch (e: Exception) {
            emptyList()
        }

        val tripsB = if (route.id.value.contains("_1_")) {
            try {
                val newRouteId = RouteId(route.id.value.replace("_1_", "_2_"))
                api.getTripsFromRoute(newRouteId).map { Pair(it, newRouteId) }
            } catch (e: Exception) {
                emptyList()
            }
        } else if (route.id.value.contains("_2_")) {
            try {
                val newRouteId = RouteId(route.id.value.replace("_2_", "_1_"))
                api.getTripsFromRoute(newRouteId).map { Pair(it, newRouteId) }
            } catch (e: Exception) {
                emptyList()
            }
        } else {
            emptyList()
        }

        (tripsA + tripsB).distinctBy { it.first.shapeId }
    }

    val selectedTrip = directions.firstOrNull {
        it.first.shapeId == viewModel.selectedShapeId.value
    } ?: directions.firstOrNull()

    val currentDirection = selectedTrip?.first?.headsign ?: stringResource(R.string.direction_select_default)

    LaunchedEffect(route) {
        viewModel.loadRoute(route)
    }

    LaunchedEffect(language) {
        viewModel.reloadCurrentRoute()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surface
                    )
                )
            )
    ) {
        Column {
            ScreenHeader(
                title = route.shortName,
                onBackClick = onBackClick
            )

            // Combined Hero Card for Route Info & Direction Picker
            Card(
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    Icons.Default.DirectionsBus,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = route.shortName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }

                        if (viewModel.stops.isNotEmpty()) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                            ) {
                                Text(
                                    text = "${viewModel.stops.size} στάσεις",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                        thickness = 1.dp
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    ExposedDropdownMenuBox(
                        expanded = expanded,
                        onExpandedChange = { expanded = !expanded },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.direction_select_default),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    letterSpacing = 0.5.sp
                                )

                                Spacer(modifier = Modifier.height(2.dp))

                                Text(
                                    text = currentDirection,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Icon(
                                imageVector = Icons.Default.SwapVert,
                                contentDescription = "Switch direction",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(start = 8.dp)
                                    .size(24.dp)
                            )
                        }

                        ExposedDropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false },
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                .clip(RoundedCornerShape(16.dp))
                        ) {
                            directions.forEach { direction ->
                                val isSelected = direction.first.shapeId == viewModel.selectedShapeId.value
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = direction.first.headsign,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(vertical = 4.dp)
                                        )
                                    },
                                    leadingIcon = {
                                        if (isSelected) {
                                            Icon(
                                                Icons.Default.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    },
                                    onClick = {
                                        viewModel.changeDirection(
                                            direction.first.shapeId,
                                            routeId = direction.second
                                        )
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Segmented Control Tabs
            Surface(
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val tabTitles = listOf(
                        Pair(stringResource(R.string.tab_stops), Icons.Default.Route),
                        Pair(stringResource(R.string.tab_schedules), Icons.Default.Schedule),
                        Pair(stringResource(R.string.tab_map), Icons.Default.Map)
                    )

                    tabTitles.forEachIndexed { index, pair ->
                        val selected = selectedTab == index
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { selectedTab = index },
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else androidx.compose.ui.graphics.Color.Transparent,
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = pair.second,
                                    contentDescription = pair.first,
                                    tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = pair.first,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            when (selectedTab) {
                0 -> {
                    if (viewModel.errorMessage.value != null) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                viewModel.errorMessage.value!!,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(24.dp)
                            )
                        }
                    } else {
                        StopsTab(viewModel, onStopClick)
                    }
                }
                1 -> {
                    if (viewModel.errorMessage.value != null) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                viewModel.errorMessage.value!!,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(24.dp)
                            )
                        }
                    } else {
                        TimetableTab(viewModel)
                    }
                }
                2 -> {
                    if (viewModel.errorMessage.value != null) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                viewModel.errorMessage.value!!,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(24.dp)
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(12.dp)
                                .clip(RoundedCornerShape(20.dp))
                        ) {
                            RouteMapTab(
                                vm = viewModel,
                                onStopClick = onStopClick
                            )
                        }
                    }
                }
            }
        }

        val isFav = favoritesViewModel.isFavorite(route.id.value, favorites)

        FloatingActionButton(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp),
            onClick = {
                favoritesViewModel.toggleFavorite(route.id.value)
            }
        ) {
            Icon(
                if (isFav)
                    Icons.Default.Favorite
                else
                    Icons.Default.FavoriteBorder,
                contentDescription = null
            )
        }
    }
}

@Composable
private fun StopsTab(
    vm: RouteDetailsViewModel,
    onStopClick: (Stop) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
    ) {
        itemsIndexed(vm.stops) { index, stop ->
            val isFirst = index == 0
            val isLast = index == vm.stops.lastIndex

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onStopClick(stop) }
                    .padding(vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(32.dp)
                        .height(56.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (!isFirst) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .fillMaxHeight(0.5f)
                                .align(Alignment.TopCenter)
                                .background(
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                                )
                        )
                    }

                    if (!isLast) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .fillMaxHeight(0.5f)
                                .align(Alignment.BottomCenter)
                                .background(
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                                )
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(if (isFirst || isLast) 14.dp else 10.dp)
                            .background(
                                color = if (isFirst || isLast) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                                shape = CircleShape
                            )
                    )

                    vm.vehiclePositions.forEach { position ->
                        val stopIndex = position.first
                        val progress = position.second

                        if (stopIndex == index) {
                            Surface(
                                modifier = Modifier
                                    .offset(y = (56.dp * progress) - 28.dp)
                                    .size(22.dp),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                shadowElevation = 4.dp
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.DirectionsBus,
                                        contentDescription = null,
                                        modifier = Modifier.size(12.dp),
                                        tint = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.5f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = stop.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(2.dp))

                            Text(
                                text = stringResource(R.string.stop_code_format, stop.id.value),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun bitmapIcon(
    context: Context,
    @DrawableRes id: Int,
    sizeDp: Int
): BitmapDrawable {
    val bmp = BitmapFactory.decodeResource(
        context.resources,
        id
    )

    val px = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        sizeDp.toFloat(),
        context.resources.displayMetrics
    ).toInt()

    val scaled = Bitmap.createScaledBitmap(
        bmp,
        px,
        px,
        true
    )

    return scaled.toDrawable(context.resources)
}

@Composable
private fun RouteMapTab(
    vm: RouteDetailsViewModel,
    onStopClick: (Stop) -> Unit
) {
    val context = LocalContext.current

    val savedLocations = remember {
        SavedLocations(context)
    }

    val polylineRef = remember {
        mutableStateOf<Polyline?>(null)
    }

    val mapView = remember {
        mutableStateOf<MapView?>(null)
    }

    val stopMarkers = remember {
        mutableListOf<Marker>()
    }

    val vehicleMarkers = remember {
        mutableMapOf<Int, Marker>()
    }

    val homeMarker = remember {
        mutableStateOf<Marker?>(null)
    }

    val workMarker = remember {
        mutableStateOf<Marker?>(null)
    }

    val mapReady = remember {
        mutableStateOf(false)
    }

    val selectedStop = remember {
        mutableStateOf<Stop?>(null)
    }

    val animatedProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(900),
        label = "route_progress"
    )

    val visiblePoints = vm.routePolyline.take(
        (vm.routePolyline.size * animatedProgress).toInt().coerceAtLeast(2)
    )

    val primaryColor = MaterialTheme.colorScheme.primary.toArgb()
    val surfaceColor = MaterialTheme.colorScheme.surface.toArgb()

    Box (
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(20.dp))
    ) {
        DisposableEffect(Unit) {
            onDispose {
                mapView.value?.onDetach()
                mapView.value = null
            }
        }

        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(20.dp)),
            factory = {
                Configuration.getInstance().userAgentValue =
                    "${context.packageName}/1.0 (ThessTransit)"

                Configuration.getInstance().load(
                    context,
                    context.getSharedPreferences(
                        "osmdroid",
                        Context.MODE_PRIVATE
                    )
                )

                Configuration.getInstance().tileDownloadThreads = 4
                Configuration.getInstance().tileFileSystemThreads = 4

                MapView(context).apply {
                    setTileSource(
                        XYTileSource(
                            "OSMFrance",
                            0, 19, 256, ".png",
                            arrayOf(
                                "https://a.tile.openstreetmap.fr/osmfr/",
                                "https://b.tile.openstreetmap.fr/osmfr/",
                                "https://c.tile.openstreetmap.fr/osmfr/"
                            )
                        )
                    )

                    setMultiTouchControls(true)

                    minZoomLevel = 7.0
                    maxZoomLevel = 24.0

                    setScrollableAreaLimitDouble(
                        BoundingBox(
                            41.9,
                            29.8,
                            34.5,
                            19.2
                        )
                    )

                    setBackgroundColor(
                        Color.TRANSPARENT
                    )

                    layoutParams =
                        LayoutParams(
                            LayoutParams.MATCH_PARENT,
                            LayoutParams.MATCH_PARENT
                        )

                    mapView.value = this
                    mapReady.value = true
                }
            }
        )

        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SmallFloatingActionButton(
                elevation = FloatingActionButtonDefaults.elevation(
                    defaultElevation = 8.dp
                ),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(18.dp),
                onClick = {
                    mapView.value?.controller?.animateTo(
                        BoundingBox.fromGeoPoints(
                            vm.stops.map {
                                GeoPoint(it.latitude, it.longitude)
                            }
                        ).centerWithDateLine
                    )
                    mapView.value?.controller?.setZoom(14.5)
                }
            ) {
                Icon(
                    imageVector = Icons.Default.Route,
                    contentDescription = null
                )
            }

            SmallFloatingActionButton(
                onClick = {
                    val points = vm.stops.map {
                        GeoPoint(it.latitude, it.longitude)
                    }

                    mapView.value?.zoomToBoundingBox(
                        BoundingBox.fromGeoPoints(points),
                        true,
                        220
                    )
                }
            ) {
                Icon(
                    imageVector = Icons.Default.CenterFocusStrong,
                    contentDescription = null
                )
            }
        }

        LaunchedEffect(vm.stops) {
            val map = mapView.value ?: return@LaunchedEffect

            stopMarkers.forEach {
                map.overlays.remove(it)
            }
            stopMarkers.clear()

            vm.stops.forEach { stop ->
                val marker = Marker(map).apply {
                    position = GeoPoint(
                        stop.latitude,
                        stop.longitude
                    )
                    title = stop.name
                    icon = bitmapIcon(
                        context,
                        R.drawable.bus_stop,
                        20
                    )
                    setAnchor(
                        Marker.ANCHOR_CENTER,
                        Marker.ANCHOR_CENTER
                    )

                    setOnMarkerClickListener { _, _ ->
                        selectedStop.value = stop
                        map.controller.animateTo(
                            GeoPoint(
                                stop.latitude,
                                stop.longitude
                            ),
                            17.5,
                            500L
                        )
                        true
                    }
                }
                stopMarkers.add(marker)
                map.overlays.add(marker)
            }
            map.invalidate()
        }

        LaunchedEffect(vm.routePolyline.size) {
            val map = mapView.value ?: return@LaunchedEffect

            polylineRef.value?.let {
                map.overlays.remove(it)
            }

            if (vm.routePolyline.isEmpty())
                return@LaunchedEffect

            val line = Polyline()

            line.setPoints(
                vm.routePolyline.map { 
                    GeoPoint(it.latitude, it.longitude) 
                }
            )

            line.outlinePaint.apply {
                strokeWidth = 10f
                color = primaryColor
                isAntiAlias = true
            }

            val outline = Polyline().apply {
                line.setPoints(
                    visiblePoints.map {
                        GeoPoint(it.latitude, it.longitude)
                    }
                )

                outlinePaint.apply {
                    strokeWidth = 16f
                    color = surfaceColor
                    alpha = 180
                    isAntiAlias = true
                }
            }

            map.overlays.add(outline)
            map.overlays.add(line)

            polylineRef.value = line
            map.invalidate()
        }

        LaunchedEffect(Unit) {
            val map = mapView.value ?: return@LaunchedEffect

            val homeData = savedLocations.home.first()
            val (homeTitle, homeLat, homeLon) = homeData

            if (homeTitle != null && homeLat != null && homeLon != null) {
                homeMarker.value?.let {
                    map.overlays.remove(it)
                }

                homeMarker.value = Marker(map).apply {
                    position = GeoPoint(homeLat, homeLon)
                    this.title = "Οικία\n$title"
                    icon = bitmapIcon(
                        context,
                        R.drawable.home,
                        28
                    )
                    setAnchor(
                        Marker.ANCHOR_CENTER,
                        Marker.ANCHOR_BOTTOM
                    )
                }
                map.overlays.add(homeMarker.value)
            }

            val workData = savedLocations.work.first()
            val (workTitle, workLat, workLon) = workData

            if (workTitle != null && workLat != null && workLon != null) {
                workMarker.value?.let {
                    map.overlays.remove(it)
                }

                workMarker.value = Marker(map).apply {
                    position = GeoPoint(workLat, workLon)
                    this.title = "Εργασία\n$workTitle"
                    icon = bitmapIcon(
                        context,
                        R.drawable.work,
                        28
                    )
                    setAnchor(
                        Marker.ANCHOR_CENTER,
                        Marker.ANCHOR_BOTTOM
                    )
                }
                map.overlays.add(workMarker.value)
            }
            map.invalidate()
        }

        LaunchedEffect(vm.stops.size) {
            val map = mapView.value ?: return@LaunchedEffect

            if (vm.stops.isEmpty())
                return@LaunchedEffect

            val points = vm.stops.map {
                GeoPoint(it.latitude, it.longitude)
            }

            map.zoomToBoundingBox(
                BoundingBox.fromGeoPoints(points),
                true,
                250
            )
        }

        LaunchedEffect(mapReady.value) {
            if (!mapReady.value)
                return@LaunchedEffect

            snapshotFlow {
                vm.vehicles.toList()
            }
                .collectLatest { vehicles ->
                    val map = mapView.value ?: return@collectLatest

                    vehicles.forEachIndexed { index, vehicle ->
                        val marker = vehicleMarkers[index]

                        if (marker == null) {
                            val newMarker = Marker(map).apply {
                                position = GeoPoint(
                                    vehicle.latitude,
                                    vehicle.longitude
                                )
                                title = "Λεωφορείο"
                                icon = bitmapIcon(
                                    context,
                                    R.drawable.bus,
                                    18
                                )
                                setAnchor(
                                    Marker.ANCHOR_CENTER,
                                    Marker.ANCHOR_CENTER
                                )
                            }
                            vehicleMarkers[index] = newMarker
                            map.overlays.add(newMarker)
                        } else {
                            animateMarker(
                                marker,
                                GeoPoint(
                                    vehicle.latitude,
                                    vehicle.longitude
                                )
                            )
                        }
                    }

                    vehicleMarkers.keys
                        .filter { it >= vehicles.size }
                        .forEach { key ->
                            vehicleMarkers[key]?.let { marker ->
                                map.overlays.remove(marker)
                            }
                            vehicleMarkers.remove(key)
                        }
                    map.invalidate()
                }
        }

        AnimatedVisibility(
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
            visible = selectedStop.value != null
        ){
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        MaterialTheme.colorScheme.scrim.copy(alpha = 0.12f)
                    )
                    .clickable {
                        selectedStop.value = null
                    }
            )
        }

        AnimatedVisibility(
            visible = selectedStop.value != null,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp)
        ) {
            Card(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth(0.92f)
                    .clickable {
                        selectedStop.value?.let(onStopClick)
                    },
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ),
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)
                ),
                elevation = CardDefaults.cardElevation(
                    defaultElevation = 10.dp
                )
            ) {
                Row(
                    modifier = Modifier.padding(
                        horizontal = 18.dp,
                        vertical = 16.dp
                    ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary.copy(0.12f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            modifier = Modifier.padding(10.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = selectedStop.value!!.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "Κωδικός ${selectedStop.value!!.id.value}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "Πατήστε για λεπτομέρειες στάσης",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    FilledTonalButton(
                        onClick = { selectedStop.value?.let(onStopClick) }
                    ) {
                        Text("Άνοιγμα")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalTime::class)
@Composable
private fun TimetableTab(
    vm: RouteDetailsViewModel
){
    val context = LocalContext.current
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.padding(
            horizontal = 16.dp,
            vertical = 14.dp
        )
    ){
        items(vm.weekDays) { day ->
            FilterChip(
                modifier = Modifier.height(38.dp),
                shape = RoundedCornerShape(18.dp),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                selected = day == vm.selectedDate,
                onClick = {
                    val shapeId = vm.selectedShapeId.value
                    val route = vm.route.value

                    if (shapeId != null && route != null) {
                        vm.loadShape(
                            vm.selectedRouteId.value!!,
                            day
                        )
                    }
                },
                label = {
                    Text(
                        if (day == vm.weekDays.first())
                            stringResource(R.string.chip_today)
                        else
                            formatDay(context, day)
                    )
                }
            )
        }
    }

    val listState = rememberLazyListState()

    val nowDateTime = Clock.System.now()
        .toLocalDateTime(TimeZone.currentSystemDefault())

    val now = nowDateTime.time
    val today = nowDateTime.date

    val viewingToday = vm.selectedDate == today

    val filteredDepartures = remember(vm.departures.size, vm.selectedShapeId.value) {
        vm.departures
            .filter { departure ->
                val shape = vm.tripShapes[departure.tripId]
                shape == null || shape == vm.selectedShapeId.value
            }
            .distinctBy { it.time }
            .sortedBy {
                if (it.time.hour == 0 && it.time.minute <= 30)
                    24 * 60 + it.time.minute
                else
                    it.time.hour * 60 + it.time.minute
            }
    }

    val nextTripIndex =
        if (!viewingToday) {
            -1
        } else {
            filteredDepartures.indexOfFirst { departure ->
                val effectiveMinutes =
                    if (departure.time.hour == 0 && departure.time.minute <= 30)
                        24 * 60 + departure.time.hour * 60 + departure.time.minute
                    else
                        departure.time.hour * 60 + departure.time.minute

                val nowMinutes =
                    if (now.hour == 0 && now.minute <= 30)
                        24 * 60 + now.hour * 60 + now.minute
                    else
                        now.hour * 60 + now.minute

                effectiveMinutes > nowMinutes
            }
        }

    LaunchedEffect(filteredDepartures.size) {
        if (nextTripIndex > 0) {
            listState.scrollToItem(
                nextTripIndex
            )
        }
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(
            horizontal = 16.dp,
            vertical = 8.dp
        ),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ){
        itemsIndexed(filteredDepartures) { index, departure ->
            val departed =
                if (!viewingToday) {
                    false
                } else {
                    val tripMinutes =
                        if (departure.time.hour == 0 && departure.time.minute <= 30)
                            24 * 60 + departure.time.hour * 60 + departure.time.minute
                        else
                            departure.time.hour * 60 + departure.time.minute

                    val nowMinutes =
                        if (now.hour == 0 && now.minute <= 30)
                            24 * 60 + now.hour * 60 + now.minute
                        else
                            now.hour * 60 + now.minute

                    tripMinutes < nowMinutes
                }

            TimetableDepartureItem(
                time = departure.time.toString().substring(0,5),
                destination = vm.tripHeadsigns[departure.tripId] ?: "",
                isNext = index == nextTripIndex,
                departed = departed
            )
        }
    }
}

@Composable
fun TimetableDepartureItem(
    time: String,
    destination: String,
    isNext: Boolean,
    departed: Boolean
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (departed) 0.45f else 1f),
        shape = RoundedCornerShape(18.dp),
        color =
            if (isNext)
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
            else
                MaterialTheme.colorScheme.surfaceContainer,
        border =
            if (isNext)
                BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                )
            else
                null
    ) {
        Row(
            modifier = Modifier
                .padding(
                    horizontal = 16.dp,
                    vertical = 12.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(64.dp)
            ) {
                Text(
                    text = time,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (isNext) {
                    Text(
                        text = "Επόμενο",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(42.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = destination,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )

                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = stringResource(R.string.arrival_label_prefix),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun animateMarker(
    marker: Marker,
    target: GeoPoint
) {
    val start = marker.position

    ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 1000
        addUpdateListener {
            val t = it.animatedFraction
            marker.position = GeoPoint(
                start.latitude + (target.latitude - start.latitude) * t,
                start.longitude + (target.longitude - start.longitude) * t
            )
        }
        start()
    }
}

package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppConstants
import com.example.data.CarFilter
import com.example.data.CarListing
import com.example.data.SortOption
import com.example.data.UiState
import com.example.ui.components.CarListingCard
import com.example.ui.components.EmptyMarketplaceState
import com.example.ui.components.MashinaBrandMark

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    carsState: UiState<List<CarListing>>,
    filter: CarFilter,
    favoriteIds: Set<String>,
    currentUserId: String,
    onUpdateFilter: ((CarFilter) -> CarFilter) -> Unit,
    onResetFilters: () -> Unit,
    onCarClick: (CarListing) -> Unit,
    onToggleFavorite: (CarListing) -> Unit,
    onAddCarClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showCityMenu by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Sticky Mashina KG Top Header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MashinaBrandMark()
                    Box {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { showCityMenu = true }
                                .testTag("city_picker_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Filled.LocationOn,
                                    contentDescription = "Шаар",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (filter.city == "Бардык шаарлар") "Бүт КР" else filter.city,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                        DropdownMenu(expanded = showCityMenu, onDismissRequest = { showCityMenu = false }) {
                            AppConstants.CITIES.forEach { city ->
                                DropdownMenuItem(
                                    text = { Text(city) },
                                    onClick = {
                                        onUpdateFilter { it.copy(city = city) }
                                        showCityMenu = false
                                    },
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = filter.searchQuery,
                        onValueChange = { q -> onUpdateFilter { it.copy(searchQuery = q) } },
                        placeholder = { Text("Марка, модель же шаар...", style = MaterialTheme.typography.bodyMedium) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Издөө") },
                        trailingIcon = {
                            if (filter.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onUpdateFilter { it.copy(searchQuery = "") } }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Тазалоо")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            focusedContainerColor = MaterialTheme.colorScheme.background,
                            unfocusedContainerColor = MaterialTheme.colorScheme.background,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("search_input"),
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (filter.activeCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.size(52.dp),
                    ) {
                        IconButton(
                            onClick = { showFilterSheet = true },
                            modifier = Modifier.testTag("open_filters_button"),
                        ) {
                            BadgedBox(
                                badge = {
                                    if (filter.activeCount > 0) {
                                        Badge(containerColor = Color.White, contentColor = MaterialTheme.colorScheme.primary) {
                                            Text(filter.activeCount.toString())
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    Icons.Filled.Tune,
                                    contentDescription = "Чыпка",
                                    tint = if (filter.activeCount > 0) Color.White else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Hero Banner
            item {
                HeroBanner(onAddCarClick = onAddCarClick)
            }

            // Quick Brand Chips
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(AppConstants.POPULAR_BRANDS) { brand ->
                        val selected = filter.brand == brand
                        FilterChip(
                            selected = selected,
                            onClick = { onUpdateFilter { it.copy(brand = brand) } },
                            label = { Text(brand, style = MaterialTheme.typography.labelMedium) },
                            shape = RoundedCornerShape(10.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White,
                            ),
                        )
                    }
                }
            }

            // Body-Type Editorial Cards
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    BodyTypeQuickCard(
                        title = "Седан",
                        imageRes = R.drawable.img_category_sedan,
                        selected = filter.bodyType == "Седан",
                        onClick = {
                            onUpdateFilter { it.copy(bodyType = if (it.bodyType == "Седан") null else "Седан") }
                        },
                        modifier = Modifier.weight(1f),
                    )
                    BodyTypeQuickCard(
                        title = "Жол тандабас",
                        imageRes = R.drawable.img_category_suv,
                        selected = filter.bodyType == "Жол тандабас",
                        onClick = {
                            onUpdateFilter { it.copy(bodyType = if (it.bodyType == "Жол тандабас") null else "Жол тандабас") }
                        },
                        modifier = Modifier.weight(1f),
                    )
                    BodyTypeQuickCard(
                        title = "Электро",
                        imageRes = R.drawable.img_category_ev,
                        selected = filter.bodyType == "Электро",
                        onClick = {
                            onUpdateFilter { it.copy(bodyType = if (it.bodyType == "Электро") null else "Электро") }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Feed Count & Sort Row
            item {
                val countText = when (carsState) {
                    is UiState.Success -> "${carsState.data.size} жарыя табылды"
                    else -> "Жарыялар"
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = countText,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    if (filter.activeCount > 0 || filter.searchQuery.isNotBlank()) {
                        TextButton(onClick = onResetFilters) {
                            Text("Чыпканы тазалоо", color = MaterialTheme.colorScheme.primary)
                        }
                    } else {
                        Text(
                            text = filter.sortOption.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showFilterSheet = true }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            // Listings Feed
            when (carsState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        EmptyMarketplaceState(
                            title = "Жүктөөдө ката кетти",
                            subtitle = carsState.message,
                        )
                    }
                }
                is UiState.Success -> {
                    if (carsState.data.isEmpty()) {
                        item {
                            EmptyMarketplaceState(
                                title = if (filter.activeCount > 0 || filter.searchQuery.isNotBlank()) {
                                    "Мындай унаа табылган жок"
                                } else {
                                    "Базарда азырынча жарыя жок"
                                },
                                subtitle = if (filter.activeCount > 0 || filter.searchQuery.isNotBlank()) {
                                    "Чыпкаларды өзгөртүп же тазалап кайра издеп көрүңүз."
                                } else {
                                    "Биринчи жарыяны Cloudinary сүрөттөрү менен кошуп, сатууну баштаңыз!"
                                },
                                actionLabel = if (filter.activeCount > 0) "Чыпканы тазалоо" else "Жарыя кошуу",
                                onAction = if (filter.activeCount > 0) onResetFilters else onAddCarClick,
                            )
                        }
                    } else {
                        items(carsState.data, key = { it.id }) { car ->
                            CarListingCard(
                                car = car,
                                isFavorite = favoriteIds.contains(car.id),
                                ownerBadge = car.userId == currentUserId,
                                onClick = { onCarClick(car) },
                                onToggleFavorite = { onToggleFavorite(car) },
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        FilterBottomSheet(
            filter = filter,
            onDismiss = { showFilterSheet = false },
            onApply = { updated ->
                onUpdateFilter { updated }
                showFilterSheet = false
            },
            onReset = {
                onResetFilters()
                showFilterSheet = false
            },
        )
    }
}

@Composable
private fun HeroBanner(onAddCarClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .height(152.dp)
            .clip(RoundedCornerShape(20.dp)),
    ) {
        Image(
            painter = painterResource(R.drawable.img_hero_mashina),
            contentDescription = "Mashina KG баннер",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF0F172A).copy(alpha = 0.85f), Color.Black.copy(alpha = 0.25f))
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = "Унааңызды тез сатыңыз",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Cloudinary сүрөт • Finik QR VIP",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f),
                )
            }
            Button(
                onClick = onAddCarClick,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier.height(48.dp).testTag("hero_add_car_button"),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Жарыя кошуу", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun BodyTypeQuickCard(
    title: String,
    imageRes: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .height(82.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Box {
            Image(
                painter = painterResource(imageRes),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))))
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterBottomSheet(
    filter: CarFilter,
    onDismiss: () -> Unit,
    onApply: (CarFilter) -> Unit,
    onReset: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var local by remember(filter) { mutableStateOf(filter) }
    var minPriceText by remember(filter) { mutableStateOf(filter.minPriceUsd?.toString().orEmpty()) }
    var maxPriceText by remember(filter) { mutableStateOf(filter.maxPriceUsd?.toString().orEmpty()) }
    var minYearText by remember(filter) { mutableStateOf(filter.minYear?.toString().orEmpty()) }
    var maxYearText by remember(filter) { mutableStateOf(filter.maxYear?.toString().orEmpty()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Кеңейтилген чыпка", style = MaterialTheme.typography.headlineSmall)
                TextButton(onClick = onReset) { Text("Тазалоо") }
            }

            Text("Иреттөө", style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SortOption.entries) { opt ->
                    FilterChip(
                        selected = local.sortOption == opt,
                        onClick = { local = local.copy(sortOption = opt) },
                        label = { Text(opt.label) },
                    )
                }
            }

            Text("Баасы (USD $)", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = minPriceText,
                    onValueChange = { minPriceText = it.filter(Char::isDigit) },
                    label = { Text("Баштап") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = maxPriceText,
                    onValueChange = { maxPriceText = it.filter(Char::isDigit) },
                    label = { Text("Чейин") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            Text("Чыккан жылы", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = minYearText,
                    onValueChange = { minYearText = it.filter(Char::isDigit).take(4) },
                    label = { Text("Мисалы 2015") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = maxYearText,
                    onValueChange = { maxYearText = it.filter(Char::isDigit).take(4) },
                    label = { Text("Мисалы 2025") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            Text("Күйүүчү май", style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AppConstants.FUEL_TYPES) { fuel ->
                    FilterChip(
                        selected = local.fuelType == fuel,
                        onClick = { local = local.copy(fuelType = if (local.fuelType == fuel) null else fuel) },
                        label = { Text(fuel) },
                    )
                }
            }

            Text("Коробка", style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AppConstants.TRANSMISSIONS) { tr ->
                    FilterChip(
                        selected = local.transmission == tr,
                        onClick = { local = local.copy(transmission = if (local.transmission == tr) null else tr) },
                        label = { Text(tr) },
                    )
                }
            }

            Text("Руль", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppConstants.STEERING_WHEELS.forEach { st ->
                    FilterChip(
                        selected = local.steeringWheel == st,
                        onClick = { local = local.copy(steeringWheel = if (local.steeringWheel == st) null else st) },
                        label = { Text(st) },
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { local = local.copy(customsOnly = !local.customsOnly) },
            ) {
                Checkbox(
                    checked = local.customsOnly,
                    onCheckedChange = { local = local.copy(customsOnly = it) },
                )
                Text("Бажыдан өткөндөр гана", style = MaterialTheme.typography.bodyLarge)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text("Жабуу")
                }
                Button(
                    onClick = {
                        onApply(
                            local.copy(
                                minPriceUsd = minPriceText.toLongOrNull(),
                                maxPriceUsd = maxPriceText.toLongOrNull(),
                                minYear = minYearText.toLongOrNull(),
                                maxYear = maxYearText.toLongOrNull(),
                            )
                        )
                    },
                    modifier = Modifier.weight(1f).height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text("Колдонуу")
                }
            }
        }
    }
}

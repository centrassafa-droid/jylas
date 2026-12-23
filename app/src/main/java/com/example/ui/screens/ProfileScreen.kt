package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.CarListing
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.CarListingCard
import com.example.ui.components.EmptyMarketplaceState
import com.example.ui.components.ServiceStatusRow
import com.example.ui.theme.FinikBlue

@Composable
fun ProfileScreen(
    userProfile: UserProfile?,
    authDisplayName: String,
    authEmail: String?,
    authPhotoUrl: String?,
    myCarsState: UiState<List<CarListing>>,
    favoriteIds: Set<String>,
    isCloudinaryConfigured: Boolean,
    isFinikConfigured: Boolean,
    onSaveProfile: (displayName: String, phone: String, city: String) -> Unit,
    onCarClick: (CarListing) -> Unit,
    onToggleFavorite: (CarListing) -> Unit,
    onBoostCar: (CarListing) -> Unit,
    onAddCarClick: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var nameInput by remember(userProfile, authDisplayName) {
        mutableStateOf(userProfile?.displayName?.ifBlank { authDisplayName } ?: authDisplayName)
    }
    var phoneInput by remember(userProfile) { mutableStateOf(userProfile?.phone.orEmpty()) }
    var cityInput by remember(userProfile) { mutableStateOf(userProfile?.city ?: "Бишкек") }
    var showEditProfile by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Кабинет", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(48.dp).testTag("sign_out_button"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Чыгуу")
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // User Profile Card
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (!authPhotoUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = authPhotoUrl,
                                    contentDescription = "Аватар",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(56.dp).clip(CircleShape),
                                )
                            } else {
                                Surface(
                                    modifier = Modifier.size(56.dp),
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Filled.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(nameInput.ifBlank { "Колдонуучу" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                if (!authEmail.isNullOrBlank()) {
                                    Text(authEmail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    "${cityInput.ifBlank { "Бишкек" }}${if (phoneInput.isNotBlank()) " • $phoneInput" else ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        if (showEditProfile) {
                            OutlinedTextField(
                                value = nameInput,
                                onValueChange = { nameInput = it.take(80) },
                                label = { Text("Аты-жөнү") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = phoneInput,
                                onValueChange = { phoneInput = it.take(30) },
                                label = { Text("Телефон") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = cityInput,
                                onValueChange = { cityInput = it.take(50) },
                                label = { Text("Шаар") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { showEditProfile = false }, modifier = Modifier.weight(1f).height(48.dp)) {
                                    Text("Жабуу")
                                }
                                Button(
                                    onClick = {
                                        onSaveProfile(nameInput, phoneInput, cityInput)
                                        showEditProfile = false
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp),
                                ) {
                                    Text("Сактоо")
                                }
                            }
                        } else {
                            OutlinedButton(
                                onClick = { showEditProfile = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                            ) {
                                Text("Профилди оңдоо")
                            }
                        }
                    }
                }
            }

            // Integration Status Cards
            item {
                Text("Туташкан сервистер", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ServiceStatusRow(
                        title = "Firebase Firestore & Auth",
                        subtitle = "Булут базасы жана Google кирүү",
                        isConnected = true,
                        statusLabel = "КОШУЛГАН",
                    )
                    ServiceStatusRow(
                        title = "Cloudinary Media",
                        subtitle = if (isCloudinaryConfigured) "Түз сүрөт жүктөө активдүү" else "AI Studio Secrets панелинен кошуңуз",
                        isConnected = isCloudinaryConfigured,
                        statusLabel = if (isCloudinaryConfigured) "ДАЯР" else "SECRETS",
                    )
                    ServiceStatusRow(
                        title = "Finik Acquiring (finik.kg)",
                        subtitle = if (isFinikConfigured) "Live API төлөм активдүү" else "Тесттик Sandbox режими",
                        isConnected = isFinikConfigured,
                        statusLabel = if (isFinikConfigured) "LIVE" else "SANDBOX",
                    )
                }
            }

            // Seller's Own Listings
            item {
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Менин жарыяларым", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    val count = (myCarsState as? UiState.Success)?.data?.size ?: 0
                    Text("$count даана", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            when (myCarsState) {
                is UiState.Loading -> item {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
                is UiState.Error -> item {
                    EmptyMarketplaceState(title = "Ката", subtitle = myCarsState.message)
                }
                is UiState.Success -> {
                    if (myCarsState.data.isEmpty()) {
                        item {
                            EmptyMarketplaceState(
                                title = "Сизде азырынча жарыя жок",
                                subtitle = "Биринчи унааңызды кошуп, Finik менен алдыга чыгарыңыз.",
                                actionLabel = "Жарыя кошуу",
                                onAction = onAddCarClick,
                                icon = Icons.Filled.DirectionsCar,
                            )
                        }
                    } else {
                        items(myCarsState.data, key = { it.id }) { car ->
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                CarListingCard(
                                    car = car,
                                    isFavorite = favoriteIds.contains(car.id),
                                    ownerBadge = true,
                                    onClick = { onCarClick(car) },
                                    onToggleFavorite = { onToggleFavorite(car) },
                                )
                                Button(
                                    onClick = { onBoostCar(car) },
                                    colors = ButtonDefaults.buttonColors(containerColor = FinikBlue),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                ) {
                                    Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Finik менен алдыга чыгаруу")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

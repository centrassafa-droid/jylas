package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.AppConstants
import com.example.data.CarListing
import com.example.data.UserProfile
import com.example.ui.components.PrimaryLoadingButton
import com.example.ui.theme.CloudinaryIndigo
import com.example.ui.theme.CloudinaryIndigoSoft
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.VerifiedEmeraldSoft

@Composable
fun PostCarScreen(
    editingCar: CarListing?,
    userProfile: UserProfile?,
    fallbackSellerName: String,
    isCloudinaryConfigured: Boolean,
    isUploadingPhotos: Boolean,
    isSubmitting: Boolean,
    onUploadPhotos: (List<android.net.Uri>, onDone: (List<String>, List<String>) -> Unit) -> Unit,
    onSubmit: (CarListing, editingCarId: String?) -> Unit,
    onCancelEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val brandOptions = remember { AppConstants.POPULAR_BRANDS.filter { it != "Бардыгы" } }
    val cityOptions = remember { AppConstants.CITIES.filter { it != "Бардык шаарлар" } }

    var brand by remember(editingCar) { mutableStateOf(editingCar?.brand ?: "Toyota") }
    var model by remember(editingCar) { mutableStateOf(editingCar?.model.orEmpty()) }
    var yearText by remember(editingCar) { mutableStateOf(editingCar?.year?.toString() ?: "2020") }
    var priceText by remember(editingCar) { mutableStateOf(editingCar?.priceUsd?.toString().orEmpty()) }
    var mileageText by remember(editingCar) { mutableStateOf(editingCar?.mileageKm?.toString() ?: "0") }
    var engineText by remember(editingCar) { mutableStateOf(editingCar?.engineVolume?.toString() ?: "2.0") }
    var fuelType by remember(editingCar) { mutableStateOf(editingCar?.fuelType ?: "Бензин") }
    var transmission by remember(editingCar) { mutableStateOf(editingCar?.transmission ?: "Автомат") }
    var bodyType by remember(editingCar) { mutableStateOf(editingCar?.bodyType ?: "Седан") }
    var driveType by remember(editingCar) { mutableStateOf(editingCar?.driveType ?: "Алдыңкы") }
    var steeringWheel by remember(editingCar) { mutableStateOf(editingCar?.steeringWheel ?: "Сол руль") }
    var color by remember(editingCar) { mutableStateOf(editingCar?.color ?: "Ак") }
    var city by remember(editingCar) { mutableStateOf(editingCar?.city ?: userProfile?.city ?: "Бишкек") }
    var description by remember(editingCar) { mutableStateOf(editingCar?.description.orEmpty()) }
    var sellerName by remember(editingCar, userProfile) {
        mutableStateOf(editingCar?.sellerName ?: userProfile?.displayName ?: fallbackSellerName)
    }
    var contactPhone by remember(editingCar, userProfile) {
        mutableStateOf(editingCar?.contactPhone ?: userProfile?.phone.orEmpty())
    }
    var customsCleared by remember(editingCar) { mutableStateOf(editingCar?.customsCleared ?: true) }
    var negotiable by remember(editingCar) { mutableStateOf(editingCar?.negotiable ?: true) }

    val photoUrls = remember(editingCar) {
        mutableStateListOf<String>().apply { addAll(editingCar?.photoUrls.orEmpty()) }
    }
    val publicIds = remember(editingCar) {
        mutableStateListOf<String>().apply { addAll(editingCar?.cloudinaryPublicIds.orEmpty()) }
    }
    var manualUrlInput by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    // Zero-permission Android Photo Picker (Play Policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 6)
    ) { uris ->
        if (uris.isNotEmpty()) {
            val remaining = (6 - photoUrls.size).coerceAtLeast(0)
            if (remaining > 0) {
                onUploadPhotos(uris.take(remaining)) { newUrls, newIds ->
                    photoUrls.addAll(newUrls.take(6 - photoUrls.size))
                    publicIds.addAll(newIds.take(6 - publicIds.size))
                }
            }
        }
    }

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
                Text(
                    if (editingCar == null) "Жаңы жарыя кошуу" else "Жарыяны оңдоо",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                if (editingCar != null) {
                    IconButton(onClick = onCancelEdit) {
                        Icon(Icons.Filled.Close, contentDescription = "Жокко чыгаруу")
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.CenterHorizontally)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Cloudinary Photo Upload Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.CloudUpload, contentDescription = null, tint = CloudinaryIndigo, modifier = Modifier.size(20.dp))
                            Text("Сүрөттөр (${photoUrls.size}/6)", style = MaterialTheme.typography.titleSmall)
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isCloudinaryConfigured) VerifiedEmeraldSoft else CloudinaryIndigoSoft,
                        ) {
                            Text(
                                if (isCloudinaryConfigured) "Cloudinary даяр" else "Secrets керек",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isCloudinaryConfigured) VerifiedEmerald else CloudinaryIndigo,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }

                    if (!isCloudinaryConfigured) {
                        Text(
                            "Сүрөттөрдү түз Cloudinary булутуна жүктөө үчүн AI Studio Secrets панелине CLOUDINARY_CLOUD_NAME жана CLOUDINARY_UPLOAD_PRESET кошуңуз. Же даяр https:// сүрөт шилтемесин төмөнгө чаптасаңыз болот.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    if (photoUrls.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(photoUrls.toList()) { url ->
                                Box(modifier = Modifier.size(92.dp)) {
                                    AsyncImage(
                                        model = url,
                                        contentDescription = "Унаа сүрөтү",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(12.dp)),
                                    )
                                    IconButton(
                                        onClick = {
                                            val idx = photoUrls.indexOf(url)
                                            if (idx >= 0) {
                                                photoUrls.removeAt(idx)
                                                if (idx < publicIds.size) publicIds.removeAt(idx)
                                            }
                                        },
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .background(Color.Black.copy(alpha = 0.55f), CircleShape),
                                    ) {
                                        Icon(Icons.Filled.Close, contentDescription = "Өчүрүү", tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isUploadingPhotos && photoUrls.size < 6,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("pick_photo_button"),
                    ) {
                        if (isUploadingPhotos) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Cloudinary'ге жүктөлүүдө...")
                        } else {
                            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Галереядан сүрөт тандоо (Cloudinary)")
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = manualUrlInput,
                            onValueChange = { manualUrlInput = it },
                            placeholder = { Text("https://... сүрөт шилтемеси", style = MaterialTheme.typography.bodySmall) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedButton(
                            onClick = {
                                val trimmed = manualUrlInput.trim()
                                if (trimmed.startsWith("https://") && photoUrls.size < 6) {
                                    photoUrls.add(trimmed)
                                    manualUrlInput = ""
                                } else {
                                    validationError = "Шилтеме https:// менен башталышы керек."
                                }
                            },
                            modifier = Modifier.height(52.dp),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text("Кошуу")
                        }
                    }
                }
            }

            // Main Vehicle Fields
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Негизги маалымат", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                    DropdownSelectorField("Марка", brand, brandOptions) { brand = it }
                    OutlinedTextField(
                        value = model,
                        onValueChange = { model = it },
                        label = { Text("Модели (мисалы: Camry 70)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("post_model_input"),
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = yearText,
                            onValueChange = { yearText = it.filter(Char::isDigit).take(4) },
                            label = { Text("Жылы") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("post_year_input"),
                        )
                        OutlinedTextField(
                            value = priceText,
                            onValueChange = { priceText = it.filter(Char::isDigit) },
                            label = { Text("Баасы (USD $)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("post_price_input"),
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = mileageText,
                            onValueChange = { mileageText = it.filter(Char::isDigit) },
                            label = { Text("Пробег (км)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = engineText,
                            onValueChange = { engineText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Көлөм (л)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    DropdownSelectorField("Күйүүчү май", fuelType, AppConstants.FUEL_TYPES) { fuelType = it }
                    DropdownSelectorField("Коробка", transmission, AppConstants.TRANSMISSIONS) { transmission = it }
                    DropdownSelectorField("Кузов түрү", bodyType, AppConstants.BODY_TYPES) { bodyType = it }
                    DropdownSelectorField("Тартуучу", driveType, AppConstants.DRIVE_TYPES) { driveType = it }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppConstants.STEERING_WHEELS.forEach { st ->
                            FilterChip(
                                selected = steeringWheel == st,
                                onClick = { steeringWheel = st },
                                label = { Text(st) },
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.weight(1f)) {
                            DropdownSelectorField("Түсү", color, AppConstants.COLORS) { color = it }
                        }
                        Box(Modifier.weight(1f)) {
                            DropdownSelectorField("Шаар", city, cityOptions) { city = it }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = customsCleared, onCheckedChange = { customsCleared = it })
                        Text("Бажыдан өткөн", style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.width(12.dp))
                        Checkbox(checked = negotiable, onCheckedChange = { negotiable = it })
                        Text("Соодалашуу бар", style = MaterialTheme.typography.bodyMedium)
                    }

                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it.take(1500) },
                        label = { Text("Сүрөттөмө") },
                        placeholder = { Text("Абалы, боёк, алмашуу, кошумча маалымат...") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth().testTag("post_description_input"),
                    )
                }
            }

            // Seller Contact Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Байланыш маалыматы", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = sellerName,
                        onValueChange = { sellerName = it.take(80) },
                        label = { Text("Атыңыз") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = contactPhone,
                        onValueChange = { contactPhone = it.take(30) },
                        label = { Text("Жарыяда көрсөтүлүүчү телефон") },
                        placeholder = { Text("+996 700 123 456") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("post_phone_input"),
                    )
                }
            }

            if (validationError != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        validationError.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            PrimaryLoadingButton(
                text = if (editingCar == null) "Жарыяны жарыялоо" else "Өзгөртүүлөрдү сактоо",
                isLoading = isSubmitting,
                onClick = {
                    val yearVal = yearText.toLongOrNull()
                    val priceVal = priceText.toLongOrNull()
                    val mileageVal = mileageText.toLongOrNull() ?: 0L
                    val engineVal = if (fuelType == "Электро") 0.0 else (engineText.toDoubleOrNull() ?: 2.0)

                    when {
                        model.trim().isEmpty() -> validationError = "Унаанын моделин жазыңыз."
                        yearVal == null || yearVal !in 1950..2027 -> validationError = "Жылы 1950–2027 аралыгында болушу керек."
                        priceVal == null || priceVal !in 1..10_000_000 -> validationError = "Баасын туура жазыңыз (USD)."
                        else -> {
                            validationError = null
                            val listing = CarListing(
                                brand = brand,
                                model = model.trim(),
                                year = yearVal,
                                priceUsd = priceVal,
                                mileageKm = mileageVal.coerceIn(0, 5_000_000),
                                engineVolume = engineVal.coerceIn(0.0, 12.0),
                                fuelType = fuelType,
                                transmission = transmission,
                                bodyType = bodyType,
                                driveType = driveType,
                                steeringWheel = steeringWheel,
                                color = color,
                                city = city,
                                description = description.trim(),
                                sellerName = sellerName.trim().ifBlank { "Сатуучу" },
                                contactPhone = contactPhone.trim(),
                                photoUrls = photoUrls.toList(),
                                cloudinaryPublicIds = publicIds.toList(),
                                customsCleared = customsCleared,
                                negotiable = negotiable,
                            )
                            onSubmit(listing, editingCar?.id)
                        }
                    }
                },
                testTag = "submit_car_button",
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun DropdownSelectorField(
    label: String,
    value: String,
    options: List<String>,
    onSelect: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = true },
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable { expanded = true }
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    },
                )
            }
        }
    }
}

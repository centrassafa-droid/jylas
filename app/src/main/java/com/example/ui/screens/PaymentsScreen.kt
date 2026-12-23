package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppConstants
import com.example.data.CarListing
import com.example.data.FinikPaymentService
import com.example.data.PaymentOrder
import com.example.data.PromotionPlan
import com.example.data.UiState
import com.example.ui.components.EmptyMarketplaceState
import com.example.ui.components.PrimaryLoadingButton
import com.example.ui.components.PromotionBadge
import com.example.ui.theme.FinikBlue
import com.example.ui.theme.FinikBlueSoft
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.VerifiedEmeraldSoft
import com.example.ui.theme.VipAmberDark
import com.example.ui.theme.VipAmberSoft

@Composable
fun PaymentsScreen(
    myCarsState: UiState<List<CarListing>>,
    paymentsState: UiState<List<PaymentOrder>>,
    preselectedCarId: String?,
    isFinikConfigured: Boolean,
    isProcessing: Boolean,
    onCreatePayment: (CarListing, PromotionPlan, cardType: String) -> Unit,
    onConfirmSandbox: (PaymentOrder) -> Unit,
    onCancelPayment: (String) -> Unit,
    onAddCarClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val myCars = (myCarsState as? UiState.Success)?.data.orEmpty()
    var selectedCarId by remember(preselectedCarId, myCars) {
        mutableStateOf(
            preselectedCarId?.takeIf { id -> myCars.any { it.id == id } }
                ?: myCars.firstOrNull()?.id
        )
    }
    var selectedPlan by remember { mutableStateOf(AppConstants.PROMOTION_PLANS.first()) }
    var cardType by remember { mutableStateOf("FINIK_QR") }

    LaunchedEffect(preselectedCarId) {
        if (preselectedCarId != null) {
            selectedCarId = preselectedCarId
        }
    }

    val selectedCar = myCars.firstOrNull { it.id == selectedCarId }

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
                Text("Finik Төлөмдөр", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                TextButton(
                    onClick = {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(FinikPaymentService.FINIK_PORTAL_URL)))
                    }
                ) {
                    Text("finik.kg", color = FinikBlue)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = FinikBlue, modifier = Modifier.size(16.dp))
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Finik Brand Header Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Brush.linearGradient(listOf(FinikBlue, Color(0xFF0F2B7B))))
                        .padding(18.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("FINIK PAY", style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.ExtraBold)
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (isFinikConfigured) VerifiedEmerald else Color.White.copy(alpha = 0.2f),
                            ) {
                                Text(
                                    if (isFinikConfigured) "LIVE API" else "SANDBOX",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                        Text(
                            "Жарыяңызды Кыргызстандын бардык банк тиркемелери аркылуу QR же Visa карта менен тез алдыга чыгарыңыз.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.9f),
                        )
                        if (!isFinikConfigured) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "Реалдуу API төлөмү үчүн AI Studio Secrets панелине FINIK_API_KEY жана FINIK_ACCOUNT_ID кошуңуз.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFFDE68A),
                            )
                        }
                    }
                }
            }

            // Select Car to Promote
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("1. Кайсы жарыяны көтөрөбүз?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (myCars.isEmpty()) {
                            Text(
                                "Азырынча өзүңүздүн жарыяңыз жок. Алгач унаа кошуңуз.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedButton(
                                onClick = onAddCarClick,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(48.dp),
                            ) {
                                Text("Унаа кошуу")
                            }
                        } else {
                            myCars.forEach { car ->
                                val isSelected = car.id == selectedCarId
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) FinikBlueSoft else MaterialTheme.colorScheme.background,
                                    border = BorderStroke(
                                        if (isSelected) 1.5.dp else 1.dp,
                                        if (isSelected) FinikBlue else MaterialTheme.colorScheme.outlineVariant,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { selectedCarId = car.id },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(car.fullTitle, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                "${AppConstants.formatUsd(car.priceUsd)} • ${car.city}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        PromotionBadge(car.promotionTier)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Promotion Packages
            item {
                Text("2. Кызмат пакетин тандаңыз", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(AppConstants.PROMOTION_PLANS, key = { it.id }) { plan ->
                val isSelected = selectedPlan.id == plan.id
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        if (isSelected) 2.dp else 1.dp,
                        if (isSelected) FinikBlue else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { selectedPlan = plan }
                        .testTag("plan_card_${plan.id}"),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                PromotionBadge(plan.id)
                                Text(plan.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            Text(plan.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                AppConstants.formatKgs(plan.amountKgs),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = FinikBlue,
                            )
                            Text(plan.durationLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // Payment Method + Pay CTA
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("3. Төлөө ыкмасы", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FilterChip(
                                selected = cardType == "FINIK_QR",
                                onClick = { cardType = "FINIK_QR" },
                                label = { Text("Finik QR") },
                                leadingIcon = { Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            )
                            FilterChip(
                                selected = cardType == "VISA",
                                onClick = { cardType = "VISA" },
                                label = { Text("Visa карта") },
                                leadingIcon = { Icon(Icons.Filled.CreditCard, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            )
                        }
                        PrimaryLoadingButton(
                            text = if (selectedCar != null) {
                                "Finik аркылуу төлөө (${AppConstants.formatKgs(selectedPlan.amountKgs)})"
                            } else {
                                "Алгач жарыя тандаңыз"
                            },
                            isLoading = isProcessing,
                            containerColor = FinikBlue,
                            onClick = {
                                if (selectedCar != null) {
                                    onCreatePayment(selectedCar, selectedPlan, cardType)
                                }
                            },
                            testTag = "finik_pay_button",
                        )
                    }
                }
            }

            // Payment Orders History
            item {
                Spacer(Modifier.height(4.dp))
                Text("Төлөм тарыхы", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            when (paymentsState) {
                is UiState.Loading -> item {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = FinikBlue)
                    }
                }
                is UiState.Error -> item {
                    EmptyMarketplaceState(title = "Ката кетти", subtitle = paymentsState.message, icon = Icons.Filled.ReceiptLong)
                }
                is UiState.Success -> {
                    if (paymentsState.data.isEmpty()) {
                        item {
                            EmptyMarketplaceState(
                                title = "Азырынча төлөмдөр жок",
                                subtitle = "Жарыяңызды VIP же ТОП кылып көтөргөн соң бардык чектер ушул жерде сакталат.",
                                icon = Icons.Filled.ReceiptLong,
                            )
                        }
                    } else {
                        items(paymentsState.data, key = { it.paymentId }) { order ->
                            PaymentOrderCard(
                                order = order,
                                isProcessing = isProcessing,
                                onOpenCheckout = { url ->
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                },
                                onConfirmSandbox = { onConfirmSandbox(order) },
                                onCancel = { onCancelPayment(order.paymentId) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentOrderCard(
    order: PaymentOrder,
    isProcessing: Boolean,
    onOpenCheckout: (String) -> Unit,
    onConfirmSandbox: () -> Unit,
    onCancel: () -> Unit,
) {
    val (statusLabel, statusBg, statusFg) = when (order.status) {
        "SUCCEEDED" -> Triple("ТӨЛӨНДҮ", VerifiedEmeraldSoft, VerifiedEmerald)
        "FAILED" -> Triple("КАТА", Color(0xFFFEE2E2), Color(0xFFDC2626))
        "CANCELED" -> Triple("ЖОККО ЧЫКТЫ", Color(0xFFE5E7EB), Color(0xFF4B5563))
        else -> Triple("КҮТҮЛҮҮДӨ", VipAmberSoft, VipAmberDark)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PromotionBadge(order.planId)
                    Text(AppConstants.formatKgs(order.amountKgs), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                }
                Surface(shape = RoundedCornerShape(999.dp), color = statusBg) {
                    Text(
                        statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            Text(order.carTitle, style = MaterialTheme.typography.titleSmall)
            Text(
                "${order.cardType} • ${order.mode} • ID: ${order.paymentId.take(8)}…",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!order.note.isNullOrBlank()) {
                Text(order.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            if (order.status == "PENDING") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (order.mode == "SANDBOX_PREVIEW") {
                        Button(
                            onClick = onConfirmSandbox,
                            enabled = !isProcessing,
                            colors = ButtonDefaults.buttonColors(containerColor = VerifiedEmerald),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Тест ырастоо", maxLines = 1)
                        }
                    } else if (!order.checkoutUrl.isNullOrBlank()) {
                        Button(
                            onClick = { onOpenCheckout(order.checkoutUrl) },
                            colors = ButtonDefaults.buttonColors(containerColor = FinikBlue),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) {
                            Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Төлөөнү ачуу", maxLines = 1)
                        }
                    }
                    OutlinedButton(
                        onClick = onCancel,
                        enabled = !isProcessing,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(48.dp),
                    ) {
                        Text("Жокко")
                    }
                }
            }
        }
    }
}

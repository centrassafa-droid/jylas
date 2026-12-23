package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.util.Locale

object AppConstants {
    const val USD_TO_KGS_RATE = 87.5

    val POPULAR_BRANDS = listOf(
        "Бардыгы",
        "Toyota",
        "Mercedes-Benz",
        "BMW",
        "Lexus",
        "Hyundai",
        "Kia",
        "Honda",
        "Lada",
        "BYD",
        "Li Auto",
        "Audi",
        "Volkswagen",
        "Subaru",
        "Nissan",
        "Chevrolet",
    )

    val CITIES = listOf(
        "Бардык шаарлар",
        "Бишкек",
        "Ош",
        "Жалал-Абад",
        "Каракол",
        "Токмок",
        "Нарын",
        "Талас",
        "Баткен",
        "Кара-Балта",
        "Өзгөн",
        "Балыкчы",
    )

    val FUEL_TYPES = listOf("Бензин", "Дизель", "Гибрид", "Газ", "Электро", "Бензин/Газ")
    val TRANSMISSIONS = listOf("Автомат", "Механика", "Вариатор", "Робот")
    val BODY_TYPES = listOf("Седан", "Жол тандабас", "Хэтчбек", "Универсал", "Минивэн", "Купе", "Пикап", "Электро")
    val DRIVE_TYPES = listOf("Алдыңкы", "Арткы", "Толук")
    val STEERING_WHEELS = listOf("Сол руль", "Оң руль")
    val COLORS = listOf("Ак", "Кара", "Күмүш", "Боз", "Көк", "Кызыл", "Жашыл", "Күрөң", "Алтын")

    val PROMOTION_PLANS = listOf(
        PromotionPlan(
            id = "VIP",
            title = "VIP 7 күн",
            subtitle = "Башкы бетте эң жогоруда алтын белги менен көрсөтүлөт",
            amountKgs = 450,
            durationLabel = "7 күн"
        ),
        PromotionPlan(
            id = "TOP",
            title = "ТОП жарыя",
            subtitle = "Издөө тизмесинин жогорку бөлүгүндө турат",
            amountKgs = 150,
            durationLabel = "3 күн"
        ),
        PromotionPlan(
            id = "URGENT",
            title = "Шашылыш",
            subtitle = "Кызгылт-сары «ШАШЫЛЫШ» белгиси менен бөлүнөт",
            amountKgs = 200,
            durationLabel = "5 күн"
        ),
        PromotionPlan(
            id = "COLOR",
            title = "Түстүү белги",
            subtitle = "Карта түстүү алкак менен өзгөчөлөнүп турат",
            amountKgs = 100,
            durationLabel = "7 күн"
        ),
    )

    fun formatUsd(amount: Long): String {
        val formatted = NumberFormat.getIntegerInstance(Locale.US).format(amount).replace(',', ' ')
        return "$$formatted"
    }

    fun formatKgs(amountKgs: Long): String {
        val formatted = NumberFormat.getIntegerInstance(Locale.US).format(amountKgs).replace(',', ' ')
        return "$formatted сом"
    }

    fun usdToKgsFormatted(usd: Long): String {
        val kgs = (usd * USD_TO_KGS_RATE).toLong()
        return "≈ ${formatKgs(kgs)}"
    }

    fun formatMileage(km: Long): String {
        val formatted = NumberFormat.getIntegerInstance(Locale.US).format(km).replace(',', ' ')
        return "$formatted км"
    }
}

data class PromotionPlan(
    val id: String,
    val title: String,
    val subtitle: String,
    val amountKgs: Long,
    val durationLabel: String,
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val phone: String? = null,
    val city: String? = null,
    val photoUrl: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CarListing(
    @DocumentId val id: String = "",
    val userId: String = "",
    val brand: String = "",
    val model: String = "",
    val year: Long = 2020L,
    val priceUsd: Long = 0L,
    val mileageKm: Long = 0L,
    val engineVolume: Double = 2.0,
    val fuelType: String = "Бензин",
    val transmission: String = "Автомат",
    val bodyType: String = "Седан",
    val driveType: String = "Алдыңкы",
    val steeringWheel: String = "Сол руль",
    val color: String = "Ак",
    val city: String = "Бишкек",
    val description: String = "",
    val sellerName: String = "",
    val contactPhone: String = "",
    val photoUrls: List<String> = emptyList(),
    val cloudinaryPublicIds: List<String> = emptyList(),
    val status: String = "ACTIVE",
    val promotionTier: String = "FREE",
    val promotionPaymentId: String? = null,
    val customsCleared: Boolean = true,
    val negotiable: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val fullTitle: String
        get() = "$brand $model, $year"

    val promotionRank: Int
        get() = when (promotionTier) {
            "VIP" -> 4
            "TOP" -> 3
            "URGENT" -> 2
            "COLOR" -> 1
            else -> 0
        }
}

@Keep
@IgnoreExtraProperties
data class FavoriteCar(
    @DocumentId val id: String = "",
    val carId: String = "",
    val brand: String = "",
    val model: String = "",
    val year: Long = 2020L,
    val priceUsd: Long = 0L,
    val city: String = "Бишкек",
    val thumbnailUrl: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PaymentOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val paymentId: String = "",
    val carId: String = "",
    val carTitle: String = "",
    val planId: String = "TOP",
    val amountKgs: Long = 150L,
    val cardType: String = "FINIK_QR",
    val status: String = "PENDING",
    val mode: String = "SANDBOX_PREVIEW",
    val checkoutUrl: String? = null,
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

enum class SortOption(val label: String) {
    NEWEST("Жаңылары"),
    PRICE_ASC("Арзан → Кымбат"),
    PRICE_DESC("Кымбат → Арзан"),
    YEAR_DESC("Жылы жаңы"),
}

data class CarFilter(
    val searchQuery: String = "",
    val brand: String = "Бардыгы",
    val city: String = "Бардык шаарлар",
    val bodyType: String? = null,
    val fuelType: String? = null,
    val transmission: String? = null,
    val steeringWheel: String? = null,
    val minPriceUsd: Long? = null,
    val maxPriceUsd: Long? = null,
    val minYear: Long? = null,
    val maxYear: Long? = null,
    val customsOnly: Boolean = false,
    val sortOption: SortOption = SortOption.NEWEST,
) {
    val activeCount: Int
        get() = listOfNotNull(
            bodyType,
            fuelType,
            transmission,
            steeringWheel,
            minPriceUsd,
            maxPriceUsd,
            minYear,
            maxYear,
            if (customsOnly) true else null,
            if (city != "Бардык шаарлар") city else null,
            if (brand != "Бардыгы") brand else null,
        ).size
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

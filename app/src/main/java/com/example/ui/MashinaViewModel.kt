package com.example.ui

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppConstants
import com.example.data.CarFilter
import com.example.data.CarListing
import com.example.data.CloudinaryService
import com.example.data.FavoriteCar
import com.example.data.FinikPaymentService
import com.example.data.MashinaRepository
import com.example.data.PaymentOrder
import com.example.data.PromotionPlan
import com.example.data.SortOption
import com.example.data.UiState
import com.example.data.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MashinaViewModel(
    private val repository: MashinaRepository,
    val currentUserId: String,
    val cloudinaryService: CloudinaryService = CloudinaryService(),
    val finikPaymentService: FinikPaymentService = FinikPaymentService(),
) : ViewModel() {

    private val _filter = MutableStateFlow(CarFilter())
    val filter: StateFlow<CarFilter> = _filter.asStateFlow()

    private val _isUploadingPhotos = MutableStateFlow(false)
    val isUploadingPhotos: StateFlow<Boolean> = _isUploadingPhotos.asStateFlow()

    private val _isSubmittingCar = MutableStateFlow(false)
    val isSubmittingCar: StateFlow<Boolean> = _isSubmittingCar.asStateFlow()

    private val _isProcessingPayment = MutableStateFlow(false)
    val isProcessingPayment: StateFlow<Boolean> = _isProcessingPayment.asStateFlow()

    private val _editingCar = MutableStateFlow<CarListing?>(null)
    val editingCar: StateFlow<CarListing?> = _editingCar.asStateFlow()

    private val _selectedBoostCarId = MutableStateFlow<String?>(null)
    val selectedBoostCarId: StateFlow<String?> = _selectedBoostCarId.asStateFlow()

    private val _lastCheckoutUrl = MutableStateFlow<String?>(null)
    val lastCheckoutUrl: StateFlow<String?> = _lastCheckoutUrl.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        val authUser = Firebase.auth.currentUser
        if (authUser != null) {
            viewModelScope.launch {
                repository.ensureUserProfile(
                    displayName = authUser.displayName ?: "Колдонуучу",
                    email = authUser.email,
                    photoUrl = authUser.photoUrl?.toString(),
                )
            }
        }
    }

    val activeCarsState: StateFlow<UiState<List<CarListing>>> = repository.observeActiveCars()
        .map<List<CarListing>, UiState<List<CarListing>>> { UiState.Success(it) }
        .catch { error ->
            handleFlowError("observeActiveCars", error) { msg -> emit(UiState.Error(msg)) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val filteredCarsState: StateFlow<UiState<List<CarListing>>> = combine(activeCarsState, _filter) { state, f ->
        when (state) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> state
            is UiState.Success -> UiState.Success(applyFilterAndSort(state.data, f))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val myCarsState: StateFlow<UiState<List<CarListing>>> = repository.observeMyCars(currentUserId)
        .map<List<CarListing>, UiState<List<CarListing>>> { UiState.Success(it) }
        .catch { error ->
            handleFlowError("observeMyCars", error) { msg -> emit(UiState.Error(msg)) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val favoritesState: StateFlow<UiState<List<FavoriteCar>>> = repository.observeFavorites(currentUserId)
        .map<List<FavoriteCar>, UiState<List<FavoriteCar>>> { UiState.Success(it) }
        .catch { error ->
            handleFlowError("observeFavorites", error) { msg -> emit(UiState.Error(msg)) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val favoriteIds: StateFlow<Set<String>> = favoritesState
        .map { state ->
            if (state is UiState.Success) state.data.map { it.carId }.toSet() else emptySet()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptySet())

    val paymentsState: StateFlow<UiState<List<PaymentOrder>>> = repository.observePayments(currentUserId)
        .map<List<PaymentOrder>, UiState<List<PaymentOrder>>> { UiState.Success(it) }
        .catch { error ->
            handleFlowError("observePayments", error) { msg -> emit(UiState.Error(msg)) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val userProfileState: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            handleFlowError("observeUserProfile", error) { msg -> emit(UiState.Error(msg)) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    private suspend fun handleFlowError(
        tag: String,
        error: Throwable,
        emitError: suspend (String) -> Unit,
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error in $tag", rootError)
        emitError(rootError.localizedMessage ?: "Маалымат жүктөөдө ката кетти.")
    }

    private fun applyFilterAndSort(cars: List<CarListing>, f: CarFilter): List<CarListing> {
        val query = f.searchQuery.trim().lowercase()
        val filtered = cars.filter { car ->
            val matchesQuery = query.isEmpty() ||
                car.brand.lowercase().contains(query) ||
                car.model.lowercase().contains(query) ||
                car.city.lowercase().contains(query) ||
                car.description.lowercase().contains(query)
            val matchesBrand = f.brand == "Бардыгы" || car.brand.equals(f.brand, ignoreCase = true)
            val matchesCity = f.city == "Бардык шаарлар" || car.city.equals(f.city, ignoreCase = true)
            val matchesBody = f.bodyType == null || car.bodyType == f.bodyType
            val matchesFuel = f.fuelType == null || car.fuelType == f.fuelType
            val matchesTrans = f.transmission == null || car.transmission == f.transmission
            val matchesSteering = f.steeringWheel == null || car.steeringWheel == f.steeringWheel
            val matchesMinPrice = f.minPriceUsd == null || car.priceUsd >= f.minPriceUsd
            val matchesMaxPrice = f.maxPriceUsd == null || car.priceUsd <= f.maxPriceUsd
            val matchesMinYear = f.minYear == null || car.year >= f.minYear
            val matchesMaxYear = f.maxYear == null || car.year <= f.maxYear
            val matchesCustoms = !f.customsOnly || car.customsCleared

            matchesQuery && matchesBrand && matchesCity && matchesBody && matchesFuel &&
                matchesTrans && matchesSteering && matchesMinPrice && matchesMaxPrice &&
                matchesMinYear && matchesMaxYear && matchesCustoms
        }

        val comparator = when (f.sortOption) {
            SortOption.NEWEST -> compareByDescending<CarListing> { it.promotionRank }
                .thenByDescending { it.createdAt?.seconds ?: 0L }
            SortOption.PRICE_ASC -> compareByDescending<CarListing> { it.promotionRank }
                .thenBy { it.priceUsd }
            SortOption.PRICE_DESC -> compareByDescending<CarListing> { it.promotionRank }
                .thenByDescending { it.priceUsd }
            SortOption.YEAR_DESC -> compareByDescending<CarListing> { it.promotionRank }
                .thenByDescending { it.year }
        }
        return filtered.sortedWith(comparator)
    }

    fun updateFilter(transform: (CarFilter) -> CarFilter) {
        _filter.value = transform(_filter.value)
    }

    fun resetFilters() {
        _filter.value = CarFilter()
    }

    fun findCarById(carId: String): CarListing? {
        val active = (activeCarsState.value as? UiState.Success)?.data.orEmpty()
        val mine = (myCarsState.value as? UiState.Success)?.data.orEmpty()
        return active.firstOrNull { it.id == carId } ?: mine.firstOrNull { it.id == carId }
    }

    fun startEditingCar(car: CarListing?) {
        _editingCar.value = car
    }

    fun selectCarForBoost(carId: String?) {
        _selectedBoostCarId.value = carId
    }

    fun consumeLastCheckoutUrl() {
        _lastCheckoutUrl.value = null
    }

    fun uploadPhotosToCloudinary(
        context: Context,
        uris: List<Uri>,
        onResult: (urls: List<String>, publicIds: List<String>) -> Unit,
    ) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isUploadingPhotos.value = true
            val urls = mutableListOf<String>()
            val publicIds = mutableListOf<String>()
            var lastError: String? = null
            for (uri in uris) {
                val res = cloudinaryService.uploadImage(context, uri)
                res.onSuccess {
                    urls.add(it.secureUrl)
                    if (it.publicId.isNotBlank()) publicIds.add(it.publicId)
                }.onFailure {
                    lastError = it.message
                }
            }
            _isUploadingPhotos.value = false
            if (urls.isNotEmpty()) {
                _messages.tryEmit("${urls.size} сүрөт Cloudinary булутуна жүктөлдү!")
                onResult(urls, publicIds)
            }
            if (lastError != null) {
                _messages.tryEmit(lastError ?: "Сүрөт жүктөөдө ката кетти.")
            }
        }
    }

    fun saveCarListing(
        car: CarListing,
        editingCarId: String?,
        onSaved: (String) -> Unit,
    ) {
        viewModelScope.launch {
            _isSubmittingCar.value = true
            val result = if (editingCarId.isNullOrBlank()) {
                repository.createCarListing(car)
            } else {
                repository.updateCarListing(editingCarId, car).map { editingCarId }
            }
            _isSubmittingCar.value = false
            result.onSuccess { carId ->
                _editingCar.value = null
                _messages.tryEmit(
                    if (editingCarId.isNullOrBlank()) "Жарыя ийгиликтүү жарыяланды!"
                    else "Жарыя жаңыртылды!"
                )
                onSaved(carId)
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Сактоодо ката кетти.")
            }
        }
    }

    fun toggleCarStatus(car: CarListing) {
        val next = if (car.status == "ACTIVE") "SOLD" else "ACTIVE"
        viewModelScope.launch {
            repository.toggleCarStatus(car.id, next)
                .onSuccess {
                    _messages.tryEmit(
                        if (next == "SOLD") "Унаа «Сатылды» деп белгиленди."
                        else "Жарыя кайра активдүү болду!"
                    )
                }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Статусту өзгөртүүдө ката.") }
        }
    }

    fun deleteCar(carId: String, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteCarListing(carId)
                .onSuccess {
                    _messages.tryEmit("Жарыя өчүрүлдү.")
                    onDeleted()
                }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Өчүрүүдө ката.") }
        }
    }

    fun toggleFavorite(car: CarListing) {
        val isFav = favoriteIds.value.contains(car.id)
        viewModelScope.launch {
            repository.toggleFavorite(car, isFav)
                .onSuccess {
                    _messages.tryEmit(if (isFav) "Сүйүктүүдөн алынды." else "Сүйүктүүгө кошулду!")
                }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Ката кетти.") }
        }
    }

    fun removeFavorite(carId: String) {
        viewModelScope.launch {
            repository.removeFavorite(carId)
                .onSuccess { _messages.tryEmit("Сүйүктүүдөн алынды.") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Ката кетти.") }
        }
    }

    fun updateProfile(displayName: String, phone: String, city: String) {
        viewModelScope.launch {
            repository.updateUserProfile(displayName, phone, city)
                .onSuccess { _messages.tryEmit("Профиль сакталды!") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Профиль сактоодо ката.") }
        }
    }

    fun initiateFinikPayment(car: CarListing, plan: PromotionPlan, cardType: String) {
        viewModelScope.launch {
            _isProcessingPayment.value = true
            val apiResult = finikPaymentService.createPayment(
                amountKgs = plan.amountKgs,
                cardType = cardType,
                orderTitle = "Mashina KG ${plan.id}: ${car.fullTitle}",
            )
            apiResult.onSuccess { checkout ->
                repository.createPaymentOrder(car, plan, cardType, checkout)
                    .onSuccess {
                        _messages.tryEmit(checkout.message)
                        if (checkout.mode == "LIVE" && !checkout.checkoutUrl.isNullOrBlank()) {
                            _lastCheckoutUrl.value = checkout.checkoutUrl
                        }
                    }
                    .onFailure {
                        _messages.tryEmit(it.localizedMessage ?: "Буйрутманы сактоодо ката.")
                    }
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Finik төлөм түзүүдө ката.")
            }
            _isProcessingPayment.value = false
        }
    }

    fun confirmSandboxPayment(order: PaymentOrder) {
        viewModelScope.launch {
            _isProcessingPayment.value = true
            repository.confirmSandboxPaymentAndBoost(order)
                .onSuccess {
                    val planTitle = AppConstants.PROMOTION_PLANS.firstOrNull { it.id == order.planId }?.title ?: order.planId
                    _messages.tryEmit("Төлөм ырасталды! «$planTitle» жарыяңызга кошулду.")
                }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Ырастоодо ката.") }
            _isProcessingPayment.value = false
        }
    }

    fun cancelPayment(paymentId: String) {
        viewModelScope.launch {
            repository.cancelPaymentOrder(paymentId)
                .onSuccess { _messages.tryEmit("Төлөм буйрутмасы жокко чыгарылды.") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Ката кетти.") }
        }
    }

    private companion object {
        const val TAG = "MashinaVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}

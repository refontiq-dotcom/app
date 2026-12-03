package com.example.ui.state

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.AppPreferences
import com.example.data.local.PreferencesStore
import com.example.data.model.*
import com.example.data.repository.OpResult
import com.example.data.repository.SejouraRepository
import com.example.domain.BookingUtils
import com.example.domain.CurrencyEngine
import com.example.domain.PlanTier
import com.example.domain.SubscriptionEngine
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate

data class DashboardKpis(
    val occupancyRatePercent: Int = 0,
    val totalRooms: Int = 0,
    val occupiedRooms: Int = 0,
    val availableRooms: Int = 0,
    val cleaningRooms: Int = 0,
    val alertRooms: Int = 0,
    val dailyRevenueXof: Long = 0L,
    val expectedCheckins: Int = 0,
    val expectedCheckouts: Int = 0,
    val cleaningPending: Int = 0,
    val cleaningDone: Int = 0,
    val overdueCount: Int = 0
)

data class SejouraUiState(
    val isReady: Boolean = false,
    val prefs: AppPreferences = AppPreferences(),
    val accommodations: List<AccommodationEntity> = emptyList(),
    val roomTypes: List<RoomTypeEntity> = emptyList(),
    val rooms: List<RoomEntity> = emptyList(),
    val clients: List<ClientEntity> = emptyList(),
    val bookings: List<BookingEntity> = emptyList(),
    val payments: List<PaymentEntity> = emptyList(),
    val cleaningTasks: List<CleaningTaskEntity> = emptyList(),
    val shifts: List<ShiftEntity> = emptyList(),
    val expenses: List<ExpenseEntity> = emptyList(),
    val invoices: List<InvoiceEntity> = emptyList(),
    val staff: List<StaffEntity> = emptyList(),
    val serviceRequests: List<ServiceRequestEntity> = emptyList(),
    val auditLogs: List<AuditLogEntity> = emptyList()
) {
    val activePlan: PlanTier get() = SubscriptionEngine.fromKey(prefs.subscriptionPlan)
    val isFr: Boolean get() = prefs.language != "en"
    val userRole: String get() = prefs.loggedInRole ?: "admin_residence"
    val isAdmin: Boolean get() = userRole == "admin_residence"
    val isReceptionist: Boolean get() = userRole == "receptionniste"
    val isHousekeeper: Boolean get() = userRole == "menagere"

    val filteredRooms: List<RoomEntity>
        get() = prefs.activeAccommodationId?.let { id -> rooms.filter { it.accommodationId == id } } ?: rooms

    val filteredBookings: List<BookingEntity>
        get() = prefs.activeAccommodationId?.let { id -> bookings.filter { it.accommodationId == id } } ?: bookings

    val filteredCleaningTasks: List<CleaningTaskEntity>
        get() = prefs.activeAccommodationId?.let { id -> cleaningTasks.filter { it.accommodationId == id } } ?: cleaningTasks

    val openShift: ShiftEntity?
        get() = shifts.firstOrNull { it.status == "open" }

    val kpis: DashboardKpis
        get() {
            val todayStr = LocalDate.now().toString()
            val rms = filteredRooms
            val bks = filteredBookings
            val tasks = filteredCleaningTasks

            val total = rms.size
            val occ = rms.count { it.status == "occupied" }
            val avail = rms.count { it.status == "available" }
            val clean = rms.count { it.status == "cleaning" }
            val alert = rms.count { it.status == "alert" || it.status == "maintenance" }
            val rate = if (total > 0) ((occ * 100f) / total).toInt() else 0

            val todayCheckins = bks.count { it.checkInDate == todayStr && it.status == "confirmed" }
            val todayCheckouts = bks.count { it.checkOutDate == todayStr && it.status == "checked_in" }
            val overdue = bks.count { BookingUtils.isBookingOverdue(it.status, it.checkOutDate, todayStr) }

            val dayStartEpoch = LocalDate.now().atStartOfDay().atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
            val dailyRev = payments
                .filter { it.paidAtEpoch >= dayStartEpoch && it.amount > 0 }
                .sumOf { it.amount }

            val cleanPend = tasks.count { it.status == "pending" || it.status == "claimed" || it.status == "in_progress" }
            val cleanDone = tasks.count { it.status == "done" }

            return DashboardKpis(
                occupancyRatePercent = rate,
                totalRooms = total,
                occupiedRooms = occ,
                availableRooms = avail,
                cleaningRooms = clean,
                alertRooms = alert,
                dailyRevenueXof = dailyRev,
                expectedCheckins = todayCheckins,
                expectedCheckouts = todayCheckouts,
                cleaningPending = cleanPend,
                cleaningDone = cleanDone,
                overdueCount = overdue
            )
        }

    fun formatMoney(amountXof: Long): String =
        CurrencyEngine.format(amountXof, prefs.currencyCode, prefs.language)
}

class SejouraViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getInstance(application)
    private val repository = SejouraRepository(db.sejouraDao())
    private val prefsStore = PreferencesStore(application)

    private val _toastMessage = MutableSharedFlow<String>()
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    private val coreDataFlow = combine(
        repository.accommodations,
        repository.roomTypes,
        repository.rooms,
        repository.clients,
        repository.bookings
    ) { accs, rTypes, rms, cls, bks ->
        CoreBundle(accs, rTypes, rms, cls, bks)
    }

    private val opsDataFlow = combine(
        repository.payments,
        repository.cleaningTasks,
        repository.shifts,
        repository.expenses,
        repository.invoices
    ) { pays, tasks, shs, exps, invs ->
        OpsBundle(pays, tasks, shs, exps, invs)
    }

    private val mgmtDataFlow = combine(
        repository.staff,
        repository.serviceRequests,
        repository.auditLogs,
        prefsStore.preferencesFlow
    ) { stf, reqs, logs, prefs ->
        MgmtBundle(stf, reqs, logs, prefs)
    }

    val uiState: StateFlow<SejouraUiState> = combine(
        coreDataFlow,
        opsDataFlow,
        mgmtDataFlow
    ) { core, ops, mgmt ->
        SejouraUiState(
            isReady = true,
            prefs = mgmt.prefs,
            accommodations = core.accommodations,
            roomTypes = core.roomTypes,
            rooms = core.rooms,
            clients = core.clients,
            bookings = core.bookings,
            payments = ops.payments,
            cleaningTasks = ops.cleaningTasks,
            shifts = ops.shifts,
            expenses = ops.expenses,
            invoices = ops.invoices,
            staff = mgmt.staff,
            serviceRequests = mgmt.serviceRequests,
            auditLogs = mgmt.auditLogs
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SejouraUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    private fun emitToast(msg: String) {
        viewModelScope.launch { _toastMessage.emit(msg) }
    }

    private fun handleOpResult(res: OpResult) {
        when (res) {
            is OpResult.Success -> emitToast(res.message)
            is OpResult.Error -> emitToast(res.message)
        }
    }

    // ── Auth & Preferences ────────────────────────────────────────────────────

    fun loginAsManager(email: String, companyName: String?) {
        viewModelScope.launch {
            if (!companyName.isNullOrBlank()) prefsStore.setCompanyName(companyName.trim())
            val admin = uiState.value.staff.firstOrNull { it.role == "admin_residence" }
            prefsStore.setSession("admin_residence", admin?.fullName ?: "Koné Moussa", admin?.id ?: "st_admin")
            emitToast("Connexion gérant réussie")
        }
    }

    fun loginWithPin(phoneDigits: String, pin: String): StaffEntity? {
        val clean = phoneDigits.filter { it.isDigit() }
        val match = uiState.value.staff.firstOrNull { member ->
            val mDigits = member.phone.filter { it.isDigit() }
            (mDigits == clean || mDigits.endsWith(clean) || clean.endsWith(mDigits)) &&
                member.pinCode == pin && member.isActive
        }
        if (match != null) {
            viewModelScope.launch {
                prefsStore.setSession(match.role, match.fullName, match.id)
                emitToast("Bienvenue, ${match.fullName}")
            }
        }
        return match
    }

    fun switchRoleDemo(staff: StaffEntity) {
        viewModelScope.launch {
            prefsStore.setSession(staff.role, staff.fullName, staff.id)
            emitToast("Mode ${staff.fullName} activé")
        }
    }

    fun logout() {
        viewModelScope.launch {
            prefsStore.setSession(null, "", "")
        }
    }

    fun setActiveAccommodation(id: String?) {
        viewModelScope.launch { prefsStore.setActiveAccommodation(id) }
    }

    fun toggleDarkTheme(dark: Boolean) {
        viewModelScope.launch { prefsStore.setDarkTheme(dark) }
    }

    fun setLanguage(lang: String) {
        viewModelScope.launch { prefsStore.setLanguage(lang) }
    }

    fun setCurrency(code: String) {
        viewModelScope.launch { prefsStore.setCurrency(code) }
    }

    fun setSubscriptionPlan(plan: String) {
        viewModelScope.launch {
            prefsStore.setSubscriptionPlan(plan)
            emitToast("Formule mise à jour : ${SubscriptionEngine.fromKey(plan).label}")
        }
    }

    fun updateCompanyName(name: String) {
        viewModelScope.launch {
            prefsStore.setCompanyName(name)
            emitToast("Nom d'entreprise enregistré")
        }
    }

    // ── Accommodations & Rooms ────────────────────────────────────────────────

    fun saveAccommodation(item: AccommodationEntity, isNew: Boolean) {
        viewModelScope.launch {
            repository.saveAccommodation(item, isNew, uiState.value.prefs.loggedInUserName)
            emitToast(if (isNew) "Établissement créé" else "Établissement modifié")
        }
    }

    fun saveRoomType(item: RoomTypeEntity, isNew: Boolean) {
        viewModelScope.launch {
            repository.saveRoomType(item, isNew)
            emitToast(if (isNew) "Type de chambre ajouté" else "Type mis à jour")
        }
    }

    fun toggleTrouvetouListing(roomType: RoomTypeEntity) {
        viewModelScope.launch {
            repository.saveRoomType(roomType.copy(isListedOnTrouvetou = !roomType.isListedOnTrouvetou), false)
            emitToast(
                if (!roomType.isListedOnTrouvetou) "${roomType.name} publié sur Trouvetou"
                else "${roomType.name} retiré de Trouvetou"
            )
        }
    }

    fun saveRoom(item: RoomEntity, isNew: Boolean) {
        viewModelScope.launch {
            repository.saveRoom(item, isNew, uiState.value.prefs.loggedInUserName)
            emitToast(if (isNew) "Chambre ajoutée" else "Chambre modifiée")
        }
    }

    fun updateRoomStatus(room: RoomEntity, newStatus: String) {
        viewModelScope.launch {
            repository.updateRoomStatus(room.id, room.roomNumber, newStatus, uiState.value.prefs.loggedInUserName)
            emitToast("Chambre ${room.roomNumber} mise à jour")
        }
    }

    // ── Bookings ──────────────────────────────────────────────────────────────

    fun createBooking(
        accommodation: AccommodationEntity,
        room: RoomEntity,
        roomType: RoomTypeEntity,
        clientName: String,
        clientPhone: String,
        existingClientId: String?,
        checkInDate: String,
        checkOutDate: String,
        negotiatedPricePerNight: Long,
        initialDeposit: Long,
        paymentMethod: String,
        mobileOperator: String,
        guestsCount: Int,
        specialRequests: String
    ) {
        viewModelScope.launch {
            val res = repository.createBooking(
                accommodation = accommodation,
                room = room,
                roomType = roomType,
                clientName = clientName,
                clientPhone = clientPhone,
                existingClientId = existingClientId,
                checkInDate = checkInDate,
                checkOutDate = checkOutDate,
                negotiatedPricePerNight = negotiatedPricePerNight,
                initialDeposit = initialDeposit,
                paymentMethod = paymentMethod,
                mobileOperator = mobileOperator,
                guestsCount = guestsCount,
                specialRequests = specialRequests,
                actorName = uiState.value.prefs.loggedInUserName,
                existingCount = uiState.value.bookings.size
            )
            handleOpResult(res)
        }
    }

    fun checkInBooking(
        booking: BookingEntity,
        client: ClientEntity?,
        name: String,
        phone: String,
        idType: String,
        idNumber: String,
        nationality: String,
        roomNumber: String
    ) {
        viewModelScope.launch {
            handleOpResult(
                repository.checkInBooking(
                    booking, client, name, phone, idType, idNumber, nationality, roomNumber,
                    uiState.value.prefs.loggedInUserName
                )
            )
        }
    }

    fun recordBookingPayment(booking: BookingEntity, amount: Long, method: String, operator: String, notes: String) {
        viewModelScope.launch {
            handleOpResult(
                repository.recordBookingPayment(
                    booking, amount, method, operator, notes, uiState.value.prefs.loggedInUserName
                )
            )
        }
    }

    fun checkOutBooking(
        booking: BookingEntity,
        roomNumber: String,
        roomTypeName: String,
        settleAmount: Long,
        settleMethod: String,
        settleOperator: String
    ) {
        viewModelScope.launch {
            handleOpResult(
                repository.checkOutBooking(
                    booking, roomNumber, roomTypeName, settleAmount, settleMethod, settleOperator,
                    uiState.value.prefs.loggedInUserName
                )
            )
        }
    }

    fun extendBooking(booking: BookingEntity, newCheckOutDate: String) {
        viewModelScope.launch {
            handleOpResult(repository.extendBooking(booking, newCheckOutDate, uiState.value.prefs.loggedInUserName))
        }
    }

    fun cancelOrNoShow(booking: BookingEntity, status: String) {
        viewModelScope.launch {
            handleOpResult(repository.cancelOrNoShow(booking, status, uiState.value.prefs.loggedInUserName))
        }
    }

    // ── Cleaning ──────────────────────────────────────────────────────────────

    fun claimCleaningTask(task: CleaningTaskEntity) {
        viewModelScope.launch {
            repository.claimCleaningTask(task, uiState.value.prefs.loggedInStaffId, uiState.value.prefs.loggedInUserName)
            emitToast("Tâche chambre ${task.roomNumber} prise en charge")
        }
    }

    fun completeCleaningTask(task: CleaningTaskEntity) {
        viewModelScope.launch {
            repository.completeCleaningTask(task, uiState.value.prefs.loggedInUserName)
            emitToast("Chambre ${task.roomNumber} prête et libre !")
        }
    }

    fun reopenCleaningTask(task: CleaningTaskEntity) {
        viewModelScope.launch {
            repository.reopenCleaningTask(task)
            emitToast("Tâche réouverte")
        }
    }

    fun reassignCleaningTask(task: CleaningTaskEntity, maid: StaffEntity) {
        viewModelScope.launch {
            repository.reassignCleaningTask(task, maid.id, maid.fullName)
            emitToast("Assignée à ${maid.fullName}")
        }
    }

    // ── Shifts & Finance ──────────────────────────────────────────────────────

    fun openShift(openingCash: Long, notes: String) {
        val accId = uiState.value.prefs.activeAccommodationId
            ?: uiState.value.accommodations.firstOrNull()?.id ?: return
        viewModelScope.launch {
            handleOpResult(
                repository.openShift(
                    accId,
                    uiState.value.prefs.loggedInStaffId,
                    uiState.value.prefs.loggedInUserName,
                    openingCash,
                    notes
                )
            )
        }
    }

    fun recordManualCash(isIn: Boolean, amount: Long, method: String, operator: String, notes: String) {
        viewModelScope.launch {
            handleOpResult(
                repository.recordManualCash(isIn, amount, method, operator, notes, uiState.value.prefs.loggedInUserName)
            )
        }
    }

    fun closeShift(shift: ShiftEntity, countedCash: Long, notes: String) {
        viewModelScope.launch {
            handleOpResult(repository.closeShift(shift, countedCash, notes))
        }
    }

    fun addExpense(accommodationId: String, category: String, description: String, amount: Long, date: String) {
        viewModelScope.launch {
            repository.addExpense(accommodationId, category, description, amount, date, uiState.value.prefs.loggedInUserName)
            emitToast("Dépense enregistrée")
        }
    }

    fun deleteExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            repository.deleteExpense(expense)
            emitToast("Dépense supprimée")
        }
    }

    // ── Staff, HR, Guest Portal & Trouvetou ───────────────────────────────────

    fun saveStaff(member: StaffEntity, isNew: Boolean) {
        viewModelScope.launch {
            repository.saveStaff(member, isNew, uiState.value.prefs.loggedInUserName)
            emitToast(if (isNew) "Employé ajouté" else "Dossier mis à jour")
        }
    }

    fun deleteStaff(member: StaffEntity) {
        viewModelScope.launch {
            repository.deleteStaff(member, uiState.value.prefs.loggedInUserName)
            emitToast("Employé supprimé")
        }
    }

    fun submitGuestServiceRequest(booking: BookingEntity, clientName: String, roomNumber: String, type: String, requestedDate: String?, message: String) {
        viewModelScope.launch {
            repository.submitGuestServiceRequest(booking, clientName, roomNumber, type, requestedDate, message)
            emitToast("Demande envoyée à la réception")
        }
    }

    fun processServiceRequest(request: ServiceRequestEntity, approve: Boolean) {
        val booking = uiState.value.bookings.find { it.id == request.bookingId }
        viewModelScope.launch {
            handleOpResult(repository.processServiceRequest(request, approve, booking, uiState.value.prefs.loggedInUserName))
        }
    }

    fun activateBoostExpress(acc: AccommodationEntity, days: Int) {
        viewModelScope.launch {
            repository.activateBoostExpress(acc, days, uiState.value.prefs.loggedInUserName)
            emitToast("Boost Express $days jours activé sur ${acc.name} !")
        }
    }

    private data class CoreBundle(
        val accommodations: List<AccommodationEntity>,
        val roomTypes: List<RoomTypeEntity>,
        val rooms: List<RoomEntity>,
        val clients: List<ClientEntity>,
        val bookings: List<BookingEntity>
    )

    private data class OpsBundle(
        val payments: List<PaymentEntity>,
        val cleaningTasks: List<CleaningTaskEntity>,
        val shifts: List<ShiftEntity>,
        val expenses: List<ExpenseEntity>,
        val invoices: List<InvoiceEntity>
    )

    private data class MgmtBundle(
        val staff: List<StaffEntity>,
        val serviceRequests: List<ServiceRequestEntity>,
        val auditLogs: List<AuditLogEntity>,
        val prefs: AppPreferences
    )
}

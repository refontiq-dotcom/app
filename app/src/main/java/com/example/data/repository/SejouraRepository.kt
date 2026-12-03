package com.example.data.repository

import com.example.data.local.SeedData
import com.example.data.local.SejouraDao
import com.example.data.model.*
import com.example.domain.BookingUtils
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.util.UUID

sealed class OpResult {
    data class Success(val message: String) : OpResult()
    data class Error(val message: String) : OpResult()
}

class SejouraRepository(private val dao: SejouraDao) {
    val accommodations: Flow<List<AccommodationEntity>> = dao.observeAccommodations()
    val roomTypes: Flow<List<RoomTypeEntity>> = dao.observeRoomTypes()
    val rooms: Flow<List<RoomEntity>> = dao.observeRooms()
    val clients: Flow<List<ClientEntity>> = dao.observeClients()
    val bookings: Flow<List<BookingEntity>> = dao.observeBookings()
    val payments: Flow<List<PaymentEntity>> = dao.observePayments()
    val cleaningTasks: Flow<List<CleaningTaskEntity>> = dao.observeCleaningTasks()
    val shifts: Flow<List<ShiftEntity>> = dao.observeShifts()
    val expenses: Flow<List<ExpenseEntity>> = dao.observeExpenses()
    val invoices: Flow<List<InvoiceEntity>> = dao.observeInvoices()
    val staff: Flow<List<StaffEntity>> = dao.observeStaff()
    val serviceRequests: Flow<List<ServiceRequestEntity>> = dao.observeServiceRequests()
    val auditLogs: Flow<List<AuditLogEntity>> = dao.observeAuditLogs()

    suspend fun ensureSeeded() {
        SeedData.populateIfEmpty(dao)
    }

    private suspend fun logAudit(action: String, entityType: String, summary: String, actorName: String) {
        dao.insertAuditLog(
            AuditLogEntity(
                id = "log_${UUID.randomUUID().toString().take(8)}",
                action = action,
                entityType = entityType,
                summary = summary,
                actorName = actorName
            )
        )
    }

    // ── Accommodations & Rooms ────────────────────────────────────────────────

    suspend fun saveAccommodation(item: AccommodationEntity, isNew: Boolean, actorName: String) {
        if (isNew) {
            dao.insertAccommodation(item)
            logAudit("settings.updated", "accommodation", "Établissement créé : ${item.name}", actorName)
        } else {
            dao.updateAccommodation(item)
            logAudit("settings.updated", "accommodation", "Établissement modifié : ${item.name}", actorName)
        }
    }

    suspend fun saveRoomType(item: RoomTypeEntity, isNew: Boolean) {
        if (isNew) dao.insertRoomType(item) else dao.updateRoomType(item)
    }

    suspend fun saveRoom(item: RoomEntity, isNew: Boolean, actorName: String) {
        if (isNew) {
            dao.insertRoom(item)
            logAudit("room.created", "room", "Chambre ${item.roomNumber} ajoutée", actorName)
        } else {
            dao.updateRoom(item)
        }
    }

    suspend fun updateRoomStatus(roomId: String, roomNumber: String, newStatus: String, actorName: String) {
        dao.updateRoomStatus(roomId, newStatus)
        logAudit("room.status_changed", "room", "Chambre $roomNumber passée à '$newStatus'", actorName)
    }

    // ── Bookings Lifecycle ────────────────────────────────────────────────────

    suspend fun createBooking(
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
        specialRequests: String,
        actorName: String,
        existingCount: Int
    ): OpResult {
        val activeForRoom = dao.getActiveBookingsForRoom(room.id)
        val hasOverlap = activeForRoom.any {
            BookingUtils.datesOverlap(checkInDate, checkOutDate, it.checkInDate, it.checkOutDate)
        }
        if (hasOverlap) {
            return OpResult.Error("Conflit de dates : la chambre ${room.roomNumber} est déjà réservée sur cette période.")
        }

        val clientId = if (!existingClientId.isNullOrBlank()) {
            existingClientId
        } else {
            val newClient = ClientEntity(
                id = "cl_${UUID.randomUUID().toString().take(8)}",
                fullName = clientName.trim(),
                phone = clientPhone.trim()
            )
            dao.insertClient(newClient)
            newClient.id
        }

        val nights = BookingUtils.calculateNights(checkInDate, checkOutDate)
        val subtotal = negotiatedPricePerNight * nights
        val tax = if (accommodation.touristTaxEnabled) (accommodation.touristTaxRate * nights).toLong() else 0L
        val total = subtotal + tax
        val paid = initialDeposit.coerceIn(0L, total)
        val payStatus = when {
            paid <= 0L -> "unpaid"
            paid >= total -> "paid"
            else -> "partial"
        }

        val code = BookingUtils.generateBookingCode(existingCount + 10)
        val booking = BookingEntity(
            id = "bk_${UUID.randomUUID().toString().take(8)}",
            accommodationId = accommodation.id,
            roomId = room.id,
            clientId = clientId,
            bookingCode = code,
            status = "confirmed",
            checkInDate = checkInDate,
            checkOutDate = checkOutDate,
            checkInTime = "14:00",
            checkOutTime = roomType.checkOutTime,
            basePrice = roomType.basePrice,
            negotiatedPrice = negotiatedPricePerNight,
            nightsCount = nights,
            touristTaxAmount = tax,
            totalAmount = total,
            amountPaid = paid,
            paymentStatus = payStatus,
            numberOfGuests = guestsCount,
            specialRequests = specialRequests
        )
        dao.insertBooking(booking)

        val invoice = InvoiceEntity(
            id = "inv_${UUID.randomUUID().toString().take(8)}",
            bookingId = booking.id,
            invoiceNumber = BookingUtils.generateInvoiceNumber(existingCount + 10),
            clientName = clientName.trim(),
            roomNumber = room.roomNumber,
            subtotal = subtotal,
            taxAmount = tax,
            totalAmount = total,
            amountPaid = paid,
            status = if (payStatus == "paid") "paid" else if (payStatus == "partial") "partial" else "draft",
            issuedDate = LocalDate.now().toString()
        )
        dao.insertInvoice(invoice)

        if (paid > 0L) {
            recordRawPayment(booking.id, paid, paymentMethod, mobileOperator, "booking_payment", "Acompte à la réservation $code")
        }

        logAudit("booking.created", "booking", "Réservation $code créée pour $clientName (ch. ${room.roomNumber})", actorName)
        return OpResult.Success("Réservation $code confirmée")
    }

    suspend fun checkInBooking(
        booking: BookingEntity,
        client: ClientEntity?,
        updatedName: String,
        updatedPhone: String,
        updatedIdType: String,
        updatedIdNumber: String,
        updatedNationality: String,
        roomNumber: String,
        actorName: String
    ): OpResult {
        if (client != null) {
            dao.updateClient(
                client.copy(
                    fullName = updatedName.ifBlank { client.fullName },
                    phone = updatedPhone.ifBlank { client.phone },
                    idType = updatedIdType.ifBlank { client.idType },
                    idNumber = updatedIdNumber.ifBlank { client.idNumber },
                    nationality = updatedNationality.ifBlank { client.nationality }
                )
            )
        }
        dao.updateBooking(booking.copy(status = "checked_in"))
        dao.updateRoomStatus(booking.roomId, "occupied")
        logAudit("booking.checked_in", "booking", "Check-in effectué ch. $roomNumber (${booking.bookingCode})", actorName)
        return OpResult.Success("Check-in effectué pour ${updatedName.ifBlank { client?.fullName ?: "client" }}")
    }

    suspend fun recordBookingPayment(
        booking: BookingEntity,
        amount: Long,
        method: String,
        operator: String,
        notes: String,
        actorName: String
    ): OpResult {
        if (amount <= 0L) return OpResult.Error("Le montant doit être supérieur à zéro.")
        recordRawPayment(booking.id, amount, method, operator, "booking_payment", notes.ifBlank { "Règlement ${booking.bookingCode}" })

        val newPaid = (booking.amountPaid + amount).coerceAtMost(booking.totalAmount)
        val newStatus = if (newPaid >= booking.totalAmount) "paid" else "partial"
        dao.updateBooking(booking.copy(amountPaid = newPaid, paymentStatus = newStatus))

        dao.getInvoiceForBooking(booking.id)?.let { inv ->
            dao.updateInvoice(
                inv.copy(
                    amountPaid = newPaid,
                    status = if (newStatus == "paid") "paid" else "partial"
                )
            )
        }
        logAudit("booking.payment_recorded", "payment", "Encaissement $amount FCFA sur ${booking.bookingCode}", actorName)
        return OpResult.Success("Paiement enregistré")
    }

    private suspend fun recordRawPayment(
        bookingId: String?,
        amount: Long,
        method: String,
        operator: String,
        opType: String,
        notes: String
    ) {
        val openShift = dao.getOpenShift()
        dao.insertPayment(
            PaymentEntity(
                id = "pay_${UUID.randomUUID().toString().take(8)}",
                bookingId = bookingId,
                shiftId = openShift?.id,
                amount = amount,
                paymentMethod = method,
                mobileMoneyOperator = operator,
                operationType = opType,
                notes = notes
            )
        )
        if (openShift != null && method == "cash") {
            dao.updateShift(openShift.copy(expectedCash = openShift.expectedCash + amount))
        }
    }

    suspend fun checkOutBooking(
        booking: BookingEntity,
        roomNumber: String,
        roomTypeName: String,
        settleAmount: Long,
        settleMethod: String,
        settleOperator: String,
        actorName: String
    ): OpResult {
        var current = booking
        if (settleAmount > 0L) {
            recordRawPayment(booking.id, settleAmount, settleMethod, settleOperator, "booking_payment", "Solde check-out ${booking.bookingCode}")
            val newPaid = (booking.amountPaid + settleAmount).coerceAtMost(booking.totalAmount)
            val newPayStatus = if (newPaid >= booking.totalAmount) "paid" else "partial"
            current = booking.copy(amountPaid = newPaid, paymentStatus = newPayStatus)
            dao.getInvoiceForBooking(booking.id)?.let { inv ->
                dao.updateInvoice(inv.copy(amountPaid = newPaid, status = if (newPayStatus == "paid") "paid" else "partial"))
            }
        }
        dao.updateBooking(current.copy(status = "checked_out"))
        dao.updateRoomStatus(booking.roomId, "cleaning")
        dao.insertCleaningTask(
            CleaningTaskEntity(
                id = "ct_${UUID.randomUUID().toString().take(8)}",
                accommodationId = booking.accommodationId,
                roomId = booking.roomId,
                roomNumber = roomNumber,
                roomTypeName = roomTypeName,
                status = "pending",
                isCheckoutCleaning = true,
                priority = 2,
                notes = "Nettoyage automatique suite au check-out (${booking.bookingCode})"
            )
        )
        logAudit("booking.checked_out", "booking", "Check-out ch. $roomNumber & tâche ménage créée", actorName)
        return OpResult.Success("Check-out effectué — chambre $roomNumber envoyée au ménage")
    }

    suspend fun extendBooking(
        booking: BookingEntity,
        newCheckOutDate: String,
        actorName: String
    ): OpResult {
        val activeForRoom = dao.getActiveBookingsForRoom(booking.roomId).filter { it.id != booking.id }
        val overlap = activeForRoom.any {
            BookingUtils.datesOverlap(booking.checkInDate, newCheckOutDate, it.checkInDate, it.checkOutDate)
        }
        if (overlap) return OpResult.Error("Prolongation impossible : une autre réservation occupe cette chambre.")

        val newNights = BookingUtils.calculateNights(booking.checkInDate, newCheckOutDate)
        if (newNights <= booking.nightsCount) {
            return OpResult.Error("La nouvelle date de départ doit être postérieure au ${booking.checkOutDate}.")
        }
        val oldPerNightTax = if (booking.nightsCount > 0) booking.touristTaxAmount / booking.nightsCount else 0L
        val newTax = oldPerNightTax * newNights
        val newSubtotal = booking.negotiatedPrice * newNights
        val newTotal = newSubtotal + newTax
        val newPayStatus = if (booking.amountPaid >= newTotal) "paid" else if (booking.amountPaid > 0) "partial" else "unpaid"

        dao.updateBooking(
            booking.copy(
                checkOutDate = newCheckOutDate,
                nightsCount = newNights,
                touristTaxAmount = newTax,
                totalAmount = newTotal,
                paymentStatus = newPayStatus
            )
        )
        dao.getInvoiceForBooking(booking.id)?.let { inv ->
            dao.updateInvoice(
                inv.copy(
                    subtotal = newSubtotal,
                    taxAmount = newTax,
                    totalAmount = newTotal,
                    status = if (newPayStatus == "paid") "paid" else if (newPayStatus == "partial") "partial" else "draft"
                )
            )
        }
        logAudit("booking.created", "booking", "Séjour ${booking.bookingCode} prolongé jusqu'au $newCheckOutDate", actorName)
        return OpResult.Success("Séjour prolongé jusqu'au $newCheckOutDate")
    }

    suspend fun cancelOrNoShow(booking: BookingEntity, newStatus: String, actorName: String): OpResult {
        val wasOccupied = booking.status == "checked_in"
        dao.updateBooking(booking.copy(status = newStatus))
        if (wasOccupied) {
            dao.updateRoomStatus(booking.roomId, "cleaning")
        }
        dao.getInvoiceForBooking(booking.id)?.let { inv ->
            dao.updateInvoice(inv.copy(status = "cancelled"))
        }
        val label = if (newStatus == "no_show") "marquée No-show" else "annulée"
        logAudit("booking.cancelled", "booking", "Réservation ${booking.bookingCode} $label", actorName)
        return OpResult.Success("Réservation $label")
    }

    // ── Cleaning Tasks ────────────────────────────────────────────────────────

    suspend fun claimCleaningTask(task: CleaningTaskEntity, staffId: String, staffName: String) {
        dao.updateCleaningTask(
            task.copy(
                status = "claimed",
                claimedByUserId = staffId,
                claimedByName = staffName,
                claimedAtEpoch = System.currentTimeMillis()
            )
        )
    }

    suspend fun completeCleaningTask(task: CleaningTaskEntity, actorName: String) {
        dao.updateCleaningTask(
            task.copy(
                status = "done",
                completedAtEpoch = System.currentTimeMillis()
            )
        )
        dao.updateRoomStatus(task.roomId, "available")
        logAudit("room.status_changed", "cleaning", "Ménage terminé ch. ${task.roomNumber} (Libre)", actorName)
    }

    suspend fun reopenCleaningTask(task: CleaningTaskEntity) {
        dao.updateCleaningTask(
            task.copy(status = "pending", claimedByUserId = null, claimedByName = null, completedAtEpoch = null)
        )
        dao.updateRoomStatus(task.roomId, "cleaning")
    }

    suspend fun reassignCleaningTask(task: CleaningTaskEntity, staffId: String, staffName: String) {
        dao.updateCleaningTask(
            task.copy(
                status = "claimed",
                claimedByUserId = staffId,
                claimedByName = staffName,
                claimedAtEpoch = System.currentTimeMillis()
            )
        )
    }

    // ── Shifts & Manual Cash ──────────────────────────────────────────────────

    suspend fun openShift(accommodationId: String, staffId: String, staffName: String, openingCash: Long, notes: String): OpResult {
        if (dao.getOpenShift() != null) return OpResult.Error("Une caisse est déjà ouverte.")
        dao.insertShift(
            ShiftEntity(
                id = "sh_${UUID.randomUUID().toString().take(8)}",
                accommodationId = accommodationId,
                receptionistId = staffId,
                receptionistName = staffName,
                status = "open",
                openingCash = openingCash,
                expectedCash = openingCash,
                notes = notes
            )
        )
        return OpResult.Success("Caisse ouverte avec ${openingCash} FCFA")
    }

    suspend fun recordManualCash(isIn: Boolean, amount: Long, method: String, operator: String, notes: String, actorName: String): OpResult {
        if (amount <= 0L) return OpResult.Error("Montant invalide")
        val signed = if (isIn) amount else -amount
        recordRawPayment(null, signed, method, operator, if (isIn) "manual_in" else "manual_out", notes)
        logAudit("booking.payment_recorded", "shift", "${if (isIn) "Entrée" else "Sortie"} caisse manuelle : $amount FCFA", actorName)
        return OpResult.Success(if (isIn) "Entrée de caisse enregistrée" else "Sortie de caisse enregistrée")
    }

    suspend fun closeShift(shift: ShiftEntity, countedCash: Long, notes: String): OpResult {
        val variance = countedCash - shift.expectedCash
        dao.updateShift(
            shift.copy(
                status = "closed",
                countedCash = countedCash,
                variance = variance,
                closedAtEpoch = System.currentTimeMillis(),
                notes = notes.ifBlank { shift.notes }
            )
        )
        return OpResult.Success("Shift clôturé — écart : $variance FCFA")
    }

    // ── Expenses, Staff & Guest Service Requests ──────────────────────────────

    suspend fun addExpense(accommodationId: String, category: String, description: String, amount: Long, date: String, actorName: String) {
        dao.insertExpense(
            ExpenseEntity(
                id = "exp_${UUID.randomUUID().toString().take(8)}",
                accommodationId = accommodationId,
                category = category,
                description = description,
                amount = amount,
                expenseDate = date
            )
        )
        logAudit("expense.created", "expense", "Dépense $description ($amount FCFA)", actorName)
    }

    suspend fun deleteExpense(expense: ExpenseEntity) {
        dao.deleteExpense(expense)
    }

    suspend fun saveStaff(member: StaffEntity, isNew: Boolean, actorName: String) {
        if (isNew) {
            dao.insertStaff(member)
            logAudit("employee.created", "employee", "Employé ajouté : ${member.fullName}", actorName)
        } else {
            dao.updateStaff(member)
            logAudit("employee.updated", "employee", "Employé mis à jour : ${member.fullName}", actorName)
        }
    }

    suspend fun deleteStaff(member: StaffEntity, actorName: String) {
        dao.deleteStaff(member)
        logAudit("employee.deleted", "employee", "Employé supprimé : ${member.fullName}", actorName)
    }

    suspend fun submitGuestServiceRequest(booking: BookingEntity, clientName: String, roomNumber: String, type: String, requestedDate: String?, message: String) {
        dao.insertServiceRequest(
            ServiceRequestEntity(
                id = "sr_${UUID.randomUUID().toString().take(8)}",
                bookingId = booking.id,
                clientName = clientName,
                roomNumber = roomNumber,
                requestType = type,
                requestedDate = requestedDate,
                message = message,
                status = "pending"
            )
        )
    }

    suspend fun processServiceRequest(request: ServiceRequestEntity, approve: Boolean, booking: BookingEntity?, actorName: String): OpResult {
        if (approve && request.requestType == "extension" && booking != null && !request.requestedDate.isNullOrBlank()) {
            val res = extendBooking(booking, request.requestedDate, actorName)
            if (res is OpResult.Error) return res
        }
        dao.updateServiceRequest(request.copy(status = if (approve) "approved" else "rejected"))
        return OpResult.Success(if (approve) "Demande approuvée" else "Demande refusée")
    }

    suspend fun activateBoostExpress(acc: AccommodationEntity, days: Int, actorName: String) {
        dao.updateAccommodation(acc.copy(boostExpressDaysRemaining = acc.boostExpressDaysRemaining + days))
        logAudit("settings.updated", "trouvetou", "Boost Express $days j activé sur ${acc.name}", actorName)
    }
}

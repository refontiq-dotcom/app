package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "accommodations")
data class AccommodationEntity(
    @PrimaryKey val id: String,
    val name: String,
    val accommodationType: String = "residence", // "residence" | "hotel"
    val address: String = "",
    val city: String = "Abidjan",
    val country: String = "Côte d'Ivoire",
    val currency: String = "XOF",
    val currencySymbol: String = "FCFA",
    val contactPhone: String = "",
    val isPermanentlyBoosted: Boolean = false,
    val boostExpressDaysRemaining: Int = 0,
    val touristTaxEnabled: Boolean = false,
    val touristTaxRate: Double = 0.0,
    val wifiName: String = "",
    val wifiPassword: String = "",
    val checkinNote: String = "Arrivée à partir de 14h00. Merci de présenter une pièce d'identité.",
    val emergencyPhone: String = "+225 07 00 00 00 00"
)

@Entity(tableName = "room_types")
data class RoomTypeEntity(
    @PrimaryKey val id: String,
    val accommodationId: String,
    val name: String,
    val description: String = "",
    val basePrice: Long,
    val capacity: Int = 2,
    val surfaceM2: Int? = null,
    val amenitiesCsv: String = "Wi-Fi,Climatisation,TV Smart",
    val isListedOnTrouvetou: Boolean = true,
    val checkOutTime: String = "11:00"
)

@Entity(tableName = "rooms")
data class RoomEntity(
    @PrimaryKey val id: String,
    val accommodationId: String,
    val roomTypeId: String,
    val roomNumber: String,
    val floor: Int = 1,
    val status: String = "available", // "available" | "occupied" | "cleaning" | "maintenance" | "alert"
    val notes: String = ""
)

@Entity(tableName = "clients")
data class ClientEntity(
    @PrimaryKey val id: String,
    val fullName: String,
    val phone: String = "",
    val email: String = "",
    val idType: String = "CNI",
    val idNumber: String = "",
    val nationality: String = "Ivoirienne",
    val address: String = "",
    val emergencyContact: String = "",
    val notes: String = "",
    val scoreTier: String = "bon", // "excellent" | "bon" | "moyen" | "a_surveiller" | "mauvais"
    val reliabilityScore: Int = 82
)

@Entity(tableName = "bookings")
data class BookingEntity(
    @PrimaryKey val id: String,
    val accommodationId: String,
    val roomId: String,
    val clientId: String,
    val bookingCode: String,
    val status: String = "confirmed", // "confirmed" | "checked_in" | "checked_out" | "cancelled" | "no_show"
    val checkInDate: String,
    val checkOutDate: String,
    val checkInTime: String = "14:00",
    val checkOutTime: String = "11:00",
    val basePrice: Long,
    val negotiatedPrice: Long,
    val nightsCount: Int,
    val touristTaxAmount: Long = 0L,
    val totalAmount: Long,
    val amountPaid: Long = 0L,
    val paymentStatus: String = "unpaid", // "unpaid" | "partial" | "paid"
    val numberOfGuests: Int = 1,
    val specialRequests: String = "",
    val source: String = "manual", // "manual" | "external" | "trouvetou"
    val isThirdParty: Boolean = false,
    val occupantName: String = "",
    val occupantPhone: String = "",
    val createdAtEpoch: Long = System.currentTimeMillis()
)

@Entity(tableName = "payments")
data class PaymentEntity(
    @PrimaryKey val id: String,
    val bookingId: String? = null,
    val shiftId: String? = null,
    val amount: Long,
    val paymentMethod: String = "cash", // "cash" | "mobile_money" | "bank" | "pi_spi" | "other"
    val mobileMoneyOperator: String = "", // "wave" | "orange_money" | "mtn" | "moov" | ""
    val operationType: String = "booking_payment", // "booking_payment" | "manual_in" | "manual_out"
    val notes: String = "",
    val paidAtEpoch: Long = System.currentTimeMillis()
)

@Entity(tableName = "cleaning_tasks")
data class CleaningTaskEntity(
    @PrimaryKey val id: String,
    val accommodationId: String,
    val roomId: String,
    val roomNumber: String,
    val roomTypeName: String,
    val status: String = "pending", // "pending" | "claimed" | "in_progress" | "done" | "expired"
    val isCheckoutCleaning: Boolean = true,
    val claimedByUserId: String? = null,
    val claimedByName: String? = null,
    val priority: Int = 1,
    val notes: String = "",
    val createdAtEpoch: Long = System.currentTimeMillis(),
    val claimedAtEpoch: Long? = null,
    val completedAtEpoch: Long? = null
)

@Entity(tableName = "shifts")
data class ShiftEntity(
    @PrimaryKey val id: String,
    val accommodationId: String,
    val receptionistId: String,
    val receptionistName: String,
    val status: String = "open", // "open" | "closed"
    val openingCash: Long = 0L,
    val expectedCash: Long = 0L,
    val countedCash: Long? = null,
    val variance: Long? = null,
    val openedAtEpoch: Long = System.currentTimeMillis(),
    val closedAtEpoch: Long? = null,
    val notes: String = ""
)

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey val id: String,
    val accommodationId: String,
    val category: String, // "salaries" | "utilities" | "maintenance" | "supplies" | "marketing" | "rent" | "taxes" | "other"
    val description: String,
    val amount: Long,
    val expenseDate: String,
    val createdAtEpoch: Long = System.currentTimeMillis()
)

@Entity(tableName = "invoices")
data class InvoiceEntity(
    @PrimaryKey val id: String,
    val bookingId: String,
    val invoiceNumber: String,
    val clientName: String,
    val roomNumber: String,
    val subtotal: Long,
    val taxAmount: Long,
    val totalAmount: Long,
    val amountPaid: Long,
    val status: String = "draft", // "draft" | "sent" | "paid" | "partial" | "cancelled"
    val issuedDate: String
)

@Entity(tableName = "staff")
data class StaffEntity(
    @PrimaryKey val id: String,
    val accommodationId: String,
    val fullName: String,
    val phone: String,
    val email: String = "",
    val role: String, // "admin_residence" | "receptionniste" | "menagere"
    val pinCode: String = "1234",
    val isActive: Boolean = true,
    val contractType: String = "cdi", // "cdi" | "cdd" | "stage" | "journalier" | "prestataire"
    val position: String = "",
    val baseSalary: Long = 0L,
    val cnpsNumber: String = "",
    val hireDate: String = "2026-01-15",
    val hrStatus: String = "active" // "active" | "on_leave" | "terminated"
)

@Entity(tableName = "service_requests")
data class ServiceRequestEntity(
    @PrimaryKey val id: String,
    val bookingId: String,
    val clientName: String,
    val roomNumber: String,
    val requestType: String, // "cleaning" | "linen" | "assistance" | "extension"
    val requestedDate: String? = null,
    val message: String = "",
    val status: String = "pending", // "pending" | "approved" | "rejected" | "completed"
    val createdAtEpoch: Long = System.currentTimeMillis()
)

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey val id: String,
    val action: String,
    val entityType: String,
    val summary: String,
    val actorName: String,
    val createdAtEpoch: Long = System.currentTimeMillis()
)

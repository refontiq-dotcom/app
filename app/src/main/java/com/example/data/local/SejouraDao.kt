package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow

@Dao
interface SejouraDao {
    // Accommodations
    @Query("SELECT * FROM accommodations ORDER BY name ASC")
    fun observeAccommodations(): Flow<List<AccommodationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccommodation(item: AccommodationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccommodations(items: List<AccommodationEntity>)

    @Update
    suspend fun updateAccommodation(item: AccommodationEntity)

    @Delete
    suspend fun deleteAccommodation(item: AccommodationEntity)

    // RoomTypes
    @Query("SELECT * FROM room_types ORDER BY basePrice ASC")
    fun observeRoomTypes(): Flow<List<RoomTypeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoomType(item: RoomTypeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoomTypes(items: List<RoomTypeEntity>)

    @Update
    suspend fun updateRoomType(item: RoomTypeEntity)

    // Rooms
    @Query("SELECT * FROM rooms ORDER BY roomNumber ASC")
    fun observeRooms(): Flow<List<RoomEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoom(item: RoomEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRooms(items: List<RoomEntity>)

    @Update
    suspend fun updateRoom(item: RoomEntity)

    @Query("UPDATE rooms SET status = :status WHERE id = :roomId")
    suspend fun updateRoomStatus(roomId: String, status: String)

    // Clients
    @Query("SELECT * FROM clients ORDER BY fullName ASC")
    fun observeClients(): Flow<List<ClientEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClient(item: ClientEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClients(items: List<ClientEntity>)

    @Update
    suspend fun updateClient(item: ClientEntity)

    // Bookings
    @Query("SELECT * FROM bookings ORDER BY createdAtEpoch DESC")
    fun observeBookings(): Flow<List<BookingEntity>>

    @Query("SELECT * FROM bookings WHERE roomId = :roomId AND status IN ('confirmed', 'checked_in')")
    suspend fun getActiveBookingsForRoom(roomId: String): List<BookingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBooking(item: BookingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookings(items: List<BookingEntity>)

    @Update
    suspend fun updateBooking(item: BookingEntity)

    // Payments
    @Query("SELECT * FROM payments ORDER BY paidAtEpoch DESC")
    fun observePayments(): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments WHERE bookingId = :bookingId ORDER BY paidAtEpoch DESC")
    suspend fun getPaymentsForBooking(bookingId: String): List<PaymentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(item: PaymentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayments(items: List<PaymentEntity>)

    // Cleaning Tasks
    @Query("SELECT * FROM cleaning_tasks ORDER BY priority DESC, createdAtEpoch DESC")
    fun observeCleaningTasks(): Flow<List<CleaningTaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCleaningTask(item: CleaningTaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCleaningTasks(items: List<CleaningTaskEntity>)

    @Update
    suspend fun updateCleaningTask(item: CleaningTaskEntity)

    // Shifts
    @Query("SELECT * FROM shifts ORDER BY openedAtEpoch DESC")
    fun observeShifts(): Flow<List<ShiftEntity>>

    @Query("SELECT * FROM shifts WHERE status = 'open' LIMIT 1")
    suspend fun getOpenShift(): ShiftEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShift(item: ShiftEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShifts(items: List<ShiftEntity>)

    @Update
    suspend fun updateShift(item: ShiftEntity)

    // Expenses
    @Query("SELECT * FROM expenses ORDER BY expenseDate DESC, createdAtEpoch DESC")
    fun observeExpenses(): Flow<List<ExpenseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(item: ExpenseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpenses(items: List<ExpenseEntity>)

    @Delete
    suspend fun deleteExpense(item: ExpenseEntity)

    // Invoices
    @Query("SELECT * FROM invoices ORDER BY issuedDate DESC")
    fun observeInvoices(): Flow<List<InvoiceEntity>>

    @Query("SELECT * FROM invoices WHERE bookingId = :bookingId LIMIT 1")
    suspend fun getInvoiceForBooking(bookingId: String): InvoiceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoice(item: InvoiceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoices(items: List<InvoiceEntity>)

    @Update
    suspend fun updateInvoice(item: InvoiceEntity)

    // Staff & HR
    @Query("SELECT * FROM staff ORDER BY fullName ASC")
    fun observeStaff(): Flow<List<StaffEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStaff(item: StaffEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStaffList(items: List<StaffEntity>)

    @Update
    suspend fun updateStaff(item: StaffEntity)

    @Delete
    suspend fun deleteStaff(item: StaffEntity)

    // Service Requests (Guest Stay Portal)
    @Query("SELECT * FROM service_requests ORDER BY createdAtEpoch DESC")
    fun observeServiceRequests(): Flow<List<ServiceRequestEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertServiceRequest(item: ServiceRequestEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertServiceRequests(items: List<ServiceRequestEntity>)

    @Update
    suspend fun updateServiceRequest(item: ServiceRequestEntity)

    // Audit Logs
    @Query("SELECT * FROM audit_logs ORDER BY createdAtEpoch DESC LIMIT 120")
    fun observeAuditLogs(): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(item: AuditLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLogs(items: List<AuditLogEntity>)

    @Query("SELECT COUNT(*) FROM accommodations")
    suspend fun countAccommodations(): Int
}

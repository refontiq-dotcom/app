package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.*
import java.time.LocalDate

@Database(
    entities = [
        AccommodationEntity::class,
        RoomTypeEntity::class,
        RoomEntity::class,
        ClientEntity::class,
        BookingEntity::class,
        PaymentEntity::class,
        CleaningTaskEntity::class,
        ShiftEntity::class,
        ExpenseEntity::class,
        InvoiceEntity::class,
        StaffEntity::class,
        ServiceRequestEntity::class,
        AuditLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun sejouraDao(): SejouraDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "sejoura_db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build()
                INSTANCE = instance
                instance
            }
        }
    }
}

object SeedData {
    suspend fun populateIfEmpty(dao: SejouraDao) {
        if (dao.countAccommodations() > 0) return

        val today = LocalDate.now()
        val dMinus2 = today.minusDays(2).toString()
        val dMinus1 = today.minusDays(1).toString()
        val d0 = today.toString()
        val dPlus1 = today.plusDays(1).toString()
        val dPlus2 = today.plusDays(2).toString()
        val dPlus3 = today.plusDays(3).toString()
        val dPlus4 = today.plusDays(4).toString()
        val now = System.currentTimeMillis()

        val accommodations = listOf(
            AccommodationEntity(
                id = "acc_palm",
                name = "Résidence Palm Beach",
                accommodationType = "residence",
                address = "Rue des Jardins, Cocody",
                city = "Abidjan",
                country = "Côte d'Ivoire",
                currency = "XOF",
                currencySymbol = "FCFA",
                contactPhone = "+225 07 48 12 34 56",
                isPermanentlyBoosted = true,
                touristTaxEnabled = true,
                touristTaxRate = 1000.0,
                wifiName = "PalmBeach_Guest_5G",
                wifiPassword = "Palm2026!",
                checkinNote = "Remise des clés à la réception 24h/24. Piscine ouverte de 7h à 22h.",
                emergencyPhone = "+225 07 48 12 34 00"
            ),
            AccommodationEntity(
                id = "acc_riviera",
                name = "Hôtel Riviera Étoile",
                accommodationType = "hotel",
                address = "Quartier France, Bord de Lagune",
                city = "Grand-Bassam",
                country = "Côte d'Ivoire",
                currency = "XOF",
                currencySymbol = "FCFA",
                contactPhone = "+225 05 04 98 76 54",
                isPermanentlyBoosted = false,
                boostExpressDaysRemaining = 3,
                touristTaxEnabled = false,
                wifiName = "Riviera_WiFi",
                wifiPassword = "EtoileBassam",
                checkinNote = "Petit-déjeuner inclus servi en terrasse de 6h30 à 10h00.",
                emergencyPhone = "+225 05 04 98 76 00"
            )
        )

        val roomTypes = listOf(
            RoomTypeEntity("rt_studio", "acc_palm", "Studio Confort", "Studio climatisé avec kitchenette équipée et balcon.", 35_000, 2, 28, "Wi-Fi,Climatisation,Kitchenette,TV Smart", true, "11:00"),
            RoomTypeEntity("rt_suite", "acc_palm", "Suite Exécutive", "Suite spacieuse avec salon privé, bureau et vue piscine.", 65_000, 3, 48, "Wi-Fi,Climatisation,Salon privé,Piscine,Coffre-fort", true, "12:00"),
            RoomTypeEntity("rt_duplex", "acc_palm", "Duplex Famille", "Duplex 2 chambres idéal pour séjours longue durée.", 95_000, 4, 75, "Wi-Fi,Climatisation,2 Chambres,Cuisine,Parking", true, "12:00"),
            RoomTypeEntity("rt_std", "acc_riviera", "Chambre Standard", "Chambre lumineuse à deux pas de la lagune.", 28_000, 2, 22, "Wi-Fi,Climatisation,Petit-déjeuner", true, "11:00"),
            RoomTypeEntity("rt_villa", "acc_riviera", "Suite Lagune", "Suite panoramique face à la mer avec terrasse privée.", 78_000, 3, 55, "Wi-Fi,Climatisation,Vue Lagune,Terrasse,Room Service", true, "12:00")
        )

        val rooms = listOf(
            RoomEntity("rm_101", "acc_palm", "rt_studio", "101", 1, "occupied"),
            RoomEntity("rm_102", "acc_palm", "rt_studio", "102", 1, "available"),
            RoomEntity("rm_103", "acc_palm", "rt_studio", "103", 1, "cleaning"),
            RoomEntity("rm_201", "acc_palm", "rt_suite", "201", 2, "occupied"),
            RoomEntity("rm_202", "acc_palm", "rt_suite", "202", 2, "available"),
            RoomEntity("rm_203", "acc_palm", "rt_suite", "203", 2, "alert", "Climatiseur à vérifier"),
            RoomEntity("rm_301", "acc_palm", "rt_duplex", "301", 3, "occupied"),
            RoomEntity("rm_302", "acc_palm", "rt_duplex", "302", 3, "available"),
            RoomEntity("rm_b01", "acc_riviera", "rt_std", "B01", 1, "occupied"),
            RoomEntity("rm_b02", "acc_riviera", "rt_std", "B02", 1, "available"),
            RoomEntity("rm_b03", "acc_riviera", "rt_villa", "B03", 2, "cleaning"),
            RoomEntity("rm_b04", "acc_riviera", "rt_villa", "B04", 2, "available")
        )

        val clients = listOf(
            ClientEntity("cl_1", "Kouadio Jean-Marc", "+225 07 58 22 11 04", "jm.kouadio@gmail.com", "CNI", "CI-00492819", "Ivoirienne", "Cocody Angré", "+225 07 00 11 22 33", "Client régulier", "excellent", 96),
            ClientEntity("cl_2", "Diallo Aminata", "+221 77 654 32 10", "aminata.diallo@orange.sn", "Passeport", "SN-8821045", "Sénégalaise", "Dakar Plateau", "", "Préfère étage calme", "excellent", 94),
            ClientEntity("cl_3", "Bamba Ibrahim", "+225 05 66 77 88 99", "ibrahim.bamba@yahoo.fr", "CNI", "CI-01928374", "Ivoirienne", "Marcory Zone 4", "", "", "bon", 82),
            ClientEntity("cl_4", "Mensah Akossiwa", "+228 90 12 34 56", "akossiwa.m@gmail.com", "Passeport", "TG-552910", "Togolaise", "Lomé", "", "", "bon", 79),
            ClientEntity("cl_5", "Traoré Seydou", "+225 01 44 55 66 77", "", "CNI", "CI-08371625", "Ivoirienne", "Yopougon", "", "Paiement en deux tranches", "a_surveiller", 58),
            ClientEntity("cl_6", "N'Guessan Clarisse", "+225 07 89 10 20 30", "clarisse.ng@outlook.com", "CNI", "CI-09123456", "Ivoirienne", "Plateau", "", "Séjour corporate", "excellent", 91)
        )

        val bookings = listOf(
            BookingEntity("bk_1", "acc_palm", "rm_101", "cl_1", "SJ-260001", "checked_in", dMinus2, d0, "14:00", "11:00", 35_000, 35_000, 2, 2_000, 72_000, 72_000, "paid", 1, "Départ prévu ce matin", "manual", createdAtEpoch = now - 86_400_000 * 2),
            BookingEntity("bk_2", "acc_palm", "rm_201", "cl_2", "SJ-260002", "checked_in", dMinus1, dPlus2, "14:00", "12:00", 65_000, 60_000, 3, 3_000, 183_000, 100_000, "partial", 2, "Berceau demandé", "trouvetou", createdAtEpoch = now - 86_400_000),
            BookingEntity("bk_3", "acc_palm", "rm_301", "cl_5", "SJ-260003", "checked_in", dMinus2, dMinus1, "14:00", "12:00", 95_000, 95_000, 1, 1_000, 96_000, 50_000, "partial", 3, "Dépassement à vérifier", "manual", createdAtEpoch = now - 86_400_000 * 2),
            BookingEntity("bk_4", "acc_palm", "rm_102", "cl_3", "SJ-260004", "confirmed", d0, dPlus3, "14:00", "11:00", 35_000, 35_000, 3, 3_000, 108_000, 35_000, "partial", 1, "Arrivée prévue à 15h", "trouvetou", createdAtEpoch = now - 43_200_000),
            BookingEntity("bk_5", "acc_palm", "rm_202", "cl_6", "SJ-260005", "confirmed", d0, dPlus2, "14:00", "12:00", 65_000, 65_000, 2, 2_000, 132_000, 0, "unpaid", 2, "", "external", createdAtEpoch = now - 21_600_000),
            BookingEntity("bk_6", "acc_riviera", "rm_b01", "cl_4", "SJ-260006", "checked_in", dMinus1, dPlus1, "14:00", "11:00", 28_000, 28_000, 2, 0, 56_000, 56_000, "paid", 1, "", "manual", createdAtEpoch = now - 86_400_000),
            BookingEntity("bk_7", "acc_riviera", "rm_b04", "cl_1", "SJ-260007", "confirmed", dPlus1, dPlus4, "14:00", "12:00", 78_000, 75_000, 3, 0, 225_000, 0, "unpaid", 2, "Vue lagune", "manual", createdAtEpoch = now - 10_000_000)
        )

        val staff = listOf(
            StaffEntity("st_admin", "acc_palm", "Koné Moussa", "+225 07 48 12 34 56", "moussa.kone@sejoura.com", "admin_residence", "0000", true, "cdi", "Directeur d'Exploitation", 450_000, "CNPS-CI-99210", "2024-03-01", "active"),
            StaffEntity("st_rec1", "acc_palm", "Yao Adjoua", "+225 07 11 22 33 44", "adjoua.yao@palmbeach.ci", "receptionniste", "1234", true, "cdi", "Chef Réceptionniste", 185_000, "CNPS-CI-10422", "2025-01-10", "active"),
            StaffEntity("st_rec2", "acc_riviera", "Touré Mariam", "+225 05 22 33 44 55", "", "receptionniste", "2580", true, "cdd", "Réceptionniste", 150_000, "CNPS-CI-10893", "2025-09-01", "active"),
            StaffEntity("st_men1", "acc_palm", "Coulibaly Fatou", "+225 01 33 44 55 66", "", "menagere", "4321", true, "cdi", "Gouvernante", 120_000, "CNPS-CI-11204", "2024-11-15", "active"),
            StaffEntity("st_men2", "acc_palm", "Ouattara Salimata", "+225 07 77 88 99 00", "", "menagere", "1111", true, "journalier", "Agent d'entretien", 95_000, "", "2026-02-01", "active")
        )

        val shifts = listOf(
            ShiftEntity(
                id = "sh_open",
                accommodationId = "acc_palm",
                receptionistId = "st_rec1",
                receptionistName = "Yao Adjoua",
                status = "open",
                openingCash = 25_000,
                expectedCash = 75_000,
                openedAtEpoch = now - 14_400_000,
                notes = "Relève du matin"
            ),
            ShiftEntity(
                id = "sh_closed1",
                accommodationId = "acc_palm",
                receptionistId = "st_rec1",
                receptionistName = "Yao Adjoua",
                status = "closed",
                openingCash = 25_000,
                expectedCash = 97_000,
                countedCash = 97_000,
                variance = 0,
                openedAtEpoch = now - 86_400_000 - 28_800_000,
                closedAtEpoch = now - 86_400_000,
                notes = "Caisse conforme à la clôture"
            )
        )

        val payments = listOf(
            PaymentEntity("pay_1", "bk_1", "sh_closed1", 72_000, "cash", "", "booking_payment", "Règlement complet séjour", now - 86_400_000 * 2),
            PaymentEntity("pay_2", "bk_2", "sh_open", 100_000, "mobile_money", "wave", "booking_payment", "Acompte Wave", now - 7_200_000),
            PaymentEntity("pay_3", "bk_3", "sh_open", 50_000, "cash", "", "booking_payment", "Acompte espèces", now - 10_800_000),
            PaymentEntity("pay_4", "bk_4", "sh_open", 35_000, "mobile_money", "orange_money", "booking_payment", "Acompte 1ère nuit", now - 3_600_000),
            PaymentEntity("pay_5", "bk_6", "sh_closed1", 56_000, "mobile_money", "mtn", "booking_payment", "MTN MoMo", now - 86_400_000)
        )

        val cleaningTasks = listOf(
            CleaningTaskEntity("ct_1", "acc_palm", "rm_103", "103", "Studio Confort", "pending", true, priority = 2, notes = "Check-out ce matin, arrivée prévue à 14h", createdAtEpoch = now - 3_600_000),
            CleaningTaskEntity("ct_2", "acc_palm", "rm_201", "201", "Suite Exécutive", "claimed", false, "st_men1", "Coulibaly Fatou", 1, "Rafraîchissement draps", createdAtEpoch = now - 5_400_000, claimedAtEpoch = now - 1_800_000),
            CleaningTaskEntity("ct_3", "acc_riviera", "rm_b03", "B03", "Suite Lagune", "pending", true, priority = 1, notes = "Nettoyage complet suite départ", createdAtEpoch = now - 2_400_000),
            CleaningTaskEntity("ct_4", "acc_palm", "rm_102", "102", "Studio Confort", "done", true, "st_men2", "Ouattara Salimata", 1, "Prête pour arrivée", createdAtEpoch = now - 18_000_000, claimedAtEpoch = now - 14_400_000, completedAtEpoch = now - 10_800_000)
        )

        val expenses = listOf(
            ExpenseEntity("exp_1", "acc_palm", "utilities", "Facture CIE Électricité", 145_000, dMinus2, now - 86_400_000 * 2),
            ExpenseEntity("exp_2", "acc_palm", "supplies", "Produits d'entretien & linge", 42_500, dMinus1, now - 86_400_000),
            ExpenseEntity("exp_3", "acc_palm", "maintenance", "Entretien climatisation ch. 203", 25_000, d0, now - 7_200_000),
            ExpenseEntity("exp_4", "acc_riviera", "salaries", "Prime hebdomadaire équipe", 85_000, dMinus1, now - 86_400_000)
        )

        val invoices = listOf(
            InvoiceEntity("inv_1", "bk_1", "FAC-2026-0001", "Kouadio Jean-Marc", "101", 70_000, 2_000, 72_000, 72_000, "paid", dMinus2),
            InvoiceEntity("inv_2", "bk_2", "FAC-2026-0002", "Diallo Aminata", "201", 180_000, 3_000, 183_000, 100_000, "partial", dMinus1),
            InvoiceEntity("inv_3", "bk_4", "FAC-2026-0003", "Bamba Ibrahim", "102", 105_000, 3_000, 108_000, 35_000, "partial", d0),
            InvoiceEntity("inv_4", "bk_6", "FAC-2026-0004", "Mensah Akossiwa", "B01", 56_000, 0, 56_000, 56_000, "paid", dMinus1)
        )

        val serviceRequests = listOf(
            ServiceRequestEntity("sr_1", "bk_2", "Diallo Aminata", "201", "linen", null, "2 serviettes supplémentaires svp", "pending", now - 3_000_000),
            ServiceRequestEntity("sr_2", "bk_2", "Diallo Aminata", "201", "extension", dPlus3, "Prolongation souhaitée d'une nuit", "pending", now - 1_500_000)
        )

        val auditLogs = listOf(
            AuditLogEntity("log_1", "booking.checked_in", "booking", "Check-in effectué ch. 201 pour Diallo Aminata", "Yao Adjoua", now - 86_400_000),
            AuditLogEntity("log_2", "booking.payment_recorded", "payment", "Encaissement Wave de 100 000 FCFA (SJ-260002)", "Yao Adjoua", now - 7_200_000),
            AuditLogEntity("log_3", "expense.created", "expense", "Dépense enregistrée : Entretien climatisation (25 000 FCFA)", "Koné Moussa", now - 7_200_000),
            AuditLogEntity("log_4", "booking.created", "booking", "Réservation créée SJ-260005 pour N'Guessan Clarisse", "Koné Moussa", now - 21_600_000)
        )

        dao.insertAccommodations(accommodations)
        dao.insertRoomTypes(roomTypes)
        dao.insertRooms(rooms)
        dao.insertClients(clients)
        dao.insertBookings(bookings)
        dao.insertStaffList(staff)
        dao.insertShifts(shifts)
        dao.insertPayments(payments)
        dao.insertCleaningTasks(cleaningTasks)
        dao.insertExpenses(expenses)
        dao.insertInvoices(invoices)
        dao.insertServiceRequests(serviceRequests)
        dao.insertAuditLogs(auditLogs)
    }
}

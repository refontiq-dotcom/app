package com.example.domain

import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong

// ─── Currency & Country Engine ────────────────────────────────────────────────

data class CountryConfig(
    val code: String,
    val name: String,
    val phoneCode: String,
    val currency: String,
    val currencySymbol: String,
    val flag: String,
    val defaultLang: String
)

data class CurrencyInfo(
    val code: String,
    val symbol: String,
    val label: String,
    val rateFromXof: Double,
    val decimals: Int = 0
)

object CurrencyEngine {
    val SUPPORTED_COUNTRIES = listOf(
        CountryConfig("CI", "Côte d'Ivoire", "+225", "XOF", "FCFA", "🇨🇮", "fr"),
        CountryConfig("SN", "Sénégal", "+221", "XOF", "FCFA", "🇸🇳", "fr"),
        CountryConfig("BJ", "Bénin", "+229", "XOF", "FCFA", "🇧🇯", "fr"),
        CountryConfig("BF", "Burkina Faso", "+226", "XOF", "FCFA", "🇧🇫", "fr"),
        CountryConfig("TG", "Togo", "+228", "XOF", "FCFA", "🇹🇬", "fr"),
        CountryConfig("ML", "Mali", "+223", "XOF", "FCFA", "🇲🇱", "fr"),
        CountryConfig("CM", "Cameroun", "+237", "XAF", "FCFA", "🇨🇲", "fr"),
        CountryConfig("GN", "Guinée", "+224", "GNF", "FG", "🇬🇳", "fr"),
        CountryConfig("NG", "Nigeria", "+234", "NGN", "₦", "🇳🇬", "en"),
        CountryConfig("GH", "Ghana", "+233", "GHS", "₵", "🇬🇭", "en"),
        CountryConfig("MA", "Maroc", "+212", "MAD", "DH", "🇲🇦", "fr"),
        CountryConfig("KE", "Kenya", "+254", "KES", "KSh", "🇰🇪", "en")
    )

    val SUPPORTED_CURRENCIES = listOf(
        CurrencyInfo("XOF", "FCFA", "Franc CFA UEMOA (XOF)", 1.0, 0),
        CurrencyInfo("XAF", "FCFA", "Franc CFA CEMAC (XAF)", 1.0, 0),
        CurrencyInfo("NGN", "₦", "Naira nigérian (NGN)", 2.55, 0),
        CurrencyInfo("GHS", "₵", "Cedi ghanéen (GHS)", 0.024, 2),
        CurrencyInfo("GNF", "FG", "Franc guinéen (GNF)", 14.1, 0),
        CurrencyInfo("MAD", "DH", "Dirham marocain (MAD)", 0.016, 2),
        CurrencyInfo("KES", "KSh", "Shilling kényan (KES)", 0.21, 0),
        CurrencyInfo("EUR", "€", "Euro (EUR)", 1.0 / 655.957, 2),
        CurrencyInfo("USD", "$", "Dollar US (USD)", 1.0 / 605.0, 2)
    )

    fun getCurrency(code: String): CurrencyInfo =
        SUPPORTED_CURRENCIES.find { it.code.equals(code, ignoreCase = true) } ?: SUPPORTED_CURRENCIES.first()

    fun convertFromXof(amountXof: Long, targetCode: String): Double {
        val info = getCurrency(targetCode)
        return amountXof * info.rateFromXof
    }

    fun format(amountXof: Long, currencyCode: String = "XOF", lang: String = "fr"): String {
        val info = getCurrency(currencyCode)
        val converted = convertFromXof(amountXof, currencyCode)
        val locale = if (lang == "en") Locale.US else Locale.FRANCE
        val nf = NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = info.decimals
            maximumFractionDigits = info.decimals
        }
        val formatted = nf.format(converted).replace('\u202F', ' ').replace('\u00A0', ' ')
        return if (info.code == "USD" || info.code == "EUR") "${info.symbol}$formatted" else "$formatted ${info.symbol}"
    }
}

// ─── Dynamic Pricing Engine (Ivory Coast Seasons, Weekends & Holidays) ────────

enum class SeasonType(val labelFr: String, val labelEn: String, val multiplier: Double) {
    LOW("Basse saison", "Low season", 0.90),
    MID("Mi-saison", "Mid season", 1.00),
    HIGH("Haute saison", "High season", 1.25)
}

data class PricingBreakdown(
    val basePrice: Long,
    val season: SeasonType,
    val isWeekend: Boolean,
    val holidayName: String?,
    val occupancyRate: Double,
    val occupancyMultiplier: Double,
    val finalPerNight: Long,
    val totalNights: Int,
    val totalAmount: Long,
    val staticTotal: Long,
    val difference: Long,
    val reasonSummary: String
)

object PricingEngine {
    private val FIXED_HOLIDAYS = mapOf(
        (1 to 1) to "Jour de l'An",
        (5 to 1) to "Fête du Travail",
        (8 to 7) to "Fête de l'Indépendance",
        (8 to 15) to "Assomption",
        (11 to 1) to "Toussaint",
        (11 to 15) to "Journée de la Paix",
        (12 to 25) to "Noël"
    )

    private fun easterDate(year: Int): LocalDate {
        val a = year % 19
        val b = year / 100
        val c = year % 100
        val d = b / 4
        val e = b % 4
        val f = (b + 8) / 25
        val g = (b - f + 1) / 3
        val h = (19 * a + b - d - g + 15) % 30
        val i = c / 4
        val k = c % 4
        val l = (32 + 2 * e + 2 * i - h - k) % 7
        val m = (a + 11 * h + 22 * l) / 451
        val month = (h + l - 7 * m + 114) / 31
        val day = ((h + l - 7 * m + 114) % 31) + 1
        return LocalDate.of(year, month, day)
    }

    fun getHolidayName(date: LocalDate): String? {
        FIXED_HOLIDAYS[date.monthValue to date.dayOfMonth]?.let { return it }
        val easter = easterDate(date.year)
        return when (date) {
            easter.minusDays(2) -> "Vendredi Saint"
            easter.plusDays(39) -> "Ascension"
            easter.plusDays(50) -> "Lundi de Pentecôte"
            else -> null
        }
    }

    fun getSeason(month: Int): SeasonType = when (month) {
        12, 1, 2, 7, 8 -> SeasonType.HIGH
        3, 4, 6, 11 -> SeasonType.MID
        else -> SeasonType.LOW
    }

    fun isWeekend(date: LocalDate): Boolean =
        date.dayOfWeek == DayOfWeek.FRIDAY || date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY

    fun calculateDynamicPrice(
        basePrice: Long,
        checkInDateStr: String,
        checkOutDateStr: String,
        occupancyRate: Double = 0.5
    ): PricingBreakdown {
        val checkIn = runCatching { LocalDate.parse(checkInDateStr) }.getOrElse { LocalDate.now() }
        val checkOut = runCatching { LocalDate.parse(checkOutDateStr) }.getOrElse { checkIn.plusDays(1) }
        val totalNights = max(1, ChronoUnit.DAYS.between(checkIn, checkOut).toInt())

        val season = getSeason(checkIn.monthValue)
        val weekend = isWeekend(checkIn)
        val weekendMult = if (weekend) 1.15 else 1.0
        val holiday = getHolidayName(checkIn)
        val holidayMult = if (holiday != null) 1.30 else 1.0

        val clampedOcc = max(0.0, min(1.0, occupancyRate))
        val occMult = 0.85 + (1.35 - 0.85) * clampedOcc

        val dynamicPerNight = (basePrice * season.multiplier * weekendMult * holidayMult * occMult).roundToLong()
        val totalAmount = dynamicPerNight * totalNights
        val staticTotal = basePrice * totalNights

        val parts = mutableListOf<String>()
        if (season.multiplier != 1.0) {
            val pct = ((season.multiplier - 1.0) * 100).roundToLong()
            parts.add("${season.labelFr} (${if (pct > 0) "+" else ""}$pct%)")
        }
        if (weekend) parts.add("Weekend (+15%)")
        if (holiday != null) parts.add("$holiday (+30%)")
        val occPctDiff = ((occMult - 1.0) * 100).roundToLong()
        if (kotlin.math.abs(occPctDiff) > 2) {
            parts.add("Occupation ${(clampedOcc * 100).roundToLong()}% (${if (occPctDiff > 0) "+" else ""}$occPctDiff%)")
        }

        return PricingBreakdown(
            basePrice = basePrice,
            season = season,
            isWeekend = weekend,
            holidayName = holiday,
            occupancyRate = clampedOcc,
            occupancyMultiplier = occMult,
            finalPerNight = dynamicPerNight,
            totalNights = totalNights,
            totalAmount = totalAmount,
            staticTotal = staticTotal,
            difference = totalAmount - staticTotal,
            reasonSummary = if (parts.isEmpty()) "Tarif standard" else parts.joinToString(" · ")
        )
    }
}

// ─── Smart Cleaning Estimator ─────────────────────────────────────────────────

object CleaningEstimator {
    private val PREMIUM_MULTIPLIERS = listOf(
        "villa" to 1.8,
        "penthouse" to 1.6,
        "duplex" to 1.5,
        "suite" to 1.4,
        "studio" to 0.85,
        "economy" to 0.9
    )

    fun estimateSmartMinutes(
        isCheckout: Boolean,
        surfaceM2: Int?,
        capacity: Int,
        roomTypeName: String,
        previousOverdue: Boolean = false
    ): Int {
        var baseMinutes = if (surfaceM2 != null && surfaceM2 > 0) {
            (surfaceM2 * 1.5).roundToLong().toInt()
        } else {
            val base = if (isCheckout) 40 else 25
            base + max(0, capacity - 2) * 5
        }
        if (isCheckout) {
            baseMinutes = (baseMinutes * 1.5).roundToLong().toInt()
        }
        val lower = roomTypeName.lowercase()
        val mult = PREMIUM_MULTIPLIERS.firstOrNull { lower.contains(it.first) }?.second ?: 1.0
        baseMinutes = (baseMinutes * mult).roundToLong().toInt()
        if (previousOverdue) baseMinutes += 15
        return baseMinutes.coerceIn(15, 120)
    }

    fun formatMinutes(minutes: Int): String {
        if (minutes <= 0) return "0 min"
        val h = minutes / 60
        val m = minutes % 60
        return when {
            h == 0 -> "$m min"
            m == 0 -> "${h}h"
            else -> "${h}h${m.toString().padStart(2, '0')}"
        }
    }

    fun workloadLevel(minutes: Int): String = when {
        minutes >= 120 -> "overloaded"
        minutes >= 60 -> "busy"
        else -> "ok"
    }
}

// ─── Subscription Plans & Feature Gating ──────────────────────────────────────

enum class PlanTier(
    val key: String,
    val label: String,
    val tagline: String,
    val monthlyXof: Long,
    val maxAccommodations: Int?,
    val maxUnits: Int?,
    val maxAccounts: Int?
) {
    ESSENTIEL("essentiel", "Essentiel", "Pour bien démarrer", 9_900, 1, 10, 2),
    CROISSANCE("croissance", "Croissance", "Pour les résidences en expansion", 24_900, 1, 35, 5),
    ENTREPRISE("entreprise", "Entreprise", "Pour les groupes multi-résidences", 54_900, null, null, null);

    val annualXof: Long get() = monthlyXof * 10
}

data class BoostExpressOption(val days: Int, val priceXof: Long, val label: String, val popular: Boolean)

object SubscriptionEngine {
    val EXPRESS_BOOST_OPTIONS = listOf(
        BoostExpressOption(3, 5_000, "3 jours", true),
        BoostExpressOption(7, 10_000, "7 jours", false),
        BoostExpressOption(14, 18_000, "14 jours", false)
    )

    fun fromKey(key: String?): PlanTier = when (key?.lowercase()) {
        "essentiel", "essential", "standard", "free" -> PlanTier.ESSENTIEL
        "croissance", "growth", "pro" -> PlanTier.CROISSANCE
        else -> PlanTier.ENTREPRISE
    }

    fun canAccessFeature(feature: String, tier: PlanTier): Boolean = when (feature) {
        "externalApi", "customRoles", "clientSmartProfile", "advancedStats",
        "multiResidences", "advancedAccounting", "trouvetouBoost" -> tier == PlanTier.ENTREPRISE
        "cleaningModule", "basicAccounting", "clientPortal", "hrModule" ->
            tier == PlanTier.CROISSANCE || tier == PlanTier.ENTREPRISE
        else -> true
    }
}

// ─── Booking & Date Utilities ─────────────────────────────────────────────────

object BookingUtils {
    fun calculateNights(checkInStr: String, checkOutStr: String): Int {
        val inDate = runCatching { LocalDate.parse(checkInStr) }.getOrNull() ?: return 1
        val outDate = runCatching { LocalDate.parse(checkOutStr) }.getOrNull() ?: return 1
        return max(1, ChronoUnit.DAYS.between(inDate, outDate).toInt())
    }

    fun datesOverlap(startA: String, endA: String, startB: String, endB: String): Boolean {
        val a1 = runCatching { LocalDate.parse(startA) }.getOrNull() ?: return false
        val a2 = runCatching { LocalDate.parse(endA) }.getOrNull() ?: return false
        val b1 = runCatching { LocalDate.parse(startB) }.getOrNull() ?: return false
        val b2 = runCatching { LocalDate.parse(endB) }.getOrNull() ?: return false
        return a1.isBefore(b2) && b1.isBefore(a2)
    }

    fun isBookingOverdue(status: String, checkOutDateStr: String, todayStr: String = LocalDate.now().toString()): Boolean {
        if (status != "checked_in") return false
        val out = runCatching { LocalDate.parse(checkOutDateStr) }.getOrNull() ?: return false
        val today = runCatching { LocalDate.parse(todayStr) }.getOrElse { LocalDate.now() }
        return out.isBefore(today) || out.isEqual(today)
    }

    fun generateBookingCode(sequence: Int): String {
        val year = LocalDate.now().year.toString().takeLast(2)
        return "SJ-$year${sequence.toString().padStart(4, '0')}"
    }

    fun generateInvoiceNumber(sequence: Int): String {
        val year = LocalDate.now().year
        return "FAC-$year-${sequence.toString().padStart(4, '0')}"
    }
}

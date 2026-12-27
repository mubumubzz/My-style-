package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class DeliveryDaySlot(
    val date: String,
    val shortLabel: String,
    val bookedPieces: Int,
    val capacity: Int,
    val isFull: Boolean
) {
    val remaining: Int get() = (capacity - bookedPieces).coerceAtLeast(0)
}

data class DeliveryScheduleResult(
    val date: String,
    val activeTailors: Int,
    val effectiveTailors: Int,
    val piecesPerTailor: Int,
    val dailyCapacity: Int,
    val leadDays: Int,
    val bookedOnDate: Int,
    val remainingOnDate: Int,
    val skippedFullDays: List<DeliveryDaySlot>,
    val upcomingDays: List<DeliveryDaySlot>
)

object DeliveryScheduler {
    private val isoFormat: SimpleDateFormat
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private val shortFormat: SimpleDateFormat
        get() = SimpleDateFormat("dd MMM", Locale.US)

    fun activeTailorCount(tailors: List<TailorMaster>): Int =
        tailors.count { it.active }

    fun effectiveTailorCount(tailors: List<TailorMaster>): Int =
        activeTailorCount(tailors).coerceAtLeast(1)

    fun dailyCapacity(tailors: List<TailorMaster>, settings: ShopSettings): Int {
        val perTailor = settings.piecesPerTailorPerDay.coerceIn(1, 50)
        return effectiveTailorCount(tailors) * perTailor
    }

    fun bookedPiecesByDate(
        orders: List<BespokeOrder>,
        excludeOrderId: String? = null
    ): Map<String, Int> {
        val map = mutableMapOf<String, Int>()
        for (order in orders) {
            if (excludeOrderId != null && order.id == excludeOrderId) continue
            if (order.status == OrderStatuses.CANCELLED || order.status == OrderStatuses.REFUNDED) continue
            val key = order.deliveryDate.trim()
            if (key.isEmpty()) continue
            val qty = order.items.sumOf { it.spec.quantity.coerceAtLeast(1) }.coerceAtLeast(0)
            map[key] = (map[key] ?: 0) + qty
        }
        return map
    }

    fun bookedOnDate(
        date: String,
        orders: List<BespokeOrder>,
        excludeOrderId: String? = null
    ): Int {
        val clean = date.trim()
        if (clean.isEmpty()) return 0
        return bookedPiecesByDate(orders, excludeOrderId)[clean] ?: 0
    }

    fun computeSchedule(
        orders: List<BespokeOrder>,
        tailors: List<TailorMaster>,
        settings: ShopSettings,
        requestedQty: Int = 1,
        excludeOrderId: String? = null,
        previewDays: Int = 10,
        baseTimeMillis: Long = System.currentTimeMillis()
    ): DeliveryScheduleResult {
        val activeCount = activeTailorCount(tailors)
        val effTailors = activeCount.coerceAtLeast(1)
        val perTailor = settings.piecesPerTailorPerDay.coerceIn(1, 50)
        val cap = effTailors * perTailor
        val lead = settings.deliveryLeadDays.coerceIn(0, 60)
        val qty = requestedQty.coerceAtLeast(1)
        val bookedMap = bookedPiecesByDate(orders, excludeOrderId)

        val cal = Calendar.getInstance().apply {
            time = Date(baseTimeMillis)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, lead)
        }

        val skipped = mutableListOf<DeliveryDaySlot>()
        val upcoming = mutableListOf<DeliveryDaySlot>()
        var chosenDate: String? = null
        var chosenBooked = 0
        val iso = isoFormat
        val short = shortFormat

        for (offset in 0 until 365) {
            val dStr = iso.format(cal.time)
            val sLabel = short.format(cal.time)
            val booked = bookedMap[dStr] ?: 0
            val slot = DeliveryDaySlot(
                date = dStr,
                shortLabel = sLabel,
                bookedPieces = booked,
                capacity = cap,
                isFull = booked >= cap
            )
            if (offset < previewDays) {
                upcoming.add(slot)
            }
            if (chosenDate == null) {
                // Standard rule: booked + qty must fit inside daily capacity.
                // Edge case: if a single order alone exceeds daily capacity, pick the first empty day.
                val fits = if (qty > cap) booked == 0 else (booked + qty <= cap)
                if (fits) {
                    chosenDate = dStr
                    chosenBooked = booked
                } else {
                    skipped.add(slot)
                }
            }
            if (chosenDate != null && offset >= previewDays - 1) {
                break
            }
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }

        val finalDate = chosenDate ?: upcoming.firstOrNull()?.date ?: daysFromNowStr(lead, baseTimeMillis)
        return DeliveryScheduleResult(
            date = finalDate,
            activeTailors = activeCount,
            effectiveTailors = effTailors,
            piecesPerTailor = perTailor,
            dailyCapacity = cap,
            leadDays = lead,
            bookedOnDate = chosenBooked,
            remainingOnDate = (cap - chosenBooked).coerceAtLeast(0),
            skippedFullDays = skipped,
            upcomingDays = upcoming
        )
    }

    fun daysFromNowStr(daysAhead: Int, baseTimeMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply {
            time = Date(baseTimeMillis)
            add(Calendar.DAY_OF_YEAR, daysAhead)
        }
        return isoFormat.format(cal.time)
    }
}

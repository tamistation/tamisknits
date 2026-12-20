package com.example.tamisknits.features.admin.dashboard

import com.example.tamisknits.models.ClientCustomizationRequest
import com.example.tamisknits.models.CustomizationStatuses
import com.example.tamisknits.models.OrderStatuses
import com.example.tamisknits.models.Orders
import com.example.tamisknits.models.Products
import com.example.tamisknits.models.SupportTickets
import com.example.tamisknits.models.TicketStatuses
import com.example.tamisknits.repository.OrderRepository
import com.example.tamisknits.repository.ProductRepository
import com.example.tamisknits.repository.SupportRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject

// Everything the dashboard reads, live.
data class DashboardData(
    val orders: List<Orders> = emptyList(),
    val products: List<Products> = emptyList(),
    val customRequests: List<ClientCustomizationRequest> = emptyList(),
    val tickets: List<SupportTickets> = emptyList()
)

class DashboardUseCase @Inject constructor(
    private val orderRepository: OrderRepository,
    private val productRepository: ProductRepository,
    private val supportRepository: SupportRepository
) {
    // The existing repositories turn listener errors into empty lists, so this never errors.
    fun observeData(): Flow<DashboardData> = combine(
        orderRepository.getOrders(),
        productRepository.getProducts(),
        supportRepository.getCustomizationRequests(),
        supportRepository.getSupportTickets()
    ) { orders, products, requests, tickets ->
        DashboardData(orders, products, requests.getOrNull().orEmpty(), tickets)
    }

    // Always addressed as "Admin"; the admin's name isn't loaded.
    fun greeting(now: Long): String {
        val hour = calendarAt(now).get(Calendar.HOUR_OF_DAY)
        val part = when {
            hour < 12 -> "Good morning"
            hour < 18 -> "Good afternoon"
            else -> "Good evening"
        }
        return "$part, Admin"
    }

    fun dateLabel(now: Long): String =
        SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(now)

    fun buildStats(data: DashboardData, period: DashboardPeriod, now: Long): DashboardStats {
        val start = periodStart(period, now)
        val inPeriod = { time: Long -> time in start..now }
        val orders = data.orders

        val deliveredInPeriod = orders.filter {
            it.status == OrderStatuses.DELIVERED && inPeriod(deliveryTime(it))
        }
        val revenue = deliveredInPeriod.sumOf { it.totalPrice }
        val createdInPeriod = orders.filter {
            it.status != OrderStatuses.CANCELLED && inPeriod(it.createdAt)
        }
        val pendingCount = orders.count { it.status == OrderStatuses.PENDING }
        val lowStock = lowStockItems(data.products)

        val attention = listOf(
            AttentionItem(AttentionKind.PENDING_ORDERS, pendingCount),
            AttentionItem(
                AttentionKind.DELIVERY_ISSUES,
                // The admin clears deliveryIssue from the order summary once it's handled.
                orders.count { it.deliveryIssue.isNotBlank() }
            ),
            AttentionItem(
                AttentionKind.NEW_CUSTOM_REQUESTS,
                data.customRequests.count { it.status == CustomizationStatuses.PENDING }
            ),
            AttentionItem(
                AttentionKind.OPEN_TICKETS,
                data.tickets.count { it.status in OPEN_TICKET_STATUSES }
            ),
            AttentionItem(AttentionKind.LOW_STOCK, lowStock.size)
        ).filter { it.count > 0 }

        val todayStart = periodStart(DashboardPeriod.TODAY, now)
        return DashboardStats(
            kpis = DashboardKpis(
                revenue = revenue,
                orderCount = createdInPeriod.size,
                averageOrderValue = if (deliveredInPeriod.isEmpty()) null
                else revenue / deliveredInPeriod.size,
                pendingCount = pendingCount
            ),
            attention = attention,
            revenueBars = revenueBars(deliveredInPeriod, period, now),
            bestSellers = bestSellers(createdInPeriod, data.products),
            lowStock = lowStock,
            outForDelivery = orders.count {
                it.status == OrderStatuses.SHIPPED || it.status == OrderStatuses.IN_TRANSIT
            },
            deliveredToday = orders.count {
                it.status == OrderStatuses.DELIVERED && deliveryTime(it) in todayStart..now
            }
        )
    }

    // Orders marked delivered before deliveredAt existed only have updatedAt.
    private fun deliveryTime(order: Orders): Long =
        order.deliveredAt.takeIf { it > 0L } ?: order.updatedAt

    // Today from midnight, this week from Monday, this month from the 1st; all in local time.
    private fun periodStart(period: DashboardPeriod, now: Long): Long {
        val cal = calendarAt(now).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        when (period) {
            DashboardPeriod.TODAY -> Unit
            DashboardPeriod.WEEK -> {
                val daysSinceMonday = (cal.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7
                cal.add(Calendar.DAY_OF_YEAR, -daysSinceMonday)
            }

            DashboardPeriod.MONTH -> cal.set(Calendar.DAY_OF_MONTH, 1)
        }
        return cal.timeInMillis
    }

    // Today: eight 3-hour blocks. Week: Mon..Sun. Month: every day of the month.
    // Future slots are included (as 0) so the axis doesn't change length during the period.
    private fun revenueBars(
        delivered: List<Orders>,
        period: DashboardPeriod,
        now: Long
    ): List<RevenueBar> {
        val start = periodStart(period, now)
        val slotCount: Int
        val slotOf: (Long) -> Int
        val labelOf: (Int) -> String
        when (period) {
            DashboardPeriod.TODAY -> {
                slotCount = 8
                slotOf = { time -> ((time - start) / THREE_HOURS).toInt() }
                labelOf = { slot -> HOUR_LABELS[slot] }
            }

            DashboardPeriod.WEEK -> {
                slotCount = 7
                slotOf = { time -> daysBetween(start, time) }
                val dayFormat = SimpleDateFormat("EEE", Locale.getDefault())
                labelOf = { slot ->
                    dayFormat.format(calendarAt(start).apply {
                        add(
                            Calendar.DAY_OF_YEAR,
                            slot
                        )
                    }.time)
                }
            }

            DashboardPeriod.MONTH -> {
                slotCount = calendarAt(start).getActualMaximum(Calendar.DAY_OF_MONTH)
                slotOf = { time -> daysBetween(start, time) }
                labelOf = { slot -> (slot + 1).toString() }
            }
        }
        val totals = DoubleArray(slotCount)
        delivered.forEach { order ->
            val slot = slotOf(deliveryTime(order))
            if (slot in 0 until slotCount) totals[slot] += order.totalPrice
        }
        return List(slotCount) { RevenueBar(labelOf(it), totals[it]) }
    }

    // Calendar-day difference, so daylight-saving changes don't shift a day.
    private fun daysBetween(start: Long, time: Long): Int {
        val from = calendarAt(start)
        val to = calendarAt(time)
        var days = 0
        while (from.get(Calendar.YEAR) < to.get(Calendar.YEAR) ||
            (from.get(Calendar.YEAR) == to.get(Calendar.YEAR) &&
                    from.get(Calendar.DAY_OF_YEAR) < to.get(Calendar.DAY_OF_YEAR))
        ) {
            from.add(Calendar.DAY_OF_YEAR, 1)
            days++
            if (days > 400) break
        }
        return days
    }

    private fun bestSellers(orders: List<Orders>, products: List<Products>): List<BestSeller> {
        val byId = products.associateBy { it.productId }
        val quantities = mutableMapOf<String, Int>()
        val fallbackNames = mutableMapOf<String, String>()
        val fallbackImages = mutableMapOf<String, String>()
        // Custom bags are made to order: they'd inflate the linked catalog product's sales.
        // (Revenue and order counts still include them.)
        orders.filterNot { it.isCustomOrder }.flatMap { it.items }.forEach { item ->
            val productId = item["productId"] as? String ?: return@forEach
            if (productId.isBlank()) return@forEach
            val quantity = (item["quantity"] as? Number)?.toInt() ?: 0
            quantities[productId] = (quantities[productId] ?: 0) + quantity
            (item["name"] as? String)?.let { fallbackNames.putIfAbsent(productId, it) }
            (item["imageUrl"] as? String)?.let { fallbackImages.putIfAbsent(productId, it) }
        }
        return quantities.entries
            .filter { it.value > 0 }
            .sortedByDescending { it.value }
            .take(BEST_SELLER_COUNT)
            .map { (productId, quantity) ->
                val product = byId[productId]
                BestSeller(
                    productId = productId,
                    name = product?.name?.ifBlank { null } ?: fallbackNames[productId]
                    ?: "Removed product",
                    imageUrl = product?.imageUrl?.ifBlank { null }
                        ?: fallbackImages[productId].orEmpty(),
                    quantity = quantity
                )
            }
    }

    private fun lowStockItems(products: List<Products>): List<LowStockItem> =
        products.flatMap { product ->
            product.variants
                .filter { it.stock <= LOW_STOCK_THRESHOLD }
                .map { variant ->
                    LowStockItem(
                        productId = product.productId,
                        productName = product.name,
                        color = variant.color,
                        size = variant.size,
                        stock = variant.stock
                    )
                }
        }.sortedWith(compareBy<LowStockItem> { it.stock }.thenBy { it.productName })

    private fun calendarAt(millis: Long): Calendar =
        Calendar.getInstance().apply { timeInMillis = millis }

    private companion object {
        const val LOW_STOCK_THRESHOLD = 3
        const val BEST_SELLER_COUNT = 5
        const val THREE_HOURS = 3 * 60 * 60 * 1000L
        val HOUR_LABELS = listOf("12a", "3a", "6a", "9a", "12p", "3p", "6p", "9p")

        // Unresolved tickets: open, legacy pending and active (same rule as the Support tab).
        val OPEN_TICKET_STATUSES = TicketStatuses.UNRESOLVED
    }
}

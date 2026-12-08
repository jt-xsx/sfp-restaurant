package com.cheffoodie.app.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class Role { NONE, CHEF, FOODIE }

enum class OrderStatus(val label: String) {
    PENDING("待接单"),
    ACCEPTED("制作中"),
    DONE("已完成"),
    REJECTED("已拒绝")
}

data class Dish(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val price: Double,
    val category: String,
    val desc: String = "",
    val minutes: Int = 15,
    val art: Int = 0,
    val photo: String? = null,
    val available: Boolean = true
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id); put("name", name); put("price", price)
        put("category", category); put("desc", desc); put("minutes", minutes)
        put("art", art); put("photo", photo ?: JSONObject.NULL); put("available", available)
    }

    companion object {
        fun from(o: JSONObject) = Dish(
            id = o.optString("id"),
            name = o.optString("name"),
            price = o.optDouble("price", 0.0),
            category = o.optString("category"),
            desc = o.optString("desc"),
            minutes = o.optInt("minutes", 15),
            art = o.optInt("art", 0),
            photo = if (o.isNull("photo")) null else o.optString("photo"),
            available = o.optBoolean("available", true)
        )
    }
}

/** 购物车一行：菜品 + 数量 + 这一份的单独备注 */
data class CartLine(
    val dish: Dish,
    val qty: Int,
    val note: String = ""
)

/** 订单里的一项。note 是吃货对这一份菜的单独要求，custom 标记为菜单外的自定义菜 */
data class OrderItem(
    val dishId: String,
    val name: String,
    val price: Double,
    val qty: Int,
    val note: String = "",
    val custom: Boolean = false
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("dishId", dishId); put("name", name); put("price", price); put("qty", qty)
        put("note", note); put("custom", custom)
    }

    companion object {
        fun from(o: JSONObject) = OrderItem(
            dishId = o.optString("dishId"),
            name = o.optString("name"),
            price = o.optDouble("price"),
            qty = o.optInt("qty", 1),
            note = o.optString("note"),
            custom = o.optBoolean("custom", false)
        )
    }
}

data class Order(
    val id: String = UUID.randomUUID().toString().take(8),
    val items: List<OrderItem>,
    val note: String = "",
    val total: Double,
    val status: OrderStatus = OrderStatus.PENDING,
    val rejectReason: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val fromName: String = "吃货",
    val handledAt: Long? = null,
    val stars: Int = 0,
    val reviewText: String = "",
    val reviewedAt: Long? = null
) {
    val count: Int get() = items.sumOf { it.qty }
    val reviewed: Boolean get() = reviewedAt != null

    /** 订单里所有带备注的条目，方便厨师一眼看到要求 */
    val itemNotes: List<OrderItem> get() = items.filter { it.note.isNotBlank() }

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("items", JSONArray().apply { items.forEach { put(it.toJson()) } })
        put("note", note); put("total", total); put("status", status.name)
        put("rejectReason", rejectReason ?: JSONObject.NULL)
        put("createdAt", createdAt); put("fromName", fromName)
        put("handledAt", handledAt ?: JSONObject.NULL)
        put("stars", stars); put("reviewText", reviewText)
        put("reviewedAt", reviewedAt ?: JSONObject.NULL)
    }

    companion object {
        fun from(o: JSONObject): Order {
            val arr = o.optJSONArray("items") ?: JSONArray()
            val list = (0 until arr.length()).map { OrderItem.from(arr.getJSONObject(it)) }
            return Order(
                id = o.optString("id"),
                items = list,
                note = o.optString("note"),
                total = o.optDouble("total"),
                status = runCatching { OrderStatus.valueOf(o.optString("status")) }.getOrDefault(OrderStatus.PENDING),
                rejectReason = if (o.isNull("rejectReason")) null else o.optString("rejectReason"),
                createdAt = o.optLong("createdAt"),
                fromName = o.optString("fromName", "吃货"),
                handledAt = if (o.isNull("handledAt")) null else o.optLong("handledAt"),
                stars = o.optInt("stars", 0),
                reviewText = o.optString("reviewText"),
                reviewedAt = if (o.isNull("reviewedAt")) null else o.optLong("reviewedAt")
            )
        }
    }
}

data class Kitchen(
    val code: String = "",
    val chefName: String = "厨神",
    val isOpen: Boolean = true
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("code", code); put("chefName", chefName); put("isOpen", isOpen)
    }

    companion object {
        fun from(o: JSONObject) = Kitchen(
            o.optString("code"), o.optString("chefName", "厨神"), o.optBoolean("isOpen", true)
        )
    }
}

/** 后端下发的增量事件，用于播放提示音与顶部横幅 */
data class AppEvent(val type: String, val orderId: String?, val at: Long) {
    companion object {
        const val NEW_ORDER = "new_order"
        const val ACCEPTED = "accepted"
        const val REJECTED = "rejected"
        const val DONE = "done"
        const val REVIEWED = "reviewed"
        const val PANTRY_CHANGED = "pantry_changed"
        const val PANTRY_PING = "pantry_ping"
        const val ORDER_DELETED = "order_deleted"

        fun from(o: JSONObject) = AppEvent(
            o.optString("type"), if (o.isNull("orderId")) null else o.optString("orderId"), o.optLong("at")
        )
    }
}

/** 食材库存状态：厨师一眼看出哪些该补了 */
enum class Stock(val label: String) {
    ENOUGH("充足"),
    LOW("不多了"),
    OUT("没了")
}

data class Ingredient(
    val id: String = UUID.randomUUID().toString().take(8),
    val name: String,
    val note: String = "",
    val stock: Stock = Stock.ENOUGH,
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id); put("name", name); put("note", note)
        put("stock", stock.name); put("updatedAt", updatedAt)
    }

    companion object {
        fun from(o: JSONObject) = Ingredient(
            id = o.optString("id"),
            name = o.optString("name"),
            note = o.optString("note"),
            stock = runCatching { Stock.valueOf(o.optString("stock")) }.getOrDefault(Stock.ENOUGH),
            updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
        )
    }
}

/** 吃货催更的那一下：谁催的、什么时候、留了什么话 */
data class PantryPing(
    val at: Long = 0L,
    val by: String = "",
    val note: String = ""
) {
    val active: Boolean get() = at > 0

    fun toJson(): JSONObject = JSONObject().apply {
        put("at", at); put("by", by); put("note", note)
    }

    companion object {
        fun from(o: JSONObject?) = PantryPing(
            at = o?.optLong("at", 0L) ?: 0L,
            by = o?.optString("by").orEmpty(),
            note = o?.optString("note").orEmpty()
        )
    }
}

/** 当前食材清单。updatedAt 是整张清单最后一次被厨师改动的时间 */
data class Pantry(
    val items: List<Ingredient> = emptyList(),
    val updatedAt: Long = 0L,
    val updatedBy: String = "",
    val ping: PantryPing? = null
) {
    val lowCount: Int get() = items.count { it.stock != Stock.ENOUGH }

    fun toJson(): JSONObject = JSONObject().apply {
        put("items", JSONArray().apply { items.forEach { put(it.toJson()) } })
        put("updatedAt", updatedAt)
        put("updatedBy", updatedBy)
        put("ping", ping?.toJson() ?: JSONObject.NULL)
    }

    companion object {
        fun from(o: JSONObject?): Pantry {
            if (o == null) return Pantry()
            val arr = o.optJSONArray("items") ?: JSONArray()
            return Pantry(
                items = (0 until arr.length()).map { Ingredient.from(arr.getJSONObject(it)) },
                updatedAt = o.optLong("updatedAt", 0L),
                updatedBy = o.optString("updatedBy"),
                ping = if (o.isNull("ping")) null else PantryPing.from(o.optJSONObject("ping"))
            )
        }
    }
}

data class KitchenState(
    val kitchen: Kitchen = Kitchen(),
    val dishes: List<Dish> = emptyList(),
    val orders: List<Order> = emptyList(),
    val pantry: Pantry = Pantry(),
    val rev: Long = 0,
    val events: List<AppEvent> = emptyList()
)

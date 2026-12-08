package com.cheffoodie.app

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cheffoodie.app.data.AppEvent
import com.cheffoodie.app.data.CartLine
import com.cheffoodie.app.data.CloudClient
import com.cheffoodie.app.data.Dish
import com.cheffoodie.app.data.Ingredient
import com.cheffoodie.app.data.Kitchen
import com.cheffoodie.app.data.KitchenState
import com.cheffoodie.app.data.LocalStore
import com.cheffoodie.app.data.Order
import com.cheffoodie.app.data.OrderItem
import com.cheffoodie.app.data.OrderStatus
import com.cheffoodie.app.data.Pantry
import com.cheffoodie.app.data.PantryPing
import com.cheffoodie.app.data.Role
import com.cheffoodie.app.data.Stock
import com.cheffoodie.app.data.Sound
import com.cheffoodie.app.ui.Banner
import com.cheffoodie.app.ui.Glyph
import com.cheffoodie.app.ui.Tokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.random.Random

sealed interface Route {
    data object RolePick : Route
    data object Setup : Route
    data object ChefHome : Route
    data object DishList : Route
    data class DishEdit(val dishId: String?) : Route
    data object ChefOrders : Route
    data object Menu : Route
    data class DishDetail(val dishId: String) : Route
    data object Cart : Route
    data object Track : Route
    data object Pantry : Route
    data object Me : Route
}

/** 菜单价格改版号：变了就按新版价重刷一遍种子菜 */
private const val PRICE_VERSION = 2

class AppViewModel(app: Application) : AndroidViewModel(app) {

    val store = LocalStore(app)

    var role by mutableStateOf(store.role)
        private set
    var kitchen by mutableStateOf(store.loadKitchen() ?: Kitchen())
        private set
    var dishes by mutableStateOf(store.loadDishes())
        private set
    var orders by mutableStateOf(store.loadOrders().sortedByDescending { it.createdAt })
        private set
    /** 今天的食材：厨师维护，吃货围观并催更 */
    var pantry by mutableStateOf(store.loadPantry() ?: Pantry())
        private set
    var cart by mutableStateOf<List<CartLine>>(emptyList())
        private set
    var banner by mutableStateOf<Banner?>(null)
        private set
    var nick by mutableStateOf(store.nickName)
        private set
    var soundOn by mutableStateOf(store.soundOn)
        private set
    var serverUrl by mutableStateOf(store.serverUrl)
        private set
    var connected by mutableStateOf(false)
        private set

    /** 开发模式：打开后才出现实验性设置（如把菜品照片传到云端） */
    var devMode by mutableStateOf(store.devMode)
        private set
    var cloudPhotos by mutableStateOf(store.cloudPhotos)
        private set

    /**
     * 开发模式下的暂存改动：改菜、改食材都只落本机，等用户点「同步」再整包推上去。
     * 调菜单的时候一次改十来个价，逐条推会把云端刷得满屏 rev，对端横幅也会炸。
     */
    var dirtyDishes by mutableStateOf<Set<String>>(emptySet())
        private set
    var dirtyPantry by mutableStateOf(false)
        private set
    var syncing by mutableStateOf(false)
        private set

    /** 还有多少处改动没上云（开发模式下才有意义） */
    val pendingSync: Int
        get() = dirtyDishes.size + if (dirtyPantry) 1 else 0

    var stack by mutableStateOf<List<Route>>(initialStack())
        private set

    /** 待填写拒绝原因的订单 id（驱动拒单弹层） */
    var pendingReject by mutableStateOf<String?>(null)

    /** 待评价的订单 id（驱动评价弹层） */
    var pendingReview by mutableStateOf<String?>(null)

    /** 是否正在开「点一道菜单外的菜」弹层 */
    var pendingCustomDish by mutableStateOf(false)

    private var cloud: CloudClient? = if (serverUrl.isNotBlank()) CloudClient(serverUrl) else null
    private var lastRev = 0L
    private var synced = false
    private var polling = false

    init {
        migratePrices()
        seedPantryIfEmpty()
        startPolling()
    }

    /** 老厨房升级上来时没有食材清单，先铺一份底，厨师照着删改比面对空白页快 */
    private fun seedPantryIfEmpty() {
        if (role != Role.CHEF) return
        if (pantry.items.isNotEmpty() || pantry.updatedAt > 0L) return
        if (dishes.isEmpty() || kitchen.code.isBlank()) return
        pantry = Pantry(
            items = seedPantry(),
            updatedAt = System.currentTimeMillis(),
            updatedBy = kitchen.chefName.ifBlank { nick }
        )
        store.savePantry(pantry)
        val snapshot = pantry
        pushEdits(pantry = true) { c, k -> c.pushPantry(k, snapshot) }
    }

    private var bannerSeq = 0L

    private fun initialStack(): List<Route> = when {
        role == Role.NONE -> listOf(Route.RolePick)
        kitchen.code.isBlank() -> listOf(Route.Setup)
        role == Role.CHEF -> listOf(Route.ChefHome)
        else -> listOf(Route.Menu)
    }

    // —— 导航 ——
    val current: Route get() = stack.last()
    fun push(r: Route) { stack = stack + r }
    fun pop() { if (stack.size > 1) stack = stack.dropLast(1) }
    fun root(r: Route) { stack = listOf(r) }

    // —— 角色 ——
    fun pickRole(r: Role) {
        role = r
        store.role = r
        if (kitchen.code.isNotBlank()) {
            root(if (r == Role.CHEF) Route.ChefHome else Route.Menu)
            seedPantryIfEmpty()
            replayRecentFor(r)
        } else {
            root(Route.Setup)
        }
    }

    /** 切到某个角色时，把刚发生的事补一句提示（同机演示时的"对方反应"） */
    private fun replayRecentFor(r: Role) {
        val now = System.currentTimeMillis()
        if (r == Role.CHEF) {
            val p = orders.firstOrNull { it.status == OrderStatus.PENDING && now - it.createdAt < 180_000 }
            if (p != null) {
                showBanner(
                    Banner(++bannerSeq, "有一单在等你", "${p.fromName} 点了 ${p.count} 份，共 ¥${p.total.toInt()}", Tokens.Tomato, Glyph.Bell)
                )
                Sound.play(Sound.Cue.CHIME, force = soundOn)
            }
        } else {
            val h = orders.firstOrNull { it.handledAt != null && now - it.handledAt!! < 180_000 }
            if (h != null) {
                if (h.status == OrderStatus.ACCEPTED) {
                    showBanner(Banner(++bannerSeq, "厨神接单了", "「${h.items.first().name}」正在做", Tokens.Green, Glyph.Pot))
                    Sound.play(Sound.Cue.ACCEPT, force = soundOn)
                } else if (h.status == OrderStatus.REJECTED) {
                    showBanner(Banner(++bannerSeq, "这单被拒了", h.rejectReason ?: "今天做不了", Tokens.Red, Glyph.Close))
                    Sound.play(Sound.Cue.REJECT, force = soundOn)
                }
            }
        }
    }

    fun backToRolePick() {
        stack = listOf(Route.RolePick)
    }

    // —— 厨房 ——
    fun createKitchen(name: String) {
        val code = randomCode()
        kitchen = Kitchen(code = code, chefName = name.ifBlank { "厨神" }, isOpen = true)
        nick = name.ifBlank { "厨神" }
        store.nickName = nick
        store.lastCode = code
        store.saveKitchen(kitchen)
        role = Role.CHEF
        store.role = role
        val seed = seedDishes()
        dishes = seed
        store.saveDishes(seed)
        pantry = Pantry(items = seedPantry(), updatedAt = System.currentTimeMillis(), updatedBy = nick)
        store.savePantry(pantry)
        root(Route.ChefHome)

        val c = cloud
        if (c != null) {
            viewModelScope.launch {
                val created = c.createKitchen(kitchen.chefName, code)
                if (created != null) {
                    lastRev = 0; synced = false
                    seed.forEach { c.pushDish(code, it) }
                    c.pushPantry(code, pantry)
                    connected = true
                } else {
                    connected = false
                }
            }
        }
    }

    fun joinKitchen(code: String, name: String): Boolean {
        val c = code.trim().uppercase()
        if (c.length != 6) return false
        kitchen = Kitchen(code = c, chefName = kitchen.chefName.ifBlank { "厨神" }, isOpen = true)
        nick = name.ifBlank { "吃货" }
        store.nickName = nick
        store.lastCode = c
        store.saveKitchen(kitchen)
        role = Role.FOODIE
        store.role = role
        root(Route.Menu)

        val client = cloud
        if (client != null) {
            viewModelScope.launch {
                val st = client.pull(c, 0)
                if (st == null) {
                    connected = false
                    showBanner(
                        Banner(++bannerSeq, "没找到这间厨房", "核对一下邀请码，或让厨神重新发一遍", Tokens.Red, Glyph.Close)
                    )
                } else {
                    applyState(st, notify = false)
                    lastRev = st.rev; synced = true; connected = true
                }
            }
        }
        return true
    }

    /** 从已有房间进入（记住的厨房） */
    fun enterRemembered() {
        if (kitchen.code.isBlank()) return
        root(if (role == Role.CHEF) Route.ChefHome else Route.Menu)
        seedPantryIfEmpty()
    }

    fun setOpen(open: Boolean) {
        kitchen = kitchen.copy(isOpen = open)
        store.saveKitchen(kitchen)
        push { c, k -> c.setKitchen(k, open, kitchen.chefName) }
    }

    fun renameKitchen(name: String) {
        kitchen = kitchen.copy(chefName = name.ifBlank { kitchen.chefName })
        store.saveKitchen(kitchen)
        push { c, k -> c.setKitchen(k, kitchen.isOpen, kitchen.chefName) }
    }

    // —— 菜品 ——
    fun upsertDish(dish: Dish) {
        val exists = dishes.any { it.id == dish.id }
        dishes = if (exists) dishes.map { if (it.id == dish.id) dish else it } else dishes + dish
        store.saveDishes(dishes)

        // 开发模式：连配图上传也攒到「同步」那一下，避免边调边刷云端
        if (devMode) {
            dirtyDishes = dirtyDishes + dish.id
            return
        }

        val localPhoto = dish.photo
        val hasLocalPhoto = localPhoto != null && !localPhoto.startsWith("http")
        // 本机绝对路径对另一台手机没有意义，推之前先摘掉，对端会回落到插画
        val remoteSafe = if (hasLocalPhoto) dish.copy(photo = null) else dish

        // 开发模式・照片上云：本地图先压小再传，换成公网地址，两台手机都看得见
        if (cloudPhotos && localPhoto != null && hasLocalPhoto) {
            val c = cloud
            val code = kitchen.code
            if (c == null || code.isBlank()) {
                push { cl, k -> cl.pushDish(k, remoteSafe) }
                return
            }
            viewModelScope.launch {
                val bytes = store.compressForUpload(localPhoto)
                val url = bytes?.let {
                    c.uploadPhoto(
                        code,
                        android.util.Base64.encodeToString(it, android.util.Base64.NO_WRAP)
                    )
                }
                if (url != null) {
                    val updated = dish.copy(photo = url)
                    dishes = dishes.map { if (it.id == updated.id) updated else it }
                    store.saveDishes(dishes)
                    c.pushDish(code, updated)
                    connected = true
                    showBanner(
                        Banner(++bannerSeq, "配图已上云", "他那边也能看到这张照片了", Tokens.Green, Glyph.Check)
                    )
                } else {
                    c.pushDish(code, remoteSafe)
                    showBanner(
                        Banner(++bannerSeq, "照片没能上云", "本机还能看到，他那边先用插画顶上", Tokens.Red, Glyph.Close)
                    )
                }
            }
            return
        }
        push { c, k -> c.pushDish(k, remoteSafe) }
    }

    fun deleteDish(id: String) {
        dishes = dishes.filterNot { it.id == id }
        store.saveDishes(dishes)
        cart = cart.filterNot { it.dish.id == id }
        pushEdits(dishIds = setOf(id)) { c, k -> c.deleteDish(k, id) }
    }

    fun toggleDish(id: String) {
        dishes = dishes.map { if (it.id == id) it.copy(available = !it.available) else it }
        store.saveDishes(dishes)
        val changed = dishes.firstOrNull { it.id == id }
        if (changed != null) pushEdits(dishIds = setOf(id)) { c, k -> c.pushDish(k, changed) }
    }

    fun dishById(id: String): Dish? = dishes.firstOrNull { it.id == id }

    // —— 今天的食材 ——
    /** 厨师动一次清单，就记一次时间与改动人，两端看到的都是这个时刻 */
    private fun commitPantry(items: List<Ingredient>, silent: Boolean = true) {
        pantry = pantry.copy(
            items = items,
            updatedAt = System.currentTimeMillis(),
            updatedBy = nick
        )
        store.savePantry(pantry)
        val snapshot = pantry
        pushEdits(pantry = true) { c, k -> c.pushPantry(k, snapshot) }
        if (!silent) Sound.play(Sound.Cue.TAP, force = soundOn)
    }

    fun addIngredient(name: String, stock: Stock = Stock.ENOUGH, note: String = "") {
        val clean = name.trim().take(16)
        if (clean.isBlank()) return
        val exists = pantry.items.any { it.name == clean }
        if (exists) return
        commitPantry(pantry.items + Ingredient(name = clean, stock = stock, note = note.take(24)))
    }

    fun removeIngredient(id: String) {
        commitPantry(pantry.items.filterNot { it.id == id })
    }

    /** 点一下在「充足 → 不多了 → 没了」之间轮转，比开弹层选快 */
    fun cycleIngredient(id: String) {
        commitPantry(
            pantry.items.map {
                if (it.id != id) it else it.copy(
                    stock = when (it.stock) {
                        Stock.ENOUGH -> Stock.LOW
                        Stock.LOW -> Stock.OUT
                        Stock.OUT -> Stock.ENOUGH
                    },
                    updatedAt = System.currentTimeMillis()
                )
            }
        )
    }

    fun renameIngredient(id: String, name: String) {
        val clean = name.trim().take(16)
        if (clean.isBlank()) return
        commitPantry(
            pantry.items.map {
                if (it.id != id) it else it.copy(name = clean, updatedAt = System.currentTimeMillis())
            }
        )
    }

    /** 吃货催更：记一笔时间与留言，厨师那边会收到提示 */
    fun pingPantry(note: String = "") {
        val ping = PantryPing(at = System.currentTimeMillis(), by = nick, note = note.take(30))
        pantry = pantry.copy(ping = ping)
        store.savePantry(pantry)
        val c = cloud
        val code = kitchen.code
        if (c != null && code.isNotBlank()) {
            viewModelScope.launch { connected = c.pingPantry(code, nick, ping.note) }
        }
        Sound.play(Sound.Cue.TAP, force = soundOn)
        showBanner(
            Banner(
                ++bannerSeq,
                "已提醒厨神",
                "他那边会看到「${nick} 提醒更新食材」",
                Tokens.Caramel,
                Glyph.Bell
            )
        )
    }

    fun onRemotePantryChanged() {
        if (role != Role.FOODIE) return
        showBanner(
            Banner(
                ++bannerSeq,
                "食材更新了",
                "厨神刚改过今天的食材，去看看",
                Tokens.Green,
                Glyph.Check
            )
        )
        Sound.play(Sound.Cue.CHIME, force = soundOn)
    }

    fun onRemotePantryPing() {
        if (role != Role.CHEF) return
        val who = pantry.ping?.by?.ifBlank { "吃货" } ?: "吃货"
        showBanner(
            Banner(
                ++bannerSeq,
                "吃货在催食材",
                "$who 提醒你更新一下今天的食材",
                Tokens.Caramel,
                Glyph.Bell
            )
        )
        Sound.play(Sound.Cue.CHIME, force = soundOn)
    }

    // —— 购物车 ——
    fun addToCart(dishId: String, delta: Int = 1) {
        val d = dishById(dishId) ?: return
        if (delta > 0 && !d.available) return
        val idx = cart.indexOfFirst { it.dish.id == dishId }
        val q = ((cart.getOrNull(idx)?.qty ?: 0) + delta).coerceAtLeast(0)
        cart = when {
            idx < 0 && q > 0 -> cart + CartLine(d, q)
            idx < 0 -> cart
            q == 0 -> cart.filterIndexed { i, _ -> i != idx }
            else -> cart.mapIndexed { i, l -> if (i == idx) l.copy(qty = q) else l }
        }
        Sound.play(Sound.Cue.TAP, force = soundOn)
    }

    /** 菜单上没有的菜：吃货自己提，名字、价钱、要求都由吃货给 */
    fun addCustomDish(name: String, price: Double, note: String) {
        if (name.isBlank() || price <= 0) return
        val d = Dish(
            id = "custom-" + UUID.randomUUID().toString().take(8),
            name = name.trim(),
            price = price,
            category = "自定义",
            desc = note.trim().ifBlank { "想吃点菜单上没有的" },
            minutes = 20,
            art = -1,
            available = true
        )
        cart = cart + CartLine(d, 1, note.trim())
        Sound.play(Sound.Cue.TAP, force = soundOn)
        showBanner(
            Banner(++bannerSeq, "已加进购物车", "厨神会看到你想吃「${d.name}」", Tokens.Tomato, Glyph.Pot)
        )
    }

    fun setLineNote(dishId: String, note: String) {
        cart = cart.map { if (it.dish.id == dishId) it.copy(note = note.take(30)) else it }
    }

    fun removeLine(dishId: String) {
        cart = cart.filterNot { it.dish.id == dishId }
    }

    fun clearCart() { cart = emptyList() }

    val cartLines: List<CartLine>
        get() = cart.mapNotNull { line ->
            // 普通菜实时跟随菜单（改价立刻生效），自定义菜用自己带的那份
            if (line.dish.id.startsWith("custom-")) line
            else dishById(line.dish.id)?.let { line.copy(dish = it) }
        }

    val cartTotal: Double get() = cartLines.sumOf { it.dish.price * it.qty }
    val cartCount: Int get() = cartLines.sumOf { it.qty }

    // —— 下单 ——
    fun placeOrder(note: String): Order? {
        if (cartLines.isEmpty()) return null
        val order = Order(
            items = cartLines.map {
                OrderItem(
                    dishId = it.dish.id,
                    name = it.dish.name,
                    price = it.dish.price,
                    qty = it.qty,
                    note = it.note.trim(),
                    custom = it.dish.id.startsWith("custom-")
                )
            },
            total = cartTotal,
            note = note.trim(),
            fromName = nick.ifBlank { "吃货" },
            status = OrderStatus.PENDING
        )
        orders = (listOf(order) + orders).sortedByDescending { it.createdAt }
        store.saveOrders(orders)
        cart = emptyList()
        push { c, k -> c.pushOrder(k, order) }
        // 下单成功：吃货听到上行双音，并把"等待接单"作为反馈
        showBanner(
            Banner(
                id = ++bannerSeq,
                title = "下单成功",
                desc = "已通知厨神，等 TA 接单",
                tone = Tokens.Green,
                glyph = Glyph.Check
            )
        )
        Sound.play(Sound.Cue.CHIME, force = soundOn)
        root(Route.Track)
        return order
    }

    fun acceptOrder(orderId: String) {
        val o = orders.firstOrNull { it.id == orderId } ?: return
        orders = orders.map {
            if (it.id == orderId) it.copy(status = OrderStatus.ACCEPTED, handledAt = System.currentTimeMillis()) else it
        }
        store.saveOrders(orders)
        push { c, k -> c.orderAction(k, orderId, "accept") }
        showBanner(
            Banner(
                id = ++bannerSeq,
                title = "已接单",
                desc = "「${o.items.first().name}」开始下锅了",
                tone = Tokens.Green,
                glyph = Glyph.Pot
            )
        )
        Sound.play(Sound.Cue.ACCEPT, force = soundOn)
    }

    fun rejectOrder(orderId: String, reason: String) {
        val o = orders.firstOrNull { it.id == orderId } ?: return
        orders = orders.map {
            if (it.id == orderId) it.copy(
                status = OrderStatus.REJECTED,
                rejectReason = reason.ifBlank { "今天做不了这道菜" },
                handledAt = System.currentTimeMillis()
            ) else it
        }
        store.saveOrders(orders)
        push { c, k -> c.orderAction(k, orderId, "reject", reason) }
        showBanner(
            Banner(
                id = ++bannerSeq,
                title = "已拒绝",
                desc = "已告诉${o.fromName}：${reason.ifBlank { "今天做不了" }}",
                tone = Tokens.Red,
                glyph = Glyph.Close
            )
        )
        Sound.play(Sound.Cue.REJECT, force = soundOn)
    }

    fun finishOrder(orderId: String) {
        orders = orders.map { if (it.id == orderId) it.copy(status = OrderStatus.DONE) else it }
        store.saveOrders(orders)
        push { c, k -> c.orderAction(k, orderId, "done") }
        showBanner(
            Banner(++bannerSeq, "出餐了", "已经告诉${orders.firstOrNull { it.id == orderId }?.fromName ?: "他"}，可以开吃", Tokens.Green, Glyph.Check)
        )
    }

    /** 开发模式专用：清掉一条订单记录（测试数据、误单），两端都会同步消失 */
    fun deleteOrder(orderId: String) {
        if (!devMode) return
        val o = orders.firstOrNull { it.id == orderId } ?: return
        orders = orders.filterNot { it.id == orderId }
        store.saveOrders(orders)
        push { c, k -> c.deleteOrder(k, orderId) }
        showBanner(
            Banner(
                ++bannerSeq,
                "订单已删除",
                "${o.fromName} 那单（${o.items.firstOrNull()?.name ?: "—"}）已经清掉",
                Tokens.Red,
                Glyph.Trash
            )
        )
    }

    /** 吃货给已完成的订单打分 */
    fun reviewOrder(orderId: String, stars: Int, text: String) {
        if (stars < 1) return
        val clean = text.trim().take(60)
        orders = orders.map {
            if (it.id == orderId) {
                it.copy(stars = stars, reviewText = clean, reviewedAt = System.currentTimeMillis())
            } else it
        }
        store.saveOrders(orders)
        push { c, k -> c.reviewOrder(k, orderId, stars, clean) }
        Sound.play(Sound.Cue.CHIME, force = soundOn)
        showBanner(
            Banner(
                ++bannerSeq,
                "评价已送出",
                if (stars >= 4) "厨神看到这条会乐一会儿" else "厨神会照着你说的改",
                Tokens.Gold,
                Glyph.Star
            )
        )
    }

    /** 吃货端拉到的对方动作（云端轮询时调用） */
    fun onRemoteAccepted(orderId: String) {
        if (role != Role.FOODIE) return
        val o = orders.firstOrNull { it.id == orderId } ?: return
        showBanner(
            Banner(++bannerSeq, "厨神接单了", "「${o.items.first().name}」正在做，请稍等", Tokens.Green, Glyph.Pot)
        )
        Sound.play(Sound.Cue.ACCEPT, force = soundOn)
    }

    fun onRemoteRejected(orderId: String) {
        if (role != Role.FOODIE) return
        val o = orders.firstOrNull { it.id == orderId } ?: return
        showBanner(
            Banner(++bannerSeq, "厨神拒绝了订单", o.rejectReason ?: "今天做不了这道菜", Tokens.Red, Glyph.Close)
        )
        Sound.play(Sound.Cue.REJECT, force = soundOn)
    }

    fun onRemoteNewOrder(orderId: String) {
        if (role != Role.CHEF) return
        val o = orders.firstOrNull { it.id == orderId } ?: return
        showBanner(
            Banner(++bannerSeq, "新订单来了", "${o.fromName} 点了 ${o.count} 份，共 ¥${o.total.toInt()}", Tokens.Tomato, Glyph.Bell)
        )
        Sound.play(Sound.Cue.CHIME, force = soundOn)
    }

    fun onRemoteDone(orderId: String) {
        if (role != Role.FOODIE) return
        val o = orders.firstOrNull { it.id == orderId } ?: return
        showBanner(
            Banner(++bannerSeq, "出餐啦", "「${o.items.first().name}」好了，顺手给个评价？", Tokens.Green, Glyph.Check)
        )
        Sound.play(Sound.Cue.ACCEPT, force = soundOn)
    }

    fun onRemoteReviewed(orderId: String) {
        if (role != Role.CHEF) return
        val o = orders.firstOrNull { it.id == orderId } ?: return
        showBanner(
            Banner(
                ++bannerSeq,
                "收到一条评价",
                "${o.fromName} 打了 ${o.stars} 星${if (o.reviewText.isBlank()) "" else "：${o.reviewText}"}",
                Tokens.Gold,
                Glyph.Star
            )
        )
        Sound.play(Sound.Cue.CHIME, force = soundOn)
    }

    // —— 提示 ——
    private fun showBanner(b: Banner) {
        banner = b
        viewModelScope.launch {
            delay(3200)
            if (banner?.id == b.id) banner = null
        }
    }

    fun dismissBanner() { banner = null }

    fun toggleSound() {
        soundOn = !soundOn
        store.soundOn = soundOn
        if (soundOn) Sound.play(Sound.Cue.ACCEPT, force = true)
    }

    /** 开发模式：关掉时连带收回依赖它的实验开关，并把攒着的改动推上去 */
    fun toggleDevMode(on: Boolean) {
        val wasOn = devMode
        devMode = on
        store.devMode = on
        if (!on) {
            cloudPhotos = false
            store.cloudPhotos = false
            if (wasOn && pendingSync > 0) syncNow()
        }
        showBanner(
            Banner(
                ++bannerSeq,
                if (on) "开发模式已开" else "开发模式已关",
                if (on) "改动先存本机，点「同步到云端」才推上去" else "改一处推一处，实验性选项已收起",
                Tokens.InkSoft,
                Glyph.Switch
            )
        )
    }

    fun toggleCloudPhotos(on: Boolean) {
        if (!devMode) return
        cloudPhotos = on
        store.cloudPhotos = on
        showBanner(
            Banner(
                ++bannerSeq,
                if (on) "菜品照片会上云" else "照片只留在本机",
                if (on) "新配的照片两台手机都能看到" else "对端只能看到内置插画",
                if (on) Tokens.Green else Tokens.InkSoft,
                if (on) Glyph.Check else Glyph.Camera
            )
        )
    }

    fun setServer(url: String) {
        serverUrl = url.trim()
        store.serverUrl = serverUrl
        cloud = if (serverUrl.isBlank()) null else CloudClient(serverUrl)
        connected = false
        lastRev = 0; synced = false
    }

    fun updateNick(v: String) {
        nick = v
        store.nickName = v
    }

    fun resetAll() {
        store.clearAll()
        role = Role.NONE
        kitchen = Kitchen()
        dishes = emptyList()
        orders = emptyList()
        cart = emptyList()
        pantry = Pantry()
        cloudPhotos = false
        devMode = false
        dirtyDishes = emptySet()
        dirtyPantry = false
        root(Route.RolePick)
    }

    // —— 云端同步 ——

    private fun push(op: suspend (CloudClient, String) -> Boolean) {
        val c = cloud ?: return
        val code = kitchen.code
        if (code.isBlank()) return
        viewModelScope.launch { connected = op(c, code) }
    }

    /**
     * 菜单/食材这类「边改边看」的数据：日常模式即时推，
     * 开发模式先记账，等 syncNow() 一次推完。
     */
    private fun pushEdits(
        dishIds: Set<String> = emptySet(),
        pantry: Boolean = false,
        op: suspend (CloudClient, String) -> Boolean
    ) {
        if (devMode) {
            if (dishIds.isNotEmpty()) dirtyDishes = dirtyDishes + dishIds
            if (pantry) dirtyPantry = true
            return
        }
        push(op)
    }

    /**
     * 开发模式的「同步」：把本机的菜单、食材、厨房状态整包覆盖到云端。
     * 开发模式下照片也不自动传，这里顺手把本地图补传上去，再一次性提交。
     */
    fun syncNow() {
        if (syncing) return
        val c = cloud
        val code = kitchen.code
        if (c == null || code.isBlank()) {
            showBanner(
                Banner(++bannerSeq, "没连上云端", "先去「云端同步」里填一下服务器地址", Tokens.Red, Glyph.Close)
            )
            return
        }
        val pendingDishIds = dirtyDishes
        val pendingPantry = dirtyPantry
        viewModelScope.launch {
            syncing = true
            // 本地文件路径对别的手机没意义：开了照片上云就现传，没开就摘掉
            val prepared = dishes.map { d ->
                val p = d.photo
                if (p == null || p.startsWith("http")) {
                    d
                } else if (cloudPhotos) {
                    val bytes = store.compressForUpload(p)
                    val url = bytes?.let {
                        c.uploadPhoto(code, android.util.Base64.encodeToString(it, android.util.Base64.NO_WRAP))
                    }
                    d.copy(photo = url)
                } else {
                    d.copy(photo = null)
                }
            }
            if (prepared != dishes) {
                dishes = prepared
                store.saveDishes(dishes)
            }
            val ok = c.syncAll(code, kitchen, prepared, pantry)
            syncing = false
            if (ok) {
                dirtyDishes = dirtyDishes - pendingDishIds
                if (pendingPantry) dirtyPantry = false
                connected = true
                showBanner(
                    Banner(
                        ++bannerSeq,
                        "已同步到云端",
                        "${prepared.size} 道菜、${pantry.items.size} 样食材都上去了",
                        Tokens.Green,
                        Glyph.Check
                    )
                )
                Sound.play(Sound.Cue.CHIME, force = soundOn)
            } else {
                connected = false
                showBanner(
                    Banner(++bannerSeq, "同步失败", "网络或者云端地址有问题，改动还留在本机", Tokens.Red, Glyph.Close)
                )
            }
        }
    }

    private fun startPolling() {
        viewModelScope.launch {
            while (true) {
                delay(2000)
                if (kitchen.code.isNotBlank()) pollOnce()
            }
        }
    }

    private fun pollOnce() {
        val c = cloud ?: return
        val code = kitchen.code
        if (polling) return
        polling = true
        viewModelScope.launch {
            try {
                val st = c.pull(code, if (synced) lastRev else 0)
                if (st == null) {
                    connected = false
                } else {
                    applyState(st, notify = synced)
                    lastRev = st.rev
                    synced = true
                    connected = true
                }
            } finally {
                polling = false
            }
        }
    }

    /** 服务端为准，但保留本地刚写入、尚未推送成功的条目 */
    private fun applyState(st: KitchenState, notify: Boolean) {
        // 开发模式下有攒着没同步的改动时，云端那份还是旧的，别拿它把本机改过的盖回去
        val stagedMenu = devMode && dirtyDishes.isNotEmpty()
        val stagedPantry = devMode && dirtyPantry

        if (!stagedMenu) {
            val serverDishIds = st.dishes.map { it.id }.toSet()
            val localById = dishes.associateBy { it.id }
            dishes = st.dishes.map { remote ->
                localById[remote.id]?.let { mergeDish(it, remote) } ?: remote
            } + dishes.filter { it.id !in serverDishIds }
        }

        // 另一端删掉的订单，这边也要跟着消失
        val removedOrders = st.events
            .filter { it.type == AppEvent.ORDER_DELETED }
            .mapNotNull { it.orderId }
            .toSet()
        if (removedOrders.isNotEmpty()) orders = orders.filterNot { it.id in removedOrders }

        val byId = st.orders.associateBy { it.id }
        val localIds = orders.map { it.id }.toSet()
        orders = (orders.map { local -> byId[local.id]?.let { mergeRemote(local, it) } ?: local } +
            st.orders.filter { it.id !in localIds })
            .sortedByDescending { it.createdAt }

        // 刚改完还没来得及推上去的食材，别被旧快照盖回去
        if (!stagedPantry) {
            if (st.pantry.updatedAt >= pantry.updatedAt) {
                pantry = st.pantry
            } else if (role == Role.CHEF && !devMode) {
                // 本地更新、云端还旧（比如换了服务器或推送失败过一次），补推一把
                val snapshot = pantry
                viewModelScope.launch {
                    cloud?.let { c -> connected = c.pushPantry(kitchen.code, snapshot) }
                }
            }
        }

        kitchen = kitchen.copy(chefName = st.kitchen.chefName, isOpen = st.kitchen.isOpen)
        store.saveDishes(dishes)
        store.saveOrders(orders)
        store.saveKitchen(kitchen)
        store.savePantry(pantry)

        if (notify) {
            st.events.forEach { e ->
                when (e.type) {
                    AppEvent.NEW_ORDER -> e.orderId?.let { onRemoteNewOrder(it) }
                    AppEvent.ACCEPTED -> e.orderId?.let { onRemoteAccepted(it) }
                    AppEvent.REJECTED -> e.orderId?.let { onRemoteRejected(it) }
                    AppEvent.DONE -> e.orderId?.let { onRemoteDone(it) }
                    AppEvent.REVIEWED -> e.orderId?.let { onRemoteReviewed(it) }
                    AppEvent.PANTRY_CHANGED -> onRemotePantryChanged()
                    AppEvent.PANTRY_PING -> onRemotePantryPing()
                }
            }
        }
    }

    /** 服务端为准，但本地刚提交、还没推上去的评价不能被旧快照抹掉 */
    private fun mergeRemote(local: Order, remote: Order): Order =
        if (remote.reviewedAt == null && local.reviewedAt != null) {
            remote.copy(stars = local.stars, reviewText = local.reviewText, reviewedAt = local.reviewedAt)
        } else remote

    /** 云端没有可用照片时，别把厨师自己刚选的本地图抹掉 */
    private fun mergeDish(local: Dish, remote: Dish): Dish {
        val lp = local.photo
        val rp = remote.photo
        val localUsable = lp != null && !lp.startsWith("http")
        val remoteUsable = rp != null && (rp.startsWith("http") || rp.startsWith("/data/"))
        return if (localUsable && !remoteUsable) remote.copy(photo = lp) else remote
    }

    private fun randomCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..6).map { chars[Random.nextInt(chars.length)] }.joinToString("")
    }

    /** 开张时先给一份像样的食材清单，厨师照着删改比从空开始快 */
    private fun seedPantry(): List<Ingredient> {
        val now = System.currentTimeMillis()
        return listOf(
            Ingredient(name = "五花肉", note = "冷冻层还有一块", updatedAt = now),
            Ingredient(name = "番茄", stock = Stock.LOW, note = "只剩 3 个", updatedAt = now),
            Ingredient(name = "意大利面", note = "开封了，记得封口", updatedAt = now),
            Ingredient(name = "土豆", note = "一麻袋，随便用", updatedAt = now),
            Ingredient(name = "牛腩", note = "两斤，够炖一锅", updatedAt = now),
            Ingredient(name = "青菜", stock = Stock.OUT, note = "今天没买", updatedAt = now),
            Ingredient(name = "鸡蛋", note = "八个", updatedAt = now),
            Ingredient(name = "泡面", stock = Stock.LOW, note = "剩两包", updatedAt = now)
        )
    }

    private fun seedDishes(): List<Dish> = listOf(
        Dish(name = "秘制红烧肉", price = 18.0, category = "硬菜", desc = "五花三层，冰糖炒色，小火慢煨 90 分钟，肥而不腻。", minutes = 40, art = 2),
        Dish(name = "番茄肉酱意面", price = 12.0, category = "主食", desc = "新鲜番茄熬的肉酱，挂面弹牙，撒帕玛森芝士。", minutes = 18, art = 0),
        Dish(name = "冰镇珍珠奶茶", price = 5.0, category = "饮品", desc = "锡兰红茶现煮，黑糖珍珠，冰到手心发凉。", minutes = 5, art = 7),
        Dish(name = "酸辣土豆丝", price = 7.0, category = "小菜", desc = "手切成丝，清水泡掉淀粉，大火三十秒，脆得响。", minutes = 12, art = 9),
        Dish(name = "黄焖土豆", price = 10.0, category = "硬菜", desc = "土豆煎到起壳再焖，酱汁收得浓，拌饭一绝。", minutes = 25, art = 10),
        Dish(name = "红烧牛腩", price = 22.0, category = "硬菜", desc = "牛腩焯水去腥，八角桂皮慢炖两小时，筷子一夹就断。", minutes = 60, art = 11),
        Dish(name = "土豆牛腩", price = 20.0, category = "硬菜", desc = "牛腩的汤全喂给了土豆，土豆比肉还抢手。", minutes = 55, art = 12),
        Dish(name = "豪华泡面", price = 7.0, category = "主食", desc = "面饼加蛋加火腿，汤底重新调过，深夜的救命菜。", minutes = 8, art = 13),
        Dish(name = "蒜蓉炒青菜", price = 6.0, category = "小菜", desc = "当天的菜心，蒜末爆香，只放盐，脆绿不出水。", minutes = 8, art = 14)
    )

    /**
     * 老版本按旧价建过菜单的，这里做一次性迁移：
     * 只改「名字对得上、价格也还是旧价」的那几条，厨师自己调过的价一律不动。
     */
    private fun migratePrices() {
        if (store.menuVersion >= PRICE_VERSION) return
        val oldToNew = mapOf(
            "秘制红烧肉" to (38.0 to 18.0),
            "番茄肉酱意面" to (26.0 to 12.0),
            "冰镇珍珠奶茶" to (12.0 to 5.0),
            "酸辣土豆丝" to (16.0 to 7.0),
            "黄焖土豆" to (22.0 to 10.0),
            "红烧牛腩" to (46.0 to 22.0),
            "土豆牛腩" to (42.0 to 20.0),
            "豪华泡面" to (15.0 to 7.0),
            "蒜蓉炒青菜" to (14.0 to 6.0)
        )
        val changed = dishes.mapNotNull { d ->
            val pair = oldToNew[d.name] ?: return@mapNotNull null
            if (d.price != pair.first) null else d.copy(price = pair.second)
        }
        if (changed.isNotEmpty()) {
            val byId = changed.associateBy { it.id }
            dishes = dishes.map { byId[it.id] ?: it }
            store.saveDishes(dishes)
            pushEdits(dishIds = byId.keys) { c, k -> changed.all { c.pushDish(k, it) } }
        }
        store.menuVersion = PRICE_VERSION
    }

    // 让购物车数量变化时刷新派生状态的观察点
    fun cartQtyOf(id: String): Int = cart.firstOrNull { it.dish.id == id }?.qty ?: 0
}

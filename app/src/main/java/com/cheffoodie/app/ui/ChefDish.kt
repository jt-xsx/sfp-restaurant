package com.cheffoodie.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cheffoodie.app.AppViewModel
import com.cheffoodie.app.Route
import com.cheffoodie.app.data.Dish

@Composable
fun DishManageScreen(vm: AppViewModel) {
    Box(Modifier.fillMaxSize().background(Tokens.Cream)) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 18.dp, end = 18.dp, top = 8.dp, bottom = 100.dp
            )
        ) {
            item {
                AppTopBar(
                    title = "我的菜单",
                    onBack = { vm.root(Route.ChefHome) },
                    right = {
                        Text(
                            "${vm.dishes.count { it.available }} 道在售",
                            style = MaterialTheme.typography.bodySmall,
                            color = Tokens.InkFaint
                        )
                    }
                )
            }

            if (vm.dishes.isEmpty()) {
                item {
                    EmptyState(
                        title = "菜单还是空的",
                        desc = "先把拿手菜写上，标好价钱，他才知道能点什么。",
                        action = {
                            PrimaryButton("写第一道菜", modifier = Modifier.width(190.dp)) {
                                vm.push(Route.DishEdit(null))
                            }
                        }
                    )
                }
            } else {
                items(vm.dishes.size) { i ->
                    DishRow(vm, vm.dishes[i])
                    Spacer(Modifier.height(11.dp))
                }
            }
        }

        // 上新按钮
        Row(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 18.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Tokens.Tomato)
                .clickable { vm.push(Route.DishEdit(null)) }
                .padding(horizontal = 18.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlyphIcon(Glyph.Plus, Color.White, size = 18.dp, stroke = 2.4.dp)
            Spacer(Modifier.width(6.dp))
            Text("上新", color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun DishRow(vm: AppViewModel, dish: Dish) {
    SoftCard(
        Modifier.fillMaxWidth(),
        padding = 12.dp,
        elevation = 7.dp,
        onClick = { vm.push(Route.DishEdit(dish.id)) }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(74.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Tokens.SurfaceWarm)
            ) {
                PhotoOrArt(dish.photo, dish.art, Modifier.fillMaxSize())
            }
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        dish.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (dish.available) Tokens.Ink else Tokens.InkFaint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!dish.available) {
                        Spacer(Modifier.width(6.dp))
                        Tag("已下架", Tokens.InkFaint, Tokens.SurfaceWarm)
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    "${dish.category} · ${dish.minutes} 分钟",
                    style = MaterialTheme.typography.bodySmall,
                    color = Tokens.InkFaint
                )
                Spacer(Modifier.height(6.dp))
                Money(dish.price, if (dish.available) Tokens.Tomato else Tokens.InkFaint, 18)
            }
            Column(horizontalAlignment = Alignment.End) {
                Switch(
                    checked = dish.available,
                    onCheckedChange = { vm.toggleDish(dish.id) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = Tokens.Green,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = Color(0xFFE2D3C6),
                        uncheckedBorderColor = Color.Transparent
                    )
                )
                Spacer(Modifier.height(6.dp))
                GlyphIcon(Glyph.Pencil, Tokens.InkFaint, size = 18.dp)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DishEditScreen(vm: AppViewModel, dishId: String?) {
    val existing = dishId?.let { vm.dishById(it) }
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var price by remember { mutableStateOf(existing?.price?.let { fmtMoney(it) } ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: "硬菜") }
    var desc by remember { mutableStateOf(existing?.desc ?: "") }
    var minutes by remember { mutableIntStateOf(existing?.minutes ?: 15) }
    var art by remember { mutableIntStateOf(existing?.art ?: -1) }
    var photo by remember { mutableStateOf(existing?.photo) }
    var available by remember { mutableStateOf(existing?.available ?: true) }
    var showPicker by remember { mutableStateOf(false) }
    var showArtGrid by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            vm.store.importPhoto(uri)?.let { photo = it }
        }
    }

    val canSave = name.isNotBlank() && (price.toDoubleOrNull() ?: 0.0) > 0

    Column(
        Modifier
            .fillMaxSize()
            .background(Tokens.Cream)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
    ) {
        AppTopBar(
            title = if (existing == null) "上新一道菜" else "编辑菜品",
            onBack = { vm.pop() },
            right = {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (canSave) Tokens.Tomato else Tokens.SurfaceDeep)
                        .clickable(enabled = canSave) {
                            vm.upsertDish(
                                Dish(
                                    id = existing?.id ?: java.util.UUID.randomUUID().toString(),
                                    name = name.trim(),
                                    price = price.toDoubleOrNull() ?: 0.0,
                                    category = category,
                                    desc = desc.trim(),
                                    minutes = minutes,
                                    art = art,
                                    photo = photo,
                                    available = available
                                )
                            )
                            vm.pop()
                        }
                        .padding(horizontal = 16.dp, vertical = 9.dp)
                ) {
                    Text(
                        "保存",
                        color = if (canSave) Color.White else Tokens.InkFaint,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        )

        Spacer(Modifier.height(10.dp))

        // 配图
        Box(
            Modifier
                .fillMaxWidth()
                .height(190.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Tokens.SurfaceWarm)
                .border(1.dp, Tokens.Line, RoundedCornerShape(22.dp))
                .clickable { showPicker = true }
        ) {
            PhotoOrArt(photo, art, Modifier.fillMaxSize())
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xE6FFFFFF))
                    .clickable { showPicker = true }
                    .padding(horizontal = 11.dp, vertical = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GlyphIcon(Glyph.Camera, Tokens.Ink, size = 15.dp)
                    Spacer(Modifier.width(5.dp))
                    Text("换配图", color = Tokens.Ink, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(Modifier.height(22.dp))
        FieldLabel("菜名")
        AppField(name, { name = it.take(20) }, "比如：秘制红烧肉", Modifier.fillMaxWidth())

        Spacer(Modifier.height(18.dp))
        FieldLabel("价格")
        AppField(
            value = price,
            onValueChange = { v ->
                price = v.filter { it.isDigit() || it == '.' }.take(8)
            },
            placeholder = "38",
            modifier = Modifier.fillMaxWidth(),
            keyboard = KeyboardType.Decimal,
            textSize = 18,
            trailing = { Text("元", color = Tokens.InkFaint, fontSize = 14.sp) }
        )

        Spacer(Modifier.height(18.dp))
        FieldLabel("归类")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            CATEGORIES.take(4).forEach { c ->
                PillChip(c, category == c) { category = c }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CATEGORIES.drop(4).forEach { c ->
                PillChip(c, category == c) { category = c }
            }
        }

        Spacer(Modifier.height(18.dp))
        FieldLabel("一句话介绍")
        AppField(
            desc,
            { desc = it.take(60) },
            "写点让人流口水的细节",
            Modifier.fillMaxWidth(),
            singleLine = false,
            textSize = 14
        )

        Spacer(Modifier.height(18.dp))
        FieldLabel("大概要做多久")
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(Tokens.RBtn))
                .background(Tokens.SurfaceWarm)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlyphIcon(Glyph.Clock, Tokens.InkSoft, size = 18.dp)
            Spacer(Modifier.width(8.dp))
            Text("$minutes 分钟", fontSize = 15.sp, color = Tokens.Ink, modifier = Modifier.weight(1f))
            Stepper(minutes, { minutes = (minutes - 5).coerceAtLeast(5) }, { minutes = (minutes + 5).coerceAtMost(180) }, compact = true)
        }

        Spacer(Modifier.height(18.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(Tokens.RBtn))
                .background(Color.White)
                .border(1.dp, Tokens.Line, RoundedCornerShape(Tokens.RBtn))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("上架可点", style = MaterialTheme.typography.titleSmall, color = Tokens.Ink)
                Text(
                    if (available) "吃货现在能看到这道菜" else "暂时藏起来，不上菜单",
                    style = MaterialTheme.typography.bodySmall,
                    color = Tokens.InkFaint
                )
            }
            Switch(
                checked = available,
                onCheckedChange = { available = it },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = Tokens.Green,
                    uncheckedThumbColor = Color.White,
                    uncheckedTrackColor = Color(0xFFE2D3C6),
                    uncheckedBorderColor = Color.Transparent
                )
            )
        }

        if (existing != null) {
            Spacer(Modifier.height(26.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Tokens.RBtn))
                    .background(Tokens.RedSoft)
                    .clickable {
                        vm.deleteDish(existing.id)
                        vm.pop()
                    }
                    .padding(vertical = 14.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlyphIcon(Glyph.Trash, Tokens.Red, size = 17.dp)
                Spacer(Modifier.width(7.dp))
                Text("删掉这道菜", color = Tokens.Red, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(Modifier.height(40.dp))
    }

    if (showPicker) {
        ModalBottomSheet(
            onDismissRequest = { showPicker = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.White
        ) {
            Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
                Text("给这道菜配张图", style = MaterialTheme.typography.headlineSmall, color = Tokens.Ink)
                Spacer(Modifier.height(4.dp))
                Text("用内置插画风格最统一，也可以换成自己拍的照片。", style = MaterialTheme.typography.bodySmall, color = Tokens.InkFaint)
                Spacer(Modifier.height(18.dp))
                PickerRow(
                    title = "从内置插画里挑",
                    sub = "${DishArtName.names.size} 种手绘风格，离线也在",
                    glyph = Glyph.Fire
                ) {
                    showPicker = false
                    showArtGrid = true
                }
                Spacer(Modifier.height(10.dp))
                PickerRow(
                    title = "从相册选一张",
                    sub = "系统相册，不申请存储权限",
                    glyph = Glyph.Camera
                ) {
                    showPicker = false
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
                if (photo != null) {
                    Spacer(Modifier.height(10.dp))
                    PickerRow(
                        title = "移除照片，用插画",
                        sub = "回到默认插画",
                        glyph = Glyph.Close,
                        tone = Tokens.Red
                    ) {
                        photo = null
                        showPicker = false
                    }
                }
            }
        }
    }

    if (showArtGrid) {
        ModalBottomSheet(
            onDismissRequest = { showArtGrid = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.White
        ) {
            Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
                Text("挑一张插画", style = MaterialTheme.typography.headlineSmall, color = Tokens.Ink)
                Spacer(Modifier.height(14.dp))
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.fillMaxWidth().height(460.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(DishArtName.names.size) { i ->
                        Column(
                            Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (art == i) Tokens.SurfaceDeep else Tokens.SurfaceWarm)
                                .border(
                                    if (art == i) 2.dp else 1.dp,
                                    if (art == i) Tokens.Tomato else Color.Transparent,
                                    RoundedCornerShape(16.dp)
                                )
                                .clickable {
                                    art = i
                                    photo = null
                                    showArtGrid = false
                                }
                                .padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(Modifier.fillMaxWidth().height(74.dp)) {
                                DishArt(i, Modifier.fillMaxSize())
                            }
                            Text(DishArtName.names[i], fontSize = 11.sp, color = Tokens.InkSoft, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PickerRow(title: String, sub: String, glyph: Glyph, tone: Color = Tokens.Tomato, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Tokens.SurfaceWarm)
            .clickable(onClick = onClick)
            .padding(15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(38.dp).clip(CircleShape).background(tone.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) { GlyphIcon(glyph, tone, size = 19.dp) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = Tokens.Ink)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = Tokens.InkFaint)
        }
        GlyphIcon(Glyph.Chevron, Tokens.InkFaint, size = 18.dp)
    }
}

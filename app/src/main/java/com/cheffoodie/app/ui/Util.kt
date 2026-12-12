package com.cheffoodie.app.ui

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

val CATEGORIES = listOf("硬菜", "主食", "小菜", "凉菜", "汤羹", "饮品", "甜点")

fun clock(ts: Long): String = SimpleDateFormat("HH:mm", Locale.CHINA).format(Date(ts))

fun timeAgo(ts: Long): String {
    val d = System.currentTimeMillis() - ts
    return when {
        d < 60_000 -> "刚刚"
        d < 3_600_000 -> "${d / 60_000} 分钟前"
        d < 86_400_000 -> "${d / 3_600_000} 小时前"
        else -> SimpleDateFormat("M月d日 HH:mm", Locale.CHINA).format(Date(ts))
    }
}

fun isToday(ts: Long): Boolean {
    val a = java.util.Calendar.getInstance().apply { timeInMillis = ts }
    val b = java.util.Calendar.getInstance()
    return a.get(java.util.Calendar.YEAR) == b.get(java.util.Calendar.YEAR) &&
        a.get(java.util.Calendar.DAY_OF_YEAR) == b.get(java.util.Calendar.DAY_OF_YEAR)
}

fun greeting(): String {
    val h = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
    return when {
        h < 6 -> "夜深了"
        h < 11 -> "早上好"
        h < 14 -> "中午好"
        h < 18 -> "下午好"
        h < 22 -> "晚上好"
        else -> "深夜食堂"
    }
}

const val REJECT_REASONS_FALLBACK = "今天做不了这道菜"
val QUICK_REASONS = listOf("食材用完了", "今天太忙，做不过来", "这道菜下架了", "太晚啦，灶台收了")

package com.droids.vk_hw_3

import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState

import android.content.Context
import android.icu.text.PluralRules
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

private val russian by lazy { PluralRules.forLocale(Locale.forLanguageTag("ru")) }

private fun localDate(time:Long):Calendar {
    val local=Calendar.getInstance().apply { timeInMillis=time }
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(local.get(Calendar.YEAR),local.get(Calendar.MONTH),local.get(Calendar.DAY_OF_MONTH))
    }
}

fun relativeTime(context:Context,saved:Long,now:Long):String {
    fun ago(unit:Int,count:Int):String {
        val form=when(russian.select(count.toDouble())) { "one" -> 0; "few" -> 1; else -> 2 }
        return context.getString(R.string.ago,count,context.resources.getStringArray(unit)[form])
    }
    if(saved>=now) return context.getString(R.string.today)
    val from=localDate(saved)
    val to=localDate(now)
    val days=((to.timeInMillis-from.timeInMillis)/86400000L).toInt()
    if(days==1) return context.getString(R.string.yesterday)
    if(days==0) {
        val minutes=((now-saved)/60000L).toInt()
        return when {
            minutes==0 -> context.getString(R.string.today)
            minutes<60 -> ago(R.array.minutes,minutes)
            else -> ago(R.array.hours,minutes/60)
        }
    }
    var months=(to.get(Calendar.YEAR)-from.get(Calendar.YEAR))*12+
        to.get(Calendar.MONTH)-from.get(Calendar.MONTH)
    from.add(Calendar.MONTH,months)
    if(from.after(to)) months--
    return when {
        months>=12 -> ago(R.array.years,months/12)
        months>0 -> ago(R.array.months,months)
        else -> ago(R.array.days,days)
    }
}

fun greeting(now:Long):Int {
    val hour=Calendar.getInstance().apply { timeInMillis=now }.get(Calendar.HOUR_OF_DAY)
    return when(hour) {
        in 0..4 -> R.string.night
        in 5..11 -> R.string.morning
        in 12..17 -> R.string.daytime
        else -> R.string.evening
    }
}


@Composable
internal fun screenTime() = produceState(System.currentTimeMillis()) {
    while (true) {
        kotlinx.coroutines.delay(10000L)
        value = System.currentTimeMillis()
    }
}.value

// Исходные данные содержат готовые подписи, новые изменения — время сохранения.
internal fun updatedLabel(context: Context, updated: String, now: Long) =
    updated.toLongOrNull()?.let { relativeTime(context, it, now) } ?: updated

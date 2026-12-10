package com.example.doan24_thu7.notifications

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.doan24_thu7.*
import com.example.doan24_thu7.ai.*
import com.example.doan24_thu7.data.*
import java.time.*

data class ReminderDigest(val due:Int,val overdue:Int) { val count get()=due+overdue }
object DebtReminders {
    const val CHANNEL="debt-daily-v6";const val NOTIFICATION=2406
    private fun preferences(context:Context)=context.getSharedPreferences("debt-reminders-v6",Context.MODE_PRIVATE)
    fun enabled(context:Context)=preferences(context).getBoolean("enabled",false)
    fun permitted(context:Context)=NotificationManagerCompat.from(context).areNotificationsEnabled() &&
        (Build.VERSION.SDK_INT<33 || ContextCompat.checkSelfPermission(context,Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED)
    fun setEnabled(context:Context,value:Boolean) {
        preferences(context).edit().putBoolean("enabled",value).apply();schedule(context)
        if(!value) NotificationManagerCompat.from(context).cancel(NOTIFICATION)
    }
    fun bindAccount(context:Context,email:String,admin:Boolean) {
        preferences(context).edit().putString("actor",email).putBoolean("admin",admin).apply();schedule(context)
        if(email.isBlank()) NotificationManagerCompat.from(context).cancel(NOTIFICATION)
    }
    fun nextTrigger(now:ZonedDateTime):ZonedDateTime {
        val morning=now.withHour(9).withMinute(0).withSecond(0).withNano(0)
        return if(morning>now) morning else morning.plusDays(1)
    }
    private fun alarmIntent(context:Context)=PendingIntent.getBroadcast(context,NOTIFICATION,
        Intent(context,DebtReminderReceiver::class.java).setAction("com.example.doan24_thu7.DAILY_REMINDER"),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    fun schedule(context:Context) {
        val alarm=context.getSystemService(AlarmManager::class.java)
        val intent=alarmIntent(context);alarm.cancel(intent)
        if(!enabled(context) || preferences(context).getString("actor","").isNullOrBlank()) return
        val next=nextTrigger(ZonedDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh"))).toInstant().toEpochMilli()
        alarm.setInexactRepeating(AlarmManager.RTC_WAKEUP,next,AlarmManager.INTERVAL_DAY,intent)
    }
    fun digest(data:DebtSnapshot,actor:String,admin:Boolean,today:LocalDate):ReminderDigest {
        val ids=data.customers.filter { admin || it.assignedTo==actor }.map { it.id }.toSet()
        val active=data.orders.filter { it.customerId in ids && it.remaining>0 }
        return ReminderDigest(active.count { DebtDates.overdue(it.dueDate,today)==0 },active.count { DebtDates.overdue(it.dueDate,today)>0 })
    }
    fun notifyCurrent(context:Context):Boolean {
        val prefs=preferences(context);val actor=prefs.getString("actor","").orEmpty()
        if(!enabled(context) || actor.isBlank() || !permitted(context)) return false
        val data=LocalDebtRepository(context).load() ?: return false
        val digest=digest(data,actor,prefs.getBoolean("admin",false),DebtDates.today())
        val manager=NotificationManagerCompat.from(context)
        if(digest.count==0) { manager.cancel(NOTIFICATION);return false }
        val channel=NotificationChannel(CHANNEL,"Nhắc công nợ hằng ngày",NotificationManager.IMPORTANCE_DEFAULT).apply {
            description="Tổng hợp khoản đến hạn của tài khoản đã bật nhắc";lockscreenVisibility=Notification.VISIBILITY_PRIVATE
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        val open=PendingIntent.getActivity(context,NOTIFICATION,Intent(context,MainActivity::class.java),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification=NotificationCompat.Builder(context,CHANNEL).setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Có ${digest.count} khoản công nợ cần xem")
            .setContentText("${digest.due} đến hạn hôm nay · ${digest.overdue} quá hạn. Mở sổ để xử lý.")
            .setContentIntent(open).setAutoCancel(true).setVisibility(NotificationCompat.VISIBILITY_PRIVATE).build()
        // Loading the ledger may overlap a logout or a change of notification preference.
        if(!enabled(context) || preferences(context).getString("actor","")!=actor) return false
        try { manager.notify(NOTIFICATION,notification) } catch(_:SecurityException) { return false }
        return true
    }
}
class DebtReminderReceiver:BroadcastReceiver() {
    override fun onReceive(context:Context,intent:Intent) {
        if(intent.action in listOf(Intent.ACTION_BOOT_COMPLETED,Intent.ACTION_MY_PACKAGE_REPLACED,Intent.ACTION_TIME_CHANGED,Intent.ACTION_TIMEZONE_CHANGED)) {
            DebtReminders.schedule(context);return
        }
        if(intent.action!="com.example.doan24_thu7.DAILY_REMINDER") return
        val pending=goAsync()
        Thread {
            try { DebtReminders.notifyCurrent(context.applicationContext) } catch(_:Exception) { /* Keep damaged ledger untouched. */ }
            finally { pending.finish() }
        }.start()
    }
}

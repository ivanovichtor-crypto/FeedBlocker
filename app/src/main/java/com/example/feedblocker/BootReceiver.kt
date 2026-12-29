package com.example.feedblocker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) {
            return
        }

        Log.d("FeedBlocker", "Загрузка устройства завершена")

        // Важно: тут НЕ нужно запускать MainActivity.
        // 1) Если AccessibilityService уже была включена пользователем
        //    в системных настройках раньше, система сама подключит её
        //    заново после перезагрузки — приложению для этого ничего
        //    делать не нужно.
        // 2) Пауза (pause_until) хранится в SharedPreferences и переживает
        //    перезагрузку сама по себе.
        // Открывать интерфейс приложения поверх экрана пользователя сразу
        // после загрузки телефона — плохой UX, а на Android 10+ система
        // и так почти наверняка блокирует такой запуск Activity в фоне.
        //
        // Единственное, что реально "не переживает" перезагрузку — это
        // постоянное уведомление о работе блокировки (оно обычное, а не
        // от foreground-сервиса) и AlarmManager-будильники. Тихо
        // восстанавливаем здесь нужное состояние:
        //  - пауза активна  → уведомление «на паузе» + перепланируем
        //    авто-возврат уведомления по окончании паузы;
        //  - паузы нет      → обычное уведомление «FeedBlocker активен»,
        //    если сервис доступности включён.
        // AlarmManager alarms do not survive a reboot, so an active pause also needs its
        // pause-end alarm re-armed here. NotificationSync handles the paused, active,
        // notification-denied and exhausted-budget cases from the persisted state.
        NotificationSync.sync(context)
    }
}

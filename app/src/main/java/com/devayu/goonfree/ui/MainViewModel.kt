package com.devayu.goonfree.ui

import android.app.Application
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.*
import com.devayu.goonfree.data.AppDatabase
import com.devayu.goonfree.data.Resolution
import com.devayu.goonfree.workers.NightCheckInWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.concurrent.TimeUnit

data class AppInfo(
    val packageName: String,
    val name: String,
    val icon: android.graphics.drawable.Drawable?,
    var limitMinutes: Int = 0,
    var isException: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val quotes = listOf(
        "Discipline is choosing between what you want now and what you want most.",
        "Small daily improvements over time lead to stunning results.",
        "Motivation gets you started; habit keeps you going.",
        "Consistency is the difference between a dream and reality.",
        "Your daily routine is the blueprint of your success.",
        "We are what we repeatedly do. Excellence, then, is not an act, but a habit.",
        "The pain of discipline is far less than the weight of regret.",
        "Don't let your short-term desires rob you of your long-term goals.",
        "Discipline is the soul of an army. It makes small numbers formidable.",
        "Mastery is not a result of a few big steps, but a million small ones.",
        "Your habits will either be your best servant or your worst master.",
        "If you want to change your life, change what you do daily.",
        "Greatness is nothing more than the repetition of the fundamentals.",
        "Hard times create strong men. Strong men create easy times.",
        "The pain you feel today will be the strength you feel tomorrow.",
        "Fall seven times, stand up eight.",
        "Growth happens exactly where your comfort zone ends.",
        "Don't wish it were easier; wish you were better.",
        "A smooth sea never made a skilled sailor.",
        "Strength does not come from winning. Your struggles develop your strengths.",
        "You do not rise to the level of your goals; you fall to the level of your systems.",
        "The harder the struggle, the more glorious the triumph.",
        "Courage is not having the strength to go on; it is going on when you don't have strength.",
        "Persistence overcomes even the greatest obstacles.",
        "Be stubborn about your goals but flexible about your methods.",
        "Don’t wait for inspiration; create it through action.",
        "The best time to plant a tree was 20 years ago. The second best time is now.",
        "Start where you are, use what you have, and do what you can.",
        "You don't have to be great to start, but you have to start to be great.",
        "Focus on the process, not just the prize.",
        "Your life is the result of the choices you make.",
        "Action is the foundational key to all success.",
        "Don't count the days; make the days count.",
        "The secret of getting ahead is getting started.",
        "It does not matter how slowly you go as long as you do not stop.",
        "Work hard in silence; let your success be your noise.",
        "Success is not final, failure is not fatal: it is the courage to continue that counts.",
        "The only person you should try to be better than is the person you were yesterday.",
        "Mastering others is strength. Mastering yourself is true power.",
        "What you stay focused on grows.",
        "Don’t let your mind be a barrier to your heart’s potential.",
        "Energy and persistence conquer all things.",
        "Win the morning, win the day.",
        "If you are tired, learn to rest, not to quit.",
        "Your potential is limited only by the boundaries you set for yourself.",
        "Discipline is the bridge between goals and accomplishment.",
        "He who has a why to live can bear almost any how.",
        "The secret of your future is hidden in your daily routine.",
        "Every strike brings me closer to the next home run.",
        "Believe you can and you're halfway there."
    )

    private val _dailyQuote = MutableStateFlow("")
    val dailyQuote = _dailyQuote.asStateFlow()

    private fun getQuoteForToday(): String {
        val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        return quotes[dayOfYear % quotes.size]
    }

    fun refreshInsight() {
        _dailyQuote.value = getQuoteForToday()
    }

    private val dao = AppDatabase.getDatabase(application).resolutionDao()
    private val prefs = application.getSharedPreferences("goonfree_prefs", Context.MODE_PRIVATE)

    val resolutions = dao.getAll().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _blockedKeywords = MutableStateFlow(getBlockedList())
    val blockedKeywords = _blockedKeywords.asStateFlow()

    private val _installedApps = MutableStateFlow<List<AppInfo>>(emptyList())
    val installedApps = _installedApps.asStateFlow()

    private val _notificationHour = MutableStateFlow(prefs.getInt("notify_hour", 22))
    val notificationHour = _notificationHour.asStateFlow()

    private val _isLocked = MutableStateFlow(true)
    val isLocked = _isLocked.asStateFlow()

    init {
        refreshInsight()
        loadInstalledApps()
        scheduleNotification(prefs.getInt("notify_hour", 22))
    }

    private fun loadInstalledApps() {
        viewModelScope.launch(Dispatchers.IO) {
            val pm = getApplication<Application>().packageManager
            val myPackage = getApplication<Application>().packageName

            val apps = pm.getInstalledPackages(0)
                .filter { it.applicationInfo != null }
                .filter { (it.applicationInfo!!.flags and ApplicationInfo.FLAG_SYSTEM) == 0 }
                .filter { it.packageName != myPackage }
                .map { pkg ->
                    val appInfo = pkg.applicationInfo!!
                    val limit = prefs.getInt("limit_${pkg.packageName}", 60)
                    val exception = prefs.getBoolean("except_${pkg.packageName}", false)

                    AppInfo(
                        packageName = pkg.packageName,
                        name = appInfo.loadLabel(pm).toString(),
                        icon = appInfo.loadIcon(pm),
                        limitMinutes = limit,
                        isException = exception
                    )
                }
            _installedApps.value = apps.sortedBy { it.name }
        }
    }

    fun unlockApp() { _isLocked.value = false }
    fun setPin(pin: String) = prefs.edit().putString("app_pin", pin).apply()
    fun getPin(): String? = prefs.getString("app_pin", null)
    fun toggleBiometric(enabled: Boolean) = prefs.edit().putBoolean("use_biometric", enabled).apply()
    fun isBiometricEnabled() = prefs.getBoolean("use_biometric", false)

    fun updateAppLimit(pkg: String, minutes: Int, isException: Boolean) {
        prefs.edit().putInt("limit_$pkg", minutes).putBoolean("except_$pkg", isException).apply()
        val currentList = _installedApps.value.toMutableList()
        val index = currentList.indexOfFirst { it.packageName == pkg }
        if (index != -1) {
            currentList[index] = currentList[index].copy(limitMinutes = minutes, isException = isException)
            _installedApps.value = currentList
        }
    }

    fun setNotificationHour(hour: Int) {
        prefs.edit().putInt("notify_hour", hour).apply()
        _notificationHour.value = hour
        scheduleNotification(hour)
    }

    private fun scheduleNotification(hour: Int) {
        val workManager = WorkManager.getInstance(getApplication())
        val currentTime = Calendar.getInstance()
        val dueTime = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
        }
        if (dueTime.before(currentTime)) dueTime.add(Calendar.HOUR_OF_DAY, 24)

        val request = PeriodicWorkRequestBuilder<NightCheckInWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(dueTime.timeInMillis - currentTime.timeInMillis, TimeUnit.MILLISECONDS)
            .addTag("night_check")
            .build()

        workManager.enqueueUniquePeriodicWork("night_check", ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    fun addResolution(t: String, q: String) = viewModelScope.launch { dao.insert(Resolution(title=t, question=q)) }
    fun deleteResolution(r: Resolution) = viewModelScope.launch { dao.delete(r) }

    // --- THIS WAS MISSING ---
    fun checkIn(r: Resolution, s: Boolean) = viewModelScope.launch {
        val n = if(s) r.streak+1 else 0
        dao.update(r.copy(streak=n, lastCheckInDate=System.currentTimeMillis()))
    }
    // ------------------------

    fun changeAppIcon(aliasName: String) {
        val context = getApplication<Application>()
        val pm = context.packageManager
        val pkg = context.packageName
        val aliases = listOf("LauncherDefault", "LauncherCalc", "LauncherNotes", "LauncherClock", "LauncherCalendar", "LauncherMessages")

        aliases.forEach { alias ->
            val component = android.content.ComponentName(pkg, "$pkg.$alias")
            val state = if (alias == aliasName) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            pm.setComponentEnabledSetting(component, state, PackageManager.DONT_KILL_APP)
        }
    }

    fun addBlockedKeyword(w: String) { val l = _blockedKeywords.value.toMutableSet().apply { add(w.lowercase()) }; saveBlockedList(l) }
    fun removeBlockedKeyword(w: String) { val l = _blockedKeywords.value.toMutableSet().apply { remove(w) }; saveBlockedList(l) }
    private fun getBlockedList() = prefs.getStringSet("blocked_words", emptySet()) ?: emptySet()
    private fun saveBlockedList(l: Set<String>) { prefs.edit().putStringSet("blocked_words", l).apply(); _blockedKeywords.value = l }
}
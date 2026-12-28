package com.flowra.flowra.core.constants

/**
 * Flowraa - Offline Planner & Expense Tracker
 * App-wide constants, protected persistence keys, and role-adaptive presets.
 */
object AppConstants {
    // App info
    const val APP_NAME = "Flowraa"
    const val APP_DESCRIPTION =
        "Offline planner & expense tracker for everyone — students, working professionals, and anyone managing their time and money."
    const val GITHUB_REPO_URL = "https://github.com/Itzjay169/Flowraa_App"
    const val GITHUB_PROFILE_URL = "https://github.com/Itzjay169"
    const val INSTAGRAM_URL = "https://www.instagram.com/jay_dev._._"
    const val PRIVACY_POLICY_URL = "https://vexoratechnology.github.io/Flowraa_Web/#/privacy"
    const val DEVELOPER_NAME = "Vexora Technology"
    const val LEAD_DEVELOPER_NAME = "Jay"
    const val COMPANY_NAME = "Vexora Technology"
    const val COMPANY_TAGLINE = "Innovating Today. Building Tomorrow."
    const val COMPANY_ABOUT =
        "Vexora Technology is a software development company dedicated to creating innovative digital products and smart technology solutions. We focus on web development, mobile applications, artificial intelligence, and custom software development.\n\nOur goal is to transform ideas into powerful, reliable, and user-friendly solutions that simplify everyday challenges and create meaningful digital experiences.\n\nDriven by innovation and creativity, we aim to build technology that makes a difference."
    const val ABOUT_FLOWRAA_DESCRIPTION =
        "Flowraa is an offline-first student planner and expense tracker crafted by Vexora Technology.\nLead Developer: Jay"
    const val COMPANY_MISSION =
        "Flowraa is proudly developed by Vexora Technology to empower students with private, distraction-free productivity."
    const val COPYRIGHT_CLAIM = "© 2026 Vexora Technology. All rights reserved."

    // Donation configuration
    const val DONATION_UPI_ID = "jaykishandas30@oksbi"
    const val DONATION_UPI_NAME = "Flowraa Developer"
    const val DONATION_PAYMENT_LINK = ""
    const val IS_DONATION_ENABLED = true

    // Notification channels (Protected IDs so user notification settings survive upgrades)
    const val STUDY_ALERT_CHANNEL_ID = "study_alerts_v2"
    const val STUDY_ALERT_CHANNEL_NAME = "Task Alerts & Reminders"
    const val STUDY_ALERT_CHANNEL_DESC =
        "High-priority notifications and sound reminders for your tasks"

    const val ALARM_ALERT_CHANNEL_ID = "task_alarm_alerts_v2"
    const val ALARM_ALERT_CHANNEL_NAME = "Task Alarms (High Priority)"
    const val ALARM_ALERT_CHANNEL_DESC =
        "Alarm sound and vibration alerts for critical schedule tasks"

    const val STUDY_LOCK_PROMPT_CHANNEL_ID = "study_lock_prompt_v1"
    const val STUDY_LOCK_PROMPT_CHANNEL_NAME = "Study Lock Start Prompt"
    const val STUDY_LOCK_PROMPT_CHANNEL_DESC =
        "High-priority prompt to accept or skip distraction blocking when task starts"

    const val STUDY_LOCK_ACTIVE_CHANNEL_ID = "study_lock_active_v1"
    const val STUDY_LOCK_ACTIVE_CHANNEL_NAME = "Study Lock Active Session"
    const val STUDY_LOCK_ACTIVE_CHANNEL_DESC =
        "Persistent timer and status notification while distraction blocking is active"

    // Notification IDs & offsets
    const val PRE_ALERT_NOTIFICATION_OFFSET = 100_000
    const val BUDGET_NOTIFICATION_OFFSET = 200_000
    const val STUDY_LOCK_ACTIVE_NOTIFICATION_ID = 8881
    const val STUDY_LOCK_COMPLETED_NOTIFICATION_ID = 8882

    // Protected persistence names
    const val DATABASE_NAME = "flowra.db"
    const val LEGACY_DATABASE_NAME = "timecash.db"
    const val DATABASE_VERSION = 4
    const val FLUTTER_PREFS_NAME = "FlutterSharedPreferences"
    const val SETTINGS_PREFS_NAME = "flowra_settings_prefs"
    const val STUDY_LOCK_PREFS_NAME = "flowra_study_lock_prefs"

    // Default settings
    const val DEFAULT_CURRENCY = "₹"
    const val DEFAULT_CURRENCY_CODE = "INR"
    const val DEFAULT_MONTHLY_BUDGET = 0.0
    const val DEFAULT_PRE_ALERT_MINUTES = 5

    // SharedPreferences keys (Protected)
    const val KEY_ONBOARDING_COMPLETE = "onboarding_complete"
    const val KEY_CURRENCY_SYMBOL = "currency_symbol"
    const val KEY_CURRENCY_CODE = "currency_code"
    const val KEY_MONTHLY_BUDGET = "monthly_budget"
    const val KEY_THEME_MODE = "theme_mode"
    const val KEY_ASTRYX_THEME = "astryx_theme_preset"
    const val KEY_PRE_ALERT_ENABLED = "pre_alert_enabled"
    const val KEY_PRE_ALERT_MINUTES = "pre_alert_minutes"
    const val KEY_SHOW_NEXT_TASK_NOTIFICATION = "show_next_task_notif"
    const val KEY_USER_NAME = "user_name"
    const val KEY_USER_ROLE = "user_role"
    const val KEY_STUDY_LOCK_MASTER_ENABLED = "study_lock_master_enabled"

    // User roles
    const val ROLE_STUDENT = "Student"
    const val ROLE_PROFESSIONAL = "Working Professional"
    const val ROLE_OTHER = "Other"
    val userRoles = listOf(ROLE_STUDENT, ROLE_PROFESSIONAL, ROLE_OTHER)

    // Task categories/subjects covering both work and study contexts
    val taskSubjects = listOf(
        "Work",
        "Study",
        "Meeting",
        "Class",
        "Assignment",
        "Revision",
        "Exam Prep",
        "Errand",
        "Exercise",
        "Health",
        "Family",
        "Personal",
        "Other",
    )

    // Subjects that trigger Study Lock option by default
    val studyLockSubjects = listOf(
        "Study",
        "Class",
        "Assignment",
        "Revision",
        "Exam Prep",
    )

    // Default subject lists lightly personalized by role
    val studentSubjects = listOf(
        "Study",
        "Class",
        "Assignment",
        "Revision",
        "Exam Prep",
        "Exercise",
        "Personal",
    )

    val professionalSubjects = listOf(
        "Work",
        "Meeting",
        "Errand",
        "Exercise",
        "Health",
        "Personal",
        "Other",
    )

    fun getTaskSubjectsForRole(role: String?): List<String> {
        return when (role) {
            ROLE_STUDENT -> {
                val set = studentSubjects.toSet()
                val others = taskSubjects.filter { it !in set }
                studentSubjects + others
            }

            ROLE_PROFESSIONAL -> {
                val set = professionalSubjects.toSet()
                val others = taskSubjects.filter { it !in set }
                professionalSubjects + others
            }

            else -> taskSubjects
        }
    }

    // Task priorities
    val taskPriorities = listOf("Normal", "Important", "Critical")

    // Task repeat types
    val repeatTypes = listOf(
        "Once",
        "Daily",
        "Weekdays",
        "Weekly",
        "Custom",
    )

    // Notification types
    val notificationTypes = listOf(
        "Silent popup",
        "Sound + vibration",
        "Alarm-style reminder",
    )

    // Task statuses
    const val STATUS_UPCOMING = "Upcoming"
    const val STATUS_RUNNING = "Running"
    const val STATUS_COMPLETED = "Completed"
    const val STATUS_MISSED = "Missed"
    const val STATUS_SKIPPED = "Skipped"

    // Study lock session statuses
    const val LOCK_STATUS_ACTIVE = "active"
    const val LOCK_STATUS_COMPLETED = "completed"
    const val LOCK_STATUS_ENDED_EARLY = "ended_early"
    const val LOCK_STATUS_SKIPPED = "skipped"
    const val LOCK_STATUS_MISSED = "missed"

    // Expense categories
    val expenseCategories = listOf(
        "Food",
        "Travel",
        "College",
        "Recharge / Internet",
        "Shopping",
        "Entertainment",
        "Health",
        "Other",
    )

    // Payment methods
    val paymentMethods = listOf(
        "Cash",
        "UPI",
        "Card",
        "Other",
    )

    // Currency options (order preserved)
    val currencies: Map<String, String> = linkedMapOf(
        "INR" to "₹",
        "USD" to "$",
        "EUR" to "€",
        "GBP" to "£",
        "JPY" to "¥",
        "AUD" to "A$",
        "CAD" to "C$",
    )

    // Donation preset amounts
    val donationPresets = listOf(10, 20, 50, 100)

    // Focus timer preset durations & quotes
    val focusMotivationalQuotes = listOf(
        "Focus on being productive instead of busy.",
        "One task at a time, one step closer.",
        "Your future self will thank you for focusing today.",
        "Discipline is choosing what you want most over what you want now.",
        "Stay offline, stay focused, get things done.",
    )

    // Default blocked distracting applications
    data class DefaultBlockedAppSpec(
        val packageName: String,
        val appName: String,
        val category: String,
    )

    val defaultBlockedApps = listOf(
        DefaultBlockedAppSpec("com.google.android.youtube", "YouTube", "Entertainment"),
        DefaultBlockedAppSpec("com.instagram.android", "Instagram", "Social"),
        DefaultBlockedAppSpec("com.facebook.katana", "Facebook", "Social"),
        DefaultBlockedAppSpec("com.whatsapp", "WhatsApp", "Communication"),
        DefaultBlockedAppSpec("com.snapchat.android", "Snapchat", "Social"),
        DefaultBlockedAppSpec("org.telegram.messenger", "Telegram", "Communication"),
        DefaultBlockedAppSpec("com.twitter.android", "X / Twitter", "Social"),
        DefaultBlockedAppSpec("com.reddit.frontpage", "Reddit", "Social"),
        DefaultBlockedAppSpec("com.netflix.mediaclient", "Netflix", "Entertainment"),
        DefaultBlockedAppSpec("com.discord", "Discord", "Social"),
    )
}

package com.example.core

import android.content.Context
import androidx.compose.runtime.compositionLocalOf
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.bahsDataStore by preferencesDataStore(name = "bahs_preferences")

enum class AppLanguage(val code: String) {
  BN("bn"),
  EN("en");

  companion object {
    fun fromCode(code: String?): AppLanguage =
      entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: BN
  }
}

class LanguagePreferences(private val context: Context) {
  private val languageKey = stringPreferencesKey("app_language")
  private val autoSyncWebKey = booleanPreferencesKey("auto_sync_web_enabled")

  val languageFlow: Flow<AppLanguage> = context.bahsDataStore.data.map { prefs ->
    AppLanguage.fromCode(prefs[languageKey])
  }

  val autoSyncWebFlow: Flow<Boolean> = context.bahsDataStore.data.map { prefs ->
    prefs[autoSyncWebKey] ?: true
  }

  suspend fun setLanguage(language: AppLanguage) {
    context.bahsDataStore.edit { prefs ->
      prefs[languageKey] = language.code
    }
  }

  suspend fun setAutoSyncWeb(enabled: Boolean) {
    context.bahsDataStore.edit { prefs ->
      prefs[autoSyncWebKey] = enabled
    }
  }
}

val LocalAppLanguage = compositionLocalOf { AppLanguage.BN }

fun biText(language: AppLanguage, bn: String, en: String): String =
  if (language == AppLanguage.BN) bn else en

fun formatClassName(language: AppLanguage, classLevel: Int): String = when (classLevel) {
  6 -> biText(language, "৬ষ্ঠ শ্রেণি", "Class 6")
  7 -> biText(language, "৭ম শ্রেণি", "Class 7")
  8 -> biText(language, "৮ম শ্রেণি", "Class 8")
  9 -> biText(language, "৯ম শ্রেণি", "Class 9")
  10 -> biText(language, "১০ম শ্রেণি", "Class 10")
  else -> biText(language, "শ্রেণি $classLevel", "Class $classLevel")
}

fun formatSectionName(language: AppLanguage, section: String): String = when (section.uppercase()) {
  "A" -> biText(language, "ক শাখা (ছেলে)", "Section A (Boys)")
  "B" -> biText(language, "খ শাখা (মেয়ে)", "Section B (Girls)")
  else -> biText(language, "সকল শাখা", "All Sections")
}

fun formatSectionShort(language: AppLanguage, section: String): String = when (section.uppercase()) {
  "A" -> biText(language, "ক · ছেলে", "A · Boys")
  "B" -> biText(language, "খ · মেয়ে", "B · Girls")
  else -> biText(language, "সকল", "All")
}

fun formatGroupName(language: AppLanguage, group: String): String = when (group.uppercase()) {
  "ALL" -> biText(language, "সব বিভাগ (বিভাগ ছাড়া)", "All Groups (Combined)")
  "SCIENCE" -> biText(language, "বিজ্ঞান", "Science")
  "ARTS" -> biText(language, "মানবিক", "Arts")
  "COMMERCE" -> biText(language, "ব্যবসায় শিক্ষা", "Commerce")
  else -> biText(language, "সাধারণ", "General")
}

fun formatFeeType(language: AppLanguage, feeType: String): String = when (feeType.uppercase()) {
  "TUITION" -> biText(language, "মাসিক বেতন", "Tuition Fee")
  "EXAM" -> biText(language, "পরীক্ষার ফি", "Exam Fee")
  "SESSION" -> biText(language, "সেশন চার্জ", "Session Fee")
  "SPORTS" -> biText(language, "ক্রীড়া ফি", "Sports Fee")
  "ADMISSION" -> biText(language, "ভর্তি ফি", "Admission Fee")
  else -> biText(language, "বিবিধ ফি", "Misc Fee")
}

fun formatPaymentMethod(language: AppLanguage, method: String): String = when (method.uppercase()) {
  "BKASH" -> biText(language, "বিকাশ (সিমুলেটেড)", "bKash (Mock)")
  "NAGAD" -> biText(language, "নগদ (সিমুলেটেড)", "Nagad (Mock)")
  else -> biText(language, "নগদ অর্থ (ক্যাশ)", "Cash")
}

fun formatExamTerm(language: AppLanguage, term: String): String = when (term.uppercase()) {
  "HALF_YEARLY" -> biText(language, "অর্ধবার্ষিক পরীক্ষা", "Half-Yearly Exam")
  "ANNUAL" -> biText(language, "বার্ষিক পরীক্ষা", "Annual Exam")
  "PRE_TEST" -> biText(language, "প্রাক-নির্বাচনী পরীক্ষা", "Pre-Test Exam")
  "TEST" -> biText(language, "নির্বাচনী পরীক্ষা", "Test Exam")
  else -> term
}

fun toBanglaDigits(input: String): String {
  val digits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
  val sb = StringBuilder(input.length)
  for (ch in input) {
    if (ch in '0'..'9') sb.append(digits[ch - '0']) else sb.append(ch)
  }
  return sb.toString()
}

fun formatNum(language: AppLanguage, value: Number): String {
  val str = value.toString()
  return if (language == AppLanguage.BN) toBanglaDigits(str) else str
}

fun formatTaka(language: AppLanguage, amount: Int): String {
  val formatted = "%,d".format(amount)
  return if (language == AppLanguage.BN) "৳${toBanglaDigits(formatted)}" else "৳$formatted"
}

object SchoolConstants {
  const val SCHOOL_NAME_BN = "বড়হাতিয়া আদর্শ উচ্চ বিদ্যালয়"
  const val SCHOOL_NAME_EN = "Barahatia Adarsha High School"
  const val SCHOOL_ESTD_BN = "স্থাপিত: ১৯৭৩"
  const val SCHOOL_ESTD_EN = "ESTD. 1973"
  const val SCHOOL_EIIN = "104554"
  const val SCHOOL_MPO = "0218061302"
  const val WEBSITE_URL = "https://bahslc.edu.bd"
  const val WEBSITE_HOST = "bahslc.edu.bd"
  const val SCHOOL_LOCATION_BN = "বড়হাতিয়া, লোহাগাড়া, চট্টগ্রাম"
  const val SCHOOL_LOCATION_EN = "Barahatia, Lohagara, Chattogram"
  val CLASSES = listOf(6, 7, 8, 9, 10)
  val SECTIONS = listOf("A", "B")
  val BLOOD_GROUPS = listOf("A+", "A-", "B+", "B-", "O+", "O-", "AB+", "AB-")
  val EXAM_TERMS = listOf("HALF_YEARLY", "ANNUAL", "PRE_TEST", "TEST")
  val FEE_TYPES = listOf("TUITION", "EXAM", "SESSION", "SPORTS", "ADMISSION", "MISC")
  val PAYMENT_METHODS = listOf("CASH", "BKASH", "NAGAD")
  val WEEK_DAYS = listOf("SUN", "MON", "TUE", "WED", "THU")
  val PERIOD_SLOTS: Map<Int, String> = mapOf(
    1 to "09:00-09:45",
    2 to "09:45-10:30",
    3 to "10:30-11:15",
    4 to "11:30-12:15",
    5 to "12:15-01:00",
    6 to "01:00-01:45",
    7 to "01:45-02:30",
  )
}

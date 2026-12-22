package com.example.domain

data class NctbSubject(
  val code: String,
  val nameBn: String,
  val nameEn: String,
  val maxTheory: Int,
  val maxMcq: Int,
  val maxPractical: Int,
  val totalMarks: Int = maxTheory + maxMcq + maxPractical,
  val hasPractical: Boolean = maxPractical > 0,
  val pairGroup: String? = null, // "BANGLA_PAIR" or "ENGLISH_PAIR" for SSC dual-paper subjects
)

object NctbCurriculum {

  private val juniorSubjects = listOf(
    NctbSubject("BAN", "বাংলা", "Bangla", maxTheory = 70, maxMcq = 30, maxPractical = 0),
    NctbSubject("ENG", "ইংরেজি", "English", maxTheory = 100, maxMcq = 0, maxPractical = 0),
    NctbSubject("MATH", "গণিত", "Mathematics", maxTheory = 70, maxMcq = 30, maxPractical = 0),
    NctbSubject("SCI", "বিজ্ঞান", "Science", maxTheory = 70, maxMcq = 30, maxPractical = 0),
    NctbSubject("HSS", "ইতিহাস ও সামাজিক বিজ্ঞান", "History & Social Science", maxTheory = 70, maxMcq = 30, maxPractical = 0),
    NctbSubject("DTECH", "ডিজিটাল প্রযুক্তি", "Digital Technology", maxTheory = 50, maxMcq = 25, maxPractical = 25),
    NctbSubject("WELL", "স্বাস্থ্য সুরক্ষা", "Well-being", maxTheory = 75, maxMcq = 0, maxPractical = 25),
    NctbSubject("ART", "শিল্প ও সংস্কৃতি", "Arts & Culture", maxTheory = 75, maxMcq = 0, maxPractical = 25),
    NctbSubject("LIFE", "জীবন ও জীবিকা", "Life & Livelihood", maxTheory = 75, maxMcq = 0, maxPractical = 25),
    NctbSubject("REL", "ধর্ম শিক্ষা", "Religious Studies", maxTheory = 70, maxMcq = 30, maxPractical = 0),
  )

  private val secondaryCommon = listOf(
    NctbSubject("BAN1", "বাংলা ১ম পত্র", "Bangla 1st Paper", maxTheory = 70, maxMcq = 30, maxPractical = 0, pairGroup = "BANGLA_PAIR"),
    NctbSubject("BAN2", "বাংলা ২য় পত্র", "Bangla 2nd Paper", maxTheory = 70, maxMcq = 30, maxPractical = 0, pairGroup = "BANGLA_PAIR"),
    NctbSubject("ENG1", "ইংরেজি ১ম পত্র", "English 1st Paper", maxTheory = 100, maxMcq = 0, maxPractical = 0, pairGroup = "ENGLISH_PAIR"),
    NctbSubject("ENG2", "ইংরেজি ২য় পত্র", "English 2nd Paper", maxTheory = 100, maxMcq = 0, maxPractical = 0, pairGroup = "ENGLISH_PAIR"),
    NctbSubject("MATH", "গণিত", "Mathematics", maxTheory = 70, maxMcq = 30, maxPractical = 0),
    NctbSubject("REL", "ধর্ম ও নৈতিক শিক্ষা", "Religion & Moral Education", maxTheory = 70, maxMcq = 30, maxPractical = 0),
    NctbSubject("ICT", "তথ্য ও যোগাযোগ প্রযুক্তি", "ICT", maxTheory = 25, maxMcq = 25, maxPractical = 25),
    NctbSubject("AGRI", "কৃষি শিক্ষা / গার্হস্থ্য বিজ্ঞান", "Agriculture / Home Science", maxTheory = 50, maxMcq = 25, maxPractical = 25),
  )

  private val scienceSubjects = listOf(
    NctbSubject("PHY", "পদার্থবিজ্ঞান", "Physics", maxTheory = 50, maxMcq = 25, maxPractical = 25),
    NctbSubject("CHEM", "রসায়ন", "Chemistry", maxTheory = 50, maxMcq = 25, maxPractical = 25),
    NctbSubject("BIO", "জীববিজ্ঞান", "Biology", maxTheory = 50, maxMcq = 25, maxPractical = 25),
    NctbSubject("HMATH", "উচ্চতর গণিত", "Higher Mathematics", maxTheory = 50, maxMcq = 25, maxPractical = 25),
  )

  private val artsSubjects = listOf(
    NctbSubject("GEO", "ভূগোল ও পরিবেশ", "Geography & Environment", maxTheory = 50, maxMcq = 25, maxPractical = 25),
    NctbSubject("CIV", "পৌরনীতি ও নাগরিকতা", "Civics & Citizenship", maxTheory = 70, maxMcq = 30, maxPractical = 0),
    NctbSubject("HIST", "বাংলাদেশের ইতিহাস ও বিশ্বসভ্যতা", "History & World Civilization", maxTheory = 70, maxMcq = 30, maxPractical = 0),
    NctbSubject("ECON", "অর্থনীতি", "Economics", maxTheory = 70, maxMcq = 30, maxPractical = 0),
  )

  private val commerceSubjects = listOf(
    NctbSubject("ACC", "হিসাববিজ্ঞান", "Accounting", maxTheory = 70, maxMcq = 30, maxPractical = 0),
    NctbSubject("FIN", "ফিন্যান্স ও ব্যাংকিং", "Finance & Banking", maxTheory = 70, maxMcq = 30, maxPractical = 0),
    NctbSubject("BENT", "ব্যবসায় উদ্যোগ", "Business Entrepreneurship", maxTheory = 70, maxMcq = 30, maxPractical = 0),
    NctbSubject("GSCI", "বিজ্ঞান", "General Science", maxTheory = 70, maxMcq = 30, maxPractical = 0),
  )

  fun subjectsFor(classLevel: Int, groupName: String): List<NctbSubject> {
    if (classLevel <= 8) return juniorSubjects
    return when (groupName.uppercase()) {
      "SCIENCE" -> secondaryCommon + scienceSubjects
      "ARTS" -> secondaryCommon + artsSubjects
      "COMMERCE" -> secondaryCommon + commerceSubjects
      else -> secondaryCommon
    }
  }

  fun findSubject(classLevel: Int, groupName: String, subjectCode: String): NctbSubject? =
    subjectsFor(classLevel, groupName).firstOrNull { it.code.equals(subjectCode, ignoreCase = true) }

  fun groupsForClass(classLevel: Int): List<String> =
    if (classLevel <= 8) listOf("GENERAL") else listOf("SCIENCE", "ARTS", "COMMERCE")
}

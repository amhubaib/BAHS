package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.SchoolConstants
import com.example.core.biText
import com.example.core.formatClassName
import com.example.core.formatNum
import com.example.core.formatSectionShort
import com.example.data.firebase.BahsRepository
import com.example.data.model.AttendanceRecord
import com.example.data.model.LeaveRequest
import com.example.data.model.Student
import com.example.data.model.UiState
import com.example.ui.components.ClassSectionFilterBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ExportActionBar
import com.example.ui.components.SchoolBrandHeader
import com.example.ui.theme.AcademicNavy
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.WarningAmber
import com.example.util.CsvExporter
import com.example.util.ExtendedPdfExporter

@Composable
fun AttendanceScreen(
  language: AppLanguage,
  onToggleLanguage: () -> Unit,
  studentsState: UiState<List<Student>>,
  attendanceState: UiState<List<AttendanceRecord>>,
  onSaveAttendance: (String, Int, String, Map<String, String>, Boolean) -> Unit,
  approvedLeaves: List<LeaveRequest> = emptyList(),
  lockedClass: Int? = null,
  lockedSection: String? = null,
  onMessage: (String) -> Unit = {},
) {
  val context = LocalContext.current
  val isSectionLocked = lockedClass != null && lockedSection != null
  var selectedTab by remember { mutableIntStateOf(0) }
  var selectedClass by remember(lockedClass) { mutableIntStateOf(lockedClass ?: 6) }
  var selectedSection by remember(lockedSection) { mutableStateOf(lockedSection ?: "A") }
  val dateKey = remember { BahsRepository.todayIso() }

  val allStudents = (studentsState as? UiState.Success)?.data.orEmpty()
  val allRecords = (attendanceState as? UiState.Success)?.data.orEmpty()
  val classStudents = remember(allStudents, selectedClass, selectedSection, lockedClass, lockedSection) {
    val effCls = lockedClass ?: selectedClass
    val effSec = lockedSection ?: selectedSection
    allStudents
      .filter { it.classLevel.toInt() == effCls && it.section.equals(effSec, true) && it.status == "ACTIVE" }
      .sortedBy { it.rollNumber }
  }

  val existingToday = remember(allRecords, dateKey, selectedClass, selectedSection) {
    allRecords.firstOrNull {
      it.dateKey == dateKey && it.classLevel.toInt() == selectedClass && it.section == selectedSection
    }
  }

  val excusedIds = remember(approvedLeaves, dateKey) {
    approvedLeaves
      .filter { it.status == "APPROVED" && it.applicantType == "STUDENT" && dateKey >= it.fromDate && dateKey <= it.toDate }
      .map { it.applicantId }
      .toSet()
  }

  val toggles = remember { mutableStateMapOf<String, String>() }
  LaunchedEffect(classStudents, existingToday, excusedIds) {
    toggles.clear()
    for (s in classStudents) {
      toggles[s.id] = existingToday?.entries?.get(s.id)
        ?: if (s.id in excusedIds) "EXCUSED" else "PRESENT"
    }
  }

  val presentCount = classStudents.count { (toggles[it.id] ?: "PRESENT") == "PRESENT" }
  val excusedCount = classStudents.count { toggles[it.id] == "EXCUSED" }
  val absentStudents = classStudents.filter { toggles[it.id] == "ABSENT" }

  Column(modifier = Modifier.fillMaxSize()) {
    SchoolBrandHeader(
      language = language,
      title = biText(language, "দৈনিক উপস্থিতি যাচাই", "Daily Attendance"),
      subtitle = "$dateKey • ${formatClassName(language, selectedClass)} (${formatSectionShort(language, selectedSection)})",
      onToggleLanguage = onToggleLanguage,
    )

    PrimaryTabRow(selectedTabIndex = selectedTab) {
      Tab(
        selected = selectedTab == 0,
        onClick = { selectedTab = 0 },
        text = { Text(biText(language, "হাজিরা খাতা", "Register")) },
      )
      Tab(
        selected = selectedTab == 1,
        onClick = { selectedTab = 1 },
        text = { Text(biText(language, "মাসিক রিপোর্ট", "Monthly Report")) },
      )
    }

    Spacer(Modifier.height(10.dp))
    if (isSectionLocked && lockedClass != null && lockedSection != null) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = AcademicNavy.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, AcademicNavy.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
      ) {
        Text(
          biText(
            language,
            "শ্রেণি শিক্ষক নির্ধারিত শাখা: ${formatClassName(language, lockedClass)} · ${formatSectionShort(language, lockedSection)}",
            "Assigned Branch: ${formatClassName(language, lockedClass)} · ${formatSectionShort(language, lockedSection)}",
          ),
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
          color = AcademicNavy,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
      }
    } else {
      ClassSectionFilterBar(
        language = language,
        selectedClass = selectedClass,
        onSelectClass = { if (it != null) selectedClass = it },
        selectedSection = selectedSection,
        onSelectSection = { if (it != null) selectedSection = it },
        allowAll = false,
      )
    }
    Spacer(Modifier.height(8.dp))

    if (classStudents.isEmpty()) {
      EmptyStateCard(
        title = biText(language, "এই শাখায় কোনো শিক্ষার্থী নেই", "No students in this section"),
        message = biText(
          language,
          "শিক্ষার্থী মডিউল থেকে আগে শিক্ষার্থী যোগ করুন।",
          "Add students to this class and section from the Students tab first.",
        ),
        icon = Icons.Filled.FactCheck,
      )
      return@Column
    }

    if (selectedTab == 0) {
      Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
      ) {
        Row(
          modifier = Modifier.padding(12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              "${biText(language, "উপস্থিত", "P")}: ${formatNum(language, presentCount)}  |  ${biText(language, "অনুপস্থিত", "A")}: ${formatNum(language, absentStudents.size)}  |  ${biText(language, "ছুটি", "L")}: ${formatNum(language, excusedCount)}",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
            Text(
              "${biText(language, "মোট শিক্ষার্থী", "Total")}: ${formatNum(language, classStudents.size)}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          OutlinedButton(
            onClick = { classStudents.forEach { toggles[it.id] = "PRESENT" } },
          ) {
            Icon(Icons.Filled.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(biText(language, "সবাই উপস্থিত", "All P"))
          }
        }
      }

      LazyColumn(
        modifier = Modifier.weight(1f),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(classStudents, key = { it.id }) { student ->
          val status = toggles[student.id] ?: "PRESENT"
          val isPresent = status == "PRESENT"
          val isExcused = status == "EXCUSED"
          val accent = when {
            isPresent -> SuccessEmerald
            isExcused -> WarningAmber
            else -> CrimsonRed
          }
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(40.dp)
                  .clip(CircleShape)
                  .background(accent),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  formatNum(language, student.rollNumber),
                  color = Color.White,
                  fontWeight = FontWeight.Bold,
                )
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(biText(language, student.nameBn, student.nameEn), fontWeight = FontWeight.SemiBold)
                Text(
                  if (isExcused) biText(language, "অনুমোদিত ছুটি", "Excused Leave") else student.parentPhone,
                  style = MaterialTheme.typography.bodySmall,
                  color = if (isExcused) WarningAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(
                  onClick = { toggles[student.id] = "PRESENT" },
                  shape = RoundedCornerShape(10.dp),
                  color = if (isPresent) SuccessEmerald else MaterialTheme.colorScheme.surfaceVariant,
                  modifier = Modifier.testTag("att_p_${student.id}"),
                ) {
                  Text(
                    text = "P",
                    color = if (isPresent) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                  )
                }
                Surface(
                  onClick = { toggles[student.id] = "EXCUSED" },
                  shape = RoundedCornerShape(10.dp),
                  color = if (isExcused) WarningAmber else MaterialTheme.colorScheme.surfaceVariant,
                  modifier = Modifier.testTag("att_e_${student.id}"),
                ) {
                  Text(
                    text = "L",
                    color = if (isExcused) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                  )
                }
                Surface(
                  onClick = { toggles[student.id] = "ABSENT" },
                  shape = RoundedCornerShape(10.dp),
                  color = if (status == "ABSENT") CrimsonRed else MaterialTheme.colorScheme.surfaceVariant,
                  modifier = Modifier.testTag("att_a_${student.id}"),
                ) {
                  Text(
                    text = "A",
                    color = if (status == "ABSENT") Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                  )
                }
              }
            }
          }
        }
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Button(
          onClick = {
            onSaveAttendance(dateKey, selectedClass, selectedSection, toggles.toMap(), false)
          },
          colors = ButtonDefaults.buttonColors(containerColor = AcademicNavy),
          modifier = Modifier.weight(1f).height(50.dp).testTag("save_attendance_button"),
        ) {
          Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(biText(language, "হাজিরা সংরক্ষণ", "Save"))
        }
        if (absentStudents.isNotEmpty()) {
          Button(
            onClick = {
              val numbers = absentStudents.map { it.parentPhone.trim() }.filter { it.isNotBlank() }.joinToString(";")
              val body = "${SchoolConstants.SCHOOL_NAME_EN}: Notice — Your ward was marked absent today ($dateKey) in Class $selectedClass-$selectedSection."
              val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("smsto:$numbers")
                putExtra("sms_body", body)
              }
              runCatching { context.startActivity(intent) }
              onSaveAttendance(dateKey, selectedClass, selectedSection, toggles.toMap(), true)
            },
            colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
            modifier = Modifier.weight(1f).height(50.dp).testTag("send_absent_sms_button"),
          ) {
            Icon(Icons.Filled.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(biText(language, "SMS নোটিশ", "Absent SMS"))
          }
        }
      }
    } else {
      val monthPrefix = dateKey.take(7)
      val monthRecords = allRecords.filter {
        it.dateKey.startsWith(monthPrefix) &&
          it.classLevel.toInt() == selectedClass &&
          it.section == selectedSection
      }
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        item {
          ExportActionBar(
            language = language,
            pdfLabelBn = "মাসিক হাজিরা PDF",
            pdfLabelEn = "Attendance PDF",
            modifier = Modifier.padding(0.dp),
            onDownloadPdf = {
              ExtendedPdfExporter.exportAttendancePdf(context, monthRecords, "${monthPrefix}_C${selectedClass}${selectedSection}")
                .onSuccess { onMessage("Saved PDF: $it") }
                .onFailure { onMessage("PDF failed: ${it.message}") }
            },
            onExportCsv = {
              CsvExporter.exportAttendance(context, monthRecords)
                .onSuccess { onMessage("Saved CSV: $it") }
                .onFailure { onMessage("CSV failed: ${it.message}") }
            },
          )
          Spacer(Modifier.height(6.dp))
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
          ) {
            Text(
              text = "${biText(language, "মাস", "Month")}: $monthPrefix  •  ${biText(language, "মোট কার্যদিবস", "Recorded Days")}: ${formatNum(language, monthRecords.size)}",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.fillMaxWidth().padding(14.dp),
            )
          }
        }
        items(classStudents, key = { "rep_${it.id}" }) { stu ->
          val totalDays = monthRecords.count { it.entries.containsKey(stu.id) }
          val presentDays = monthRecords.count { it.entries[stu.id] == "PRESENT" }
          val pct = if (totalDays > 0) (presentDays * 100) / totalDays else 0
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${formatNum(language, stu.rollNumber)}. ${biText(language, stu.nameBn, stu.nameEn)}", fontWeight = FontWeight.SemiBold)
                Text(
                  "${formatNum(language, pct)}% (${formatNum(language, presentDays)}/${formatNum(language, totalDays)})",
                  fontWeight = FontWeight.Bold,
                  color = if (pct >= 75) SuccessEmerald else CrimsonRed,
                )
              }
              LinearProgressIndicator(
                progress = { pct / 100f },
                color = if (pct >= 75) SuccessEmerald else CrimsonRed,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(6.dp)),
              )
            }
          }
        }
      }
    }
  }
}

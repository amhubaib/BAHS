package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.SchoolConstants
import com.example.core.biText
import com.example.core.formatClassName
import com.example.core.formatGroupName
import com.example.core.formatNum
import com.example.core.formatTaka
import com.example.data.model.AdmissionApplication
import com.example.data.model.Student
import com.example.data.model.UiState
import com.example.domain.NctbCurriculum
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.ExportActionBar
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.SchoolBrandHeader
import com.example.ui.components.SectionPillBadge
import com.example.ui.components.StatusPill
import com.example.ui.theme.AcademicNavy
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.SuccessEmerald
import com.example.util.ExtendedPdfExporter

@Composable
fun AdmissionScreen(
  language: AppLanguage,
  onToggleLanguage: () -> Unit,
  onBack: () -> Unit,
  admissionsState: UiState<List<AdmissionApplication>>,
  studentsState: UiState<List<Student>>,
  onSubmitApplication: (AdmissionApplication, () -> Unit) -> Unit,
  onApproveApplication: (AdmissionApplication, List<Student>, Boolean) -> Unit,
  lockedClass: Int? = null,
  lockedSection: String? = null,
  onMessage: (String) -> Unit = {},
) {
  val context = LocalContext.current
  val isSectionLocked = lockedClass != null && lockedSection != null
  var showForm by remember { mutableStateOf(false) }
  var filterStatus by remember { mutableStateOf("ALL") }

  val students = (studentsState as? UiState.Success)?.data.orEmpty()
  val allApps = (admissionsState as? UiState.Success)?.data.orEmpty()
  val filtered = remember(allApps, filterStatus, lockedClass, lockedSection) {
    allApps
      .filter { app ->
        val appSec = app.assignedSection.ifBlank { if (app.gender.equals("GIRL", true)) "B" else "A" }
        val branchOk = !isSectionLocked || (app.targetClass.toInt() == lockedClass && appSec.equals(lockedSection, true))
        branchOk && (filterStatus == "ALL" || app.status == filterStatus)
      }
      .sortedByDescending { it.meritScore }
  }

  Scaffold(
    floatingActionButton = {
      FloatingActionButton(
        onClick = { showForm = true },
        containerColor = AcademicNavy,
        contentColor = Color.White,
        modifier = Modifier.testTag("new_admission_fab"),
      ) {
        Icon(Icons.Filled.Add, contentDescription = "New Admission")
      }
    },
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(bottom = innerPadding.calculateBottomPadding()),
    ) {
      SchoolBrandHeader(
        language = language,
        title = biText(language, "ভর্তি ও এনরোলমেন্ট", "Admission & Enrollment"),
        subtitle = biText(language, "মেধাভিত্তিক শাখা ও স্বয়ংক্রিয় রোল বিন্যাস", "Merit Approval & Auto Roll Assignment"),
        onToggleLanguage = onToggleLanguage,
        onBack = onBack,
      )

      LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(listOf("ALL", "PENDING", "APPROVED")) { st ->
          FilterChip(
            selected = filterStatus == st,
            onClick = { filterStatus = st },
            label = {
              Text(
                when (st) {
                  "PENDING" -> biText(language, "অপেক্ষমাণ", "Pending")
                  "APPROVED" -> biText(language, "অনুমোদিত", "Approved")
                  else -> biText(language, "সকল আবেদন", "All")
                }
              )
            },
          )
        }
      }

      ExportActionBar(
        language = language,
        pdfLabelBn = "ভর্তি তালিকা PDF",
        pdfLabelEn = "Admissions PDF",
        onDownloadPdf = {
          ExtendedPdfExporter.exportAdmissionsPdf(context, filtered)
            .onSuccess { onMessage("Saved PDF: $it") }
            .onFailure { onMessage("PDF failed: ${it.message}") }
        },
      )

      when (admissionsState) {
        is UiState.Loading -> LoadingStateBox(biText(language, "আবেদন লোড হচ্ছে...", "Loading applications..."))
        is UiState.Error -> ErrorStateCard(admissionsState.message)
        is UiState.Success -> {
          if (filtered.isEmpty()) {
            EmptyStateCard(
              title = biText(language, "কোনো ভর্তি আবেদন নেই", "No admission applications"),
              message = biText(
                language,
                "অনলাইন বা অফিস ভর্তির নতুন আবেদন যোগ করতে + বাটনে ট্যাপ করুন।",
                "Tap + to submit an online or office admission form for Class 6–10.",
              ),
              icon = Icons.Filled.HowToReg,
            )
          } else {
            LazyColumn(
              contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              items(filtered, key = { it.id }) { app ->
                AdmissionCard(
                  language = language,
                  app = app,
                  onApproveAndEnroll = { onApproveApplication(app, students, true) },
                )
              }
              item { Spacer(Modifier.height(72.dp)) }
            }
          }
        }
      }
    }
  }

  if (showForm) {
    AdmissionFormDialog(
      language = language,
      lockedClass = lockedClass,
      lockedSection = lockedSection,
      onDismiss = { showForm = false },
      onSubmit = { app -> onSubmitApplication(app) { showForm = false } },
    )
  }
}

@Composable
private fun AdmissionCard(
  language: AppLanguage,
  app: AdmissionApplication,
  onApproveAndEnroll: () -> Unit,
) {
  val assignedSection = app.assignedSection.ifBlank { if (app.gender == "GIRL") "B" else "A" }
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          biText(language, app.applicantNameBn, app.applicantNameEn),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        StatusPill(
          text = if (app.status == "APPROVED") biText(language, "ভর্তি সম্পন্ন", "Enrolled")
          else biText(language, "অপেক্ষমাণ", "Pending"),
          positive = app.status == "APPROVED",
        )
      }
      Text(
        "${formatClassName(language, app.targetClass.toInt())} • ${formatGroupName(language, app.groupName)} • ${biText(language, "মেধা", "Merit")}: ${formatNum(language, app.meritScore)}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        "${biText(language, "অভিভাবক", "Guardian")}: ${app.parentName} (${app.parentPhone})",
        style = MaterialTheme.typography.bodySmall,
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
          SectionPillBadge(language, assignedSection)
          Text(
            "${biText(language, "ভর্তি ফি", "Fee")}: ${formatTaka(language, app.admissionFee.toInt())}",
            style = MaterialTheme.typography.labelMedium,
            color = if (app.feePaid) SuccessEmerald else CrimsonRed,
            fontWeight = FontWeight.SemiBold,
          )
        }
        if (app.status == "APPROVED" && app.assignedRoll > 0) {
          Text(
            "${biText(language, "রোল", "Roll")}: ${formatNum(language, app.assignedRoll)}",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = AcademicNavy,
          )
        }
      }
      if (app.status == "PENDING") {
        Spacer(Modifier.height(4.dp))
        Button(
          onClick = onApproveAndEnroll,
          colors = ButtonDefaults.buttonColors(containerColor = SuccessEmerald),
          modifier = Modifier.fillMaxWidth().testTag("approve_admission_${app.id}"),
        ) {
          Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.size(6.dp))
          Text(biText(language, "অনুমোদন ও স্বয়ংক্রিয় রোল প্রদান", "Approve, Collect Fee & Auto Roll"))
        }
      }
    }
  }
}

@Composable
private fun AdmissionFormDialog(
  language: AppLanguage,
  lockedClass: Int? = null,
  lockedSection: String? = null,
  onDismiss: () -> Unit,
  onSubmit: (AdmissionApplication) -> Unit,
) {
  var nameBn by remember { mutableStateOf("") }
  var nameEn by remember { mutableStateOf("") }
  var gender by remember { mutableStateOf(if (lockedSection == "B") "GIRL" else "BOY") }
  var targetClass by remember { mutableIntStateOf(lockedClass ?: 6) }
  var groupName by remember { mutableStateOf(if (targetClass >= 9) "SCIENCE" else "GENERAL") }
  var parentName by remember { mutableStateOf("") }
  var motherName by remember { mutableStateOf("") }
  var dateOfBirth by remember { mutableStateOf("") }
  var parentPhone by remember { mutableStateOf("") }
  var address by remember { mutableStateOf("") }
  var previousSchool by remember { mutableStateOf("") }
  var bloodGroup by remember { mutableStateOf("O+") }
  var meritScore by remember { mutableStateOf("80") }
  var admissionFee by remember { mutableStateOf("1500") }
  var feePaid by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(biText(language, "নতুন ভর্তি আবেদন ফর্ম", "New Admission Form"), fontWeight = FontWeight.Bold) },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(value = nameBn, onValueChange = { nameBn = it }, label = { Text(biText(language, "নাম (বাংলা)", "Name (Bangla)")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = nameEn, onValueChange = { nameEn = it }, label = { Text(biText(language, "নাম (ইংরেজি)", "Name (English)")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        if (lockedSection == null) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = gender == "BOY", onClick = { gender = "BOY" }, label = { Text(biText(language, "ক শাখা (ছেলে)", "Sec A (Boys)")) })
            FilterChip(selected = gender == "GIRL", onClick = { gender = "GIRL" }, label = { Text(biText(language, "খ শাখা (মেয়ে)", "Sec B (Girls)")) })
          }
        }
        if (lockedClass == null) {
          Text(biText(language, "শ্রেণি নির্বাচন", "Select Class"), style = MaterialTheme.typography.labelMedium)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(SchoolConstants.CLASSES) { cls ->
              FilterChip(
                selected = targetClass == cls,
                onClick = {
                  targetClass = cls
                  groupName = if (cls <= 8) "GENERAL" else "SCIENCE"
                },
                label = { Text(formatNum(language, cls)) },
              )
            }
          }
        }
        if (targetClass >= 9) {
          Text(
            biText(language, "বিভাগ নির্বাচন (নবম ও দশম শ্রেণি) *", "Department / Group (Class 9–10) *"),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = AcademicNavy,
          )
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(NctbCurriculum.groupsForClass(targetClass)) { g ->
              FilterChip(
                selected = groupName == g,
                onClick = { groupName = g },
                label = { Text(formatGroupName(language, g)) },
              )
            }
          }
        }
        OutlinedTextField(value = parentName, onValueChange = { parentName = it }, label = { Text(biText(language, "পিতার / অভিভাবকের নাম", "Father / Guardian Name")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = motherName, onValueChange = { motherName = it }, label = { Text(biText(language, "মাতার নাম (ঐচ্ছিক)", "Mother's Name (Optional)")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = dateOfBirth, onValueChange = { dateOfBirth = it }, label = { Text(biText(language, "জন্মতারিখ (ঐচ্ছিক, YYYY-MM-DD)", "Date of Birth (Optional)")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = parentPhone, onValueChange = { parentPhone = it }, label = { Text(biText(language, "মোবাইল নম্বর", "Parent Phone")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = previousSchool, onValueChange = { previousSchool = it }, label = { Text(biText(language, "পূর্ববর্তী বিদ্যালয় (ঐচ্ছিক)", "Previous School (Optional)")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text(biText(language, "ঠিকানা (ঐচ্ছিক)", "Address (Optional)")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = meritScore, onValueChange = { meritScore = it }, label = { Text(biText(language, "মেধা স্কোর", "Merit")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
          OutlinedTextField(value = admissionFee, onValueChange = { admissionFee = it.filter(Char::isDigit) }, label = { Text(biText(language, "ভর্তি ফি", "Fee")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(SchoolConstants.BLOOD_GROUPS) { bg ->
            FilterChip(selected = bloodGroup == bg, onClick = { bloodGroup = bg }, label = { Text(bg) })
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(biText(language, "ভর্তি ফি ইতিমধ্যে আদায়", "Fee Already Paid"))
          Switch(checked = feePaid, onCheckedChange = { feePaid = it })
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (nameBn.isBlank() && nameEn.isBlank()) return@Button
          onSubmit(
            AdmissionApplication(
              applicantNameBn = nameBn,
              applicantNameEn = nameEn,
              gender = gender,
              targetClass = targetClass.toLong(),
              groupName = if (targetClass >= 9) groupName else "GENERAL",
              parentName = parentName,
              motherName = motherName,
              dateOfBirth = dateOfBirth,
              parentPhone = parentPhone,
              address = address,
              bloodGroup = bloodGroup,
              previousSchool = previousSchool,
              meritScore = meritScore.toDoubleOrNull() ?: 0.0,
              admissionFee = admissionFee.toLongOrNull() ?: 1500L,
              feePaid = feePaid,
            )
          )
        },
        modifier = Modifier.testTag("submit_admission_button"),
      ) {
        Text(biText(language, "আবেদন জমা দিন", "Submit"))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(biText(language, "বাতিল", "Cancel")) }
    },
  )
}

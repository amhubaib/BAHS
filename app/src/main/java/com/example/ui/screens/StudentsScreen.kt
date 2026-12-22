package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppLanguage
import com.example.core.SchoolConstants
import com.example.core.biText
import com.example.core.formatClassName
import com.example.core.formatGroupName
import com.example.core.formatNum
import com.example.core.formatSectionName
import com.example.data.model.Student
import com.example.data.model.UiState
import com.example.domain.NctbCurriculum
import com.example.ui.components.ClassSectionFilterBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.ExportActionBar
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.SchoolBrandHeader
import com.example.ui.components.SectionPillBadge
import com.example.ui.components.StatusPill
import com.example.ui.theme.AcademicNavy
import com.example.ui.theme.AcademicNavyDark
import com.example.ui.theme.CrestGold
import com.example.ui.theme.CrimsonRed
import com.example.util.BarcodeView
import com.example.util.CsvExporter
import com.example.util.ExtendedPdfExporter
import com.example.util.PdfExporter
import com.example.util.PhotoBase64Helper
import com.example.util.StudentPhotoStore

@Composable
fun StudentsScreen(
  language: AppLanguage,
  onToggleLanguage: () -> Unit,
  studentsState: UiState<List<Student>>,
  onSaveStudent: (Student, String?, () -> Unit) -> Unit,
  onDeleteStudent: (String) -> Unit,
  onPromoteSection: (Int, String, List<Student>) -> Unit,
  lockedClass: Int? = null,
  lockedSection: String? = null,
  onDownloadSummary: ((Student) -> Unit)? = null,
  onMessage: (String) -> Unit = {},
) {
  val context = LocalContext.current
  val isSectionLocked = lockedClass != null && lockedSection != null
  var selectedClass by remember(lockedClass) { mutableStateOf<Int?>(lockedClass) }
  var selectedSection by remember(lockedSection) { mutableStateOf<String?>(lockedSection) }
  var searchQuery by remember { mutableStateOf("") }
  var showFormDialog by remember { mutableStateOf(false) }
  var editingStudent by remember { mutableStateOf<Student?>(null) }
  var idCardStudent by remember { mutableStateOf<Student?>(null) }
  var showPromoteDialog by remember { mutableStateOf(false) }

  val allStudents = (studentsState as? UiState.Success)?.data.orEmpty()
  val filtered = remember(allStudents, selectedClass, selectedSection, lockedClass, lockedSection, searchQuery) {
    allStudents
      .filter { s ->
        val effectiveClass = lockedClass ?: selectedClass
        val effectiveSection = lockedSection ?: selectedSection
        (effectiveClass == null || s.classLevel.toInt() == effectiveClass) &&
          (effectiveSection == null || s.section.equals(effectiveSection, ignoreCase = true)) &&
          (searchQuery.isBlank() ||
            s.nameEn.contains(searchQuery, true) ||
            s.nameBn.contains(searchQuery, true) ||
            s.studentCode.contains(searchQuery, true) ||
            s.rollNumber.toString() == searchQuery.trim())
      }
      .sortedWith(compareBy({ it.classLevel }, { it.section }, { it.rollNumber }))
  }

  Scaffold(
    floatingActionButton = {
      FloatingActionButton(
        onClick = {
          editingStudent = null
          showFormDialog = true
        },
        containerColor = CrimsonRed,
        contentColor = Color.White,
        modifier = Modifier.testTag("add_student_fab"),
      ) {
        Icon(Icons.Filled.Add, contentDescription = biText(language, "শিক্ষার্থী যোগ করুন", "Add Student"))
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
        title = biText(language, "শিক্ষার্থী ব্যবস্থাপনা", "Students & ID Cards"),
        subtitle = "${formatNum(language, filtered.size)} ${biText(language, "জন শিক্ষার্থী তালিকাভুক্ত", "students listed")}",
        onToggleLanguage = onToggleLanguage,
      )

      Spacer(Modifier.height(10.dp))

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = { Text(biText(language, "নাম, রোল বা আইডি খুঁজুন...", "Search name, roll or ID...")) },
          leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.weight(1f).testTag("student_search_input"),
        )
        if (!isSectionLocked) {
          Surface(
            onClick = { showPromoteDialog = true },
            shape = RoundedCornerShape(14.dp),
            color = AcademicNavy,
            modifier = Modifier.height(54.dp).testTag("promote_class_button"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(Icons.Filled.TrendingUp, contentDescription = null, tint = CrestGold, modifier = Modifier.size(18.dp))
              Text(
                biText(language, "প্রমোশন", "Promote"),
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
              )
            }
          }
        }
      }

      Spacer(Modifier.height(8.dp))

      if (isSectionLocked && lockedClass != null && lockedSection != null) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = AcademicNavy.copy(alpha = 0.08f),
          border = BorderStroke(1.dp, AcademicNavy.copy(alpha = 0.25f)),
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        ) {
          Text(
            biText(
              language,
              "শ্রেণি শিক্ষক নির্ধারিত শাখা: ${formatClassName(language, lockedClass)} · ${formatSectionName(language, lockedSection)}",
              "Class Teacher Locked Branch: ${formatClassName(language, lockedClass)} · ${formatSectionName(language, lockedSection)}",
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
          onSelectClass = { selectedClass = it },
          selectedSection = selectedSection,
          onSelectSection = { selectedSection = it },
        )
      }

      ExportActionBar(
        language = language,
        pdfLabelBn = "তালিকা PDF ডাউনলোড",
        pdfLabelEn = "Students PDF",
        onDownloadPdf = {
          val label = "${selectedClass?.let { "Class$it" } ?: "All"}_${selectedSection ?: "All"}"
          ExtendedPdfExporter.exportStudentsPdf(context, filtered, label)
            .onSuccess { onMessage("Saved PDF: $it") }
            .onFailure { onMessage("PDF failed: ${it.message}") }
        },
        onExportCsv = {
          CsvExporter.exportStudents(context, filtered)
            .onSuccess { onMessage("Saved CSV: $it") }
            .onFailure { onMessage("CSV failed: ${it.message}") }
        },
      )

      Spacer(Modifier.height(4.dp))

      when (studentsState) {
        is UiState.Loading -> LoadingStateBox(biText(language, "শিক্ষার্থীর তথ্য লোড হচ্ছে...", "Loading students..."))
        is UiState.Error -> ErrorStateCard(studentsState.message)
        is UiState.Success -> {
          if (filtered.isEmpty()) {
            EmptyStateCard(
              title = biText(language, "কোনো শিক্ষার্থী পাওয়া যায়নি", "No students found"),
              message = biText(
                language,
                "নিচের + বাটনে ট্যাপ করে ৬ষ্ঠ–১০ম শ্রেণির নতুন শিক্ষার্থী যোগ করুন।",
                "Tap the + button below to enroll a student in Class 6–10.",
              ),
              icon = Icons.Filled.Groups,
            )
          } else {
            LazyColumn(
              modifier = Modifier.fillMaxSize(),
              contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              items(filtered, key = { it.id }) { student ->
                StudentListCard(
                  language = language,
                  student = student,
                  canDelete = !isSectionLocked,
                  onViewId = { idCardStudent = student },
                  onEdit = {
                    editingStudent = student
                    showFormDialog = true
                  },
                  onDelete = { onDeleteStudent(student.id) },
                )
              }
              item { Spacer(Modifier.height(72.dp)) }
            }
          }
        }
      }
    }
  }

  if (showFormDialog) {
    StudentFormDialog(
      language = language,
      existing = editingStudent,
      existingStudents = allStudents,
      lockedClass = lockedClass,
      lockedSection = lockedSection,
      onDismiss = { showFormDialog = false },
      onSave = { student, id ->
        onSaveStudent(student, id) { showFormDialog = false }
      },
      onMessage = onMessage,
    )
  }

  idCardStudent?.let { stu ->
    StudentIdCardDialog(
      language = language,
      student = stu,
      onDismiss = { idCardStudent = null },
      onExportPdf = {
        PdfExporter.exportStudentIdCardPdf(context, stu)
          .onSuccess { onMessage("Saved ID PDF: $it") }
          .onFailure { onMessage("PDF failed: ${it.message}") }
      },
      onPhotoEncoded = { base64 ->
        onSaveStudent(stu.copy(photoBase64 = base64), stu.id) {
          idCardStudent = stu.copy(photoBase64 = base64)
          onMessage(biText(language, "শিক্ষার্থীর ছবি সংরক্ষিত হয়েছে", "Student photo saved"))
        }
      },
      onDownloadSummary = onDownloadSummary?.let { cb -> { cb(stu) } },
    )
  }

  if (showPromoteDialog) {
    PromoteClassDialog(
      language = language,
      onDismiss = { showPromoteDialog = false },
      onConfirm = { fromClass, section ->
        onPromoteSection(fromClass, section, allStudents)
        showPromoteDialog = false
      },
    )
  }
}

@Composable
private fun StudentListCard(
  language: AppLanguage,
  student: Student,
  canDelete: Boolean = true,
  onViewId: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val context = LocalContext.current
  val photoBitmap = remember(student.id, student.photoBase64) {
    PhotoBase64Helper.decodeBitmap(student.photoBase64) ?: StudentPhotoStore.loadBitmap(context, student.id)
  }
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 1.dp,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
    modifier = Modifier.fillMaxWidth().clickable(onClick = onViewId),
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier
          .size(46.dp)
          .clip(CircleShape)
          .background(if (student.section == "A") AcademicNavy else CrimsonRed),
        contentAlignment = Alignment.Center,
      ) {
        if (photoBitmap != null) {
          Image(
            bitmap = photoBitmap.asImageBitmap(),
            contentDescription = student.nameEn,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        } else {
          Text(
            text = formatNum(language, student.rollNumber),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
          )
        }
      }
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
          text = biText(language, student.nameBn, student.nameEn),
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "${formatClassName(language, student.classLevel.toInt())} • ${biText(language, "রোল", "Roll")} ${formatNum(language, student.rollNumber)} • ${formatGroupName(language, student.groupName)}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
          if (student.studentCode.isNotBlank()) {
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = com.example.ui.theme.SoftBlueSurface,
              border = BorderStroke(0.8.dp, com.example.ui.theme.SoftBlueBorder),
            ) {
              Text(
                text = "ID: ${student.studentCode}",
                style = MaterialTheme.typography.labelSmall,
                color = com.example.ui.theme.SoftBlueDark,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
          }
          SectionPillBadge(language, student.section)
          StatusPill(
            text = if (student.status == "ACTIVE") biText(language, "সক্রিয়", "Active") else biText(language, "নিষ্ক্রিয়", "Inactive"),
            positive = student.status == "ACTIVE",
          )
        }
      }
      Row {
        IconButton(onClick = onViewId) {
          Icon(Icons.Filled.Badge, contentDescription = "ID Card", tint = AcademicNavy)
        }
        IconButton(onClick = onEdit) {
          Icon(Icons.Filled.Edit, contentDescription = "Edit", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (canDelete) {
          IconButton(onClick = onDelete) {
            Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = CrimsonRed)
          }
        }
      }
    }
  }
}

@Composable
private fun StudentFormDialog(
  language: AppLanguage,
  existing: Student?,
  existingStudents: List<Student>,
  lockedClass: Int? = null,
  lockedSection: String? = null,
  onDismiss: () -> Unit,
  onSave: (Student, String?) -> Unit,
  onMessage: (String) -> Unit = {},
) {
  val context = LocalContext.current
  val defaultGender = when {
    lockedSection == "B" -> "GIRL"
    lockedSection == "A" -> "BOY"
    else -> existing?.gender ?: "BOY"
  }
  var nameBn by remember { mutableStateOf(existing?.nameBn.orEmpty()) }
  var nameEn by remember { mutableStateOf(existing?.nameEn.orEmpty()) }
  var gender by remember { mutableStateOf(defaultGender) }
  var classLevel by remember { mutableIntStateOf(lockedClass ?: existing?.classLevel?.toInt() ?: 6) }
  var groupName by remember { mutableStateOf(existing?.groupName ?: if (classLevel >= 9) "SCIENCE" else "GENERAL") }
  var parentName by remember { mutableStateOf(existing?.parentName.orEmpty()) }
  var motherName by remember { mutableStateOf(existing?.motherName.orEmpty()) }
  var dateOfBirth by remember { mutableStateOf(existing?.dateOfBirth.orEmpty()) }
  var parentPhone by remember { mutableStateOf(existing?.parentPhone.orEmpty()) }
  var address by remember { mutableStateOf(existing?.address.orEmpty()) }
  var bloodGroup by remember { mutableStateOf(existing?.bloodGroup ?: "O+") }
  var meritText by remember { mutableStateOf((existing?.meritScore ?: 0.0).toString()) }
  var feePaid by remember { mutableStateOf(existing?.admissionFeePaid ?: true) }
  var activeStatus by remember { mutableStateOf((existing?.status ?: "ACTIVE") == "ACTIVE") }
  var photoBase64 by remember { mutableStateOf(existing?.photoBase64.orEmpty()) }
  val photoBitmap = remember(photoBase64) { PhotoBase64Helper.decodeBitmap(photoBase64) }

  val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
    if (uri != null) {
      PhotoBase64Helper.encodeFromUri(context, uri)
        .onSuccess {
          photoBase64 = it
          if (existing != null) StudentPhotoStore.saveFromUri(context, existing.id, uri)
        }
        .onFailure { onMessage(biText(language, "ছবি যোগ করা যায়নি", "Could not process photo")) }
    }
  }

  val section = lockedSection ?: if (gender == "GIRL") "B" else "A"
  val defaultRoll = remember(classLevel, section, existing) {
    existing?.rollNumber?.toInt()
      ?: ((existingStudents.filter { it.classLevel.toInt() == classLevel && it.section == section }
        .maxOfOrNull { it.rollNumber } ?: 0L) + 1L).toInt()
  }
  var rollText by remember(defaultRoll) { mutableStateOf(defaultRoll.toString()) }
  val suggestedUniqueId = remember(existingStudents, existing) {
    existing?.studentCode?.takeIf { it.isNotBlank() } ?: com.example.data.firebase.BahsRepository.generateUniqueStudentCode(
      existingStudents.map { it.studentCode.trim().uppercase() }.toSet(),
      com.example.data.firebase.BahsRepository.todayIso().take(4),
    )
  }
  var uniqueIdText by remember(suggestedUniqueId) { mutableStateOf(suggestedUniqueId) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        if (existing == null) biText(language, "নতুন শিক্ষার্থী যোগ করুন", "Add New Student")
        else biText(language, "শিক্ষার্থীর তথ্য সম্পাদনা", "Edit Student Profile"),
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier = Modifier
              .size(64.dp)
              .clip(CircleShape)
              .background(AcademicNavy.copy(alpha = 0.10f))
              .clickable {
                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
              },
            contentAlignment = Alignment.Center,
          ) {
            if (photoBitmap != null) {
              Image(
                bitmap = photoBitmap.asImageBitmap(),
                contentDescription = "Student photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
              )
            } else {
              Text(
                biText(language, "ছবি", "Photo"),
                style = MaterialTheme.typography.labelSmall,
                color = AcademicNavy,
                fontWeight = FontWeight.Bold,
              )
            }
          }
          OutlinedButton(
            onClick = {
              photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            modifier = Modifier.testTag("pick_student_photo_button"),
          ) {
            Text(
              if (photoBase64.isBlank()) biText(language, "শিক্ষার্থীর ছবি যুক্ত করুন (ঐচ্ছিক)", "Add Photo (Optional)")
              else biText(language, "ছবি পরিবর্তন করুন", "Change Photo")
            )
          }
        }

        OutlinedTextField(
          value = nameBn,
          onValueChange = { nameBn = it },
          label = { Text(biText(language, "শিক্ষার্থীর নাম (বাংলা)", "Name (Bangla)")) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("student_name_bn_input"),
        )
        OutlinedTextField(
          value = nameEn,
          onValueChange = { nameEn = it },
          label = { Text(biText(language, "শিক্ষার্থীর নাম (ইংরেজি)", "Name (English)")) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("student_name_en_input"),
        )

        if (lockedSection == null) {
          Text(biText(language, "শাখা নির্বাচন (ছেলে=ক, মেয়ে=খ)", "Section (Boy=Sec A, Girl=Sec B)"), style = MaterialTheme.typography.labelMedium)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
              selected = gender == "BOY",
              onClick = { gender = "BOY" },
              label = { Text(biText(language, "ক শাখা (ছেলে)", "Sec A (Boys)")) },
            )
            FilterChip(
              selected = gender == "GIRL",
              onClick = { gender = "GIRL" },
              label = { Text(biText(language, "খ শাখা (মেয়ে)", "Sec B (Girls)")) },
            )
          }
        }

        if (lockedClass == null) {
          Text(biText(language, "শ্রেণি", "Class"), style = MaterialTheme.typography.labelMedium)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(SchoolConstants.CLASSES) { cls ->
              FilterChip(
                selected = classLevel == cls,
                onClick = {
                  classLevel = cls
                  groupName = if (cls <= 8) "GENERAL" else "SCIENCE"
                },
                label = { Text(formatNum(language, cls)) },
              )
            }
          }
        }

        if (classLevel >= 9) {
          Text(biText(language, "বিভাগ (নবম-দশম শ্রেণির জন্য)", "Department / Group (Class 9–10)"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = AcademicNavy)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(NctbCurriculum.groupsForClass(classLevel)) { grp ->
              FilterChip(
                selected = groupName == grp,
                onClick = { groupName = grp },
                label = { Text(formatGroupName(language, grp)) },
              )
            }
          }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = rollText,
            onValueChange = { rollText = it.filter(Char::isDigit).take(3) },
            label = { Text(biText(language, "রোল", "Roll")) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = meritText,
            onValueChange = { meritText = it },
            label = { Text(biText(language, "মেধা স্কোর", "Merit")) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }

        OutlinedTextField(
          value = uniqueIdText,
          onValueChange = { uniqueIdText = it.uppercase().take(40) },
          label = { Text(biText(language, "ইউনিক স্টুডেন্ট আইডি (স্বয়ংক্রিয়)", "Unique Student ID (Auto)")) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("student_unique_id_input"),
        )

        OutlinedTextField(
          value = parentName,
          onValueChange = { parentName = it },
          label = { Text(biText(language, "পিতার / অভিভাবকের নাম", "Father / Guardian Name")) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = motherName,
          onValueChange = { motherName = it },
          label = { Text(biText(language, "মাতার নাম (ঐচ্ছিক)", "Mother's Name (Optional)")) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = dateOfBirth,
          onValueChange = { dateOfBirth = it },
          label = { Text(biText(language, "জন্মতারিখ (ঐচ্ছিক, YYYY-MM-DD)", "Date of Birth (Optional)")) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = parentPhone,
          onValueChange = { parentPhone = it },
          label = { Text(biText(language, "অভিভাবকের মোবাইল", "Parent Phone")) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = address,
          onValueChange = { address = it },
          label = { Text(biText(language, "ঠিকানা (ঐচ্ছিক)", "Address (Optional)")) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        Text(biText(language, "রক্তের গ্রুপ", "Blood Group"), style = MaterialTheme.typography.labelMedium)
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
          Text(biText(language, "ভর্তি ফি পরিশোধিত", "Admission Fee Paid"))
          Switch(checked = feePaid, onCheckedChange = { feePaid = it })
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(biText(language, "শিক্ষার্থী সক্রিয়", "Active Status"))
          Switch(checked = activeStatus, onCheckedChange = { activeStatus = it })
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (nameBn.isBlank() && nameEn.isBlank()) return@Button
          val stu = Student(
            rollNumber = (rollText.toLongOrNull() ?: 1L).coerceIn(1L, 999L),
            studentCode = uniqueIdText.trim().uppercase().ifBlank { suggestedUniqueId },
            nameBn = nameBn,
            nameEn = nameEn,
            gender = if (section == "B") "GIRL" else "BOY",
            classLevel = classLevel.toLong(),
            section = section,
            groupName = groupName,
            parentName = parentName,
            motherName = motherName,
            dateOfBirth = dateOfBirth,
            parentPhone = parentPhone,
            address = address,
            admissionDate = existing?.admissionDate.orEmpty(),
            bloodGroup = bloodGroup,
            status = if (activeStatus) "ACTIVE" else "INACTIVE",
            meritScore = meritText.toDoubleOrNull() ?: 0.0,
            admissionFeePaid = feePaid,
            photoBase64 = photoBase64,
          )
          onSave(stu, existing?.id)
        },
        modifier = Modifier.testTag("save_student_button"),
      ) {
        Text(biText(language, "সংরক্ষণ করুন", "Save"))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(biText(language, "বাতিল", "Cancel")) }
    },
  )
}

@Composable
private fun StudentIdCardDialog(
  language: AppLanguage,
  student: Student,
  onDismiss: () -> Unit,
  onExportPdf: () -> Unit,
  onPhotoEncoded: (String) -> Unit = {},
  onDownloadSummary: (() -> Unit)? = null,
) {
  val context = LocalContext.current
  var photoVersion by remember(student.id) { mutableIntStateOf(0) }
  val photoBitmap = remember(student.id, student.photoBase64, photoVersion) {
    PhotoBase64Helper.decodeBitmap(student.photoBase64) ?: StudentPhotoStore.loadBitmap(context, student.id)
  }
  val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
    if (uri != null) {
      StudentPhotoStore.saveFromUri(context, student.id, uri)
      PhotoBase64Helper.encodeFromUri(context, uri).onSuccess { encoded ->
        photoVersion++
        onPhotoEncoded(encoded)
      }
    }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = null,
    text = {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        border = BorderStroke(2.dp, AcademicNavy),
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier.verticalScroll(rememberScrollState()),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .background(AcademicNavy)
              .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Image(
              painter = painterResource(R.drawable.bahs_crest_round),
              contentDescription = null,
              contentScale = ContentScale.Crop,
              modifier = Modifier.size(48.dp).clip(CircleShape),
            )
            Spacer(Modifier.height(4.dp))
            Text(
              SchoolConstants.SCHOOL_NAME_BN,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = Color.White,
            )
            Text(
              SchoolConstants.SCHOOL_ESTD_EN,
              style = MaterialTheme.typography.labelSmall,
              color = CrestGold,
            )
          }
          Box(Modifier.fillMaxWidth().height(3.dp).background(CrestGold))
          Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Surface(shape = RoundedCornerShape(8.dp), color = CrimsonRed) {
              Text(
                biText(language, "শিক্ষার্থী পরিচয়পত্র", "STUDENT ID CARD"),
                color = Color.White,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
            Spacer(Modifier.height(4.dp))
            Box(
              modifier = Modifier
                .size(76.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(AcademicNavy.copy(alpha = 0.08f))
                .clickable {
                  picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
              contentAlignment = Alignment.Center,
            ) {
              if (photoBitmap != null) {
                Image(
                  bitmap = photoBitmap.asImageBitmap(),
                  contentDescription = student.nameEn,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize(),
                )
              } else {
                Text(
                  biText(language, "ছবি যোগ", "+ Photo"),
                  style = MaterialTheme.typography.labelSmall,
                  color = AcademicNavy,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
            Text(student.nameEn, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = AcademicNavyDark)
            Text(student.nameBn, style = MaterialTheme.typography.bodyMedium, color = AcademicNavy)
            IdInfoRow(biText(language, "আইডি নং", "ID Code"), student.studentCode)
            IdInfoRow(biText(language, "শ্রেণি ও শাখা", "Class & Sec"), "${formatClassName(language, student.classLevel.toInt())} — ${formatSectionName(language, student.section)}")
            IdInfoRow(biText(language, "রোল", "Roll"), formatNum(language, student.rollNumber))
            IdInfoRow(biText(language, "বিভাগ", "Group"), formatGroupName(language, student.groupName))
            IdInfoRow(biText(language, "রক্তের গ্রুপ", "Blood"), student.bloodGroup)
            IdInfoRow(biText(language, "অভিভাবক", "Guardian"), student.parentName)
            IdInfoRow(biText(language, "মোবাইল", "Phone"), student.parentPhone)
            Spacer(Modifier.height(6.dp))
            BarcodeView(value = student.studentCode, modifier = Modifier.padding(horizontal = 6.dp))
            Text(student.studentCode, style = MaterialTheme.typography.labelSmall, color = Color.Gray)
            if (onDownloadSummary != null) {
              Spacer(Modifier.height(6.dp))
              OutlinedButton(
                onClick = onDownloadSummary,
                border = BorderStroke(1.dp, com.example.ui.theme.SoftGreenBorder),
                modifier = Modifier.fillMaxWidth().testTag("id_dialog_summary_pdf_button"),
              ) {
                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = com.example.ui.theme.SoftGreenPrimary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(biText(language, "সম্পূর্ণ সামারি PDF", "Full Summary PDF"), color = com.example.ui.theme.SoftGreenDark)
              }
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = onExportPdf,
        colors = ButtonDefaults.buttonColors(containerColor = AcademicNavy),
      ) {
        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(biText(language, "PDF ডাউনলোড", "Export PDF"))
      }
    },
    dismissButton = {
      OutlinedButton(onClick = onDismiss) { Text(biText(language, "বন্ধ করুন", "Close")) }
    },
  )
}

@Composable
private fun IdInfoRow(label: String, value: String) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(label, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
    Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = AcademicNavyDark)
  }
}

@Composable
private fun PromoteClassDialog(
  language: AppLanguage,
  onDismiss: () -> Unit,
  onConfirm: (Int, String) -> Unit,
) {
  var fromClass by remember { mutableIntStateOf(6) }
  var section by remember { mutableStateOf("A") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(biText(language, "শ্রেণি প্রমোশন ও রোল বিন্যাস", "Class Promotion & Auto Roll")) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          biText(
            language,
            "নির্বাচিত শ্রেণি ও শাখার সক্রিয় শিক্ষার্থীদের মেধা স্কোর অনুযায়ী পরবর্তী শ্রেণিতে উন্নীত করে নতুন রোল প্রদান করা হবে।",
            "Active students in the selected class/section will be promoted to the next class and assigned new rolls ordered by merit score.",
          ),
          style = MaterialTheme.typography.bodySmall,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(listOf(6, 7, 8, 9)) { cls ->
            FilterChip(
              selected = fromClass == cls,
              onClick = { fromClass = cls },
              label = { Text("${formatNum(language, cls)} → ${formatNum(language, cls + 1)}") },
            )
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(selected = section == "A", onClick = { section = "A" }, label = { Text(formatSectionName(language, "A")) })
          FilterChip(selected = section == "B", onClick = { section = "B" }, label = { Text(formatSectionName(language, "B")) })
        }
      }
    },
    confirmButton = {
      Button(onClick = { onConfirm(fromClass, section) }) {
        Text(biText(language, "প্রমোশন সম্পন্ন করুন", "Promote Now"))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(biText(language, "বাতিল", "Cancel")) }
    },
  )
}

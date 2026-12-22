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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Announcement
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.SupervisorAccount
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.SchoolConstants
import com.example.core.biText
import com.example.core.formatNum
import com.example.core.formatSectionShort
import com.example.data.model.RoleLinkEntry
import com.example.data.model.SchoolNotice
import com.example.data.model.Teacher
import com.example.data.model.TeacherAccount
import com.example.data.model.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ExportActionBar
import com.example.ui.components.SchoolBrandHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TeacherAccountManagementTab
import com.example.ui.theme.AcademicNavy
import com.example.ui.theme.CrimsonRed
import com.example.util.ExtendedPdfExporter
import com.example.util.PhotoBase64Helper

@Composable
fun NoticesAndStaffScreen(
  language: AppLanguage,
  userEmail: String,
  userName: String,
  onToggleLanguage: () -> Unit,
  noticesState: UiState<List<SchoolNotice>>,
  teachersState: UiState<List<Teacher>>,
  onPostNotice: (SchoolNotice, () -> Unit) -> Unit,
  onDeleteNotice: (String) -> Unit,
  onSaveTeacher: (Teacher, String?, () -> Unit) -> Unit,
  onDeleteTeacher: (String) -> Unit,
  onSignOut: () -> Unit,
  roleLinks: List<RoleLinkEntry> = emptyList(),
  onAddRoleLink: (RoleLinkEntry, () -> Unit) -> Unit = { _, done -> done() },
  onDeleteRoleLink: (String) -> Unit = {},
  isAdminMode: Boolean = true,
  teacherAccountsState: UiState<List<TeacherAccount>> = UiState.Success(emptyList()),
  onCreateTeacherAccount: (String, String, String, String, String, Long, String, String, () -> Unit) -> Unit = { _, _, _, _, _, _, _, _, d -> d() },
  onResetTeacherPassword: (String, String, () -> Unit) -> Unit = { _, _, d -> d() },
  onToggleTeacherActive: (String, Boolean) -> Unit = { _, _ -> },
  onDeleteTeacherAccount: (String) -> Unit = {},
  onOpenTeacherLogin: () -> Unit = {},
  onMessage: (String) -> Unit = {},
) {
  val context = LocalContext.current
  var selectedTab by remember { mutableIntStateOf(0) }
  var showNoticeDialog by remember { mutableStateOf(false) }
  var showTeacherDialog by remember { mutableStateOf(false) }
  var editingTeacher by remember { mutableStateOf<Teacher?>(null) }
  var showRoleDialog by remember { mutableStateOf(false) }

  val notices = (noticesState as? UiState.Success)?.data.orEmpty()
  val teachers = (teachersState as? UiState.Success)?.data.orEmpty()

  Scaffold(
    floatingActionButton = {
      if (selectedTab < 3) {
        FloatingActionButton(
          onClick = {
            when (selectedTab) {
              0 -> showNoticeDialog = true
              1 -> {
                editingTeacher = null
                showTeacherDialog = true
              }
              2 -> showRoleDialog = true
            }
          },
          containerColor = AcademicNavy,
          contentColor = Color.White,
          modifier = Modifier.testTag("notices_staff_fab"),
        ) {
          Icon(Icons.Filled.Add, contentDescription = "Add")
        }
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
        title = biText(language, "নোটিশ, শিক্ষক ও রোল", "Notices, Staff & Roles"),
        subtitle = biText(language, "ঘোষণা, শিক্ষক বণ্টন ও অ্যাক্সেস", "Announcements, Roster & Access"),
        onToggleLanguage = onToggleLanguage,
      )

      PrimaryTabRow(selectedTabIndex = selectedTab) {
        Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text(biText(language, "নোটিশ", "Notices"), maxLines = 1) })
        Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text(biText(language, "শিক্ষক", "Staff"), maxLines = 1) })
        Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text(biText(language, "রোল", "Roles"), maxLines = 1) })
        Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text(biText(language, "লগইন", "Logins"), maxLines = 1) })
        Tab(selected = selectedTab == 4, onClick = { selectedTab = 4 }, text = { Text(biText(language, "অ্যাকাউন্ট", "Account"), maxLines = 1) })
      }

      when (selectedTab) {
        0 -> {
          ExportActionBar(
            language = language,
            pdfLabelBn = "নোটিশ আর্কাইভ PDF",
            pdfLabelEn = "Notices PDF",
            onDownloadPdf = {
              ExtendedPdfExporter.exportNoticesPdf(context, notices)
                .onSuccess { onMessage("Saved PDF: $it") }
                .onFailure { onMessage("PDF failed: ${it.message}") }
            },
          )
          if (notices.isEmpty()) {
            EmptyStateCard(
              title = biText(language, "কোনো নোটিশ নেই", "No notices posted"),
              message = biText(language, "নতুন নোটিশ প্রকাশ করতে + বাটনে ট্যাপ করুন।", "Tap + to publish an announcement."),
              icon = Icons.Filled.Announcement,
            )
          } else {
            LazyColumn(
              contentPadding = PaddingValues(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              items(notices, key = { it.id }) { n ->
                Surface(
                  shape = RoundedCornerShape(16.dp),
                  color = MaterialTheme.colorScheme.surface,
                  border = BorderStroke(
                    1.dp,
                    if (n.priority == "HIGH") CrimsonRed.copy(alpha = 0.6f)
                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                  ),
                ) {
                  Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                      StatusPill(n.category, positive = n.priority != "HIGH")
                      IconButton(onClick = { onDeleteNotice(n.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = CrimsonRed)
                      }
                    }
                    Text(biText(language, n.titleBn, n.titleEn), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(biText(language, n.bodyBn, n.bodyEn), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${biText(language, "প্রকাশক", "By")}: ${n.authorName}", style = MaterialTheme.typography.labelSmall, color = AcademicNavy)
                  }
                }
              }
              item { Spacer(Modifier.height(72.dp)) }
            }
          }
        }

        1 -> {
          ExportActionBar(
            language = language,
            pdfLabelBn = "শিক্ষক তালিকা PDF",
            pdfLabelEn = "Teachers PDF",
            onDownloadPdf = {
              ExtendedPdfExporter.exportTeachersPdf(context, teachers)
                .onSuccess { onMessage("Saved PDF: $it") }
                .onFailure { onMessage("PDF failed: ${it.message}") }
            },
          )
          if (teachers.isEmpty()) {
            EmptyStateCard(
              title = biText(language, "কোনো শিক্ষক তালিকাভুক্ত নেই", "No teachers added"),
              message = biText(language, "শিক্ষক ও শ্রেণি বণ্টন যুক্ত করতে + বাটনে ট্যাপ করুন।", "Tap + to add teachers and assign classes/subjects."),
              icon = Icons.Filled.SupervisorAccount,
            )
          } else {
            LazyColumn(
              contentPadding = PaddingValues(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              items(teachers, key = { it.id }) { t ->
                val avatarBitmap = remember(t.photoBase64) { PhotoBase64Helper.decodeBitmap(t.photoBase64) }
                Surface(
                  shape = RoundedCornerShape(16.dp),
                  color = MaterialTheme.colorScheme.surface,
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                  ) {
                    Box(
                      modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(AcademicNavy.copy(alpha = 0.12f)),
                      contentAlignment = Alignment.Center,
                    ) {
                      if (avatarBitmap != null) {
                        Image(
                          bitmap = avatarBitmap.asImageBitmap(),
                          contentDescription = t.nameEn,
                          contentScale = ContentScale.Crop,
                          modifier = Modifier.fillMaxSize(),
                        )
                      } else {
                        Text(
                          t.nameEn.ifBlank { t.nameBn }.take(1).uppercase(),
                          fontWeight = FontWeight.Bold,
                          color = AcademicNavy,
                        )
                      }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                      Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(biText(language, t.nameBn, t.nameEn), fontWeight = FontWeight.Bold)
                        StatusPill(
                          text = if (t.staffType == "STAFF") biText(language, "স্টাফ", "Staff") else biText(language, "শিক্ষক", "Teacher"),
                          positive = t.staffType != "STAFF",
                        )
                      }
                      Text(t.designation, style = MaterialTheme.typography.bodySmall, color = AcademicNavy)
                      if (t.qualification.isNotBlank()) {
                        Text(
                          "${biText(language, "যোগ্যতা", "Qual")}: ${t.qualification}",
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                      Text(
                        "${if (t.assignedClass > 0) "Class ${formatNum(language, t.assignedClass)} (${formatSectionShort(language, t.assignedSection)})" else biText(language, "সকল শ্রেণি", "All Classes")}${if (t.subjects.isNotBlank()) " • ${t.subjects}" else ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                      Text(t.phone, style = MaterialTheme.typography.labelSmall)
                    }
                    Row {
                      IconButton(onClick = {
                        editingTeacher = t
                        showTeacherDialog = true
                      }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit", tint = AcademicNavy)
                      }
                      IconButton(onClick = { onDeleteTeacher(t.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = CrimsonRed)
                      }
                    }
                  }
                }
              }
              item { Spacer(Modifier.height(72.dp)) }
            }
          }
        }

        2 -> {
          if (roleLinks.isEmpty()) {
            EmptyStateCard(
              title = biText(language, "কোনো রোল সংযুক্ত নেই", "No linked roles"),
              message = biText(language, "শিক্ষক বা অভিভাবকের ইমেইল, রোল ও শিক্ষার্থীর কোড যুক্ত করতে + ট্যাপ করুন।", "Tap + to register Teacher/Parent/Admin emails and student codes."),
              icon = Icons.Filled.SupervisorAccount,
            )
          } else {
            LazyColumn(
              contentPadding = PaddingValues(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              items(roleLinks, key = { it.id }) { rl ->
                Surface(
                  shape = RoundedCornerShape(16.dp),
                  color = MaterialTheme.colorScheme.surface,
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                ) {
                  Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        StatusPill(rl.memberRole, positive = rl.memberRole == "ADMIN")
                        Text(rl.memberName, fontWeight = FontWeight.Bold)
                      }
                      Text(rl.memberEmail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                      if (rl.linkedStudentCode.isNotBlank()) {
                        Text("Student: ${rl.linkedStudentCode}", style = MaterialTheme.typography.labelSmall, color = AcademicNavy)
                      }
                    }
                    IconButton(onClick = { onDeleteRoleLink(rl.id) }) {
                      Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = CrimsonRed)
                    }
                  }
                }
              }
              item { Spacer(Modifier.height(72.dp)) }
            }
          }
        }

        3 -> {
          TeacherAccountManagementTab(
            language = language,
            isAdminMode = isAdminMode,
            accountsState = teacherAccountsState,
            onCreateAccount = onCreateTeacherAccount,
            onResetPassword = onResetTeacherPassword,
            onToggleActive = onToggleTeacherActive,
            onDeleteAccount = onDeleteTeacherAccount,
            onOpenTeacherLogin = onOpenTeacherLogin,
          )
        }

        4 -> {
          Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Surface(
              shape = RoundedCornerShape(18.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
            ) {
              Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(userName.ifBlank { "BAHS User" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(userEmail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Text(
                  "${SchoolConstants.SCHOOL_NAME_BN} (${SchoolConstants.SCHOOL_ESTD_EN})",
                  style = MaterialTheme.typography.labelMedium,
                  color = AcademicNavy,
                )
                Text(
                  biText(language, SchoolConstants.SCHOOL_LOCATION_BN, SchoolConstants.SCHOOL_LOCATION_EN),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            Button(
              onClick = onOpenTeacherLogin,
              colors = ButtonDefaults.buttonColors(containerColor = AcademicNavy),
              modifier = Modifier.fillMaxWidth().height(50.dp).testTag("account_switch_teacher_btn"),
            ) {
              Icon(Icons.Filled.Key, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text(biText(language, "শিক্ষক ইউজারনেম লগইনে যান", "Switch to Teacher Login"))
            }

            Button(
              onClick = onSignOut,
              colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
              modifier = Modifier.fillMaxWidth().height(52.dp).testTag("sign_out_button"),
            ) {
              Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text(biText(language, "সাইন আউট করুন", "Sign Out"))
            }
          }
        }
      }
    }
  }

  if (showNoticeDialog) {
    AddNoticeDialog(
      language = language,
      onDismiss = { showNoticeDialog = false },
      onSave = { notice -> onPostNotice(notice) { showNoticeDialog = false } },
    )
  }

  if (showTeacherDialog) {
    TeacherFormDialog(
      language = language,
      existing = editingTeacher,
      onDismiss = { showTeacherDialog = false },
      onSave = { teacher, existingId -> onSaveTeacher(teacher, existingId) { showTeacherDialog = false } },
      onMessage = onMessage,
    )
  }

  if (showRoleDialog) {
    var email by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("TEACHER") }
    var stuCode by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showRoleDialog = false },
      title = { Text(biText(language, "নতুন রোল লিংক করুন", "Register Member Role")) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("ADMIN", "TEACHER", "PARENT").forEach { r ->
              FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r) })
            }
          }
          OutlinedTextField(name, { name = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(email, { email = it }, label = { Text("Google Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
          if (role == "PARENT") {
            OutlinedTextField(stuCode, { stuCode = it }, label = { Text("Linked Student Code") }, singleLine = true, modifier = Modifier.fillMaxWidth())
          }
        }
      },
      confirmButton = {
        Button(
          enabled = email.contains("@") && name.isNotBlank(),
          onClick = {
            onAddRoleLink(
              RoleLinkEntry(memberEmail = email, memberName = name, memberRole = role, linkedStudentCode = stuCode)
            ) { showRoleDialog = false }
          },
        ) { Text(biText(language, "সংরক্ষণ", "Save")) }
      },
      dismissButton = { TextButton(onClick = { showRoleDialog = false }) { Text(biText(language, "বাতিল", "Cancel")) } },
    )
  }
}

@Composable
private fun AddNoticeDialog(
  language: AppLanguage,
  onDismiss: () -> Unit,
  onSave: (SchoolNotice) -> Unit,
) {
  var titleBn by remember { mutableStateOf("") }
  var titleEn by remember { mutableStateOf("") }
  var bodyBn by remember { mutableStateOf("") }
  var bodyEn by remember { mutableStateOf("") }
  var category by remember { mutableStateOf("GENERAL") }
  var priority by remember { mutableStateOf("NORMAL") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(biText(language, "নতুন নোটিশ প্রকাশ", "Publish Notice"), fontWeight = FontWeight.Bold) },
    text = {
      Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = titleBn, onValueChange = { titleBn = it }, label = { Text(biText(language, "শিরোনাম (বাংলা)", "Title (Bangla)")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = titleEn, onValueChange = { titleEn = it }, label = { Text(biText(language, "শিরোনাম (ইংরেজি)", "Title (English)")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = bodyBn, onValueChange = { bodyBn = it }, label = { Text(biText(language, "বিস্তারিত (বাংলা)", "Details (Bangla)")) }, minLines = 2, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = bodyEn, onValueChange = { bodyEn = it }, label = { Text(biText(language, "বিস্তারিত (ইংরেজি)", "Details (English)")) }, minLines = 2, modifier = Modifier.fillMaxWidth())
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(listOf("GENERAL", "EXAM", "HOLIDAY", "FEE")) { cat ->
            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(selected = priority == "NORMAL", onClick = { priority = "NORMAL" }, label = { Text(biText(language, "সাধারণ", "Normal")) })
          FilterChip(selected = priority == "HIGH", onClick = { priority = "HIGH" }, label = { Text(biText(language, "জরুরি", "Urgent")) })
        }
      }
    },
    confirmButton = {
      Button(onClick = {
        if (titleBn.isBlank() && titleEn.isBlank()) return@Button
        onSave(SchoolNotice(titleBn = titleBn, titleEn = titleEn, bodyBn = bodyBn, bodyEn = bodyEn, category = category, priority = priority))
      }) {
        Text(biText(language, "প্রকাশ করুন", "Publish"))
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text(biText(language, "বাতিল", "Cancel")) } },
  )
}

@Composable
private fun TeacherFormDialog(
  language: AppLanguage,
  existing: Teacher? = null,
  onDismiss: () -> Unit,
  onSave: (Teacher, String?) -> Unit,
  onMessage: (String) -> Unit = {},
) {
  val context = LocalContext.current
  var nameBn by remember { mutableStateOf(existing?.nameBn.orEmpty()) }
  var nameEn by remember { mutableStateOf(existing?.nameEn.orEmpty()) }
  var staffType by remember { mutableStateOf(existing?.staffType ?: "TEACHER") }
  var designation by remember { mutableStateOf(existing?.designation ?: "Assistant Teacher") }
  var qualification by remember { mutableStateOf(existing?.qualification.orEmpty()) }
  var phone by remember { mutableStateOf(existing?.phone.orEmpty()) }
  var email by remember { mutableStateOf(existing?.email.orEmpty()) }
  var subjects by remember { mutableStateOf(existing?.subjects.orEmpty()) }
  var assignedClass by remember { mutableIntStateOf(existing?.assignedClass?.toInt() ?: 0) }
  var assignedSection by remember { mutableStateOf(existing?.assignedSection ?: "ALL") }
  var photoBase64 by remember { mutableStateOf(existing?.photoBase64.orEmpty()) }
  val photoBitmap = remember(photoBase64) { PhotoBase64Helper.decodeBitmap(photoBase64) }

  val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
    if (uri != null) {
      PhotoBase64Helper.encodeFromUri(context, uri)
        .onSuccess { photoBase64 = it }
        .onFailure { onMessage(biText(language, "ছবি প্রক্রিয়া করা যায়নি", "Could not process photo")) }
    }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        if (existing == null) biText(language, "শিক্ষক / স্টাফ যুক্ত করুন", "Add Teacher / Staff")
        else biText(language, "শিক্ষক / স্টাফ তথ্য সম্পাদনা", "Edit Teacher / Staff"),
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                contentDescription = "Staff photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
              )
            } else {
              Text(biText(language, "ছবি", "Photo"), style = MaterialTheme.typography.labelSmall, color = AcademicNavy, fontWeight = FontWeight.Bold)
            }
          }
          TextButton(onClick = {
            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
          }) {
            Text(
              if (photoBase64.isBlank()) biText(language, "ছবি নির্বাচন করুন", "Upload Photo")
              else biText(language, "ছবি পরিবর্তন করুন", "Change Photo")
            )
          }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(
            selected = staffType == "TEACHER",
            onClick = { staffType = "TEACHER" },
            label = { Text(biText(language, "শিক্ষক", "Teacher")) },
          )
          FilterChip(
            selected = staffType == "STAFF",
            onClick = { staffType = "STAFF" },
            label = { Text(biText(language, "অফিস স্টাফ", "Office Staff")) },
          )
        }

        OutlinedTextField(value = nameBn, onValueChange = { nameBn = it }, label = { Text(biText(language, "নাম (বাংলা)", "Name (Bangla)")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = nameEn, onValueChange = { nameEn = it }, label = { Text(biText(language, "নাম (ইংরেজি)", "Name (English)")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = designation, onValueChange = { designation = it }, label = { Text(biText(language, "পদবি", "Designation")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = qualification, onValueChange = { qualification = it }, label = { Text(biText(language, "শিক্ষাগত যোগ্যতা (যেমন: M.Sc, B.Ed)", "Educational Qualification")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(biText(language, "মোবাইল নং (পাবলিক ভিউতে প্রদর্শিত)", "Mobile No (Public View)")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text(biText(language, "ইমেইল (ঐচ্ছিক, প্রাইভেট)", "Email (Optional, Private)")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        if (staffType == "TEACHER") {
          OutlinedTextField(value = subjects, onValueChange = { subjects = it }, label = { Text(biText(language, "পাঠদানের বিষয়", "Subjects Taught")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
          Text(biText(language, "শ্রেণি শিক্ষক দায়িত্ব (ঐচ্ছিক)", "Class Teacher Assignment (Optional)"), style = MaterialTheme.typography.labelMedium)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(listOf(0) + SchoolConstants.CLASSES) { cls ->
              FilterChip(
                selected = assignedClass == cls,
                onClick = { assignedClass = cls },
                label = { Text(if (cls == 0) biText(language, "সব", "All") else formatNum(language, cls)) },
              )
            }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("A", "B", "ALL").forEach { s ->
              FilterChip(
                selected = assignedSection == s,
                onClick = { assignedSection = s },
                label = { Text(formatSectionShort(language, s)) },
              )
            }
          }
        }
      }
    },
    confirmButton = {
      Button(onClick = {
        if (nameBn.isBlank() && nameEn.isBlank()) return@Button
        onSave(
          Teacher(
            nameBn = nameBn,
            nameEn = nameEn,
            designation = designation,
            qualification = qualification,
            staffType = staffType,
            phone = phone,
            email = email,
            assignedClass = if (staffType == "STAFF") 0L else assignedClass.toLong(),
            assignedSection = if (staffType == "STAFF") "ALL" else assignedSection,
            subjects = if (staffType == "STAFF") "" else subjects,
            photoBase64 = photoBase64,
          ),
          existing?.id,
        )
      }) {
        Text(biText(language, "সংরক্ষণ করুন", "Save"))
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text(biText(language, "বাতিল", "Cancel")) } },
  )
}

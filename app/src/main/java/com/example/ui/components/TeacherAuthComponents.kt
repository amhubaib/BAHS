package com.example.ui.components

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.SchoolConstants
import com.example.core.biText
import com.example.core.formatNum
import com.example.data.model.ActiveStaffSession
import com.example.data.model.TeacherAccount
import com.example.data.model.UiState
import com.example.ui.theme.AcademicNavy
import com.example.ui.theme.CrestGold
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.SuccessEmerald

/**
 * Slim persistent bar displayed above content when a Teacher or Office Staff member
 * is logged in via unique username & password on an admin-authorized school device.
 */
@Composable
fun StaffSessionBanner(
  language: AppLanguage,
  session: ActiveStaffSession,
  onSwitchTeacher: () -> Unit,
  onAdminUnlock: () -> Unit,
) {
  Surface(
    color = if (session.isTeacher) AcademicNavy else Color(0xFF1F4E5F),
    modifier = Modifier.fillMaxWidth().testTag("active_staff_banner"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(Icons.Filled.Person, contentDescription = null, tint = CrestGold, modifier = Modifier.size(18.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          "${session.displayName} (@${session.username})",
          style = MaterialTheme.typography.labelMedium,
          color = Color.White,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
        )
        Text(
          when {
            session.isSectionLocked -> biText(
              language,
              "শ্রেণি শিক্ষক · ${session.assignedClass}-${session.assignedSection} (শুধুমাত্র নিজ শাখা)",
              "Class Teacher · ${session.assignedClass}-${session.assignedSection} (Own Branch Only)",
            )
            session.isTeacher -> biText(language, "শিক্ষক মোড · উপস্থিতি ও নম্বর এডিট", "Teacher Mode · Attendance & Marks")
            else -> biText(language, "অফিস স্টাফ মোড · ভর্তি ও ফি আদায়", "Office Staff Mode · Admissions & Fees")
          },
          style = MaterialTheme.typography.labelSmall,
          color = CrestGold,
          maxLines = 1,
        )
      }
      TextButton(
        onClick = onSwitchTeacher,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
      ) {
        Text(biText(language, "বদল", "Switch"), color = Color.White, style = MaterialTheme.typography.labelSmall)
      }
      Button(
        onClick = onAdminUnlock,
        colors = ButtonDefaults.buttonColors(containerColor = CrestGold, contentColor = AcademicNavy),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
        modifier = Modifier.testTag("admin_unlock_btn"),
      ) {
        Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(biText(language, "অ্যাডমিন", "Unlock"), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
      }
    }
  }
}

/**
 * Dialog allowing a teacher or office staff member to sign in using their unique
 * PBKDF2-verified username & password created by the Headmaster/Admin.
 */
@Composable
fun TeacherLoginDialog(
  language: AppLanguage,
  onDismiss: () -> Unit,
  onLogin: (username: String, password: String, onDone: (Boolean, String?) -> Unit) -> Unit,
) {
  var username by remember { mutableStateOf("") }
  var password by remember { mutableStateOf("") }
  var showPassword by remember { mutableStateOf(false) }
  var errorMsg by remember { mutableStateOf<String?>(null) }
  var checking by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = { if (!checking) onDismiss() },
    title = {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Filled.Key, contentDescription = null, tint = AcademicNavy)
        Text(biText(language, "শিক্ষক / স্টাফ লগইন", "Teacher / Staff Login"), fontWeight = FontWeight.Bold)
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          biText(
            language,
            "প্রধান শিক্ষক কর্তৃক প্রদত্ত ইউনিক ইউজারনেম ও পাসওয়ার্ড দিয়ে প্রবেশ করুন।",
            "Sign in with the unique username and password assigned by the Headmaster/Admin.",
          ),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = username,
          onValueChange = { username = it.lowercase().replace(" ", "") },
          label = { Text(biText(language, "ইউজারনেম", "Username")) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("teacher_login_username"),
        )
        OutlinedTextField(
          value = password,
          onValueChange = { password = it },
          label = { Text(biText(language, "পাসওয়ার্ড", "Password")) },
          singleLine = true,
          visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
          trailingIcon = {
            IconButton(onClick = { showPassword = !showPassword }) {
              Icon(
                if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                contentDescription = "Toggle password visibility",
              )
            }
          },
          modifier = Modifier.fillMaxWidth().testTag("teacher_login_password"),
        )
        if (errorMsg != null) {
          Text(errorMsg.orEmpty(), color = CrimsonRed, style = MaterialTheme.typography.bodySmall)
        }
      }
    },
    confirmButton = {
      Button(
        enabled = !checking && username.isNotBlank() && password.isNotBlank(),
        onClick = {
          checking = true
          errorMsg = null
          onLogin(username, password) { ok, err ->
            checking = false
            if (ok) onDismiss() else errorMsg = err ?: "Invalid credentials"
          }
        },
        modifier = Modifier.testTag("teacher_login_submit"),
      ) {
        Text(if (checking) "..." else biText(language, "লগইন", "Login"))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, enabled = !checking) {
        Text(biText(language, "বাতিল", "Cancel"))
      }
    },
  )
}

/**
 * Admin-only tab inside NoticesAndStaffScreen for creating and managing unique
 * Teacher & Office Staff username/password logins (PBKDF2-hashed in private admin workspace).
 */
@Composable
fun TeacherAccountManagementTab(
  language: AppLanguage,
  isAdminMode: Boolean,
  accountsState: UiState<List<TeacherAccount>>,
  onCreateAccount: (
    username: String,
    password: String,
    displayName: String,
    designation: String,
    role: String,
    assignedClass: Long,
    assignedSection: String,
    linkedEmail: String,
    onDone: () -> Unit,
  ) -> Unit,
  onResetPassword: (username: String, newPassword: String, onDone: () -> Unit) -> Unit,
  onToggleActive: (username: String, active: Boolean) -> Unit,
  onDeleteAccount: (username: String) -> Unit,
  onOpenTeacherLogin: () -> Unit,
) {
  var showCreateDialog by remember { mutableStateOf(false) }
  var resetTarget by remember { mutableStateOf<TeacherAccount?>(null) }

  if (!isAdminMode) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      ErrorStateCard(
        biText(
          language,
          "শিক্ষক লগইন অ্যাকাউন্ট তৈরি বা পরিবর্তন করতে অ্যাডমিন আনলক প্রয়োজন।",
          "Admin unlock is required to create or modify teacher login credentials.",
        )
      )
      OutlinedButton(onClick = onOpenTeacherLogin, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Filled.Key, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(biText(language, "অন্য শিক্ষক অ্যাকাউন্টে যান", "Switch Teacher Login"))
      }
    }
    return
  }

  when (accountsState) {
    UiState.Loading -> LoadingStateBox(biText(language, "অ্যাকাউন্ট লোড হচ্ছে...", "Loading teacher logins..."))
    is UiState.Error -> ErrorStateCard(accountsState.message)
    is UiState.Success -> {
      val list = accountsState.data
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        item {
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = AcademicNavy.copy(alpha = 0.08f),
            border = BorderStroke(1.dp, AcademicNavy.copy(alpha = 0.25f)),
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = AcademicNavy, modifier = Modifier.size(18.dp))
                Text(
                  biText(language, "নিরাপদ শিক্ষক লগইন (PBKDF2 হ্যাশড)", "Secure Teacher Logins (PBKDF2 Hashed)"),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = AcademicNavy,
                )
              }
              Text(
                biText(
                  language,
                  "প্রতিটি শিক্ষকের জন্য ইউনিক ইউজারনেম ও পাসওয়ার্ড তৈরি করুন। পাসওয়ার্ড কখনোই প্লেইনটেক্সটে সংরক্ষিত হয় না।",
                  "Assign unique usernames & passwords for school-device switching. Passwords are stored salted & PBKDF2-hashed in your private admin workspace.",
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                  onClick = { showCreateDialog = true },
                  colors = ButtonDefaults.buttonColors(containerColor = AcademicNavy),
                  modifier = Modifier.weight(1f).testTag("create_teacher_login_btn"),
                ) {
                  Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text(biText(language, "নতুন লগইন", "New Login"), maxLines = 1)
                }
                OutlinedButton(
                  onClick = onOpenTeacherLogin,
                  border = BorderStroke(1.dp, AcademicNavy),
                  modifier = Modifier.weight(1f).testTag("open_teacher_switch_btn"),
                ) {
                  Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(16.dp), tint = AcademicNavy)
                  Spacer(Modifier.width(4.dp))
                  Text(biText(language, "টিচার মোড", "Switch Mode"), color = AcademicNavy, maxLines = 1)
                }
              }
            }
          }
        }

        if (list.isEmpty()) {
          item {
            EmptyStateCard(
              title = biText(language, "কোনো শিক্ষক লগইন তৈরি করা হয়নি", "No teacher logins created yet"),
              message = biText(language, "উপরের 'নতুন লগইন' বাটনে ট্যাপ করে প্রথম ইউজারনেম ও পাসওয়ার্ড তৈরি করুন।", "Tap 'New Login' above to assign a teacher username and password."),
              icon = Icons.Filled.Key,
            )
          }
        } else {
          items(list, key = { it.username }) { acct ->
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
            ) {
              Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(acct.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                      "@${acct.username} • ${acct.designation}",
                      style = MaterialTheme.typography.bodySmall,
                      color = AcademicNavy,
                      fontWeight = FontWeight.SemiBold,
                    )
                  }
                  StatusPill(acct.role, positive = acct.active)
                }
                Text(
                  if (acct.role == "TEACHER" && acct.assignedClass in 6L..10L && acct.assignedSection in listOf("A", "B")) {
                    biText(
                      language,
                      "শ্রেণি শিক্ষক (লকড): ${acct.assignedClass} শ্রেণি · ${if (acct.assignedSection == "A") "ক শাখা (ছেলে)" else "খ শাখা (মেয়ে)"}",
                      "Class Teacher (Section-Locked): Class ${acct.assignedClass} · Sec ${acct.assignedSection}",
                    )
                  } else if (acct.assignedClass > 0) {
                    "Assigned: Class ${acct.assignedClass}-${acct.assignedSection}"
                  } else {
                    "Assigned: All Classes"
                  },
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (acct.linkedEmail.isNotBlank()) {
                  Text(
                    "Google Email: ${acct.linkedEmail}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SuccessEmerald,
                  )
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(biText(language, "সক্রিয়", "Active"), style = MaterialTheme.typography.labelSmall)
                  Switch(
                    checked = acct.active,
                    onCheckedChange = { onToggleActive(acct.username, it) },
                  )
                  Spacer(Modifier.weight(1f))
                  IconButton(onClick = { resetTarget = acct }) {
                    Icon(Icons.Filled.LockReset, contentDescription = "Reset password", tint = AcademicNavy)
                  }
                  IconButton(onClick = { onDeleteAccount(acct.username) }) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete account", tint = CrimsonRed)
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (showCreateDialog) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var designation by remember { mutableStateOf("Assistant Teacher") }
    var role by remember { mutableStateOf("TEACHER") }
    var assignedClass by remember { mutableIntStateOf(6) }
    var assignedSection by remember { mutableStateOf("A") }
    var linkedEmail by remember { mutableStateOf("") }

    AlertDialog(
      onDismissRequest = { showCreateDialog = false },
      title = { Text(biText(language, "নতুন শিক্ষক লগইন তৈরি", "Create Staff Login"), fontWeight = FontWeight.Bold) },
      text = {
        Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = role == "TEACHER", onClick = { role = "TEACHER" }, label = { Text("TEACHER") })
            FilterChip(selected = role == "OFFICE_STAFF", onClick = { role = "OFFICE_STAFF" }, label = { Text("OFFICE STAFF") })
          }
          OutlinedTextField(displayName, { displayName = it }, label = { Text(biText(language, "পূর্ণ নাম", "Full Name")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(designation, { designation = it }, label = { Text(biText(language, "পদবি", "Designation")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(username, { username = it.lowercase().replace(" ", "") }, label = { Text(biText(language, "ইউনিক ইউজারনেম (যেমন: rahim9a)", "Unique Username")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(
            password,
            { password = it },
            label = { Text(biText(language, "পাসওয়ার্ড (কমপক্ষে ৬ অক্ষর)", "Password (min 6 chars)")) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(linkedEmail, { linkedEmail = it }, label = { Text(biText(language, "Google ইমেইল (ঐচ্ছিক)", "Linked Google Email (Optional)")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
          Text(
            biText(
              language,
              "শ্রেণি শিক্ষক দায়িত্ব (নির্দিষ্ট শ্রেণি ও শাখা নির্বাচন করলে ওই শিক্ষক শুধুমাত্র সেই শাখার নম্বর, ভর্তি, রেজিস্ট্রেশন ও বেতন পরিবর্তন করতে পারবেন)",
              "Class Teacher Branch (selecting a specific class & section locks this teacher to edit ONLY that section)",
            ),
            style = MaterialTheme.typography.labelSmall,
            color = AcademicNavy,
          )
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
            listOf("A" to biText(language, "ক (ছেলে)", "A (Boys)"), "B" to biText(language, "খ (মেয়ে)", "B (Girls)"), "ALL" to biText(language, "সব", "All")).forEach { (s, lbl) ->
              FilterChip(selected = assignedSection == s, onClick = { assignedSection = s }, label = { Text(lbl) })
            }
          }
        }
      },
      confirmButton = {
        Button(
          enabled = username.length >= 3 && password.length >= 6 && displayName.isNotBlank(),
          onClick = {
            onCreateAccount(
              username, password, displayName, designation, role,
              assignedClass.toLong(), assignedSection, linkedEmail.trim(),
            ) { showCreateDialog = false }
          },
        ) { Text(biText(language, "তৈরি করুন", "Create")) }
      },
      dismissButton = {
        TextButton(onClick = { showCreateDialog = false }) { Text(biText(language, "বাতিল", "Cancel")) }
      },
    )
  }

  val target = resetTarget
  if (target != null) {
    var newPass by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { resetTarget = null },
      title = { Text(biText(language, "পাসওয়ার্ড রিসেট (@${target.username})", "Reset Password (@${target.username})")) },
      text = {
        OutlinedTextField(
          value = newPass,
          onValueChange = { newPass = it },
          label = { Text(biText(language, "নতুন পাসওয়ার্ড (কমপক্ষে ৬ অক্ষর)", "New Password (min 6 chars)")) },
          singleLine = true,
          visualTransformation = PasswordVisualTransformation(),
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        Button(
          enabled = newPass.length >= 6,
          onClick = { onResetPassword(target.username, newPass) { resetTarget = null } },
        ) { Text(biText(language, "আপডেট", "Update")) }
      },
      dismissButton = {
        TextButton(onClick = { resetTarget = null }) { Text(biText(language, "বাতিল", "Cancel")) }
      },
    )
  }
}

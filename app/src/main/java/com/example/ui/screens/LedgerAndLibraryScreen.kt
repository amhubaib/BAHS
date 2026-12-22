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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AssignmentReturn
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocalLibrary
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.biText
import com.example.data.model.LedgerEntry
import com.example.data.model.LibraryBook
import com.example.data.model.Student
import com.example.data.model.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.ExportActionBar
import com.example.ui.components.KpiStatCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.SchoolBrandHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AcademicNavy
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.SuccessEmerald
import com.example.util.CsvExporter
import com.example.util.ExtendedPdfExporter
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun LedgerAndLibraryScreen(
  language: AppLanguage,
  onToggleLanguage: () -> Unit,
  onBack: () -> Unit,
  students: List<Student>,
  ledgerState: UiState<List<LedgerEntry>>,
  libraryState: UiState<List<LibraryBook>>,
  recorderName: String,
  onAddLedger: (LedgerEntry, () -> Unit) -> Unit,
  onDeleteLedger: (String) -> Unit,
  onIssueBook: (LibraryBook, () -> Unit) -> Unit,
  onReturnBook: (String) -> Unit,
  onDeleteBook: (String) -> Unit,
  onMessage: (String) -> Unit,
) {
  val context = LocalContext.current
  val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
  var tab by remember { mutableIntStateOf(0) }
  var showAddLedger by remember { mutableStateOf(false) }
  var showIssueBook by remember { mutableStateOf(false) }

  Scaffold(
    topBar = {
      SchoolBrandHeader(
        language = language,
        title = biText(language, "আয়-ব্যয় ও লাইব্রেরি", "Cashbook & Library"),
        subtitle = biText(language, "বেতন-ভাতা, হিসাব খাতা ও বই লেনদেন", "Payroll, accounts ledger & books"),
        onToggleLanguage = onToggleLanguage,
        onBack = onBack,
      )
    },
    floatingActionButton = {
      FloatingActionButton(
        onClick = { if (tab == 0) showAddLedger = true else showIssueBook = true },
        containerColor = AcademicNavy,
        contentColor = Color.White,
        modifier = Modifier.testTag("add_ledger_library_fab"),
      ) {
        Icon(Icons.Filled.Add, contentDescription = biText(language, "যোগ করুন", "Add"))
      }
    }
  ) { innerPadding ->
    Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
      TabRow(selectedTabIndex = tab) {
        Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(biText(language, "আয়-ব্যয় ও বেতন", "Cashbook")) })
        Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(biText(language, "লাইব্রেরি", "Library")) })
      }

      if (tab == 0) {
        when (ledgerState) {
          UiState.Loading -> LoadingStateBox(biText(language, "লোড হচ্ছে...", "Loading cashbook..."))
          is UiState.Error -> ErrorStateCard(ledgerState.message)
          is UiState.Success -> {
            val entries = ledgerState.data.sortedByDescending { it.dateKey }
            val income = entries.filter { it.entryType == "INCOME" }.sumOf { it.amount }
            val expense = entries.filter { it.entryType == "EXPENSE" }.sumOf { it.amount }
            val balance = income - expense

            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              KpiStatCard(
                label = biText(language, "মোট আয়", "Income"),
                value = "৳$income",
                icon = Icons.Filled.TrendingUp,
                accentColor = SuccessEmerald,
                modifier = Modifier.weight(1f),
              )
              KpiStatCard(
                label = biText(language, "মোট ব্যয়", "Expense"),
                value = "৳$expense",
                icon = Icons.Filled.TrendingDown,
                accentColor = CrimsonRed,
                modifier = Modifier.weight(1f),
              )
            }
            Surface(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
              shape = RoundedCornerShape(14.dp),
              color = AcademicNavy.copy(alpha = 0.08f),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(biText(language, "নিট ব্যালেন্স", "Net Cashbook Balance"), fontWeight = FontWeight.SemiBold, color = AcademicNavy)
                Text("৳$balance", fontWeight = FontWeight.Bold, color = if (balance >= 0) SuccessEmerald else CrimsonRed)
              }
            }

            ExportActionBar(
              language = language,
              pdfLabelBn = "ক্যাশবুক PDF",
              pdfLabelEn = "Cashbook PDF",
              onDownloadPdf = {
                ExtendedPdfExporter.exportCashbookPdf(context, entries)
                  .onSuccess { onMessage("Saved PDF: $it") }
                  .onFailure { onMessage("PDF failed: ${it.message}") }
              },
              onExportCsv = {
                CsvExporter.exportCashbook(context, entries)
                  .onSuccess { onMessage("Saved CSV: $it") }
                  .onFailure { onMessage("CSV failed: ${it.message}") }
              },
            )

            if (entries.isEmpty()) {
              EmptyStateCard(
                title = biText(language, "কোনো লেনদেন নেই", "No cashbook entries"),
                message = biText(language, "শিক্ষকদের বেতন, ইউটিলিটি বা অনুদান যোগ করতে + ট্যাপ করুন।", "Tap + to record salaries, utilities, MPO grants, or expenses."),
                icon = Icons.Filled.AccountBalanceWallet,
              )
            } else {
              LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                items(entries, key = { it.id }) { e ->
                  Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                  ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                          StatusPill(text = e.category, positive = e.entryType == "INCOME")
                          Text(e.dateKey, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(e.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (e.reference.isNotBlank()) {
                          Text("Ref: ${e.reference}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                      }
                      Text(
                        "${if (e.entryType == "INCOME") "+" else "-"}৳${e.amount}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (e.entryType == "INCOME") SuccessEmerald else CrimsonRed,
                      )
                      IconButton(onClick = { onDeleteLedger(e.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = CrimsonRed)
                      }
                    }
                  }
                }
                item { Spacer(Modifier.height(72.dp)) }
              }
            }
          }
        }
      } else {
        when (libraryState) {
          UiState.Loading -> LoadingStateBox(biText(language, "লোড হচ্ছে...", "Loading library..."))
          is UiState.Error -> ErrorStateCard(libraryState.message)
          is UiState.Success -> {
            val books = libraryState.data.sortedByDescending { it.issueDate }
            ExportActionBar(
              language = language,
              pdfLabelBn = "লাইব্রেরি রেজিস্টার PDF",
              pdfLabelEn = "Library PDF",
              onDownloadPdf = {
                ExtendedPdfExporter.exportLibraryPdf(context, books)
                  .onSuccess { onMessage("Saved PDF: $it") }
                  .onFailure { onMessage("PDF failed: ${it.message}") }
              },
            )
            if (books.isEmpty()) {
              EmptyStateCard(
                title = biText(language, "কোনো বই ইস্যু করা হয়নি", "No books issued"),
                message = biText(language, "শিক্ষার্থীকে বই ইস্যু করতে + ট্যাপ করুন।", "Tap + to issue a library book and track due dates."),
                icon = Icons.Filled.LocalLibrary,
              )
            } else {
              LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                items(books, key = { it.id }) { b ->
                  val overdue = b.status == "ISSUED" && b.dueDate < today
                  Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, if (overdue) CrimsonRed else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                  ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                          StatusPill(text = if (overdue) "OVERDUE" else b.status, positive = b.status == "RETURNED")
                          Text("#${b.accessionNo}", style = MaterialTheme.typography.labelSmall, color = AcademicNavy)
                        }
                        Text(b.bookTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("${b.studentName} • Due: ${b.dueDate}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                      }
                      if (b.status == "ISSUED") {
                        IconButton(onClick = { onReturnBook(b.id) }) {
                          Icon(Icons.Filled.AssignmentReturn, contentDescription = "Return Book", tint = SuccessEmerald)
                        }
                      }
                      IconButton(onClick = { onDeleteBook(b.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = CrimsonRed)
                      }
                    }
                  }
                }
                item { Spacer(Modifier.height(72.dp)) }
              }
            }
          }
        }
      }
    }
  }

  if (showAddLedger) {
    AddLedgerDialog(language, recorderName, { showAddLedger = false }) { entry ->
      onAddLedger(entry) { showAddLedger = false }
    }
  }

  if (showIssueBook) {
    IssueBookDialog(language, students, { showIssueBook = false }) { book ->
      onIssueBook(book) { showIssueBook = false }
    }
  }
}

@Composable
private fun AddLedgerDialog(
  language: AppLanguage,
  recorderName: String,
  onDismiss: () -> Unit,
  onSave: (LedgerEntry) -> Unit,
) {
  val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
  var type by remember { mutableStateOf("EXPENSE") }
  var category by remember { mutableStateOf("SALARY") }
  var title by remember { mutableStateOf("") }
  var amount by remember { mutableStateOf("") }
  var ref by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(biText(language, "নতুন হিসাব এন্ট্রি", "Add Cashbook Entry")) },
    text = {
      Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(selected = type == "INCOME", onClick = { type = "INCOME" }, label = { Text("Income") })
          FilterChip(selected = type == "EXPENSE", onClick = { type = "EXPENSE" }, label = { Text("Expense") })
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(listOf("SALARY", "UTILITY", "GRANT", "MAINTENANCE", "FEE", "OTHER")) { c ->
            FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
          }
        }
        OutlinedTextField(title, { title = it }, label = { Text("Description / Title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(amount, { amount = it.filter(Char::isDigit) }, label = { Text("Amount (BDT)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(ref, { ref = it }, label = { Text("Voucher / Ref (optional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
      }
    },
    confirmButton = {
      Button(
        enabled = title.isNotBlank() && (amount.toLongOrNull() ?: 0L) > 0L,
        onClick = {
          onSave(
            LedgerEntry(
              entryType = type,
              category = category,
              title = title,
              amount = amount.toLongOrNull() ?: 0L,
              dateKey = today,
              reference = ref,
              recordedBy = recorderName.ifBlank { "Office" },
            )
          )
        },
      ) { Text(biText(language, "সংরক্ষণ", "Save")) }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text(biText(language, "বাতিল", "Cancel")) } },
  )
}

@Composable
private fun IssueBookDialog(
  language: AppLanguage,
  students: List<Student>,
  onDismiss: () -> Unit,
  onSave: (LibraryBook) -> Unit,
) {
  val fmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
  val today = remember { fmt.format(Date()) }
  val nextWeek = remember {
    val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 14) }
    fmt.format(cal.time)
  }
  var accNo by remember { mutableStateOf("") }
  var title by remember { mutableStateOf("") }
  var author by remember { mutableStateOf("") }
  var pickedStudent by remember { mutableStateOf(students.firstOrNull()) }
  var manualName by remember { mutableStateOf("") }
  var dueDate by remember { mutableStateOf(nextWeek) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(biText(language, "বই ইস্যু করুন", "Issue Library Book")) },
    text = {
      Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(accNo, { accNo = it }, label = { Text("Accession No (e.g. LIB-101)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(title, { title = it }, label = { Text("Book Title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(author, { author = it }, label = { Text("Author") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        if (students.isNotEmpty()) {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(students.take(20)) { s ->
              FilterChip(selected = pickedStudent?.id == s.id, onClick = { pickedStudent = s }, label = { Text("${s.nameEn.take(12)} (${s.classLevel}-${s.section})") })
            }
          }
        } else {
          OutlinedTextField(manualName, { manualName = it }, label = { Text("Student Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        }
        OutlinedTextField(dueDate, { dueDate = it }, label = { Text("Due Date (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
      }
    },
    confirmButton = {
      val sName = pickedStudent?.nameEn ?: manualName
      Button(
        enabled = accNo.isNotBlank() && title.isNotBlank() && sName.isNotBlank(),
        onClick = {
          onSave(
            LibraryBook(
              accessionNo = accNo,
              bookTitle = title,
              author = author,
              studentId = pickedStudent?.id.orEmpty(),
              studentName = sName,
              issueDate = today,
              dueDate = dueDate.ifBlank { nextWeek },
            )
          )
        },
      ) { Text(biText(language, "ইস্যু করুন", "Issue")) }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text(biText(language, "বাতিল", "Cancel")) } },
  )
}

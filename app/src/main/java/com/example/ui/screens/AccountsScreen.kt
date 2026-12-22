package com.example.ui.screens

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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppLanguage
import com.example.core.SchoolConstants
import com.example.core.biText
import com.example.core.formatFeeType
import com.example.core.formatNum
import com.example.core.formatPaymentMethod
import com.example.core.formatTaka
import com.example.data.firebase.BahsRepository
import com.example.data.model.FeePayment
import com.example.data.model.Student
import com.example.data.model.UiState
import android.content.Intent
import android.net.Uri
import androidx.compose.material.icons.filled.Sms
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ExportActionBar
import com.example.ui.components.KpiStatCard
import com.example.ui.components.SchoolBrandHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AcademicNavy
import com.example.ui.theme.CrestGold
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.SuccessEmerald
import com.example.util.CsvExporter
import com.example.util.ExtendedPdfExporter
import com.example.util.PdfExporter

@Composable
fun AccountsScreen(
  language: AppLanguage,
  onToggleLanguage: () -> Unit,
  studentsState: UiState<List<Student>>,
  paymentsState: UiState<List<FeePayment>>,
  onRecordPayment: (FeePayment, (FeePayment) -> Unit) -> Unit,
  onAutoBillMonth: (String, Long) -> Unit = { _, _ -> },
  onOpenLedger: () -> Unit = {},
  lockedClass: Int? = null,
  lockedSection: String? = null,
  onMessage: (String) -> Unit = {},
) {
  val context = LocalContext.current
  val isSectionLocked = lockedClass != null && lockedSection != null
  var selectedTab by remember { mutableIntStateOf(0) }
  var showCollectDialog by remember { mutableStateOf(false) }
  var showAutoBillDialog by remember { mutableStateOf(false) }
  var selectedReceipt by remember { mutableStateOf<FeePayment?>(null) }

  val rawStudents = (studentsState as? UiState.Success)?.data.orEmpty()
  val rawPayments = (paymentsState as? UiState.Success)?.data.orEmpty()
  val students = remember(rawStudents, lockedClass, lockedSection) {
    if (!isSectionLocked) rawStudents
    else rawStudents.filter { it.classLevel.toInt() == lockedClass && it.section.equals(lockedSection, true) }
  }
  val payments = remember(rawPayments, lockedClass, lockedSection) {
    if (!isSectionLocked) rawPayments
    else rawPayments.filter { it.classLevel.toInt() == lockedClass && it.section.equals(lockedSection, true) }
  }
  val paidTotal = payments.filter { it.status == "PAID" }.sumOf { it.amount }.toInt()
  val dueTotal = payments.filter { it.status != "PAID" }.sumOf { it.amount }.toInt()

  val listItems = remember(payments, selectedTab) {
    val base = when (selectedTab) {
      1 -> payments.filter { it.status == "PAID" }
      2 -> payments.filter { it.status != "PAID" }
      else -> payments
    }
    base.sortedByDescending { it.paymentDate }
  }

  Scaffold(
    floatingActionButton = {
      FloatingActionButton(
        onClick = { showCollectDialog = true },
        containerColor = AcademicNavy,
        contentColor = Color.White,
        modifier = Modifier.testTag("collect_fee_fab"),
      ) {
        Icon(Icons.Filled.Add, contentDescription = biText(language, "ফি আদায়", "Collect Fee"))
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
        title = biText(language, "হিসাব ও বেতন আদায়", "Accounts & Fee Receipts"),
        subtitle = biText(language, "ক্যাশ, বিকাশ ও নগদ (সিমুলেটেড) রিসিট লগিং", "Cash, bKash & Nagad (Mock API Logging)"),
        onToggleLanguage = onToggleLanguage,
      )

      Row(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        KpiStatCard(
          label = biText(language, "মোট আদায়", "Collected"),
          value = formatTaka(language, paidTotal),
          icon = Icons.Filled.Payments,
          accentColor = SuccessEmerald,
          modifier = Modifier.weight(1f),
        )
        KpiStatCard(
          label = biText(language, "বকেয়া / ডিউ", "Total Due"),
          value = formatTaka(language, dueTotal),
          icon = Icons.Filled.AccountBalanceWallet,
          accentColor = CrimsonRed,
          modifier = Modifier.weight(1f),
        )
      }

      if (!isSectionLocked) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = { showAutoBillDialog = true },
            modifier = Modifier.weight(1f),
          ) {
            Text(biText(language, "অটো মাসিক বিল", "Auto-Bill Month"), maxLines = 1)
          }
          OutlinedButton(
            onClick = onOpenLedger,
            modifier = Modifier.weight(1f),
          ) {
            Text(biText(language, "আয়-ব্যয় খাতা", "Cashbook"), maxLines = 1)
          }
        }
      }

      ExportActionBar(
        language = language,
        pdfLabelBn = "ফি রিপোর্ট PDF",
        pdfLabelEn = "Fee Ledger PDF",
        onDownloadPdf = {
          ExtendedPdfExporter.exportFeeSummaryPdf(context, listItems)
            .onSuccess { onMessage("Saved PDF: $it") }
            .onFailure { onMessage("PDF failed: ${it.message}") }
        },
        onExportCsv = {
          CsvExporter.exportPayments(context, listItems)
            .onSuccess { onMessage("Saved CSV: $it") }
            .onFailure { onMessage("CSV failed: ${it.message}") }
        },
      )

      PrimaryTabRow(selectedTabIndex = selectedTab) {
        Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text(biText(language, "সকল রিসিট", "All")) })
        Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text(biText(language, "পরিশোধিত", "Paid")) })
        Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text(biText(language, "বকেয়া তালিকা", "Due List")) })
      }

      if (listItems.isEmpty()) {
        EmptyStateCard(
          title = biText(language, "কোনো পেমেন্ট রেকর্ড নেই", "No payment records yet"),
          message = biText(
            language,
            "নিচের + বাটনে ট্যাপ করে বেতন, পরীক্ষা বা সেশন ফি আদায় ও ডিজিটাল রিসিট তৈরি করুন।",
            "Tap + to collect tuition, exam, or session fees and generate a digital receipt.",
          ),
          icon = Icons.Filled.ReceiptLong,
        )
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(listItems, key = { it.id }) { pay ->
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
              modifier = Modifier.fillMaxWidth().clickable { selectedReceipt = pay },
            ) {
              Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                  Text(pay.studentName, fontWeight = FontWeight.Bold)
                  Text(
                    "${formatFeeType(language, pay.feeType)} • ${pay.monthLabel} • ${formatPaymentMethod(language, pay.method)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Text(
                    "${pay.receiptNo} • ${pay.paymentDate}",
                    style = MaterialTheme.typography.labelSmall,
                    color = AcademicNavy,
                  )
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Text(
                    formatTaka(language, pay.amount.toInt()),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = AcademicNavy,
                  )
                  StatusPill(
                    text = if (pay.status == "PAID") biText(language, "পরিশোধিত", "PAID") else biText(language, "বকেয়া", "DUE"),
                    positive = pay.status == "PAID",
                  )
                  if (pay.status != "PAID") {
                    val phone = students.firstOrNull { it.id == pay.studentId }?.parentPhone.orEmpty()
                    TextButton(onClick = {
                      val body = "${SchoolConstants.SCHOOL_NAME_EN}: Fee Reminder — ${pay.studentName} has BDT ${pay.amount} due (${pay.feeType} - ${pay.monthLabel})."
                      val intent = Intent(Intent.ACTION_SENDTO).apply {
                        data = Uri.parse("smsto:$phone")
                        putExtra("sms_body", body)
                      }
                      runCatching { context.startActivity(intent) }
                        .onFailure { onMessage("No SMS app available") }
                    }) {
                      Icon(Icons.Filled.Sms, contentDescription = "SMS Due Reminder", modifier = Modifier.size(16.dp), tint = CrimsonRed)
                      Spacer(Modifier.width(4.dp))
                      Text("SMS", color = CrimsonRed, style = MaterialTheme.typography.labelSmall)
                    }
                  }
                }
              }
            }
          }
          item { Spacer(Modifier.height(72.dp)) }
        }
      }
    }
  }

  if (showCollectDialog) {
    CollectFeeDialog(
      language = language,
      students = students,
      onDismiss = { showCollectDialog = false },
      onSubmit = { payment ->
        onRecordPayment(payment) { saved ->
          showCollectDialog = false
          selectedReceipt = saved
        }
      },
    )
  }

  selectedReceipt?.let { receipt ->
    DigitalReceiptDialog(
      language = language,
      payment = receipt,
      onDismiss = { selectedReceipt = null },
      onExportPdf = {
        PdfExporter.exportReceiptPdf(context, receipt)
          .onSuccess { onMessage("Saved Receipt PDF: $it") }
          .onFailure { onMessage("PDF failed: ${it.message}") }
      },
    )
  }

  if (showAutoBillDialog) {
    var monthLabel by remember { mutableStateOf("January 2027") }
    var feeAmt by remember { mutableStateOf("500") }
    AlertDialog(
      onDismissRequest = { showAutoBillDialog = false },
      title = { Text(biText(language, "স্বয়ংক্রিয় মাসিক বেতন বিল", "Auto-Generate Monthly Tuition")) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            biText(language, "${students.count { it.status == "ACTIVE" }} জন সক্রিয় শিক্ষার্থীর নামে বকেয়া ইনভয়েস তৈরি হবে।", "Creates DUE tuition invoices for ${students.count { it.status == "ACTIVE" }} active students."),
            style = MaterialTheme.typography.bodySmall,
          )
          OutlinedTextField(monthLabel, { monthLabel = it }, label = { Text("Month Label") }, singleLine = true, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(feeAmt, { feeAmt = it.filter(Char::isDigit) }, label = { Text("Amount (BDT)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
      },
      confirmButton = {
        Button(
          enabled = monthLabel.isNotBlank() && (feeAmt.toLongOrNull() ?: 0L) > 0L,
          onClick = {
            onAutoBillMonth(monthLabel, feeAmt.toLongOrNull() ?: 500L)
            showAutoBillDialog = false
          },
        ) { Text(biText(language, "বিল তৈরি করুন", "Generate")) }
      },
      dismissButton = { TextButton(onClick = { showAutoBillDialog = false }) { Text(biText(language, "বাতিল", "Cancel")) } },
    )
  }
}

@Composable
private fun CollectFeeDialog(
  language: AppLanguage,
  students: List<Student>,
  onDismiss: () -> Unit,
  onSubmit: (FeePayment) -> Unit,
) {
  var selectedStudent by remember { mutableStateOf(students.firstOrNull()) }
  var manualName by remember { mutableStateOf("") }
  var feeType by remember { mutableStateOf("TUITION") }
  var monthLabel by remember { mutableStateOf("December 2026") }
  var amountText by remember { mutableStateOf("500") }
  var method by remember { mutableStateOf("CASH") }
  var status by remember { mutableStateOf("PAID") }
  var txRef by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(biText(language, "ফি আদায় ও রিসিট তৈরি", "Collect Fee & Issue Receipt"), fontWeight = FontWeight.Bold) },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (students.isNotEmpty()) {
          Text(biText(language, "শিক্ষার্থী নির্বাচন", "Select Student"), style = MaterialTheme.typography.labelMedium)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(students.take(25)) { stu ->
              FilterChip(
                selected = selectedStudent?.id == stu.id,
                onClick = { selectedStudent = stu },
                label = { Text("${stu.classLevel}${stu.section}-${stu.rollNumber} ${stu.nameEn.take(10)}") },
              )
            }
          }
        } else {
          OutlinedTextField(
            value = manualName,
            onValueChange = { manualName = it },
            label = { Text(biText(language, "শিক্ষার্থীর নাম", "Student Name")) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }

        Text(biText(language, "ফি-এর ধরন", "Fee Category"), style = MaterialTheme.typography.labelMedium)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(SchoolConstants.FEE_TYPES) { ft ->
            FilterChip(selected = feeType == ft, onClick = { feeType = ft }, label = { Text(formatFeeType(language, ft)) })
          }
        }

        OutlinedTextField(
          value = monthLabel,
          onValueChange = { monthLabel = it },
          label = { Text(biText(language, "মাস / বিবরণ", "Month / Period")) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = amountText,
          onValueChange = { amountText = it.filter(Char::isDigit) },
          label = { Text(biText(language, "টাকার পরিমাণ (৳)", "Amount (BDT)")) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("fee_amount_input"),
        )

        Text(biText(language, "পেমেন্ট মাধ্যম", "Payment Method"), style = MaterialTheme.typography.labelMedium)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(SchoolConstants.PAYMENT_METHODS) { m ->
            FilterChip(
              selected = method == m,
              onClick = {
                method = m
                if (m != "CASH" && txRef.isBlank()) {
                  txRef = "${if (m == "BKASH") "BKS" else "NGD"}${System.currentTimeMillis().toString().takeLast(8)}"
                }
              },
              label = { Text(formatPaymentMethod(language, m)) },
            )
          }
        }

        if (method != "CASH") {
          Text(
            biText(
              language,
              "সিমুলেটেড মোবাইল ব্যাংকিং লগিং (প্রকৃত পেমেন্ট গেটওয়ে নয়)",
              "Simulated mobile banking receipt logging (mock API ref)",
            ),
            style = MaterialTheme.typography.labelSmall,
            color = CrimsonRed,
          )
          OutlinedTextField(
            value = txRef,
            onValueChange = { txRef = it },
            label = { Text(biText(language, "ট্রানজেকশন আইডি (Mock)", "Transaction Ref (Mock)")) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(selected = status == "PAID", onClick = { status = "PAID" }, label = { Text(biText(language, "পরিশোধিত", "Paid")) })
          FilterChip(selected = status == "DUE", onClick = { status = "DUE" }, label = { Text(biText(language, "বকেয়া", "Due")) })
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val amt = amountText.toLongOrNull() ?: 0L
          if (amt <= 0L) return@Button
          val stu = selectedStudent
          val payment = FeePayment(
            receiptNo = BahsRepository.generateReceiptNo(),
            studentId = stu?.id ?: "manual_${System.currentTimeMillis()}",
            studentName = stu?.nameEn ?: manualName.ifBlank { "Student" },
            studentRoll = stu?.rollNumber ?: 1L,
            classLevel = stu?.classLevel ?: 6L,
            section = stu?.section ?: "A",
            feeType = feeType,
            monthLabel = monthLabel,
            amount = amt,
            method = method,
            transactionRef = txRef,
            status = status,
            paymentDate = BahsRepository.todayIso(),
          )
          onSubmit(payment)
        },
        modifier = Modifier.testTag("submit_payment_button"),
      ) {
        Text(biText(language, "রিসিট তৈরি করুন", "Save Receipt"))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(biText(language, "বাতিল", "Cancel")) }
    },
  )
}

@Composable
private fun DigitalReceiptDialog(
  language: AppLanguage,
  payment: FeePayment,
  onDismiss: () -> Unit,
  onExportPdf: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = null,
    text = {
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.5.dp, AcademicNavy),
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Row(
            modifier = Modifier.fillMaxWidth().background(AcademicNavy).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Image(
              painter = painterResource(R.drawable.bahs_crest_round),
              contentDescription = null,
              contentScale = ContentScale.Crop,
              modifier = Modifier.size(40.dp).clip(CircleShape),
            )
            Column {
              Text(SchoolConstants.SCHOOL_NAME_BN, color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              Text(biText(language, "টাকা আদায়ের ডিজিটাল রিসিট", "Official Payment Receipt"), color = CrestGold, style = MaterialTheme.typography.labelSmall)
            }
          }
          Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ReceiptRow(biText(language, "রিসিট নং", "Receipt No"), payment.receiptNo)
            ReceiptRow(biText(language, "তারিখ", "Date"), payment.paymentDate)
            ReceiptRow(biText(language, "শিক্ষার্থী", "Student"), payment.studentName)
            ReceiptRow(biText(language, "শ্রেণি ও রোল", "Class / Roll"), "${payment.classLevel}-${payment.section} / ${payment.studentRoll}")
            ReceiptRow(biText(language, "ফি বিবরণ", "Category"), "${formatFeeType(language, payment.feeType)} (${payment.monthLabel})")
            ReceiptRow(biText(language, "মাধ্যম", "Method"), formatPaymentMethod(language, payment.method))
            if (payment.transactionRef.isNotBlank()) {
              ReceiptRow(biText(language, "ট্রানজেকশন", "Ref ID"), payment.transactionRef)
            }
            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Text(biText(language, "মোট পরিমাণ", "Total Amount"), fontWeight = FontWeight.Bold, color = AcademicNavy)
              Text(formatTaka(language, payment.amount.toInt()), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = AcademicNavy)
            }
            StatusPill(
              text = if (payment.status == "PAID") biText(language, "পরিশোধিত", "PAID") else biText(language, "বকেয়া", "DUE"),
              positive = payment.status == "PAID",
            )
          }
        }
      }
    },
    confirmButton = {
      Button(onClick = onExportPdf, colors = ButtonDefaults.buttonColors(containerColor = AcademicNavy)) {
        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(biText(language, "PDF রিসিট", "Export PDF"))
      }
    },
    dismissButton = {
      OutlinedButton(onClick = onDismiss) { Text(biText(language, "বন্ধ করুন", "Close")) }
    },
  )
}

@Composable
private fun ReceiptRow(label: String, value: String) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(label, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
    Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = AcademicNavy)
  }
}

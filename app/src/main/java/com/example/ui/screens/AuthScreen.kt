package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.core.AppLanguage
import com.example.core.SchoolConstants
import com.example.core.biText
import com.example.ui.components.LanguageToggleChip
import com.example.ui.theme.AcademicNavy
import com.example.ui.theme.CleanWhite
import com.example.ui.theme.CrestGold
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.HeaderMintStart
import com.example.ui.theme.HeaderSkyEnd
import com.example.ui.theme.HeaderWhiteMid
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.SoftBlueBorder
import com.example.ui.theme.SoftBlueDark
import com.example.ui.theme.SoftBluePrimary
import com.example.ui.theme.SoftBlueSurface
import com.example.ui.theme.SoftGreenBorder
import com.example.ui.theme.SoftGreenDark
import com.example.ui.theme.SoftGreenPrimary
import com.example.ui.theme.SoftGreenSurface
import com.example.ui.theme.SoftRedBorder
import com.example.ui.theme.SoftRedDark
import com.example.ui.theme.SoftRedSurface
import com.example.ui.theme.SoftYellowBorder
import com.example.ui.theme.SoftYellowDark
import com.example.ui.theme.SoftYellowSurface

@Composable
fun AuthScreen(
  language: AppLanguage,
  onToggleLanguage: () -> Unit,
  onAuthSuccess: () -> Unit,
  onOpenStudentPortal: () -> Unit = {},
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember { CredentialManager.create(context) }

  var isLoading by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(Unit) {
    attemptAutoSignIn(
      context = context,
      credentialManager = credentialManager,
      onAuthSuccess = onAuthSuccess,
      onUnauthenticated = {},
      scope = scope,
    )
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(HeaderMintStart, HeaderWhiteMid, HeaderSkyEnd)
        )
      )
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 24.dp, vertical = 16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
      ) {
        LanguageToggleChip(language = language, onToggle = onToggleLanguage)
      }

      Spacer(Modifier.height(20.dp))

      // Official School Crest Frame
      Surface(
        shape = CircleShape,
        color = CleanWhite,
        border = BorderStroke(3.dp, SoftYellowBorder),
        shadowElevation = 8.dp,
        modifier = Modifier.size(144.dp),
      ) {
        Image(
          painter = painterResource(R.drawable.bahs_crest_round),
          contentDescription = SchoolConstants.SCHOOL_NAME_EN,
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .fillMaxSize()
            .padding(4.dp)
            .clip(CircleShape),
        )
      }

      Spacer(Modifier.height(18.dp))

      Surface(
        shape = RoundedCornerShape(20.dp),
        color = SoftRedSurface,
        border = BorderStroke(1.dp, SoftRedBorder),
      ) {
        Text(
          text = biText(language, SchoolConstants.SCHOOL_ESTD_BN, SchoolConstants.SCHOOL_ESTD_EN),
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = SoftRedDark,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        )
      }

      Spacer(Modifier.height(14.dp))

      Text(
        text = SchoolConstants.SCHOOL_NAME_BN,
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        color = InkPrimary,
        textAlign = TextAlign.Center,
      )
      Text(
        text = SchoolConstants.SCHOOL_NAME_EN,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = SoftBlueDark,
        textAlign = TextAlign.Center,
      )
      Spacer(Modifier.height(6.dp))
      Text(
        text = biText(
          language,
          "স্কুল ম্যানেজমেন্ট ও একাডেমিক ইআরপি সিস্টেম",
          "School Management & Academic ERP System",
        ),
        style = MaterialTheme.typography.bodyMedium,
        color = InkSecondary,
        textAlign = TextAlign.Center,
      )

      Spacer(Modifier.height(24.dp))

      Surface(
        modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = CleanWhite.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, SoftGreenBorder),
        shadowElevation = 2.dp,
      ) {
        Column(
          modifier = Modifier.padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          AuthFeatureRow(
            Icons.Filled.School,
            biText(language, "৬ষ্ঠ–১০ম শ্রেণি (ক শাখা: ছেলে, খ শাখা: মেয়ে)", "Classes 6–10 (Sec A Boys, Sec B Girls)"),
            SoftGreenSurface,
            SoftGreenPrimary,
          )
          AuthFeatureRow(
            Icons.Filled.FactCheck,
            biText(language, "ডিজিটাল উপস্থিতি যাচাই ও ৭ পিরিয়ডের রুটিন", "Digital Attendance & 7-Period Routine"),
            SoftBlueSurface,
            SoftBluePrimary,
          )
          AuthFeatureRow(
            Icons.Filled.Assessment,
            biText(language, "NCTB সিলেবাস, SSC গ্রেডিং ও সামারি PDF", "NCTB Curriculum, SSC Grading & Summary PDF"),
            SoftYellowSurface,
            SoftYellowDark,
          )
          AuthFeatureRow(
            Icons.Filled.AccountBalance,
            biText(language, "বেতন আদায়, বিকাশ/নগদ রিসিট ও পিডিএফ", "Fee Collection, bKash/Nagad Receipts & PDF"),
            SoftRedSurface,
            SoftRedDark,
          )
        }
      }

      Spacer(Modifier.height(26.dp))

      if (errorMessage != null) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = SoftRedSurface,
          border = BorderStroke(1.dp, SoftRedBorder),
          modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
        ) {
          Text(
            text = errorMessage ?: "",
            color = SoftRedDark,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(12.dp),
          )
        }
        Spacer(Modifier.height(12.dp))
      }

      Button(
        onClick = {
          errorMessage = null
          isLoading = true
          onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
              isLoading = false
              onAuthSuccess()
            },
            onAuthError = { msg ->
              isLoading = false
              errorMessage = msg
            },
            scope = scope,
            onAuthCancelled = { isLoading = false },
          )
        },
        enabled = !isLoading,
        colors = ButtonDefaults.buttonColors(
          containerColor = SoftGreenPrimary,
          contentColor = CleanWhite,
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .widthIn(max = 460.dp)
          .fillMaxWidth()
          .height(56.dp)
          .testTag("google_sign_in_button"),
      ) {
        if (isLoading) {
          CircularProgressIndicator(
            modifier = Modifier.size(22.dp),
            strokeWidth = 2.5.dp,
            color = CleanWhite,
          )
        } else {
          Icon(
            imageVector = Icons.Filled.Login,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
          )
          Spacer(Modifier.size(10.dp))
          Text(
            text = biText(language, "গুগল অ্যাকাউন্ট দিয়ে প্রবেশ করুন", "Sign in with Google"),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
        }
      }

      Spacer(Modifier.height(12.dp))
      OutlinedButton(
        onClick = onOpenStudentPortal,
        border = BorderStroke(1.5.dp, SoftBlueBorder),
        colors = ButtonDefaults.outlinedButtonColors(
          containerColor = SoftBlueSurface.copy(alpha = 0.75f),
          contentColor = SoftBlueDark,
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .widthIn(max = 460.dp)
          .fillMaxWidth()
          .height(52.dp)
          .testTag("student_portal_button"),
      ) {
        Icon(
          imageVector = Icons.Filled.Visibility,
          contentDescription = null,
          tint = SoftBluePrimary,
          modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.size(10.dp))
        Text(
          text = biText(
            language,
            "শিক্ষার্থী ও অভিভাবক পোর্টাল (শুধু দেখার জন্য)",
            "Student & Guardian Portal (Read-Only)",
          ),
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          color = SoftBlueDark,
        )
      }

      Spacer(Modifier.height(14.dp))
      Text(
        text = biText(
          language,
          SchoolConstants.SCHOOL_LOCATION_BN,
          SchoolConstants.SCHOOL_LOCATION_EN,
        ),
        style = MaterialTheme.typography.bodySmall,
        color = InkSecondary,
      )
      Spacer(Modifier.height(12.dp))
    }
  }
}

@Composable
private fun AuthFeatureRow(
  icon: ImageVector,
  label: String,
  chipBg: Color,
  iconTint: Color,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Box(
      modifier = Modifier
        .size(36.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(chipBg),
      contentAlignment = Alignment.Center,
    ) {
      Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
    }
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = InkPrimary,
    )
  }
}

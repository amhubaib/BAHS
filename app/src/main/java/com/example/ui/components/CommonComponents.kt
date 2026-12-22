package com.example.ui.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppLanguage
import com.example.core.SchoolConstants
import com.example.core.biText
import com.example.core.formatClassName
import com.example.core.formatSectionShort
import com.example.ui.theme.AcademicNavy
import com.example.ui.theme.CrestGold
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.HeaderMintStart
import com.example.ui.theme.HeaderSkyEnd
import com.example.ui.theme.HeaderWhiteMid
import com.example.ui.theme.InfoIndigo
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.SoftBlueBorder
import com.example.ui.theme.SoftBlueDark
import com.example.ui.theme.SoftBlueSurface
import com.example.ui.theme.SoftGreenLight
import com.example.ui.theme.SoftGreenPrimary
import com.example.ui.theme.SoftRedBorder
import com.example.ui.theme.SoftYellowBorder
import com.example.ui.theme.SuccessEmerald

@Composable
fun SchoolBrandHeader(
  language: AppLanguage,
  title: String,
  subtitle: String,
  onToggleLanguage: () -> Unit,
  onBack: (() -> Unit)? = null,
  showCrest: Boolean = true,
) {
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .background(
        Brush.linearGradient(
          colors = listOf(HeaderMintStart, HeaderWhiteMid, HeaderSkyEnd)
        )
      )
      .statusBarsPadding()
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (onBack != null) {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("header_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = biText(language, "ফিরে যান", "Back"),
              tint = InkPrimary,
            )
          }
        } else if (showCrest) {
          Image(
            painter = painterResource(R.drawable.bahs_crest_round),
            contentDescription = SchoolConstants.SCHOOL_NAME_EN,
            contentScale = ContentScale.Crop,
            modifier = Modifier
              .padding(start = 4.dp, end = 12.dp)
              .size(48.dp)
              .clip(CircleShape),
          )
        }

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = InkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = SoftBlueDark,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        LanguageToggleChip(language = language, onToggle = onToggleLanguage)
      }

      // Soft 4-color pastel accent ribbon (light green, light blue, light yellow, light red)
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(3.dp)
          .background(
            Brush.horizontalGradient(
              colors = listOf(SoftGreenLight, SoftBlueBorder, SoftYellowBorder, SoftRedBorder)
            )
          )
      )
    }
  }
}

@Composable
fun LanguageToggleChip(
  language: AppLanguage,
  onToggle: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onToggle,
    shape = RoundedCornerShape(24.dp),
    color = SoftBlueSurface.copy(alpha = 0.85f),
    border = BorderStroke(1.dp, SoftBlueBorder),
    modifier = modifier.testTag("language_toggle_button"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = Icons.Filled.Language,
        contentDescription = biText(language, "ভাষা পরিবর্তন", "Switch language"),
        tint = SoftGreenPrimary,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = if (language == AppLanguage.BN) "বাং | EN" else "EN | বাং",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = InkPrimary,
      )
    }
  }
}

@Composable
fun KpiStatCard(
  label: String,
  value: String,
  icon: ImageVector,
  accentColor: Color,
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
) {
  Surface(
    modifier = modifier.then(
      if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    ),
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 2.dp,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Box(
          modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(accentColor.copy(alpha = 0.14f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = label,
            tint = accentColor,
            modifier = Modifier.size(20.dp),
          )
        }
        Text(
          text = value,
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun ClassSectionFilterBar(
  language: AppLanguage,
  selectedClass: Int?,
  onSelectClass: (Int?) -> Unit,
  selectedSection: String?,
  onSelectSection: (String?) -> Unit,
  allowAll: Boolean = true,
) {
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    LazyRow(
      contentPadding = PaddingValues(horizontal = 16.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (allowAll) {
        item {
          FilterChip(
            selected = selectedClass == null,
            onClick = { onSelectClass(null) },
            label = { Text(biText(language, "সব শ্রেণি", "All Classes")) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = AcademicNavy,
              selectedLabelColor = Color.White,
            ),
            modifier = Modifier.testTag("filter_class_all"),
          )
        }
      }
      items(SchoolConstants.CLASSES) { cls ->
        FilterChip(
          selected = selectedClass == cls,
          onClick = { onSelectClass(cls) },
          label = { Text(formatClassName(language, cls)) },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = AcademicNavy,
            selectedLabelColor = Color.White,
          ),
          modifier = Modifier.testTag("filter_class_$cls"),
        )
      }
    }

    LazyRow(
      contentPadding = PaddingValues(horizontal = 16.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (allowAll) {
        item {
          FilterChip(
            selected = selectedSection == null,
            onClick = { onSelectSection(null) },
            label = { Text(biText(language, "সব শাখা", "All Sections")) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = CrimsonRed,
              selectedLabelColor = Color.White,
            ),
          )
        }
      }
      items(SchoolConstants.SECTIONS) { sec ->
        FilterChip(
          selected = selectedSection == sec,
          onClick = { onSelectSection(sec) },
          label = { Text(formatSectionShort(language, sec)) },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = if (sec == "A") InfoIndigo else CrimsonRed,
            selectedLabelColor = Color.White,
          ),
          modifier = Modifier.testTag("filter_section_$sec"),
        )
      }
    }
  }
}

@Composable
fun SectionPillBadge(
  language: AppLanguage,
  section: String,
) {
  val bg = if (section.equals("A", true)) InfoIndigo.copy(alpha = 0.14f) else CrimsonRed.copy(alpha = 0.14f)
  val fg = if (section.equals("A", true)) InfoIndigo else CrimsonRed
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = bg,
  ) {
    Text(
      text = formatSectionShort(language, section),
      style = MaterialTheme.typography.labelSmall,
      color = fg,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun StatusPill(
  text: String,
  positive: Boolean,
) {
  val color = if (positive) SuccessEmerald else CrimsonRed
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = color.copy(alpha = 0.14f),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = if (positive) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
        contentDescription = null,
        tint = color,
        modifier = Modifier.size(13.dp),
      )
      Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = color,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}

@Composable
fun EmptyStateCard(
  title: String,
  message: String,
  icon: ImageVector = Icons.Outlined.Inbox,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier
      .fillMaxWidth()
      .padding(16.dp),
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
  ) {
    Column(
      modifier = Modifier.padding(28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier = Modifier
          .size(56.dp)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(28.dp),
        )
      }
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
      )
      Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
fun LoadingStateBox(label: String) {
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .padding(40.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      CircularProgressIndicator(color = AcademicNavy)
      Spacer(Modifier.height(12.dp))
      Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}

@Composable
fun ErrorStateCard(message: String) {
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .padding(16.dp),
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.errorContainer,
  ) {
    Row(
      modifier = Modifier.padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
      Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onErrorContainer,
      )
    }
  }
}

@Composable
fun ExportActionBar(
  language: AppLanguage,
  onDownloadPdf: () -> Unit,
  modifier: Modifier = Modifier,
  pdfLabelBn: String = "PDF ডাউনলোড",
  pdfLabelEn: String = "Download PDF",
  onExportCsv: (() -> Unit)? = null,
) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 6.dp),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    androidx.compose.material3.FilledTonalButton(
      onClick = onDownloadPdf,
      shape = RoundedCornerShape(14.dp),
      colors = androidx.compose.material3.ButtonDefaults.filledTonalButtonColors(
        containerColor = AcademicNavy.copy(alpha = 0.12f),
        contentColor = AcademicNavy,
      ),
      modifier = Modifier
        .weight(1f)
        .testTag("download_pdf_button"),
    ) {
      Icon(
        imageVector = Icons.Filled.PictureAsPdf,
        contentDescription = biText(language, pdfLabelBn, pdfLabelEn),
        tint = CrimsonRed,
        modifier = Modifier.size(18.dp),
      )
      Spacer(Modifier.width(8.dp))
      Text(
        text = biText(language, pdfLabelBn, pdfLabelEn),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        fontWeight = FontWeight.SemiBold,
      )
    }
    if (onExportCsv != null) {
      androidx.compose.material3.OutlinedButton(
        onClick = onExportCsv,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, AcademicNavy.copy(alpha = 0.4f)),
        modifier = Modifier.testTag("export_csv_button"),
      ) {
        Icon(
          imageVector = Icons.Filled.TableView,
          contentDescription = biText(language, "CSV এক্সপোর্ট", "Export CSV"),
          tint = AcademicNavy,
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
          text = "CSV",
          color = AcademicNavy,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }
  }
}


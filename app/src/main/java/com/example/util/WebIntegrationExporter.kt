package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.R
import com.example.core.SchoolConstants
import com.example.data.model.PublicAdmission
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

/**
 * Generates ready-to-deploy web integration code and PDF setup guides
 * so the bahslc.edu.bd webmaster can connect the live website simultaneously
 * with the BAHS ERP Android app using the same Firestore database.
 */
object WebIntegrationExporter {

  fun buildWebWidgetHtml(context: Context): String {
    val dbId = context.getString(R.string.firestore_database_id)
    return """<!DOCTYPE html>
<html lang="bn">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Barahatia Adarsha High School — Live ERP Portal</title>
  <style>
    :root { --navy: #0F2B5C; --crimson: #C8102E; --gold: #D4AF37; --bg: #F5F7FA; }
    body { font-family: system-ui, -apple-system, sans-serif; margin: 0; background: var(--bg); color: #182235; }
    header { background: var(--navy); color: #fff; padding: 20px; border-bottom: 4px solid var(--gold); }
    header h1 { margin: 0; font-size: 20px; }
    header p { margin: 4px 0 0; color: var(--gold); font-size: 13px; }
    main { max-width: 960px; margin: 20px auto; padding: 0 16px; display: grid; gap: 18px; }
    .card { background: #fff; border: 1px solid #d9e0ec; border-radius: 14px; padding: 16px; }
    .card h2 { margin: 0 0 12px; font-size: 17px; color: var(--navy); border-bottom: 1px solid #edf0f5; padding-bottom: 8px; }
    .item { padding: 10px 0; border-bottom: 1px solid #f0f2f7; }
    .item:last-child { border-bottom: none; }
    .badge { display: inline-block; padding: 2px 8px; border-radius: 8px; font-size: 11px; font-weight: 700; background: #e8eef8; color: var(--navy); margin-right: 6px; }
    .badge-high { background: #fde8ec; color: var(--crimson); }
    input, select, textarea, button { font: inherit; padding: 9px 11px; border-radius: 8px; border: 1px solid #cbd5e1; width: 100%; box-sizing: border-box; margin-bottom: 8px; }
    button { background: var(--navy); color: #fff; border: none; font-weight: 600; cursor: pointer; }
    button:hover { opacity: 0.92; }
    .grid-2 { display: grid; grid-template-columns: repeat(auto-fit, minmax(220px, 1fr)); gap: 10px; }
    .muted { color: #55637a; font-size: 13px; }
  </style>
</head>
<body>
  <header>
    <h1>Barahatia Adarsha High School (বড়হাতিয়া আদর্শ উচ্চ বিদ্যালয়)</h1>
    <p>ESTD. 1973 • EIIN: ${SchoolConstants.SCHOOL_EIIN} • MPO: ${SchoolConstants.SCHOOL_MPO} • bahslc.edu.bd Live Sync</p>
  </header>

  <main>
    <section class="card">
      <h2>📢 Live Notice Board (নোটিশ বোর্ড)</h2>
      <div id="notices-list" class="muted">Loading notices...</div>
    </section>

    <section class="card">
      <h2>🎓 Exam Result Lookup (ফলাফল অনুসন্ধান)</h2>
      <div class="grid-2">
        <input id="result-code" placeholder="Student Code or Roll (e.g., BAHS-2026-9A-01 or 1)" />
        <button id="result-search-btn" type="button">Search Result</button>
      </div>
      <div id="results-box" class="muted">Enter student code or roll number to search published results.</div>
    </section>

    <section class="card">
      <h2>📅 Academic Calendar (একাডেমিক ক্যালেন্ডার)</h2>
      <div id="calendar-list" class="muted">Loading calendar events...</div>
    </section>

    <section class="card">
      <h2>🗓️ Class Routine (ক্লাস রুটিন)</h2>
      <div class="grid-2">
        <select id="routine-class">
          <option value="6">Class 6</option>
          <option value="7">Class 7</option>
          <option value="8">Class 8</option>
          <option value="9" selected>Class 9</option>
          <option value="10">Class 10</option>
        </select>
        <select id="routine-section">
          <option value="A">Section A — Boys (ক শাখা: ছেলে)</option>
          <option value="B">Section B — Girls (খ শাখা: মেয়ে)</option>
        </select>
      </div>
      <div id="routine-list" class="muted">Loading class routine...</div>
    </section>

    <section class="card">
      <h2>👨‍🏫 Faculty Directory (শিক্ষক মণ্ডলী)</h2>
      <div id="teachers-list" class="muted">Loading faculty directory...</div>
    </section>

    <section class="card">
      <h2>💰 Official Fee Structure (বেতন ও ফি তালিকা)</h2>
      <div id="fees-list" class="muted">Loading official fee chart...</div>
    </section>

    <section class="card">
      <h2>🔎 Check Admission Status (ভর্তি আবেদনের অবস্থা)</h2>
      <div class="grid-2">
        <input id="track-code-input" placeholder="Enter Tracking Code (e.g., BAHS7K2M9X)" />
        <button id="track-search-btn" type="button">Check Status</button>
      </div>
      <div id="track-result" class="muted">Enter the tracking code shown after submitting your online admission form.</div>
    </section>

    <section class="card">
      <h2>📝 Online Admission Form (অনলাইন ভর্তি আবেদন)</h2>
      <form id="admission-form">
        <div class="grid-2">
          <input id="adm-name-bn" required placeholder="শিক্ষার্থীর নাম (বাংলা)" />
          <input id="adm-name-en" required placeholder="Student Name (English)" />
          <select id="adm-gender"><option value="BOY">ক শাখা (ছেলে) / Boys</option><option value="GIRL">খ শাখা (মেয়ে) / Girls</option></select>
          <select id="adm-class">
            <option value="6">Class 6</option><option value="7">Class 7</option>
            <option value="8">Class 8</option><option value="9">Class 9 (বিভাগ নির্বাচন করুন)</option><option value="10">Class 10 (বিভাগ নির্বাচন করুন)</option>
          </select>
          <select id="adm-group">
            <option value="GENERAL">General (Class 6–8)</option><option value="SCIENCE">Science (বিজ্ঞান)</option>
            <option value="ARTS">Arts (মানবিক)</option><option value="COMMERCE">Commerce (ব্যবসায় শিক্ষা)</option>
          </select>
          <input id="adm-blood" value="O+" placeholder="Blood Group" />
          <input id="adm-parent" required placeholder="Father / Guardian Name" />
          <input id="adm-mother" placeholder="Mother's Name (মাতার নাম - ঐচ্ছিক)" />
          <input id="adm-dob" placeholder="Date of Birth YYYY-MM-DD (ঐচ্ছিক)" />
          <input id="adm-phone" required placeholder="Parent Mobile Number" />
        </div>
        <input id="adm-address" placeholder="Address (ঠিকানা - ঐচ্ছিক)" />
        <input id="adm-school" placeholder="Previous School (পূর্ববর্তী বিদ্যালয় - ঐচ্ছিক)" />
        <button type="submit">Submit Online Admission</button>
        <div id="adm-status" class="muted"></div>
      </form>
    </section>
  </main>

  <script type="module">
    import { initializeApp } from "https://www.gstatic.com/firebasejs/11.0.1/firebase-app.js";
    import {
      getFirestore, collection, doc, onSnapshot, addDoc, getDoc, getDocs, serverTimestamp
    } from "https://www.gstatic.com/firebasejs/11.0.1/firebase-firestore.js";

    // TODO: Paste your Firebase Web App config from Firebase Console -> Project Settings -> Add Web App
    // Project ID: bahs-3ee71
    const firebaseConfig = {
      apiKey: "YOUR_WEB_API_KEY",
      authDomain: "bahs-3ee71.firebaseapp.com",
      projectId: "bahs-3ee71",
      appId: "YOUR_WEB_APP_ID"
    };
    const DATABASE_ID = "$dbId";

    const app = initializeApp(firebaseConfig);
    const db = getFirestore(app, DATABASE_ID);

    const el = (tag, text, cls) => {
      const node = document.createElement(tag);
      if (text !== undefined) node.textContent = text;
      if (cls) node.className = cls;
      return node;
    };

    const generateTrackingCode = () => {
      const chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
      const rand = new Uint32Array(6);
      crypto.getRandomValues(rand);
      let code = "BAHS";
      for (let i = 0; i < 6; i++) code += chars[rand[i] % chars.length];
      return code;
    };

    // 1. Live Notices
    onSnapshot(collection(db, "publicNotices"), (snap) => {
      const box = document.getElementById("notices-list");
      box.textContent = "";
      if (snap.empty) { box.textContent = "No notices published yet."; return; }
      snap.forEach((docSnap) => {
        const d = docSnap.data();
        const wrap = el("div", "", "item");
        const b = el("span", d.category || "GENERAL", d.priority === "HIGH" ? "badge badge-high" : "badge");
        wrap.appendChild(b);
        wrap.appendChild(el("strong", (d.titleBn || d.titleEn || "") + " "));
        wrap.appendChild(el("div", d.bodyBn || d.bodyEn || "", "muted"));
        box.appendChild(wrap);
      });
    });

    // 2. Live Calendar
    onSnapshot(collection(db, "publicCalendar"), (snap) => {
      const box = document.getElementById("calendar-list");
      box.textContent = "";
      const items = snap.docs.map(d => d.data()).sort((a, b) => (a.dateKey || "").localeCompare(b.dateKey || ""));
      if (!items.length) { box.textContent = "No calendar events published yet."; return; }
      items.forEach((d) => {
        const wrap = el("div", "", "item");
        wrap.appendChild(el("span", d.dateKey || "", "badge"));
        wrap.appendChild(el("strong", (d.titleBn || d.titleEn || "")));
        if (d.details) wrap.appendChild(el("div", d.details, "muted"));
        box.appendChild(wrap);
      });
    });

    // 3. Live Class Routine
    let allRoutines = [];
    const renderRoutine = () => {
      const cls = Number(document.getElementById("routine-class").value);
      const sec = document.getElementById("routine-section").value;
      const box = document.getElementById("routine-list");
      box.textContent = "";
      const filtered = allRoutines
        .filter(r => Number(r.classLevel) === cls && r.section === sec)
        .sort((a, b) => (a.dayOfWeek || "").localeCompare(b.dayOfWeek || "") || (a.periodNumber - b.periodNumber));
      if (!filtered.length) { box.textContent = "No routine periods published for this class/section."; return; }
      filtered.forEach((r) => {
        const wrap = el("div", "", "item");
        wrap.appendChild(el("span", `${'$'}{r.dayOfWeek} P${'$'}{r.periodNumber}`, "badge"));
        const teacher = r.substituted && r.substituteTeacher ? r.substituteTeacher + " (Sub)" : r.teacherName;
        wrap.appendChild(el("strong", `${'$'}{r.subjectName} — ${'$'}{r.timeSlot}`));
        wrap.appendChild(el("div", `${'$'}{teacher || ""} • Room ${'$'}{r.roomNumber || "-"}`, "muted"));
        box.appendChild(wrap);
      });
    };
    document.getElementById("routine-class").addEventListener("change", renderRoutine);
    document.getElementById("routine-section").addEventListener("change", renderRoutine);
    onSnapshot(collection(db, "publicRoutines"), (snap) => {
      allRoutines = snap.docs.map(d => d.data());
      renderRoutine();
    });

    // 4. Published Results Lookup
    document.getElementById("result-search-btn").addEventListener("click", async () => {
      const q = document.getElementById("result-code").value.trim().toLowerCase();
      const box = document.getElementById("results-box");
      box.textContent = "Searching...";
      const snap = await getDocs(collection(db, "publicResults"));
      const matches = snap.docs.map(d => d.data()).filter(r =>
        !q || (r.studentCode || "").toLowerCase() === q || String(r.rollNumber) === q || (r.studentName || "").toLowerCase().includes(q)
      );
      box.textContent = "";
      if (!matches.length) { box.textContent = "No published result found for that code/roll."; return; }
      matches.slice(0, 20).forEach((r) => {
        const wrap = el("div", "", "item");
        wrap.appendChild(el("span", r.passedAll ? "PASS" : "FAIL", r.passedAll ? "badge" : "badge badge-high"));
        wrap.appendChild(el("strong", `${'$'}{r.studentName} (${'$'}{r.studentCode})`));
        wrap.appendChild(el("div", `Class ${'$'}{r.classLevel}-${'$'}{r.section} Roll ${'$'}{r.rollNumber} • ${'$'}{r.examTerm} ${'$'}{r.academicYear} • GPA ${'$'}{Number(r.gpa).toFixed(2)} (${'$'}{r.overallGrade}) • ${'$'}{r.totalObtained}/${'$'}{r.totalPossible}`, "muted"));
        box.appendChild(wrap);
      });
    });

    // 5. Public Teacher & Staff Directory (full profile details requested by school)
    const isSafeBase64 = (s) => typeof s === "string" && s.length > 0 && s.length <= 40000 && /^[A-Za-z0-9+/=\r\n]+$/.test(s);
    onSnapshot(collection(db, "publicTeachers"), (snap) => {
      const box = document.getElementById("teachers-list");
      box.textContent = "";
      if (snap.empty) { box.textContent = "No faculty or staff entries published yet."; return; }
      snap.forEach((docSnap) => {
        const t = docSnap.data();
        const wrap = el("div", "", "item");
        wrap.style.display = "flex";
        wrap.style.gap = "12px";
        wrap.style.alignItems = "center";
        if (isSafeBase64(t.photoBase64)) {
          const img = document.createElement("img");
          img.src = "data:image/jpeg;base64," + t.photoBase64;
          img.alt = t.nameEn || t.nameBn || "Staff Photo";
          img.style.width = "52px";
          img.style.height = "52px";
          img.style.borderRadius = "50%";
          img.style.objectFit = "cover";
          img.style.flexShrink = "0";
          wrap.appendChild(img);
        }
        const info = el("div", "");
        info.appendChild(el("span", t.staffType === "STAFF" ? "STAFF" : "TEACHER", "badge"));
        if (t.assignedClass > 0) {
          info.appendChild(el("span", `Class ${'$'}{t.assignedClass}-${'$'}{t.assignedSection}`, "badge"));
        }
        info.appendChild(el("strong", (t.nameBn || t.nameEn || "") + " "));
        const metaParts = [t.designation, t.qualification ? `Qual: ${'$'}{t.qualification}` : "", t.subjects ? `Subjects: ${'$'}{t.subjects}` : "", t.phone ? `Mobile: ${'$'}{t.phone}` : ""].filter(Boolean);
        info.appendChild(el("div", metaParts.join(" • "), "muted"));
        wrap.appendChild(info);
        box.appendChild(wrap);
      });
    });

    // 6. Public Official Fee Structure (Classes 6–10)
    onSnapshot(collection(db, "publicFees"), (snap) => {
      const box = document.getElementById("fees-list");
      box.textContent = "";
      const items = snap.docs.map(d => d.data()).sort((a, b) => Number(a.classLevel) - Number(b.classLevel));
      if (!items.length) { box.textContent = "Fee schedule not published yet."; return; }
      items.forEach((f) => {
        const wrap = el("div", "", "item");
        wrap.appendChild(el("span", `Class ${'$'}{f.classLevel}`, "badge"));
        wrap.appendChild(el("strong", `Tuition: BDT ${'$'}{f.tuitionFee}/mo • Admission: BDT ${'$'}{f.admissionFee}`));
        wrap.appendChild(el("div", `Exam: BDT ${'$'}{f.examFee} • Session: BDT ${'$'}{f.sessionFee} • Sports: BDT ${'$'}{f.sportsFee}${'$'}{f.note ? " • " + f.note : ""}`, "muted"));
        box.appendChild(wrap);
      });
    });

    // 7. Two-Way Admission Status Check (exact get-only, zero list)
    document.getElementById("track-search-btn").addEventListener("click", async () => {
      const raw = document.getElementById("track-code-input").value.trim().toUpperCase().replace(/[^A-Z0-9_-]/g, "");
      const box = document.getElementById("track-result");
      if (raw.length < 4) { box.textContent = "Please enter a valid tracking code."; return; }
      box.textContent = "Checking status...";
      try {
        const snap = await getDoc(doc(db, "publicAdmissionStatus", raw));
        box.textContent = "";
        if (!snap.exists()) {
          box.textContent = "No admission status record found for code " + raw + ". Pending applications appear once reviewed by the school office.";
          return;
        }
        const s = snap.data();
        const wrap = el("div", "", "item");
        wrap.appendChild(el("span", s.status || "PENDING", s.status === "REJECTED" ? "badge badge-high" : "badge"));
        wrap.appendChild(el("strong", `${'$'}{s.applicantName} (${'$'}{s.trackingCode})`));
        wrap.appendChild(el("div", `Class ${'$'}{s.targetClass} (${'$'}{s.groupName}) • ${'$'}{s.remarks || "Reviewed by school office"}`, "muted"));
        box.appendChild(wrap);
      } catch (err) {
        box.textContent = "Unable to check status right now: " + err.message;
      }
    });

    // 8. Online Admission Form (generates unique trackingCode, create-only inbox)
    document.getElementById("admission-form").addEventListener("submit", async (e) => {
      e.preventDefault();
      const status = document.getElementById("adm-status");
      status.textContent = "Submitting...";
      const trackingCode = generateTrackingCode();
      try {
        await addDoc(collection(db, "publicAdmissions"), {
          applicantNameBn: document.getElementById("adm-name-bn").value.trim(),
          applicantNameEn: document.getElementById("adm-name-en").value.trim(),
          gender: document.getElementById("adm-gender").value,
          targetClass: Number(document.getElementById("adm-class").value),
          groupName: document.getElementById("adm-group").value,
          parentName: document.getElementById("adm-parent").value.trim(),
          motherName: document.getElementById("adm-mother").value.trim(),
          dateOfBirth: document.getElementById("adm-dob").value.trim(),
          parentPhone: document.getElementById("adm-phone").value.trim(),
          address: document.getElementById("adm-address").value.trim(),
          bloodGroup: document.getElementById("adm-blood").value.trim() || "O+",
          previousSchool: document.getElementById("adm-school").value.trim(),
          status: "PENDING",
          sourceSite: "bahslc.edu.bd",
          trackingCode,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp()
        });
        status.textContent = "Application submitted! Save your Tracking Code: " + trackingCode + " (Check status in the app or above after office review).";
        e.target.reset();
      } catch (err) {
        status.textContent = "Submission failed: " + err.message;
      }
    });
  </script>
</body>
</html>
"""
  }

  fun exportWebWidgetHtml(context: Context): Result<String> = runCatching {
    val html = buildWebWidgetHtml(context)
    val fileName = "BAHS_Web_Sync_Widget.html"
    val cacheDir = File(context.cacheDir, "exports").apply { mkdirs() }
    val cacheFile = File(cacheDir, fileName)
    FileOutputStream(cacheFile).use { it.write(html.toByteArray(Charsets.UTF_8)) }

    val savedPath = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val values = ContentValues().apply {
        put(MediaStore.Downloads.DISPLAY_NAME, fileName)
        put(MediaStore.Downloads.MIME_TYPE, "text/html")
        put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/BAHS_ERP")
        put(MediaStore.Downloads.IS_PENDING, 1)
      }
      val resolver = context.contentResolver
      val itemUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
      if (itemUri != null) {
        resolver.openOutputStream(itemUri)?.use { out: OutputStream ->
          cacheFile.inputStream().use { it.copyTo(out) }
        }
        values.clear()
        values.put(MediaStore.Downloads.IS_PENDING, 0)
        resolver.update(itemUri, values, null, null)
        "Downloads/BAHS_ERP/$fileName"
      } else fileName
    } else fileName

    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", cacheFile)
    val share = Intent(Intent.ACTION_SEND).apply {
      type = "text/html"
      putExtra(Intent.EXTRA_STREAM, uri)
      putExtra(Intent.EXTRA_SUBJECT, "bahslc.edu.bd Live Sync Widget")
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(share, "Share Web Integration HTML").apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    })
    savedPath
  }

  fun exportWebSyncGuidePdf(context: Context): Result<String> {
    val dbId = context.getString(R.string.firestore_database_id)
    val rows = listOf(
      listOf("1", "Register Web App", "Firebase Console -> Project bahs-3ee71 -> Add Web App to get apiKey & appId."),
      listOf("2", "Set Database ID", "Use getFirestore(app, \"$dbId\") in web code."),
      listOf("3", "Upload HTML Widget", "Upload BAHS_Web_Sync_Widget.html to bahslc.edu.bd (or embed in your CMS page)."),
      listOf("4", "Authorized Domain", "Add bahslc.edu.bd in Firebase Auth -> Settings -> Authorized domains."),
      listOf("5", "Live Sync Bridge", "Use BAHS ERP -> Website & Sync tab to publish Notices, Calendar, Routine & Results."),
      listOf("6", "Online Admissions", "Website submissions enter /publicAdmissions (create-only, zero PII leak)."),
      listOf("7", "App Links (Optional)", "Host /.well-known/assetlinks.json on bahslc.edu.bd for verified app opening."),
      listOf("8", "Privacy Guarantee", "Student phones, addresses, fee ledgers & payroll stay strictly private in app."),
    )
    return ExtendedPdfExporter.exportTablePdf(
      context = context,
      title = "Website Sync Setup Guide",
      subtitle = "Connecting bahslc.edu.bd with BAHS ERP (EIIN: ${SchoolConstants.SCHOOL_EIIN})",
      fileName = "BAHS_Website_Sync_Guide.pdf",
      columns = listOf("Step" to 0.6f, "Task" to 1.8f, "Instructions" to 4.6f),
      rows = rows,
      summaryLine = "Project: bahs-3ee71  |  Website: https://bahslc.edu.bd  |  MPO: ${SchoolConstants.SCHOOL_MPO}",
      landscape = true,
    )
  }

  fun exportWebAdmissionsPdf(context: Context, list: List<PublicAdmission>): Result<String> =
    ExtendedPdfExporter.exportTablePdf(
      context = context,
      title = "Website Online Admissions Inbox",
      subtitle = "Submitted via bahslc.edu.bd",
      fileName = "BAHS_Web_Admissions.pdf",
      columns = listOf(
        "Applicant" to 2.2f,
        "Class" to 0.7f,
        "Gender" to 0.9f,
        "Group" to 1f,
        "Parent Phone" to 1.5f,
        "Prev. School" to 1.8f,
        "Status" to 1f,
      ),
      rows = list.map {
        listOf(
          it.applicantNameEn.ifBlank { it.applicantNameBn },
          it.targetClass.toString(),
          it.gender,
          it.groupName,
          it.parentPhone,
          it.previousSchool,
          it.status,
        )
      },
      summaryLine = "Total: ${list.size}  |  Pending: ${list.count { it.status == "PENDING" }}  |  Approved: ${list.count { it.status == "APPROVED" }}",
    )
}

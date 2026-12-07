package com.example

import org.json.JSONObject

/**
 * Scrapes student profile details (Name, Roll Number, Course, Department)
 * from MasterSoft ERP DOM without modifying the attendance parser.
 */
object ProfileScraper {

  /**
   * Lightweight check on the currently loaded ERP page to identify the logged-in
   * student's Roll Number and Name from headers, welcome banners, or summary labels.
   */
  const val EXTRACT_QUICK_IDENTITY_JS = """
(function() {
  try {
    function clean(val) {
      if (!val) return '';
      return String(val).replace(/\s+/g, ' ').trim();
    }
    function isValidValue(val) {
      if (!val) return false;
      var low = val.replace(/[\s:*\-]+$/g, '').toLowerCase();
      if (!low) return false;
      if (low === 'null' || low === 'undefined' || low === 'n/a' || low === 'na' || low === '-' || low === '--' || low === 'not available') return false;
      if (low.indexOf('select') === 0 || low.indexOf('--select') !== -1 || low.indexOf('-- select') !== -1 || low.indexOf('please select') !== -1 || low.indexOf('choose') === 0) return false;
      if (
        low === 'name' || low === 'student name' || low === 'full name' ||
        low === 'roll no' || low === 'roll no.' || low === 'roll number' ||
        low === 'degree' || low === 'degree name' || low === 'course' || low === 'course name' ||
        low === 'branch' || low === 'branch name' || low === 'department' || low === 'department name' ||
        low === 'program' || low === 'programme' || low === 'specialization' || low === 'stream'
      ) return false;
      return val.length > 0;
    }

    var name = '';
    var rollNumber = '';

    var rollSelectors = [
      '[id*="lblRoll"]', '[id*="lblUnivRoll"]', '[id*="lblRegNo"]',
      '[id*="lblRegistration"]', '[id*="lblEnroll"]', '[id*="lblEnrol"]',
      '[id*="lblPRN"]', '[id*="lblStudentCode"]', '[id*="lblAdmNo"]',
      'input[id*="txtRoll"]', 'input[id*="txtRegNo"]'
    ];
    for (var i = 0; i < rollSelectors.length && !rollNumber; i++) {
      var el = document.querySelector(rollSelectors[i]);
      if (el) {
        var candidate = clean(el.tagName === 'INPUT' ? el.value : (el.innerText || el.textContent));
        if (isValidValue(candidate) && candidate.length <= 40) {
          rollNumber = candidate;
        }
      }
    }

    var nameSelectors = [
      '[id*="lblStudentName"]', '[id*="lblStudName"]', '[id*="lblCandidateName"]',
      '[id*="lblFullName"]', '[id*="lblUserName"]', '[id*="lblName"]',
      'input[id*="txtStudentName"]', 'input[id*="txtStudName"]'
    ];
    for (var j = 0; j < nameSelectors.length && !name; j++) {
      var els = document.querySelectorAll(nameSelectors[j]);
      for (var k = 0; k < els.length; k++) {
        var el2 = els[k];
        var idLow = (el2.id || '').toLowerCase();
        if (idLow.indexOf('father') !== -1 || idLow.indexOf('mother') !== -1 ||
            idLow.indexOf('guardian') !== -1 || idLow.indexOf('course') !== -1 ||
            idLow.indexOf('branch') !== -1 || idLow.indexOf('dept') !== -1 ||
            idLow.indexOf('college') !== -1 || idLow.indexOf('institute') !== -1) {
          continue;
        }
        var candidate2 = clean(el2.tagName === 'INPUT' ? el2.value : (el2.innerText || el2.textContent));
        if (isValidValue(candidate2) && candidate2.length >= 2 && candidate2.length <= 80) {
          name = candidate2.replace(/^welcome[,:\s-]+/i, '').trim();
          break;
        }
      }
    }

    // Fallback: parse "Welcome, Name (Roll)" or "Welcome Name - Roll" header banners
    if (!rollNumber || !name) {
      var bannerEls = document.querySelectorAll('span, div, p, a, strong, b, h1, h2, h3, h4');
      for (var b = 0; b < bannerEls.length; b++) {
        var txt = clean(bannerEls[b].innerText || bannerEls[b].textContent);
        if (!txt || txt.length > 140) continue;
        var m = txt.match(/^welcome\s*[,:\-]?\s*([^(|\-]+?)\s*(?:[\(\[\-]\s*([A-Za-z0-9\/\-]{4,25})\s*[\)\]]?)?$/i);
        if (m) {
          if (!name && isValidValue(clean(m[1]))) name = clean(m[1]);
          if (!rollNumber && m[2] && isValidValue(clean(m[2]))) rollNumber = clean(m[2]);
          if (name && rollNumber) break;
        }
      }
    }

    return JSON.stringify({
      name: name,
      rollNumber: rollNumber,
      course: '',
      department: ''
    });
  } catch (e) {
    return JSON.stringify({ name: '', rollNumber: '', course: '', department: '' });
  }
})();
"""

  /**
   * Full DOM scraper for Student Name, Roll Number, Degree/Course, and Branch/Department.
   * Supports MasterSoft ASP.NET WebForms IDs (case-insensitive), horizontal & vertical table pairs,
   * colon-separated cells, definition lists, and label-field/text-node pairs.
   */
  const val SCRAPE_PROFILE_JS = """
(function() {
  try {
    function clean(val) {
      if (!val) return '';
      return String(val).replace(/\u00A0/g, ' ').replace(/\s+/g, ' ').trim();
    }
    function cleanLabel(val) {
      return clean(val).replace(/[\s:*\-]+$/g, '').toLowerCase();
    }
    function isValidValue(val) {
      if (!val) return false;
      var stripped = val.replace(/[\s:*\-]+$/g, '').trim();
      var low = stripped.toLowerCase();
      if (!low) return false;
      if (low === 'null' || low === 'undefined' || low === 'n/a' || low === 'na' || low === '-' || low === '--' || low === 'not available') return false;
      if (low.indexOf('select') === 0 || low.indexOf('--select') !== -1 || low.indexOf('-- select') !== -1 || low.indexOf('please select') !== -1 || low.indexOf('choose') === 0) return false;
      if (
        low === 'name' || low === 'student name' || low === 'full name' ||
        low === 'roll no' || low === 'roll no.' || low === 'roll number' ||
        low === 'degree' || low === 'degree name' || low === 'degree / course' ||
        low === 'course' || low === 'course name' || low === 'course / degree' ||
        low === 'branch' || low === 'branch name' || low === 'branch / department' ||
        low === 'department' || low === 'department name' || low === 'dept' ||
        low === 'program' || low === 'programme' || low === 'specialization' ||
        low === 'specialisation' || low === 'stream' || low === 'discipline'
      ) return false;
      return val.length > 0;
    }
    function readElementValue(el) {
      if (!el) return '';
      var tag = (el.tagName || '').toUpperCase();
      if (tag === 'SELECT') {
        var opt = el.options && el.selectedIndex >= 0 ? el.options[el.selectedIndex] : null;
        return clean(opt ? (opt.text || opt.value) : '');
      }
      if (tag === 'INPUT' || tag === 'TEXTAREA') {
        return clean(el.value);
      }
      var formChild = el.querySelector ? el.querySelector('input:not([type="hidden"]), select, textarea') : null;
      if (formChild) {
        var formVal = readElementValue(formChild);
        if (isValidValue(formVal)) return formVal;
      }
      var directText = clean(el.innerText || el.textContent);
      if (isValidValue(directText)) return directText;
      var childSpans = el.querySelectorAll ? el.querySelectorAll('span, b, strong, p') : [];
      for (var s = 0; s < childSpans.length; s++) {
        var spanText = clean(childSpans[s].innerText || childSpans[s].textContent);
        if (isValidValue(spanText)) return spanText;
      }
      return '';
    }
    function firstByIdSubstrings(substrings, excludeTerms) {
      var allWithId = document.querySelectorAll('[id]');
      var commonExcludes = ['title', 'caption', 'header', 'hdr', 'msg', 'err', 'validator', 'req'];
      for (var i = 0; i < substrings.length; i++) {
        var sub = substrings[i].toLowerCase();
        for (var j = 0; j < allWithId.length; j++) {
          var el = allWithId[j];
          var tag = (el.tagName || '').toUpperCase();
          var idLow = (el.id || '').toLowerCase();
          if (idLow.indexOf(sub) === -1) continue;
          if (tag === 'LABEL' || tag === 'TH' || tag === 'TR' || tag === 'TABLE') continue;
          var blocked = false;
          for (var ce = 0; ce < commonExcludes.length; ce++) {
            if (idLow.indexOf(commonExcludes[ce]) !== -1) { blocked = true; break; }
          }
          if (!blocked && excludeTerms) {
            for (var e = 0; e < excludeTerms.length; e++) {
              if (idLow.indexOf(excludeTerms[e]) !== -1) { blocked = true; break; }
            }
          }
          if (blocked) continue;
          // Avoid large layout wrapper divs that contain unrelated children
          if ((tag === 'DIV' || tag === 'TD' || tag === 'P' || tag === 'LI') && el.children && el.children.length > 2) {
            continue;
          }
          var val = readElementValue(el);
          if (val && val.indexOf(':') !== -1) {
            var colonIdx = val.indexOf(':');
            var prefix = cleanLabel(val.substring(0, colonIdx));
            if (prefix === 'degree' || prefix === 'branch' || prefix === 'course' || prefix === 'department' || prefix === 'name' || prefix === 'student name' || prefix === 'roll no' || prefix === 'roll number') {
              val = clean(val.substring(colonIdx + 1));
            }
          }
          if (isValidValue(val) && val.length <= 140) {
            return val;
          }
        }
      }
      return '';
    }

    var name = firstByIdSubstrings(
      [
        'lblstudentname', 'lblstudname', 'lblcandidatename', 'lblfullname',
        'txtstudentname', 'txtstudname', 'lblname', 'txtname'
      ],
      ['father', 'mother', 'guardian', 'course', 'degree', 'branch', 'dept', 'department', 'college', 'institute', 'bank', 'subject', 'faculty']
    );
    if (name) {
      name = name.replace(/^welcome[,:\s-]+/i, '').trim();
    }

    var rollNumber = firstByIdSubstrings(
      [
        'lblrollno', 'lblrollnumber', 'lblroll', 'lblunivroll', 'lblregno',
        'lblregistration', 'lblenroll', 'lblenrol', 'lblprn', 'lblstudentcode',
        'lbladmno', 'txtroll', 'txtregno', 'txtenroll'
      ],
      ['receipt', 'transaction']
    );

    var course = firstByIdSubstrings(
      [
        'lbldegreename', 'lbldegree', 'lblcoursename', 'lblcourse',
        'lblprogramname', 'lblprogram', 'lblprogramme', 'lblprogname',
        'txtdegreename', 'txtdegree', 'txtcoursename', 'txtcourse', 'txtprogram',
        'ddldegree', 'ddlcourse', 'ddlprogram', 'degreename', 'coursename', 'programname', 'degree'
      ],
      ['code', 'type', 'fee', 'duration', 'sem', 'year', 'college', 'institute', 'faculty', 'id', 'no']
    );

    var department = firstByIdSubstrings(
      [
        'lblbranchname', 'lblbranch', 'lbldepartmentname', 'lbldepartment',
        'lbldeptname', 'lbldept', 'lblstream', 'lbldiscipline', 'lblspecialization', 'lblspcl',
        'txtbranchname', 'txtbranch', 'txtdepartment', 'txtdept',
        'ddlbranch', 'ddldepartment', 'ddldept', 'branchname', 'departmentname', 'branch', 'department'
      ],
      ['code', 'fee', 'hod', 'faculty', 'id', 'no']
    );

    function matchLabelAndAssign(rawLabel, rawVal) {
      var label = cleanLabel(rawLabel);
      var val = clean(rawVal).replace(/^[:\-\s]+/, '').trim();
      if (!label || !isValidValue(val) || val.length > 140) return;

      if (!name && (
        label === 'student name' || label === 'name of student' || label === 'candidate name' ||
        label === 'full name' || label === 'name'
      )) {
        name = val.replace(/^welcome[,:\s-]+/i, '').trim();
      } else if (!rollNumber && (
        label === 'roll no' || label === 'roll no.' || label === 'roll number' ||
        label === 'university roll no' || label === 'univ roll no' || label === 'rollno' ||
        label === 'enrollment no' || label === 'enrollment no.' || label === 'enrolment no' ||
        label === 'registration no' || label === 'registration no.' || label === 'reg no' ||
        label === 'reg. no' || label === 'prn' || label === 'student id' || label === 'admission no'
      )) {
        rollNumber = val;
      } else if ((label === 'degree / branch' || label === 'degree/branch' || label === 'course / branch') && val.indexOf('/') !== -1) {
        var parts = val.split('/');
        if (!course && parts[0] && isValidValue(clean(parts[0]))) course = clean(parts[0]);
        if (!department && parts[1] && isValidValue(clean(parts.slice(1).join('/')))) department = clean(parts.slice(1).join('/'));
      } else if (!course && (
        label === 'degree' || label === 'degree name' || label === 'degree / course' ||
        label === 'degree / programme' || label === 'program / degree' || label === 'academic program' ||
        label === 'academic programme' || label === 'course' || label === 'course name' ||
        label === 'course / degree' || label === 'program' || label === 'programme' ||
        label === 'program name' || label === 'programme name' ||
        (label.indexOf('degree') !== -1 && label.indexOf('code') === -1 && label.indexOf('year') === -1 && label.indexOf('fee') === -1)
      )) {
        course = val;
      } else if (!department && (
        label === 'branch' || label === 'branch name' || label === 'branch / department' ||
        label === 'branch / stream' || label === 'branch / specialization' ||
        label === 'department' || label === 'department name' || label === 'department / branch' ||
        label === 'dept' || label === 'dept.' || label === 'dept name' ||
        label === 'stream' || label === 'specialization' || label === 'specialisation' ||
        label === 'discipline' ||
        (label.indexOf('branch') !== -1 && label.indexOf('code') === -1) ||
        (label.indexOf('department') !== -1 && label.indexOf('code') === -1 && label.indexOf('hod') === -1)
      )) {
        department = val;
      }
    }

    function tryInlineColonPair(text) {
      if (!text || text.indexOf(':') === -1) return;
      var idx = text.indexOf(':');
      var lbl = text.substring(0, idx);
      var val = text.substring(idx + 1);
      if (lbl && val && lbl.length <= 45) {
        matchLabelAndAssign(lbl, val);
      }
    }

    // 1. Table parsing: vertical header-row -> data-row pairs AND horizontal label -> value pairs
    var rows = document.querySelectorAll('tr');
    for (var r = 0; r < rows.length; r++) {
      var cells = rows[r].querySelectorAll('th, td');
      var thCount = rows[r].querySelectorAll('th').length;
      if (thCount > 0 && r + 1 < rows.length) {
        var nextCells = rows[r + 1].querySelectorAll('td');
        if (nextCells.length === cells.length) {
          for (var hc = 0; hc < cells.length; hc++) {
            matchLabelAndAssign(clean(cells[hc].innerText || cells[hc].textContent), readElementValue(nextCells[hc]));
          }
        }
      }
      for (var c = 0; c < cells.length; c++) {
        var cellText = clean(cells[c].innerText || cells[c].textContent);
        if (cellText.indexOf(':') !== -1) {
          tryInlineColonPair(cellText);
        }
        if (c + 1 < cells.length) {
          var currentTag = (cells[c].tagName || '').toUpperCase();
          var nextTag = (cells[c + 1].tagName || '').toUpperCase();
          // Skip adjacent <th> headers so e.g. <th>Degree</th><th>Branch</th> does not pair vertically misaligned headers
          if (currentTag === 'TH' && nextTag === 'TH') continue;
          var val = readElementValue(cells[c + 1]);
          matchLabelAndAssign(cellText, val);
        }
      }
    }

    // 2. Definition lists (<dt>Label</dt><dd>Value</dd>)
    var dts = document.querySelectorAll('dt');
    for (var d = 0; d < dts.length; d++) {
      var dd = dts[d].nextElementSibling;
      if (dd && (dd.tagName || '').toUpperCase() === 'DD') {
        matchLabelAndAssign(clean(dts[d].innerText || dts[d].textContent), readElementValue(dd));
      }
    }

    // 3. Label / Bootstrap form-group / sibling pairs & inline "Label: Value" elements
    var labels = document.querySelectorAll('label, span, strong, b, p, div, li');
    for (var l = 0; l < labels.length; l++) {
      var lblEl = labels[l];
      if (lblEl.children && lblEl.children.length > 2) continue;
      var lblText = clean(lblEl.innerText || lblEl.textContent);
      if (!lblText || lblText.length > 100) continue;

      if (lblText.indexOf(':') !== -1) {
        tryInlineColonPair(lblText);
      }
      if (lblText.length > 45) continue;

      var val2 = '';
      var forId = lblEl.getAttribute && lblEl.getAttribute('for');
      if (forId) {
        val2 = readElementValue(document.getElementById(forId));
      }
      if (!isValidValue(val2) && lblEl.nextElementSibling) {
        val2 = readElementValue(lblEl.nextElementSibling);
      }
      if (!isValidValue(val2) && lblEl.nextSibling && lblEl.nextSibling.nodeType === 3) {
        val2 = clean(lblEl.nextSibling.textContent);
      }
      if (!isValidValue(val2) && lblEl.parentElement && lblEl.parentElement.nextElementSibling) {
        val2 = readElementValue(lblEl.parentElement.nextElementSibling);
      }
      if (isValidValue(val2)) {
        matchLabelAndAssign(lblText, val2);
      }
    }

    return JSON.stringify({
      name: name,
      rollNumber: rollNumber,
      course: course,
      department: department
    });
  } catch (e) {
    return JSON.stringify({ name: '', rollNumber: '', course: '', department: '' });
  }
})();
"""

  fun parseProfileResult(rawResult: String?): StudentProfile? {
    if (rawResult.isNullOrBlank() || rawResult == "null") return null
    return try {
      val jsonString = ErpNavigator.unwrapJsString(rawResult)
      if (jsonString.isBlank() || !jsonString.trim().startsWith("{")) return null

      val json = JSONObject(jsonString)
      val name = sanitizeField(json.optString("name", ""))
      val rollNumber = sanitizeField(json.optString("rollNumber", ""))
      val course = sanitizeField(json.optString("course", ""))
        .ifBlank { sanitizeField(json.optString("degree", "")) }
      val department = sanitizeField(json.optString("department", ""))
        .ifBlank { sanitizeField(json.optString("branch", "")) }

      // Require at least student name or roll number to consider the scrape a valid student profile
      if (name.isBlank() && rollNumber.isBlank()) {
        null
      } else {
        StudentProfile(
          name = name,
          rollNumber = rollNumber,
          course = course,
          department = department
        )
      }
    } catch (_: Exception) {
      null
    }
  }

  private fun sanitizeField(value: String): String {
    val trimmed = value.replace(Regex("\\s+"), " ").trim()
    val lower = trimmed.lowercase()
    return if (
      trimmed.isBlank() ||
      lower == "null" ||
      lower == "undefined" ||
      lower == "n/a" ||
      lower == "na" ||
      lower == "-" ||
      lower == "--" ||
      lower == "not available" ||
      lower.startsWith("--select")
    ) {
      ""
    } else {
      trimmed
    }
  }
}

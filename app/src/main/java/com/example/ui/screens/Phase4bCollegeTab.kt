package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Domain
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.CourseProgram
import com.example.data.model.DepartmentItem
import com.example.data.model.SemesterTerm
import com.example.ui.components.BadgeTone
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPillBadge

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CollegeAcademicStructureContent(
    isHindi: Boolean,
    canManage: Boolean,
    departments: List<DepartmentItem>,
    courses: List<CourseProgram>,
    semesters: List<SemesterTerm>,
    onSaveDepartment: (name: String, code: String, hodName: String) -> Unit,
    onSaveCourse: (department: DepartmentItem, name: String, code: String, durationSemesters: Long) -> Unit,
    onSaveSemester: (course: CourseProgram, name: String, semesterNumber: Long, academicYear: String) -> Unit
) {
    var showDeptDialog by remember { mutableStateOf(false) }
    var showCourseDialog by remember { mutableStateOf(false) }
    var showSemDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiMetricCard(
                    title = if (isHindi) "विभाग" else "Departments",
                    value = departments.size.toString(),
                    icon = Icons.Filled.Domain,
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    title = if (isHindi) "पाठ्यक्रम" else "Courses",
                    value = courses.size.toString(),
                    icon = Icons.Filled.Book,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    title = if (isHindi) "सेमेस्टर" else "Semesters",
                    value = semesters.size.toString(),
                    icon = Icons.Filled.CalendarToday,
                    accentColor = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (canManage) {
            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { showDeptDialog = true },
                        modifier = Modifier.testTag("add_department_btn")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(if (isHindi) "विभाग जोड़ें" else "Add Department")
                    }
                    OutlinedButton(
                        enabled = departments.isNotEmpty(),
                        onClick = { showCourseDialog = true },
                        modifier = Modifier.testTag("add_course_btn")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(if (isHindi) "पाठ्यक्रम जोड़ें" else "Add Course")
                    }
                    OutlinedButton(
                        enabled = courses.isNotEmpty(),
                        onClick = { showSemDialog = true },
                        modifier = Modifier.testTag("add_semester_btn")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(if (isHindi) "सेमेस्टर जोड़ें" else "Add Semester")
                    }
                }
            }
        }

        item { SectionHeader(title = if (isHindi) "कॉलेज विभाग" else "Departments (${departments.size})") }
        if (departments.isEmpty()) {
            item {
                EmptyStateCard(
                    title = if (isHindi) "कोई विभाग नहीं" else "No Departments Added",
                    subtitle = if (isHindi) "जैसे कंप्यूटर साइंस, वाणिज्य या कला विभाग जोड़ें।" else "Create college departments such as Computer Science, Commerce, or Science."
                )
            }
        } else {
            items(departments, key = { it.id }) { dept ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${dept.name} (${dept.code})", fontWeight = FontWeight.Bold)
                            if (dept.hodName.isNotBlank()) {
                                Text("HOD: ${dept.hodName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        StatusPillBadge(label = dept.code, tone = BadgeTone.INFO)
                    }
                }
            }
        }

        item { SectionHeader(title = if (isHindi) "पाठ्यक्रम कार्यक्रम" else "Course Programs (${courses.size})") }
        if (courses.isNotEmpty()) {
            items(courses, key = { it.id }) { course ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${course.name} (${course.code})", fontWeight = FontWeight.Bold)
                            Text("${course.departmentName} • ${course.durationSemesters} Semesters", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPillBadge(label = "${course.durationSemesters} Sem", tone = BadgeTone.SUCCESS)
                    }
                }
            }
        }

        item { SectionHeader(title = if (isHindi) "सेमेस्टर" else "Semesters (${semesters.size})") }
        if (semesters.isNotEmpty()) {
            items(semesters, key = { it.id }) { sem ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${sem.name} • Sem ${sem.semesterNumber}", fontWeight = FontWeight.Bold)
                            Text("${sem.courseName} • ${sem.academicYear}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPillBadge(label = sem.academicYear, tone = BadgeTone.INFO)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(48.dp)) }
    }

    if (showDeptDialog) {
        var name by remember { mutableStateOf("") }
        var code by remember { mutableStateOf("") }
        var hod by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showDeptDialog = false },
            title = { Text(if (isHindi) "नया विभाग" else "Add Department") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Department Name (e.g. Computer Science)") }, singleLine = true)
                    OutlinedTextField(code, { code = it }, label = { Text("Code (e.g. CSE)") }, singleLine = true)
                    OutlinedTextField(hod, { hod = it }, label = { Text("HOD Name (Optional)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    enabled = name.trim().length >= 2 && code.trim().length >= 2,
                    onClick = {
                        onSaveDepartment(name.trim(), code.trim().uppercase(), hod.trim())
                        showDeptDialog = false
                    }
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showDeptDialog = false }) { Text("Cancel") } }
        )
    }

    if (showCourseDialog && departments.isNotEmpty()) {
        var selectedDeptId by remember { mutableStateOf(departments.first().id) }
        var name by remember { mutableStateOf("") }
        var code by remember { mutableStateOf("") }
        var duration by remember { mutableStateOf("6") }
        val dept = departments.firstOrNull { it.id == selectedDeptId } ?: departments.first()
        AlertDialog(
            onDismissRequest = { showCourseDialog = false },
            title = { Text(if (isHindi) "नया पाठ्यक्रम" else "Add Course Program") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        departments.forEach { d ->
                            FilterChip(selected = d.id == selectedDeptId, onClick = { selectedDeptId = d.id }, label = { Text(d.code) })
                        }
                    }
                    OutlinedTextField(name, { name = it }, label = { Text("Course Name (e.g. B.Sc. Computer Science)") }, singleLine = true)
                    OutlinedTextField(code, { code = it }, label = { Text("Course Code (e.g. BSC-CS)") }, singleLine = true)
                    OutlinedTextField(duration, { duration = it.filter(Char::isDigit) }, label = { Text("Duration (Semesters)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    enabled = name.trim().length >= 2 && code.trim().length >= 2,
                    onClick = {
                        onSaveCourse(dept, name.trim(), code.trim().uppercase(), duration.toLongOrNull()?.coerceIn(1L, 12L) ?: 6L)
                        showCourseDialog = false
                    }
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showCourseDialog = false }) { Text("Cancel") } }
        )
    }

    if (showSemDialog && courses.isNotEmpty()) {
        var selectedCourseId by remember { mutableStateOf(courses.first().id) }
        var name by remember { mutableStateOf("Semester 1") }
        var num by remember { mutableStateOf("1") }
        var year by remember { mutableStateOf("2026-27") }
        val course = courses.firstOrNull { it.id == selectedCourseId } ?: courses.first()
        AlertDialog(
            onDismissRequest = { showSemDialog = false },
            title = { Text(if (isHindi) "नया सेमेस्टर" else "Add Semester") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        courses.forEach { c ->
                            FilterChip(selected = c.id == selectedCourseId, onClick = { selectedCourseId = c.id }, label = { Text(c.code) })
                        }
                    }
                    OutlinedTextField(name, { name = it }, label = { Text("Semester Name") }, singleLine = true)
                    OutlinedTextField(num, { num = it.filter(Char::isDigit) }, label = { Text("Semester #") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    OutlinedTextField(year, { year = it }, label = { Text("Academic Year") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    enabled = name.trim().length >= 2,
                    onClick = {
                        onSaveSemester(course, name.trim(), num.toLongOrNull()?.coerceIn(1L, 12L) ?: 1L, year.trim().ifEmpty { "2026-27" })
                        showSemDialog = false
                    }
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showSemDialog = false }) { Text("Cancel") } }
        )
    }
}

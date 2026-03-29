package com.example.myapplication.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.net.toUri
import coil.compose.rememberAsyncImagePainter
import com.example.myapplication.model.Certificate
import com.example.myapplication.model.Project
import com.example.myapplication.model.User
import com.example.myapplication.viewmodel.ClubViewModel

@Composable
fun ProfileScreen(user: User, viewModel: ClubViewModel) {
    val context = LocalContext.current
    val isEditingState = remember { mutableStateOf(false) }
    val isEditing = isEditingState.value
    
    if (isEditing) {
        EditProfileDialog(
            user = user,
            onDismiss = { isEditingState.value = false },
            onSave = { updatedUser ->
                viewModel.updateProfile(updatedUser)
                isEditingState.value = false
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Header: Profile Pic beside Stats
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(100.dp)) {
                        if (user.profilePicUrl.isNotEmpty()) {
                            Image(
                                painter = rememberAsyncImagePainter(user.profilePicUrl),
                                contentDescription = "Profile Picture",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Surface(
                                modifier = Modifier.fillMaxSize(),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Icon(
                                    Icons.Default.Person,
                                    contentDescription = null,
                                    modifier = Modifier.padding(20.dp),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.width(24.dp))
                    
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        StatItem(Icons.Default.Star, "${user.totalPoints}", "Points")
                        StatItem(Icons.Default.DateRange, "${user.streak}", "Streak")
                        StatItem(Icons.Default.CheckCircle, "${user.certificates.size}", "Events")
                    }
                }
            }
        }

        // Basic Info and Edit Button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = user.name, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text(text = "Roll No: ${user.rollNo}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Text(text = "${user.branch} | ${user.year}", style = MaterialTheme.typography.bodyLarge)
                }
                IconButton(
                    onClick = { isEditingState.value = true },
                    colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit Profile")
                }
            }
        }

        // Detailed Contact Info
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    InfoRow(Icons.Default.Email, "Email", user.email)
                    InfoRow(Icons.Default.Call, "Mobile", user.mobileNumber)
                    InfoRow(Icons.Default.Build, "Tech Stack", user.technology)
                }
            }
        }

        // Projects Section
        if (user.projects.isNotEmpty()) {
            item { SectionHeader("My Projects") }
            items(user.projects) { project ->
                ProjectCard(project) {
                    if (project.repoLink.isNotEmpty()) {
                        try {
                            val intent = Intent(Intent.ACTION_VIEW, project.repoLink.toUri())
                            context.startActivity(intent)
                        } catch (_: Exception) {
                            // Handle invalid URL
                        }
                    }
                }
            }
        }

        // Certificates Section
        if (user.certificates.isNotEmpty()) {
            item { SectionHeader("Event Certificates") }
            items(user.certificates) { certificate ->
                CertificateCard(certificate) {
                    if (certificate.downloadUrl.isNotEmpty()) {
                        try {
                            val intent = Intent(Intent.ACTION_VIEW, certificate.downloadUrl.toUri())
                            context.startActivity(intent)
                        } catch (_: Exception) {
                            // Handle invalid URL
                        }
                    }
                }
            }
        }
        
        item { Spacer(modifier = Modifier.height(32.dp)) }
    }
}

@Composable
fun EditProfileDialog(
    user: User,
    onDismiss: () -> Unit,
    onSave: (User) -> Unit
) {
    var name by remember { mutableStateOf(user.name) }
    var rollNo by remember { mutableStateOf(user.rollNo) }
    var branch by remember { mutableStateOf(user.branch) }
    var year by remember { mutableStateOf(user.year) }
    var email by remember { mutableStateOf(user.email) }
    var mobile by remember { mutableStateOf(user.mobileNumber) }
    var tech by remember { mutableStateOf(user.technology) }
    var projects by remember { mutableStateOf(user.projects) }
    var profilePicUrl by remember { mutableStateOf(user.profilePicUrl) }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let { profilePicUrl = it.toString() }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.9f)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("Update Profile", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                
                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Profile Picture Selection
                    Box(modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 8.dp)) {
                        Box(modifier = Modifier.size(100.dp)) {
                            if (profilePicUrl.isNotEmpty()) {
                                Image(
                                    painter = rememberAsyncImagePainter(profilePicUrl),
                                    contentDescription = "Profile Picture",
                                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Surface(
                                    modifier = Modifier.fillMaxSize(),
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Icon(
                                        Icons.Default.Person,
                                        contentDescription = null,
                                        modifier = Modifier.padding(20.dp),
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = { launcher.launch("image/*") },
                            modifier = Modifier.align(Alignment.BottomEnd).size(36.dp),
                            colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = "Change Photo", modifier = Modifier.size(20.dp), tint = Color.White)
                        }
                    }

                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = rollNo, onValueChange = { rollNo = it }, label = { Text("Roll Number") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = branch, onValueChange = { branch = it }, label = { Text("Branch") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = year, onValueChange = { year = it }, label = { Text("Year") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email Address") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = mobile, onValueChange = { mobile = it }, label = { Text("Mobile Number") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = tech, onValueChange = { tech = it }, label = { Text("Technology Stack") }, modifier = Modifier.fillMaxWidth())
                    
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    Text("Projects", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    
                    projects.forEachIndexed { index, project ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = project.title, onValueChange = { 
                                    projects = projects.toMutableList().apply { this[index] = project.copy(title = it) }
                                }, label = { Text("Project Title") }, modifier = Modifier.fillMaxWidth())
                                
                                OutlinedTextField(value = project.type, onValueChange = { 
                                    projects = projects.toMutableList().apply { this[index] = project.copy(type = it) }
                                }, label = { Text("Type (Software/Hardware)") }, modifier = Modifier.fillMaxWidth())
                                
                                OutlinedTextField(value = project.repoLink, onValueChange = { 
                                    projects = projects.toMutableList().apply { this[index] = project.copy(repoLink = it) }
                                }, label = { Text("Repo Link (GitHub)") }, modifier = Modifier.fillMaxWidth())
                                
                                TextButton(
                                    onClick = { projects = projects.toMutableList().apply { removeAt(index) } },
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Text("Remove", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                    
                    OutlinedButton(
                        onClick = { projects = projects + Project("", "", "") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Add New Project")
                    }
                }
                
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = {
                        onSave(user.copy(
                            name = name,
                            rollNo = rollNo,
                            branch = branch,
                            year = year,
                            email = email,
                            mobileNumber = mobile,
                            technology = tech,
                            projects = projects,
                            profilePicUrl = profilePicUrl
                        ))
                    }) { Text("Save Changes") }
                }
            }
        }
    }
}

@Composable
fun StatItem(icon: ImageVector, value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
        Text(text = value, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleLarge)
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun InfoRow(icon: ImageVector, label: String, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(16.dp))
        Column {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text = text, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
fun SectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.ExtraBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(vertical = 8.dp)
    )
}

@Composable
fun ProjectCard(project: Project, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = project.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text(text = project.type, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
            }
            Icon(Icons.Default.Link, contentDescription = "View Repo", tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
fun CertificateCard(certificate: Certificate, onDownload: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = certificate.eventName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Issued: ${java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault()).format(certificate.issuedDate)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onDownload,
                colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
            ) {
                Icon(Icons.Default.Download, contentDescription = "Download", tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

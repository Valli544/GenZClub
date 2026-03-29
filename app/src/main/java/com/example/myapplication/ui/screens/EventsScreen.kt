package com.example.myapplication.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.myapplication.model.*
import com.example.myapplication.utils.NotificationHelper
import com.example.myapplication.viewmodel.ClubViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar

@Composable
fun EventsScreen(viewModel: ClubViewModel, userId: Int) {
    val events by viewModel.events.collectAsState()
    val registrations by viewModel.registrations.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    
    var selectedEventForRegistration by remember { mutableStateOf<Event?>(null) }
    var selectedEventForPayment by remember { mutableStateOf<Pair<Event, EventRegistration>?>(null) }
    
    var isRefreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val notificationHelper = remember { NotificationHelper(context) }

    if (selectedEventForRegistration != null) {
        RegistrationFormDialog(
            event = selectedEventForRegistration!!,
            currentUser = currentUser,
            onDismiss = { selectedEventForRegistration = null },
            onRegistrationComplete = { registration ->
                if (selectedEventForRegistration!!.isPaid) {
                    selectedEventForPayment = Pair(selectedEventForRegistration!!, registration)
                } else {
                    viewModel.registerForEvent(registration)
                    // Set reminder
                    notificationHelper.showNotification(
                        "Registration Successful!",
                        "You are registered for ${selectedEventForRegistration!!.title}. Reminder set for 1 hour before start."
                    )
                }
                selectedEventForRegistration = null
            }
        )
    }

    if (selectedEventForPayment != null) {
        PaymentSelectionDialog(
            event = selectedEventForPayment!!.first,
            onDismiss = { selectedEventForPayment = null },
            onPaymentSelected = {
                viewModel.registerForEvent(selectedEventForPayment!!.second)
                notificationHelper.showNotification(
                    "Registration Successful!",
                    "You are registered for ${selectedEventForPayment!!.first.title}. Reminder set for 1 hour before start."
                )
                selectedEventForPayment = null
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Upcoming Events",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            
            IconButton(
                onClick = {
                    scope.launch {
                        isRefreshing = true
                        delay(1000) // Visual feedback
                        isRefreshing = false
                    }
                },
                enabled = !isRefreshing
            ) {
                if (isRefreshing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = "Refresh",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(events) { event ->
                val isRegistered = registrations.any { it.eventId == event.id && it.userId == userId }
                EventCard(
                    event = event,
                    isRegistered = isRegistered,
                    onRegister = {
                        selectedEventForRegistration = event
                    },
                    onSyncCalendar = {
                        val intent = Intent(Intent.ACTION_INSERT)
                            .setData(CalendarContract.Events.CONTENT_URI)
                            .putExtra(CalendarContract.Events.TITLE, event.title)
                            .putExtra(CalendarContract.Events.DESCRIPTION, event.description)
                            .putExtra(CalendarContract.Events.EVENT_LOCATION, event.venue)
                            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, event.date)
                            .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, event.date + 3600000) // +1 hour
                        context.startActivity(intent)
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegistrationFormDialog(
    event: Event,
    currentUser: User?,
    onDismiss: () -> Unit,
    onRegistrationComplete: (EventRegistration) -> Unit
) {
    var regType by remember { mutableStateOf("Solo") }
    val memberCount = when (regType) {
        "Duo" -> 2
        "Squad" -> 4
        else -> 1
    }
    
    // Function to create a pre-filled or empty member
    fun createMember(index: Int): TeamMember {
        return if (index == 0 && currentUser != null) {
            TeamMember(
                name = currentUser.name,
                rollNo = currentUser.rollNo,
                branchYear = "${currentUser.branch} ${currentUser.year}",
                email = currentUser.email,
                phoneNumber = currentUser.mobileNumber
            )
        } else {
            TeamMember()
        }
    }

    // Reset members whenever regType changes
    var members by remember(regType) { 
        mutableStateOf(List(memberCount) { createMember(it) }) 
    }
    
    val scrollState = rememberScrollState()

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.9f),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .verticalScroll(scrollState)
            ) {
                Text(
                    "Registration: ${event.title}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                
                Surface(
                    color = if (event.isPaid) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    Text(
                        text = if (event.isPaid) "PAID EVENT: ${event.fee}" else "FREE EVENT",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (event.isPaid) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Text("Select Registration Type", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    listOf("Solo", "Duo", "Squad").forEach { type ->
                        FilterChip(
                            selected = regType == type,
                            onClick = { regType = type },
                            label = { Text(type) },
                            leadingIcon = if (regType == type) {
                                { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                members.forEachIndexed { index, member ->
                    Text(
                        if (index == 0) "Participant 1 (You)" else "Participant ${index + 1}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                    
                    OutlinedTextField(
                        value = member.name,
                        onValueChange = { newValue -> 
                            members = members.toMutableList().apply { this[index] = this[index].copy(name = newValue) }
                        },
                        label = { Text("1. Name") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = member.rollNo,
                        onValueChange = { newValue -> 
                            members = members.toMutableList().apply { this[index] = this[index].copy(rollNo = newValue) }
                        },
                        label = { Text("2. Roll No") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = member.branchYear,
                        onValueChange = { newValue -> 
                            members = members.toMutableList().apply { this[index] = this[index].copy(branchYear = newValue) }
                        },
                        label = { Text("3. Branch and Year") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = member.email,
                        onValueChange = { newValue -> 
                            members = members.toMutableList().apply { this[index] = this[index].copy(email = newValue) }
                        },
                        label = { Text("4. Email") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = member.phoneNumber,
                        onValueChange = { newValue -> 
                            members = members.toMutableList().apply { this[index] = this[index].copy(phoneNumber = newValue) }
                        },
                        label = { Text("5. Phone Number") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )
                    
                    if (index < members.size - 1) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp), thickness = 1.dp)
                    }
                }
                
                Spacer(modifier = Modifier.height(24.dp))
                
                Button(
                    onClick = {
                        onRegistrationComplete(
                            EventRegistration(
                                eventId = event.id,
                                eventTitle = event.title,
                                userId = currentUser?.id ?: 0,
                                registrationType = regType,
                                members = members
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(12.dp),
                    enabled = members.all { it.name.isNotBlank() && it.rollNo.isNotBlank() && it.email.isNotBlank() && it.phoneNumber.isNotBlank() }
                ) {
                    Text(if (event.isPaid) "Proceed to Payment (${event.fee})" else "Confirm Registration")
                }
                
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Cancel", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
fun PaymentSelectionDialog(
    event: Event,
    onDismiss: () -> Unit,
    onPaymentSelected: () -> Unit
) {
    val context = LocalContext.current
    val amount = event.fee.replace(Regex("[^0-9.]"), "")
    
    val upiId = "clubportal@upi"
    val name = "Club Portal"
    val note = "Reg for ${event.title}"
    val upiUri = "upi://pay?pa=$upiId&pn=$name&tn=$note&am=$amount&cu=INR"

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    Icons.Default.Payment,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    "Complete Payment",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Amount to pay: ${event.fee}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                
                Spacer(modifier = Modifier.height(24.dp))
                
                PaymentMethodButton(
                    name = "PhonePe",
                    icon = Icons.Default.AccountBalanceWallet,
                    color = Color(0xFF5f259f),
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(upiUri))
                        intent.setPackage("com.phonepe.app")
                        try {
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            val chooser = Intent.createChooser(intent, "Pay with PhonePe")
                            context.startActivity(chooser)
                        }
                        onPaymentSelected()
                    }
                )
                
                Spacer(modifier = Modifier.height(12.dp))
                
                PaymentMethodButton(
                    name = "Google Pay",
                    icon = Icons.Default.AccountBalance,
                    color = Color(0xFF4285F4),
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(upiUri))
                        intent.setPackage("com.google.android.apps.nbu.paisa.user")
                        try {
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            val chooser = Intent.createChooser(intent, "Pay with GPay")
                            context.startActivity(chooser)
                        }
                        onPaymentSelected()
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))
                
                PaymentMethodButton(
                    name = "Razorpay",
                    icon = Icons.Default.Payment,
                    color = Color(0xFF3395FF),
                    onClick = {
                        val paymentUrl = "https://rzp.io/l/club-event-${event.id}"
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(paymentUrl)))
                        onPaymentSelected()
                    }
                )
                
                Spacer(modifier = Modifier.height(24.dp))
                
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
fun PaymentMethodButton(
    name: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Text("Pay via $name", fontWeight = FontWeight.Bold)
    }
}

@Composable
fun EventCard(
    event: Event,
    isRegistered: Boolean,
    onRegister: () -> Unit,
    onSyncCalendar: () -> Unit
) {
    var showDetails by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { showDetails = !showDetails },
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.secondary
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.2f),
                        modifier = Modifier.size(60.dp)
                    ) {
                        Icon(
                            imageVector = when (event.domain) {
                                "Tech" -> Icons.Default.Code
                                "Media" -> Icons.Default.Movie
                                else -> Icons.Default.Event
                            },
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        event.domain,
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = Color.Black.copy(alpha = 0.3f)
                ) {
                    Text(
                        if (event.isPaid) "PAID: ${event.fee}" else "FREE",
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        event.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                    ) {
                        Text(
                            "+${event.points} pts",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                
                Text(
                    event.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (showDetails) 10 else 2
                )

                AnimatedVisibility(visible = showDetails) {
                    Column {
                        Spacer(modifier = Modifier.height(16.dp))
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 8.dp),
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        
                        val sdf = java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a", java.util.Locale.getDefault())
                        DetailRow(Icons.Default.Schedule, "Time", sdf.format(java.util.Date(event.date)))
                        DetailRow(Icons.Default.LocationOn, "Venue", event.venue.ifBlank { "Main Seminar Hall" })
                        DetailRow(Icons.Default.Person, "Lead", event.leadName.ifBlank { "Club Secretary" })
                        
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onRegister,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        enabled = !isRegistered,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isRegistered) Color.Gray else MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(
                            if (isRegistered) Icons.Default.CheckCircle else if (event.isPaid) Icons.Default.Payment else Icons.Default.AppRegistration,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            when {
                                isRegistered -> "Registered"
                                event.isPaid -> "Register (${event.fee})"
                                else -> "Register Now"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                    
                    if (isRegistered) {
                        OutlinedButton(
                            onClick = onSyncCalendar,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Sync Cal", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DetailRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, value: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 4.dp)
    ) {
        Icon(
            icon,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            "$label: ",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

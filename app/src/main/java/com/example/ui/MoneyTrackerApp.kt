package com.example.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.Transaction
import com.example.data.TransactionType
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun MoneyTrackerApp(viewModel: TransactionViewModel) {
    var currentScreen by remember { mutableStateOf(Screen.Home) }
    val context = LocalContext.current

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        uri?.let { viewModel.exportToCsv(context, it) }
    }

    val backupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let { viewModel.backupData(context, it) }
    }

    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.restoreData(context, it) }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            bottomBar = {
                NavigationBar(
                    containerColor = VintageBeige,
                    tonalElevation = 8.dp
                ) {
                    NavigationBarItem(
                        selected = currentScreen == Screen.Home,
                        onClick = { currentScreen = Screen.Home },
                        icon = { Icon(Icons.Default.Home, contentDescription = null) },
                        label = { Text("الرئيسية") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = VintageDarkGreen,
                            selectedTextColor = VintageDarkGreen,
                            indicatorColor = VintageGold.copy(alpha = 0.3f)
                        )
                    )
                    NavigationBarItem(
                        selected = currentScreen == Screen.Log,
                        onClick = { currentScreen = Screen.Log },
                        icon = { Icon(Icons.Default.List, contentDescription = null) },
                        label = { Text("السجل") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = VintageDarkGreen,
                            selectedTextColor = VintageDarkGreen,
                            indicatorColor = VintageGold.copy(alpha = 0.3f)
                        )
                    )
                    NavigationBarItem(
                        selected = currentScreen == Screen.Stats,
                        onClick = { currentScreen = Screen.Stats },
                        icon = { Icon(Icons.Default.Info, contentDescription = null) },
                        label = { Text("الإدارة") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = VintageDarkGreen,
                            selectedTextColor = VintageDarkGreen,
                            indicatorColor = VintageGold.copy(alpha = 0.3f)
                        )
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_vintage_paper),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    alpha = 0.4f
                )

                Column(modifier = Modifier.fillMaxSize()) {
                    // Auto-save indicator
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(VintageDarkGreen.copy(alpha = 0.05f))
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = VintageDarkGreen, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("البيانات محفوظة تلقائياً في ذاكرة الجهاز", fontSize = 10.sp, color = VintageDarkGreen)
                        }
                    }

                    Crossfade(targetState = currentScreen, label = "ScreenTransition", modifier = Modifier.weight(1f)) { screen ->
                        when (screen) {
                            Screen.Home -> HomeScreen(viewModel)
                            Screen.Log -> LogScreen(viewModel)
                            Screen.Stats -> StatsScreen(
                                viewModel = viewModel,
                                onExportCsv = { exportLauncher.launch("حساباتي_${System.currentTimeMillis()}.csv") },
                                onBackup = { backupLauncher.launch("نسخة_احتياطية_${System.currentTimeMillis()}.json") },
                                onRestore = { restoreLauncher.launch(arrayOf("application/json", "application/octet-stream")) }
                            )
                        }
                    }
                }
            }
        }
    }
}

enum class Screen { Home, Log, Stats }

@Composable
fun HomeScreen(viewModel: TransactionViewModel) {
    val balance by viewModel.balance.collectAsStateWithLifecycle()
    var showActionDialog by remember { mutableStateOf<TransactionType?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(24.dp))
        
        StampCard(balance = balance)

        Spacer(modifier = Modifier.height(48.dp))

        Text(
            text = "إدارة المال",
            style = MaterialTheme.typography.titleLarge,
            color = VintageDarkGreen,
            fontFamily = FontFamily.Serif
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ActionCard(
                title = "دخل",
                icon = Icons.Default.Add,
                color = VintageGold,
                modifier = Modifier.weight(1f),
                onClick = { showActionDialog = TransactionType.INCOME }
            )
            ActionCard(
                title = "سلفت",
                icon = Icons.Default.KeyboardArrowUp,
                color = VintageDarkRed,
                modifier = Modifier.weight(1f),
                onClick = { showActionDialog = TransactionType.LENT }
            )
            ActionCard(
                title = "سلفوني",
                icon = Icons.Default.KeyboardArrowDown,
                color = VintageBluishGreen,
                modifier = Modifier.weight(1f),
                onClick = { showActionDialog = TransactionType.BORROWED }
            )
        }
        
        Spacer(modifier = Modifier.height(32.dp))
        
        ActiveDebtsList(viewModel)
    }

    if (showActionDialog != null) {
        TransactionDialog(
            type = showActionDialog!!,
            onDismiss = { showActionDialog = null },
            onConfirm = { amount, name ->
                viewModel.addTransaction(showActionDialog!!, amount, name)
                showActionDialog = null
            }
        )
    }
}
@Composable
fun StatsScreen(
    viewModel: TransactionViewModel,
    onExportCsv: () -> Unit,
    onBackup: () -> Unit,
    onRestore: () -> Unit
) {
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    var showResetDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState())) {
        Text(
            text = "إحصائيات وأدوات",
            style = MaterialTheme.typography.displaySmall,
            color = VintageDarkGreen,
            fontFamily = FontFamily.Serif
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        StatRow("إجمالي الدخل", stats[TransactionType.INCOME] ?: 0.0, VintageGold)
        StatRow("إجمالي ما سلفته", stats[TransactionType.LENT] ?: 0.0, VintageDarkRed)
        StatRow("إجمالي ما سلفوني", stats[TransactionType.BORROWED] ?: 0.0, VintageBluishGreen)
        
        Spacer(modifier = Modifier.height(32.dp))

        Text("أدوات البيانات", style = MaterialTheme.typography.titleMedium, color = VintageDarkGreen)
        Spacer(modifier = Modifier.height(8.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.5f)),
            border = BorderStroke(1.dp, VintageDarkGreen.copy(alpha = 0.2f))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AdminButton(text = "تصدير إلى ملف Excel (CSV)", icon = Icons.Default.Share, color = VintageDarkGreen, onClick = onExportCsv)
                AdminButton(text = "إنشاء نسخة احتياطية (JSON)", icon = Icons.Default.CloudUpload, color = VintageDarkGreen, onClick = onBackup)
                AdminButton(text = "استعادة نسخة احتياطية", icon = Icons.Default.CloudDownload, color = VintageDarkGreen, onClick = onRestore)
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                AdminButton(text = "مسح كافة البيانات", icon = Icons.Default.Delete, color = VintageDarkRed, onClick = { showResetDialog = true })
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("تحذير!") },
            text = { Text("هل أنت متأكد من مسح كافة السجلات؟ لا يمكن التراجع عن هذه الخطوة.") },
            confirmButton = {
                TextButton(onClick = { 
                    viewModel.clearAllData()
                    showResetDialog = false
                }) { Text("نعم، امسح الكل", color = VintageDarkRed) }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
fun AdminButton(text: String, icon: ImageVector, color: Color, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = color),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(text, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun StampCard(balance: Double) {
    Box(
        modifier = Modifier
            .size(200.dp)
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        // Decorative outer circles for "Stamp" effect
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = VintageDarkGreen,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f, 10f)))
            )
            drawCircle(
                color = VintageDarkGreen.copy(alpha = 0.3f),
                radius = size.minDimension / 2 - 10.dp.toPx(),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .size(160.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.8f))
                .border(3.dp, VintageDarkGreen, CircleShape)
                .padding(16.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "الرصيد",
                style = MaterialTheme.typography.labelLarge,
                color = VintageDarkGreen.copy(alpha = 0.6f),
                fontFamily = FontFamily.Serif
            )
            Text(
                text = String.format("%,.0f", balance),
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Bold,
                color = VintageDarkGreen,
                textAlign = TextAlign.Center
            )
            Text(
                text = "د.ج",
                style = MaterialTheme.typography.labelSmall,
                color = VintageDarkGreen
            )
        }
    }
}

@Composable
fun ActionCard(
    title: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = modifier.height(100.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f)),
        border = BorderStroke(1.dp, color),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(32.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(title, color = color, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun ActiveDebtsList(viewModel: TransactionViewModel) {
    val lents by viewModel.activeLents.collectAsStateWithLifecycle()
    val borrowed by viewModel.activeBorrowed.collectAsStateWithLifecycle()

    if (lents.isEmpty() && borrowed.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("لا توجد ديون حالية", color = VintageDarkGreen.copy(alpha = 0.4f))
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Text("الديون النشطة", style = MaterialTheme.typography.titleMedium, color = VintageDarkGreen)
            }
            items(lents) { lent ->
                TransactionItem(
                    transaction = lent,
                    onAction = { viewModel.settleTransaction(lent) },
                    actionText = "استرجعت",
                    color = VintageDarkRed
                )
            }
            items(borrowed) { b ->
                TransactionItem(
                    transaction = b,
                    onAction = { viewModel.settleTransaction(b) },
                    actionText = "رجّعتها",
                    color = VintageBluishGreen
                )
            }
        }
    }
}

@Composable
fun LogScreen(viewModel: TransactionViewModel) {
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(
            text = "سجل العمليات",
            style = MaterialTheme.typography.displaySmall,
            color = VintageDarkGreen,
            fontFamily = FontFamily.Serif
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(transactions) { transaction ->
                val color = when(transaction.type) {
                    TransactionType.INCOME -> VintageGold
                    TransactionType.LENT -> VintageDarkRed
                    TransactionType.BORROWED -> VintageBluishGreen
                }
                
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.7f)),
                    border = BorderStroke(0.5.dp, color.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = transaction.name ?: "عملية",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault()).format(Date(transaction.date)),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.Gray
                            )
                        }
                        
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${if (transaction.type == TransactionType.LENT) "-" else "+"} ${transaction.amount}",
                                color = color,
                                fontWeight = FontWeight.Bold
                            )
                            if (transaction.isSettled) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = VintageDarkGreen, modifier = Modifier.size(16.dp))
                            }
                            IconButton(onClick = { viewModel.deleteTransaction(transaction.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = null, tint = Color.LightGray)
                            }
                        }
                    }
                }
            }
        }
    }
}


@Composable
fun StatRow(label: String, amount: Double, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Text(
            text = String.format("%,.2f د.ج", amount),
            style = MaterialTheme.typography.bodyLarge,
            color = color,
            fontWeight = FontWeight.Bold
        )
    }
    HorizontalDivider(thickness = 0.5.dp, color = Color.LightGray.copy(alpha = 0.5f))
}

@Composable
fun TransactionDialog(
    type: TransactionType,
    onDismiss: () -> Unit,
    onConfirm: (Double, String) -> Unit
) {
    var amount by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    val color = when(type) {
        TransactionType.INCOME -> VintageGold
        TransactionType.LENT -> VintageDarkRed
        TransactionType.BORROWED -> VintageBluishGreen
    }
    val title = when(type) {
        TransactionType.INCOME -> "إضافة دخل"
        TransactionType.LENT -> "سجل سلفة لشخص"
        TransactionType.BORROWED -> "سجل سلفة من شخص"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontFamily = FontFamily.Serif, color = color) },
        text = {
            Column {
                if (type != TransactionType.INCOME) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("الاسم") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("المبلغ") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amount.toDoubleOrNull() ?: 0.0
                    if (amt > 0) onConfirm(amt, name.ifBlank { if (type == TransactionType.INCOME) "دخل" else "مجهول" })
                },
                colors = ButtonDefaults.buttonColors(containerColor = color)
            ) {
                Text("تأكيد")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        },
        containerColor = VintageBeige
    )
}

@Composable
fun TransactionItem(
    transaction: Transaction,
    onAction: () -> Unit,
    actionText: String,
    color: Color
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.8f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = transaction.name ?: "",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = String.format("%,.2f د.ج", transaction.amount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = color
                )
            }

            Button(
                onClick = onAction,
                colors = ButtonDefaults.buttonColors(containerColor = color),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                modifier = Modifier.height(32.dp)
            ) {
                Text(actionText, fontSize = 12.sp)
            }
        }
    }
}

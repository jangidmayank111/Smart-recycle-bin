package com.example.smartrecycle

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

// --- THEME COLORS ---
val BgLight = Color(0xFFF6F8F7)
val EcoGreen = Color(0xFF4FBF73)
val DarkForest = Color(0xFF1F5E3B)
val MidForest = Color(0xFF398856)
val MintSurface = Color(0xFFE9F7EE)
val TextPrimary = Color(0xFF1A1D1F)
val TextSecondary = Color(0xFF6F7679)
val BlueTag = Color(0xFF2196F3)
val OrangeTag = Color(0xFFF57C00)

enum class ItemVisualType { BOTTLE, CAN, JAR, BOX }

data class WasteStation(
    val name: String,
    val address: String,
    val distance: String,
    val hours: String,
    val accepts: String
)

data class PickupSchedule(
    val id: Int,
    val date: String,
    val time: String,
    val types: List<String>
)

data class ScannedItem(
    val name: String,
    val category: String,
    val points: Int,
    val co2Grams: Int,
    val weightKg: String,
    val tip: String,
    val visualType: ItemVisualType
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = EcoGreen,
                    background = BgLight,
                    surface = Color.White
                )
            ) {
                SmartRecycleApp()
            }
        }
    }
}

enum class AppTab { HOME, SCHEDULE, SCAN, HISTORY, PROFILE }

@Composable
fun SmartRecycleApp() {
    var currentTab by remember { mutableStateOf(AppTab.HOME) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun notify(msg: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Live Reactive State
    val userName = "Gaurav Jangid"
    var points by remember { mutableIntStateOf(652) }
    var itemsRecycled by remember { mutableIntStateOf(165) }
    var co2SavedGrams by remember { mutableIntStateOf(800) }
    var nextPickupId by remember { mutableIntStateOf(3) }

    val pickups = remember {
        mutableStateListOf(
            PickupSchedule(1, "Tomorrow", "07:00 AM - 09:00 AM", listOf("General", "Organic")),
            PickupSchedule(2, "Jan 12", "08:00 AM - 10:00 AM", listOf("Recycling"))
        )
    }

    val recycledHistory = remember {
        mutableStateListOf(
            ScannedItem("Plastic Bottle", "Plastic", 2, 35, "0.2 kg", "Place item in green bag", ItemVisualType.BOTTLE),
            ScannedItem("Soda Can", "Metal", 5, 80, "0.15 kg", "Reusable • Rinse & crush", ItemVisualType.CAN),
            ScannedItem("Glass Jar", "Glass", 4, 60, "0.4 kg", "Remove metal lid first", ItemVisualType.JAR)
        )
    }

    Scaffold(
        containerColor = BgLight,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (currentTab != AppTab.SCAN) {
                RecycleBottomBar(
                    currentTab = currentTab,
                    onTabSelected = { currentTab = it }
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            when (currentTab) {
                AppTab.HOME -> HomeScreen(
                    userName = userName,
                    points = points,
                    itemsRecycled = itemsRecycled,
                    co2Grams = co2SavedGrams,
                    nextPickup = pickups.firstOrNull(),
                    onScheduleClick = { currentTab = AppTab.SCHEDULE },
                    onScanClick = { currentTab = AppTab.SCAN },
                    onRedeemPoints = { cost, rewardName ->
                        if (points >= cost) {
                            points -= cost
                            notify("Redeemed $rewardName! (-$cost pts)")
                        } else {
                            notify("Need $cost pts to redeem $rewardName")
                        }
                    },
                    onStationDropOff = { station ->
                        points += 10
                        itemsRecycled += 1
                        co2SavedGrams += 50
                        notify("Checked in at ${station.name}! +10 bonus pts")
                    },
                    onShowMessage = ::notify
                )

                AppTab.SCHEDULE -> ScheduleScreen(
                    pickups = pickups,
                    onAddPickup = { date, time, category, bags ->
                        pickups.add(0, PickupSchedule(nextPickupId++, date, time, listOf("$category ($bags bags)")))
                        notify("Pickup scheduled for $date ($category)")
                    },
                    onDeletePickup = { pickup ->
                        pickups.remove(pickup)
                        notify("Cancelled pickup for ${pickup.date}")
                    }
                )

                AppTab.SCAN -> ScanScreen(
                    onBack = { currentTab = AppTab.HOME },
                    onAddToBag = { item ->
                        points += item.points
                        itemsRecycled += 1
                        co2SavedGrams += item.co2Grams
                        recycledHistory.add(0, item)
                        currentTab = AppTab.HOME
                        notify("Added ${item.name}! +${item.points} pts & +${item.co2Grams}g CO₂")
                    }
                )

                AppTab.HISTORY -> CollectionsHistoryScreen(
                    itemsRecycled = itemsRecycled,
                    history = recycledHistory,
                    onScanClick = { currentTab = AppTab.SCAN },
                    onQuickAdd = { item ->
                        points += item.points
                        itemsRecycled += 1
                        co2SavedGrams += item.co2Grams
                        recycledHistory.add(0, item)
                        notify("Added ${item.name} (+${item.points} pts)")
                    }
                )

                AppTab.PROFILE -> ProfileScreen(
                    userName = userName,
                    points = points,
                    itemsRecycled = itemsRecycled,
                    co2Grams = co2SavedGrams,
                    onShowMessage = ::notify
                )
            }
        }
    }
}

// --- BOTTOM NAVIGATION ---
@Composable
fun RecycleBottomBar(currentTab: AppTab, onTabSelected: (AppTab) -> Unit) {
    Surface(
        color = Color.White,
        shadowElevation = 12.dp,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp)
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomNavItem(Icons.Rounded.Home, "Home", currentTab == AppTab.HOME) { onTabSelected(AppTab.HOME) }
            BottomNavItem(Icons.Rounded.DateRange, "Schedule", currentTab == AppTab.SCHEDULE) { onTabSelected(AppTab.SCHEDULE) }

            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(EcoGreen)
                    .clickable { onTabSelected(AppTab.SCAN) },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.QrCodeScanner, contentDescription = "Scan", tint = Color.White, modifier = Modifier.size(28.dp))
            }

            BottomNavItem(Icons.Rounded.History, "Collections", currentTab == AppTab.HISTORY) { onTabSelected(AppTab.HISTORY) }
            BottomNavItem(Icons.Rounded.Person, "Profile", currentTab == AppTab.PROFILE) { onTabSelected(AppTab.PROFILE) }
        }
    }
}

@Composable
fun BottomNavItem(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick).padding(8.dp)
    ) {
        Icon(icon, contentDescription = label, tint = if (selected) EcoGreen else TextSecondary, modifier = Modifier.size(24.dp))
        Text(label, fontSize = 11.sp, color = if (selected) EcoGreen else TextSecondary, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
    }
}

// --- 1. HOME SCREEN ---
@Composable
fun HomeScreen(
    userName: String,
    points: Int,
    itemsRecycled: Int,
    co2Grams: Int,
    nextPickup: PickupSchedule?,
    onScheduleClick: () -> Unit,
    onScanClick: () -> Unit,
    onRedeemPoints: (Int, String) -> Unit,
    onStationDropOff: (WasteStation) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val stations = listOf(
        WasteStation("OGG Bin Station", "223 Green Park Ave", "2.3 km", "Open 6 AM - 10 PM", "Plastic, Metal, Paper"),
        WasteStation("GreenPoint Hub", "412 Eco Ring Road", "5.3 km", "Open 24 Hours", "All Recyclables & E-Waste"),
        WasteStation("Metro Recycle Center", "89 Lakeview Blvd", "7.1 km", "Open 8 AM - 8 PM", "Glass, Organic, Plastic")
    )

    val categories = listOf(
        Triple("Plastic", "2 pts / item", Icons.Rounded.LocalDrink),
        Triple("Glass", "4 pts / item", Icons.Rounded.WineBar),
        Triple("Metal", "5 pts / item", Icons.Rounded.Settings),
        Triple("Organic", "3 pts / kg", Icons.Rounded.Spa),
        Triple("Paper", "3 pts / item", Icons.Rounded.Description)
    )

    var showNotifications by remember { mutableStateOf(false) }
    var showWasteGuide by remember { mutableStateOf(false) }
    var showReportIssue by remember { mutableStateOf(false) }
    var showTips by remember { mutableStateOf(false) }
    var showWalletDialog by remember { mutableStateOf<String?>(null) }
    var selectedStation by remember { mutableStateOf<WasteStation?>(null) }
    var selectedCategoryInfo by remember { mutableStateOf<Triple<String, String, ImageVector>?>(null) }

    val initials = userName.split(" ").mapNotNull { it.firstOrNull()?.uppercaseChar() }.take(2).joinToString("")

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 20.dp, bottom = 24.dp)
    ) {
        // Header
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(46.dp).clip(CircleShape).background(MintSurface),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(initials, color = DarkForest, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Good Morning, $userName", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        Text("Ready to make a difference today?", fontSize = 13.sp, color = TextSecondary)
                    }
                }
                IconButton(onClick = { showNotifications = true }) {
                    Icon(Icons.Rounded.Notifications, contentDescription = "Alerts", tint = TextPrimary)
                }
            }
        }

        // Featured Next Collection Gradient Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.horizontalGradient(listOf(DarkForest, MidForest)))
                    .clickable { onScheduleClick() }
                    .padding(20.dp)
            ) {
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Next Collection", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
                            Text(nextPickup?.date ?: "No Pickup Scheduled", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                            Text(nextPickup?.time ?: "Tap to schedule a pickup", color = Color.White.copy(alpha = 0.9f), fontSize = 13.sp)
                        }
                        Surface(color = Color.White.copy(alpha = 0.2f), shape = RoundedCornerShape(12.dp)) {
                            Icon(Icons.Rounded.DateRange, contentDescription = null, tint = Color.White, modifier = Modifier.padding(10.dp))
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        nextPickup?.types?.forEach { type ->
                            Surface(color = Color.White.copy(alpha = 0.2f), shape = RoundedCornerShape(50)) {
                                Text(type, color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                            }
                        }
                    }
                }
            }
        }

        // Eco Impact Stats + Wallet Actions (Mockup 1 & 2)
        item {
            Surface(shape = RoundedCornerShape(20.dp), color = Color.White) {
                Column(Modifier.padding(18.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        StatColumn("${co2Grams}g", "CO₂ Saved")
                        StatColumn("$points", "My Points")
                        StatColumn("$itemsRecycled", "Items Recycled")
                    }
                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider(color = BgLight)
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        MiniWalletAction(Icons.Rounded.AccountBalanceWallet, "Withdraw") { showWalletDialog = "Withdraw" }
                        MiniWalletAction(Icons.Rounded.SwapHoriz, "Transfer") { showWalletDialog = "Transfer" }
                        MiniWalletAction(Icons.Rounded.ReceiptLong, "Voucher") { showWalletDialog = "Eco Voucher" }
                        MiniWalletAction(Icons.Rounded.CardGiftcard, "Gift") { showWalletDialog = "Gift a Friend" }
                    }
                }
            }
        }

        // Quick Actions 2x2 Grid
        item {
            Text("Quick Actions", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuickActionCard(Modifier.weight(1f), "Schedule Pickup", "Request service", Icons.Rounded.LocalShipping, Color(0xFFE3F2FD), Color(0xFF1976D2), onScheduleClick)
                QuickActionCard(Modifier.weight(1f), "Scan & Collect", "Earn points now", Icons.Rounded.QrCodeScanner, MintSurface, EcoGreen, onScanClick)
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuickActionCard(Modifier.weight(1f), "Waste Guide", "Sorting rules", Icons.Rounded.MenuBook, MintSurface, DarkForest) { showWasteGuide = true }
                QuickActionCard(Modifier.weight(1f), "Report Issue", "Missed bin", Icons.Rounded.Warning, Color(0xFFFFF3E0), OrangeTag) { showReportIssue = true }
            }
            Spacer(Modifier.height(12.dp))
            Surface(
                modifier = Modifier.fillMaxWidth().clickable { showTips = true },
                shape = RoundedCornerShape(18.dp),
                color = Color.White
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(38.dp).clip(CircleShape).background(Color(0xFFF3E5F5)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = Color(0xFF8E24AA), modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Recycling Tips", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text("Eco-friendly ideas to boost your score", fontSize = 11.sp, color = TextSecondary)
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = TextSecondary)
                }
            }
        }

        // Waste Categories Row (Mockup 3)
        item {
            Text("Waste Category", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(categories) { cat ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        modifier = Modifier.clickable { selectedCategoryInfo = cat }
                    ) {
                        Column(
                            modifier = Modifier.width(86.dp).padding(vertical = 14.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier.size(42.dp).clip(CircleShape).background(MintSurface),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(cat.third, contentDescription = cat.first, tint = DarkForest, modifier = Modifier.size(22.dp))
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(cat.first, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // Nearby Bin Stations (Mockup 3)
        item {
            Text("Nearby Bin Station", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        }
        items(stations) { station ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                modifier = Modifier.clickable { selectedStation = station }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(MintSurface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = EcoGreen)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(station.name, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        Text(station.address, fontSize = 12.sp, color = TextSecondary)
                    }
                    Surface(color = MintSurface, shape = RoundedCornerShape(8.dp)) {
                        Text(station.distance, fontSize = 11.sp, color = DarkForest, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                    }
                }
            }
        }
    }

    // --- INTERACTIVE DIALOGS ---
    if (showNotifications) {
        AlertDialog(
            onDismissRequest = { showNotifications = false },
            title = { Text("Notifications", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("• Pickup reminder: Tomorrow 07:00 AM - 09:00 AM")
                    Text("• You saved ${co2Grams}g CO₂ so far! Keep going, $userName.")
                    Text("• New GreenPoint Hub bin opened 5.3 km away.")
                }
            },
            confirmButton = { TextButton(onClick = { showNotifications = false }) { Text("Close") } }
        )
    }

    if (showWasteGuide) {
        AlertDialog(
            onDismissRequest = { showWasteGuide = false },
            title = { Text("Smart Waste Sorting Guide", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("🟢 Green Bin (Recycling): Clean plastic bottles, cans, dry cardboard.")
                    Text("🔵 Blue Bin (Glass): Bottles and jars (remove caps first).")
                    Text("🟡 Yellow/Brown (Organic): Food scraps, fruit peels, garden waste.")
                    Text("⚫ General Bin: Soiled wrappers and non-recyclables.")
                }
            },
            confirmButton = {
                Button(onClick = { showWasteGuide = false }, colors = ButtonDefaults.buttonColors(containerColor = EcoGreen)) {
                    Text("Got It")
                }
            }
        )
    }

    if (showTips) {
        AlertDialog(
            onDismissRequest = { showTips = false },
            title = { Text("Eco Recycling Tips", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("1. Rinse bottles & cans before binning to avoid contamination.")
                    Text("2. Crush aluminum cans & plastic bottles to save bag space.")
                    Text("3. Flatten cardboard boxes before pickup day.")
                }
            },
            confirmButton = { TextButton(onClick = { showTips = false }) { Text("Awesome") } }
        )
    }

    if (showReportIssue) {
        var selectedIssue by remember { mutableStateOf("Missed Pickup") }
        val issues = listOf("Missed Pickup", "Damaged Bin", "Overflowing Station")
        AlertDialog(
            onDismissRequest = { showReportIssue = false },
            title = { Text("Report an Issue", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    issues.forEach { issue ->
                        Row(
                            Modifier.fillMaxWidth().clickable { selectedIssue = issue }.padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = selectedIssue == issue, onClick = { selectedIssue = issue })
                            Text(issue)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showReportIssue = false
                        onShowMessage("Reported: $selectedIssue. Support will respond soon.")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EcoGreen)
                ) { Text("Submit") }
            },
            dismissButton = { TextButton(onClick = { showReportIssue = false }) { Text("Cancel") } }
        )
    }

    showWalletDialog?.let { actionName ->
        AlertDialog(
            onDismissRequest = { showWalletDialog = null },
            title = { Text("$actionName Points", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Available Balance: $points pts")
                    Text("Redeem 100 pts for a ₹50 Eco Store Voucher or send to a friend.")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showWalletDialog = null
                        onRedeemPoints(100, actionName)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EcoGreen)
                ) { Text("Use 100 pts") }
            },
            dismissButton = { TextButton(onClick = { showWalletDialog = null }) { Text("Cancel") } }
        )
    }

    selectedStation?.let { station ->
        AlertDialog(
            onDismissRequest = { selectedStation = null },
            title = { Text(station.name, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Address: ${station.address}")
                    Text("Distance: ${station.distance}")
                    Text("Hours: ${station.hours}")
                    Text("Accepts: ${station.accepts}")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        selectedStation = null
                        onStationDropOff(station)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EcoGreen)
                ) { Text("Drop Off (+10 pts)") }
            },
            dismissButton = { TextButton(onClick = { selectedStation = null }) { Text("Close") } }
        )
    }

    selectedCategoryInfo?.let { cat ->
        AlertDialog(
            onDismissRequest = { selectedCategoryInfo = null },
            title = { Text("${cat.first} Recycling", fontWeight = FontWeight.Bold) },
            text = { Text("Reward Rate: ${cat.second}\nTap Scan & Collect to scan ${cat.first.lowercase()} items and earn points!") },
            confirmButton = {
                Button(
                    onClick = {
                        selectedCategoryInfo = null
                        onScanClick()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EcoGreen)
                ) { Text("Scan Now") }
            },
            dismissButton = { TextButton(onClick = { selectedCategoryInfo = null }) { Text("Close") } }
        )
    }
}

@Composable
fun MiniWalletAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable(onClick = onClick).padding(4.dp)) {
        Icon(icon, contentDescription = label, tint = DarkForest, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(4.dp))
        Text(label, fontSize = 11.sp, color = TextSecondary)
    }
}

@Composable
fun StatColumn(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        Text(label, fontSize = 12.sp, color = TextSecondary)
    }
}

@Composable
fun QuickActionCard(
    modifier: Modifier,
    title: String,
    subtitle: String,
    icon: ImageVector,
    tintBg: Color,
    iconColor: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = Color.White
    ) {
        Column(Modifier.padding(16.dp)) {
            Box(
                modifier = Modifier.size(38.dp).clip(CircleShape).background(tintBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(10.dp))
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = TextPrimary)
            Text(subtitle, fontSize = 11.sp, color = TextSecondary)
        }
    }
}

// --- CUSTOM VECTOR PRODUCT ART (Works Offline Without External Image Files) ---
@Composable
fun ProductVectorGraphic(type: ItemVisualType, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f

        when (type) {
            ItemVisualType.BOTTLE -> {
                // Cap
                drawRoundRect(
                    color = Color(0xFF1E88E5),
                    topLeft = Offset(cx - w * 0.1f, cy - h * 0.36f),
                    size = Size(w * 0.2f, h * 0.08f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
                // Neck
                drawRect(
                    color = Color(0xFFBBDEFB),
                    topLeft = Offset(cx - w * 0.08f, cy - h * 0.28f),
                    size = Size(w * 0.16f, h * 0.1f)
                )
                // Body
                drawRoundRect(
                    color = Color(0xFF90CAF9).copy(alpha = 0.7f),
                    topLeft = Offset(cx - w * 0.2f, cy - h * 0.18f),
                    size = Size(w * 0.4f, h * 0.54f),
                    cornerRadius = CornerRadius(24f, 24f)
                )
                // Label band
                drawRect(
                    color = Color(0xFF42A5F5).copy(alpha = 0.65f),
                    topLeft = Offset(cx - w * 0.2f, cy - h * 0.02f),
                    size = Size(w * 0.4f, h * 0.16f)
                )
            }

            ItemVisualType.CAN -> {
                // Rim top
                drawRoundRect(
                    color = Color(0xFFB0BEC5),
                    topLeft = Offset(cx - w * 0.18f, cy - h * 0.28f),
                    size = Size(w * 0.36f, h * 0.05f),
                    cornerRadius = CornerRadius(8f, 8f)
                )
                // Can body
                drawRoundRect(
                    color = Color(0xFF1565C0),
                    topLeft = Offset(cx - w * 0.2f, cy - h * 0.23f),
                    size = Size(w * 0.4f, h * 0.52f),
                    cornerRadius = CornerRadius(18f, 18f)
                )
                // Stripe
                drawRect(
                    color = Color.White.copy(alpha = 0.28f),
                    topLeft = Offset(cx - w * 0.14f, cy - h * 0.2f),
                    size = Size(w * 0.08f, h * 0.46f)
                )
            }

            ItemVisualType.JAR -> {
                // Lid
                drawRoundRect(
                    color = Color(0xFF8D6E63),
                    topLeft = Offset(cx - w * 0.17f, cy - h * 0.28f),
                    size = Size(w * 0.34f, h * 0.09f),
                    cornerRadius = CornerRadius(8f, 8f)
                )
                // Glass jar
                drawRoundRect(
                    color = Color(0xFFA5D6A7).copy(alpha = 0.75f),
                    topLeft = Offset(cx - w * 0.22f, cy - h * 0.19f),
                    size = Size(w * 0.44f, h * 0.48f),
                    cornerRadius = CornerRadius(22f, 22f)
                )
            }

            ItemVisualType.BOX -> {
                drawRoundRect(
                    color = Color(0xFFD7A86E),
                    topLeft = Offset(cx - w * 0.24f, cy - h * 0.2f),
                    size = Size(w * 0.48f, h * 0.44f),
                    cornerRadius = CornerRadius(14f, 14f)
                )
                drawLine(
                    color = Color(0xFFA67B5B),
                    start = Offset(cx - w * 0.24f, cy - h * 0.06f),
                    end = Offset(cx + w * 0.24f, cy - h * 0.06f),
                    strokeWidth = 6f
                )
            }
        }
    }
}

// --- 2. SCANNER SCREEN ---
@Composable
fun ScanScreen(onBack: () -> Unit, onAddToBag: (ScannedItem) -> Unit) {
    val sampleItems = listOf(
        ScannedItem("Plastic Bottle", "Plastic", 2, 35, "0.25 kg", "Place item in green bag", ItemVisualType.BOTTLE),
        ScannedItem("Soda Can", "Aluminum", 5, 80, "0.15 kg", "Reusable • Rinse & crush", ItemVisualType.CAN),
        ScannedItem("Glass Jar", "Glass", 4, 60, "0.40 kg", "Remove lid • Blue bin", ItemVisualType.JAR),
        ScannedItem("Cardboard Box", "Paper", 3, 45, "0.50 kg", "Flatten box before pickup", ItemVisualType.BOX)
    )
    var detectedIndex by remember { mutableIntStateOf(0) }
    val currentItem = sampleItems[detectedIndex]

    val infiniteTransition = rememberInfiniteTransition(label = "scan")
    val laserProgress by infiniteTransition.animateFloat(
        initialValue = 0.12f,
        targetValue = 0.88f,
        animationSpec = infiniteRepeatable(tween(1700, easing = LinearEasing), RepeatMode.Reverse),
        label = "laser"
    )

    Column(modifier = Modifier.fillMaxSize().background(Color.White).padding(20.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Spacer(Modifier.weight(1f))
            Text("Scan Product", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { detectedIndex = (detectedIndex + 1) % sampleItems.size }) {
                Text("Scan Next", color = EcoGreen, fontWeight = FontWeight.SemiBold)
            }
        }

        // Viewfinder with Custom Product Illustration + Animated Laser
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 14.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFFF1F5F2))
                .clickable { detectedIndex = (detectedIndex + 1) % sampleItems.size },
            contentAlignment = Alignment.Center
        ) {
            ProductVectorGraphic(
                type = currentItem.visualType,
                modifier = Modifier.size(210.dp)
            )

            // Corner Brackets & Laser Sweep
            Canvas(modifier = Modifier.fillMaxSize().padding(26.dp)) {
                val corner = 38f
                val stroke = 7f
                // Top-left
                drawLine(EcoGreen, Offset(0f, 0f), Offset(corner, 0f), stroke, StrokeCap.Round)
                drawLine(EcoGreen, Offset(0f, 0f), Offset(0f, corner), stroke, StrokeCap.Round)
                // Top-right
                drawLine(EcoGreen, Offset(size.width - corner, 0f), Offset(size.width, 0f), stroke, StrokeCap.Round)
                drawLine(EcoGreen, Offset(size.width, 0f), Offset(size.width, corner), stroke, StrokeCap.Round)
                // Bottom-left
                drawLine(EcoGreen, Offset(0f, size.height), Offset(corner, size.height), stroke, StrokeCap.Round)
                drawLine(EcoGreen, Offset(0f, size.height - corner), Offset(0f, size.height), stroke, StrokeCap.Round)
                // Bottom-right
                drawLine(EcoGreen, Offset(size.width - corner, size.height), Offset(size.width, size.height), stroke, StrokeCap.Round)
                drawLine(EcoGreen, Offset(size.width, size.height - corner), Offset(size.width, size.height), stroke, StrokeCap.Round)

                val y = size.height * laserProgress
                drawLine(EcoGreen, Offset(0f, y), Offset(size.width, y), 6f)
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color.Transparent, EcoGreen.copy(alpha = 0.28f)),
                        startY = (y - 90f).coerceAtLeast(0f),
                        endY = y
                    ),
                    topLeft = Offset(0f, (y - 90f).coerceAtLeast(0f)),
                    size = Size(size.width, 90f.coerceAtMost(y))
                )
            }

            Text(
                "Tap viewfinder to cycle items",
                fontSize = 11.sp,
                color = TextSecondary,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp)
            )
        }

        // Scan Result Sheet
        Surface(shape = RoundedCornerShape(22.dp), color = BgLight, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(currentItem.name, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                        Text("${currentItem.category} • ${currentItem.weightKg}", fontSize = 12.sp, color = EcoGreen, fontWeight = FontWeight.SemiBold)
                        Text(currentItem.tip, fontSize = 13.sp, color = TextSecondary)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Points", fontSize = 12.sp, color = TextSecondary)
                        Text("+${currentItem.points}", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = EcoGreen)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = { onAddToBag(currentItem) },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EcoGreen)
                ) {
                    Text("Add To Recycle Bag", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

// --- 3. SCHEDULE & 2-STEP PICKUP FLOW (Mockup 2) ---
@Composable
fun ScheduleScreen(
    pickups: List<PickupSchedule>,
    onAddPickup: (String, String, String, Int) -> Unit,
    onDeletePickup: (PickupSchedule) -> Unit
) {
    val categories = listOf("Plastic", "Glass", "Organic waste", "Paper", "Metal")
    var showWizard by remember { mutableStateOf(false) }
    var wizardStep by remember { mutableIntStateOf(1) }
    var selectedCategory by remember { mutableStateOf("Paper") }
    var bagCount by remember { mutableIntStateOf(2) }
    var selectedDay by remember { mutableIntStateOf(8) }

    val pickupDays = mapOf(
        3 to EcoGreen,
        6 to EcoGreen,
        8 to DarkForest,
        12 to BlueTag,
        16 to EcoGreen,
        20 to BlueTag,
        23 to OrangeTag,
        28 to EcoGreen
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Collection Schedule", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Text("Track & request your waste pickup dates", fontSize = 13.sp, color = TextSecondary)
        }

        // Interactive Monthly Calendar Card
        item {
            Surface(shape = RoundedCornerShape(20.dp), color = Color.White) {
                Column(Modifier.padding(16.dp)) {
                    Text("January", fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                    Spacer(Modifier.height(10.dp))
                    val days = (1..31).toList()
                    days.chunked(7).forEach { week ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                            week.forEach { day ->
                                val isSelected = day == selectedDay
                                val dotColor = pickupDays[day]
                                Column(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) MintSurface else Color.Transparent)
                                        .clickable { selectedDay = day },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        "$day",
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) DarkForest else TextPrimary
                                    )
                                    if (dotColor != null) {
                                        Box(Modifier.size(5.dp).clip(CircleShape).background(dotColor))
                                    }
                                }
                            }
                            repeat(7 - week.size) { Spacer(Modifier.size(38.dp)) }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        LegendDot(EcoGreen, "Organic")
                        LegendDot(BlueTag, "Recycling")
                        LegendDot(OrangeTag, "General")
                    }
                }
            }
        }

        // Request New Pickup CTA
        item {
            Button(
                onClick = {
                    showWizard = !showWizard
                    wizardStep = 1
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EcoGreen)
            ) {
                Icon(if (showWizard) Icons.Rounded.Close else Icons.Rounded.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (showWizard) "Cancel Request" else "Schedule Pickup for Jan $selectedDay", fontWeight = FontWeight.SemiBold)
            }
        }

        // 2-Step Pickup Wizard (Matches Mockup 2!)
        if (showWizard) {
            item {
                Surface(shape = RoundedCornerShape(20.dp), color = Color.White) {
                    Column(Modifier.padding(18.dp)) {
                        if (wizardStep == 1) {
                            Text("Step 1: Select Waste Type", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Spacer(Modifier.height(8.dp))
                            categories.forEach { cat ->
                                Row(
                                    Modifier.fillMaxWidth().clickable { selectedCategory = cat }.padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(selected = selectedCategory == cat, onClick = { selectedCategory = cat })
                                    Spacer(Modifier.width(8.dp))
                                    Text(cat, fontSize = 15.sp)
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = { wizardStep = 2 },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EcoGreen)
                            ) { Text("Next") }
                        } else {
                            Text("Step 2: Enter Quantity", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Spacer(Modifier.height(14.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("$bagCount bags ($selectedCategory)", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                                Row {
                                    OutlinedButton(onClick = { if (bagCount > 1) bagCount-- }) { Text("-") }
                                    Spacer(Modifier.width(8.dp))
                                    OutlinedButton(onClick = { bagCount++ }) { Text("+") }
                                }
                            }
                            Spacer(Modifier.height(16.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(onClick = { wizardStep = 1 }, modifier = Modifier.weight(1f)) { Text("Back") }
                                Button(
                                    onClick = {
                                        onAddPickup("Jan $selectedDay", "08:00 AM - 10:00 AM", selectedCategory, bagCount)
                                        showWizard = false
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = DarkForest)
                                ) { Text("Confirm") }
                            }
                        }
                    }
                }
            }
        }

        item {
            Text("Upcoming Pickups", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }

        items(pickups, key = { it.id }) { pickup ->
            Surface(shape = RoundedCornerShape(18.dp), color = Color.White) {
                Row(
                    Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(color = MintSurface, shape = RoundedCornerShape(12.dp)) {
                        Text(pickup.date, color = DarkForest, fontWeight = FontWeight.Bold, modifier = Modifier.padding(12.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(pickup.time, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text(pickup.types.joinToString(" • "), fontSize = 12.sp, color = TextSecondary)
                    }
                    IconButton(onClick = { onDeletePickup(pickup) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Cancel", tint = TextSecondary)
                    }
                }
            }
        }
    }
}

@Composable
fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(5.dp))
        Text(label, fontSize = 11.sp, color = TextSecondary)
    }
}

// --- 4. MY COLLECTIONS & CHART SCREEN (Mockup 1) ---
@Composable
fun CollectionsHistoryScreen(
    itemsRecycled: Int,
    history: List<ScannedItem>,
    onScanClick: () -> Unit,
    onQuickAdd: (ScannedItem) -> Unit
) {
    var selectedDate by remember { mutableIntStateOf(20) }
    val dates = listOf(18, 19, 20, 21, 22)

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("My Collections", fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                dates.forEach { d ->
                    val active = d == selectedDate
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) EcoGreen else Color.White,
                        modifier = Modifier.clickable { selectedDate = d }
                    ) {
                        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$d", fontWeight = FontWeight.Bold, color = if (active) Color.White else TextPrimary)
                            Text("June", fontSize = 11.sp, color = if (active) Color.White else TextSecondary)
                        }
                    }
                }
            }
        }

        item {
            Text("$itemsRecycled items recycled overall", fontSize = 14.sp, color = TextSecondary)
            Spacer(Modifier.height(8.dp))
            Surface(shape = RoundedCornerShape(22.dp), color = Color.White, modifier = Modifier.fillMaxWidth().height(160.dp)) {
                Canvas(modifier = Modifier.fillMaxSize().padding(20.dp)) {
                    val pts = listOf(0.75f, 0.4f, 0.6f, 0.25f, 0.45f, 0.15f)
                    val stepX = size.width / (pts.size - 1)
                    val path = Path().apply {
                        moveTo(0f, size.height * pts.first())
                        for (i in 1 until pts.size) {
                            val px = (i - 1) * stepX
                            val py = size.height * pts[i - 1]
                            val cx = i * stepX
                            val cy = size.height * pts[i]
                            cubicTo((px + cx) / 2, py, (px + cx) / 2, cy, cx, cy)
                        }
                    }
                    drawPath(path, color = EcoGreen, style = Stroke(width = 6f, cap = StrokeCap.Round))
                }
            }
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = {
                        onQuickAdd(ScannedItem("Plastic Bottle", "Plastic", 2, 35, "0.25 kg", "Added manually", ItemVisualType.BOTTLE))
                    },
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = DarkForest)
                    Spacer(Modifier.width(6.dp))
                    Text("Add Bottle", color = DarkForest)
                }
                Button(
                    onClick = onScanClick,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EcoGreen)
                ) {
                    Text("Scan & Collect")
                }
            }
        }

        item { Text("Recent Items", fontWeight = FontWeight.Bold, fontSize = 16.sp) }

        items(history) { item ->
            Surface(shape = RoundedCornerShape(16.dp), color = Color.White) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(50.dp).clip(RoundedCornerShape(12.dp)).background(BgLight),
                        contentAlignment = Alignment.Center
                    ) {
                        ProductVectorGraphic(item.visualType, modifier = Modifier.size(40.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(item.name, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        Text("${item.category} • ${item.tip}", fontSize = 12.sp, color = TextSecondary)
                    }
                    Text("+${item.points} pts", fontWeight = FontWeight.Bold, color = EcoGreen)
                }
            }
        }
    }
}

// --- 5. PROFILE SCREEN ---
@Composable
fun ProfileScreen(
    userName: String,
    points: Int,
    itemsRecycled: Int,
    co2Grams: Int,
    onShowMessage: (String) -> Unit
) {
    val initials = userName.split(" ").mapNotNull { it.firstOrNull()?.uppercaseChar() }.take(2).joinToString("")
    var notificationsEnabled by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(16.dp))
        Box(
            modifier = Modifier.size(84.dp).clip(CircleShape).background(MintSurface),
            contentAlignment = Alignment.Center
        ) {
            Text(initials, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = DarkForest)
        }
        Spacer(Modifier.height(12.dp))
        Text(userName, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        Text("Eco Warrior • Level 4", fontSize = 13.sp, color = EcoGreen, fontWeight = FontWeight.SemiBold)

        Spacer(Modifier.height(22.dp))
        Surface(shape = RoundedCornerShape(20.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().padding(20.dp), horizontalArrangement = Arrangement.SpaceAround) {
                StatColumn("$points", "Points")
                StatColumn("$itemsRecycled", "Items")
                StatColumn("${co2Grams}g", "CO₂ Saved")
            }
        }

        Spacer(Modifier.height(16.dp))
        Surface(shape = RoundedCornerShape(20.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Pickup Reminders", fontWeight = FontWeight.Medium)
                    Switch(
                        checked = notificationsEnabled,
                        onCheckedChange = {
                            notificationsEnabled = it
                            onShowMessage(if (it) "Pickup reminders enabled" else "Pickup reminders muted")
                        }
                    )
                }
                HorizontalDivider(color = BgLight)
                TextButton(onClick = { onShowMessage("Share link copied for $userName!") }) {
                    Text("Invite Friends (+50 pts)", color = EcoGreen, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

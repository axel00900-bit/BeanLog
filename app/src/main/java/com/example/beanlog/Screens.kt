package com.example.beanlog

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.net.Uri
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.zIndex
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextAlign
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import coil.compose.AsyncImage
import com.example.beanlog.ui.theme.LatteVariant
import com.example.beanlog.ui.theme.LocalBeanPalette
import com.example.beanlog.ui.theme.OatMilk
import com.example.beanlog.ui.theme.BeanLogTipSurface
import com.example.beanlog.ui.theme.BeanLogFieldSurface
import com.example.beanlog.ui.theme.BeanLogNavButtonText
import com.example.beanlog.ui.theme.BeanLogNavButtonSurface
import com.example.beanlog.ui.theme.BeanLogPageTop
import com.example.beanlog.ui.theme.CoffeeCard
import com.example.beanlog.ui.theme.CoffeeCardText
import com.example.beanlog.ui.theme.CoffeeCream
import com.example.beanlog.ui.theme.DarkRoast
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val ROAST_LEVELS = listOf("Light", "Medium-Light", "Medium", "Medium-Dark", "Dark")

private enum class BeanIconAction { BEAN, ADD, EDIT, DELETE, SAVE }

/** BeanLog's shared coffee-themed action icons. */
@Composable
private fun BeanActionIcon(
    action: BeanIconAction,
    contentDescription: String?,
    modifier: Modifier = Modifier.size(24.dp),
    color: Color = Color.Unspecified
) {
    val iconColor = if (color == Color.Unspecified) DarkRoast else color
    when (action) {
        BeanIconAction.BEAN, BeanIconAction.ADD -> {
            Box(modifier, contentAlignment = Alignment.Center) {
                Image(
                    painter = painterResource(id = R.mipmap.bean_launcher_foreground),
                    contentDescription = contentDescription,
                    modifier = Modifier.fillMaxSize(),
                    colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(
                        iconColor
                    ),
                    contentScale = ContentScale.Fit
                )
                if (action == BeanIconAction.ADD) {
                    Canvas(Modifier.fillMaxSize()) {
                        val plus = Color(0xFFB98961)
                        drawLine(plus, androidx.compose.ui.geometry.Offset(size.width * .5f, size.height * .28f),
                            androidx.compose.ui.geometry.Offset(size.width * .5f, size.height * .72f),
                            size.width * .105f, cap = StrokeCap.Round)
                        drawLine(plus, androidx.compose.ui.geometry.Offset(size.width * .28f, size.height * .5f),
                            androidx.compose.ui.geometry.Offset(size.width * .72f, size.height * .5f),
                            size.width * .105f, cap = StrokeCap.Round)
                    }
                }
            }
        }
        BeanIconAction.EDIT -> Canvas(modifier) {
            val cream = iconColor
            rotate(-45f, pivot = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f)) {
                val w = size.width
                val h = size.height
                // Pencil point and long handle.
                val pencil = Path().apply {
                    moveTo(w * .39f, h * .39f)
                    lineTo(w * .61f, h * .39f)
                    lineTo(w * .61f, h * .78f)
                    lineTo(w * .50f, h * .96f)
                    lineTo(w * .39f, h * .78f)
                    close()
                }
                drawPath(pencil, cream)
                drawLine(iconColor, androidx.compose.ui.geometry.Offset(w * .50f, h * .84f),
                    androidx.compose.ui.geometry.Offset(w * .50f, h * .94f), w * .035f)
                // Round portafilter basket, rim and perforations.
                drawCircle(cream, radius = w * .235f, center = androidx.compose.ui.geometry.Offset(w * .50f, h * .25f))
                drawCircle(iconColor, radius = w * .185f, center = androidx.compose.ui.geometry.Offset(w * .50f, h * .25f))
                drawCircle(cream, radius = w * .145f, center = androidx.compose.ui.geometry.Offset(w * .50f, h * .25f), style = Stroke(width = w * .025f))
                for (row in 0..3) for (column in 0..3) {
                    val x = w * (.405f + column * .063f)
                    val y = h * (.155f + row * .063f)
                    drawCircle(cream, radius = w * .012f, center = androidx.compose.ui.geometry.Offset(x, y))
                }
                // Neck connecting the basket to the pencil-handle.
                drawRect(cream, topLeft = androidx.compose.ui.geometry.Offset(w * .43f, h * .43f),
                    size = androidx.compose.ui.geometry.Size(w * .14f, h * .055f))
            }
        }
        BeanIconAction.DELETE -> Canvas(modifier) {
            val cream = iconColor
            val w = size.width
            val h = size.height
            drawLine(cream, androidx.compose.ui.geometry.Offset(w * .20f, h * .27f),
                androidx.compose.ui.geometry.Offset(w * .80f, h * .27f), w * .085f, cap = StrokeCap.Round)
            drawLine(cream, androidx.compose.ui.geometry.Offset(w * .38f, h * .16f),
                androidx.compose.ui.geometry.Offset(w * .62f, h * .16f), w * .075f, cap = StrokeCap.Round)
            val bin = Path().apply {
                moveTo(w * .27f, h * .34f)
                lineTo(w * .33f, h * .86f)
                quadraticTo(w * .34f, h * .92f, w * .41f, h * .92f)
                lineTo(w * .59f, h * .92f)
                quadraticTo(w * .66f, h * .92f, w * .67f, h * .86f)
                lineTo(w * .73f, h * .34f)
                close()
            }
            drawPath(bin, cream, style = Stroke(width = w * .075f))
            drawLine(cream, androidx.compose.ui.geometry.Offset(w * .44f, h * .44f),
                androidx.compose.ui.geometry.Offset(w * .45f, h * .80f), w * .055f, cap = StrokeCap.Round)
            drawLine(cream, androidx.compose.ui.geometry.Offset(w * .56f, h * .44f),
                androidx.compose.ui.geometry.Offset(w * .55f, h * .80f), w * .055f, cap = StrokeCap.Round)
        }
        BeanIconAction.SAVE -> Canvas(modifier) {
            val cream = color
            val check = Path().apply {
                moveTo(size.width * .18f, size.height * .52f)
                lineTo(size.width * .42f, size.height * .75f)
                lineTo(size.width * .84f, size.height * .25f)
            }
            drawPath(check, cream, style = Stroke(width = size.width * .11f, cap = StrokeCap.Round))
        }
    }
}

/** Illustrated coffee bag placeholder for beans without a user photo. */
@Composable
private fun CoffeeBagIcon(modifier: Modifier = Modifier.size(64.dp)) {
    val labelColor = CoffeeCardText
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val outline = Color(0xFF4B3022)
        val bag = Color(0xFFE4C39D)
        val fold = Color(0xFFB98961)
        val label = labelColor

        // Main gusseted bag body.
        val body = Path().apply {
            moveTo(w * .23f, h * .20f)
            lineTo(w * .77f, h * .20f)
            lineTo(w * .83f, h * .88f)
            quadraticTo(w * .50f, h * .98f, w * .17f, h * .88f)
            close()
        }
        drawPath(body, bag)
        drawPath(body, outline, style = Stroke(width = w * .045f))

        // Folded/sealed top.
        val top = Path().apply {
            moveTo(w * .23f, h * .20f)
            lineTo(w * .27f, h * .08f)
            lineTo(w * .73f, h * .08f)
            lineTo(w * .77f, h * .20f)
            close()
        }
        drawPath(top, fold)
        drawPath(top, outline, style = Stroke(width = w * .04f))
        drawLine(outline, androidx.compose.ui.geometry.Offset(w * .29f, h * .15f),
            androidx.compose.ui.geometry.Offset(w * .71f, h * .15f), w * .025f)

        // Front label.
        drawRoundRect(label, topLeft = androidx.compose.ui.geometry.Offset(w * .29f, h * .36f),
            size = androidx.compose.ui.geometry.Size(w * .42f, h * .34f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * .035f, w * .035f))
        drawRoundRect(outline, topLeft = androidx.compose.ui.geometry.Offset(w * .29f, h * .36f),
            size = androidx.compose.ui.geometry.Size(w * .42f, h * .34f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * .035f, w * .035f),
            style = Stroke(width = w * .025f))

        // Small coffee bean emblem on the label.
        val bean = Path().apply {
            moveTo(w * .50f, h * .40f)
            cubicTo(w * .62f, h * .39f, w * .66f, h * .51f, w * .57f, h * .59f)
            cubicTo(w * .48f, h * .67f, w * .37f, h * .61f, w * .39f, h * .51f)
            cubicTo(w * .40f, h * .45f, w * .45f, h * .41f, w * .50f, h * .40f)
            close()
        }
        drawPath(bean, outline)
        drawLine(label, androidx.compose.ui.geometry.Offset(w * .57f, h * .42f),
            androidx.compose.ui.geometry.Offset(w * .45f, h * .60f), w * .018f, cap = StrokeCap.Round)

        // Subtle label rules.
        drawLine(fold, androidx.compose.ui.geometry.Offset(w * .37f, h * .75f),
            androidx.compose.ui.geometry.Offset(w * .63f, h * .75f), w * .025f, cap = StrokeCap.Round)
    }
}

private fun String.num() = replace(',', '.').toDoubleOrNull()

private fun canonicalCountryName(country: String): String {
    val cleaned = country.trim().substringAfterLast(",").trim()
    return when (cleaned.lowercase(Locale.ROOT)) {
        "danmark", "denmark" -> "Denmark"
        "españa", "espana", "spain" -> "Spain"
        "holland", "the netherlands", "netherlands" -> "Netherlands"
        "sverige", "sweden" -> "Sweden"
        else -> cleaned
    }
}

private fun countryFlag(country: String): String {
    val aliases = mapOf(
        "USA" to "US", "United States" to "US", "UK" to "GB", "England" to "GB",
        "South Korea" to "KR", "Czech Republic" to "CZ", "Vietnam" to "VN", "Ivory Coast" to "CI",
        "Danmark" to "DK", "Denmark" to "DK", "España" to "ES", "Espana" to "ES",
        "Spain" to "ES", "Holland" to "NL", "The Netherlands" to "NL", "Netherlands" to "NL",
        "Sverige" to "SE", "Sweden" to "SE"
    )
    val countryName = country.trim().substringAfterLast(",").trim()
    val code = aliases[countryName] ?: Locale.getISOCountries().firstOrNull {
        Locale("", it).getDisplayCountry(Locale.ENGLISH).equals(countryName, ignoreCase = true)
    } ?: return ""
    return code.uppercase().map { String(Character.toChars(0x1F1E6 + it.code - 65)) }.joinToString("")
}

/**
 * A softly tilted coffee-bean silhouette. The photo itself remains a normal image;
 * only its on-screen presentation is clipped to this shape.
 */
private val CoffeeBeanPhotoShape = GenericShape { size, _ ->
    moveTo(size.width * 0.52f, size.height * 0.02f)
    cubicTo(size.width * 0.82f, size.height * -0.01f,
        size.width * 1.02f, size.height * 0.22f,
        size.width * 0.95f, size.height * 0.50f)
    cubicTo(size.width * 0.89f, size.height * 0.75f,
        size.width * 0.68f, size.height * 0.98f,
        size.width * 0.43f, size.height * 0.97f)
    cubicTo(size.width * 0.17f, size.height * 0.96f,
        size.width * 0.01f, size.height * 0.76f,
        size.width * 0.04f, size.height * 0.49f)
    cubicTo(size.width * 0.07f, size.height * 0.22f,
        size.width * 0.28f, size.height * 0.04f,
        size.width * 0.52f, size.height * 0.02f)
    close()
}

/** Display a photo in BeanLog's coffee-bean silhouette with a subtle centre crease. */
@Composable
private fun BeanPhoto(path: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(CoffeeBeanPhotoShape)
            .border(1.dp, DarkRoast.copy(alpha = 0.38f), CoffeeBeanPhotoShape)
    ) {
        AsyncImage(
            model = File(path),
            contentDescription = "Coffee bean photo",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Canvas(Modifier.fillMaxSize()) {
            val crease = Path().apply {
                moveTo(size.width * 0.64f, size.height * 0.10f)
                cubicTo(size.width * 0.28f, size.height * 0.31f,
                    size.width * 0.73f, size.height * 0.66f,
                    size.width * 0.36f, size.height * 0.91f)
            }
            drawPath(
                crease,
                Color(0xFF2B1A12).copy(alpha = 0.28f),
                style = Stroke(width = size.width * 0.018f, cap = StrokeCap.Round)
            )
        }
    }
}

/**
 * Decode with sampling, then cap the longest edge at 1200 px and store a
 * moderately compressed JPEG. Returns null rather than crashing if the URI
 * cannot be read or the image cannot be decoded.
 */
private fun compressPickedImage(ctx: Context, uri: Uri): String? {
    var decoded: Bitmap? = null
    var scaled: Bitmap? = null
    var output: File? = null
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ctx.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val maxDimension = maxOf(bounds.outWidth, bounds.outHeight)
        var sampleSize = 1
        while (maxDimension / sampleSize > 2400) sampleSize *= 2

        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        decoded = ctx.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: return null

        val decodedBitmap = decoded ?: return null
        val decodedMax = maxOf(decodedBitmap.width, decodedBitmap.height)
        val scale = minOf(1f, 1200f / decodedMax.toFloat())
        val finalBitmap = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                decodedBitmap,
                (decodedBitmap.width * scale).toInt().coerceAtLeast(1),
                (decodedBitmap.height * scale).toInt().coerceAtLeast(1),
                true
            ).also { scaled = it }
        } else decodedBitmap

        output = File.createTempFile("bean_", ".jpg", ctx.filesDir)
        FileOutputStream(output).use { stream ->
            if (!finalBitmap.compress(Bitmap.CompressFormat.JPEG, 84, stream)) {
                throw IllegalStateException("Could not compress selected image")
            }
            stream.flush()
        }
        output.absolutePath
    } catch (_: Exception) {
        output?.delete()
        null
    } catch (_: OutOfMemoryError) {
        output?.delete()
        null
    } finally {
        if (scaled != null && scaled !== decoded) scaled?.recycle()
        decoded?.recycle()
    }
}

/** Delete only image files managed by BeanLog inside its private files directory. */
private fun deleteManagedPhoto(ctx: Context, path: String?) {
    if (path.isNullOrBlank()) return
    runCatching {
        val file = File(path)
        if (file.canonicalFile.parentFile == ctx.filesDir.canonicalFile &&
            file.name.startsWith("bean_") && file.extension.equals("jpg", ignoreCase = true)
        ) file.delete()
    }
}

@Composable
fun App(dao: BeanDao, initialBeanId: Long? = null, initialBagId: Long? = null, initialBrewId: Long? = null, darkMode: Boolean = false, navigationRequestId: Int = 0, onThemeChange: (Boolean) -> Unit = {}) {
    val nav = rememberNavController()
    val appContext = LocalContext.current
    LaunchedEffect(Unit) {
        appContext.filesDir.listFiles()?.filter {
            it.name.startsWith("brew_") && it.extension.equals("jpg", ignoreCase = true)
        }?.forEach { it.delete() }
    }
    LaunchedEffect(initialBeanId, initialBagId, initialBrewId, navigationRequestId) {
        if (initialBeanId != null) {
            nav.navigate("detail/$initialBeanId/false/${initialBagId ?: 0L}/${initialBrewId ?: 0L}") {
                popUpTo("list") { inclusive = false }
            }
        }
    }
    Box(
        modifier = Modifier.fillMaxSize().background(
            Brush.verticalGradient(colors = listOf(BeanLogPageTop, CoffeeCream))
        ),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.mipmap.bean_launcher_foreground),
            contentDescription = null,
            modifier = Modifier.size(3120.dp).alpha(0.12f),
            contentScale = ContentScale.Fit
        )
        CompositionLocalProvider(LocalContentColor provides DarkRoast) {
        NavHost(nav, startDestination = "list") {
            composable("list") {
                BeanList(dao, onOpen = { nav.navigate("detail/$it/false/0/0") },
                    onAdd = { nav.navigate("edit/0") },
                    onRoasters = { nav.navigate("roasters/${System.currentTimeMillis()}") },
                    onScale = { nav.navigate("scale") },
                    onInsights = { nav.navigate("insights") }, darkMode = darkMode, onThemeChange = onThemeChange)
            }
            composable("scale") { ScaleScreen(onBack = { nav.popBackStack() }) }
            composable("roasters/{session}") {
                RoasterDirectoryScreen(dao, onBack = { nav.popBackStack() })
            }
            composable("insights") {
                InsightsScreen(dao, onBack = { nav.popBackStack() }, onOpenCoffee = { beanId, _ ->
                    // Open the coffee detail with its bag list collapsed, not a specific bag's Brew history.
                    nav.navigate("detail/$beanId/false/0/0")
                })
            }
            composable("detail/{id}/{addBag}/{openBagId}/{openBrewId}") {
                val id = it.arguments!!.getString("id")!!.toLong()
                val addBag = it.arguments!!.getString("addBag")!!.toBoolean()
                val openBagId = it.arguments!!.getString("openBagId")!!.toLong().takeIf { value -> value > 0L }
                val openBrewId = it.arguments!!.getString("openBrewId")!!.toLong().takeIf { value -> value > 0L }
                DetailScreen(dao, id, autoOpenAddBag = addBag, openBagId = openBagId, openBrewId = openBrewId,
                    onEdit = { nav.navigate("edit/$id") }, onBack = { nav.popBackStack() })
            }
            composable("edit/{id}") {
                val id = it.arguments!!.getString("id")!!.toLong()
                EditScreen(dao, id, onDone = { savedId, isNew ->
                    nav.popBackStack()
                    if (isNew) nav.navigate("detail/$savedId/true/0/0")
                })
            }
        }
        }
    }
}




private data class TasteStat(val name: String, val likedWeight: Int, val totalWeight: Int) {
    val percent: Int get() = if (totalWeight == 0) 0 else (likedWeight * 100.0 / totalWeight).toInt()
}

private data class HistoryStat(val name: String, val count: Int, val percent: Int)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InsightsScreen(dao: BeanDao, onBack: () -> Unit, onOpenCoffee: (Long, Long?) -> Unit) {
    val beans by dao.observeAllBeans().collectAsState(emptyList())
    val bags by dao.observeAllBags().collectAsState(emptyList())
    val brews by dao.observeAllShots().collectAsState(emptyList())
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedTasteCategory by remember { mutableStateOf("Roaster") }
    val expandedHistory = remember { mutableStateListOf<String>() }
    var selectedHistoryDetail by remember { mutableStateOf<Pair<String, String>?>(null) }
    var selectedTasteDetail by remember { mutableStateOf<Pair<String, String>?>(null) }
    val bagsById = bags.associateBy { it.id }
    val bagsByBean = bags.groupBy { it.beanId }
    val brewsByBean = brews.groupBy { brew -> bagsById[brew.bagId]?.beanId }
    val tasteCategories = listOf(
        "Roaster" to { bean: Bean -> bean.roastery },
        "Variety" to { bean: Bean -> bean.variety },
        "Processing" to { bean: Bean -> bean.processing },
        "Farm" to { bean: Bean -> bean.farm },
        "Roast level" to { bean: Bean -> bean.roastLevel }
    )
    val tasteGroups = tasteCategories.mapNotNull { (category, valueOf) ->
        val totals = linkedMapOf<String, Pair<Int, Int>>()
        beans.forEach { bean ->
            val label = valueOf(bean).trim()
            if (label.isNotBlank()) {
                var liked = if (bean.liked) 3 else 0
                var total = if (bean.liked) 3 else 0
                (brewsByBean[bean.id] ?: emptyList()).forEach { brew ->
                    if (brew.liked != null) {
                        total += 1
                        if (brew.liked == true) liked += 1
                    }
                }
                if (total > 0) {
                    val previous = totals[label] ?: (0 to 0)
                    totals[label] = (previous.first + liked) to (previous.second + total)
                }
            }
        }
        val stats = totals.map { (name, weights) -> TasteStat(name, weights.first, weights.second) }
            .filter { it.totalWeight >= 5 }
            .sortedWith(compareByDescending<TasteStat> { it.percent }.thenByDescending { it.totalWeight })
        if (stats.isEmpty()) null else category to stats
    }
    val historyGroups = listOf(
        "Variety" to { bean: Bean -> bean.variety },
        "Roaster" to { bean: Bean -> bean.roastery },
        "Processing" to { bean: Bean -> bean.processing },
        "Farm" to { bean: Bean -> bean.farm },
        "Roast level" to { bean: Bean -> bean.roastLevel },
        "Origin" to { bean: Bean -> bean.origin }
    ).mapNotNull { (category, valueOf) ->
        val values = beans.map { valueOf(it).trim() }.filter { it.isNotBlank() }
        val total = values.size
        val stats = values.groupingBy { it }.eachCount().map { (name, count) ->
            HistoryStat(name, count, if (total == 0) 0 else (count * 100.0 / total).toInt())
        }.sortedWith(compareByDescending<HistoryStat> { it.count }.thenBy { it.name })
        if (stats.isEmpty()) null else category to stats
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("Coffee insights", style = MaterialTheme.typography.headlineSmall, color = DarkRoast) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back", tint = DarkRoast) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("What you like") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Coffee history") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Compare brews") })
            }
            if (selectedTab == 0) {
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        Text("Your taste profile", style = MaterialTheme.typography.titleLarge, color = DarkRoast)
                        Text("A bean Like counts as 3 votes. Each Brew rating counts as 1 vote.", style = MaterialTheme.typography.bodySmall, color = DarkRoast.copy(alpha = .76f))
                    }
                    item {
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            tasteCategories.forEach { (category, _) ->
                                FilterChip(
                                    selected = selectedTasteCategory == category,
                                    onClick = { selectedTasteCategory = category },
                                    label = { Text(category) }
                                )
                            }
                        }
                    }
                    val selectedStats = tasteGroups.firstOrNull { it.first == selectedTasteCategory }?.second.orEmpty()
                    if (selectedStats.isEmpty()) {
                        item { Text("No rated coffees in this category yet.", color = DarkRoast) }
                    } else {
                        item {
                            Card(colors = CardDefaults.cardColors(containerColor = LatteVariant), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(selectedTasteCategory, style = MaterialTheme.typography.titleMedium, color = DarkRoast)
                                    selectedStats.forEach { stat ->
                                        Column(
                                            Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small)
                                                .clickable { selectedTasteDetail = selectedTasteCategory to stat.name }
                                                .padding(vertical = 4.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                Text(stat.name, color = DarkRoast, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                                Text("${stat.percent}% liked · ${100 - stat.percent}% disliked", color = DarkRoast.copy(alpha = .78f), style = MaterialTheme.typography.labelMedium)
                                            }
                                            LinearProgressIndicator(
                                                progress = { stat.percent / 100f },
                                                modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
                                                color = Color(0xFF987052),
                                                trackColor = DarkRoast.copy(alpha = .12f)
                                            )
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                Text("${stat.totalWeight} votes", color = DarkRoast.copy(alpha = .68f), style = MaterialTheme.typography.labelSmall)
                                                Text("View coffees  ›", color = DarkRoast.copy(alpha = .72f), style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (selectedTab == 1) {
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        Text("Your coffee history", style = MaterialTheme.typography.titleLarge, color = DarkRoast)
                        Text("${beans.size} coffees recorded. Tap a value to see the coffees in that group.", style = MaterialTheme.typography.bodySmall, color = DarkRoast.copy(alpha = .76f))
                    }
                    if (historyGroups.isEmpty()) item { Text("Add coffees with variety, roaster or processing details to build your history.", color = DarkRoast) }
                    historyGroups.forEach { (category, stats) ->
                        item {
                            Card(colors = CardDefaults.cardColors(containerColor = LatteVariant), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Text(category, style = MaterialTheme.typography.titleMedium, color = DarkRoast, modifier = Modifier.weight(1f))
                                        if (stats.size > 4) {
                                            TextButton(
                                                onClick = {
                                                    if (expandedHistory.contains(category)) expandedHistory.remove(category)
                                                    else expandedHistory.add(category)
                                                },
                                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                                            ) { Text(if (expandedHistory.contains(category)) "Show less" else "See all") }
                                        }
                                    }
                                    (if (expandedHistory.contains(category)) stats else stats.take(4)).forEach { stat ->
                                        Column(
                                            Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small)
                                                .clickable { selectedHistoryDetail = category to stat.name }
                                                .padding(vertical = 4.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text(stat.name, color = DarkRoast, style = MaterialTheme.typography.bodyMedium)
                                                Text("${stat.percent}% · ${stat.count} coffees", color = DarkRoast.copy(alpha = .76f), style = MaterialTheme.typography.labelSmall)
                                            }
                                            LinearProgressIndicator(
                                                progress = { stat.percent / 100f },
                                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                                                color = Color(0xFF987052),
                                                trackColor = DarkRoast.copy(alpha = .12f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                BrewComparisonTab(brews = brews, bags = bags, beans = beans)
            }
        }
    }

    selectedTasteDetail?.let { (category, value) ->
        val valueOf: (Bean) -> String = when (category) {
            "Roaster" -> { bean -> bean.roastery }
            "Variety" -> { bean -> bean.variety }
            "Processing" -> { bean -> bean.processing }
            "Farm" -> { bean -> bean.farm }
            "Roast level" -> { bean -> bean.roastLevel }
            else -> { _ -> "" }
        }
        val matchingBeans = beans.filter { bean ->
            val matchesValue = valueOf(bean).trim().equals(value, ignoreCase = true)
            val brewVotes = (brewsByBean[bean.id] ?: emptyList()).filter { it.liked != null }
            matchesValue && (bean.liked || brewVotes.isNotEmpty())
        }
        AlertDialog(
            onDismissRequest = { selectedTasteDetail = null },
            title = { Text("$value · ${matchingBeans.size} coffees", color = DarkRoast) },
            text = {
                Column(
                    Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    if (matchingBeans.isEmpty()) {
                        Text("No rated coffees in this group yet.", color = DarkRoast)
                    }
                    matchingBeans.forEachIndexed { index, bean ->
                        val ratedBrews = (brewsByBean[bean.id] ?: emptyList()).filter { it.liked != null }
                        val likedVotes = (if (bean.liked) 3 else 0) +
                            ratedBrews.count { it.liked == true }
                        val totalVotes = (if (bean.liked) 3 else 0) + ratedBrews.size
                        Column(
                            Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small)
                                .clickable {
                                    val preferredBag = bags.filter { it.beanId == bean.id }
                                        .sortedWith(compareBy<Bag> { it.isFinished }.thenByDescending { it.lastBrewAtMillis }.thenByDescending { it.id })
                                        .firstOrNull()
                                    onOpenCoffee(bean.id, preferredBag?.id)
                                }
                                .padding(vertical = 5.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(bean.name.ifBlank { bean.roastery }, color = DarkRoast, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${bean.roastery} · $likedVotes liked / ${totalVotes - likedVotes} disliked votes",
                                color = DarkRoast.copy(alpha = .78f),
                                style = MaterialTheme.typography.bodySmall
                            )
                            val details = listOf(
                                "Origin" to bean.origin, "Farm" to bean.farm, "Variety" to bean.variety,
                                "Processing" to bean.processing, "Roast" to bean.roastLevel
                            ).filter { it.second.isNotBlank() }
                            if (details.isNotEmpty()) Text(details.joinToString(" · ") { "${it.first}: ${it.second}" }, color = DarkRoast.copy(alpha = .82f), style = MaterialTheme.typography.bodySmall)
                        }
                        if (index < matchingBeans.lastIndex) HorizontalDivider(color = DarkRoast.copy(alpha = .16f))
                    }
                }
            },
            confirmButton = { TextButton(onClick = { selectedTasteDetail = null }) { Text("Close") } },
            containerColor = CoffeeCream, titleContentColor = DarkRoast, textContentColor = DarkRoast
        )
    }

    selectedHistoryDetail?.let { (category, value) ->
        val matchingBeans = beans.filter { bean ->
            val field = when (category) {
                "Variety" -> bean.variety
                "Roaster" -> bean.roastery
                "Processing" -> bean.processing
                "Farm" -> bean.farm
                "Roast level" -> bean.roastLevel
                "Origin" -> bean.origin
                else -> ""
            }
            field.trim().equals(value, ignoreCase = true)
        }
        AlertDialog(
            onDismissRequest = { selectedHistoryDetail = null },
            title = { Text("$value · ${matchingBeans.size} coffees", color = DarkRoast) },
            text = {
                Column(
                    Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    matchingBeans.forEachIndexed { index, bean ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Column(
                                Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small)
                                    .clickable {
                                        val preferredBag = bags.filter { it.beanId == bean.id }
                                            .sortedWith(compareBy<Bag> { it.isFinished }.thenByDescending { it.lastBrewAtMillis }.thenByDescending { it.id })
                                            .firstOrNull()
                                        onOpenCoffee(bean.id, preferredBag?.id)
                                    }
                                    .padding(vertical = 5.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(bean.name.ifBlank { bean.roastery }, color = DarkRoast, style = MaterialTheme.typography.titleSmall)
                                Text(bean.roastery, color = DarkRoast.copy(alpha = .78f), style = MaterialTheme.typography.bodySmall)
                            }
                            val details = listOf(
                                "Origin" to bean.origin, "Farm" to bean.farm, "Variety" to bean.variety,
                                "Processing" to bean.processing, "Roast" to bean.roastLevel
                            ).filter { it.second.isNotBlank() }
                            if (details.isNotEmpty()) Text(details.joinToString(" · ") { "${it.first}: ${it.second}" }, color = DarkRoast.copy(alpha = .82f), style = MaterialTheme.typography.bodySmall)
                        }
                        if (index < matchingBeans.lastIndex) HorizontalDivider(color = DarkRoast.copy(alpha = .16f))
                    }
                }
            },
            confirmButton = { TextButton(onClick = { selectedHistoryDetail = null }) { Text("Close") } },
            containerColor = CoffeeCream, titleContentColor = DarkRoast, textContentColor = DarkRoast
        )
    }
}

// ---------- Danish roastery directory ----------
private data class RoasterLocation(
    val name: String,
    val address: String,
    val city: String,
    val type: String,
    val hours: String = ""
)

private data class RoasterLink(val label: String, val url: String)

private data class RoasterProfile(
    val name: String,
    val area: String,
    val country: String = "Denmark",
    val description: String,
    val instagram: String? = null,
    val website: String? = null,
    val locations: List<RoasterLocation> = emptyList(),
    val servedAt: List<RoasterLocation> = emptyList(),
    val aliases: List<String> = emptyList(),
    val awards: List<String> = emptyList(),
    val extraLinks: List<RoasterLink> = emptyList(),
    val note: String = "",
    val ectUrl: String? = null
)

private val ROASTERS = listOf(
    RoasterProfile(
        name = "La Cabra", area = "Aarhus · Copenhagen",
        description = "Founded in Aarhus in 2012 by Esben Piper. Light, clear Nordic-style roasting with a focus on origin and transparency. Also operates bakery cafés.",
        instagram = "https://www.instagram.com/lacabracoffee/", website = "https://lacabra.com",
        locations = listOf(
            RoasterLocation("Nordhavn", "Århusgade 118X, 2150", "Nordhavn, Denmark", "Café / coffee shop", "Mon–Fri 07:30–18:00 · Sat–Sun 08:00–17:00"),
            RoasterLocation("Møntergade", "Møntergade 3A, 1116", "Copenhagen K, Denmark", "Café / coffee shop", "Mon–Fri 08:00–18:00 · Sat–Sun 09:00–17:00"),
            RoasterLocation("Kampanilen", "Irma Pedersens Gade 120, 8000", "Aarhus C, Denmark", "Café / coffee shop", "Mon–Sat 08:00–18:00 · Sun 09:00–17:00"),
            RoasterLocation("Graven", "Graven 20, 8000", "Aarhus C, Denmark", "Café / coffee shop", "Mon–Sat 08:00–18:00 · Sun 09:00–17:00")
        ),
        aliases = listOf("La Cabra Coffee"),
        awards = listOf("Top 10 specialty cafés in Denmark — European Coffee Trip Awards 2025")
    ),
    RoasterProfile(
        name = "Stillers Coffee", area = "Aarhus",
        description = "Roastery, brew bar and coffee lab founded by Søren Stiller Markussen. He works directly with coffee farmers and producers, building long-term relationships and developing coffees in collaboration with them. The website includes brewing methods and guides for individual coffees. The shop also offers brewing equipment, education and coffee experiences.",
        instagram = "https://www.instagram.com/stillerscoffee/", website = "https://stillerscoffee.dk",
        locations = listOf(
            RoasterLocation("Klostergade", "Klostergade 32 E", "Aarhus C, Denmark", "Brew bar / shop / roastery", "Mon: Closed · Tue–Fri: 10:00–17:00 (shop purchases until 17:30) · Sat: 10:00–16:00 · Sun: Closed")
        ),
        aliases = listOf("Stillers", "Stillers coffee"),
        awards = listOf(
            "Søren Stiller Markussen — 2026: Best Barista in Denmark, Falstaff Nordic Coffee Awards",
            "Søren Stiller Markussen — 2022: Gold, Danish Barista Championship",
            "Søren Stiller Markussen — 2020: Bronze, Danish Brewers Cup",
            "Søren Stiller Markussen — 2018: Gold, Danish Brewers Cup",
            "Søren Stiller Markussen — 2017: Silver, Danish Barista Championship",
            "Søren Stiller Markussen — 2015: Gold, Danish Barista Championship",
            "Søren Stiller Markussen — 2014: Gold, Danish Barista Championship",
            "Søren Stiller Markussen — 2013: Silver, Danish Barista Championship",
            "Søren Stiller Markussen — 2011: Gold, Danish Latte Art Championship",
            "Søren Stiller Markussen — 2010: Gold, Danish Barista Championship",
            "Søren Stiller Markussen — 2008: Gold, Danish Barista Championship",
            "Søren Stiller Markussen — 2007: Gold, Danish Latte Art Championship",
            "Søren Stiller Markussen — 2007: Silver, Danish Barista Championship",
            "Søren Stiller Markussen — 2006: Silver, Danish Barista Championship",
            "Søren Stiller Markussen — 2022: 16th place, World Barista Championship, Melbourne",
            "Søren Stiller Markussen — 2018: 15th place, World Brewers Cup, Brazil",
            "Søren Stiller Markussen — 2015: 23rd place, World Barista Championship, Seattle",
            "Søren Stiller Markussen — 2015: Winner, Coffee Passion category, World of Coffee Events / CoffeeFilm Festival, Canada",
            "Søren Stiller Markussen — 2014: 25th place, World Barista Championship, Rimini",
            "Søren Stiller Markussen — 2011: 9th place, World of Latte Art",
            "Søren Stiller Markussen — 2010: 5th place finalist, World Barista Championship, London",
            "Søren Stiller Markussen — 2008: 6th place finalist, World Barista Championship, Copenhagen",
            "Søren Stiller Markussen — Gold, European Coffee Team Challenge, Italy (year not stated)",
            "Søren Stiller Markussen — 2007: Silver, VM Latte Art, Belgium",
            "Stillers Coffee — 2026: Overall National Winner – Denmark, Global Coffee Awards Europe; SL28 placed #5 in the Espresso / Single Origin Experimental category"
        )
    ),
    RoasterProfile(
        name = "Mood Coffee Roasters", area = "Aarhus",
        description = "Specialty coffee roaster based in Aarhus, sourcing tasty, traceable coffees and roasting them locally. Offers balanced medium roasts, clean and expressive light roasts, and fruit-forward coffees with more experimental flavour profiles. Also supplies cafés and businesses, with online coffee subscriptions and a local beanstore.",
        instagram = "https://www.instagram.com/moodcoffee_aarhus/", website = "https://moodcoffeeroasters.dk",
        locations = listOf(
            RoasterLocation(
                "Ankersgade", "Ankersgade 12B", "Aarhus C, Denmark", "Beanstore",
                "Tue 11:00–16:00 · Wed Closed · Thu 11:00–16:00 · Fri 11:00–16:00 · Sat 10:00–14:00 · Sun–Mon Closed"
            )
        ),
        servedAt = listOf(
            RoasterLocation("BIRK Kaffe", "Jægergårdsgade 5", "Aarhus C, Denmark", "Café serving Mood coffee")
        )
    ),
    RoasterProfile(
        name = "Berry & Bean", area = "Aarhus",
        description = "Aarhus-based coffee roaster and wholesaler offering freshly roasted coffee, tea, brewing equipment and coffee accessories for home and professional use. Also supplies cafés and businesses.",
        instagram = "https://www.instagram.com/berrybeandk/", website = "https://berrybean.dk",
        locations = listOf(
            RoasterLocation("KaffeMekka", "Bredskiftevej 22B, 8210", "Aarhus V, Denmark", "Shop / wholesale",
                "Mon–Fri 10:00–18:00 · Sat 10:00–14:00 · Sun Closed")
        ),
        servedAt = listOf(
            RoasterLocation("OS Kaffe og Vin", "M. P. Bruuns Gade 46B", "Aarhus C, Denmark", "Café serving Berry & Bean coffee")
        ),
        aliases = listOf("KaffeMekka", "Berry and Bean")
    ),
    RoasterProfile(
        name = "Coffee Collective", area = "Copenhagen · Frederiksberg · Aarhus",
        description = "Danish specialty coffee roaster founded in 2007, built around long-term relationships with coffee producers and its Direct Trade approach. Roasts carefully selected coffees with an emphasis on clarity, traceability and expressive flavours. Operates coffee shops in Copenhagen, Frederiksberg and Aarhus, and supplies selected café partners.",
        instagram = "https://www.instagram.com/coffeecollectif/", website = "https://coffeecollective.dk",
        locations = listOf(
            RoasterLocation("Godthåbsvej", "Godthåbsvej 34 B", "Frederiksberg, Denmark", "Roastery café"),
            RoasterLocation("Aarhus shop", "Guldsmedgade 13", "Aarhus, Denmark", "Coffee shop",
                "Mon–Fri 07:00–19:00 · Sat–Sun 08:00–19:00")
        ),
        servedAt = listOf(
            RoasterLocation("RS28 Kaffebar", "Ryesgade 28", "Aarhus, Denmark", "Café serving Coffee Collective coffee")
        ),
        aliases = listOf("Coffee Collective Aarhus"),
        awards = listOf("Klaus Thomsen — World Barista Champion 2006", "Casper Rasmussen — World Cup Tasters Champion 2008", "Sprudgie Awards — Best Packaging 2015", "Bernikow café — European Coffee Trip Awards 2025 top 10")
    ),
    RoasterProfile(
        name = "April Coffee Roasters", area = "Copenhagen",
        description = "Founded in 2016 by Patrik Rolf. Very light, delicate, tea-like coffees and close collaboration with coffee farms.",
        instagram = "https://www.instagram.com/aprilcoffeecph/",
        aliases = listOf("April Coffee"),
        awards = listOf("Danish Roasting Championship 2019", "World Brewers Cup — silver medal 2019", "Patrik Rolf — World Brewers Cup finalist 2022", "Café — European Coffee Trip Awards 2025 top 10"),
        note = ""
    ),
    RoasterProfile(
        name = "Prolog Coffee", area = "Copenhagen",
        description = "Founded in 2016 by Sebastian Quistorff and Jonas Gehl. Focuses on precise filter and espresso in a relaxed coffee bar.",
        instagram = "https://www.instagram.com/prologcoffee.cph/",
        locations = listOf(RoasterLocation("Høkerboderne", "Høkerboderne 16", "Copenhagen, Denmark", "Coffee bar")),
        awards = listOf("Prolog Coffee Bar — European Coffee Trip Awards 2025 top 10"),
        note = "Refshaleøen has been mentioned as a roasting area, but roasting-facility addresses are deliberately not recorded."
    ),
    RoasterProfile(
        name = "Impact Roasters", area = "Copenhagen",
        description = "Founded in 2015 by Daniel and Nidzara. Focuses on quality coffee from the Ethiopian highlands and development projects in southern Ethiopia.",
        instagram = "https://www.instagram.com/impact_roasters/",
        note = "Three Copenhagen locations were mentioned, but exact customer-facing addresses and which ones sell beans still need confirmation. Flintholm Allé café was listed in ECT Awards 2025 top 10."
    ),
    RoasterProfile(
        name = "Pontes Roastery & Coffee Bar", area = "Copenhagen",
        description = "Coffee bar opened in 2025 by Brian Christie and Andreas May. House espresso: Hidden Hour.",
        instagram = "https://www.instagram.com/pontes_coffee/",
        locations = listOf(RoasterLocation("Toftegårds Plads", "Toftegårds Plads 2", "Copenhagen, Denmark", "Coffee bar / roastery")),
        awards = listOf("European Coffee Trip Awards 2025 — top 10 specialty cafés in Denmark")
    ),
    RoasterProfile(
        name = "Kontra Coffee", area = "Copenhagen",
        description = "Sources high-quality coffee from sustainable and ethical suppliers.",
        instagram = "https://www.instagram.com/kontracoffee/",
        note = "Customer-facing address and further company details have not yet been collected."
    ),
    RoasterProfile(
        name = "Copenhagen Coffee Lab", area = "Copenhagen",
        description = "Described as a growing coffee wholesaler.",
        instagram = "https://www.instagram.com/cphcoffeelab/",
        note = "Customer-facing locations and additional company details have not yet been collected."
    ),
    RoasterProfile(
        name = "Aoife Coffee", area = "Aarhus",
        description = "Specialty coffee roaster founded in Ebeltoft in 2019, now based in Aarhus’ Latin Quarter. Focuses on carefully sourced coffees, including naturally processed beans, and serves espresso, V60 and batch brew at its café on Volden. The space is dog-friendly and community-driven, and the Aarhus location operates in partnership with Et Brød Bakery and Wine Collective Denmark.",
        instagram = "https://www.instagram.com/aoife.coffee/",
        website = "https://aoifecoffee.dk/",
        locations = listOf(
            RoasterLocation("Aoife Coffee", "Volden 21", "Aarhus C, Denmark", "Coffee shop / roastery", "Every day 10:00–17:00 (provisional)")
        ),
        awards = listOf(
            "European Coffee Trip Awards 2025 — Top 10 specialty cafés in Denmark",
            "Falstaff Coffee Guide Nordics 2026 — 91 points"
        )
    ),
    RoasterProfile(
        name = "Komma Kaffe", area = "Værløse",
        description = "Family-owned, founded in 2020 by Omar and Mathilde. Direct-trade specialty coffee from an organic-certified roastery.",
        note = "Approx. two employees according to the supplied information."
    ),
    RoasterProfile(
        name = "KaffeBrænderiet", area = "Charlottenlund",
        description = "A roastery whose café was listed among Denmark's top 10 specialty cafés at the European Coffee Trip Awards 2025.",
        awards = listOf("European Coffee Trip Awards 2025 top 10 specialty cafés in Denmark."),
        note = "Further company details, links and customer-facing address still needed."
    ),
    RoasterProfile(
        name = "Clever Coffee", area = "Odder",
        description = "Specialty coffee with a positive impact. Based in Odder since 2014, founded by Lars Frello. Certified B Corp; one coffee was reportedly purchased at 175% of the market price.",
        instagram = "https://www.instagram.com/clevercoffee/",
        note = "B Corp is a company certification, not a competition award."
    ),
    RoasterProfile(
        name = "Sydhavnskaffe", area = "Aarhus",
        description = "Aarhus-based specialty coffee roaster founded by Rasmus, a long-time coffee professional and former owner of RS28 Kaffebar. Roasts coffee in small batches, focusing on traceable sourcing, close relationships with coffee farms and responsible coffee trading. Offers whole beans through its webshop, subscriptions and local pickup, and supplies offices, cafés and restaurants.",
        instagram = "https://www.instagram.com/sydhavnskaffe/",
        website = "https://sydhavnskaffe.dk/",
        locations = listOf(
            RoasterLocation("Sydhavnskaffe", "Sydhavnsgade 7, Baggården", "Aarhus C, Denmark", "Roastery / shop",
                "Mon 11:00–16:00 · Tue Closed · Wed 11:00–16:00 · Thu Closed · Fri 11:00–16:00 · Sat–Sun Closed")
        ),
        servedAt = listOf(
            RoasterLocation("Syv Ni 13", "Kalkværksvej 5", "Aarhus C, Denmark", "Café serving Sydhavnskaffe coffee")
        ),
        aliases = listOf("Sydhavn Kaffe")
    ),
    RoasterProfile(
        name = "Lajmi Coffee Roasters", area = "Greater Aarhus · Sabro",
        description = "Family-founded Danish specialty coffee roastery established in 2020 by Zouhair and Sofian Lajmi. Focuses on freshly roasted specialty coffee, traceable sourcing and responsible relationships with producers and suppliers. Offers espresso and filter coffees, capsules, tasting boxes and subscriptions, and also supplies businesses. Provides coffee courses, equipment, machine servicing and professional guidance.",
        instagram = "https://www.instagram.com/lajmicoffee/",
        website = "https://lajmi.dk/",
        locations = listOf(
            RoasterLocation("Lajmi Coffee Roasters", "Skjoldhøjvej 39", "Sabro, Denmark", "Roastery / shop / coffee bar",
                "Mon–Fri 09:30–15:00 · Sat–Sun Closed")
        )
    ),
    RoasterProfile(
        name = "EUROPA Kaffe & Te", area = "Aarhus · Brabrand",
        description = "Danish coffee and tea company with its own roastery in Brabrand, established in 2019, and a flagship shop and coffee bar on Jægergårdsgade in Aarhus. Roasts selected coffees for private and business customers, with a focus on sourcing, roasting craft and sharing coffee knowledge.",
        instagram = "https://www.instagram.com/europakaffeogte.dk/",
        website = "https://europakaffeogte.dk",
        locations = listOf(
            RoasterLocation("Brabrand roastery", "Karen Blixens Boulevard 5", "Brabrand, Denmark", "Roastery"),
            RoasterLocation("Jægergårdsgade", "Jægergårdsgade 90A", "Aarhus C, Denmark", "Shop / coffee bar",
                "Mon–Fri 07:30–18:00 · Sat–Sun 10:00–15:00")
        ),
        servedAt = listOf(
            RoasterLocation("Behag Din Smag", "Slotsgade 16A", "Aalborg, Denmark", "Café serving EUROPA Kaffe & Te coffee",
                "Tue–Fri 07:15–17:00 · Sat 08:30–16:00 · Sun–Mon Closed")
        ),
        aliases = listOf("Europa Kaffe og Te", "EUROPA Kaffe og Te"),
        awards = listOf("EUROPA Kaffe & Te — 91 points, Falstaff Coffee Guide Nordics 2026")
    ),
    RoasterProfile(
        name = "Holy Bean Coffee Roasters", area = "Aarup · Funen",
        description = "Well-established, women-owned roastery on Funen, supplying several Odense cafés with single-origin coffees.",
        note = ""
    ),
    RoasterProfile(
        name = "Kaffe Lars", area = "Near Odense",
        description = "Traditional roaster slow-roasting since 1912, using a vintage German gas-powered drum roaster from 1941.",
        note = ""
    ),
    RoasterProfile(
        name = "Karma Kaffe", area = "Odense",
        description = "Says its coffee is roasted at one of Denmark's oldest roasteries, so it may not roast its own beans.",
        note = "Kept as a coffee brand candidate until its own-roasting status and customer-facing sales locations are confirmed."
    ),
    RoasterProfile(
        name = "Strandvejsristeriet", area = "Helsingør",
        description = "A roastery reported to supply the Lagoni coffee bar in Helsingør.",
        note = ""
    )
,
    // Portugal

    RoasterProfile(
        name = "Fábrica Coffee Roasters", area = "Lisbon", country = "Portugal",
        description = "Founded in 2015 and described as Portugal's first specialty roastery. Focuses on direct partnerships with farmers and roasting in Lisbon.",
        locations = listOf(
            RoasterLocation("Portas de Santo Antão", "R. das Portas de Santo Antão 136", "Lisbon, Portugal", "Coffee shop"),
            RoasterLocation("Rua do Comércio", "R. do Comércio 111", "Lisbon, Portugal", "Coffee shop")
        ),
        note = ""
    ),
    RoasterProfile(
        name = "Comete Coffee Roasters", area = "Lisbon", country = "Portugal",
        description = "Roaster and coffee shop known for light, Scandinavian-style roasts. Part of the specialty coffee movement since 2022, shipping across Portugal and Europe.",
        locations = listOf(RoasterLocation("Comete", "R. Dr. Almeida Amaral 15A", "Lisbon, Portugal", "Coffee shop / roastery")),
        note = "Entered the 2024 Best Coffee Roaster competition; no prize recorded."
    ),
    RoasterProfile(
        name = "Olisipo Coffee Roasters", area = "Lisbon", country = "Portugal",
        description = "Small-batch roaster focused on sustainable, seasonal specialty coffee, also supplying other specialty cafés. Founded by Antony Watson and Sofia Gonçalves.",
        locations = listOf(RoasterLocation("Olisipo", "Rua do Cruzeiro 84", "Lisbon, Portugal", "Coffee shop / roastery")),
        note = "Opening hours are unclear: reports mention Saturdays only, while map listings show weekday hours. Check before visiting."
    ),
    RoasterProfile(
        name = "Torra Roasting & Coffee", area = "Lisbon", country = "Portugal",
        description = "Lisbon specialty coffee roaster.",
        locations = listOf(RoasterLocation("Torra", "Tv. do Conde da Ponte 1", "Lisbon, Portugal", "Coffee shop")),
        note = "Entered the 2024 Best Coffee Roaster competition; no prize recorded."
    ),
    RoasterProfile(
        name = "Baobá Specialty Coffee Roasters", area = "Lisbon · Marvila", country = "Portugal",
        description = "Coffee sourced from its own farm in Brazil and roasted in Lisbon, with a farm-to-cup approach.",
        locations = listOf(
            RoasterLocation("Marvila roastery shop", "R. Zófimo Pedroso 18-22", "Marvila, Lisbon, Portugal", "Coffee shop / roastery"),
            RoasterLocation("Baobá Café Bica", "Rua de S. Paulo 256-258", "Lisbon, Portugal", "Coffee shop")
        ),
        note = ""
    ),
    RoasterProfile(
        name = "Simpli Coffee Roasters", area = "Lisbon · Picoas", country = "Portugal",
        description = "Founded in 2017. Sells its coffee in its own coffee shops alongside food.",
        locations = listOf(
            RoasterLocation("Picoas", "Av. Fontes Pereira de Melo 41", "Picoas, Lisbon, Portugal", "Coffee shop"),
            RoasterLocation("Braamcamp", "R. Braamcamp 64", "Lisbon, Portugal", "Coffee shop")
        ),
        note = ""
    ),
    RoasterProfile(
        name = "SoLo Brewing", area = "Lisbon", country = "Portugal",
        description = "Experimental coffee lab and brunch spot focused on creative roasting, origin transparency and sustainable practices. Sells beans, brewing accessories and roasting experiences, shipping to Portugal and Spain.",
        website = "https://solobrewing.pt",
        locations = listOf(RoasterLocation("SoLo Brewing", "R. Pinheiro Chagas 16B", "Lisbon, Portugal", "Coffee lab / brunch / coffee shop")),
        awards = listOf("Best Coffee Roaster in Portugal 2025 — Porto Coffee Week"),
        note = "Instagram still needs verification."
    ),
    RoasterProfile(
        name = "Unity Coffee Roasters", area = "Cascais · Oeiras", country = "Portugal",
        description = "Roastery using a Giesen roaster, with a flagship café in Cascais and an Oeiras café opened in December 2024.",
        awards = listOf("Finalist — Best Coffee Roaster in Portugal 2025, Porto Coffee Week"),
        note = ""
    ),
    RoasterProfile(
        name = "Buraca Roasters", area = "São Domingos de Rana", country = "Portugal",
        description = "Roastery and coffee shop with brunch, where visitors can watch the beans being roasted. Also supplies wholesale.",
        locations = listOf(RoasterLocation("Buraca", "Jardins do Buzano 148 A", "São Domingos de Rana, Portugal", "Coffee shop / roastery")),
        note = "Entered the 2024 Best Coffee Roaster competition; no prize recorded."
    ),
    RoasterProfile(
        name = "Senzu Coffee Roasters", area = "Porto", country = "Portugal",
        description = "High-end specialty coffee roaster focused on coffee education. Supplies Michelin-starred restaurants and collaborates with craft brewers and chocolate makers. Roasting is led by Diogo Amorim, who also teaches roasting; founded around 2017–2019, originally as Luso Coffee Roasters.",
        locations = listOf(RoasterLocation("Senzu", "Rua do Rosário 211", "Porto, Portugal", "Coffee shop / roastery")),
        awards = listOf("Portuguese Roaster of the Year 2023", "Best Coffee Roaster in Portugal 2024 — Porto Coffee Week", "Best Coffee Roaster — Lisbon Coffee Week (year to verify)"),
        note = ""
    ),
    RoasterProfile(
        name = "SO Coffee Roasters", area = "Porto · Lisbon", country = "Portugal",
        description = "Founded in Porto in 2019 by three friends. Design-led roastery and coffee shops in Porto and Lisbon, with beans sold online and a mission to make specialty coffee accessible.",
        locations = listOf(
            RoasterLocation("Sá de Noronha", "R. de Sá de Noronha 119", "Porto, Portugal", "Coffee shop / roastery"),
            RoasterLocation("Rua da Restauração", "Rua da Restauração 455", "Porto, Portugal", "Coffee shop")
        ),
        awards = listOf("Rui Pedrosa — Portuguese Barista Championship 2022", "Luiz Lahutte Motta — SCA Portugal Brewers Cup 2024"),
        note = "A Lisbon shop was also reported, but its address has not yet been supplied."
    ),
    RoasterProfile(
        name = "Combi Coffee Roasters", area = "Porto", country = "Portugal",
        description = "Porto specialty coffee roaster that opened a second, larger location with its roasting operation.",
        locations = listOf(RoasterLocation("Combi", "R. do Morgado de Mateus 29", "Porto, Portugal", "Coffee shop / roastery")),
        note = ""
    ),
    RoasterProfile(
        name = "7g Roaster", area = "Vila Nova de Gaia", country = "Portugal",
        description = "Specialty coffee roaster in Vila Nova de Gaia, across the river from Porto.",
        locations = listOf(
            RoasterLocation("Rua de França 10", "R. de França 10", "Vila Nova de Gaia, Portugal", "Coffee shop"),
            RoasterLocation("Rua de França 52", "R. de França 52", "Vila Nova de Gaia, Portugal", "Coffee shop")
        ),
        note = "Entered the 2024 Best Coffee Roaster competition; no prize recorded."
    ),
    RoasterProfile(
        name = "Al-Gharb Coffee Roasters", area = "Albufeira · Algarve", country = "Portugal",
        description = "Coffee shop and brunch restaurant bringing specialty coffee to the Algarve. Roasts on a hot-air (fluid-bed) roaster; co-founder and roast master is Henning Schlueter.",
        locations = listOf(RoasterLocation("Al-Gharb", "Beco do Sol 3", "Albufeira, Portugal", "Coffee shop / roastery / brunch")),
        awards = listOf("Best Challenge Roast — Porto Coffee Week Best Coffee Roaster Competition", "Finalist — Best Coffee Roaster in Portugal 2025"),
        note = ""
    ),
    RoasterProfile(
        name = "Clifftop Coffee Roasters", area = "Lagos · Algarve", country = "Portugal",
        description = "Specialty coffee roaster in the Algarve, shipping across Europe and describing itself as the region's only specialty roastery.",
        website = "https://clifftopcoffee.com",
        locations = listOf(RoasterLocation("LACO Business Hub", "LACO Business Hub, Chinicato", "Lagos, Portugal", "Roastery (visitor access limited)", "Open Tuesdays and on special occasions")),
        note = "Another specialty roastery operates in Albufeira. Awards and Instagram still need verification."
    ),
    // Benelux — Netherlands
    RoasterProfile(
        name = "DAK Coffee Roasters", area = "Amsterdam", country = "Netherlands",
        description = "Amsterdam specialty roaster with a strong focus on expressive coffees, sourcing and roasting. Its showroom offers coffee to drink and beans to take home.",
        website = "https://www.dakcoffeeroasters.com",
        locations = listOf(RoasterLocation("DAK Showroom", "Bellamyplein 16H, 1053 AS", "Amsterdam, Netherlands", "Showroom / coffee bar")),
        note = "The Nieuwendammerdijk roasting facility is not open to the public, so it is not listed as a customer-facing location."
    ),
    RoasterProfile(
        name = "Friedhats Coffee Roasters", area = "Amsterdam", country = "Netherlands",
        description = "Independent Amsterdam specialty roaster known for distinctive, carefully sourced coffees and a playful approach to roasting.",
        website = "https://friedhats.com",
        locations = listOf(RoasterLocation("Fuku Café", "Bos en Lommerweg 136, 1055 ED", "Amsterdam, Netherlands", "Coffee shop / retail")),
        note = "The roastery itself is not open for general visits; visits are arranged for wholesale accounts by appointment."
    ),
    RoasterProfile(
        name = "LOT61 Coffee Roasters", area = "Amsterdam · Leidschendam · Almere", country = "Netherlands",
        description = "Amsterdam-founded specialty coffee roaster with cafés, retail coffee and a dedicated roasting operation.",
        website = "https://lot61.com",
        locations = listOf(
            RoasterLocation("Centraal Station", "Oosterdoksstraat 4, 1011 DK", "Amsterdam, Netherlands", "Coffee shop"),
            RoasterLocation("Kinkerstraat", "Kinkerstraat 112, 1053 ED", "Amsterdam, Netherlands", "Coffee shop"),
            RoasterLocation("Hendrik Jacobszstraat", "Hendrik Jacobszstraat 18, 1075 PD", "Amsterdam, Netherlands", "Coffee shop"),
            RoasterLocation("Westfield", "Liguster 52, 2262 AC", "Leidschendam, Netherlands", "Coffee shop"),
            RoasterLocation("Almere", "Stationsplein 42, 1315 KT", "Almere, Netherlands", "Coffee shop")
        ),
        note = "The Archangelkade roasting address is not listed as a shop."
    ),
    RoasterProfile(
        name = "Rum Baba Coffee Roasters", area = "Amsterdam · Haarlem", country = "Netherlands",
        description = "Independent Amsterdam specialty roastery with a focus on carefully sourced coffees, expressive roast profiles and neighbourhood coffee bars.",
        website = "https://rumbaba.nl",
        locations = listOf(
            RoasterLocation("Elandsgracht", "Elandsgracht 134", "Amsterdam, Netherlands", "Brew bar / shop"),
            RoasterLocation("East", "Pretoriusstraat 15", "Amsterdam, Netherlands", "Bakery / coffee shop")
        ),
        note = "The Haarlem roastery is available for order pickup by appointment; it is not listed as a regular walk-in café."
    ),
    RoasterProfile(
        name = "Manhattan Coffee Roasters", area = "Rotterdam", country = "Netherlands",
        description = "Rotterdam specialty coffee roaster known for carefully selected lots and distinctive, modern roasting.",
        website = "https://manhattancoffeeroasters.com",
        note = "A Rotterdam base is listed by specialty-coffee directories, but a current public-facing shop address has not yet been confirmed."
    ),
    // Benelux — Belgium
    RoasterProfile(
        name = "Andy Roasters", area = "Antwerp", country = "Belgium",
        description = "Antwerp roaster founded by coffee professionals, roasting its own coffees and serving them in its cafés.",
        website = "https://andy-roasters.be",
        locations = listOf(
            RoasterLocation("Flagship Store", "Amerikalei 82, 2000", "Antwerp, Belgium", "Coffee shop"),
            RoasterLocation("Cafe Betty", "Belpairestraat 28, 2600", "Berchem, Antwerp, Belgium", "Coffee shop")
        )
    ),
    RoasterProfile(
        name = "Caffenation Specialty Coffee Roasters", area = "Antwerp", country = "Belgium",
        description = "Antwerp-born specialty roaster with a long-standing focus on freshly roasted coffee, espresso and filter.",
        website = "https://caffenation.be",
        locations = listOf(
            RoasterLocation("PAKT", "Lamorinièrestraat 161, 2018", "Antwerp, Belgium", "Coffee bar / roastery / offices"),
            RoasterLocation("City Centre", "Mechelsesteenweg 16, 2000", "Antwerp, Belgium", "Coffee bar")
        ),
        ectUrl = "https://europeancoffeetrip.com/roaster/caffenationroasteryandbarpakt-belgium/"
    ),
    RoasterProfile(
        name = "Wide Awake Coffee Roasters", area = "Brussels · Ixelles", country = "Belgium",
        description = "Brussels specialty coffee roaster with cafés focused on hospitality, carefully prepared coffee and a changing selection.",
        website = "https://wideawake.coffee",
        locations = listOf(
            RoasterLocation("Saint-Catherine", "Rue Sainte-Catherine 2, 1000", "Brussels, Belgium", "Flagship café / shop"),
            RoasterLocation("Flagey", "Rue Lesbroussart 34, 1050", "Ixelles, Belgium", "Espresso bar")
        ),
        note = "The roastery address at Parc Magellan, Rue de Ransbeek 230 1A, is not listed as a public shop.",
        ectUrl = "https://europeancoffeetrip.com/roaster/wideawakecoffee-bussels/"
    ),
    // Belgium — additional independent and traditional roasters (provisional entries)
    RoasterProfile(
        name = "Kolonel Coffee", area = "Antwerp", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Antwerp. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        website = "https://kolonelcoffee.be",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Normo Coffee", area = "Antwerp", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Antwerp. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        website = "https://normo.be",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Rush Rush Coffee Roasters", area = "Antwerp", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Antwerp. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        website = "https://rushrush.be",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Cross Roast", area = "Antwerp", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Antwerp. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        website = "https://crossroast.be",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Cuperus", area = "Antwerp", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Antwerp. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        website = "https://cuperus.be",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Koffie Verheyen", area = "Antwerp", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Antwerp. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Mattheus B", area = "Antwerp", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Antwerp. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "St Michel", area = "Antwerp", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Antwerp. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Koffiebranderij Kavus", area = "Antwerp", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Antwerp. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Golden Bean", area = "Antwerp", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Antwerp. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Café7", area = "Antwerp", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Antwerp. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Parlor Coffee Roasters", area = "Brussels", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Brussels. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        website = "https://parlor.coffee",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Belga & Co", area = "Brussels", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Brussels. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        website = "https://belga-co.be",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Corica", area = "Brussels", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Brussels. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        website = "https://corica.be",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Café Velvet", area = "Jodoigne", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Jodoigne. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Aksum Coffee House", area = "Brussels", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Brussels. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Javry", area = "Brussels", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Brussels. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        website = "https://javry.com",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Black Potion Coffee", area = "Brussels", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Brussels. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        website = "https://blackpotioncoffee.com",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Boo Coffee Roasters", area = "Brussels", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Brussels. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        website = "https://boocoffee.be",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Café Capitale", area = "Brussels", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Brussels. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        website = "https://cafecapitale.be",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Café Colombia", area = "Brussels", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Brussels. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        website = "https://cafecolombia.be",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Gust Coffee Roasters", area = "Beersel", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Beersel. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        website = "https://gust.coffee",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Natural Caffè", area = "Brussels", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Brussels. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Winok", area = "Brussels", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Brussels. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        website = "https://winok.be",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Santos Palace", area = "Brussels", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Brussels. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "MOK Coffee", area = "Brussels", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Brussels. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        website = "https://mokcoffee.be",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "WAY Coffee Roasters", area = "Ghent", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Ghent. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        website = "https://waycoffee.be",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Full Circle Coffee", area = "Ghent", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Ghent. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        website = "https://fullcircle.coffee",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Mokabon", area = "Ghent", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Ghent. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Café Labath", area = "Ghent", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Ghent. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Vandekerckhove's Koffiebranderij", area = "Ghent", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Ghent. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        website = "https://vandekerckhove-koffie.be",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Koffiebranderij De Draak", area = "Ghent", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Ghent. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Koffiebranderij Sao Paulo", area = "Ghent", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Ghent. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Drip Coffee", area = "Zottegem", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Zottegem. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Hoorens Koffie", area = "Zottegem", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Zottegem. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Viva Sara", area = "Vichte", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Vichte. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        website = "https://vivasara.be",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Maeskes Roem", area = "Moorsel", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Moorsel. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        website = "https://maeskesroem.be",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Maximiliaan", area = "Ghent", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Ghent. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "King's Koffie", area = "Ghent", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Ghent. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Madmum Coffee Roasters", area = "Leuven", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Leuven. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        website = "https://madmumcoffee.be",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "NAFT Coffee Roasters", area = "Leuven", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Leuven. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        website = "https://naft.coffee",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Onan", area = "Leuven", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Leuven. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "NAGA Coffee", area = "Rixensart", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Rixensart. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        website = "https://nagacoffee.be",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Ross Specialty Coffee Roastery", area = "Leuven", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Leuven. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Dees Koffiebranders", area = "Bruges", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Bruges. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        website = "https://dees.be",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Jolicoeur Coffee Roasters", area = "Mons", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Mons. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        website = "https://jolicoeur.be",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Matubu Coffee Roastery", area = "Bruges", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Bruges. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        website = "https://matubu.be",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Koffiebranderij Grymonprez", area = "Bruges", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Bruges. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Carantos", area = "Blankenberge", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Blankenberge. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        website = "https://carantos.be",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Brazila", area = "Bruges", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Bruges. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Two Oh Five", area = "Maasmechelen", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Maasmechelen. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        website = "https://twoohfive.be",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Delahaut", area = "Namur", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Namur. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Charles Liégeois", area = "Thimister", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Thimister. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        website = "https://charlesliegeois.com",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "2:AM Coffee", area = "Namur", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Namur. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "STYLE COFFEE", area = "Merchtem", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Merchtem. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Fabo Coffee Roasters", area = "Mol", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Mol. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Ray & Jules", area = "Hamme-Mille", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Hamme-Mille. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        website = "https://ray-jules.com",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Torrefactory", area = "Mont-Saint-Guibert", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Mont-Saint-Guibert. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        website = "https://torrefactory.coffee",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "De Witte Zwaan", area = "Lievegem", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Lievegem. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "My Father Coffee", area = "Aalst", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Aalst. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Sas Coffee", area = "Beerse", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Beerse. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Taeymans Coffee Roasters", area = "Minderhout", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Minderhout. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Monx Roasters", area = "Belgium", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Belgium. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "De Lou", area = "Pelt", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Pelt. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Stroobants Koffie", area = "Diest", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Diest. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        website = "https://stroobantskoffie.be",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    RoasterProfile(
        name = "Koffiebranderij Deprez", area = "Vichte", country = "Belgium",
        description = "Belgian coffee roaster or coffee-roasting business based in Vichte. The directory entry is included from the Belgian roaster review list; specific sourcing, roasting details and public-facing locations are being verified.",
        note = "Public retail address, Instagram and detailed profile information still need verification. This is a provisional directory entry."
    ),
    // Benelux — Luxembourg
    RoasterProfile(
        name = "Feierboun Coffeeroasters", area = "Luxembourg City · Bascharage", country = "Luxembourg",
        description = "Luxembourg specialty roaster established in 2020, producing single-farm coffees and specialty blends with an emphasis on responsible sourcing.",
        website = "https://www.feierboun.lu",
        locations = listOf(
            RoasterLocation("Luxembourg City Coffeeshop", "3 Rue des Bains, L-1212", "Luxembourg City, Luxembourg", "Coffee shop"),
            RoasterLocation("Roastery & Headquarters", "34 Boulevard J-F Kennedy, L-4930", "Bascharage, Luxembourg", "Roastery (by appointment)")
        )
    ),
    // Germany
    RoasterProfile(
        name = "Bonanza Coffee Roasters", area = "Berlin", country = "Germany",
        description = "Berlin specialty coffee pioneer, roasting since 2006 with an emphasis on clarity, precision and expressive coffees.",
        website = "https://bonanzacoffee.de",
        locations = listOf(
            RoasterLocation("Mitte", "Alte Schönhauser Straße 15, 10119", "Berlin, Germany", "Coffee shop"),
            RoasterLocation("Jägerstraße", "Jägerstraße 58–60, 10117", "Berlin, Germany", "Coffee shop"),
            RoasterLocation("Roastery", "Adalbertstraße 70, 10999", "Berlin, Germany", "Roastery café"),
            RoasterLocation("Oderberger", "Oderberger Straße 35, 10435", "Berlin, Germany", "Coffee shop")
        )
    ),
    RoasterProfile(
        name = "THE BARN Coffee Roasters", area = "Berlin · Munich", country = "Germany",
        description = "Berlin specialty coffee roaster founded in 2010, known for transparent sourcing, single-origin coffees and a network of cafés.",
        website = "https://thebarn.de",
        locations = listOf(
            RoasterLocation("Roastery", "Wattstraße 10–13, 13355", "Berlin, Germany", "Roastery (not open to the public)"),
            RoasterLocation("Mitte", "Auguststraße 58, 10119", "Berlin, Germany", "Coffee shop"),
            RoasterLocation("Rosenthaler Platz", "Weinbergsweg 1, 10119", "Berlin, Germany", "Coffee shop"),
            RoasterLocation("Hackescher Markt", "Neue Schönhauser Straße 12, 10178", "Berlin, Germany", "Coffee shop"),
            RoasterLocation("Neukölln", "Friedelstraße 27, 12047", "Berlin, Germany", "Coffee shop"),
            RoasterLocation("Checkpoint Charlie", "Friedrichstraße 215, 10969", "Berlin, Germany", "Coffee shop"),
            RoasterLocation("München Altstadt", "Tal 15, 80331", "Munich, Germany", "Coffee shop"),
            RoasterLocation("München Glockenbachviertel", "Müllerstraße 38, 80469", "Munich, Germany", "Coffee shop")
        ),
        note = "The Wattstraße production roastery is not open to the public; cafés are listed separately."
    ),
    RoasterProfile(
        name = "Five Elephant", area = "Berlin", country = "Germany",
        description = "Berlin specialty coffee roaster and bakery founded in 2010, combining carefully sourced coffee with a strong café and food programme.",
        website = "https://www.fiveelephant.com",
        locations = listOf(
            RoasterLocation("Mitte", "Alte Schönhauser Straße 14, 10119", "Berlin, Germany", "Coffee shop"),
            RoasterLocation("Kollwitz", "Kollwitzstraße 98, 10435", "Berlin, Germany", "Coffee shop"),
            RoasterLocation("Schwedter", "Schwedter Straße 11, 10119", "Berlin, Germany", "Coffee shop"),
            RoasterLocation("Kreuzberg", "Glogauer Straße 5, 10999", "Berlin, Germany", "Coffee shop / bakery")
        )
    ),
    RoasterProfile(
        name = "Flying Roasters", area = "Berlin", country = "Germany",
        description = "Berlin roastery sourcing directly from producing cooperatives, with a focus on organic coffee and fair working conditions.",
        website = "https://flyingroasters.de",
        locations = listOf(RoasterLocation("Kaffeeladen", "Hochstraße 34, 13357", "Berlin, Germany", "Coffee shop / retail"))
    ),
    RoasterProfile(
        name = "19grams Coffee Roasters", area = "Berlin", country = "Germany",
        description = "Berlin coffee roaster whose story began in Friedrichshain in 2002. Operates cafés where customers can drink coffee and buy freshly roasted beans.",
        website = "https://19grams.coffee",
        locations = listOf(
            RoasterLocation("Alex Roastery & Lab", "Karl-Liebknecht-Straße 13, 10178", "Berlin, Germany", "Roastery café / lab"),
            RoasterLocation("Boxi", "Boxhagener Straße 74, 10245", "Berlin, Germany", "Coffee shop"),
            RoasterLocation("Chaussee", "Chausseestraße 36, 10115", "Berlin, Germany", "Coffee shop"),
            RoasterLocation("Schlesi", "Schlesische Straße 38, 10997", "Berlin, Germany", "Coffee shop")
        )
    ),
    // Sweden
    RoasterProfile(
        name = "Drop Coffee Roasters", area = "Stockholm", country = "Sweden",
        description = "Independent Stockholm specialty roastery and café, roasting in small batches since 2013. Known for transparent sourcing and clear, bright roast profiles.",
        website = "https://www.dropcoffee.com",
        locations = listOf(RoasterLocation("Mariatorget Café", "Wollmar Yxkullsgatan 10, 118 50", "Stockholm, Sweden", "Coffee shop / roastery café")),
        awards = listOf("Silver medal — World Coffee Roasting Championship"),
        ectUrl = "https://europeancoffeetrip.com/roaster/dropcoffeeroasters/"
    ),
    RoasterProfile(
        name = "Koppi Roasters", area = "Helsingborg", country = "Sweden",
        description = "Specialty coffee roastery founded in 2007 by Anne Lunell and Charles Nystrand, working closely with coffee producers and roasting to highlight each coffee's origin.",
        website = "https://koppi.se",
        locations = listOf(RoasterLocation("Koppi Roastery", "Cindersgatan 8, 252 25", "Helsingborg, Sweden", "Roastery (visits by appointment)")),
        note = "The roastery is visited by appointment; no regular public café address is listed."
    )
)

private fun roasterBroadArea(roaster: RoasterProfile): String {
    val places = (listOf(roaster.area) + roaster.locations.map { it.city })
        .joinToString(" ").lowercase()
    return when (roaster.country.lowercase()) {
        "denmark" -> when {
            listOf("aarhus", "brabrand", "odder", "silkeborg", "herning").any { it in places } -> "Greater Aarhus"
            listOf("copenhagen", "frederiksberg", "nordhavn", "charlottenlund").any { it in places } -> "Greater Copenhagen"
            listOf("aalborg").any { it in places } -> "North Jutland"
            listOf("aarup", "odense", "funen").any { it in places } -> "Funen"
            listOf("helsingør", "værløse").any { it in places } -> "North Zealand"
            listOf("ebeltoft").any { it in places } -> "Djursland"
            else -> roaster.area.substringBefore("·").trim()
        }
        "portugal" -> when {
            listOf("lisbon", "lisboa", "oeiras", "cascais", "são domingos de rana").any { it in places } -> "Greater Lisbon"
            listOf("porto", "gaia", "vila nova de gaia").any { it in places } -> "Greater Porto"
            listOf("albufeira", "lagos", "algarve").any { it in places } -> "Algarve"
            else -> roaster.area.substringBefore("·").trim()
        }
        "netherlands" -> when {
            "amsterdam" in places || "leidschendam" in places || "almere" in places -> "Greater Amsterdam"
            "rotterdam" in places -> "Rotterdam"
            "haarlem" in places -> "Haarlem"
            else -> roaster.area.substringBefore("·").trim()
        }
        "belgium" -> when {
            "antwerp" in places || "antwerpen" in places || "berchem" in places -> "Antwerp"
            "brussels" in places || "ixelles" in places -> "Brussels"
            else -> roaster.area.substringBefore("·").trim()
        }
        "luxembourg" -> when {
            "luxembourg city" in places || "luxemburg-city" in places || "bascharage" in places -> "Luxembourg"
            else -> roaster.area.substringBefore("·").trim()
        }
        "germany" -> when {
            "berlin" in places -> "Berlin"
            "munich" in places || "münchen" in places -> "Munich"
            else -> roaster.area.substringBefore("·").trim()
        }
        "sweden" -> when {
            "stockholm" in places || "rosersberg" in places -> "Stockholm"
            "helsingborg" in places -> "Skåne"
            else -> roaster.area.substringBefore("·").trim()
        }
        else -> roaster.area.substringBefore("·").trim()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RoasterDirectoryScreen(dao: BeanDao, onBack: () -> Unit) {
    val context = LocalContext.current
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
    val beans by dao.beansWithLatestBag().collectAsState(emptyList())
    // Keep the directory's last search and filters when navigating away and reopening it.
    val directoryPrefs = remember(context) {
        context.getSharedPreferences("beanlog_roaster_directory", Context.MODE_PRIVATE)
    }
    val randomizedRoasters = remember { ROASTERS.shuffled() }
    var selectedRoaster by remember { mutableStateOf<RoasterProfile?>(null) }
    var search by remember { mutableStateOf(directoryPrefs.getString("search", "") ?: "") }
    var selectedCountry by remember { mutableStateOf(directoryPrefs.getString("country", "All countries") ?: "All countries") }
    var selectedArea by remember { mutableStateOf(directoryPrefs.getString("area", "All areas") ?: "All areas") }
    LaunchedEffect(search, selectedCountry, selectedArea) {
        directoryPrefs.edit()
            .putString("search", search)
            .putString("country", selectedCountry)
            .putString("area", selectedArea)
            .apply()
    }
    BackHandler(enabled = selectedRoaster != null) {
        selectedRoaster = null
    }
    var countryMenu by remember { mutableStateOf(false) }
    var areaMenu by remember { mutableStateOf(false) }
    val countries = remember(randomizedRoasters) {
        val canonical = randomizedRoasters.map { canonicalCountryName(it.country) }.distinct().sorted()
        val aliases = listOf("Denmark", "Danmark", "Spain", "España", "Netherlands", "Holland", "Sweden", "Sverige")
            .filter { alias -> canonical.any { canonicalCountryName(alias).equals(it, ignoreCase = true) } }
        listOf("All countries") + (canonical + aliases).distinct()
    }
    val areasForCountry = remember(randomizedRoasters, selectedCountry) {
        if (selectedCountry == "All countries") emptyList()
        else randomizedRoasters.filter { canonicalCountryName(it.country).equals(canonicalCountryName(selectedCountry), ignoreCase = true) }
            .map { roasterBroadArea(it) }
            .distinct()
            .sorted()
    }
    val visibleRoasters = randomizedRoasters.filter { roaster ->
        val countrySearchTerms = when (canonicalCountryName(roaster.country)) {
            "Denmark" -> listOf("Denmark", "Danmark")
            "Spain" -> listOf("Spain", "España", "Espana")
            "Netherlands" -> listOf("Netherlands", "Holland", "The Netherlands")
            "Sweden" -> listOf("Sweden", "Sverige")
            else -> listOf(roaster.country)
        }
        val matchesSearch = search.isBlank() || listOf(roaster.name, roaster.area, roaster.description)
            .any { it.contains(search.trim(), ignoreCase = true) } ||
            roaster.aliases.any { it.contains(search.trim(), ignoreCase = true) } ||
            countrySearchTerms.any { it.contains(search.trim(), ignoreCase = true) }
        val matchesCountry = selectedCountry == "All countries" ||
            canonicalCountryName(roaster.country).equals(canonicalCountryName(selectedCountry), ignoreCase = true)
        val matchesArea = selectedArea == "All areas" ||
            roasterBroadArea(roaster).equals(selectedArea, ignoreCase = true)
        matchesSearch && matchesCountry && matchesArea
    }

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            Surface(
                modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
                color = BeanLogNavButtonSurface,
                contentColor = BeanLogNavButtonText,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                shadowElevation = 8.dp
            ) {
                Surface(
                    onClick = onBack,
                    modifier = Modifier.fillMaxWidth().height(68.dp),
                    color = Color.Transparent,
                    contentColor = BeanLogNavButtonText
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back to My Beans")
                        Spacer(Modifier.width(8.dp))
                        Text("My Beans", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                title = { Text(selectedRoaster?.name ?: "Roasters", style = MaterialTheme.typography.headlineSmall) },
                navigationIcon = {
                    IconButton(onClick = { if (selectedRoaster != null) selectedRoaster = null else onBack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = DarkRoast)
                    }
                }
            )
        }
    ) { padding ->
        if (selectedRoaster == null) {
            LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                item {
                    Text("Discover coffee roasters", color = DarkRoast.copy(alpha = .78f),
                        style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = search, onValueChange = { search = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text("Search roasters or cities") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        colors = beanTextFieldColors()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.weight(1f)) {
                            OutlinedButton(
                                onClick = { countryMenu = true },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Public, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(selectedCountry, modifier = Modifier.weight(1f), maxLines = 1)
                                Icon(Icons.Default.ArrowDropDown, contentDescription = "Choose country")
                            }
                            DropdownMenu(expanded = countryMenu, onDismissRequest = { countryMenu = false }) {
                                countries.forEach { country ->
                                    DropdownMenuItem(
                                        text = { Text(country) },
                                        onClick = {
                                            selectedCountry = country
                                            selectedArea = "All areas"
                                            countryMenu = false
                                        }
                                    )
                                }
                            }
                        }
                        Box(Modifier.weight(1f)) {
                            OutlinedButton(
                                onClick = { if (selectedCountry != "All countries") areaMenu = true },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = selectedCountry != "All countries"
                            ) {
                                Icon(Icons.Default.LocationOn, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(selectedArea, modifier = Modifier.weight(1f), maxLines = 1)
                                Icon(Icons.Default.ArrowDropDown, contentDescription = "Choose area")
                            }
                            DropdownMenu(expanded = areaMenu, onDismissRequest = { areaMenu = false }) {
                                (listOf("All areas") + areasForCountry).forEach { area ->
                                    DropdownMenuItem(
                                        text = { Text(area) },
                                        onClick = { selectedArea = area; areaMenu = false }
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically) {
                        Text("${visibleRoasters.size} roasters", style = MaterialTheme.typography.titleSmall, color = DarkRoast)
                        Text("Random order", style = MaterialTheme.typography.labelSmall, color = DarkRoast.copy(alpha = .7f))
                    }
                }
                items(visibleRoasters, key = { it.name }) { roaster ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = LatteVariant, contentColor = DarkRoast),
                        border = BorderStroke(1.dp, DarkRoast.copy(alpha = .24f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                    ) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    roaster.name,
                                    modifier = Modifier.weight(1f).clickable {
                                        selectedRoaster = roaster
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = DarkRoast
                                )
                            }
                            Text("${roaster.area} · ${roaster.country}", style = MaterialTheme.typography.bodySmall, color = DarkRoast.copy(alpha = .72f))
                            Text(roaster.description, style = MaterialTheme.typography.bodyMedium, color = DarkRoast)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { selectedRoaster = roaster }) {
                                    Text("View profile")
                                    Icon(Icons.Default.ChevronRight, contentDescription = null)
                                }
                                if (roaster.instagram != null) {
                                    TextButton(
                                        onClick = { uriHandler.openUri(roaster.instagram) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                    ) { Text("Instagram ↗", style = MaterialTheme.typography.labelSmall) }
                                } else {
                                    Text("Instagram not added", style = MaterialTheme.typography.labelSmall,
                                        color = DarkRoast.copy(alpha = .7f))
                                }
                            }
                        }
                    }
                }
                if (visibleRoasters.isEmpty()) item {
                    Text("No roasters match this search.", modifier = Modifier.padding(20.dp), color = DarkRoast)
                }
            }
        } else {
            val roaster = selectedRoaster!!
            var showAwards by remember(roaster.name) { mutableStateOf(false) }
            val connectedBeans = beans.filter { row ->
                val name = row.bean.roastery.trim()
                name.equals(roaster.name, ignoreCase = true) ||
                    roaster.aliases.any { it.equals(name, ignoreCase = true) }
            }
            LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text("${roaster.area} · ${roaster.country}", color = DarkRoast.copy(alpha = .72f), style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(4.dp))
                    Text(roaster.description, color = DarkRoast, style = MaterialTheme.typography.bodyLarge)
                    if (roaster.awards.isNotEmpty()) {
                        TextButton(
                            onClick = { showAwards = !showAwards },
                            contentPadding = PaddingValues(horizontal = 0.dp, vertical = 2.dp)
                        ) {
                            Text("Awards & recognition (${roaster.awards.size})", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.width(4.dp))
                            Icon(if (showAwards) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (showAwards) "Collapse awards" else "Expand awards")
                        }
                        if (showAwards) Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            roaster.awards.forEach { award ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text("•", color = DarkRoast, style = MaterialTheme.typography.bodySmall)
                                    Text(award, modifier = Modifier.weight(1f), color = DarkRoast,
                                        style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                    if (roaster.note.isNotBlank()) {
                        Text(roaster.note, color = DarkRoast.copy(alpha = .78f), style = MaterialTheme.typography.bodySmall)
                    }
                    Text("Links", style = MaterialTheme.typography.titleMedium, color = DarkRoast)
                    if (roaster.instagram != null) {
                        TextButton(onClick = { uriHandler.openUri(roaster.instagram) }) {
                            Text("Instagram ↗")
                        }
                    }
                    if (roaster.website != null) {
                        TextButton(onClick = { uriHandler.openUri(roaster.website) }) {
                            Text("Website ↗")
                        }
                    }
                    // European Coffee Trip links are retained in RoasterProfile. Add
                    // the UI back once profile URLs can be verified systematically.
                    roaster.extraLinks.forEach { link ->
                        TextButton(onClick = { uriHandler.openUri(link.url) }) { Text("${link.label} ↗") }
                    }
                    Text("Locations (${roaster.locations.size})", style = MaterialTheme.typography.titleMedium, color = DarkRoast)
                    Text("Opening hours can change, including on holidays. Please check the roastery’s official website or social media before visiting.", style = MaterialTheme.typography.bodySmall, color = DarkRoast.copy(alpha = .72f))
                    if (roaster.locations.isEmpty()) {
                        Text("Customer-facing addresses still need to be added.", color = DarkRoast.copy(alpha = .7f))
                    }
                }
                items(roaster.locations) { location ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = LatteVariant),
                        border = BorderStroke(1.dp, DarkRoast.copy(alpha = .2f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(location.name, style = MaterialTheme.typography.titleSmall, color = DarkRoast)
                            Text(location.type, style = MaterialTheme.typography.labelSmall, color = DarkRoast.copy(alpha = .7f))
                            Text(location.address, color = DarkRoast)
                            Text(location.city, color = DarkRoast)
                            if (location.hours.isNotBlank()) Text(location.hours, style = MaterialTheme.typography.bodySmall, color = DarkRoast)
                            TextButton(onClick = {
                                val query = Uri.encode("${location.address}, ${location.city}")
                                uriHandler.openUri("https://www.google.com/maps/search/?api=1&query=$query")
                            }) {
                                Icon(Icons.Default.Map, contentDescription = null)
                                Spacer(Modifier.width(5.dp))
                                Text("Open in Maps")
                            }
                        }
                    }
                }
                if (roaster.servedAt.isNotEmpty()) {
                    item {
                        Text("Served at", style = MaterialTheme.typography.titleMedium, color = DarkRoast)
                        Text("Selected cafés confirmed to serve this roaster’s coffee.", style = MaterialTheme.typography.bodySmall, color = DarkRoast.copy(alpha = .72f))
                    }
                    items(roaster.servedAt) { cafe ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = LatteVariant),
                            border = BorderStroke(1.dp, DarkRoast.copy(alpha = .2f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(cafe.name, style = MaterialTheme.typography.titleSmall, color = DarkRoast)
                                Text(cafe.type, style = MaterialTheme.typography.labelSmall, color = DarkRoast.copy(alpha = .7f))
                                Text(cafe.address, color = DarkRoast)
                                Text(cafe.city, color = DarkRoast)
                                TextButton(onClick = {
                                    val query = Uri.encode("${cafe.address}, ${cafe.city}")
                                    uriHandler.openUri("https://www.google.com/maps/search/?api=1&query=$query")
                                }) {
                                    Icon(Icons.Default.Map, contentDescription = null)
                                    Spacer(Modifier.width(5.dp))
                                    Text("Open in Maps")
                                }
                            }
                        }
                    }
                }
                item {
                    Text("Your coffees from this roaster", style = MaterialTheme.typography.titleMedium, color = DarkRoast)
                    if (connectedBeans.isEmpty()) {
                        Text("No coffees linked yet.", color = DarkRoast.copy(alpha = .7f))
                    } else {
                        connectedBeans.forEach { row ->
                            TextButton(onClick = { }) {
                                Text(row.bean.name.ifBlank { row.bean.roastery }, color = DarkRoast)
                            }
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun SectionSwitchBar(
    label: String,
    isRoasters: Boolean,
    onClick: () -> Unit,
    onAdd: (() -> Unit)? = null,
    onScale: (() -> Unit)? = null
) {
    Surface(
        modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
        color = BeanLogNavButtonSurface,
        contentColor = BeanLogNavButtonText,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(
            topStart = 22.dp,
            topEnd = 22.dp
        ),
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(78.dp)
                .padding(horizontal = 18.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Roasters stays on the left.
            Surface(
                onClick = onClick,
                modifier = Modifier.weight(1f).fillMaxHeight(),
                color = Color.Transparent,
                contentColor = BeanLogNavButtonText
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.Storefront, contentDescription = "Roasters", modifier = Modifier.size(23.dp))
                    Spacer(Modifier.height(3.dp))
                    Text("Roasters", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
            }

            // The central add action is intentionally the most prominent control.
            Box(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                if (onAdd != null) {
                    Surface(
                        onClick = onAdd,
                        modifier = Modifier.size(58.dp),
                        shape = CircleShape,
                        color = BeanLogNavButtonText,
                        contentColor = BeanLogNavButtonSurface,
                        shadowElevation = 3.dp
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Add, contentDescription = "Add bean", modifier = Modifier.size(30.dp))
                        }
                    }
                }
            }

            // Scale stays on the right.
            Surface(
                onClick = { onScale?.invoke() },
                modifier = Modifier.weight(1f).fillMaxHeight(),
                color = Color.Transparent,
                contentColor = BeanLogNavButtonText
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.Scale, contentDescription = "Scale", modifier = Modifier.size(23.dp))
                    Spacer(Modifier.height(3.dp))
                    Text("Scale", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
            }
        }
    }
}

// ---------- List ----------
private enum class BeanSortOption(val label: String) {
    ROAST_DATE("Roast date"),
    RECENTLY_ADDED("Recently added"),
    RECENTLY_BREWED("Recently brewed"),
    NAME("Name")
}
private fun sortBeanRows(
    beans: List<BeanWithLatestBag>,
    sortOption: BeanSortOption,
    ascending: Boolean
): List<BeanWithLatestBag> {
    val bySelectedOption = when (sortOption) {
        BeanSortOption.ROAST_DATE -> beans.sortedWith(Comparator { a, b ->
            val da = a.latestRoastDate
            val db = b.latestRoastDate
            when {
                da.isNullOrBlank() && !db.isNullOrBlank() -> 1
                !da.isNullOrBlank() && db.isNullOrBlank() -> -1
                else -> {
                    val comparison = (da ?: "").compareTo(db ?: "")
                    if (ascending) comparison else -comparison
                }
            }
        })
        BeanSortOption.RECENTLY_ADDED -> beans.sortedWith(
            compareBy<BeanWithLatestBag> { if (ascending) it.bean.id else -it.bean.id }
                .thenBy { it.bean.name.lowercase() }
        )
        BeanSortOption.RECENTLY_BREWED -> beans.sortedWith(Comparator { a, b ->
            val aHasBrew = a.latestBrewAtMillis > 0L
            val bHasBrew = b.latestBrewAtMillis > 0L
            when {
                !aHasBrew && bHasBrew -> 1
                aHasBrew && !bHasBrew -> -1
                !aHasBrew && !bHasBrew -> a.bean.name.compareTo(b.bean.name, ignoreCase = true)
                else -> {
                    val comparison = a.latestBrewAtMillis.compareTo(b.latestBrewAtMillis)
                    if (ascending) comparison else -comparison
                }
            }
        })
        BeanSortOption.NAME -> {
            val byName = compareBy<BeanWithLatestBag> { it.bean.name.lowercase() }
                .thenBy { it.bean.roastery.lowercase() }
            beans.sortedWith(if (ascending) byName else byName.reversed())
        }
    }
    return bySelectedOption.sortedBy { if (it.openBagCount > 0) 0 else 1 }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BeanList(dao: BeanDao, onOpen: (Long) -> Unit, onAdd: () -> Unit, onRoasters: () -> Unit, onScale: () -> Unit, onInsights: () -> Unit, darkMode: Boolean, onThemeChange: (Boolean) -> Unit) {
    val beans by dao.beansWithLatestBag().collectAsState(emptyList())
    val context = LocalContext.current
    val sortPrefs = remember(context) { context.getSharedPreferences("beanlog_settings", Context.MODE_PRIVATE) }
    var sortOption by remember(sortPrefs) {
        mutableStateOf(runCatching { BeanSortOption.valueOf(sortPrefs.getString("bean_sort_option", BeanSortOption.ROAST_DATE.name)!!) }.getOrDefault(BeanSortOption.ROAST_DATE))
    }
    // Recently added defaults to newest first; Name defaults to A–Z.
    var ascending by remember(sortPrefs) { mutableStateOf(sortPrefs.getBoolean("bean_sort_ascending", false)) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var settingsOpen by remember { mutableStateOf(false) }
    var remindersOn by remember { mutableStateOf(shotRemindersEnabled(context)) }
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val scope = rememberCoroutineScope()
    var backupMessage by remember { mutableStateOf<String?>(null) }
    var restoreError by remember { mutableStateOf<String?>(null) }
    var pendingBackup by remember { mutableStateOf<BackupContents?>(null) }
    var pendingPreview by remember { mutableStateOf<BackupPreview?>(null) }
    var restoreBusy by remember { mutableStateOf(false) }
    val createBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) scope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val output = context.contentResolver.openOutputStream(uri)
                        ?: error("Could not open the selected location.")
                    output.use { BeanLogBackup.write(dao, it) }
                }
            }
            backupMessage = if (result.isSuccess) "Your BeanLog backup was saved successfully." else
                "The backup could not be created: ${result.exceptionOrNull()?.localizedMessage ?: "unknown error"}"
        }
    }
    val openBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) scope.launch {
            val result = runCatching {
                val parsed = withContext(Dispatchers.IO) {
                    val input = context.contentResolver.openInputStream(uri)
                        ?: error("Could not open the selected backup.")
                    input.use { BeanLogBackup.read(it) }
                }
                val mergePreview = withContext(Dispatchers.IO) {
                    BeanLogBackup.previewMerge(dao, parsed.second)
                }
                mergePreview to parsed.second
            }
            result.onSuccess { (preview, contents) ->
                pendingPreview = preview
                pendingBackup = contents
            }.onFailure {
                restoreError = it.localizedMessage ?: "This file could not be read as a BeanLog backup."
            }
        }
    }

    val sortedBeans = remember(beans, sortOption, ascending) {
        sortBeanRows(beans, sortOption, ascending)
            .map { Triple(it.bean, it.openBagCount, it.bean.liked) }
    }
    val inactiveBeans = remember(sortedBeans) { sortedBeans.filter { it.second == 0 } }
    var inactiveBeanIndex by remember(inactiveBeans.map { it.first.id }) { mutableIntStateOf(0) }
    LaunchedEffect(inactiveBeans.size) {
        if (inactiveBeanIndex >= inactiveBeans.size) inactiveBeanIndex = 0
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                modifier = Modifier.height(120.dp),
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                title = {
                    Text("My Beans", style = MaterialTheme.typography.headlineMedium)
                },
                actions = {
                    IconButton(onClick = onInsights) {
                        Icon(Icons.Default.BarChart, "Taste and coffee history", tint = DarkRoast)
                    }
                    IconButton(onClick = { settingsOpen = true }) {
                        Icon(Icons.Default.Settings, "Settings", tint = DarkRoast)
                    }
                }
            )
        },
        bottomBar = {
            SectionSwitchBar(label = "Roasters", isRoasters = false, onClick = onRoasters, onAdd = onAdd, onScale = onScale)
        }
    ) { pad ->
        LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                    OutlinedButton(onClick = { sortMenuExpanded = true }) {
                        Text("Sort: ${sortOption.label} ${if (ascending) "↑" else "↓"}")
                        Icon(Icons.Default.ArrowDropDown, contentDescription = "Choose sort order")
                    }
                    DropdownMenu(
                        expanded = sortMenuExpanded,
                        onDismissRequest = { sortMenuExpanded = false }
                    ) {
                        BeanSortOption.entries.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text(option.label + if (sortOption == option) {
                                        " ${if (ascending) "↑" else "↓"}"
                                    } else "")
                                },
                                onClick = {
                                    if (sortOption == option) {
                                        ascending = !ascending
                                    } else {
                                        sortOption = option
                                        ascending = option == BeanSortOption.NAME
                                    }
                                    sortPrefs.edit()
                                        .putString("bean_sort_option", sortOption.name)
                                        .putBoolean("bean_sort_ascending", ascending)
                                        .apply()
                                    sortMenuExpanded = false
                                },
                                leadingIcon = {
                                    if (sortOption == option) {
                                        Icon(Icons.Default.Check, contentDescription = "Selected")
                                    }
                                }
                            )
                        }
                    }
                }
            }
            items(sortedBeans.filter { it.second > 0 }, key = { it.first.id }) { (b, count, beanLiked) ->
                BeanHomeCard(b, count, beanLiked, onOpen)
            }
            if (inactiveBeans.isNotEmpty()) {
                item(key = "inactive-bean-index") {
                    InactiveBeanIndex(
                        beans = inactiveBeans,
                        selectedIndex = inactiveBeanIndex,
                        onSelect = { inactiveBeanIndex = it },
                        onOpen = onOpen
                    )
                }
            }
        }
    }
    if(settingsOpen) AlertDialog(
        onDismissRequest={settingsOpen=false},
        title={Text("Settings")},
        text={Column(verticalArrangement=Arrangement.spacedBy(10.dp)){
            Row(verticalAlignment=Alignment.CenterVertically){
                Text("Dark appearance",modifier=Modifier.weight(1f))
                Switch(checked=darkMode,onCheckedChange=onThemeChange)
            }
            HorizontalDivider()
            Row(verticalAlignment=Alignment.CenterVertically){
                Text("Brew feedback reminder (30 min)",modifier=Modifier.weight(1f))
                Switch(checked=remindersOn,onCheckedChange={enabled->
                    remindersOn=enabled
                    setShotRemindersEnabled(context,enabled)
                    if(enabled && Build.VERSION.SDK_INT>=33 &&
                        ContextCompat.checkSelfPermission(context,Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)
                        notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                })
            }
            Text("When enabled, BeanLog asks whether you liked each brew 30 minutes after it is saved. Notifications must also be allowed by Android.",style=MaterialTheme.typography.bodySmall)
            HorizontalDivider()
            Text("Backup & Restore",style=MaterialTheme.typography.titleMedium,color=DarkRoast)
            Text("Save your beans, bags, brew history, notes and coffee photos in one backup file.",style=MaterialTheme.typography.bodySmall)
            OutlinedButton(
                onClick={
                    settingsOpen=false
                    val filename="BeanLog-backup-${SimpleDateFormat("yyyyMMdd-HHmm",Locale.US).format(Date())}.zip"
                    createBackupLauncher.launch(filename)
                },
                modifier=Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Backup,contentDescription=null)
                Spacer(Modifier.width(8.dp))
                Text("Back up BeanLog")
            }
            OutlinedButton(
                onClick={
                    settingsOpen=false
                    openBackupLauncher.launch(arrayOf("application/zip","application/octet-stream"))
                },
                modifier=Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Restore,contentDescription=null)
                Spacer(Modifier.width(8.dp))
                Text("Restore from backup")
            }
            Text("Choose a location such as your phone, Google Drive, Dropbox or another file service.",style=MaterialTheme.typography.bodySmall)
        }},
        confirmButton={TextButton(onClick={settingsOpen=false}){Text("Done")}}
    )
    pendingBackup?.let { contents ->
        val preview = pendingPreview
        if (preview != null) AlertDialog(
            onDismissRequest={if(!restoreBusy){pendingBackup=null;pendingPreview=null}},
            title={Text("Restore BeanLog backup?",color=DarkRoast)},
            text={
                Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Text("This backup contains:")
                    Text("• ${preview.beans} coffee beans")
                    Text("• ${preview.bags} coffee bags")
                    Text("• ${preview.shots} brews")
                    Text("Choose how to restore this data.")
                    Text(
                        "Merge will add ${preview.beansToAdd} beans, ${preview.bagsToAdd} bags and ${preview.shotsToAdd} brews. Existing matches will be skipped.",
                        style=MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "Replace permanently clears your current beans, bags and brew history, then restores all ${preview.beans} beans, ${preview.bags} bags and ${preview.shots} brews from this backup.",
                        style=MaterialTheme.typography.bodySmall
                    )
                    if(restoreBusy) LinearProgressIndicator(Modifier.fillMaxWidth())
                }
            },
            confirmButton={
                Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                    TextButton(enabled=!restoreBusy,onClick={
                        restoreBusy=true
                        scope.launch {
                            val result=runCatching {
                                withContext(Dispatchers.IO) { BeanLogBackup.restore(context,dao,contents,false) }
                            }
                            restoreBusy=false
                            pendingBackup=null;pendingPreview=null
                            backupMessage=result.fold(
                                { "Merge complete: added ${it.beansAdded} beans, ${it.bagsAdded} bags and ${it.shotsAdded} brews." },
                                { "Restore failed: ${it.localizedMessage ?: "unknown error"}" }
                            )
                        }
                    }) { Text("Merge") }
                    TextButton(enabled=!restoreBusy,onClick={
                        restoreBusy=true
                        scope.launch {
                            val result=runCatching {
                                withContext(Dispatchers.IO) { BeanLogBackup.restore(context,dao,contents,true) }
                            }
                            restoreBusy=false
                            pendingBackup=null;pendingPreview=null
                            backupMessage=result.fold(
                                { "Restore complete: added ${it.beansAdded} beans, ${it.bagsAdded} bags and ${it.shotsAdded} brews." },
                                { "Restore failed: ${it.localizedMessage ?: "unknown error"}" }
                            )
                        }
                    }) { Text("Replace all",color=Color(0xFF9B2C20)) }
                }
            },
            dismissButton={TextButton(enabled=!restoreBusy,onClick={pendingBackup=null;pendingPreview=null}){Text("Cancel")}},
            containerColor=CoffeeCream,titleContentColor=DarkRoast,textContentColor=DarkRoast
        )
    }
    (backupMessage ?: restoreError)?.let { message ->
        AlertDialog(
            onDismissRequest={backupMessage=null;restoreError=null},
            title={Text(if(message.contains("failed",true)||message.contains("could not",true)) "Backup / restore" else "BeanLog backup",color=DarkRoast)},
            text={Text(message,color=DarkRoast)},
            confirmButton={TextButton(onClick={backupMessage=null;restoreError=null}){Text("OK")}},
            containerColor=CoffeeCream,titleContentColor=DarkRoast,textContentColor=DarkRoast
        )
    }
}

@Composable
private fun beanTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = DarkRoast,
    unfocusedTextColor = DarkRoast,
    focusedLabelColor = DarkRoast,
    unfocusedLabelColor = DarkRoast.copy(alpha = 0.82f),
    focusedBorderColor = DarkRoast,
    unfocusedBorderColor = DarkRoast.copy(alpha = 0.55f),
    cursorColor = DarkRoast,
    focusedContainerColor = BeanLogFieldSurface.copy(alpha = 0.90f),
    unfocusedContainerColor = BeanLogFieldSurface.copy(alpha = 0.82f)
)

private val beanNextKeyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)

private fun beanNextKeyboardActions(focusManager: androidx.compose.ui.focus.FocusManager) = KeyboardActions(
    onNext = { focusManager.moveFocus(FocusDirection.Next) }
)

@Composable
private fun FieldLabel(label: String, explanation: String) {
    var showHelp by remember(label) { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, modifier = Modifier.weight(1f))
        Surface(
            Modifier.size(20.dp).clickable { showHelp = true },
            shape = CircleShape,
            color = DarkRoast.copy(alpha = 0.12f),
            contentColor = DarkRoast
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text("?", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
    if (showHelp) AlertDialog(
        onDismissRequest = { showHelp = false },
        title = { Text(label, color = DarkRoast) },
        text = { Text(explanation, color = DarkRoast) },
        confirmButton = { TextButton(onClick = { showHelp = false }) { Text("Got it") } },
        containerColor = CoffeeCream, titleContentColor = DarkRoast, textContentColor = DarkRoast
    )
}

// ---------- Add / edit bean ----------
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditScreen(dao: BeanDao, id: Long, onDone: (Long, Boolean) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    var roastery by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var roast by remember { mutableStateOf("") }
    var score by remember { mutableStateOf("") }
    var photo by remember { mutableStateOf<String?>(null) }
    var originalPhoto by remember { mutableStateOf<String?>(null) }
    var cIn by remember { mutableStateOf("") }
    var cOut by remember { mutableStateOf("") }
    var time by remember { mutableStateOf("") }
    var origin by remember { mutableStateOf("") }; var farm by remember { mutableStateOf("") }
    var region by remember { mutableStateOf("") }
    var variety by remember { mutableStateOf("") }; var processing by remember { mutableStateOf("") }

    LaunchedEffect(id) {
        if (id != 0L) dao.bean(id).first()?.let {
            roastery = it.roastery; country = it.roasteryCountry; name = it.name
            notes = it.flavourNotes; roast = it.roastLevel
            score = it.cuppingScore?.toString() ?: ""; photo = it.photoPath; originalPhoto = it.photoPath
            cIn = it.coffeeInG?.toString() ?: ""; cOut = it.coffeeOutG?.toString() ?: ""
            time = it.brewTimeSec?.toString() ?: ""
            origin=it.origin; farm=it.farm; region=it.region; variety=it.variety; processing=it.processing
        }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val compressedPath = compressPickedImage(ctx, uri)
            if (compressedPath != null) {
                val previousSelection = photo
                photo = compressedPath
                if (previousSelection != originalPhoto) deleteManagedPhoto(ctx, previousSelection)
            }
        }
    }

    Scaffold(containerColor = Color.Transparent, topBar = {
        TopAppBar(
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            title = { Text(if (id == 0L) "New bean" else "Edit bean") }, actions = {
            TextButton(onClick = {
                if (photo != originalPhoto) deleteManagedPhoto(ctx, photo)
                onDone(id, false)
            }) { Text("Cancel") }
            TextButton(enabled = roastery.isNotBlank(), onClick = {
                scope.launch {
                    val bean = Bean(id, roastery.trim(), country.trim(), name.trim(), notes.trim(), roast,
                        score.num(), photo, cIn.num(), cOut.num(), time.toIntOrNull(),
                        origin=origin.trim(), farm=farm.trim(), region=region.trim(), variety=variety.trim(), processing=processing.trim())
                    val savedId = if (id == 0L) dao.insertBean(bean) else {
                        dao.save(bean)
                        id
                    }
                    if (originalPhoto != photo) deleteManagedPhoto(ctx, originalPhoto)
                    originalPhoto = photo
                    onDone(savedId, id == 0L)
                }
            }) { Text("Save") }
        })
    }) { pad ->
        Column(Modifier.padding(pad).imePadding().padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (photo != null) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    BeanPhoto(photo!!, Modifier.size(150.dp, 178.dp))
                }
            }
            OutlinedButton(onClick = {
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }) { Icon(Icons.Default.AddAPhoto, null); Spacer(Modifier.width(8.dp)); Text("Add picture") }

            OutlinedTextField(roastery, { roastery = it }, label = { Text("Roastery *") }, modifier = Modifier.fillMaxWidth(), colors = beanTextFieldColors(), keyboardOptions = beanNextKeyboardOptions, keyboardActions = beanNextKeyboardActions(focusManager))
            OutlinedTextField(country, { country = it }, label = { Text("Country of roaster") }, modifier = Modifier.fillMaxWidth(), colors = beanTextFieldColors())
            OutlinedTextField(name, { name = it }, label = { Text("Coffee name") }, modifier = Modifier.fillMaxWidth(), colors = beanTextFieldColors())
            FieldLabel("Flavour notes", "These are the flavours the roaster describes for the coffee. They give you an indication of what to look for when tasting your brewed coffee and help you understand whether your brewing recipe brings out the intended characteristics.")
            OutlinedTextField(notes, { notes = it }, placeholder = { Text("e.g. chocolate, citrus, caramel") }, modifier = Modifier.fillMaxWidth(), colors = beanTextFieldColors())
            FieldLabel("Roast level", "Roast-level colours are approximate indications of how dark or light the coffee has been roasted. Lighter roasts can sometimes be more difficult to grind and extract, depending on your grinder and brewing equipment.")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ROAST_LEVELS.forEach { level ->
                    val roastColor = when (level) {
                        "Light" -> Color(0xFFE8CFA8)
                        "Medium-Light" -> Color(0xFFC99A68)
                        "Medium" -> Color(0xFF986744)
                        "Medium-Dark" -> Color(0xFF65432F)
                        else -> Color(0xFF321D14)
                    }
                    val selected = roast == level
                    FilterChip(
                        selected = selected,
                        onClick = { roast = if (selected) "" else level },
                        label = { Text(level) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = roastColor.copy(alpha = 0.16f),
                            labelColor = DarkRoast,
                            selectedContainerColor = roastColor,
                            selectedLabelColor = if (level == "Light") DarkRoast else CoffeeCream
                        ),
                        border = BorderStroke(1.dp, roastColor)
                    )
                }
            }
            OutlinedTextField(score, { score = it }, label = { FieldLabel("Cupping score", "A cupping score is a standardised 100-point quality rating given to specialty coffee by trained tasters, known as Q Graders, during a sensory evaluation process called cupping.") }, modifier = Modifier.fillMaxWidth(), colors = beanTextFieldColors())
            HorizontalDivider(Modifier.padding(vertical=8.dp))
            Text("Coffee details",style=MaterialTheme.typography.titleMedium)
            OutlinedTextField(origin,{origin=it},label={FieldLabel("Origin", "Where was the coffee grown? Origin is important for transparency and traceability. Different countries, regions and growing elevations can influence flavour.")},modifier=Modifier.fillMaxWidth(), colors = beanTextFieldColors())
            OutlinedTextField(farm,{farm=it},label={FieldLabel("Farm", "Knowing the farm helps with transparency and traceability. Different farms can produce different flavour profiles, and farm information can help you understand how and where the coffee was produced.")},modifier=Modifier.fillMaxWidth(), colors = beanTextFieldColors())
            OutlinedTextField(region,{region=it},label={FieldLabel("Region", "The wider geographical area where the coffee was grown. Regional climate, soil, elevation and local practices can influence flavour.")},modifier=Modifier.fillMaxWidth(), colors = beanTextFieldColors())
            OutlinedTextField(variety,{variety=it},label={FieldLabel("Variety", "Arabica and Robusta are the two best-known coffee species. Within them, there are many varieties with different characteristics, plant structures, yields and potential flavour profiles.")},modifier=Modifier.fillMaxWidth(), colors = beanTextFieldColors())
            OutlinedTextField(processing,{processing=it},label={FieldLabel("Processing", "Coffee processing prepares the coffee seed after harvest. Common methods include Washed (fruit removed before drying), Natural (whole cherry dried around the seed), Honey (some fruit mucilage remains), Anaerobic fermentation (fermentation with limited oxygen) and Wet-hulled (parchment removed while the coffee is still wet). These methods can influence sweetness, acidity, body and fruit character.")},modifier=Modifier.fillMaxWidth(), colors = beanTextFieldColors())

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            FieldLabel("Recommended brew settings", "The roaster sometimes provides a recommended dose, yield and approximate brewing time. These are useful starting points. You can also enter your own recipe after experimenting and compare it with the brews you record in BeanLog to see which recipes work best and which you like or dislike.")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(cIn, { cIn = it }, label = { Text("In (g)") }, modifier = Modifier.weight(1f), colors = beanTextFieldColors())
                OutlinedTextField(cOut, { cOut = it }, label = { Text("Out (g)") }, modifier = Modifier.weight(1f), colors = beanTextFieldColors())
                OutlinedTextField(time, { time = it }, label = { Text("Time (s)") }, modifier = Modifier.weight(1f), colors = beanTextFieldColors())
            }
        }
    }
}

// ---------- Detail + bags ----------
@Composable
private fun CurrencyMenu(selected: String?, allowNone: Boolean, onPick: (String?) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { open = true }) { Text(selected?.let { "${currencySymbol(it)} $it" } ?: "As paid") }
        DropdownMenu(open, { open = false }) {
            if (allowNone) DropdownMenuItem(text = { Text("As paid") }, onClick = { onPick(null); open = false })
            CURRENCIES.forEach { c ->
                DropdownMenuItem(text = { Text("${currencySymbol(c)} $c") }, onClick = { onPick(c); open = false })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(dao: BeanDao, id: Long, autoOpenAddBag: Boolean = false, openBagId: Long? = null, openBrewId: Long? = null, onEdit: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val bean by dao.bean(id).collectAsState(null)
    val bags by dao.bags(id).collectAsState(emptyList())
    val scope = rememberCoroutineScope()
    var showBagDialog by remember { mutableStateOf(false) }
    var askToAddBag by remember { mutableStateOf(false) }
    var confirmDeleteBean by remember { mutableStateOf(false) }
    LaunchedEffect(autoOpenAddBag, bags) {
        if (autoOpenAddBag && bags.isEmpty()) {
            val preferences = context.getSharedPreferences("beanlog_prompts", android.content.Context.MODE_PRIVATE)
            val promptKey = "initial_add_bag_prompted_$id"
            if (!preferences.getBoolean(promptKey, false)) {
                preferences.edit().putBoolean(promptKey, true).apply()
                askToAddBag = true
            }
        }
    }
    var editingBag by remember { mutableStateOf<Bag?>(null) }
    var showFinishedBags by remember { mutableStateOf(false) }
    var displayCur by remember { mutableStateOf<String?>(null) }   // null = show as paid
    var ratesOk by remember { mutableStateOf(Rates.loaded) }
    LaunchedEffect(context) { ratesOk = Rates.load(context) }
    LaunchedEffect(openBagId, bags) {
        if (openBagId != null && bags.firstOrNull { it.id == openBagId }?.isFinished == true) showFinishedBags = true
    }
    val b = bean ?: return

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                title = { Text(b.name) },
                navigationIcon = { IconButton(onBack) { Icon(Icons.Default.ArrowBack, "Back") } },
                actions = {
                    IconButton(onEdit) { BeanActionIcon(BeanIconAction.EDIT, "Edit") }
                    IconButton({ confirmDeleteBean = true }) {
                        BeanActionIcon(BeanIconAction.DELETE, "Delete")
                    }
                })
        },
    ) { pad ->
        LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                if (b.photoPath != null) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        // Three times the 64 dp main-list thumbnail in both dimensions.
                        BeanPhoto(b.photoPath, Modifier.size(192.dp, 192.dp))
                    }
                }
                Text("${b.roastery} · ${countryFlag(b.roasteryCountry)}", style = MaterialTheme.typography.titleMedium)
                if (b.roastLevel.isNotBlank()) Text("Roast: ${b.roastLevel}")
                b.cuppingScore?.let { Text("Cupping score: $it") }
                if (b.flavourNotes.isNotBlank()) Text("Flavour notes: ${b.flavourNotes}")
                listOf(
                    "Origin" to (b.origin.takeIf{it.isNotBlank()}?.let{ "${countryFlag(it)} $it" } ?: ""),
                    "Farm" to b.farm, "Region" to b.region, "Variety" to b.variety, "Processing" to b.processing
                ).filter{it.second.isNotBlank()}.forEach{(k,v)->Text("$k: $v")}
                Spacer(Modifier.height(8.dp))
                Text("Recommended brew", style = MaterialTheme.typography.titleMedium)
                Text("${b.coffeeInG ?: "–"} g in → ${b.coffeeOutG ?: "–"} g out in ${b.brewTimeSec ?: "–"} s")
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { scope.launch { dao.save(b.copy(liked = !b.liked)) } },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (b.liked) Color(0xFF397A45) else DarkRoast,
                        contentColor = CoffeeCream
                    )
                ) {
                    Text(if (b.liked) "✓ Liked" else "♡ Like")
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { showBagDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = DarkRoast, contentColor = CoffeeCream)
                ) {
                    BeanActionIcon(BeanIconAction.ADD, "Add")
                    Spacer(Modifier.width(8.dp))
                    Text("Add bag")
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Bags", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Text("Show in: ")
                    CurrencyMenu(displayCur, allowNone = true) { displayCur = it }
                }
                if (displayCur != null) {
                    Text(
                        "Conversions are approximate. Exchange rates are updated with app updates. Check online for exact rates.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkRoast.copy(alpha = 0.78f)
                    )
                }
            }
            items(bags.filter { !it.isFinished }, key={it.id}) { bag ->
                BagCard(dao,b,bag,displayCur,{editingBag=bag},{scope.launch{dao.deleteBag(bag)}}, initiallyShowHistory = bag.id == openBagId, focusBrewId = openBrewId)
            }
            if(bags.any{it.isFinished}) {
                item { TextButton(onClick={showFinishedBags=!showFinishedBags},modifier=Modifier.fillMaxWidth()) {
                    Text("Finished bags (${bags.count{it.isFinished}})")
                    Icon(if(showFinishedBags) Icons.Default.ExpandLess else Icons.Default.ExpandMore,null)
                } }
                if (showFinishedBags) item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        bags.filter { it.isFinished }.forEach { bag ->
                            BagCard(
                                dao, b, bag, displayCur,
                                { editingBag = bag },
                                { scope.launch { dao.deleteBag(bag) } },
                                true, bag.id == openBagId, openBrewId
                            )
                        }
                    }
                }
            }
        }
    }

    if (confirmDeleteBean) AlertDialog(
        onDismissRequest = { confirmDeleteBean = false },
        title = { Text("Delete coffee bean?", color = DarkRoast) },
        text = { Text("This will permanently delete this bean and all its bags and brew history. This cannot be undone.", color = DarkRoast) },
        confirmButton = {
            TextButton(onClick = {
                confirmDeleteBean = false
                scope.launch {
                    val bagIds = dao.allBags().filter { it.beanId == b.id }.map { it.id }.toSet()
                    dao.delete(b)
                    deleteManagedPhoto(context, b.photoPath)
                    onBack()
                }
            }) { Text("Delete", color = Color(0xFF9B2C20)) }
        },
        dismissButton = { TextButton(onClick = { confirmDeleteBean = false }) { Text("Cancel") } },
        containerColor = CoffeeCream, titleContentColor = DarkRoast, textContentColor = DarkRoast
    )

    if (askToAddBag) AlertDialog(
        onDismissRequest = { askToAddBag = false },
        title = { Text("Add a coffee bag?", color = DarkRoast) },
        text = { Text("Would you like to add a coffee bag for this bean?", color = DarkRoast) },
        confirmButton = { TextButton(onClick = { askToAddBag = false; showBagDialog = true }) { Text("Yes") } },
        dismissButton = { TextButton(onClick = { askToAddBag = false }) { Text("No") } },
        containerColor = CoffeeCream, titleContentColor = DarkRoast, textContentColor = DarkRoast
    )
    if(showBagDialog) BagDialog(null,{showBagDialog=false}) { scope.launch{dao.saveBag(it.copy(beanId=id));showBagDialog=false} }
    editingBag?.let { bag -> BagDialog(bag,{editingBag=null}) { scope.launch{dao.saveBag(it.copy(beanId=id));editingBag=null} } }
}


@Composable
private fun InactiveBeanIndex(
    beans: List<Triple<Bean, Int, Boolean>>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onOpen: (Long) -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 12.dp)) {
        Text("Resting beans", style = MaterialTheme.typography.titleSmall, color = DarkRoast)
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier.fillMaxWidth().height(104.dp),
            contentAlignment = Alignment.TopStart
        ) {
            val visibleBehind = minOf(3, beans.size - 1)
            for (depth in visibleBehind downTo 1) {
                val index = (selectedIndex + depth) % beans.size
                val (bean, count, liked) = beans[index]
                BeanHomeCard(
                    bean, count, liked, onOpen,
                    Modifier
                        .offset(x = (depth * 7).dp, y = (depth * 5).dp)
                        .fillMaxWidth()
                        .zIndex(-depth.toFloat())
                        .graphicsLayer {
                            rotationZ = depth * 1.1f
                            transformOrigin = TransformOrigin(0f, 0f)
                        }
                )
            }
            val (bean, count, liked) = beans[selectedIndex]
            BeanHomeCard(
                bean, count, liked, onOpen,
                Modifier.fillMaxWidth().zIndex(2f)
            )
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { onSelect((selectedIndex - 1 + beans.size) % beans.size) },
                enabled = beans.size > 1
            ) { Icon(Icons.Default.ChevronLeft, contentDescription = "Previous bean") }
            Text(
                "${selectedIndex + 1} / ${beans.size}",
                style = MaterialTheme.typography.labelMedium,
                color = DarkRoast
            )
            IconButton(
                onClick = { onSelect((selectedIndex + 1) % beans.size) },
                enabled = beans.size > 1
            ) { Icon(Icons.Default.ChevronRight, contentDescription = "Next bean") }
        }
    }
}

@Composable
private fun BeanHomeCard(
    bean: Bean,
    openBagCount: Int,
    beanLiked: Boolean,
    onOpen: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = { onOpen(bean.id) },
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (openBagCount == 0) CoffeeCard.copy(alpha = 0.78f) else CoffeeCard,
            contentColor = CoffeeCardText
        ),
        border = BorderStroke(1.dp, DarkRoast.copy(alpha = if (openBagCount == 0) 0.16f else 0.28f)),
        elevation = CardDefaults.cardElevation(defaultElevation = if (openBagCount == 0) 1.dp else 5.dp)
    ) {
        Row(
            Modifier.padding(if (openBagCount == 0) 8.dp else 12.dp)
                .alpha(if (openBagCount == 0) 0.88f else 1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val imageSize = if (openBagCount == 0) 44.dp else 64.dp
            if (bean.photoPath != null) BeanPhoto(bean.photoPath, Modifier.size(imageSize * 0.9f, imageSize))
            else CoffeeBagIcon(Modifier.size(imageSize))
            Spacer(Modifier.width(if (openBagCount == 0) 8.dp else 12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(bean.name, modifier = Modifier.weight(1f), style = if (openBagCount == 0) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium)
                    if (beanLiked) {
                        Icon(Icons.Default.CheckCircle, contentDescription = "Liked coffee",
                            tint = Color(0xFF27834A), modifier = Modifier.size(22.dp))
                    }
                }
                Text("${bean.roastery} · ${countryFlag(bean.roasteryCountry)}", style = if (openBagCount == 0) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium)
                Text(bean.roastLevel, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun BagCard(dao:BeanDao,bean:Bean,bag:Bag,cur:String?,edit:()->Unit,delete:()->Unit,muted:Boolean=false,initiallyShowHistory:Boolean=false,focusBrewId:Long?=null,modifier:Modifier=Modifier) {
 val shots by dao.shots(bag.id).collectAsState(emptyList())
 val scope=rememberCoroutineScope(); val context=LocalContext.current
 var add by remember{mutableStateOf(false)}
 var shotDefaults by remember{mutableStateOf<Shot?>(null)}
 var showHistory by remember(bag.id, initiallyShowHistory){mutableStateOf(initiallyShowHistory)}
 var confirmDeleteBag by remember{mutableStateOf(false)}
 var showRemainingEditor by remember{mutableStateOf(false)}
 var remainingDraft by remember(bag.id, bag.remainingWeightG){mutableStateOf(money(bag.remainingWeightG))}
 var askFinishBag by remember{mutableStateOf(false)}
 Card(onClick={showHistory=true},modifier=modifier.fillMaxWidth(),
  colors=CardDefaults.cardColors(containerColor=LatteVariant),
  elevation=CardDefaults.cardElevation(defaultElevation=0.dp)) {
  Column(Modifier.padding(12.dp).alpha(if(muted) 0.55f else 1f),verticalArrangement=Arrangement.spacedBy(5.dp)) {
   Row(verticalAlignment=Alignment.CenterVertically) {
    Column(Modifier.weight(1f)) {
     if (bag.roastDate.isNotBlank()) Text("Roasted ${isoToDisplay(bag.roastDate)}",style=MaterialTheme.typography.titleMedium)
     Text("${bag.weightG} g purchased")
     TextButton(onClick={remainingDraft=money(bag.remainingWeightG);showRemainingEditor=true},contentPadding=PaddingValues(horizontal=0.dp,vertical=0.dp)) {
      Text("Remaining: ${money(bag.remainingWeightG)} g · Edit",style=MaterialTheme.typography.bodyMedium)
     }
     if (bag.price > 0.0) {
      Text("Paid ${moneyWithCurrency(bag.price, bag.currency)} (${moneyWithCurrency(bag.price / bag.weightG.coerceAtLeast(1), bag.currency, 3)}/g)")
      cur?.let { c ->
       if (c != bag.currency) {
        Rates.convert(bag.price, bag.currency, c)?.let { convertedTotal ->
         Surface(
          color=BeanLogTipSurface.copy(alpha=0.78f),
          shape=MaterialTheme.shapes.medium,
          modifier=Modifier.fillMaxWidth()
         ) {
          Column(Modifier.padding(horizontal=10.dp, vertical=7.dp),verticalArrangement=Arrangement.spacedBy(3.dp)) {
           Text("Approximate conversion · $c",style=MaterialTheme.typography.labelMedium)
           Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
            Text("Total bag price",style=MaterialTheme.typography.bodySmall)
            Text(moneyWithCurrency(convertedTotal,c),style=MaterialTheme.typography.bodySmall)
           }
           Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
            Text("Price per gram",style=MaterialTheme.typography.bodySmall)
            Text("${moneyWithCurrency(convertedTotal / bag.weightG.coerceAtLeast(1),c,3)}/g",style=MaterialTheme.typography.bodySmall)
           }
          }
         }
        }
       }
      }
     }
     if(bag.isFinished)Text("Finished",style=MaterialTheme.typography.labelMedium)
     if(bag.recommendedGrindSetting.isNotBlank())Text("Recommended grind: ${bag.recommendedGrindSetting}")
     shotSentiment(shots)?.let { Text("Brew average: ${it.emoji} · ${it.percent}% liked",style=MaterialTheme.typography.bodySmall) }
    }
    IconButton(onClick=edit){BeanActionIcon(BeanIconAction.EDIT,"Edit bag")}
    IconButton(onClick={confirmDeleteBag=true}){BeanActionIcon(BeanIconAction.DELETE,"Delete bag")}
   }
   HorizontalDivider()
   Row(verticalAlignment=Alignment.CenterVertically) {
    Text("Brews (${shots.size})",modifier=Modifier.weight(1f),style=MaterialTheme.typography.titleSmall)
    TextButton(onClick={
      scope.launch {
       val current = shots.maxByOrNull { it.id }
       val defaults = if(current != null) current
       else {
        val recommended = if(bean.coffeeInG != null && bean.coffeeOutG != null && bean.brewTimeSec != null)
         Shot(bagId=bag.id,groundCoffeeG=bean.coffeeInG,yieldG=bean.coffeeOutG,timeSec=bean.brewTimeSec,grindSetting=bag.recommendedGrindSetting)
        else null
        recommended ?: run {
         val allBags = dao.allBags().filter { it.beanId==bean.id && it.id!=bag.id }.map { it.id }.toSet()
         dao.allShots().filter { it.bagId in allBags }.maxByOrNull { it.id }
        } ?: Shot(bagId=bag.id,groundCoffeeG=18.0,yieldG=36.0,timeSec=28,grindSetting=bag.recommendedGrindSetting)
       }
       shotDefaults = defaults.copy(bagId=bag.id,liked=null,note="",pulledAtMillis=System.currentTimeMillis())
       add=true
      }
     }){Icon(Icons.Default.Add, contentDescription = "Add brew");Text("Add brew")}
   }
   shotSentiment(shots)?.let { Text("Brew average: ${it.emoji} · ${it.percent}% liked (${it.liked}/${it.rated} brews)",style=MaterialTheme.typography.bodySmall) }
   shots.sortedByDescending { it.id }.take(2).forEach{shot->
    Column(verticalArrangement=Arrangement.spacedBy(2.dp)) {
     Text(shotSummary(shot),style=MaterialTheme.typography.bodySmall)
     if (shot.note.isNotBlank()) Text("Note: ${shot.note}",style=MaterialTheme.typography.bodySmall,color=DarkRoast.copy(alpha=.78f))
    }
   }
   if(shots.size>2) Text("Tap bag to see all ${shots.size} brews",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.primary)
  }
 }
 if(showRemainingEditor) AlertDialog(
  onDismissRequest={showRemainingEditor=false},
  title={Text("Adjust remaining coffee",color=DarkRoast)},
  text={Column(verticalArrangement=Arrangement.spacedBy(6.dp)) {
   OutlinedTextField(remainingDraft,{remainingDraft=it},label={Text("Remaining weight (g)")},modifier=Modifier.fillMaxWidth(),singleLine=true,colors=beanTextFieldColors())
   Text("Enter the amount currently left in this bag. The value cannot exceed the purchased weight.",style=MaterialTheme.typography.bodySmall,color=DarkRoast.copy(alpha=.75f))
  }},
  confirmButton={TextButton(enabled=(remainingDraft.num()?:-1.0)>=0.0,onClick={
   val corrected=(remainingDraft.num()?:0.0).coerceIn(0.0,bag.weightG.toDouble())
   scope.launch { dao.bagById(bag.id)?.let { dao.saveBag(it.copy(remainingWeightG=corrected)) }; showRemainingEditor=false }
  }){Text("Save")}},
  dismissButton={TextButton(onClick={showRemainingEditor=false}){Text("Cancel")}},
  containerColor=CoffeeCream,titleContentColor=DarkRoast,textContentColor=DarkRoast
 )
 if(add)ShotDialog(shotDefaults,{add=false}){shot->scope.launch{
  val id=dao.insertShot(shot.copy(bagId=bag.id))
  if(shotRemindersEnabled(context)) scheduleShotReminder(context,id)
  dao.bagById(bag.id)?.let { current ->
   val updatedRemaining=(current.remainingWeightG-shot.groundCoffeeG).coerceAtLeast(0.0)
   dao.saveBag(current.copy(lastBrewAtMillis=shot.pulledAtMillis,remainingWeightG=updatedRemaining))
   if(current.remainingWeightG>0.0 && updatedRemaining<=0.0) askFinishBag=true
  }
  add=false
 }}
 if(askFinishBag) AlertDialog(
  onDismissRequest={askFinishBag=false},
  title={Text("Finish this bag?",color=DarkRoast)},
  text={Text("This brew used the remaining coffee. Would you like to mark this bag as finished?",color=DarkRoast)},
  confirmButton={TextButton(onClick={
   scope.launch { dao.bagById(bag.id)?.let { dao.saveBag(it.copy(isFinished=true)) }; askFinishBag=false }
  }){Text("Finish bag")}},
  dismissButton={TextButton(onClick={askFinishBag=false}){Text("Keep open")}},
  containerColor=CoffeeCream,titleContentColor=DarkRoast,textContentColor=DarkRoast
 )
 if(showHistory) BagHistoryDialog(bag,shots,{showHistory=false},edit,scope,dao,focusBrewId)
 if(confirmDeleteBag) AlertDialog(
  onDismissRequest={confirmDeleteBag=false},
  title={Text("Delete coffee bag?",color=DarkRoast)},
  text={Text("This will permanently delete this bag and all its brew history. This cannot be undone.",color=DarkRoast)},
  confirmButton={TextButton(onClick={confirmDeleteBag=false;delete()}){Text("Delete",color=Color(0xFF9B2C20))}},
  dismissButton={TextButton(onClick={confirmDeleteBag=false}){Text("Cancel")}},
  containerColor=CoffeeCream,titleContentColor=DarkRoast,textContentColor=DarkRoast
 )
}
private data class ShotSentiment(val emoji:String,val percent:Int,val liked:Int,val rated:Int)

private fun shotSentiment(shots:List<Shot>):ShotSentiment? {
    val rated=shots.filter{it.liked!=null}
    if(rated.isEmpty()) return null
    val likes=rated.count{it.liked==true}
    val percent=(likes*100.0/rated.size).toInt()
    val emoji=when {
        percent>=80 -> "😁"
        percent>=60 -> "🙂"
        percent>=40 -> "😐"
        percent>=20 -> "🙁"
        else -> "😢"
    }
    return ShotSentiment(emoji,percent,likes,rated.size)
}

private fun shotSummary(shot:Shot):String =
    "${money(shot.groundCoffeeG)} g in → ${money(shot.yieldG)} g out · 1:${ratioText(shot.groundCoffeeG,shot.yieldG)} · ${shot.timeSec}s" +
        (shot.grindSetting.takeIf{it.isNotBlank()}?.let{" · Grind $it"} ?: "") +
        (when(shot.liked){true->" · 👍";false->" · 👎";null->""})

private fun shotTasteTips(note: String): List<String> {
    val text = note.lowercase()
    val tips = mutableListOf<String>()
    fun mentionedPositively(term: String): Boolean {
        val escaped = Regex.escape(term)
        val negated = Regex("\\b(?:not|no|never|without|isn't|wasn't|aren't|doesn't|don't)\\s+(?:too\\s+)?(?:very\\s+)?(?:\\w+\\s+){0,2}$escaped\\b")
        return Regex("\\b$escaped\\b").findAll(text).any { match ->
            !negated.containsMatchIn(text.substring(0, match.range.last + 1))
        }
    }
    if (listOf("bitter", "harsh", "over-extract").any { mentionedPositively(it) })
        tips += "Bitter or harsh: try grinding a little coarser, shortening extraction, or lowering water temperature. Change one variable at a time."
    if (listOf("sour", "sharp", "under-extract", "acidic").any { mentionedPositively(it) })
        tips += "Sour or sharp: try grinding a little finer, extending extraction, or raising water temperature. Naturally bright coffee can still taste pleasantly acidic."
    if (listOf("watery", "weak", "thin").any { mentionedPositively(it) })
        tips += "Watery or weak: check dose and yield, and make sure the coffee is extracting evenly. A shorter yield can increase strength."
    if (listOf("dry", "astringent").any { mentionedPositively(it) })
        tips += "Dry or astringent: check for uneven extraction and channeling. Improve distribution and puck preparation before changing several variables."
    if (listOf("smooth", "balanced", "sweet", "nice").any { mentionedPositively(it) })
        tips += "You described a pleasant cup. Save this recipe as a reference and change only one thing when experimenting."
    tips += "Tamping: distribute the grounds evenly, keep the tamper level, and press straight down with consistent pressure. A level puck matters more than pressing as hard as possible."
    tips += "Puck preparation: break up clumps and distribute grounds evenly to reduce channeling. Keep the basket and portafilter clean."
    tips += "These are starting points, not universal rules. Coffee, roast, grinder, water and personal taste all affect the result."
    return tips
}
@Composable
private fun BagHistoryDialog(bag:Bag,shots:List<Shot>,dismiss:()->Unit,edit:()->Unit,scope:kotlinx.coroutines.CoroutineScope,dao:BeanDao,focusBrewId:Long?=null) {
 val context = LocalContext.current
 val orderedShots = shots.sortedByDescending { it.id }
 AlertDialog(
  onDismissRequest=dismiss,
  title={Text(if (bag.roastDate.isBlank()) "Brew history" else "Brew history · ${isoToDisplay(bag.roastDate)}", color=DarkRoast)},
  text={
   Column(Modifier.fillMaxWidth().imePadding().heightIn(max=520.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)){
    if (bag.recommendedGrindSetting.isNotBlank()) Text("Recommended grind: ${bag.recommendedGrindSetting}",style=MaterialTheme.typography.bodyLarge)
    shotSentiment(shots)?.let { Text("Brew average: ${it.emoji} · ${it.percent}% liked (${it.liked}/${it.rated} brews)",style=MaterialTheme.typography.bodyLarge) }
    HorizontalDivider(color=DarkRoast.copy(alpha=0.25f))
    if(shots.isEmpty()) Text("No brews recorded yet")
    else orderedShots.forEachIndexed{index,shot->
     Card(
      modifier=Modifier.fillMaxWidth(),
      colors=CardDefaults.cardColors(containerColor=CoffeeCard,contentColor=CoffeeCardText),
      border=BorderStroke(if (shot.id == focusBrewId) 3.dp else 1.dp, if (shot.id == focusBrewId) Color(0xFFB98961) else DarkRoast.copy(alpha=0.35f)),
      elevation=CardDefaults.cardElevation(defaultElevation=1.dp)
     ){
      Column(Modifier.padding(8.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
       Row(verticalAlignment=Alignment.CenterVertically){
        Text("BREW ${(orderedShots.size-index).toString().padStart(2,'0')}",style=MaterialTheme.typography.labelMedium,color=Color(0xFFE7C9A6))
        Spacer(Modifier.weight(1f))
        Text(shotDateTime(shot.pulledAtMillis),style=MaterialTheme.typography.labelSmall,color=CoffeeCardText.copy(alpha=0.82f))
       }
       Text(shotSummary(shot),style=MaterialTheme.typography.bodySmall,color=CoffeeCardText)
       var showTips by remember(shot.id) { mutableStateOf(false) }
       var editingFeedback by remember { mutableStateOf<Shot?>(null) }
       var feedbackText by remember(shot.id) { mutableStateOf(shot.note) }
       Row(
        modifier=Modifier.fillMaxWidth(),
        verticalAlignment=Alignment.CenterVertically,
        horizontalArrangement=Arrangement.spacedBy(6.dp)
       ) {
        Text(
         shot.note.ifBlank { "+ Add feedback" },
         modifier=Modifier.weight(1f).clickable { editingFeedback=shot; feedbackText=shot.note },
         style=MaterialTheme.typography.bodyMedium,color=CoffeeCardText
        )
        Surface(
         modifier=Modifier.clickable { showTips=!showTips },
         color=BeanLogTipSurface.copy(alpha=0.58f),
         contentColor=DarkRoast.copy(alpha=0.86f),
         shape=MaterialTheme.shapes.small
        ) {
         Text(if(showTips) "Hide tips" else "☼ Tips",
          modifier=Modifier.padding(horizontal=10.dp,vertical=7.dp),
          style=MaterialTheme.typography.labelMedium)
        }
       }
       editingFeedback?.let { target ->
        AlertDialog(
         onDismissRequest={editingFeedback=null},
         title={Text("Edit feedback",color=DarkRoast)},
         text={OutlinedTextField(feedbackText,{feedbackText=it},modifier=Modifier.fillMaxWidth(),minLines=2,maxLines=4,label={Text("Feedback")},colors=beanTextFieldColors())},
         confirmButton={TextButton(onClick={scope.launch{dao.saveShot(target.copy(note=feedbackText.trim()));editingFeedback=null}}){Text("Save")}},
         dismissButton={TextButton(onClick={editingFeedback=null}){Text("Cancel")}},
         containerColor=CoffeeCream,titleContentColor=DarkRoast,textContentColor=DarkRoast
        )
       }
       if(showTips) Surface(color=BeanLogTipSurface.copy(alpha=0.72f),shape=MaterialTheme.shapes.medium) {
        Column(Modifier.fillMaxWidth().padding(10.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
         shotTasteTips(shot.note).forEach { Text("• $it",style=MaterialTheme.typography.bodySmall,color=DarkRoast) }
        }
       }
       Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
        TextButton(onClick={scope.launch{dao.saveShot(shot.copy(liked=true));cancelShotNotification(context,shot.id)}}){Text("👍 Like",color=CoffeeCardText)}
        TextButton(onClick={scope.launch{dao.saveShot(shot.copy(liked=false));cancelShotNotification(context,shot.id)}}){Text("👎 Dislike",color=CoffeeCardText)}
        TextButton(onClick={
          scope.launch {
           dao.deleteShot(shot)
           cancelShotNotification(context, shot.id)
           val latestBrew = dao.allShots().filter { it.bagId == bag.id }.maxOfOrNull { it.pulledAtMillis } ?: 0L
           dao.bagById(bag.id)?.let { currentBag ->
            dao.saveBag(currentBag.copy(lastBrewAtMillis = latestBrew, remainingWeightG=(currentBag.remainingWeightG+shot.groundCoffeeG).coerceAtMost(currentBag.weightG.toDouble())))
           }
          }
         }){BeanActionIcon(BeanIconAction.DELETE,"Delete brew",Modifier.size(20.dp),Color.White)}
       }
      }
     }
    }
   }
  },
  confirmButton={TextButton(onClick=dismiss){Text("Close")}},
  dismissButton={TextButton(onClick={dismiss();edit()}){Text("Edit bag")}},
  shape=MaterialTheme.shapes.extraLarge,
  containerColor=CoffeeCream,titleContentColor=DarkRoast,textContentColor=DarkRoast
 )
}

@Composable
private fun BrewComparisonTab(brews: List<Shot>, bags: List<Bag>, beans: List<Bean>) {
    val palette = LocalBeanPalette.current
    var manuallySelectedBeanId by remember { mutableStateOf<Long?>(null) }
    var beanMenuOpen by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(emptySet<Long>()) }
    var showComparison by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val sortPrefs = remember(context) { context.getSharedPreferences("beanlog_settings", Context.MODE_PRIVATE) }
    val sortOption = remember(sortPrefs) {
        runCatching { BeanSortOption.valueOf(sortPrefs.getString("bean_sort_option", BeanSortOption.ROAST_DATE.name)!!) }
            .getOrDefault(BeanSortOption.ROAST_DATE)
    }
    val ascending = remember(sortPrefs) { sortPrefs.getBoolean("bean_sort_ascending", false) }
    val bagById = bags.associateBy { it.id }
    val beanRows = remember(beans, bags, brews, sortOption, ascending) {
        beans.map { bean ->
            val beanBags = bags.filter { it.beanId == bean.id }
            val latestBag = beanBags.maxByOrNull { it.id }
            val latestBrewAt = beanBags.maxOfOrNull { bag ->
                maxOf(bag.lastBrewAtMillis, brews.filter { it.bagId == bag.id }.maxOfOrNull { it.pulledAtMillis } ?: 0L)
            } ?: 0L
            BeanWithLatestBag(
                bean = bean,
                latestBagId = latestBag?.id ?: 0L,
                latestRoastDate = beanBags.map { it.roastDate }.filter { it.isNotBlank() }.maxOrNull(),
                openBagCount = beanBags.count { !it.isFinished },
                latestBagLiked = null,
                latestBrewAtMillis = latestBrewAt
            )
        }
    }
    val orderedBeans = remember(beanRows, sortOption, ascending) { sortBeanRows(beanRows, sortOption, ascending) }
    // The initial selection must match the first coffee in the shared My Beans sort order.
    // An explicit user choice is retained while the menu is reordered.
    val selectedBeanId = manuallySelectedBeanId ?: orderedBeans.firstOrNull()?.bean?.id
    val selectedBean = beans.firstOrNull { it.id == selectedBeanId }
    val beanBags = bags.filter { it.beanId == selectedBeanId }.map { it.id }.toSet()
    val orderedBrews = brews.filter { it.bagId in beanBags }.sortedByDescending { it.pulledAtMillis }
    val selected = orderedBrews.filter { it.id in selectedIds }

    Column(Modifier.fillMaxSize()) {
        if (beans.isEmpty() || orderedBrews.isEmpty() && selectedBean == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Add a coffee and record at least two brews to compare them.", color = palette.darkRoast)
            }
        } else {
            Text(
                "Choose a coffee, then select two of its brews. You can compare brews across different bags of the same coffee.",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                style = MaterialTheme.typography.bodySmall,
                color = palette.darkRoast.copy(alpha = .78f)
            )
            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                OutlinedButton(
                    onClick = { beanMenuOpen = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.darkRoast)
                ) {
                    Text(selectedBean?.let { it.name.ifBlank { it.roastery } } ?: "Choose a coffee")
                }
                DropdownMenu(expanded = beanMenuOpen, onDismissRequest = { beanMenuOpen = false }) {
                    orderedBeans.forEach { row ->
                        val bean = row.bean
                        DropdownMenuItem(
                            text = { Text(bean.name.ifBlank { bean.roastery }) },
                            onClick = {
                                if (selectedBeanId != bean.id) selectedIds = emptySet()
                                manuallySelectedBeanId = bean.id
                                beanMenuOpen = false
                            }
                        )
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${selectedIds.size}/3 selected", color = palette.darkRoast, style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { selectedIds = emptySet() }, enabled = selectedIds.isNotEmpty()) { Text("Clear") }
                Button(
                    onClick = { showComparison = true },
                    enabled = selectedIds.size >= 2,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.espresso, contentColor = palette.coffeeCream)
                ) { Text("Compare") }
            }
            if (orderedBrews.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No brews recorded for this coffee yet.", color = palette.darkRoast)
                }
            } else {
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(orderedBrews, key = { it.id }) { brew ->
                        val bag = bagById[brew.bagId]
                        val checked = brew.id in selectedIds
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable {
                                selectedIds = if (checked) selectedIds - brew.id
                                else if (selectedIds.size < 3) selectedIds + brew.id else selectedIds
                            },
                            colors = CardDefaults.cardColors(containerColor = if (checked) palette.latteVariant else palette.latteSurface),
                            border = BorderStroke(
                                if (checked) 2.dp else 1.dp,
                                if (checked) palette.softCaramel else palette.coffeeOutline.copy(alpha = .35f)
                            )
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        bag?.roastDate?.takeIf { it.isNotBlank() }?.let { "Roasted ${isoToDisplay(it)}" } ?: "Coffee brew",
                                        color = palette.darkRoast,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(shotSummary(brew), color = palette.darkRoast, style = MaterialTheme.typography.bodySmall)
                                    Text(shotDateTime(brew.pulledAtMillis), color = palette.darkRoast.copy(alpha = .68f), style = MaterialTheme.typography.labelSmall)
                                }
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { value ->
                                        selectedIds = if (value) {
                                            if (selectedIds.size < 3) selectedIds + brew.id else selectedIds
                                        } else selectedIds - brew.id
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    if (showComparison && selected.size >= 2) {
        BrewComparisonDialog(selected.reversed()) { showComparison = false }
    }
}

@Composable
private fun BrewComparisonDialog(brews: List<Shot>, onDismiss: () -> Unit) {
    val palette = LocalBeanPalette.current
    val rows = listOf(
        "Date" to brews.map { shotDateTime(it.pulledAtMillis) },
        "Dose" to brews.map { "${money(it.groundCoffeeG)} g" },
        "Yield" to brews.map { "${money(it.yieldG)} g" },
        "Ratio" to brews.map { "1:${ratioText(it.groundCoffeeG, it.yieldG)}" },
        "Time" to brews.map { "${it.timeSec} sec" },
        "Grind" to brews.map { it.grindSetting.ifBlank { "—" } },
        "Rating" to brews.map { when (it.liked) { true -> "👍 Like"; false -> "👎 Dislike"; null -> "Not rated" } },
        "Feedback" to brews.map { it.note.ifBlank { "—" } }
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Brew comparison", color = palette.darkRoast) },
        text = {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 480.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Parameter", Modifier.weight(0.9f), style = MaterialTheme.typography.labelSmall, color = palette.darkRoast)
                    brews.indices.forEach { index ->
                        Text("Brew ${index + 1}", Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = palette.darkRoast, textAlign = TextAlign.Center)
                    }
                }
                rows.forEach { (label, values) ->
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(label, Modifier.weight(0.9f), style = MaterialTheme.typography.labelSmall, color = palette.darkRoast)
                        values.forEach { value ->
                            Surface(Modifier.weight(1f), color = palette.tipSurface, shape = MaterialTheme.shapes.small) {
                                Text(
                                    value,
                                    Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.darkRoast,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
        containerColor = palette.latteSurface,
        titleContentColor = palette.darkRoast,
        textContentColor = palette.darkRoast
    )
}
private fun shotDateTime(timestamp:Long):String =
 if(timestamp<=0L) "Date not recorded"
 else SimpleDateFormat("d MMM yyyy · HH:mm",Locale.getDefault()).format(Date(timestamp))

private fun ratioText(i:Double,o:Double)=if(i>0)String.format(java.util.Locale.US,"%.2f",o/i).trimEnd('0').trimEnd('.') else "–"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BagDialog(initial:Bag?,dismiss:()->Unit,save:(Bag)->Unit) {
 val focusManager = LocalFocusManager.current
 var date by remember(initial?.id){mutableStateOf(initial?.roastDate?.takeIf{it.isNotBlank()}?:todayIso())}
 var unknownDate by remember(initial?.id){mutableStateOf(initial != null && initial.roastDate.isBlank())}
 var picker by remember{mutableStateOf(false)}
 var weight by remember(initial?.id){mutableStateOf(initial?.weightG?.toString()?:"250")}
 var price by remember(initial?.id){mutableStateOf(initial?.price?.takeIf{it>0.0}?.toString()?:"")}
 var currency by remember(initial?.id){mutableStateOf(initial?.currency?:"EUR")}
 var currencyMenuOpen by remember(initial?.id){mutableStateOf(false)}
 var finished by remember(initial?.id){mutableStateOf(initial?.isFinished?:false)}
 var recommendedGrind by remember(initial?.id){mutableStateOf(initial?.recommendedGrindSetting?:"")}
 AlertDialog(onDismissRequest=dismiss,title={Text(if(initial==null)"New bag" else "Edit bag",color=DarkRoast)},
 text={Column(Modifier.imePadding().heightIn(max=520.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
  FieldLabel("Roast date", "Knowing the roast date helps you understand freshness and how the coffee changes as it rests and ages. The ideal resting time depends on the coffee, roast level and brewing method.")
  Row(verticalAlignment=Alignment.CenterVertically) {
   OutlinedButton(onClick={picker=true},modifier=Modifier.weight(1f),enabled=!unknownDate){Text(if(unknownDate) "Roast date unknown" else "Roast date: ${isoToDisplay(date)}")}
   Row(verticalAlignment=Alignment.CenterVertically) {
    Checkbox(checked=unknownDate,onCheckedChange={unknownDate=it})
    Text("Unknown")
   }
  }
  OutlinedTextField(weight,{weight=it},label={Text("Weight (g)")},modifier=Modifier.fillMaxWidth(), colors = beanTextFieldColors())
  Row(
   modifier=Modifier.fillMaxWidth(),
   horizontalArrangement=Arrangement.spacedBy(8.dp),
   verticalAlignment=Alignment.CenterVertically
  ) {
   OutlinedTextField(
    value=price,
    onValueChange={price=it},
    label={Text("Price (optional)")},
    modifier=Modifier.weight(1f),
    singleLine=true,
    colors=beanTextFieldColors(),
    keyboardOptions=beanNextKeyboardOptions,
    keyboardActions=beanNextKeyboardActions(focusManager)
   )
   Box {
    OutlinedButton(
     onClick={currencyMenuOpen=true},
     modifier=Modifier.height(56.dp),
     contentPadding=PaddingValues(horizontal=14.dp,vertical=0.dp)
    ) { Text("${currencySymbol(currency)} $currency",style=MaterialTheme.typography.bodyMedium) }
    DropdownMenu(expanded=currencyMenuOpen,onDismissRequest={currencyMenuOpen=false}) {
     CURRENCIES.forEach { c ->
      DropdownMenuItem(text={Text("${currencySymbol(c)} $c")},onClick={currency=c;currencyMenuOpen=false})
     }
    }
   }
  }
  var showRecommendedGrind by remember(initial?.id) {
   mutableStateOf(!initial?.recommendedGrindSetting.isNullOrBlank())
  }
  if (showRecommendedGrind) {
   OutlinedTextField(
    recommendedGrind,
    {recommendedGrind=it},
    label={Text("Recommended grind setting")},
    modifier=Modifier.fillMaxWidth(),
    colors=beanTextFieldColors(),
    trailingIcon={
     IconButton(onClick={showRecommendedGrind=false;recommendedGrind=""}) {
      Icon(Icons.Default.Close,contentDescription="Remove grind setting")
     }
    }
   )
  } else {
   TextButton(
    onClick={showRecommendedGrind=true},
    contentPadding=PaddingValues(horizontal=4.dp,vertical=2.dp)
   ) {
    Icon(Icons.Default.Add,contentDescription=null)
    Spacer(Modifier.width(6.dp))
    Text("Do you want to add a grind setting?")
   }
  }
  if(initial!=null) Row(verticalAlignment=Alignment.CenterVertically){Text("Finished bag",modifier=Modifier.weight(1f));Switch(finished,{finished=it})}
 }},

 confirmButton={TextButton(enabled=(weight.toIntOrNull()?:0)>0,onClick={
  val savedDate = if (unknownDate) "" else date
  val savedPrice = price.num() ?: 0.0
  val newWeight=weight.toInt()
  val bag=initial?.copy(roastDate=savedDate,weightG=newWeight,remainingWeightG=(initial.remainingWeightG+(newWeight-initial.weightG)).coerceIn(0.0,newWeight.toDouble()),price=savedPrice,currency=currency,isFinished=finished,recommendedGrindSetting=recommendedGrind,liked=null)
   ?:Bag(beanId=0,roastDate=savedDate,weightG=newWeight,remainingWeightG=newWeight.toDouble(),price=savedPrice,currency=currency,isFinished=finished,recommendedGrindSetting=recommendedGrind,liked=null)
  save(bag)
 }){Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){BeanActionIcon(BeanIconAction.SAVE,"Save",Modifier.size(18.dp));Text("Save")}}},
 dismissButton={TextButton(onClick=dismiss){Text("Cancel")}},
 shape=MaterialTheme.shapes.extraLarge,
 containerColor=CoffeeCream,titleContentColor=DarkRoast,textContentColor=DarkRoast)
 if(picker && !unknownDate){val state=rememberDatePickerState(initialSelectedDateMillis=isoToMillis(date))
  DatePickerDialog(onDismissRequest={picker=false},confirmButton={TextButton(onClick={state.selectedDateMillis?.let{date=millisToIso(it)};picker=false}){Text("OK")}},
  dismissButton={TextButton(onClick={picker=false}){Text("Cancel")}}){DatePicker(state)}
 }
}
@Composable
private fun ShotDialog(initial:Shot?,dismiss:()->Unit,save:(Shot)->Unit) {
 val context = LocalContext.current
 var input by remember(initial){mutableStateOf(initial?.groundCoffeeG?.let{money(it)} ?: "18")}
 var output by remember(initial){mutableStateOf(initial?.yieldG?.let{money(it)} ?: "36")}
 var seconds by remember(initial){mutableStateOf((initial?.timeSec ?: 28).toString())}
 var grind by remember(initial){mutableStateOf(initial?.grindSetting ?: "")}
 var note by remember{mutableStateOf("")}
 var showFeedback by remember{mutableStateOf(false)}
 val canSave=(input.num()?:0.0)>0&&(output.num()?:0.0)>0&&(seconds.toIntOrNull()?:0)>0
 fun closeDialog() { dismiss() }
 AlertDialog(
  onDismissRequest={closeDialog()},
  title={Text("Add brew",color=DarkRoast)},
  text={Column(Modifier.imePadding().heightIn(max=520.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)){
   Text("BREW DETAILS",style=MaterialTheme.typography.labelMedium,color=DarkRoast)
   OutlinedTextField(input,{input=it},label={Text("Ground coffee (g)")},modifier=Modifier.fillMaxWidth(), colors = beanTextFieldColors(), keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal))
   OutlinedTextField(output,{output=it},label={Text("Yield (g)")},modifier=Modifier.fillMaxWidth(), colors = beanTextFieldColors(), keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal))
   OutlinedTextField(seconds,{seconds=it},label={Text("Time (seconds)")},modifier=Modifier.fillMaxWidth(), colors = beanTextFieldColors(), keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number))
   OutlinedTextField(grind,{grind=it},label={Text("Grind setting used")},modifier=Modifier.fillMaxWidth(), colors = beanTextFieldColors())
Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) {
    TextButton(onClick={showFeedback=!showFeedback},contentPadding=PaddingValues(horizontal=4.dp)) {
     Text(if(showFeedback) "Feedback" else "+ Add feedback")
    }
   }
   if(showFeedback) {
    OutlinedTextField(note,{note=it},label={Text("Feedback (optional)")},modifier=Modifier.fillMaxWidth(),minLines=2,maxLines=4,colors=beanTextFieldColors())
   }
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.End,verticalAlignment=Alignment.CenterVertically) {
    TextButton(onClick={closeDialog()}) { Text("Cancel") }
    TextButton(enabled=canSave,onClick={
     save(Shot(bagId=0,groundCoffeeG=input.num()!!,yieldG=output.num()!!,timeSec=seconds.toInt(),grindSetting=grind.trim(),note=note.trim()))
    }) { Text("Save") }
   }
  }},
  confirmButton={},
  dismissButton={},
  shape=MaterialTheme.shapes.extraLarge,
  containerColor=CoffeeCream,titleContentColor=DarkRoast,textContentColor=DarkRoast
 )
}

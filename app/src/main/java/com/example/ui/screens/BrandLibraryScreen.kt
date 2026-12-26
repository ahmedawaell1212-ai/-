package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AdAsset
import com.example.data.AiStructuredState
import com.example.data.AssetType
import com.example.data.BrandProfile
import com.example.data.DataUiState
import com.example.data.ShareAndBitmapHelper
import com.example.ui.MulhimViewModel
import com.example.ui.components.AiErrorBanner
import com.example.ui.components.AiShimmerLoadingCard
import com.example.ui.components.EmptyStudioCard
import com.example.ui.components.SectionHeaderRow

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BrandLibraryScreen(
    viewModel: MulhimViewModel,
    brandsState: DataUiState<List<BrandProfile>>,
    assetsState: DataUiState<List<AdAsset>>,
    userEmail: String?,
    userName: String?,
    isGuest: Boolean,
    onGoogleSignIn: () -> Unit,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val brandGenState by viewModel.brandGenState.collectAsStateWithLifecycle()

    var showBrandSheet by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var filterType by remember { mutableStateOf<AssetType?>(null) }

    val brands = (brandsState as? DataUiState.Success)?.data.orEmpty()
    val allAssets = (assetsState as? DataUiState.Success)?.data.orEmpty()
    val filteredAssets = remember(allAssets, searchQuery, filterType) {
        allAssets.filter { asset ->
            val matchesType = filterType == null || asset.typeEnum == filterType
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                asset.title.contains(q, ignoreCase = true) ||
                asset.content.contains(q, ignoreCase = true) ||
                asset.brandName.contains(q, ignoreCase = true)
            matchesType && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Account Header (Cloud Sync when signed in, Optional Sign-In when Guest)
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (isGuest) cs.primaryContainer.copy(alpha = 0.35f) else cs.surfaceContainer,
                border = BorderStroke(1.dp, if (isGuest) cs.primary.copy(alpha = 0.45f) else cs.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isGuest) "وضع الضيف (بدون تسجيل)" else (userName?.ifBlank { "حساب ملهم" } ?: "حساب ملهم"),
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onSurface,
                        )
                        Text(
                            text = if (isGuest) "بياناتك محفوظة محلياً • سجّل بـ Google للمزامنة السحابية" else userEmail.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    if (isGuest) {
                        Button(
                            onClick = onGoogleSignIn,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("guest_upgrade_google_button"),
                        ) {
                            Text("دخول Google")
                        }
                    } else {
                        OutlinedButton(
                            onClick = onSignOut,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("sign_out_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("خروج")
                        }
                    }
                }
            }
        }

        // Brands Section
        item {
            SectionHeaderRow(
                title = "هويات البراند (${brands.size})",
                trailing = {
                    Button(
                        onClick = {
                            viewModel.resetBrandGenState()
                            showBrandSheet = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("new_brand_button"),
                    ) {
                        Icon(Icons.Filled.Add, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("براند جديد")
                    }
                },
            )
        }

        if (brands.isEmpty()) {
            item {
                EmptyStudioCard(
                    title = "لا يوجد براند مسجل بعد",
                    subtitle = "اضغط «براند جديد» واترك الذكاء الاصطناعي يبني لك الشعار اللفظي، الألوان، نبرة الصوت، والجمهور المستهدف.",
                )
            }
        } else {
            items(brands, key = { it.id }) { brand ->
                BrandIdentityCard(
                    brand = brand,
                    onActivate = { viewModel.activateBrand(brand.id) },
                    onDelete = { viewModel.deleteBrand(brand.id) },
                )
            }
        }

        // Saved Assets Library Section
        item {
            Spacer(Modifier.height(6.dp))
            SectionHeaderRow(title = "مكتبة الإعلانات المحفوظة (${allAssets.size})")
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                placeholder = { Text("ابحث في حملاتك ونصوصك...") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("library_search_input"),
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = filterType == null,
                    onClick = { filterType = null },
                    label = { Text("الكل") },
                )
                AssetType.entries.forEach { t ->
                    FilterChip(
                        selected = filterType == t,
                        onClick = { filterType = t },
                        label = { Text(t.labelAr) },
                    )
                }
            }
        }

        if (filteredAssets.isEmpty()) {
            item {
                EmptyStudioCard(
                    title = if (allAssets.isEmpty()) "لا توجد عناصر محفوظة بعد" else "لا توجد نتائج مطابقة",
                    subtitle = "احفظ أي حملة أو نص إعلاني أو تحليل صورة ليظهر هنا تلقائياً.",
                )
            }
        } else {
            items(filteredAssets, key = { it.id }) { asset ->
                SavedAssetCard(
                    asset = asset,
                    onPin = { viewModel.togglePinAsset(asset) },
                    onCopy = { ShareAndBitmapHelper.copyText(context, asset.title, asset.content) },
                    onShare = { ShareAndBitmapHelper.shareText(context, asset.title, asset.content) },
                    onDelete = { viewModel.deleteAsset(asset.id) },
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showBrandSheet) {
        ModalBottomSheet(
            onDismissRequest = { showBrandSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = cs.surface,
        ) {
            BrandBuilderSheetContent(
                genState = brandGenState,
                onGenerateWithAi = { name, industry, brief, dialect ->
                    viewModel.generateBrandIdentity(name, industry, brief, dialect)
                },
                onSaveBrand = { name, industry, audience, tone, dialect, usp, slogan, mission, palette, pillars ->
                    viewModel.saveBrand(
                        name = name,
                        industry = industry,
                        audience = audience,
                        tone = tone,
                        dialect = dialect,
                        usp = usp,
                        slogan = slogan,
                        mission = mission,
                        colorPalette = palette,
                        voicePillars = pillars,
                        onSaved = { showBrandSheet = false },
                    )
                },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BrandIdentityCard(
    brand: BrandProfile,
    onActivate: () -> Unit,
    onDelete: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (brand.activeFlag) cs.primaryContainer.copy(alpha = 0.35f) else cs.surfaceContainer,
        border = BorderStroke(
            width = if (brand.activeFlag) 1.5.dp else 1.dp,
            color = if (brand.activeFlag) cs.primary else cs.outlineVariant,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onActivate() },
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    if (brand.activeFlag) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "نشط",
                            tint = cs.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column {
                        Text(brand.name, style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                        Text(
                            "${brand.industry} • ${brand.dialect}",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.secondary,
                        )
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "حذف البراند", tint = cs.error)
                }
            }
            if (brand.slogan.isNotBlank()) {
                Text("«${brand.slogan}»", style = MaterialTheme.typography.bodyMedium, color = cs.primary)
            }
            if (brand.usp.isNotBlank()) {
                Text(brand.usp, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 2)
            }
            if (brand.colorPalette.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    brand.colorPalette.forEach { hex ->
                        val parsed = parseSafeColor(hex)
                        if (parsed != null) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(parsed)
                                    .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape)
                            )
                        }
                    }
                }
            }
            if (brand.voicePillars.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    brand.voicePillars.forEach { pillar ->
                        Surface(
                            color = cs.surfaceContainerHighest,
                            shape = RoundedCornerShape(50),
                        ) {
                            Text(
                                pillar,
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedAssetCard(
    asset: AdAsset,
    onPin: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cs.surfaceContainer,
        border = BorderStroke(1.dp, if (asset.pinned) cs.primary.copy(alpha = 0.5f) else cs.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = cs.secondaryContainer,
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            asset.typeEnum.labelAr,
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    if (asset.score != null) {
                        Text(
                            "${asset.score}/100",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.primary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                if (asset.brandName.isNotBlank()) {
                    Text(asset.brandName, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                }
            }
            Text(asset.title, style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
            Text(
                text = asset.content,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
                maxLines = if (expanded) Int.MAX_VALUE else 3,
                overflow = TextOverflow.Ellipsis,
            )
            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.6f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row {
                    IconButton(onClick = onPin) {
                        Icon(
                            imageVector = if (asset.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                            contentDescription = "تثبيت",
                            tint = if (asset.pinned) cs.primary else cs.onSurfaceVariant,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    IconButton(onClick = onCopy) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "نسخ", modifier = Modifier.size(19.dp))
                    }
                    IconButton(onClick = onShare) {
                        Icon(Icons.Filled.Share, contentDescription = "مشاركة", modifier = Modifier.size(19.dp))
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Filled.DeleteOutline,
                        contentDescription = "حذف",
                        tint = cs.error,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BrandBuilderSheetContent(
    genState: AiStructuredState<com.example.data.GeneratedBrandIdentity>,
    onGenerateWithAi: (name: String, industry: String, brief: String, dialect: String) -> Unit,
    onSaveBrand: (
        name: String,
        industry: String,
        audience: String,
        tone: String,
        dialect: String,
        usp: String,
        slogan: String,
        mission: String,
        palette: List<String>,
        pillars: List<String>,
    ) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    var name by remember { mutableStateOf("") }
    var industry by remember { mutableStateOf("") }
    var brief by remember { mutableStateOf("") }
    var dialect by remember { mutableStateOf("مصري احترافي") }
    var tone by remember { mutableStateOf("فاخر وملهم") }
    var audience by remember { mutableStateOf("") }
    var usp by remember { mutableStateOf("") }
    var slogan by remember { mutableStateOf("") }
    var mission by remember { mutableStateOf("") }
    var palette by remember { mutableStateOf<List<String>>(emptyList()) }
    var pillars by remember { mutableStateOf<List<String>>(emptyList()) }

    LaunchedEffect(genState) {
        if (genState is AiStructuredState.Success) {
            val d = genState.data
            slogan = d.slogan
            mission = d.mission
            usp = d.usp
            audience = d.audience
            tone = d.tone
            palette = d.colorPalette
            pillars = d.voicePillars
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("بناء هوية البراند بالذكاء الاصطناعي", style = MaterialTheme.typography.headlineSmall, color = cs.onSurface)
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("اسم البراند *") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("brand_name_input"),
        )
        OutlinedTextField(
            value = industry,
            onValueChange = { industry = it },
            label = { Text("المجال / النشاط *") },
            placeholder = { Text("مثال: عطور، قهوة مختصة، أزياء، تطبيق تقني") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("brand_industry_input"),
        )
        OutlinedTextField(
            value = brief,
            onValueChange = { brief = it },
            label = { Text("اشرح فكرة براندك في سطر") },
            minLines = 2,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )

        Text("اللهجة", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("مصري احترافي", "خليجي راقي", "فصحى عصرية", "شامي لطيف").forEach { d ->
                FilterChip(selected = dialect == d, onClick = { dialect = d }, label = { Text(d) })
            }
        }

        OutlinedButton(
            onClick = { onGenerateWithAi(name, industry, brief, dialect) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("ai_generate_brand_button"),
        ) {
            Icon(Icons.Filled.AutoAwesome, null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("ابنِ الهوية كاملة بالذكاء الاصطناعي")
        }

        when (genState) {
            is AiStructuredState.Loading -> AiShimmerLoadingCard("جارٍ بناء هوية براندك...")
            is AiStructuredState.Error -> AiErrorBanner(genState.message)
            else -> Unit
        }

        OutlinedTextField(
            value = slogan,
            onValueChange = { slogan = it },
            label = { Text("الشعار اللفظي (Slogan)") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = usp,
            onValueChange = { usp = it },
            label = { Text("الميزة التنافسية (USP)") },
            minLines = 2,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = audience,
            onValueChange = { audience = it },
            label = { Text("الجمهور المستهدف") },
            minLines = 2,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        if (palette.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("لوحة الألوان:", style = MaterialTheme.typography.labelMedium)
                palette.forEach { hex ->
                    val c = parseSafeColor(hex)
                    if (c != null) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Button(
            onClick = {
                onSaveBrand(name, industry, audience, tone, dialect, usp, slogan, mission, palette, pillars)
            },
            enabled = name.isNotBlank() && industry.isNotBlank(),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("save_brand_button"),
        ) {
            Text("حفظ البراند وتفعيله", style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(24.dp))
    }
}

private fun parseSafeColor(hex: String): Color? = try {
    val clean = hex.trim()
    if (clean.startsWith("#") && (clean.length == 7 || clean.length == 9)) {
        Color(android.graphics.Color.parseColor(clean))
    } else null
} catch (_: Exception) {
    null
}

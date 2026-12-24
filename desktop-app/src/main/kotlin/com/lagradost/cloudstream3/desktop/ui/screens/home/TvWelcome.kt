package com.lagradost.cloudstream3.desktop.ui.screens.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowOutward
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lagradost.cloudstream3.desktop.ui.components.tvFocus
import com.lagradost.cloudstream3.desktop.ui.desktopShortcuts
import com.lagradost.cloudstream3.desktop.ui.navigation.NavController
import com.lagradost.cloudstream3.desktop.ui.navigation.Screen
import com.lagradost.cloudstream3.desktop.ui.screens.browse.BrowseCategory
import kotlin.math.sin
import kotlin.random.Random

@Composable
internal fun TvEmptyHome(nav: NavController, hasProviders: Boolean) {
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        val compact = maxWidth < 900.dp
        val height = (maxWidth * .385f).coerceIn(300.dp, 580.dp)
        Box(Modifier.fillMaxWidth().height(height)) {
            NightSky(Modifier.matchParentSize())
            Column(
                Modifier.align(Alignment.CenterStart).padding(horizontal = if (compact) 20.dp else 44.dp)
                    .widthIn(max = 475.dp),
            ) {
                Text("Welcome to", fontSize = 19.sp, color = MaterialTheme.colorScheme.primary)
                Text("CloudStream", fontSize = if (compact) 40.sp else 62.sp,
                    lineHeight = if (compact) 48.sp else 74.sp, letterSpacing = (-2).sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                Text(
                    if (hasProviders) "Choose a provider with a home page or explore the catalog."
                    else "Add a provider to start watching, or explore the catalog and save titles for later.",
                    Modifier.widthIn(max = if (compact) 315.dp else 380.dp), color = Color(0xFFD2D6E6), fontSize = 16.sp, lineHeight = 24.sp,
                )
                Spacer(Modifier.height(26.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = { nav.navigate(Screen.Extensions) }, modifier = Modifier.height(46.dp).tvFocus(24.dp)) {
                        Icon(Icons.Outlined.Extension, null, Modifier.size(19.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (hasProviders) "Extensions" else "Install extensions")
                    }
                    FilledTonalButton(onClick = { nav.navigate(Screen.Catalog(BrowseCategory.MOVIES)) },
                        colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color(0x33FFFFFF), contentColor = Color.White),
                        modifier = Modifier.height(46.dp).tvFocus(24.dp)) {
                        Text("Explore catalog")
                    }
                }
            }
        }
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp)) {
        Text("Explore", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(16.dp))
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val width = ((maxWidth - 42.dp) / 4).coerceAtLeast(160.dp)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                desktopShortcuts.filter { it.target != Screen.Extensions }.forEach { item ->
                    val shape = RoundedCornerShape(18.dp)
                    Row(Modifier.width(width).height(if (width < 190.dp) 68.dp else 86.dp).clip(shape).background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, Color.White.copy(alpha = .07f), shape).tvFocus(18.dp)
                        .clickable { nav.navigate(item.target) }.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(item.icon, null, tint = MaterialTheme.colorScheme.primary)
                        Text(item.label, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                        if (width >= 190.dp) Icon(Icons.Default.ArrowOutward, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

// The first launch has no provider artwork. Draw the landscape locally, even offline.
@Composable
private fun NightSky(modifier: Modifier) {
    val night = MaterialTheme.colorScheme.background
    Canvas(modifier.clip(RoundedCornerShape(24.dp))) {
        val w = size.width
        val h = size.height
        val sun = Offset(.72f * w, .49f * h)
        val radius = minOf(.28f * h, .17f * w)
        drawRect(Brush.radialGradient(
            0f to Color(0xFFFECAA7), .30f to Color(0xFFA281DC), .52f to Color(0xFF5246AB),
            .78f to Color(0xFF1E275F), 1f to Color(0xFF11152D),
            center = sun + Offset(0f, .25f * h), radius = h * 1.04f,
        ))
        val random = Random(34)
        repeat(300) {
            drawCircle(Color.White.copy(alpha = random.nextFloat() * .75f),
                .3f + random.nextFloat() * 1.1f, Offset(random.nextFloat() * w, random.nextFloat() * h * .69f))
        }
        drawCircle(Brush.verticalGradient(listOf(Color(0xFFFFF1D9), Color(0xFFFFBBA8), Color(0xFFEE849E)),
            sun.y - radius, sun.y + radius), radius, sun)
        val layers = listOf(0xFF7861AB, 0xFF48448D, 0xFF252A62, 0xFF161A39, 0xFF0D1020)
        layers.forEachIndexed { index, color ->
            val ridge = Path().apply {
                moveTo(0f, h)
                var noise = 0f
                for (step in 0..640) {
                    val x = step / 640f
                    noise = noise * .91f + (random.nextFloat() - .5f) * .012f
                    val y = .53f + index * .09f + .09f * sin(x * 14f + index + 3f) +
                        .038f * sin(x * 30f + index * 2f) + .016f * sin(72f * x) + noise
                    lineTo(w * x, h * y)
                }
                lineTo(w, h)
                close()
            }
            drawPath(ridge, Color(color))
        }
        drawRect(Brush.horizontalGradient(0f to night, .25f to night.copy(alpha = .91f), .62f to Color.Transparent))
        drawRect(Brush.verticalGradient(0f to night.copy(alpha = .35f), .24f to Color.Transparent,
            .70f to Color.Transparent, 1f to night))
    }
}

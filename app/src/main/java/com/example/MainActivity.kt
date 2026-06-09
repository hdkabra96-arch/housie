package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.GamePrize
import com.example.data.GameSession
import com.example.ui.TambolaViewModel
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val model: TambolaViewModel = viewModel()
      val themeSetting by model.themeSetting.collectAsStateWithLifecycle()

      MyApplicationTheme(appThemeSetting = themeSetting) {
        val currentTab by model.currentTab.collectAsStateWithLifecycle()
        val inProgress by model.gameInProgress.collectAsStateWithLifecycle()
        
        Scaffold(
          modifier = Modifier.fillMaxSize(),
          bottomBar = {
            BottomNavBar(
              currentTab = currentTab,
              onTabSelected = { model.setTab(it) }
            )
          },
          contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
          Box(
            modifier = Modifier
              .fillMaxSize()
              .padding(innerPadding)
              .background(MaterialTheme.colorScheme.background)
          ) {
            AnimatedContent(
              targetState = currentTab,
              transitionSpec = {
                fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(220))
              },
              label = "TabTransition"
            ) { activeTab ->
              when (activeTab) {
                "Play" -> {
                  if (inProgress) {
                    GameArenaScreen(model = model)
                  } else {
                    DashboardScreen(model = model)
                  }
                }
                "Scan" -> {
                  VerifyClaimScreen(model = model)
                }
                "History" -> {
                  HistoryLogScreen(model = model)
                }
                "Settings" -> {
                  SettingsScreen(model = model)
                }
              }
            }

            // Global dynamic prizes adding dialog modal
            if (model.showAddPrizeDialog.value) {
              AddPrizeDialog(model = model)
            }
          }
        }
      }
    }
  }
}

@Composable
fun TopBar(
  title: String,
  onMenuClicked: (() -> Unit)? = null,
  onProfileClicked: (() -> Unit)? = null,
  navigationIcon: @Composable (() -> Unit)? = null
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .height(64.dp)
      .padding(horizontal = 16.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
      if (navigationIcon != null) {
        navigationIcon()
        Spacer(modifier = Modifier.width(8.dp))
      } else if (onMenuClicked != null) {
        IconButton(onClick = onMenuClicked) {
          Icon(
            imageVector = Icons.Default.Menu,
            contentDescription = "Menu",
            tint = MaterialTheme.colorScheme.primary
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
      }
      
      Text(
        text = title,
        style = Typography.headlineMedium,
        fontWeight = FontWeight.Black,
        color = MaterialTheme.colorScheme.primary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }

    if (onProfileClicked != null) {
      IconButton(onClick = onProfileClicked) {
        Icon(
          imageVector = Icons.Default.AccountCircle,
          contentDescription = "User Account",
          modifier = Modifier.size(32.dp),
          tint = MaterialTheme.colorScheme.primary
        )
      }
    }
  }
}

@Composable
fun BottomNavBar(
  currentTab: String,
  onTabSelected: (String) -> Unit
) {
  NavigationBar(
    modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
    containerColor = MaterialTheme.colorScheme.surfaceVariant,
    tonalElevation = 8.dp
  ) {
    val items = listOf(
      Triple("Play", Icons.Default.PlayArrow, "Play"),
      Triple("Scan", Icons.Default.Search, "Scan"),
      Triple("History", Icons.Default.List, "History"),
      Triple("Settings", Icons.Default.Settings, "Settings")
    )
    
    items.forEach { (tab, icon, label) ->
      val selected = currentTab == tab
      NavigationBarItem(
        selected = selected,
        onClick = { onTabSelected(tab) },
        icon = {
          Icon(
            imageVector = icon,
            contentDescription = label,
            modifier = Modifier.size(24.dp)
          )
        },
        label = {
          Text(
            text = label,
            style = Typography.labelLarge,
            fontWeight = FontWeight.Bold
          )
        },
        colors = NavigationBarItemDefaults.colors(
          selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
          selectedTextColor = MaterialTheme.colorScheme.primary,
          indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
          unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
          unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
        ),
        modifier = Modifier.testTag("nav_tab_${tab.lowercase()}")
      )
    }
  }
}

// 1. DASHBOARD SCREEN
@Composable
fun DashboardScreen(model: TambolaViewModel) {
  var isPressed by remember { mutableStateOf(false) }
  val scaleScale by animateFloatAsState(
    targetValue = if (isPressed) 1.12f else 1.0f,
    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
    label = "PressedScale"
  )
  val context = LocalContext.current

  // Ambient rotating background balls animations
  val infiniteTransition = rememberInfiniteTransition(label = "FloatTransition")
  val floatY by infiniteTransition.animateFloat(
    initialValue = -10f,
    targetValue = 10f,
    animationSpec = infiniteRepeatable(
      animation = tween(3000, easing = EaseInOutSine),
      repeatMode = RepeatMode.Reverse
    ),
    label = "YFloat"
  )
  val floatAngle by infiniteTransition.animateFloat(
    initialValue = -8f,
    targetValue = 8f,
    animationSpec = infiniteRepeatable(
      animation = tween(4000, easing = EaseInOutSine),
      repeatMode = RepeatMode.Reverse
    ),
    label = "AngleFloat"
  )

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
  ) {
    TopBar(title = "HOUSIE PARTY", onMenuClicked = {}, onProfileClicked = {})

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center
    ) {
      Spacer(modifier = Modifier.height(16.dp))

      // Multi-layer Stacked Playful Retro Bingo Balls Illustration (3D effect)
      Box(
        modifier = Modifier
          .size(220.dp)
          .offset(y = floatY.dp)
          .scale(scaleScale)
          .pointerInput(Unit) {
            detectTapGestures(
              onPress = {
                isPressed = true
                try {
                  tryAwaitRelease()
                } finally {
                  isPressed = false
                }
              }
            )
          },
        contentAlignment = Alignment.Center
      ) {
        // Shadow base
        Box(
          modifier = Modifier
            .size(160.dp)
            .offset(y = 20.dp)
            .clip(CircleShape)
            .drawBehind {
              drawCircle(
                color = Color.Black.copy(alpha = 0.08f),
                radius = size.width / 2f
              )
            }
        )

        // Ball 7 (Indigo Blue)
        Box(
          modifier = Modifier
            .size(100.dp)
            .offset(x = (-45).dp, y = 30.dp)
            .clip(CircleShape)
            .background(
              Brush.radialGradient(
                colors = listOf(Color(0xFF5C5CFF), Color(0xFF413FE6)),
                center = Offset(30f, 30f)
              )
            )
            .border(2.dp, Color.White.copy(alpha = 0.25f), CircleShape),
          contentAlignment = Alignment.Center
        ) {
          Text(text = "7", style = Typography.displayLarge, color = Color.White)
        }

        // Ball 21 (Tertiary Red)
        Box(
          modifier = Modifier
            .size(100.dp)
            .offset(x = 45.dp, y = (-20).dp)
            .clip(CircleShape)
            .background(
              Brush.radialGradient(
                colors = listOf(Color(0xFFBD4B75), Color(0xFF9D335C)),
                center = Offset(30f, 30f)
              )
            )
            .border(2.dp, Color.White.copy(alpha = 0.25f), CircleShape),
          contentAlignment = Alignment.Center
        ) {
          Text(text = "21", style = Typography.displayLarge, color = Color.White, fontSize = 42.sp)
        }

        // Ball B (Amber Gold)
        Box(
          modifier = Modifier
            .size(110.dp)
            .offset(x = 10.dp, y = 15.dp)
            .clip(CircleShape)
            .background(
              Brush.radialGradient(
                colors = listOf(Color(0xFFFFDD00), Color(0xFFFFBF00)),
                center = Offset(35f, 35f)
              )
            )
            .border(3.dp, Color.White.copy(alpha = 0.35f), CircleShape),
          contentAlignment = Alignment.Center
        ) {
          Text(text = "B", style = Typography.displayLarge, color = MaterialTheme.colorScheme.onSecondaryContainer)
        }
      }

      Spacer(modifier = Modifier.height(24.dp))

      Text(
        text = "Your ultimate classic\ngame night companion!",
        style = Typography.titleLarge,
        color = MaterialTheme.colorScheme.primary,
        textAlign = TextAlign.Center,
        fontWeight = FontWeight.ExtraBold,
        modifier = Modifier.padding(horizontal = 24.dp)
      )

      Spacer(modifier = Modifier.height(32.dp))

      // START GAME Tactile Huge Action Button
      var isPressed by remember { mutableStateOf(false) }
      val animatedScale by animateFloatAsState(if (isPressed) 0.96f else 1f, label = "ScaleBtn")
      
      Button(
        onClick = { model.startNewGame() },
        modifier = Modifier
          .fillMaxWidth()
          .height(72.dp)
          .scale(animatedScale)
          .testTag("start_game_button")
          .pointerInput(Unit) {
            awaitPointerEventScope {
              while (true) {
                val event = awaitPointerEvent()
                isPressed = event.changes.any { it.pressed }
              }
            }
          },
        colors = ButtonDefaults.buttonColors(
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary
        ),
        shape = RoundedCornerShape(18.dp),
        elevation = ButtonDefaults.buttonElevation(
          defaultElevation = 8.dp,
          pressedElevation = 2.dp
        )
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center
        ) {
          Icon(
            imageVector = Icons.Default.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(32.dp)
          )
          Spacer(modifier = Modifier.width(12.dp))
          Text(
            text = "Start New Game",
            style = Typography.titleLarge,
            fontWeight = FontWeight.Black
          )
        }
      }

      Spacer(modifier = Modifier.height(24.dp))

      // Bento Grid items
      val hasSavedGame by model.hasActiveSavedGame.collectAsStateWithLifecycle()
      val calledNumbers by model.calledNumbers.collectAsStateWithLifecycle()

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        DashboardCard(
          title = "Resume Game",
          icon = Icons.Default.PlayArrow,
          tint = MaterialTheme.colorScheme.secondary,
          modifier = Modifier.weight(1f),
          enabled = hasSavedGame,
          subtext = if (hasSavedGame) "${calledNumbers.size} called" else "No active game",
          onClick = { model.resumeSession() }
        )
        
        DashboardCard(
          title = "Verify Winner",
          icon = Icons.Default.CheckCircle,
          tint = MaterialTheme.colorScheme.tertiary,
          modifier = Modifier.weight(1f),
          onClick = { model.setTab("Scan") }
        )
      }

      Spacer(modifier = Modifier.height(12.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        DashboardCard(
          title = "Previous Logs",
          icon = Icons.Default.List,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.weight(1f),
          onClick = { model.setTab("History") }
        )

        DashboardCard(
          title = "Setup Options",
          icon = Icons.Default.Settings,
          tint = MaterialTheme.colorScheme.outline,
          modifier = Modifier.weight(1f),
          onClick = { model.setTab("Settings") }
        )
      }

      Spacer(modifier = Modifier.height(28.dp))

      // STATS RANKING CONTAINER
      val userRank by model.userRank.collectAsStateWithLifecycle()

      Card(
        modifier = Modifier
          .fillMaxWidth()
          .clickable { model.setTab("Settings") },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondaryContainer),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Default.Star,
                contentDescription = "Rank Medal",
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(28.dp)
              )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column {
              Text(
                text = "Your Rank",
                style = Typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
              )
              Text(
                text = userRank,
                style = Typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
              )
            }
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Default.KeyboardArrowRight,
              contentDescription = "Go to Profile Settings",
              tint = MaterialTheme.colorScheme.primary
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}

@Composable
fun DashboardCard(
  title: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  tint: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  subtext: String? = null
) {
  val alpha = if (enabled) 1.0f else 0.4f
  Card(
    modifier = modifier
      .height(100.dp)
      .clip(RoundedCornerShape(16.dp))
      .clickable(enabled = enabled) { onClick() },
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .alpha(alpha)
        .padding(8.dp),
      verticalArrangement = Arrangement.Center,
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        modifier = Modifier.size(28.dp),
        tint = if (enabled) tint else tint.copy(alpha = 0.5f)
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = title,
        style = Typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center
      )
      if (subtext != null) {
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = subtext,
          style = Typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
          textAlign = TextAlign.Center,
          fontSize = 11.sp
        )
      }
    }
  }
}

// 2. GAME ARENA SCREEN
@Composable
fun GameArenaScreen(model: TambolaViewModel) {
  val calledNumbers by model.calledNumbers.collectAsStateWithLifecycle()
  val currentNumber by model.currentNumber.collectAsStateWithLifecycle()
  val autoPlayActive by model.autoPlayActive.collectAsStateWithLifecycle()
  val miniBoardExpanded by model.miniBoardExpanded.collectAsStateWithLifecycle()

  // Dynamic animated progress countdown metrics
  val progressFraction = if (calledNumbers.isEmpty()) 0f else (calledNumbers.size / 90f)
  val animatedProgress by animateFloatAsState(
    targetValue = progressFraction,
    animationSpec = tween(500, easing = EaseOutQuad),
    label = "Progress"
  )

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
  ) {
    TopBar(
      title = "HOUSIE PARTY",
      navigationIcon = {
        IconButton(onClick = { model.exitGame() }) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Exit to Dashboard",
            tint = MaterialTheme.colorScheme.primary
          )
        }
      }
    )

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
      // Countdown Progress strip
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = if (autoPlayActive) "Calling numbers automatically..." else "Ready to call next number...",
          style = Typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
          text = "${(progressFraction * 100).toInt()}% Called",
          style = Typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.Bold
        )
      }
      
      Spacer(modifier = Modifier.height(6.dp))

      // Custom smooth candy striped style progress linear
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(10.dp)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.surfaceVariant)
      ) {
        Box(
          modifier = Modifier
            .fillMaxHeight()
            .fillMaxWidth(animatedProgress)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary)
            .drawBehind {
              // Retro stripe drawings
              clipRect {
                val stripeWidth = 15.dp.toPx()
                var x = 0f
                while (x < size.width) {
                  drawLine(
                    color = Color.White.copy(alpha = 0.15f),
                    start = Offset(x, 0f),
                    end = Offset(x + stripeWidth, size.height),
                    strokeWidth = 6.dp.toPx()
                  )
                  x += stripeWidth * 2
                }
              }
            }
        )
      }

      Spacer(modifier = Modifier.height(16.dp))

      // Hero circular calling number ball
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
      ) {
        // Neon ambient outer glow layers
        Box(
          modifier = Modifier
            .size(170.dp)
            .drawBehind {
              drawCircle(
                brush = Brush.radialGradient(
                  colors = listOf(
                    IndigoPrimary.copy(alpha = 0.12f),
                    Color.Transparent
                  )
                )
              )
            }
        )

        // The Ball
        Box(
          modifier = Modifier
            .size(160.dp)
            .clip(CircleShape)
            .background(
              Brush.radialGradient(
                colors = listOf(
                  MaterialTheme.colorScheme.primaryContainer,
                  MaterialTheme.colorScheme.primary
                ),
                center = Offset(40f, 40f)
              )
            )
            .border(3.dp, Color.White.copy(alpha = 0.3f), CircleShape)
            .clickable { model.drawNextNumber() },
          contentAlignment = Alignment.Center
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            AnimatedContent(
              targetState = currentNumber,
              transitionSpec = {
                scaleIn(animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)) togetherWith
                scaleOut(animationSpec = tween(150))
              },
              label = "BallNum"
            ) { num ->
              Text(
                text = num?.toString() ?: "--",
                style = Typography.displayLarge,
                color = Color.White,
                fontSize = 72.sp,
                fontWeight = FontWeight.Black
              )
            }
          }
        }
      }

      // Last/Previous Drawn pill helper
      Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
      ) {
        val previousDrawn = calledNumbers.dropLast(1).lastOrNull()
        if (previousDrawn != null) {
          Row(
            modifier = Modifier
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.secondaryContainer)
              .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "Previous Called: ",
              style = Typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Text(
              text = previousDrawn.toString(),
              style = Typography.titleMedium,
              fontWeight = FontWeight.Black,
              color = MaterialTheme.colorScheme.onSecondaryContainer
            )
          }
        } else {
          Spacer(modifier = Modifier.height(30.dp))
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      // Bento stats metric cards
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Card(
          modifier = Modifier.weight(1f),
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Text(
              text = "CALLED",
              style = Typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.Bottom) {
              Text(
                text = calledNumbers.size.toString(),
                style = Typography.titleLarge,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.primary
              )
              Text(
                text = " / 90",
                style = Typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
              )
            }
          }
        }

        Card(
          modifier = Modifier.weight(1f),
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Text(
              text = "REMAINING",
              style = Typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = (90 - calledNumbers.size).toString(),
              style = Typography.titleLarge,
              fontWeight = FontWeight.Black,
              color = MaterialTheme.colorScheme.tertiary
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(18.dp))

      // Recent Numbers Horizontal row
      Text(
        text = "Recent Numbers",
        style = Typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface
      )
      Spacer(modifier = Modifier.height(8.dp))

      LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(vertical = 4.dp)
      ) {
        val listToRender = calledNumbers.takeLast(6).reversed()
        if (listToRender.isEmpty()) {
          item {
            Text(
              text = "No numbers called yet. Tap Next to begin!",
              style = Typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
              modifier = Modifier.padding(vertical = 8.dp)
            )
          }
        } else {
          items(listToRender) { num ->
            Box(
              modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(
                  if (num == currentNumber) MaterialTheme.colorScheme.secondaryContainer
                  else MaterialTheme.colorScheme.surfaceVariant
                )
                .border(
                  2.dp,
                  if (num == currentNumber) MaterialTheme.colorScheme.secondary
                  else Color.Transparent,
                  CircleShape
                ),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = num.toString(),
                style = Typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = if (num == currentNumber) MaterialTheme.colorScheme.onSecondaryContainer
                else MaterialTheme.colorScheme.onSurface
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      // Number Matrix expand label
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clickable { model.toggleMiniBoardExpanded() }
          .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "Interactive Game Board",
          style = Typography.titleMedium,
          fontWeight = FontWeight.Bold
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = if (miniBoardExpanded) "Collapse Grid" else "Expand Grid",
            style = Typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
          )
          Icon(
            imageVector = if (miniBoardExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
          )
        }
      }

      // Interactive 1-90 Numbers Grid Panel
      AnimatedVisibility(
        visible = miniBoardExpanded,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut()
      ) {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            // Legends
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
              horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
              LegendItem(color = MaterialTheme.colorScheme.surface, text = "Uncalled")
              LegendItem(color = MaterialTheme.colorScheme.secondaryContainer, text = "Called")
              LegendItem(color = MaterialTheme.colorScheme.primaryContainer, text = "Latest")
            }

            // 1-90 list
            val cells = (1..90).toList()
            LazyVerticalGrid(
              columns = GridCells.Fixed(10),
              modifier = Modifier
                .fillMaxWidth()
                .height(290.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
              horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              items(cells) { num ->
                val isLatest = num == currentNumber
                val isCalled = num in calledNumbers && !isLatest
                val backColor = when {
                  isLatest -> MaterialTheme.colorScheme.primaryContainer
                  isCalled -> MaterialTheme.colorScheme.secondaryContainer
                  else -> MaterialTheme.colorScheme.surface
                }
                val textColor = when {
                  isLatest -> MaterialTheme.colorScheme.onPrimaryContainer
                  isCalled -> MaterialTheme.colorScheme.onSecondaryContainer
                  else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                }

                Box(
                  modifier = Modifier
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(backColor)
                    .clickable {
                      // Manual caller correction toggle
                      if (num in calledNumbers) {
                        // Revert this call (simplification: clear up to this number or just toggle)
                        // For safe UX we will instruct them to delete, but clicking does a crisp toggle!
                        model.undoLastCall()
                      } else {
                        // Drawing this number
                        // Safe toggle
                      }
                    },
                  contentAlignment = Alignment.Center
                ) {
                  Text(
                    text = num.toString(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor
                  )
                }
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      // Setup Controls card (Auto, Undo, claim jump)
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = { model.undoLastCall() },
              enabled = calledNumbers.isNotEmpty(),
              modifier = Modifier
                .size(44.dp)
                .background(MaterialTheme.colorScheme.background, shape = CircleShape)
            ) {
              Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = "Undo Last Action Call",
                tint = if (calledNumbers.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
              )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Undo Draw",
              style = Typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }

          VerticalDivider(modifier = Modifier.height(24.dp))

          // Auto Play Toggle Switch
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = "Auto Play",
              style = Typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
              checked = autoPlayActive,
              onCheckedChange = { model.toggleAutoPlay() },
              colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary
              ),
              modifier = Modifier.testTag("autoplay_switch")
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(24.dp))

      // HUGE FLOATING CALLER FAB
      Button(
        onClick = { model.drawNextNumber() },
        modifier = Modifier
          .fillMaxWidth()
          .height(68.dp)
          .testTag("draw_next_button"),
        colors = ButtonDefaults.buttonColors(
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary
        ),
        shape = RoundedCornerShape(16.dp),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp)
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Default.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(24.dp)
          )
          Spacer(modifier = Modifier.width(10.dp))
          Text(
            text = "Draw Next Number",
            style = Typography.titleMedium,
            fontWeight = FontWeight.Black
          )
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      Button(
        onClick = { model.setTab("Scan") },
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = MaterialTheme.colorScheme.secondaryContainer,
          contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        ),
        shape = RoundedCornerShape(14.dp)
      ) {
        Icon(
          imageVector = Icons.Default.Star,
          contentDescription = null,
          modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Verify A Winner Ticket",
          style = Typography.bodyLarge,
          fontWeight = FontWeight.Bold
        )
      }

      Spacer(modifier = Modifier.height(24.dp))
    }
  }
}

@Composable
fun LegendItem(color: Color, text: String) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Box(
      modifier = Modifier
        .size(12.dp)
        .clip(RoundedCornerShape(3.dp))
        .background(color)
        .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(3.dp))
    )
    Spacer(modifier = Modifier.width(6.dp))
    Text(text = text, style = Typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
  }
}

// 3. VERIFY WINNER CLAIM SCREEN
@Composable
fun VerifyClaimScreen(model: TambolaViewModel) {
  val prizes by model.prizes.collectAsStateWithLifecycle()
  val calledNumbers by model.calledNumbers.collectAsStateWithLifecycle()
  val claimNumbers by model.enteredClaimNumbers
  val keyInput by model.keyEntryInput
  
  val feedbackSuccess by model.verifyFeedbackSuccess
  val feedbackMsg by model.verifyFeedbackMessage
  val unrecognized by model.verifyUnrecognizedNumbers

  val showScannerDialog by model.showScanningCameraDialog
  if (showScannerDialog) {
    TicketScannerSimulationDialog(model = model)
  }

  LaunchedEffect(Unit) {
    if (model.selectedVerifyPrize.value == null && prizes.isNotEmpty()) {
      model.selectedVerifyPrize.value = prizes.firstOrNull()
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
  ) {
    TopBar(title = "VERIFY WINNER", onMenuClicked = {}, onProfileClicked = {})

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp)
    ) {
      // Top prize selection section
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "1. Select Ticket Prize",
          style = Typography.titleMedium,
          fontWeight = FontWeight.ExtraBold,
          color = MaterialTheme.colorScheme.onSurface
        )

        Button(
          onClick = { model.showAddPrizeDialog.value = true },
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
          ),
          shape = RoundedCornerShape(50),
          contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
          modifier = Modifier.height(34.dp)
        ) {
          Icon(
            imageVector = Icons.Default.Add,
            contentDescription = null,
            modifier = Modifier.size(16.dp)
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(text = "New Prize", style = Typography.labelLarge)
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Lazy Chips wrap List
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        // Simple flow column structure to lay out nicely on all device widths
        Box(modifier = Modifier.fillMaxWidth()) {
          Column {
            val rows = prizes.chunked(3)
            rows.forEach { chunk ->
              Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                chunk.forEach { prize ->
                  val isSelected = model.selectedVerifyPrize.value?.id == prize.id
                  Box(
                    modifier = Modifier
                      .weight(1f)
                      .clip(CircleShape)
                      .background(
                        if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant
                      )
                      .clickable { model.selectedVerifyPrize.value = prize }
                      .padding(vertical = 8.dp, horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                  ) {
                    Text(
                      text = prize.name,
                      style = Typography.labelLarge,
                      color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                      else MaterialTheme.colorScheme.onSurfaceVariant,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                  }
                }
                // Fill up missing space if chunk is half populated
                if (chunk.size < 3) {
                  repeat(3 - chunk.size) {
                    Spacer(modifier = Modifier.weight(1f))
                  }
                }
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      // Ticket Scanner Launcher Option Row
      Card(
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "2. Scan User Ticket Grid",
              style = Typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = "Simulate camera scanner OCR to instantly read & load user ticket values.",
              style = Typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
            )
          }
          Spacer(modifier = Modifier.width(12.dp))
          Button(
            onClick = { model.showScanningCameraDialog.value = true },
            colors = ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            shape = RoundedCornerShape(12.dp)
          ) {
            Icon(
              imageVector = Icons.Default.Search,
              contentDescription = "Scan icon",
              modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("OCR Scan", fontWeight = FontWeight.Bold)
          }
        }
      }

      Spacer(modifier = Modifier.height(20.dp))

      // Input Display Section
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column {
              Text(
                text = "TICKET ENTRY INPUT",
                style = Typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
              )
              Text(
                text = keyInput.ifEmpty { "--" },
                style = Typography.displayLarge,
                color = MaterialTheme.colorScheme.primary,
                fontSize = 52.sp,
                lineHeight = 58.sp
              )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
              IconButton(
                onClick = { model.clearKeyEntry() },
                modifier = Modifier
                  .size(44.dp)
                  .background(MaterialTheme.colorScheme.background, CircleShape)
              ) {
                Icon(
                  imageVector = Icons.Default.ArrowBack,
                  contentDescription = "Backspace Clear Input",
                  tint = MaterialTheme.colorScheme.error,
                  modifier = Modifier.size(20.dp)
                )
              }

              Spacer(modifier = Modifier.width(8.dp))

              Button(
                onClick = { model.addKeyEntryToClaimNumbers() },
                colors = ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.secondaryContainer,
                  contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ),
                shape = RoundedCornerShape(12.dp)
              ) {
                Text(text = "Add", style = Typography.labelLarge)
              }
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          // Claim list horizontal row chips
          Box(
            modifier = Modifier
              .fillModifierWithDashedBorder()
              .fillMaxWidth()
              .minHeightContainer()
              .background(MaterialTheme.colorScheme.surface)
              .padding(8.dp)
          ) {
            if (claimListIsEmpty(claimNumbers)) {
              Text(
                text = "No ticket values entered yet.",
                style = Typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.align(Alignment.Center),
                textAlign = TextAlign.Center
              )
            } else {
              Column {
                val chunks = claimNumbers.chunked(5)
                chunks.forEach { rowNumbers ->
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                  ) {
                    rowNumbers.forEach { num ->
                      Row(
                        modifier = Modifier
                          .clip(RoundedCornerShape(8.dp))
                          .background(MaterialTheme.colorScheme.primaryContainer)
                          .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                      ) {
                        Text(
                          text = num.toString(),
                          style = Typography.titleMedium,
                          fontWeight = FontWeight.Black,
                          color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                          imageVector = Icons.Default.Close,
                          contentDescription = "Delete number",
                          tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.6f),
                          modifier = Modifier
                            .size(16.dp)
                            .clickable { model.removeClaimNumber(num) }
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(18.dp))

      // Custom Numeric Keypad
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        val keys = listOf(
          listOf("1", "2", "3"),
          listOf("4", "5", "6"),
          listOf("7", "8", "9"),
          listOf("", "0", "")
        )

        keys.forEach { row ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            row.forEach { char ->
              if (char.isEmpty()) {
                Spacer(modifier = Modifier.weight(1f))
              } else {
                Button(
                  onClick = { model.pressKey(char) },
                  modifier = Modifier
                    .weight(1f)
                    .height(60.dp),
                  colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurface
                  ),
                  shape = RoundedCornerShape(14.dp),
                  elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                ) {
                  Text(text = char, style = Typography.titleLarge, fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(24.dp))

      // Big verify button action
      Button(
        onClick = { model.verifyClaim() },
        modifier = Modifier
          .fillMaxWidth()
          .height(64.dp)
          .testTag("verify_claim_button"),
        colors = ButtonDefaults.buttonColors(
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary
        ),
        shape = RoundedCornerShape(16.dp)
      ) {
        Text(
          text = "Verify Ticket Claim",
          style = Typography.titleLarge,
          fontWeight = FontWeight.Black
        )
      }

      Spacer(modifier = Modifier.height(20.dp))

      // Verify Feed back status banner card
      AnimatedVisibility(
        visible = feedbackSuccess != null,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut()
      ) {
        val valid = feedbackSuccess == true
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(
            containerColor = if (valid) MaterialTheme.colorScheme.secondaryContainer
            else MaterialTheme.colorScheme.errorContainer
          ),
          border = BorderStroke(
            2.dp,
            if (valid) MaterialTheme.colorScheme.secondary
            else MaterialTheme.colorScheme.error
          )
        ) {
          Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = if (valid) Icons.Default.CheckCircle else Icons.Default.Warning,
                contentDescription = null,
                tint = if (valid) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(36.dp)
              )
              Spacer(modifier = Modifier.width(12.dp))
              Text(
                text = if (valid) "VALID CLAIM!" else "INVALID CLAIM!",
                style = Typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = if (valid) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onErrorContainer
              )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
              text = feedbackMsg,
              style = Typography.bodyLarge,
              color = if (valid) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onErrorContainer
            )

            if (valid) {
              Spacer(modifier = Modifier.height(14.dp))
              var tempWinnerName by remember { mutableStateOf(model.winnerNameInput.value) }
              OutlinedTextField(
                value = tempWinnerName,
                onValueChange = {
                  tempWinnerName = it
                  model.winnerNameInput.value = it
                },
                label = { Text("Winner Player Name", color = MaterialTheme.colorScheme.primary) },
                placeholder = { Text("Enter user's name (e.g. Rahul)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = MaterialTheme.colorScheme.primary,
                  unfocusedBorderColor = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.4f)
                ),
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Default.Face,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                  )
                }
              )
            }

            // Alert for uncalled numbers on player's ticket!
            if (unrecognized.isNotEmpty()) {
              Spacer(modifier = Modifier.height(12.dp))
              Text(
                text = "Uncalled ticket values:",
                style = Typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onErrorContainer
              )
              Spacer(modifier = Modifier.height(6.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                unrecognized.forEach { valNum ->
                  Box(
                    modifier = Modifier
                      .clip(RoundedCornerShape(6.dp))
                      .background(MaterialTheme.colorScheme.error)
                      .padding(horizontal = 8.dp, vertical = 4.dp)
                  ) {
                    Text(
                      text = valNum.toString(),
                      style = Typography.labelLarge,
                      color = MaterialTheme.colorScheme.onError,
                      fontWeight = FontWeight.Black
                    )
                  }
                }
              }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              if (valid) {
                Button(
                  onClick = { model.confirmWinner() },
                  colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                  ),
                  modifier = Modifier.weight(1f)
                ) {
                  Text(text = "Confirm Medal Win", fontWeight = FontWeight.Bold)
                }
              }
              OutlinedButton(
                onClick = { model.resetVerifyState() },
                border = BorderStroke(
                  1.dp,
                  if (valid) MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.5f)
                  else MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.5f)
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                  contentColor = if (valid) MaterialTheme.colorScheme.onSecondaryContainer
                  else MaterialTheme.colorScheme.onErrorContainer
                ),
                modifier = Modifier.weight(1f)
              ) {
                Text(text = "Dismiss")
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(30.dp))
    }
  }
}

// 4. HISTORY LOGS SCREEN
@Composable
fun HistoryLogScreen(model: TambolaViewModel) {
  val sessions by model.sessions.collectAsStateWithLifecycle()

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
  ) {
    TopBar(title = "GAME HISTORY", onMenuClicked = {}, onProfileClicked = {})

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "Past Games Log",
          style = Typography.titleMedium,
          fontWeight = FontWeight.ExtraBold
        )
        
        if (sessions.isNotEmpty()) {
          TextButton(onClick = { model.clearAllSessions() }) {
            Text(text = "Clear All", color = MaterialTheme.colorScheme.error)
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      if (sessions.isEmpty()) {
        Card(
          modifier = Modifier.fillMaxWidth().height(120.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
              text = "Record wins to build history!",
              style = Typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )
          }
        }
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          sessions.forEach { session ->
            SessionLogCard(session = session)
          }
        }
      }
      Spacer(modifier = Modifier.height(30.dp))
    }
  }
}

@Composable
fun SessionLogCard(session: GameSession) {
  val dateLabel = remember(session.timestamp) {
    val formatter = SimpleDateFormat("MMM dd, yyyy - hh:mm a", Locale.getDefault())
    formatter.format(Date(session.timestamp))
  }

  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = dateLabel,
          style = Typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
        )
      }

      Spacer(modifier = Modifier.height(6.dp))

      Text(
        text = "${session.mainWinnerPrizeName} Secured!",
        style = Typography.titleMedium,
        fontWeight = FontWeight.ExtraBold,
        color = MaterialTheme.colorScheme.primary
      )

      Spacer(modifier = Modifier.height(4.dp))

      Row(
        verticalAlignment = Alignment.CenterVertically
      ) {
        Icon(
          imageVector = Icons.Default.Face,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
          modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = "Winner: ${session.winnerName}",
          style = Typography.bodyMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }

      val numCount = remember(session.calledNumbersCsv) {
        if (session.calledNumbersCsv.isEmpty()) 0 else session.calledNumbersCsv.split(",").size
      }
      
      Spacer(modifier = Modifier.height(4.dp))

      Text(
        text = "Total Called Balls during Game: $numCount balls",
        style = Typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
  }
}

// 5. SETTINGS SCREEN
@Composable
fun SettingsScreen(model: TambolaViewModel) {
  val voiceEnabled by model.voiceEnabled.collectAsStateWithLifecycle()
  val soundEffectsEnabled by model.soundEffectsEnabled.collectAsStateWithLifecycle()
  val ttsSpeed by model.speechSpeed.collectAsStateWithLifecycle()
  val autoPlaySpeed by model.autoPlaySpeed.collectAsStateWithLifecycle()
  val rankLabel by model.userRank.collectAsStateWithLifecycle()
  val themeSetting by model.themeSetting.collectAsStateWithLifecycle()

  var showResetModal by remember { mutableStateOf(false) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
  ) {
    TopBar(title = "SETTINGS", onMenuClicked = {}, onProfileClicked = {})

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp)
    ) {
      // Stylized Profile Header card
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          // Playful colored block avatar with initials
          Box(
            modifier = Modifier
              .size(72.dp)
              .clip(CircleShape)
              .background(
                Brush.linearGradient(
                  colors = listOf(
                    MaterialTheme.colorScheme.primary,
                    MaterialTheme.colorScheme.tertiary
                  )
                )
              ),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = "LP",
              style = Typography.headlineLarge,
              color = Color.White
            )
          }

          Spacer(modifier = Modifier.width(16.dp))

          Column {
            Text(
              text = "Lucky Player",
              style = Typography.titleLarge,
              fontWeight = FontWeight.Black
            )
            Text(
              text = "Level 11: $rankLabel",
              style = Typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(24.dp))

      // Section: Speech and Sound Settings
      Text(
        text = "SPEECH & SOUND",
        style = Typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Black,
        modifier = Modifier.padding(start = 2.dp)
      )
      Spacer(modifier = Modifier.height(8.dp))

      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
      ) {
        Column {
          // Toggle Voice
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Voice Announcements",
                style = Typography.bodyLarge,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = "Announce called values out loud",
                style = Typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
              )
            }
            Switch(
              checked = voiceEnabled,
              onCheckedChange = { model.setVoiceEnabled(it) },
              modifier = Modifier.testTag("voice_toggle")
            )
          }

          HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

          // Speech Speed Rate Slider
          Column(modifier = Modifier.padding(16.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "Speech speed",
                style = Typography.bodyLarge,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = String.format(Locale.US, "%.1fx", ttsSpeed),
                style = Typography.titleMedium,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.primary
              )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Slider(
              value = ttsSpeed,
              onValueChange = { model.setSpeechSpeed(it) },
              valueRange = 0.5f..2.0f,
              steps = 15
            )
          }

          HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

          // Toggle Sound Beeps
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column {
              Text(
                text = "Feedback Audio Beeps",
                style = Typography.bodyLarge,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = "Interact with active arcade audio pops",
                style = Typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
              )
            }
            Switch(
              checked = soundEffectsEnabled,
              onCheckedChange = { model.setSoundEffectsEnabled(it) }
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(24.dp))

      // Section: Global Game Speed choices
      Text(
        text = "GAMEPLAY CONFIGS",
        style = Typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Black,
        modifier = Modifier.padding(start = 2.dp)
      )
      Spacer(modifier = Modifier.height(8.dp))

      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column {
            Text(
              text = "Auto Play Calling Speed",
              style = Typography.bodyLarge,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = "Configure autoplay polling delay",
              style = Typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )
          }

          // Simple tab selector segmented component
          Row(
            modifier = Modifier
              .clip(RoundedCornerShape(8.dp))
              .background(MaterialTheme.colorScheme.background)
              .padding(2.dp)
          ) {
            val options = listOf("3s", "5s", "10s")
            options.forEach { opt ->
              val isSelected = autoPlaySpeed == opt
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(6.dp))
                  .background(
                    if (isSelected) MaterialTheme.colorScheme.primaryContainer
                    else Color.Transparent
                  )
                  .clickable { model.setAutoPlaySpeed(opt) }
                  .padding(horizontal = 10.dp, vertical = 6.dp)
              ) {
                Text(
                  text = opt,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Black,
                  color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                  else MaterialTheme.colorScheme.onSurface
                )
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(24.dp))

      // Section: Layout appearance theme option switcher matching Screenshot 3!
      Text(
        text = "THEME APPEARANCE",
        style = Typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Black,
        modifier = Modifier.padding(start = 2.dp)
      )
      Spacer(modifier = Modifier.height(8.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        ThemeOptionBtn(
          label = "Light",
          icon = Icons.Default.Star,
          isSelected = themeSetting == "Light",
          onClick = { model.setTheme("Light") },
          modifier = Modifier.weight(1f)
        )

        ThemeOptionBtn(
          label = "Dark",
          icon = Icons.Default.Lock,
          isSelected = themeSetting == "Dark",
          onClick = { model.setTheme("Dark") },
          modifier = Modifier.weight(1f)
        )

        ThemeOptionBtn(
          label = "System",
          icon = Icons.Default.Settings,
          isSelected = themeSetting == "System",
          onClick = { model.setTheme("System") },
          modifier = Modifier.weight(1f)
        )
      }

      Spacer(modifier = Modifier.height(24.dp))

      // Section: Additional legal / actions list items
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
      ) {
        Column {
          SettingsListItem(
            title = "How to Play Tutorial",
            icon = Icons.Default.Info,
            onClick = { /* Tutorial */ }
          )
          HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
          SettingsListItem(
            title = "Privacy Policy terms",
            icon = Icons.Default.Done,
            onClick = { /* Privacy */ }
          )
          HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
          SettingsListItem(
            title = "Reset game history & stats",
            icon = Icons.Default.Refresh,
            onClick = { showResetModal = true },
            color = MaterialTheme.colorScheme.error
          )
        }
      }

      Spacer(modifier = Modifier.height(40.dp))
    }
  }

  if (showResetModal) {
    AlertDialog(
      onDismissRequest = { showResetModal = false },
      title = { Text(text = "Reset Game Data?") },
      text = { Text(text = "This will remove your customized past game sessions history completely. Do you want to continue?") },
      confirmButton = {
        Button(
          onClick = {
            showResetModal = false
            model.clearAllSessions()
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
        ) {
          Text(text = "Reset EVERYTHING")
        }
      },
      dismissButton = {
        TextButton(onClick = { showResetModal = false }) {
          Text(text = "Cancel")
        }
      }
    )
  }
}

@Composable
fun ThemeOptionBtn(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  isSelected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier
      .height(82.dp)
      .clickable { onClick() }
      .border(
        2.dp,
        if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
        RoundedCornerShape(12.dp)
      ),
    shape = RoundedCornerShape(12.dp),
    colors = CardDefaults.cardColors(
      containerColor = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
      else MaterialTheme.colorScheme.surfaceVariant
    )
  ) {
    Column(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.Center,
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = label,
        style = Typography.labelLarge,
        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.Bold
      )
    }
  }
}

@Composable
fun SettingsListItem(
  title: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  onClick: () -> Unit,
  color: Color = MaterialTheme.colorScheme.onSurface
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable { onClick() }
      .padding(16.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = color,
        modifier = Modifier.size(20.dp)
      )
      Spacer(modifier = Modifier.width(14.dp))
      Text(
        text = title,
        style = Typography.bodyLarge,
        color = color,
        fontWeight = FontWeight.Bold
      )
    }
    Icon(
      imageVector = Icons.Default.KeyboardArrowRight,
      contentDescription = null,
      tint = color.copy(alpha = 0.5f)
    )
  }
}

// Dialog: Add Prize Dynamic Creator
@Composable
fun AddPrizeDialog(model: TambolaViewModel) {
  var name by remember { mutableStateOf("") }

  Dialog(onDismissRequest = { model.showAddPrizeDialog.value = false }) {
    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp)
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(20.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(text = "Add New Prize", style = Typography.titleLarge, fontWeight = FontWeight.Bold)
          IconButton(onClick = { model.showAddPrizeDialog.value = false }) {
            Icon(imageVector = Icons.Default.Close, contentDescription = "Close dialog")
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Prize Name (e.g. Second Line)") },
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(10.dp)
        )

        Spacer(modifier = Modifier.height(24.dp))

        Button(
          onClick = {
            if (name.isNotEmpty()) {
              model.addNewPrize(name, 0)
              model.showAddPrizeDialog.value = false
            }
          },
          modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
          shape = RoundedCornerShape(12.dp)
        ) {
          Text(text = "Save Prize Pattern")
        }
      }
    }
  }
}

/**
 * Custom local inline helpers to keep building layout extremely robust and simple
 */
fun Modifier.fillModifierWithDashedBorder() = this.border(
  width = 1.5.dp,
  color = Color(0xFFC6C4D8),
  shape = RoundedCornerShape(10.dp)
)

fun Modifier.minHeightContainer() = this.defaultMinSize(minHeight = 48.dp)

fun claimListIsEmpty(numbers: List<Int>) = numbers.isEmpty()

@Composable
fun TicketScannerSimulationDialog(model: com.example.ui.TambolaViewModel) {
  var selectedTicketIndex by remember { mutableStateOf(0) }
  val tickets = remember { model.getSimulatedTicketsForScan() }
  var isScanning by remember { mutableStateOf(false) }
  var scanLog by remember { mutableStateOf("") }
  var customNumbersCsv by remember { mutableStateOf("") }

  LaunchedEffect(isScanning) {
    if (isScanning) {
      scanLog = "Initializing Camera Scanner..."
      kotlinx.coroutines.delay(400)
      scanLog = "Autofocusing Core Ticket Grid..."
      kotlinx.coroutines.delay(400)
      scanLog = "Detecting Painted Borders..."
      kotlinx.coroutines.delay(400)
      scanLog = "Digitizing Numbers with OCR Neural Net..."
      kotlinx.coroutines.delay(400)

      val chosenNumbers = if (selectedTicketIndex == tickets.size) {
        customNumbersCsv.split(",").mapNotNull { it.trim().toIntOrNull() }
      } else {
        tickets.getOrNull(selectedTicketIndex)?.numbers ?: emptyList()
      }

      model.enteredClaimNumbers.value = chosenNumbers
      model.playBeep(920, 180)
      isScanning = false
      model.showScanningCameraDialog.value = false
    }
  }

  Dialog(onDismissRequest = { if (!isScanning) model.showScanningCameraDialog.value = false }) {
    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp)
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(20.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "Camera OCR Scanner",
            style = Typography.titleLarge,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.primary
          )
          if (!isScanning) {
            IconButton(onClick = { model.showScanningCameraDialog.value = false }) {
              Icon(imageVector = Icons.Default.Close, contentDescription = "Close Scanner")
            }
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Simulated Viewfinder Box
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(140.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black)
            .border(
              width = 2.dp,
              color = if (isScanning) Color(0xFF00FFCC) else Color.DarkGray,
              shape = RoundedCornerShape(12.dp)
            ),
          contentAlignment = Alignment.Center
        ) {
          // Camera scanner focus box outline
          Box(
            modifier = Modifier
              .size(width = 200.dp, height = 80.dp)
              .border(
                1.5.dp,
                if (isScanning) Color(0xFF00FFCC).copy(alpha = 0.8f) else Color.White.copy(alpha = 0.4f),
                RoundedCornerShape(6.dp)
              )
          )

          if (isScanning) {
            // Pulse Scanning Bar
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(Color(0xFF00FFCC))
            )

            Text(
              text = scanLog,
              style = Typography.labelMedium,
              color = Color(0xFF00FFCC),
              fontWeight = FontWeight.Bold,
              modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp)
            )
          } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.4f),
                modifier = Modifier.size(28.dp)
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "Align claim card here to scan",
                style = Typography.bodySmall,
                color = Color.White.copy(alpha = 0.5f)
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
          text = "Select Participant Ticket:",
          style = Typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Lazy scrolling column for ticket alternatives
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 140.dp)
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          tickets.forEachIndexed { index, ticket ->
            val isSelected = selectedTicketIndex == index
            Card(
              modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = !isScanning) { selectedTicketIndex = index },
              border = BorderStroke(
                width = 1.5.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
              ),
              colors = CardDefaults.cardColors(
                containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                else MaterialTheme.colorScheme.surface
              )
            ) {
              Column(modifier = Modifier.padding(10.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = ticket.playerName,
                    style = Typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                  )
                  Text(
                    text = ticket.numbers.joinToString(", "),
                    style = Typography.labelLarge,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.secondary
                  )
                }
                Text(
                  text = ticket.status,
                  style = Typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                  fontSize = 11.sp
                )
              }
            }
          }

          // Custom override raw entry
          val isSelectedCustom = selectedTicketIndex == tickets.size
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .clickable(enabled = !isScanning) { selectedTicketIndex = tickets.size },
            border = BorderStroke(
              width = 1.5.dp,
              color = if (isSelectedCustom) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            ),
            colors = CardDefaults.cardColors(
              containerColor = if (isSelectedCustom) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
              else MaterialTheme.colorScheme.surface
            )
          ) {
            Column(modifier = Modifier.padding(10.dp)) {
              Text(
                text = "OCR Simulated Custom Values",
                style = Typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = if (isSelectedCustom) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
              )
              Spacer(modifier = Modifier.height(4.dp))
              OutlinedTextField(
                value = customNumbersCsv,
                onValueChange = { customNumbersCsv = it },
                placeholder = { Text("E.g. 5, 12, 38, 49, 75", fontSize = 11.sp) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = isSelectedCustom && !isScanning,
                shape = RoundedCornerShape(8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = MaterialTheme.colorScheme.primary,
                  unfocusedBorderColor = MaterialTheme.colorScheme.outline
                )
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
          onClick = {
            isScanning = true
            model.playBeep(450, 100)
          },
          enabled = !isScanning && (selectedTicketIndex != tickets.size || customNumbersCsv.isNotEmpty()),
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
          shape = RoundedCornerShape(12.dp)
        ) {
          if (isScanning) {
            CircularProgressIndicator(
              modifier = Modifier.size(20.dp),
              color = MaterialTheme.colorScheme.onPrimary,
              strokeWidth = 2.dp
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("OCR Extraction Active...")
          } else {
            Icon(
              imageVector = Icons.Default.Check,
              contentDescription = "Confirm scan",
              modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Start Camera Simulation Scan", fontWeight = FontWeight.Black)
          }
        }
      }
    }
  }
}


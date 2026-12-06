package id.web.c2r.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import id.web.c2r.R
import id.web.c2r.ui.components.*
import id.web.c2r.ui.viewmodel.AuthLaunchState
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    launchState: AuthLaunchState,
    onNavigateNext: (AuthLaunchState) -> Unit
) {
    LaunchedEffect(launchState) {
        if (launchState != AuthLaunchState.Checking) {
            delay(900)
            onNavigateNext(launchState)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 32.dp)
        ) {
            C2rBrandMark(size = 76.dp)
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "C2R",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Connect to Reality",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Bersama, lebih dekat dengan komunitas.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(40.dp))
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.primary,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
fun OnboardingScreen(
    onFinished: () -> Unit
) {
    var page by remember { mutableIntStateOf(0) }
    val slides = listOf(
        Pair("Bangun Koneksi di Komunitas", "Diskusi, berbagi, dan tumbuh bersama."),
        Pair("Forum Editorial yang Tenang", "Baca tulisan bermakna tanpa gangguan visual yang berlebihan."),
        Pair("Pesan Real-Time & Luring", "Tetap terhubung lewat chat pribadi dan grup dengan cache lokal.")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(
                onClick = onFinished,
                modifier = Modifier.testTag("onboarding_skip_button")
            ) {
                Text("Lewati", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Spacer(modifier = Modifier.weight(0.6f))

        Image(
            painter = painterResource(id = R.drawable.img_onboarding_community_1796556664059),
            contentDescription = "Ilustrasi kolaborasi komunitas C2R",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth()
                .height(230.dp)
                .clip(MaterialTheme.shapes.large)
        )

        Spacer(modifier = Modifier.height(28.dp))

        Text(
            text = slides[page].first,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = slides[page].second,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        )

        Spacer(modifier = Modifier.height(24.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(slides.size) { idx ->
                Box(
                    modifier = Modifier
                        .size(if (idx == page) 10.dp else 7.dp)
                        .clip(CircleShape)
                        .background(
                            if (idx == page) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline
                        )
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        C2rPrimaryButton(
            text = if (page < slides.lastIndex) "Lanjut →" else "Mulai Sekarang →",
            onClick = {
                if (page < slides.lastIndex) {
                    page += 1
                } else {
                    onFinished()
                }
            },
            testTag = "onboarding_next_button"
        )
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
fun LoginScreen(
    errorMessage: String?,
    onClearError: () -> Unit,
    onLogin: (String, String) -> Unit,
    onNavigateRegister: () -> Unit,
    onNavigateForgotPassword: () -> Unit
) {
    var identifier by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            C2rBrandMark(size = 44.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "C2R",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Connect to Reality",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
        Text(
            text = "Masuk ke Akun",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Akses komunitas favoritmu",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(24.dp))

        C2rTextField(
            value = identifier,
            onValueChange = {
                identifier = it
                onClearError()
            },
            placeholder = "Email atau Username",
            leadingIcon = { Icon(Icons.Outlined.PersonOutline, contentDescription = null) },
            testTag = "login_identifier_input"
        )
        Spacer(modifier = Modifier.height(12.dp))
        C2rTextField(
            value = password,
            onValueChange = {
                password = it
                onClearError()
            },
            placeholder = "Password",
            leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
            trailingIcon = {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = "Tampilkan password"
                    )
                }
            },
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            testTag = "login_password_input"
        )

        if (!errorMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(18.dp))
        C2rPrimaryButton(
            text = "Masuk",
            onClick = { onLogin(identifier, password) },
            testTag = "login_submit_button"
        )

        Spacer(modifier = Modifier.height(10.dp))
        TextButton(
            onClick = onNavigateForgotPassword,
            modifier = Modifier.testTag("forgot_password_link")
        ) {
            Text("Lupa Password?", color = MaterialTheme.colorScheme.onBackground)
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outline)
            Text(
                text = "  atau  ",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outline)
        }
        Spacer(modifier = Modifier.height(16.dp))

        C2rOutlinedButton(
            text = "Daftar Akun",
            onClick = onNavigateRegister,
            testTag = "login_to_register_button"
        )
    }
}

@Composable
fun RegisterScreen(
    errorMessage: String?,
    onClearError: () -> Unit,
    onRegister: (String, String, String) -> Unit,
    onNavigateLogin: () -> Unit
) {
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            C2rBrandMark(size = 44.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text("C2R", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Connect to Reality", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
        Text("Daftar Akun", style = MaterialTheme.typography.headlineSmall)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Bergabung dengan komunitas kami",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(24.dp))
        C2rTextField(
            value = username,
            onValueChange = { username = it; onClearError() },
            placeholder = "Username",
            leadingIcon = { Icon(Icons.Outlined.PersonOutline, contentDescription = null) },
            testTag = "register_username_input"
        )
        Spacer(modifier = Modifier.height(12.dp))
        C2rTextField(
            value = email,
            onValueChange = { email = it; onClearError() },
            placeholder = "Email",
            leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            testTag = "register_email_input"
        )
        Spacer(modifier = Modifier.height(12.dp))
        C2rTextField(
            value = password,
            onValueChange = { password = it; onClearError() },
            placeholder = "Password (min. 8 karakter + angka)",
            leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
            trailingIcon = {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = "Tampilkan password"
                    )
                }
            },
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            testTag = "register_password_input"
        )

        if (!errorMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
        C2rPrimaryButton(
            text = "Daftar",
            onClick = { onRegister(username, email, password) },
            testTag = "register_submit_button"
        )

        Spacer(modifier = Modifier.height(16.dp))
        TextButton(
            onClick = onNavigateLogin,
            modifier = Modifier.testTag("register_to_login_button")
        ) {
            Text("Sudah punya akun? Masuk", color = MaterialTheme.colorScheme.onBackground)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForgotPasswordScreen(
    errorMessage: String?,
    infoMessage: String?,
    onClearError: () -> Unit,
    onClearInfo: () -> Unit,
    onSendReset: (String) -> Unit,
    onBack: () -> Unit
) {
    var email by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Lupa Password", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp)
        ) {
            Text(
                text = "Masukkan alamat email yang terdaftar. Kami akan mengirim tautan untuk mengatur ulang kata sandi via Firebase Auth.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(20.dp))
            C2rTextField(
                value = email,
                onValueChange = { email = it; onClearError(); onClearInfo() },
                placeholder = "Email terdaftar",
                leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                testTag = "forgot_email_input"
            )
            if (!errorMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            if (!infoMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = infoMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            C2rPrimaryButton(
                text = "Kirim Tautan Pemulihan",
                onClick = { onSendReset(email) },
                testTag = "forgot_submit_button"
            )
        }
    }
}

@Composable
fun UsernameSetupScreen(
    errorMessage: String?,
    onClearError: () -> Unit,
    onSubmit: (String) -> Unit,
    onBackToLogin: () -> Unit
) {
    var username by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            C2rBrandMark(size = 44.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text("C2R", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Connect to Reality", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
        Text("Pilih Username", style = MaterialTheme.typography.headlineSmall)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Akunmu sudah masuk, tapi belum punya profil C2R. Username dipakai sebagai identitasmu di forum dan tidak bisa diubah nanti.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))
        C2rTextField(
            value = username,
            onValueChange = { username = it; onClearError() },
            placeholder = "Username (3–24 karakter)",
            leadingIcon = { Icon(Icons.Outlined.PersonOutline, contentDescription = null) },
            testTag = "username_setup_input"
        )

        if (!errorMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
        C2rPrimaryButton(
            text = "Buat Profil",
            onClick = { onSubmit(username) },
            testTag = "username_setup_submit_button"
        )

        Spacer(modifier = Modifier.height(16.dp))
        TextButton(
            onClick = onBackToLogin,
            modifier = Modifier.testTag("username_setup_to_login_button")
        ) {
            Text("Kembali ke Masuk", color = MaterialTheme.colorScheme.onBackground)
        }
    }
}

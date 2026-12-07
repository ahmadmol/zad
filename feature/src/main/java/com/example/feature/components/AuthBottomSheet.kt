package com.example.feature.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.designsystem.component.IhsanButton
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.core.notification.UserMessageNotifier
import org.koin.androidx.compose.koinViewModel
import androidx.compose.ui.res.stringResource
import com.example.feature.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthBottomSheet(
    onDismiss: () -> Unit,
    onAuthSuccess: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AuthViewModel = koinViewModel()
) {
    var isLogin by remember { mutableStateOf(true) }
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.signUpEvent.collect { success ->
            if (success) {
                isLogin = true
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.loginEvent.collect { success ->
            if (success) {
                onAuthSuccess()
            } else {
                val message = "لا يوجد ملف شخصي بهذا الرقم على الجهاز"
                UserMessageNotifier.notify(context, message)
                snackbarHostState.showSnackbar(message)
            }
        }
    }

    val sheetColors = IhsanTheme.colors

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                width = 40.dp,
                height = 4.dp,
                color = sheetColors.borderSubtle
            )
        },
        containerColor = sheetColors.surfaceElevated
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                containerColor = sheetColors.surfaceElevated,
                modifier = Modifier.heightIn(max = 600.dp)
            ) { padding ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(padding)
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (isLogin) {
                        LoginContent(
                            onSignUpClick = { isLogin = false },
                            onLoginClick = { phone -> viewModel.login(phone) }
                        )
                    } else {
                        SignUpContent(
                            onLoginClick = { isLogin = true },
                            onSignUpClick = { fName, lName, phone ->
                                viewModel.signUp(fName, lName, phone)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LoginContent(
    onSignUpClick: () -> Unit,
    onLoginClick: (String) -> Unit
) {
    var phone by remember { mutableStateOf("") }

    val colors = IhsanTheme.colors

    Text(
        text = stringResource(R.string.ui_auth_bottom_sheet_1891eb58),
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = colors.brand,
        modifier = Modifier.padding(top = 8.dp)
    )
    Text(
        text = stringResource(R.string.ui_auth_bottom_sheet_4fac76de),
        style = MaterialTheme.typography.bodyMedium,
        color = colors.textSecondary,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(top = 8.dp, bottom = 24.dp)
    )

    AuthTextField(
        value = phone,
        onValueChange = { phone = it },
        placeholder = stringResource(R.string.ui_auth_bottom_sheet_211cce4c),
        leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = colors.textSecondary) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
    )

    Spacer(modifier = Modifier.height(32.dp))

    IhsanButton(
        onClick = { onLoginClick(phone) },
        modifier = Modifier.fillMaxWidth(),
        containerColor = colors.brand,
        enabled = phone.isNotBlank()
    ) {
        Text(stringResource(R.string.ui_auth_bottom_sheet_0e6999ee), fontWeight = FontWeight.Bold, fontSize = 18.sp)
    }

    Spacer(modifier = Modifier.height(24.dp))
    OrDivider()
    Spacer(modifier = Modifier.height(24.dp))

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Text("ليس لديك ملف؟ ", color = colors.textSecondary)
        Text(
            stringResource(R.string.ui_auth_bottom_sheet_0bd19af9),
            color = colors.brand,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.clickable { onSignUpClick() }
        )
    }
}

@Composable
fun SignUpContent(
    onLoginClick: () -> Unit,
    onSignUpClick: (String, String, String) -> Unit
) {
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }

    val colors = IhsanTheme.colors

    Text(
        text = stringResource(R.string.ui_auth_bottom_sheet_dc1acb1d),
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = colors.brand,
        modifier = Modifier.padding(top = 8.dp)
    )
    Text(
        text = stringResource(R.string.ui_auth_bottom_sheet_bdd8f3c5),
        style = MaterialTheme.typography.bodyMedium,
        color = colors.textSecondary,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(top = 8.dp, bottom = 24.dp)
    )

    AuthTextField(
        value = firstName,
        onValueChange = { firstName = it },
        placeholder = stringResource(R.string.ui_auth_bottom_sheet_81f6a915),
        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = colors.textSecondary) }
    )
    Spacer(modifier = Modifier.height(16.dp))
    AuthTextField(
        value = lastName,
        onValueChange = { lastName = it },
        placeholder = stringResource(R.string.ui_auth_bottom_sheet_b4be39e0),
        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = colors.textSecondary) }
    )
    Spacer(modifier = Modifier.height(16.dp))
    AuthTextField(
        value = phone,
        onValueChange = { phone = it },
        placeholder = stringResource(R.string.ui_auth_bottom_sheet_211cce4c),
        leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = colors.textSecondary) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
    )

    Spacer(modifier = Modifier.height(32.dp))

    IhsanButton(
        onClick = { onSignUpClick(firstName, lastName, phone) },
        modifier = Modifier.fillMaxWidth(),
        containerColor = colors.brand,
        enabled = firstName.isNotBlank() && lastName.isNotBlank() && phone.isNotBlank()
    ) {
        Text(stringResource(R.string.ui_auth_bottom_sheet_d30ea10b), fontWeight = FontWeight.Bold, fontSize = 18.sp)
    }

    Spacer(modifier = Modifier.height(24.dp))
    OrDivider()
    Spacer(modifier = Modifier.height(24.dp))

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Text("لديك ملف بالفعل؟ ", color = colors.textSecondary)
        Text(
            stringResource(R.string.ui_auth_bottom_sheet_0e6999ee),
            color = colors.brand,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.clickable { onLoginClick() }
        )
    }
}

@Composable
fun AuthTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default
) {
    val fieldColors = IhsanTheme.colors

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text(placeholder, color = fieldColors.textSecondary) },
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
                            cursorColor = if (com.example.designsystem.theme.IhsanTheme.isDark) com.example.designsystem.theme.IhsanTheme.colors.accentContent else MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = fieldColors.fieldBorder,
            focusedBorderColor = fieldColors.fieldFocusedBorder,
            unfocusedContainerColor = fieldColors.fieldContainer,
            focusedContainerColor = fieldColors.fieldContainer,
            focusedTextColor = MaterialTheme.colorScheme.onSurface,
            unfocusedTextColor = MaterialTheme.colorScheme.onSurface
        ),
        singleLine = true
    )
}

@Composable
fun OrDivider() {
    val colors = IhsanTheme.colors

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 1.dp,
            color = colors.divider
        )
        Text(
            "أو",
            modifier = Modifier.padding(horizontal = 16.dp),
            color = colors.textSecondary,
            fontSize = 14.sp
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 1.dp,
            color = colors.divider
        )
    }
}

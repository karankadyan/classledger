package com.example.tutionapp.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.clerk.api.Clerk
import com.clerk.ui.auth.AuthView
import com.example.tutionapp.ui.theme.OrangeBrand
import com.example.tutionapp.ui.theme.BgApp
import com.example.tutionapp.ui.theme.TextDark
import com.example.tutionapp.ui.theme.TextGray

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    var useClerk by remember {
        mutableStateOf(com.example.tutionapp.Config.isClerkInitialized)
    }

    if (useClerk) {
        val user = try { Clerk.user } catch (e: Exception) { null }
        LaunchedEffect(user) {
            if (user != null) {
                onAuthSuccess()
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(BgApp)
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                AuthView()
            }

            Text(
                text = "Can't connect to Clerk? Switch to Mock Login",
                color = OrangeBrand,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .padding(bottom = 24.dp)
                    .clickable { useClerk = false }
            )
        }
    } else {
        var isLoginScreen by remember { mutableStateOf(true) }
        var email by remember { mutableStateOf("") }
        var password by remember { mutableStateOf("") }
        var name by remember { mutableStateOf("") }
        var rememberMe by remember { mutableStateOf(false) }
        var agreePolicy by remember { mutableStateOf(false) }
        var isPasswordVisible by remember { mutableStateOf(false) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BgApp)
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 480.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Main card for form
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(16.dp, shape = RoundedCornerShape(32.dp), ambientColor = Color.LightGray)
                    .clip(RoundedCornerShape(32.dp)),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (isLoginScreen) {
                        // --- LOGIN SCREEN ---
                        Text(
                            text = "Log in",
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                        Text(
                            text = "Login to access your account",
                            fontSize = 14.sp,
                            color = TextGray,
                            modifier = Modifier.padding(bottom = 28.dp)
                        )

                        // Email Field
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Email",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextDark,
                                modifier = Modifier.padding(bottom = 8.dp, start = 4.dp)
                            )
                            CustomTextField(
                                value = email,
                                onValueChange = { email = it },
                                placeholder = "Enter your email",
                                keyboardType = KeyboardType.Email
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Password Field
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Password",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextDark,
                                modifier = Modifier.padding(bottom = 8.dp, start = 4.dp)
                            )
                            CustomPasswordField(
                                value = password,
                                onValueChange = { password = it },
                                placeholder = "••••••",
                                isVisible = isPasswordVisible,
                                onVisibilityToggle = { isPasswordVisible = !isPasswordVisible }
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Remember Me & Forgot Password Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { rememberMe = !rememberMe }
                            ) {
                                Checkbox(
                                    checked = rememberMe,
                                    onCheckedChange = { rememberMe = it },
                                    colors = CheckboxDefaults.colors(checkedColor = OrangeBrand)
                                )
                                Text(
                                    text = "Remember me",
                                    fontSize = 12.sp,
                                    color = TextDark,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Text(
                                text = "Forgot password?",
                                fontSize = 12.sp,
                                color = OrangeBrand,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.clickable { /* Handle forgot password */ }
                            )
                        }

                        Spacer(modifier = Modifier.height(28.dp))

                        // Login Button
                        Button(
                            onClick = onAuthSuccess,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(26.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = OrangeBrand)
                        ) {
                            Text(
                                text = "Log in",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    } else {
                        // --- SIGN UP SCREEN ---
                        Text(
                            text = "Sign up",
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                        Text(
                            text = "Create an account or log in to\nexplore about our app.",
                            fontSize = 14.sp,
                            color = TextGray,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(bottom = 28.dp)
                        )

                        // Name Field
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Name",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextDark,
                                modifier = Modifier.padding(bottom = 8.dp, start = 4.dp)
                            )
                            CustomTextField(
                                value = name,
                                onValueChange = { name = it },
                                placeholder = "Enter your name",
                                keyboardType = KeyboardType.Text
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Email Field
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Email",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextDark,
                                modifier = Modifier.padding(bottom = 8.dp, start = 4.dp)
                            )
                            CustomTextField(
                                value = email,
                                onValueChange = { email = it },
                                placeholder = "Enter your email",
                                keyboardType = KeyboardType.Email
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Password Field
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Password",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextDark,
                                modifier = Modifier.padding(bottom = 8.dp, start = 4.dp)
                            )
                            CustomPasswordField(
                                value = password,
                                onValueChange = { password = it },
                                placeholder = "•••••••••",
                                isVisible = isPasswordVisible,
                                onVisibilityToggle = { isPasswordVisible = !isPasswordVisible }
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Policy Agreement Checkbox
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { agreePolicy = !agreePolicy },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = agreePolicy,
                                onCheckedChange = { agreePolicy = it },
                                colors = CheckboxDefaults.colors(checkedColor = OrangeBrand)
                            )
                            Text(
                                text = "I agree with privacy and policy",
                                fontSize = 12.sp,
                                color = TextDark,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Spacer(modifier = Modifier.height(28.dp))

                        // Sign Up Button
                        Button(
                            onClick = onAuthSuccess,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(26.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = OrangeBrand),
                            enabled = agreePolicy
                        ) {
                            Text(
                                text = "Sign up",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Or Divider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Divider(
                            modifier = Modifier.weight(1f),
                            color = Color(0xFFE2E8F0),
                            thickness = 1.dp
                        )
                        Text(
                            text = "Or",
                            color = TextGray,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                        Divider(
                            modifier = Modifier.weight(1f),
                            color = Color(0xFFE2E8F0),
                            thickness = 1.dp
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Social login Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        SocialButton(
                            text = "Google",
                            iconDrawable = "G", // We will render text G in colorful style
                            iconColor = Color(0xFFDB4437),
                            modifier = Modifier.weight(1f),
                            onClick = onAuthSuccess
                        )
                        SocialButton(
                            text = "Facebook",
                            iconDrawable = "f",
                            iconColor = Color(0xFF4267B2),
                            modifier = Modifier.weight(1f),
                            onClick = onAuthSuccess
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Switch Screen link
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isLoginScreen) "Don't have an account? " else "Already have an account? ",
                    fontSize = 14.sp,
                    color = TextDark
                )
                Text(
                    text = if (isLoginScreen) "Sign Up" else "Log in",
                    fontSize = 14.sp,
                    color = OrangeBrand,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { isLoginScreen = !isLoginScreen }
                )
            }
        }
    }
}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(text = placeholder, color = TextGray) },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        shape = RoundedCornerShape(28.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.Black,
            unfocusedTextColor = Color.Black,
            focusedBorderColor = Color(0xFFCBD5E1),
            unfocusedBorderColor = Color(0xFFF1F5F9),
            focusedContainerColor = Color(0xFFF8FAFC),
            unfocusedContainerColor = Color(0xFFF8FAFC)
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    isVisible: Boolean,
    onVisibilityToggle: () -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(text = placeholder, color = TextGray) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        singleLine = true,
        visualTransformation = if (isVisible) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            IconButton(onClick = onVisibilityToggle) {
                Icon(
                    imageVector = if (isVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                    contentDescription = "Toggle password visibility",
                    tint = TextGray
                )
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        shape = RoundedCornerShape(28.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.Black,
            unfocusedTextColor = Color.Black,
            focusedBorderColor = Color(0xFFCBD5E1),
            unfocusedBorderColor = Color(0xFFF1F5F9),
            focusedContainerColor = Color(0xFFF8FAFC),
            unfocusedContainerColor = Color(0xFFF8FAFC)
        )
    )
}

@Composable
fun SocialButton(
    text: String,
    iconDrawable: String,
    iconColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(52.dp)
            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(26.dp))
            .clip(RoundedCornerShape(26.dp))
            .background(Color.White)
            .clickable { onClick() }
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = iconDrawable,
            color = iconColor,
            fontSize = 20.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier.padding(end = 8.dp)
        )
        Text(
            text = text,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = TextDark
        )
    }
}

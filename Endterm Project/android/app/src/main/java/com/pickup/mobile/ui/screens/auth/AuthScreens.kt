package com.pickup.mobile.ui.screens.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pickup.mobile.domain.model.SkillLevel
import com.pickup.mobile.domain.validation.Validators
import com.pickup.mobile.ui.app.FormUiState
import com.pickup.mobile.ui.app.appViewModelFactory
import com.pickup.mobile.ui.components.ChoiceChips
import com.pickup.mobile.ui.components.FormError
import com.pickup.mobile.ui.components.FormTextField
import com.pickup.mobile.ui.components.PasswordField
import com.pickup.mobile.ui.components.PrimaryButton
import com.pickup.mobile.ui.components.ScreenScaffold

@Composable
fun SignInScreen(onBack: () -> Unit, onSignedIn: () -> Unit, onSignUp: () -> Unit) {
    val viewModel: SignInViewModel = viewModel(factory = appViewModelFactory { SignInViewModel(it.authRepository) })
    val form by viewModel.form.collectAsStateWithLifecycle()
    DoneEffect(form, onSignedIn)

    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }

    ScreenScaffold(title = "Sign in", onBack = onBack) { padding ->
        AuthFormColumn(Modifier.padding(padding)) {
            Text("Welcome back! Sign in to join and organize games.", style = MaterialTheme.typography.bodyLarge)
            FormTextField(
                value = email,
                onValueChange = { email = it },
                label = "Email",
                error = form.fieldErrors["email"],
                keyboardType = KeyboardType.Email,
                enabled = !form.isSubmitting,
            )
            PasswordField(
                value = password,
                onValueChange = { password = it },
                label = "Password",
                error = form.fieldErrors["password"],
                enabled = !form.isSubmitting,
            )
            FormError(form.error)
            PrimaryButton(text = "Sign in", loading = form.isSubmitting, onClick = { viewModel.signIn(email, password) })
            TextButton(onClick = onSignUp, modifier = Modifier.fillMaxWidth(), enabled = !form.isSubmitting) {
                Text("No account yet? Sign up")
            }
        }
    }
}

@Composable
fun SignUpScreen(onBack: () -> Unit, onSignedUp: () -> Unit) {
    val viewModel: SignUpViewModel = viewModel(factory = appViewModelFactory { SignUpViewModel(it.authRepository) })
    val form by viewModel.form.collectAsStateWithLifecycle()
    DoneEffect(form, onSignedUp)

    var fullName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var skillLevel by rememberSaveable { mutableStateOf(SkillLevel.BEGINNER) }

    ScreenScaffold(title = "Create an account", onBack = onBack) { padding ->
        AuthFormColumn(Modifier.padding(padding)) {
            FormTextField(
                value = fullName,
                onValueChange = { fullName = it },
                label = "Full name",
                error = form.fieldErrors["full_name"],
                enabled = !form.isSubmitting,
            )
            FormTextField(
                value = email,
                onValueChange = { email = it },
                label = "Email",
                error = form.fieldErrors["email"],
                keyboardType = KeyboardType.Email,
                enabled = !form.isSubmitting,
            )
            PasswordField(
                value = password,
                onValueChange = { password = it },
                label = "Password",
                error = form.fieldErrors["password"],
                hint = "At least ${Validators.PASSWORD_MIN} characters",
                enabled = !form.isSubmitting,
            )
            ChoiceChips(
                title = "Your level",
                options = SkillLevel.entries,
                selected = skillLevel,
                optionLabel = { it.label },
                onSelect = { selected -> selected?.let { skillLevel = it } },
                enabled = !form.isSubmitting,
            )
            FormError(form.error)
            PrimaryButton(
                text = "Sign up",
                loading = form.isSubmitting,
                onClick = { viewModel.signUp(fullName, email, password, skillLevel) },
            )
        }
    }
}

@Composable
private fun AuthFormColumn(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        content()
    }
}

/** Leaves the form once the request has succeeded. */
@Composable
private fun DoneEffect(form: FormUiState, onDone: () -> Unit) {
    val currentOnDone by rememberUpdatedState(onDone)
    LaunchedEffect(form.isDone) {
        if (form.isDone) {
            currentOnDone()
        }
    }
}

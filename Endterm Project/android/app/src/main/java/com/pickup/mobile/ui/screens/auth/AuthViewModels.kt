package com.pickup.mobile.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pickup.mobile.data.repository.AuthRepository
import com.pickup.mobile.domain.model.Outcome
import com.pickup.mobile.domain.model.SkillLevel
import com.pickup.mobile.domain.validation.Validators
import com.pickup.mobile.ui.app.FormUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

abstract class AuthFormViewModel : ViewModel() {
    private val _form = MutableStateFlow(FormUiState())
    val form: StateFlow<FormUiState> = _form.asStateFlow()

    protected fun send(errors: Map<String, String>, request: suspend () -> Outcome<Unit>) {
        if (_form.value.isSubmitting) {
            return
        }
        if (errors.isNotEmpty()) {
            _form.update { it.invalid(errors) }
            return
        }
        viewModelScope.launch {
            _form.update { it.submitting() }
            when (val result = request()) {
                is Outcome.Success -> _form.update { it.done() }
                is Outcome.Failure -> _form.update { it.failed(result.error) }
            }
        }
    }
}

class SignInViewModel(private val auth: AuthRepository) : AuthFormViewModel() {
    fun signIn(email: String, password: String) {
        send(Validators.signIn(email, password)) { auth.signIn(email, password) }
    }
}

class SignUpViewModel(private val auth: AuthRepository) : AuthFormViewModel() {
    fun signUp(fullName: String, email: String, password: String, skillLevel: SkillLevel) {
        send(Validators.signUp(fullName, email, password)) { auth.signUp(fullName, email, password, skillLevel) }
    }
}

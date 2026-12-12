package com.pickup.mobile.ui.app

import com.pickup.mobile.domain.model.AppError

data class FormUiState(
    val isSubmitting: Boolean = false,
    val fieldErrors: Map<String, String> = emptyMap(),
    /** An error that is not about a single field (wrong password, no connection, 409...). */
    val error: String? = null,
    val isDone: Boolean = false,
) {
    fun submitting(): FormUiState = copy(isSubmitting = true, fieldErrors = emptyMap(), error = null)

    fun invalid(fieldErrors: Map<String, String>): FormUiState = copy(isSubmitting = false, fieldErrors = fieldErrors, error = null)

    fun failed(error: AppError): FormUiState = if (error is AppError.Validation && error.fields.isNotEmpty()) {
        copy(isSubmitting = false, fieldErrors = error.fields, error = null)
    } else {
        copy(isSubmitting = false, error = error.message)
    }

    fun done(): FormUiState = copy(isSubmitting = false, isDone = true)
}

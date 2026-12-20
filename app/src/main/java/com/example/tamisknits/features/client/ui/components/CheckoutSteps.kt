package com.example.tamisknits.features.client.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.tamisknits.models.SavedAddress
import com.example.tamisknits.theme.AppColors
import com.example.tamisknits.theme.AppShapes
import com.example.tamisknits.theme.AppTextStyles

// Checkout building blocks shared by checkout and the custom request "place order" sheet.

// Delivery address step: pick a saved address, or fill in a new one (optionally saved).
@Composable
fun AddressStep(
    addresses: List<SavedAddress>,
    selectedAddressId: String?,
    isAddingNewAddress: Boolean,
    addressForm: SavedAddress,
    saveNewAddress: Boolean,
    fullNameError: String?,
    streetError: String?,
    cityError: String?,
    onSelectAddress: (String) -> Unit,
    onStartNewAddress: () -> Unit,
    onCancelNewAddress: () -> Unit,
    onAddressFormChange: (SavedAddress) -> Unit,
    onSaveNewAddressChange: (Boolean) -> Unit
) {
    AnimatedContent(
        targetState = isAddingNewAddress,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "addressMode"
    ) { addingNew ->
        if (addingNew) {
            Column {
                AddressForm(
                    address = addressForm,
                    onChange = onAddressFormChange,
                    showPhone = false,
                    fullNameError = fullNameError,
                    streetError = streetError,
                    cityError = cityError
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { onSaveNewAddressChange(!saveNewAddress) }
                ) {
                    Checkbox(
                        checked = saveNewAddress,
                        onCheckedChange = onSaveNewAddressChange,
                        colors = CheckboxDefaults.colors(checkedColor = AppColors.Terracotta)
                    )
                    Text("Save this address for next time", style = AppTextStyles.Body)
                }
                if (addresses.isNotEmpty()) {
                    Text(
                        "Use a saved address instead",
                        style = AppTextStyles.LabelSmall.copy(color = AppColors.Terracotta),
                        modifier = Modifier
                            .clip(AppShapes.Pill)
                            .clickable(onClick = onCancelNewAddress)
                            .padding(vertical = 8.dp, horizontal = 4.dp)
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                addresses.forEach { address ->
                    SelectableAddress(
                        address = address,
                        selected = address.addressId == selectedAddressId,
                        onClick = { onSelectAddress(address.addressId) }
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(AppShapes.CardSmall)
                        .border(1.dp, AppColors.Outline, AppShapes.CardSmall)
                        .clickable(onClick = onStartNewAddress)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = null,
                        tint = AppColors.Terracotta
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "Add a new address",
                        style = AppTextStyles.Label.copy(color = AppColors.Terracotta)
                    )
                }
            }
        }
    }
}

@Composable
fun StepHeader(number: Int, title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(bottom = 12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(AppColors.Terracotta),
            contentAlignment = Alignment.Center
        ) {
            Text(
                number.toString(),
                style = AppTextStyles.LabelSmall.copy(color = AppColors.OnTerracotta)
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(title, style = AppTextStyles.Subtitle)
    }
}

@Composable
fun SelectableAddress(address: SavedAddress, selected: Boolean, onClick: () -> Unit) {
    val border by animateColorAsState(
        if (selected) AppColors.Terracotta else AppColors.Outline,
        label = "addressBorder"
    )
    val background by animateColorAsState(
        if (selected) AppColors.Blush.copy(alpha = 0.5f) else AppColors.Surface,
        label = "addressBackground"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(AppShapes.CardSmall)
            .background(background)
            .border(if (selected) 1.5.dp else 1.dp, border, AppShapes.CardSmall)
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(selectedColor = AppColors.Terracotta)
        )
        Spacer(Modifier.width(4.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(address.label, style = AppTextStyles.Label)
                if (address.isDefault) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Default",
                        style = AppTextStyles.Caption.copy(color = AppColors.Terracotta),
                        modifier = Modifier
                            .clip(AppShapes.Pill)
                            .background(AppColors.Blush)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            Text(address.fullName, style = AppTextStyles.BodySmall)
            Text(
                address.singleLine,
                style = AppTextStyles.BodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun PaymentOption(title: String, subtitle: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(AppShapes.CardSmall)
            .background(if (selected) AppColors.Blush.copy(alpha = 0.5f) else AppColors.Surface)
            .border(
                if (selected) 1.5.dp else 1.dp,
                if (selected) AppColors.Terracotta else AppColors.Outline,
                AppShapes.CardSmall
            )
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.Payments, contentDescription = null, tint = AppColors.Terracotta)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = AppTextStyles.Label)
            Text(subtitle, style = AppTextStyles.Caption)
        }
        RadioButton(
            selected = selected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(selectedColor = AppColors.Terracotta)
        )
    }
}

package com.toolbox.app.tools.astronomy

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.toolbox.app.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AstronomyScreen(
    onBack: () -> Unit,
    viewModel: AstronomyViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showDatePicker by remember { mutableStateOf(false) }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("yyyy-MM-dd") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.tool_astronomy_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DateSelector(
                date = state.date,
                formatter = dateFormatter,
                onPreviousDay = viewModel::onPreviousDay,
                onNextDay = viewModel::onNextDay,
                onToday = viewModel::onToday,
                onPickDate = { showDatePicker = true },
            )
            LocationSelector(
                state = state,
                onCityMode = viewModel::onCityModeSelected,
                onManualMode = viewModel::onManualModeSelected,
                onCitySelected = viewModel::onCitySelected,
                onLatitudeChange = viewModel::onLatitudeChange,
                onLongitudeChange = viewModel::onLongitudeChange,
            )
            SunCard(state)
            MoonCard(state)
            PositionCard(
                title = stringResource(R.string.astronomy_sun_position),
                position = state.sunPosition,
            )
            PositionCard(
                title = stringResource(R.string.astronomy_moon_position),
                position = state.moonPosition,
            )
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = state.date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        viewModel.onDateSelected(
                            Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate(),
                        )
                    }
                    showDatePicker = false
                }) {
                    Text(stringResource(android.R.string.ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun DateSelector(
    date: LocalDate,
    formatter: DateTimeFormatter,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onToday: () -> Unit,
    onPickDate: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = stringResource(R.string.astronomy_date),
            style = MaterialTheme.typography.titleMedium,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(onClick = onPreviousDay) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.astronomy_prev_day),
                )
            }
            OutlinedButton(
                onClick = onPickDate,
                modifier = Modifier.weight(1f),
            ) {
                Text(date.format(formatter))
            }
            OutlinedButton(onClick = onNextDay) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.astronomy_next_day),
                )
            }
        }
        TextButton(onClick = onToday) {
            Text(stringResource(R.string.astronomy_today))
        }
    }
}

@Composable
private fun LocationSelector(
    state: AstronomyUiState,
    onCityMode: () -> Unit,
    onManualMode: () -> Unit,
    onCitySelected: (BuiltinCity) -> Unit,
    onLatitudeChange: (String) -> Unit,
    onLongitudeChange: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.astronomy_location),
            style = MaterialTheme.typography.titleMedium,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = state.locationMode == LocationMode.CITY,
                onClick = onCityMode,
                label = { Text(stringResource(R.string.astronomy_city_mode)) },
            )
            FilterChip(
                selected = state.locationMode == LocationMode.MANUAL,
                onClick = onManualMode,
                label = { Text(stringResource(R.string.astronomy_manual_mode)) },
            )
        }
        if (state.locationMode == LocationMode.CITY) {
            CityDropdown(selected = state.city, onSelect = onCitySelected)
        } else {
            OutlinedTextField(
                value = state.latitudeText,
                onValueChange = onLatitudeChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text(stringResource(R.string.astronomy_latitude)) },
                isError = state.latitudeInvalid,
                supportingText = if (state.latitudeInvalid) {
                    { Text(stringResource(R.string.astronomy_latitude_invalid)) }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )
            OutlinedTextField(
                value = state.longitudeText,
                onValueChange = onLongitudeChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text(stringResource(R.string.astronomy_longitude)) },
                isError = state.longitudeInvalid,
                supportingText = if (state.longitudeInvalid) {
                    { Text(stringResource(R.string.astronomy_longitude_invalid)) }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )
        }
        Text(
            text = stringResource(R.string.astronomy_zone_label, state.zone.id),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CityDropdown(
    selected: BuiltinCity,
    onSelect: (BuiltinCity) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = Modifier.fillMaxWidth(),
    ) {
        OutlinedTextField(
            value = stringResource(selected.nameRes),
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(R.string.astronomy_city_label)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            BuiltinCities.all.forEach { city ->
                DropdownMenuItem(
                    text = { Text(stringResource(city.nameRes)) },
                    onClick = {
                        onSelect(city)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun SunCard(state: AstronomyUiState) {
    val zone = state.zone
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val sun = state.sun
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(R.string.astronomy_sun_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            when (sun.polarState) {
                PolarState.POLAR_DAY -> Text(stringResource(R.string.astronomy_polar_day))
                PolarState.POLAR_NIGHT -> Text(stringResource(R.string.astronomy_polar_night))
                PolarState.NORMAL -> Unit
            }
            ResultRow(
                stringResource(R.string.astronomy_sunrise),
                formatInstantWithDirection(sun.sunrise, state.sunriseAzimuth, zone, timeFormatter),
            )
            ResultRow(
                stringResource(R.string.astronomy_sunset),
                formatInstantWithDirection(sun.sunset, state.sunsetAzimuth, zone, timeFormatter),
            )
            ResultRow(
                stringResource(R.string.astronomy_solar_noon),
                formatInstant(sun.solarNoon, zone, timeFormatter),
            )
            ResultRow(
                stringResource(R.string.astronomy_day_length),
                formatDayLength(sun.dayLengthSeconds),
            )
            ResultRow(
                stringResource(R.string.astronomy_civil_dawn),
                formatInstant(sun.civilDawn, zone, timeFormatter),
            )
            ResultRow(
                stringResource(R.string.astronomy_civil_dusk),
                formatInstant(sun.civilDusk, zone, timeFormatter),
            )
            ResultRow(
                stringResource(R.string.astronomy_nautical_dawn),
                formatInstant(sun.nauticalDawn, zone, timeFormatter),
            )
            ResultRow(
                stringResource(R.string.astronomy_nautical_dusk),
                formatInstant(sun.nauticalDusk, zone, timeFormatter),
            )
            ResultRow(
                stringResource(R.string.astronomy_astronomical_dawn),
                formatInstant(sun.astronomicalDawn, zone, timeFormatter),
            )
            ResultRow(
                stringResource(R.string.astronomy_astronomical_dusk),
                formatInstant(sun.astronomicalDusk, zone, timeFormatter),
            )
        }
    }
}

@Composable
private fun MoonCard(state: AstronomyUiState) {
    val zone = state.zone
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val moon = state.moon
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(R.string.astronomy_moon_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            ResultRow(
                stringResource(R.string.astronomy_moonrise),
                formatInstantWithDirection(moon.moonrise, state.moonriseAzimuth, zone, timeFormatter),
            )
            ResultRow(
                stringResource(R.string.astronomy_moonset),
                formatInstantWithDirection(moon.moonset, state.moonsetAzimuth, zone, timeFormatter),
            )
            if (moon.alwaysUp) {
                Text(
                    text = stringResource(R.string.astronomy_moon_always_up),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (moon.alwaysDown) {
                Text(
                    text = stringResource(R.string.astronomy_moon_always_down),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            ResultRow(
                stringResource(R.string.astronomy_moon_phase),
                stringResource(phaseNameRes(moon.phase.name)),
            )
            ResultRow(
                stringResource(R.string.astronomy_moon_illumination),
                String.format(Locale.getDefault(), "%.1f%%", moon.phase.illuminationFraction * 100.0),
            )
        }
    }
}

@Composable
private fun PositionCard(
    title: String,
    position: CelestialPosition,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            ResultRow(
                stringResource(R.string.astronomy_altitude),
                String.format(Locale.getDefault(), "%.1f°", position.altitudeDegrees),
            )
            ResultRow(
                stringResource(R.string.astronomy_azimuth),
                formatDirection(position.azimuthDegrees),
            )
        }
    }
}

@Composable
private fun ResultRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.End,
        )
    }
}

@Composable
private fun formatInstant(
    instant: Instant?,
    zone: ZoneId,
    formatter: DateTimeFormatter,
): String = instant?.atZone(zone)?.format(formatter)
    ?: stringResource(R.string.astronomy_no_event)

@Composable
private fun formatInstantWithDirection(
    instant: Instant?,
    azimuth: Double?,
    zone: ZoneId,
    formatter: DateTimeFormatter,
): String {
    val time = formatInstant(instant, zone, formatter)
    if (instant == null || azimuth == null) return time
    return "$time · ${formatDirection(azimuth)}"
}

@Composable
private fun formatDirection(azimuthDegrees: Double): String {
    val name = stringResource(directionNameRes(compassDirection(azimuthDegrees)))
    val degrees = (Math.round(azimuthDegrees).toInt() % 360 + 360) % 360
    return stringResource(R.string.astronomy_direction_format, name, degrees)
}

@StringRes
private fun directionNameRes(direction: CompassDirection): Int = when (direction) {
    CompassDirection.N -> R.string.astronomy_direction_n
    CompassDirection.NE -> R.string.astronomy_direction_ne
    CompassDirection.E -> R.string.astronomy_direction_e
    CompassDirection.SE -> R.string.astronomy_direction_se
    CompassDirection.S -> R.string.astronomy_direction_s
    CompassDirection.SW -> R.string.astronomy_direction_sw
    CompassDirection.W -> R.string.astronomy_direction_w
    CompassDirection.NW -> R.string.astronomy_direction_nw
}

@Composable
private fun formatDayLength(seconds: Long?): String {
    if (seconds == null) return stringResource(R.string.astronomy_no_event)
    val hours = (seconds / 3600).toInt()
    val minutes = ((seconds % 3600) / 60).toInt()
    return stringResource(R.string.astronomy_duration_format, hours, minutes)
}

@StringRes
private fun phaseNameRes(name: MoonPhaseName): Int = when (name) {
    MoonPhaseName.NEW_MOON -> R.string.astronomy_phase_new_moon
    MoonPhaseName.WAXING_CRESCENT -> R.string.astronomy_phase_waxing_crescent
    MoonPhaseName.FIRST_QUARTER -> R.string.astronomy_phase_first_quarter
    MoonPhaseName.WAXING_GIBBOUS -> R.string.astronomy_phase_waxing_gibbous
    MoonPhaseName.FULL_MOON -> R.string.astronomy_phase_full_moon
    MoonPhaseName.WANING_GIBBOUS -> R.string.astronomy_phase_waning_gibbous
    MoonPhaseName.LAST_QUARTER -> R.string.astronomy_phase_last_quarter
    MoonPhaseName.WANING_CRESCENT -> R.string.astronomy_phase_waning_crescent
}

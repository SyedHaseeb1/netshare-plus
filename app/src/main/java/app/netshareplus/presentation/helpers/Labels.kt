package app.netshareplus.presentation.helpers

import androidx.annotation.StringRes
import app.netshareplus.R
import app.netshareplus.domain.model.ClientError
import app.netshareplus.domain.model.Option
import app.netshareplus.domain.model.Palette
import app.netshareplus.domain.model.ShareError
import app.netshareplus.domain.model.ThemeMode

/** The text shown for each domain value. */
@StringRes
fun ThemeMode.label() = when (this) {
    ThemeMode.Light -> R.string.theme_light
    ThemeMode.Dark -> R.string.theme_dark
    ThemeMode.System -> R.string.theme_system
}

@StringRes
fun Palette.label() = when (this) {
    Palette.Violet -> R.string.palette_violet
    Palette.Emerald -> R.string.palette_emerald
    Palette.Gold -> R.string.palette_gold
}

@StringRes
fun Option.title() = when (this) {
    Option.Prefer5Ghz -> R.string.option_band_title
    Option.KeepScreenAwake -> R.string.option_screen_title
}

@StringRes
fun Option.subtitle() = when (this) {
    Option.Prefer5Ghz -> R.string.option_band_subtitle
    Option.KeepScreenAwake -> R.string.option_screen_subtitle
}

@StringRes
fun ShareError.message() = when (this) {
    ShareError.NoWifiDirect -> R.string.share_error_no_wifi_direct
    ShareError.WifiUnavailable -> R.string.share_error_wifi_unavailable
    ShareError.WifiBusy -> R.string.share_error_wifi_busy
    ShareError.CreateFailed -> R.string.share_error_create_failed
    ShareError.PortInUse -> R.string.share_error_port_in_use
}

@StringRes
fun ClientError.message() = when (this) {
    ClientError.NotOurCode -> R.string.client_error_not_our_code
    ClientError.WifiOff -> R.string.client_error_wifi_off
    ClientError.VpnDenied -> R.string.client_error_vpn_denied
    ClientError.JoinFailed -> R.string.client_error_join_failed
    ClientError.WifiLost -> R.string.client_error_wifi_lost
    ClientError.PhoneUnreachable -> R.string.client_error_phone_unreachable
    ClientError.VpnRefused -> R.string.client_error_vpn_refused
    ClientError.EngineFailed -> R.string.client_error_engine_failed
    ClientError.VpnRevoked -> R.string.client_error_vpn_revoked
}

package app.netshareplus.presentation.helpers

import app.netshareplus.ui.*
import app.netshareplus.domain.model.ClientError
import app.netshareplus.domain.model.Option
import app.netshareplus.domain.model.Palette
import app.netshareplus.domain.model.ShareError
import app.netshareplus.domain.model.ThemeMode

/** The text shown for each domain value. */
fun ThemeMode.label() = when (this) {
    ThemeMode.Light -> Res.string.theme_light
    ThemeMode.Dark -> Res.string.theme_dark
    ThemeMode.System -> Res.string.theme_system
}

fun Palette.label() = when (this) {
    Palette.Violet -> Res.string.palette_violet
    Palette.Emerald -> Res.string.palette_emerald
    Palette.Gold -> Res.string.palette_gold
}

fun Option.title() = when (this) {
    Option.Prefer5Ghz -> Res.string.option_band_title
    Option.KeepScreenAwake -> Res.string.option_screen_title
}

fun Option.subtitle() = when (this) {
    Option.Prefer5Ghz -> Res.string.option_band_subtitle
    Option.KeepScreenAwake -> Res.string.option_screen_subtitle
}

fun ShareError.message() = when (this) {
    ShareError.NoWifiDirect -> Res.string.share_error_no_wifi_direct
    ShareError.WifiUnavailable -> Res.string.share_error_wifi_unavailable
    ShareError.WifiBusy -> Res.string.share_error_wifi_busy
    ShareError.CreateFailed -> Res.string.share_error_create_failed
    ShareError.PortInUse -> Res.string.share_error_port_in_use
}

fun ClientError.message() = when (this) {
    ClientError.NotOurCode -> Res.string.client_error_not_our_code
    ClientError.WifiOff -> Res.string.client_error_wifi_off
    ClientError.VpnDenied -> Res.string.client_error_vpn_denied
    ClientError.JoinFailed -> Res.string.client_error_join_failed
    ClientError.WifiLost -> Res.string.client_error_wifi_lost
    ClientError.PhoneUnreachable -> Res.string.client_error_phone_unreachable
    ClientError.VpnRefused -> Res.string.client_error_vpn_refused
    ClientError.EngineFailed -> Res.string.client_error_engine_failed
    ClientError.VpnRevoked -> Res.string.client_error_vpn_revoked
}

package app.netshareplus.domain.repository

import kotlinx.coroutines.flow.Flow

interface VpnRepository {
    val isVpnActive: Flow<Boolean>
}

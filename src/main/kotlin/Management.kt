package winterliy.davichi

import java.util.UUID

enum class Management(val permission: String) {
    SERVER("davichi.server"),
    USERS("davichi.users"),
    REGIONS("davichi.regions"),
    PERMISSIONS("davichi.permissions")
}

data class RegionId(val world: UUID, val name: String)

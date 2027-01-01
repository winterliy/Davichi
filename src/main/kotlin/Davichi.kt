package winterliy.davichi

import org.bukkit.*
import org.bukkit.command.*
import org.bukkit.entity.Player
import org.bukkit.event.*
import org.bukkit.event.player.*
import org.bukkit.event.block.*
import org.bukkit.permissions.PermissionAttachment
import org.bukkit.plugin.java.JavaPlugin
import org.bukkit.util.BoundingBox
import java.util.UUID

class Davichi : JavaPlugin(), Listener {
    private val corners = mutableMapOf<UUID, Location>()
    private val permissions = mutableMapOf<UUID, PermissionAttachment>()
    private val namePattern = Regex("[a-zA-Z0-9_-]{1,32}")

    private val muted = java.util.concurrent.ConcurrentHashMap.newKeySet<UUID>()
    override fun onEnable() {
        config.getConfigurationSection("mute")?.getKeys(false)?.forEach {
            if (config.getBoolean("mute.$it")) muted.add(UUID.fromString(it))
        }
        server.pluginManager.registerEvents(this, this)
        server.onlinePlayers.forEach(::applyPermissions)
    }
    private fun applyPermissions(p: Player) {
        val a = permissions.getOrPut(p.uniqueId) { p.addAttachment(this) }
        a.permissions.keys.toList().forEach { a.unsetPermission(it) }
        for (node in config.getStringList("perm.${p.uniqueId}"))
            a.setPermission(node.drop(1), node.startsWith("+"))
    }
    @EventHandler fun join(e: PlayerJoinEvent) = applyPermissions(e.player)
    @EventHandler fun quit(e: PlayerQuitEvent) {
        permissions.remove(e.player.uniqueId)
        corners.remove(e.player.uniqueId)
    }

    override fun onCommand(s: CommandSender, command: Command, label: String, args: Array<out String>): Boolean {
        val op = args.firstOrNull()
        val group = when (op) {
            "status", "announce", "time", "weather", "maintenance" -> Management.SERVER
            "kick", "heal", "mute", "unmute", "bring", "info", "mode" -> Management.USERS
            "pos1", "claim", "remove", "regions", "allow", "deny" -> Management.REGIONS
            "grant", "revoke", "unset", "perms" -> Management.PERMISSIONS
            else -> return s.msg("/dv status|announce|time|weather|maintenance / kick|heal|mute|unmute|bring|info|mode / pos1|claim|remove|regions|allow|deny / grant|revoke|unset|perms")
        }
        if (!s.hasPermission(group.permission)) return s.msg("필요 권한: ${group.permission}")
        val arg = args.getOrNull(1).orEmpty()
        val value = args.getOrNull(2).orEmpty()
        val world = (s as? Player)?.world ?: server.worlds.first()
        when (group) {
            Management.SERVER -> when (op) {
                "status" -> return s.msg("TPS ${server.tps.first()} · 온라인 ${server.onlinePlayers.size} · 월드 ${server.worlds.size}")
                "announce" -> server.broadcastMessage(args.drop(1).joinToString(" "))
                "time" -> world.time = arg.toLongOrNull()?.takeIf { it in 0..23999 } ?: return s.msg("0~23999")
                "weather" -> {
                    if (arg !in listOf("clear", "rain", "storm")) return s.msg("clear|rain|storm")
                    world.setStorm(arg != "clear")
                    world.isThundering = arg == "storm"
                }
                "maintenance" -> {
                    if (arg !in listOf("on","off")) return s.msg("on|off")
                    config.set("maintenance", arg == "on")
                }
            }
            Management.REGIONS -> {
                if (op == "regions") return s.msg(config.getConfigurationSection("regions")?.getKeys(false).toString())
                val p = s as? Player ?: return s.msg("게임에서 실행하세요.")
                if (op == "pos1") { corners[p.uniqueId] = p.location; return s.msg("첫 지점 저장") }
                if (!namePattern.matches(arg)) return s.msg("지역 이름: 영숫자, _, -")
                val path = "regions.$arg"
                when (op) {
                    "claim" -> {
                        val a = corners[p.uniqueId]?.takeIf { it.world == world } ?: return s.msg("/dv pos1 먼저 실행")
                        if (config.contains(path)) return s.msg("이미 존재합니다.")
                        config.set("$path.a", a)
                        config.set("$path.b", p.location)
                    }
                    "remove" -> config.set(path, null)
                    else -> {
                        if (!config.contains(path)) return s.msg("없는 지역")
                        val id = server.getPlayerExact(value)?.uniqueId ?: return s.msg("온라인 이름 필요")
                        config.set("$path.members.$id", op == "allow")
                    }
                }
            }
            else -> {
                val target = server.getPlayerExact(arg) ?: return s.msg("온라인 이름 필요")
                val id = target.uniqueId
                when (op) {
                    "kick" -> target.kickPlayer(args.drop(2).joinToString(" "))
                    "heal" -> { target.health = target.getMaxHealth(); target.foodLevel = 20 }
                    "mute", "unmute" -> {
                        if (op == "mute") muted.add(id) else muted.remove(id)
                        config.set("mute.$id", op == "mute")
                    }
                    "bring" -> target.teleport((s as? Player)?.location ?: return s.msg("게임에서 실행하세요."))
                    "info" -> return s.msg("$id · ${target.world.name} · ${target.ping}ms · ${target.gameMode}")
                    "mode" -> target.gameMode = GameMode.values().firstOrNull { it.name.equals(value,true) } ?: return s.msg("게임 모드 필요")
                    else -> {
                        val list = config.getStringList("perm.$id")
                        if (op == "perms") return s.msg(list.joinToString())
                        if (!Regex("[A-Za-z0-9_.*-]+").matches(value)) return s.msg("권한 노드 필요")
                        list.removeIf { it.drop(1).equals(value,true) }
                        if (op != "unset") list.add((if (op == "grant") "+" else "-") + value)
                        config.set("perm.$id", list)
                        applyPermissions(target)
                    }
                }
            }
        }
        saveConfig()
        return s.msg("적용 완료")
    }
    private fun CommandSender.msg(m: String): Boolean { sendMessage(m); return true }

    @EventHandler(priority = EventPriority.LOWEST)
    fun maintenance(e: PlayerJoinEvent) {
        if (config.getBoolean("maintenance") && !e.player.isOp) e.player.kickPlayer("서버 점검 중")
    }

    @EventHandler fun chat(e: io.papermc.paper.event.player.AsyncChatEvent) {
        if (e.player.uniqueId in muted) e.isCancelled = true
    }

    private fun blocked(p: Player, l: Location): Boolean {
        if (p.hasPermission("davichi.bypass")) return false
        return config.getConfigurationSection("regions")?.getKeys(false)?.any {
            val key = "regions.$it"
            val a = config.getLocation("$key.a") ?: return@any false
            val b = config.getLocation("$key.b") ?: return@any false
            a.world == l.world && BoundingBox.of(a.block, b.block).contains(l.toVector()) &&
                !config.getBoolean("$key.members.${p.uniqueId}")
        } == true
    }
    @EventHandler fun place(e: BlockPlaceEvent) { if (blocked(e.player,e.block.location)) e.isCancelled = true }
    @EventHandler fun destroy(e: BlockBreakEvent) { if (blocked(e.player,e.block.location)) e.isCancelled = true }
    @EventHandler fun use(e: PlayerInteractEvent) {
        if (e.clickedBlock?.let { blocked(e.player,it.location) } == true) e.isCancelled = true
    }
}

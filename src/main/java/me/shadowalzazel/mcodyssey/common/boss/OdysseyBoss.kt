package me.shadowalzazel.mcodyssey.common.boss

import net.kyori.adventure.bossbar.BossBar
import net.kyori.adventure.text.Component
import org.bukkit.Location
import org.bukkit.Sound
import org.bukkit.attribute.Attribute
import org.bukkit.entity.Entity
import org.bukkit.entity.LivingEntity
import org.bukkit.entity.Player
import org.bukkit.plugin.java.JavaPlugin
import org.bukkit.scheduler.BukkitTask
import java.util.UUID

/**
 * Base class for every boss. A subclass supplies [stats], implements [createEntity], and
 * overrides the hooks it needs (onSpawn, onActivate, ...). The base owns the entity handle,
 * state machine, task cleanup, weighted attack loop and dialogue.
 */
abstract class OdysseyBoss(
    val plugin: JavaPlugin,
    val key: String,
    val displayName: Component,
) {
    lateinit var entity: LivingEntity
        protected set

    var state: BossState = BossState.DORMANT
        protected set

    val instanceId: UUID = UUID.randomUUID()

    protected open val dialogue: Dialogue? = null

    private val tasks = mutableListOf<BukkitTask>()
    private val attacks = AttackScheduler(this)

    abstract val stats: BossStats

    val world get() = entity.world
    val location: Location get() = entity.location
    val isEntityReady get() = ::entity.isInitialized
    val isAlive get() = isEntityReady && !entity.isDead && state != BossState.DEPARTED

    protected open val bossBarTitle: Component? = null
    protected open val bossBarColor: BossBar.Color = BossBar.Color.RED
    protected open val bossBarOverlay: BossBar.Overlay = BossBar.Overlay.PROGRESS
    protected open val bossBarRadius: Double get() = stats.activationRadius

    var bossBar: BossBar? = null
        private set
    private val bossBarViewers = mutableSetOf<UUID>()

    protected abstract fun createEntity(location: Location): LivingEntity

    protected open fun attackOptions(): List<AttackOption> = emptyList()

    open fun spawn(location: Location) {
        entity = createEntity(location)
        state = BossState.SPAWNED
        startBossBar()
        onSpawn(location)
        runLater(stats.despawnAfterTicks) { if (state != BossState.DEFEATED) depart() }
    }

    open fun activate() {
        if (state == BossState.ACTIVE || !isAlive) return
        state = BossState.ACTIVE
        onActivate()
        attacks.start(stats.attackPeriodTicks) { attackOptions() }
    }

    open fun defeat(killer: Player?) {
        if (state == BossState.DEFEATED || state == BossState.DEPARTED) return
        state = BossState.DEFEATED
        onDefeat(killer)
        cleanup()
    }

    open fun depart() {
        if (state == BossState.DEFEATED || state == BossState.DEPARTED) return
        state = BossState.DEPARTED
        onDepart()
        if (isEntityReady) entity.remove()
        cleanup()
    }

    private fun cleanup() {
        attacks.stop()
        clearBossBar()
        tasks.forEach { it.cancel() }
        tasks.clear()
        BossManager.forget(this)
    }

    protected open fun onSpawn(location: Location) {}
    protected open fun onActivate() {}
    protected open fun onDefeat(killer: Player?) {}
    protected open fun onDepart() {}

    open fun onDamaged(source: Entity?, amount: Double) {}

    fun nearbyPlayers(radius: Double = stats.activationRadius): List<Player> =
        entity.getNearbyEntities(radius, radius, radius).filterIsInstance<Player>()

    fun playSoundNearby(sound: Sound, volume: Float = 1f, pitch: Float = 1f, radius: Double = stats.activationRadius) {
        nearbyPlayers(radius).forEach { it.playSound(it.location, sound, volume, pitch) }
    }

    fun randomOffsetLocation(spread: Int): Location =
        location.clone().add((-spread..spread).random().toDouble(), 0.0, (-spread..spread).random().toDouble())

    fun announce(line: DialogueKey, audience: Collection<Player> = nearbyPlayers(), vars: Map<String, String> = emptyMap()) {
        dialogue?.send(audience, line, vars)
    }

    protected fun applyBaseAttributes() {
        entity.getAttribute(Attribute.MAX_HEALTH)?.baseValue = stats.maxHealth
        entity.getAttribute(Attribute.ARMOR)?.baseValue = stats.armor
        entity.health = stats.maxHealth
    }

    private fun startBossBar() {
        val title = bossBarTitle ?: return
        val bar = BossBar.bossBar(title, 1f, bossBarColor, bossBarOverlay)
        bossBar = bar
        runTimer(0L, 10L) { updateBossBar(bar) }
    }

    private fun updateBossBar(bar: BossBar) {
        if (!isAlive) {
            clearBossBar()
            return
        }
        val maxHp = entity.getAttribute(Attribute.MAX_HEALTH)?.value ?: stats.maxHealth
        bar.progress((entity.health / maxHp).toFloat().coerceIn(0f, 1f))

        val near = nearbyPlayers(bossBarRadius)
        val nearIds = near.map { it.uniqueId }.toHashSet()
        near.forEach { if (bossBarViewers.add(it.uniqueId)) it.showBossBar(bar) }
        bossBarViewers.filter { it !in nearIds }.forEach { id ->
            bossBarViewers.remove(id)
            plugin.server.getPlayer(id)?.hideBossBar(bar)
        }
    }

    private fun clearBossBar() {
        val bar = bossBar ?: return
        bossBarViewers.mapNotNull { plugin.server.getPlayer(it) }.forEach { it.hideBossBar(bar) }
        bossBarViewers.clear()
        bossBar = null
    }

    fun runLater(delayTicks: Long, action: () -> Unit) {
        tasks += plugin.server.scheduler.runTaskLater(plugin, Runnable { action() }, delayTicks)
    }

    fun runTimer(delayTicks: Long, periodTicks: Long, action: () -> Unit): BukkitTask =
        plugin.server.scheduler.runTaskTimer(plugin, Runnable { action() }, delayTicks, periodTicks)
            .also { tasks += it }
}
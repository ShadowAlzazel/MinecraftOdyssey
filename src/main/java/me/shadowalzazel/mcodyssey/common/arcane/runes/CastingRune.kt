package me.shadowalzazel.mcodyssey.common.arcane.runes

import me.shadowalzazel.mcodyssey.Odyssey
import me.shadowalzazel.mcodyssey.common.arcane.ArcaneCaster
import me.shadowalzazel.mcodyssey.common.arcane.ArcaneSource
import me.shadowalzazel.mcodyssey.common.arcane.ArcaneTarget
import me.shadowalzazel.mcodyssey.common.arcane.CastingBuilder
import me.shadowalzazel.mcodyssey.common.arcane.CastingContext
import me.shadowalzazel.mcodyssey.common.arcane.util.*
import me.shadowalzazel.mcodyssey.common.combat.AttackHelper
import me.shadowalzazel.mcodyssey.util.VectorParticles
import org.bukkit.FluidCollisionMode
import org.bukkit.Location
import org.bukkit.Particle
import org.bukkit.Sound
import org.bukkit.entity.LivingEntity
import org.bukkit.scheduler.BukkitRunnable
import org.bukkit.util.Vector
import java.util.UUID
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

sealed class CastingRune : ArcaneRune(), RayTracerAndDetector, AttackHelper, VectorParticles {
    class ArcaneProjectile(
        private val source: ArcaneSource,
        private val context: CastingContext,
        builder: CastingBuilder,
        private val caster: ArcaneCaster,
        start: Location,
        direction: Vector,
        private val onResolve: (() -> Unit)? = null
    ) : BukkitRunnable() {

        private val world = context.world
        private val pos: Location = start.clone()
        private val velocity: Vector = direction.clone().normalize().multiply(builder.speed.coerceAtLeast(0.05))
        private val size: Double = builder.spread.coerceAtLeast(0.2)
        private val useGravity: Boolean = builder.gravity
        private val damage: Double = builder.damage
        private val particle: Particle = builder.particle
        private val maxTicks: Int =
            (builder.range / builder.speed.coerceAtLeast(0.05)).toInt().coerceIn(5, 400)
        private val ignored: List<LivingEntity> = context.ignoredTargets.mapNotNull { it.entityTarget as? LivingEntity }
        private var ticksLived = 0

        override fun run() {
            if (ticksLived >= maxTicks) { resolve(null); return }

            val step = velocity.length()
            val blockHit = world.rayTraceBlocks(pos, velocity, step, FluidCollisionMode.NEVER)
            if (blockHit?.hitBlock != null) {
                pos.add(velocity.clone().normalize().multiply(blockHit.hitPosition.distance(pos.toVector())))
                resolve(ArcaneTarget(blockTarget = blockHit.hitBlock))
                return
            }

            val nearby = pos.getNearbyLivingEntities(size).filter { it !in ignored }
            if (nearby.isNotEmpty()) {
                resolve(ArcaneTarget(entityTarget = nearby.minByOrNull { it.location.distance(pos) }!!))
                return
            }

            if (ticksLived % 2 == 0) {
                world.spawnParticle(particle, pos, 6, size * 0.4, size * 0.4, size * 0.4, 0.0)
            }

            if (useGravity) velocity.y -= 0.035
            pos.add(velocity)
            ticksLived++
        }

        private fun resolve(target: ArcaneTarget?) {
            world.spawnParticle(particle, pos, 24, size * 0.6, size * 0.6, size * 0.6, 0.02)
            if (target != null) {
                source.invoke(target, caster, velocity, damage)
                context.chainSpawner?.invoke(ArcaneTarget(entityTarget = target.entityTarget))
                context.target = target
            }
            context.targetLocation = pos.clone()
            onResolve?.invoke()
            cancel()
        }
    }

    open val chainsOnHit: Boolean get() = false

    open val defersCompletion: Boolean get() = false

    abstract fun build(builder: CastingBuilder)

    abstract fun manifest(
        source: ArcaneSource,
        context: CastingContext,
        builder: CastingBuilder,
        onComplete: () -> Unit
    )

    fun cast(source: ArcaneSource, context: CastingContext, builder: CastingBuilder, onComplete: () -> Unit) {
        if (builder.delayInTicks > 0) {
            DelayedCastRunner(this, source, context, builder, onComplete)
                .runTaskLater(Odyssey.instance, builder.delayInTicks)
        } else {
            runManifest(source, context, builder, onComplete)
        }
    }

    internal fun runManifest(source: ArcaneSource, context: CastingContext, builder: CastingBuilder, onComplete: () -> Unit) {
        manifest(source, context, builder, onComplete)
        if (!defersCompletion) onComplete()
    }

    fun assemble(provided: CastingBuilder) = build(provided)

    class DelayedCastRunner(
        private val rune: CastingRune,
        private val source: ArcaneSource,
        private val context: CastingContext,
        private val builder: CastingBuilder,
        private val onComplete: () -> Unit
    ) : BukkitRunnable() {
        override fun run() = rune.runManifest(source, context, builder, onComplete)
    }

    protected fun CastingContext.filteredLivingIgnores(): List<LivingEntity> =
        ignoredTargets.mapNotNull { it.entityTarget as? LivingEntity }

    class Point : CastingRune() {
        override val name = "point"
        override val displayName = "Point"

        override fun build(builder: CastingBuilder) {
            builder.damage = 0.0
        }

        override fun manifest(source: ArcaneSource, context: CastingContext, builder: CastingBuilder, onComplete: () -> Unit) {
            val target = context.target
            val point: Location
            if (target?.entityTarget is LivingEntity) {
                source.invoke(target, context.caster, context.direction, builder.damage)
                point = target.entityTarget.eyeLocation
            } else {
                point = context.targetLocation ?: context.castingLocation
            }
            spawnPointParticles(builder.particle, point, 10, 0.05)
            context.targetLocation = point
        }
    }

    class Beam : CastingRune() {
        override val name = "beam"
        override val displayName = "Beam"

        override fun build(builder: CastingBuilder) {
            builder.damage = 1.0
            builder.range = 16.0
            builder.aimAssist = 0.25
            builder.spread = 0.0
        }

        override fun manifest(source: ArcaneSource, context: CastingContext, builder: CastingBuilder, onComplete: () -> Unit) {
            val caster = context.caster
            val range = builder.range.coerceAtLeast(1.0)
            val aim = (builder.aimAssist + builder.spread * 0.1).coerceAtLeast(0.0)

            val castLoc = context.castingLocation
            val beamDir = context.targetLocation?.clone()?.subtract(castLoc)?.toVector() ?: context.direction
            val filter = context.filteredLivingIgnores()

            val end: Location
            val hitEntity = getEntityRayTrace(castLoc, beamDir, filter, range, aim)
            if (hitEntity is LivingEntity) {
                val newTarget = ArcaneTarget(entityTarget = hitEntity)
                context.target = newTarget
                source.invoke(newTarget, caster, beamDir, builder.damage)
                context.chainSpawner?.invoke(ArcaneTarget(entityTarget = hitEntity))
                end = hitEntity.eyeLocation
            } else {
                val hitBlock = context.world.rayTraceBlocks(castLoc, context.direction, range, FluidCollisionMode.NEVER)?.hitBlock
                if (hitBlock != null) {
                    val newTarget = ArcaneTarget(blockTarget = hitBlock)
                    context.target = newTarget
                    source.invoke(newTarget, caster, beamDir, builder.damage)
                    context.chainSpawner?.invoke(ArcaneTarget(entityTarget = hitEntity))
                    end = hitBlock.location.toCenterLocation()
                } else {
                    end = castLoc.clone().add(context.direction.clone().normalize().multiply(range))
                }
            }

            spawnLineParticles(
                particle = builder.particle,
                start = castLoc,
                end = end,
                count = (end.distance(castLoc) * 6).toInt()
            )
            context.targetLocation = end
            context.world.playSound(castLoc, Sound.ENTITY_ALLAY_AMBIENT_WITHOUT_ITEM, 2F, 2F)
        }
    }

    class Disperse : CastingRune() {
        override val name = "disperse"
        override val displayName = "Disperse"

        override fun build(builder: CastingBuilder) {
            builder.damage = 2.0
            builder.range = 8.0
            builder.spread = 0.0
        }

        override fun manifest(source: ArcaneSource, context: CastingContext, builder: CastingBuilder, onComplete: () -> Unit) {
            val caster = context.caster
            val reach = builder.range.coerceAtLeast(1.0)
            val halfAngle = Math.toRadians((20.0 + builder.spread * 8.0).coerceIn(5.0, 80.0))

            val baseDir = context.direction.clone().normalize()
            val apex = if (builder.invert)
                context.castingLocation.clone().add(baseDir.clone().multiply(reach))
            else
                context.castingLocation.clone()
            val coneDir = if (builder.invert) baseDir.clone().multiply(-1.0) else baseDir

            val filter = context.filteredLivingIgnores()
            apex.getNearbyLivingEntities(reach).forEach { e ->
                if (e in filter) return@forEach
                val to = e.location.clone().add(0.0, e.height / 2.0, 0.0).subtract(apex).toVector()
                if (to.length() <= reach && to.angle(coneDir) <= halfAngle) {
                    source.invoke(ArcaneTarget(entityTarget = e), caster, baseDir, builder.damage)
                    context.chainSpawner?.invoke(ArcaneTarget(entityTarget = e))
                }
            }

            spawnConeParticles(builder.particle, apex, coneDir, reach, halfAngle)
            context.targetLocation = apex.clone().add(coneDir.clone().multiply(reach))
            context.world.playSound(context.castingLocation, Sound.ENTITY_ALLAY_AMBIENT_WITHOUT_ITEM, 1.5F, 1.6F)
        }

        private fun spawnConeParticles(particle: Particle, apex: Location, dir: Vector, reach: Double, halfAngle: Double) {
            val world = apex.world
            val ref = if (Math.abs(dir.y) > 0.9) Vector(1.0, 0.0, 0.0) else Vector(0.0, 1.0, 0.0)
            val right = dir.clone().getCrossProduct(ref).normalize()
            val up = right.clone().getCrossProduct(dir).normalize()
            val steps = 10
            for (s in 1..steps) {
                val dist = reach * s / steps
                val ringR = Math.tan(halfAngle) * dist
                val center = apex.clone().add(dir.clone().multiply(dist))
                val points = 6 + s
                for (p in 0 until points) {
                    val a = 2 * Math.PI * p / points
                    val offset = right.clone().multiply(Math.cos(a) * ringR)
                        .add(up.clone().multiply(Math.sin(a) * ringR))
                    world.spawnParticle(particle, center.clone().add(offset), 1, 0.0, 0.0, 0.0, 0.0)
                }
            }
        }
    }

    class Ball : CastingRune() {
        override val name = "ball"
        override val displayName = "Ball"
        override val defersCompletion = true

        override fun build(builder: CastingBuilder) {
            builder.damage = 4.0
            builder.range = 32.0
            builder.spread = 2.0
            builder.speed = 0.4
            builder.gravity = true
        }

        override fun manifest(source: ArcaneSource, context: CastingContext, builder: CastingBuilder, onComplete: () -> Unit) {
            ArcaneProjectile(source, context, builder, context.caster, context.castingLocation, context.direction, onComplete)
                .runTaskTimer(Odyssey.instance, 0, 1)
        }
    }

    class Bolt : CastingRune() {
        override val name = "bolt"
        override val displayName = "Bolt"
        override val defersCompletion = true

        override fun build(builder: CastingBuilder) {
            builder.damage = 4.0
            builder.range = 32.0
            builder.spread = 0.25
            builder.speed = 2.0
            builder.gravity = true
        }

        override fun manifest(source: ArcaneSource, context: CastingContext, builder: CastingBuilder, onComplete: () -> Unit) {
            ArcaneProjectile(source, context, builder, context.caster, context.castingLocation, context.direction, onComplete)
                .runTaskTimer(Odyssey.instance, 0, 1)
        }
    }

    class Zone : CastingRune() {
        override val name = "zone"
        override val displayName = "Zone"

        override fun build(builder: CastingBuilder) {
            builder.damage = 0.0
            builder.range = 16.0
            builder.spread = 3.0
            builder.aimAssist = 0.1
        }

        override fun manifest(source: ArcaneSource, context: CastingContext, builder: CastingBuilder, onComplete: () -> Unit) {
            val caster = context.caster
            val radius = builder.spread.coerceAtLeast(0.5)
            val center = context.targetLocation ?: context.castingLocation
            val filter = context.filteredLivingIgnores()

            center.getNearbyLivingEntities(radius).forEach {
                if (it !in filter) {
                    source.invoke(ArcaneTarget(entityTarget = it), caster, context.direction, builder.damage)
                    context.chainSpawner?.invoke(ArcaneTarget(entityTarget = it))
                }
            }

            spawnCircleParticles(
                particle = builder.particle,
                center = center,
                upDirection = Vector(0, 1, 0),
                radius = radius,
                heightOffset = 0.25,
                count = (radius * Math.PI * 7).toInt()
            )
            context.targetLocation = center
            context.world.playSound(center, Sound.ENTITY_ALLAY_AMBIENT_WITHOUT_ITEM, 2F, 2F)
        }
    }

    class Rain : CastingRune() {
        override val name = "rain"
        override val displayName = "Rain"

        override fun build(builder: CastingBuilder) {
            builder.damage = 2.0
            builder.range = 12.0
            builder.spread = 3.0
            builder.speed = 0.8
        }

        override fun manifest(source: ArcaneSource, context: CastingContext, builder: CastingBuilder, onComplete: () -> Unit) {
            val center = context.targetLocation ?: context.castingLocation
            val radius = builder.spread.coerceAtLeast(0.5)
            val drops = 20
            val height = 5.0
            val down = Vector(0.0, -1.0, 0.0)

            repeat(drops) {
                val angle = Math.random() * 2.0 * Math.PI
                val r = sqrt(Math.random()) * radius
                val start = center.clone().add(cos(angle) * r, height, sin(angle) * r)
                val dropBuilder = builder.copy(gravity = true, spread = 0.35)
                ArcaneProjectile(source, context.clone(), dropBuilder, context.caster, start, down)
                    .runTaskTimer(Odyssey.instance, 0, 1)
            }

            context.targetLocation = center
        }
    }

    class Wave : CastingRune() {
        override val name = "wave"
        override val displayName = "Wave"
        override val defersCompletion = true

        override fun build(builder: CastingBuilder) {
            builder.damage = 3.0
            builder.range = 8.0
            builder.spread = 1.0
            builder.speed = 0.5
        }

        override fun manifest(source: ArcaneSource, context: CastingContext, builder: CastingBuilder, onComplete: () -> Unit) {
            val center = (context.targetLocation ?: context.castingLocation).clone()
            WaveTask(
                source, context, center,
                maxRadius = builder.range.coerceAtLeast(1.0),
                band = builder.spread.coerceAtLeast(0.5),
                ringSpeed = builder.speed.coerceAtLeast(0.1),
                damage = builder.damage,
                maxAbove = 3.5,
                maxBelow = 1.5,
                onComplete = onComplete
            ).runTaskTimer(Odyssey.instance, 0, 1)
            context.targetLocation = center
        }

        private class WaveTask(
            private val source: ArcaneSource,
            private val context: CastingContext,
            private val center: Location,
            private val maxRadius: Double,
            private val band: Double,
            private val ringSpeed: Double,
            private val damage: Double,
            private val maxAbove: Double,
            private val maxBelow: Double,
            private val onComplete: () -> Unit
        ) : BukkitRunnable() {

            private val world = center.world
            private val ignored: List<LivingEntity> = context.ignoredTargets.mapNotNull { it.entityTarget as? LivingEntity }
            private val alreadyHit = HashSet<UUID>()
            private var radius = 1.0
            private var first = true
            private val maxHeight: Double = 2.5

            override fun run() {
                if (first) {
                    first = false
                }
                drawRing()
                sweepFront()
                radius += ringSpeed
                if (radius > maxRadius) {
                    onComplete()
                    cancel()
                }
            }

            private fun drawRing() {
                val points = maxOf(8, (radius * 6).toInt())
                for (i in 0 until points) {
                    val angle = 2.0 * Math.PI * i / points
                    val at = Location(world, center.x + radius * Math.cos(angle), center.y + 0.25, center.z + radius * Math.sin(angle))
                    world.spawnParticle(source.particle, at, 3, 0.15, 0.1, 0.15, 0.02)
                }
            }

            private fun sweepFront() {
                center.getNearbyLivingEntities(radius + band).forEach { e ->
                    if (e in ignored || e.uniqueId in alreadyHit) return@forEach

                    val box = e.boundingBox
                    if (box.maxY < center.y - maxBelow || box.minY > center.y + maxAbove) return@forEach

                    val dx = e.location.x - center.x
                    val dz = e.location.z - center.z
                    val flat = sqrt(dx * dx + dz * dz)
                    if (flat in (radius - band)..(radius + band)) {
                        alreadyHit += e.uniqueId
                        val out = e.location.toVector().subtract(center.toVector()).setY(0.0)
                        val dir = if (out.lengthSquared() > 1e-4) out.normalize() else e.location.direction.setY(0.0).normalize()
                        source.invoke(ArcaneTarget(entityTarget = e), context.caster, dir, damage)
                        context.chainSpawner?.invoke(ArcaneTarget(entityTarget = e))
                        e.velocity = dir.multiply(0.9).setY(0.55)
                    }
                }
            }
        }
    }

    class Wall : CastingRune() {
        override val name = "wall"
        override val displayName = "Wall"
        override val chainsOnHit = true

        override fun build(builder: CastingBuilder) {
            builder.damage = 0.0
            builder.range = 4.0
            builder.spread = 4.0
        }

        override fun manifest(source: ArcaneSource, context: CastingContext, builder: CastingBuilder, onComplete: () -> Unit) {
            val start = context.castingLocation.clone().add(0.0, -1.0, 0.0)
            val target = (context.targetLocation ?: context.castingLocation).clone()
            val length = builder.range.coerceIn(1.0, 24.0)
            val height = builder.spread.coerceIn(1.0, 32.0)

            var along = target.toVector().subtract(start.toVector()).setY(0.0)
            if (along.lengthSquared() < 1e-4) along = context.direction.clone().setY(0.0)
            if (along.lengthSquared() < 1e-4) along = Vector(1.0, 0.0, 0.0)
            along = along.normalize()
            val normal = Vector(-along.z, 0.0, along.x)

            WallTask(source, context, start, along, normal, length, height, builder.damage)
                .runTaskTimer(Odyssey.instance, 0, 1)

            context.targetLocation = target
        }

        private class WallTask(
            private val source: ArcaneSource,
            private val context: CastingContext,
            private val base: Location,
            private val along: Vector,
            private val normal: Vector,
            private val length: Double,
            private val height: Double,
            private val bonus: Double
        ) : BukkitRunnable() {

            private val world = base.world
            private val ignored: List<LivingEntity> = context.ignoredTargets.mapNotNull { it.entityTarget as? LivingEntity }
            private val lastHitTick = HashMap<UUID, Int>()
            private val thickness = 0.5
            private val applyInterval = 10
            private val lifetimeTicks = 100
            private var tick = 0

            internal val chainedEntities = HashSet<UUID>()

            override fun run() {
                if (tick >= lifetimeTicks) { cancel(); return }
                if (tick % 2 == 0) render()
                sweep()
                tick++
            }

            private fun render() {
                val up = Vector(0.0, 1.0, 0.0)
                val lSteps = maxOf(2, (length * 2).toInt())
                val hSteps = maxOf(2, (height * 2).toInt())
                for (li in 0..lSteps) {
                    val l = length * li / lSteps
                    for (hi in 0..hSteps) {
                        val at = base.clone()
                            .add(along.clone().multiply(l))
                            .add(up.clone().multiply(height * hi / hSteps))
                        world.spawnParticle(source.particle, at, 1, 0.02, 0.02, 0.02, 0.0)
                    }
                }
            }

            private fun sweep() {
                val mid = base.clone().add(along.clone().multiply(length / 2.0))
                val reach = maxOf(length / 2.0, height) + 2.0
                mid.getNearbyLivingEntities(reach).forEach { e ->
                    if (e in ignored) return@forEach
                    val to = e.boundingBox.center.subtract(base.toVector())
                    val halfW = e.width / 2.0
                    val l = to.dot(along)
                    val n = to.dot(normal)
                    val h = to.y
                    val crossing = Math.abs(n) <= thickness + halfW &&
                            l in (-halfW)..(length + halfW) &&
                            h in -0.4..(height + 0.4)
                    if (!crossing) return@forEach

                    val last = lastHitTick[e.uniqueId]
                    if (last == null || tick - last >= applyInterval) {
                        lastHitTick[e.uniqueId] = tick
                        source.invoke(ArcaneTarget(entityTarget = e), context.caster, normal, bonus)
                        if (chainedEntities.add(e.uniqueId)) {
                            context.chainSpawner?.invoke(ArcaneTarget(entityTarget = e))
                        }
                    }
                }
            }
        }
    }

    class Slash : CastingRune() {
        override val name = "slash"
        override val displayName = "Slash"

        override fun build(builder: CastingBuilder) {
            builder.damage = 0.0
            builder.spread = 4.0
        }

        override fun manifest(source: ArcaneSource, context: CastingContext, builder: CastingBuilder, onComplete: () -> Unit) {
            val at = (context.targetLocation ?: context.castingLocation).clone()
            val world = at.world
            val width = builder.spread.coerceIn(1.0, 32.0)
            val halfWidth = width / 2.0
            val thickness = 0.6
            val bonus = builder.damage

            var facing = context.direction.clone().setY(0.0)
            if (facing.lengthSquared() < 1e-4) facing = Vector(1.0, 0.0, 0.0)
            facing = facing.normalize()
            val across = Vector(-facing.z, 0.0, facing.x)

            val steps = maxOf(2, (width * 3).toInt())
            for (i in 0..steps) {
                val w = -halfWidth + width * i / steps
                val point = at.clone().add(across.clone().multiply(w))
                world.spawnParticle(source.particle, point, 1, 0.02, 0.02, 0.02, 0.0)
            }

            val ignored = context.ignoredTargets.mapNotNull { it.entityTarget as? LivingEntity }
            at.getNearbyLivingEntities(halfWidth + 2.0).forEach { e ->
                if (e in ignored) return@forEach
                val to = e.boundingBox.center.subtract(at.toVector())
                val halfW = e.width / 2.0
                val a = to.dot(across)
                val n = to.dot(facing)
                val h = to.y
                val crossing = Math.abs(n) <= thickness + halfW &&
                        a in (-halfWidth - halfW)..(halfWidth + halfW) &&
                        Math.abs(h) <= e.height / 2.0 + 0.4
                if (crossing) {
                    source.invoke(ArcaneTarget(entityTarget = e), context.caster, facing, bonus)
                }
            }

            context.targetLocation = at
        }
    }

    class Erupt : CastingRune() {
        override val name = "erupt"
        override val displayName = "Erupt"

        override fun build(builder: CastingBuilder) {
            builder.damage = 3.0
            builder.range = 6.0
            builder.spread = 1.5
        }

        override fun manifest(source: ArcaneSource, context: CastingContext, builder: CastingBuilder, onComplete: () -> Unit) {
            val base = (context.targetLocation ?: context.castingLocation).clone()
            val height = builder.range.coerceIn(2.0, 24.0)
            val radius = builder.spread.coerceIn(0.5, 8.0)

            GeyserTask(source, context, base, height, radius, builder.damage)
                .runTaskTimer(Odyssey.instance, 0, 1)

            context.targetLocation = base
        }

        private class GeyserTask(
            private val source: ArcaneSource,
            private val context: CastingContext,
            private val base: Location,
            private val height: Double,
            private val radius: Double,
            private val bonus: Double
        ) : BukkitRunnable() {

            private val world = base.world
            private val ignored: List<LivingEntity> = context.ignoredTargets.mapNotNull { it.entityTarget as? LivingEntity }
            private val lastHitTick = HashMap<UUID, Int>()
            private val chainedEntities = HashSet<UUID>()
            private val applyInterval = 8
            private val lifetimeTicks = 40
            private var tick = 0

            override fun run() {
                if (tick >= lifetimeTicks) { cancel(); return }
                render()
                sweep()
                tick++
            }

            private fun render() {
                val steps = maxOf(4, (height * 2).toInt())
                for (i in 0..steps) {
                    val f = i.toDouble() / steps
                    val jitter = radius * (0.15 + 0.25 * f)
                    val a = Math.random() * 2.0 * Math.PI
                    val r = sqrt(Math.random()) * jitter
                    val at = base.clone().add(cos(a) * r, height * f, sin(a) * r)
                    world.spawnParticle(source.particle, at, 1, 0.02, 0.03, 0.02, 0.01)
                }
                val headY = ((tick % 12) / 12.0) * height
                world.spawnParticle(source.particle, base.clone().add(0.0, headY, 0.0), 5, radius * 0.3, 0.1, radius * 0.3, 0.06)
                world.spawnParticle(source.particle, base.clone().add(0.0, 0.15, 0.0), 4, radius * 0.25, 0.1, radius * 0.25, 0.05)
                if (tick == 0) world.playSound(base, Sound.ENTITY_GENERIC_EXPLODE, 0.8f, 1.6f)
            }

            private fun sweep() {
                base.getNearbyLivingEntities(radius + 1.0).forEach { e ->
                    if (e in ignored) return@forEach
                    val dx = e.location.x - base.x
                    val dz = e.location.z - base.z
                    val flat = Math.sqrt(dx * dx + dz * dz)
                    val h = e.location.y - base.y
                    if (flat > radius + e.width / 2.0 || h !in -1.0..(height + 1.0)) return@forEach

                    val last = lastHitTick[e.uniqueId]
                    if (last == null || tick - last >= applyInterval) {
                        lastHitTick[e.uniqueId] = tick
                        source.invoke(ArcaneTarget(entityTarget = e), context.caster, Vector(0.0, 1.0, 0.0), bonus)
                        val out = if (flat > 1e-4) Vector(dx / flat, 0.0, dz / flat).multiply(0.2) else Vector()
                        e.velocity = out.setY(0.8)
                        if (chainedEntities.add(e.uniqueId)) {
                            context.chainSpawner?.invoke(ArcaneTarget(entityTarget = e))
                        }
                    }
                }
            }
        }
    }

    class Vortex : CastingRune() {
        override val name = "vortex"
        override val displayName = "Vortex"

        override fun build(builder: CastingBuilder) {
            builder.damage = 2.0
            builder.range = 8.0
            builder.spread = 3.0
            builder.speed = 0.35
        }

        override fun manifest(source: ArcaneSource, context: CastingContext, builder: CastingBuilder, onComplete: () -> Unit) {
            val center = (context.targetLocation ?: context.castingLocation).clone()
            val height = builder.range.coerceIn(2.0, 24.0)
            val crownRadius = builder.spread.coerceIn(1.0, 12.0)
            val spinDir = if (builder.invert) -1.0 else 1.0
            TornadoTask(source, context, center, height, crownRadius, spinDir, builder.damage)
                .runTaskTimer(Odyssey.instance, 0, 1)
            context.targetLocation = center
        }

        private class TornadoTask(
            private val source: ArcaneSource,
            private val context: CastingContext,
            private val center: Location,
            private val height: Double,
            private val crownRadius: Double,
            private val spinDir: Double,
            private val bonus: Double
        ) : BukkitRunnable() {
            private val DEBUG              = true
            private val footRadiusFraction = 0.5
            private val secondsPerFootRev  = 4.0
            private val totalTwistTurns    = 0.70
            private val arms               = 3
            private val armWidthDeg        = 80.0
            private val arcStepBlocks      = 3.0
            private val climbStepBlocks    = 1.25
            private val renderEveryTicks   = 1
            private val applyInterval      = 10

            private val twoPi         = 2.0 * Math.PI
            private val baseRadius    = (crownRadius * footRadiusFraction).coerceAtLeast(0.4)
            private val armSpacingRad = twoPi / arms
            private val armWidthRad   = Math.toRadians(armWidthDeg).coerceIn(0.02, armSpacingRad)  // capped so bands don't fuse
            private val totalTwist    = totalTwistTurns * twoPi

            private val avgRadius     = (baseRadius + crownRadius) / 2.0
            private val helixArc      = run { val s = avgRadius * totalTwist; sqrt(height * height + s * s) }
            private val planes        = maxOf(4, ceil(helixArc / climbStepBlocks).toInt())
            private val twistPerPlane = totalTwist / planes

            private val omegaFoot     = spinDir * twoPi / (secondsPerFootRev * 20.0)
            private val tangential    = abs(omegaFoot) * baseRadius
            private fun radiusAt(f: Double) = baseRadius + (crownRadius - baseRadius) * f
            private fun omegaAt(f: Double)  = spinDir * tangential / radiusAt(f)
            private fun spinAt(f: Double)   = omegaAt(f) * tick
            private fun acrossAt(r: Double) = maxOf(1, ceil(r * armWidthRad / arcStepBlocks).toInt())

            private val formTicks = (height * 10).toInt().coerceIn(60, 100)
            private val lifeTicks = formTicks * 3

            private val world = center.world
            private val ignored: List<LivingEntity> = context.ignoredTargets.mapNotNull { it.entityTarget as? LivingEntity }
            private val lastHitTick = HashMap<UUID, Int>()
            private val chainedEntities = HashSet<UUID>()
            private var tick = 0

            override fun run() {
                if (tick == 0 && DEBUG) logDerived()
                if (tick >= formTicks + lifeTicks) { cancel(); return }
                if (tick % renderEveryTicks == 0) render()
                if (tick >= formTicks) sweep()
                tick++
            }

            private fun logDerived() {
                Odyssey.instance.logger.info(
                    ("[Vortex] planes=%d  band=%.0f°  gap=%.0f°  foot=%d/band  crown=%d/band  ~%d particles/frame  " +
                            "ωfoot=%.4f  ωcrown=%.4f")
                        .format(
                            planes, Math.toDegrees(armWidthRad), Math.toDegrees(armSpacingRad - armWidthRad),
                            acrossAt(baseRadius) + 1, acrossAt(crownRadius) + 1,
                            arms * planes * (acrossAt(avgRadius) + 1),
                            omegaFoot, omegaAt(1.0)
                        )
                )
            }

            private fun render() {
                val forming = tick < formTicks
                val form = if (forming) tick.toDouble() / formTicks else 1.0
                val bottomF = 1.0 - form

                for (a in 0 until arms) {
                    val armCenter = a * armSpacingRad
                    for (p in 0..planes) {
                        val f = p.toDouble() / planes
                        if (f < bottomF) continue
                        val r = radiusAt(f)
                        val ringAngle = armCenter + twistPerPlane * p + spinAt(f)
                        val across = acrossAt(r)
                        for (j in 0..across) {
                            val angle = ringAngle - armWidthRad / 2.0 + armWidthRad * j / across
                            val at = center.clone().add(cos(angle) * r, height * f, sin(angle) * r)
                            world.spawnParticle(source.particle, at, 1, 0.0, 0.0, 0.0, 0.0)
                        }
                    }
                }

                if (forming) {
                    val tipR = radiusAt(bottomF)
                    world.spawnParticle(source.particle, center.clone().add(0.0, height * bottomF, 0.0), 6, tipR * 0.4, 0.1, tipR * 0.4, 0.03)
                } else {
                    val gr = radiusAt(0.0)
                    for (a in 0 until 2) {
                        val ga = spinAt(0.0) * 1.7 + a * Math.PI
                        world.spawnParticle(source.particle, center.clone().add(cos(ga) * gr, 0.1, sin(ga) * gr), 2, 0.05, 0.02, 0.05, 0.0)
                    }
                }
                if (tick % 20 == 0) world.playSound(center, Sound.ENTITY_ALLAY_AMBIENT_WITHOUT_ITEM, 1.4f, 0.7f)
            }

            private fun sweep() {
                center.getNearbyLivingEntities(crownRadius + 1.5).forEach { e ->
                    if (e in ignored) return@forEach
                    val dx = e.location.x - center.x
                    val dz = e.location.z - center.z
                    val flat = Math.sqrt(dx * dx + dz * dz)
                    val h = e.location.y - center.y
                    val f = (h / height).coerceIn(0.0, 1.0)
                    if (flat > radiusAt(f) + e.width / 2.0 || h !in -1.0..(height + 1.0)) return@forEach

                    val hasRadial = flat > 1e-4
                    val inward  = if (hasRadial) Vector(-dx / flat, 0.0, -dz / flat) else Vector(0.0, 0.0, 0.0)
                    val tangent = if (hasRadial) Vector(-dz / flat, 0.0,  dx / flat) else Vector(0.0, 0.0, 0.0)
                    e.velocity = inward.clone().multiply(0.25)
                        .add(tangent.clone().multiply(0.35 * spinDir))
                        .setY(0.28)

                    val last = lastHitTick[e.uniqueId]
                    if (last == null || tick - last >= applyInterval) {
                        lastHitTick[e.uniqueId] = tick
                        val hitDir = if (hasRadial) inward.clone() else Vector(0.0, 1.0, 0.0)
                        source.invoke(ArcaneTarget(entityTarget = e), context.caster, hitDir, bonus)
                        if (chainedEntities.add(e.uniqueId)) {
                            context.chainSpawner?.invoke(ArcaneTarget(entityTarget = e))
                        }
                    }
                }
            }
        }
    }

    class OldWall : CastingRune() {
        override val name = "wall"
        override val displayName = "Wall"

        override fun build(builder: CastingBuilder) {
            builder.damage = 0.0
            builder.range = 4.0
            builder.spread = 4.0
        }

        override fun manifest(source: ArcaneSource, context: CastingContext, builder: CastingBuilder, onComplete: () -> Unit) {
            val base = (context.targetLocation ?: context.castingLocation).clone()
            val height = builder.range.coerceIn(1.0, 24.0)
            val width = builder.spread.coerceIn(1.0, 32.0)

            var facing = context.direction.clone().setY(0.0)
            if (facing.lengthSquared() < 1e-4) facing = Vector(1.0, 0.0, 0.0)
            facing = facing.normalize()
            val across = Vector(-facing.z, 0.0, facing.x)

            WallTask(source, context, base, facing, across, width, height, builder.damage)
                .runTaskTimer(Odyssey.instance, 0, 1)

            context.targetLocation = base
        }

        private class WallTask(
            private val source: ArcaneSource,
            private val context: CastingContext,
            private val base: Location,
            private val facing: Vector,
            private val across: Vector,
            private val width: Double,
            private val height: Double,
            private val bonus: Double
        ) : BukkitRunnable() {

            private val world = base.world
            private val ignored: List<LivingEntity> = context.ignoredTargets.mapNotNull { it.entityTarget as? LivingEntity }
            private val lastHitTick = HashMap<UUID, Int>()
            private val halfWidth = width / 2.0
            private val thickness = 0.5
            private val applyInterval = 10
            private val lifetimeTicks = 100
            private var tick = 0

            override fun run() {
                if (tick >= lifetimeTicks) { cancel(); return }
                if (tick % 2 == 0) render()
                sweep()
                tick++
            }

            private fun render() {
                val up = Vector(0.0, 1.0, 0.0)
                val wSteps = maxOf(2, (width * 2).toInt())
                val hSteps = maxOf(2, (height * 2).toInt())
                for (wi in 0..wSteps) {
                    val w = -halfWidth + width * wi / wSteps
                    for (hi in 0..hSteps) {
                        val at = base.clone()
                            .add(across.clone().multiply(w))
                            .add(up.clone().multiply(height * hi / hSteps))
                        world.spawnParticle(source.particle, at, 1, 0.02, 0.02, 0.02, 0.0)
                    }
                }
            }

            private fun sweep() {
                val reach = maxOf(halfWidth, height) + 2.0
                base.getNearbyLivingEntities(reach).forEach { e ->
                    if (e in ignored) return@forEach
                    val to = e.boundingBox.center.subtract(base.toVector())
                    val halfW = e.width / 2.0
                    val a = to.dot(across)
                    val n = to.dot(facing)
                    val h = to.y
                    val crossing = Math.abs(n) <= thickness + halfW &&
                            a in (-halfWidth - halfW)..(halfWidth + halfW) &&
                            h in -0.4..(height + 0.4)
                    if (!crossing) return@forEach

                    val last = lastHitTick[e.uniqueId]
                    if (last == null || tick - last >= applyInterval) {
                        lastHitTick[e.uniqueId] = tick
                        source.invoke(ArcaneTarget(entityTarget = e), context.caster, facing, bonus)
                    }
                }
            }
        }
    }
}
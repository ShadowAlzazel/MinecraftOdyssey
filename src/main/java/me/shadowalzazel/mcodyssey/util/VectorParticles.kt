package me.shadowalzazel.mcodyssey.util

import org.bukkit.Color
import org.bukkit.Location
import org.bukkit.Particle
import org.bukkit.util.Vector
import java.util.*
import kotlin.math.*


interface VectorParticles {

    fun spawnLineParticles(particle: Particle, start: Location, end: Location, count: Int, color: Color?=null) {
        val vector = end.toVector().subtract(start.toVector())
        val length = vector.length()
        vector.normalize()

        val spacing = length / count

        for (i in 0..count) {
            val offset = vector.clone().multiply(i * spacing)
            val particleLocation = start.clone().add(offset)

            if (color != null) {
                start.world.spawnParticle(particle, particleLocation, 1, 0.0, 0.0, 0.0, color)
            } else {
                start.world.spawnParticle(particle, particleLocation, 1, 0.0, 0.0, 0.0)
            }
        }
    }

    fun spawnConeParticles(particle: Particle, location: Location, count: Int, coneAngle: Double, coneLength: Double, color: Color?) {
        val random = Random()
        val angleRadians = Math.toRadians(coneAngle)

        val coneDirection: Vector = location.direction.normalize()

        val epsilon = 0.11

        for (i in 0 until count) {
            val phi: Double = random.nextDouble() * 2 * Math.PI
            val cosTheta: Double = 1 - random.nextDouble() * (1 - cos(angleRadians))
            val sinTheta = sqrt(1 - cosTheta * cosTheta)

            val randomDirection = Vector(
                sinTheta * cos(phi),
                sinTheta * sin(phi),
                cosTheta
            )

            val distance: Double = (random.nextDouble() + epsilon) * coneLength
            var particleOffset = randomDirection.multiply(distance)

            particleOffset = rotateVectorToDirection(particleOffset, coneDirection)

            val particleLocation: Location = location.clone().add(particleOffset).add(0.0, 1.0, 0.0)

            if (color != null) {
                location.world.spawnParticle(particle, particleLocation, 1, 0.0, 0.0, 0.0, 0.0, color)
            } else {
                location.world.spawnParticle(particle, particleLocation, 1, 0.0, 0.0, 0.0, 0.0)
            }
        }
    }

    fun spawnPointParticles(
        particle: Particle,
        center: Location,
        count: Int,
        jitterStrength: Double = 0.05) {
        val jitter: (Double) -> Double = { original ->
            original + kotlin.random.Random.nextDouble(-jitterStrength, jitterStrength)
        }
        repeat(count) {
            val particleLocation = center.clone().add(jitter(0.0), jitter(0.0), jitter(0.0))
            center.world.spawnParticle(particle, particleLocation, 1, 0.0, 0.0, 0.0)
        }
    }


    fun spawnArcParticles(
        particle: Particle, center: Location, directionVector: Vector, pitchAngle: Double,
        radius: Double, arcLength: Double, height: Double, count: Int, color: Color?=null) {
        val direction = directionVector.clone().normalize()
        val pitchRadians = Math.toRadians(pitchAngle)

        val perpendicular = getPerpendicularVector(direction, Vector(0, 1, 0)).normalize()
        val planarVector = perpendicular.clone()

        val heightVector = planarVector.clone().crossProduct(direction).clone()

        val angleStep = arcLength / (count - 1)
        for (i in 0..count) {
            val angle = -arcLength / 2 + i * angleStep

            val x = cos(angle) * radius
            val y = sin(angle) * radius

            val pointVector = direction.clone().multiply(x).add(planarVector.clone().multiply(y))

            pointVector.setY(pointVector.y + tan(pitchRadians) * radius)

            val heightParticles = max(1.0, height * 5.0).toInt()
            for (j in -heightParticles..heightParticles) {
                val newPoint = pointVector.clone().add(heightVector.clone().multiply(j * (height / heightParticles)))
                val particleLocation = center.clone().add(newPoint)

                if (color != null) {
                    center.world.spawnParticle(particle, particleLocation, 1, 0.0, 0.0, 0.0, 0.0, color)
                } else {
                    center.world.spawnParticle(particle, particleLocation, 1, 0.0, 0.0, 0.0, 0.0)
                }
            }
        }
    }

    fun spawnCircleParticles(
        particle: Particle, center: Location, upDirection: Vector,
        radius: Double, heightOffset: Double, count: Int, color: Color?=null) {
        val upVector = upDirection.clone().normalize()

        val planeVector1 = if (abs(upVector.x) <= abs(upVector.x) && abs(upVector.x) <= abs(upVector.z)) {
            Vector(1.0, 0.0, 0.0)
        } else if (abs(upVector.y) <= abs(upVector.x) && abs(upVector.y) <= abs(upVector.z)) {
            Vector(0.0, 1.0, 0.0)
        } else {
            Vector(0.0, 0.0, 1.0)
        }
        val planeVector2 = getPerpendicularVector(upVector, planeVector1)

        val angleStep = 2 * Math.PI / count

        center.add(upVector.clone().multiply(heightOffset))

        for (i in 0 until count) {
            val angle = i * angleStep

            val x = cos(angle) * radius
            val z = sin(angle) * radius

            val circlePoint = planeVector1.clone().multiply(x).add(planeVector2.clone().multiply(z))

            val particleLocation = center.clone().add(circlePoint)

            if (color != null) {
                center.world.spawnParticle(particle, particleLocation, 1, 0.0, 0.0, 0.0, 0.0, color)
            } else {
                center.world.spawnParticle(particle, particleLocation, 1, 0.0, 0.0, 0.0, 0.0)
            }
        }
    }

    fun spawnZigZagLine(particle: Particle, start: Location, end: Location) {
        val world = start.world ?: return
        val steps = 20
        val direction = end.toVector().subtract(start.toVector())
        val segmentLength = direction.length() / steps
        val stepVec = direction.normalize().multiply(segmentLength)

        val random = Random()
        val zigzagAmount = 0.15

        var current = start.clone()
        for (i in 0 until steps) {
            val perp = if (i % 2 == 0) {
                Vector(
                    (random.nextDouble() - 0.5) * zigzagAmount,
                    (random.nextDouble() - 0.5) * zigzagAmount,
                    (random.nextDouble() - 0.5) * zigzagAmount
                )
            } else {
                Vector(
                    -(random.nextDouble() - 0.5) * zigzagAmount,
                    -(random.nextDouble() - 0.5) * zigzagAmount,
                    -(random.nextDouble() - 0.5) * zigzagAmount
                )
            }

            val particleLoc = current.clone().add(perp)
            world.spawnParticle(particle, particleLoc, 3, 0.0, 0.0, 0.0, 0.0)

            current = current.add(stepVec)
        }

        world.spawnParticle(particle, end, 12, 0.2, 0.2, 0.2, 0.1)
    }

    private fun getPerpendicularVector(vector: Vector, axis: Vector): Vector {
        return vector.clone().crossProduct(axis).normalize()
    }

    private fun rotateAroundAxis(vector: Vector, axis: Vector, angle: Double): Vector {
        val cos = cos(angle)
        val sin = sin(angle)
        val dot: Double = axis.dot(vector)

        return vector.clone().multiply(cos)
            .add(axis.clone().crossProduct(vector).multiply(sin))
            .add(axis.clone().multiply(dot * (1 - cos)))
    }

    private fun rotateVectorToDirection(vector: Vector, direction: Vector): Vector {
        var rotatedVector: Vector? = null
        val axis = Vector(0, 0, 1)
        if (direction != axis) {
            val cross = axis.clone().crossProduct(direction).normalize()
            val dot = axis.clone().dot(direction)
            val angle = acos(dot)

            rotatedVector = rotateAroundAxis(vector, cross, angle)
        }
        return rotatedVector ?: vector
    }

}
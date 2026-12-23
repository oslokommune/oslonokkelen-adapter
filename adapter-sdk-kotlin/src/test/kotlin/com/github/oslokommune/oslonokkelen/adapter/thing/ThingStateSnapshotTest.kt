package com.github.oslokommune.oslonokkelen.adapter.thing

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds

internal class ThingStateSnapshotTest {

    private val timestamp = Clock.System.now()

    @Test
    fun `Can add state to an empty snapshot`() {
        val frontDoor = ThingId("front-door")
        val snapshot = ThingStateSnapshot(frontDoor)
        val modifiedSnapshot = snapshot + ThingState.OpenPosition(timestamp, frontDoor, open = true)

        assertNotEquals(snapshot, modifiedSnapshot)
    }

    @Test
    fun `Adding exactly the same state twice returns the same snapshot`() {
        val frontDoor = ThingId("front-door")
        val snapshot = ThingStateSnapshot(frontDoor)
        val openFrontDoor = ThingState.OpenPosition(timestamp, frontDoor, open = true)
        val modifiedSnapshot = snapshot + openFrontDoor
        val sameModifiedSnapshot = modifiedSnapshot + openFrontDoor

        assertSame(modifiedSnapshot, sameModifiedSnapshot)
    }

    @Test
    fun `Adding the same state, but with a later timestamp returns a new snapshot`() {
        val frontDoor = ThingId("front-door")
        val snapshot = ThingStateSnapshot(frontDoor)
        val openFrontDoor = ThingState.OpenPosition(timestamp, frontDoor, open = true)
        val modifiedSnapshot = snapshot + openFrontDoor

        val stillOpenFrontDoor = openFrontDoor.copy(timestamp = openFrontDoor.timestamp.plus(30.seconds))
        val newModifiedSnapshot = modifiedSnapshot + stillOpenFrontDoor

        assertThat(newModifiedSnapshot).isEqualTo(
            ThingStateSnapshot(
                stillOpenFrontDoor
            )
        )
    }

    @Test
    fun `Adding the different state, but with a later timestamp returns a new snapshot`() {
        val frontDoor = ThingId("front-door")
        val snapshot = ThingStateSnapshot(frontDoor)
        val openFrontDoor = ThingState.OpenPosition(timestamp, frontDoor, open = true)
        val modifiedSnapshot = snapshot + openFrontDoor

        val closedFrontDoor = ThingState.OpenPosition(timestamp.plus(40.seconds), frontDoor, open = false)
        val newModifiedSnapshot = modifiedSnapshot + closedFrontDoor

        assertThat(newModifiedSnapshot).isEqualTo(
            ThingStateSnapshot(
                closedFrontDoor
            )
        )
    }

    @Test
    fun `Can add different kinds of state`() {
        val frontDoor = ThingId("front-door")
        val snapshot = ThingStateSnapshot(frontDoor)

        val closedFrontDoor = ThingState.OpenPosition(timestamp, frontDoor, open = false)
        val lockedFrontDoor = ThingState.Lock(timestamp, frontDoor, locked = true)
        val modifiedSnapshot = snapshot + closedFrontDoor + lockedFrontDoor

        assertThat(modifiedSnapshot).isEqualTo(
            ThingStateSnapshot(
                closedFrontDoor,
                lockedFrontDoor
            )
        )
    }

    @Test
    fun `Each kind of state can be read by name`() {
        val door = ThingId("front-door")
        val health = ThingState.ActionHealth(timestamp, door.createActionId("open"), healthy = true, debugMessage = "OK")
        val lock = ThingState.Lock(timestamp, door, locked = true)
        val openPosition = ThingState.OpenPosition(timestamp, door, open = false)
        val network = ThingState.Network(timestamp, door, ip = "10.0.0.1", mac = null, lastConnectedAt = null, lastDisconnectedAt = null, rssi = null)
        val debugLog = ThingState.DebugLog(door) + ThingState.DebugLog.Line(timestamp, "Started")
        val battery = ThingState.BatteryStatus(timestamp, door, ThingState.BatteryStatus.State.GOOD)
        val online = ThingState.Online(timestamp, door, ThingState.Online.Status.REPORTED_ONLINE, lastSeen = null, explanation = null)
        val deviceType = ThingState.DeviceType(timestamp, door, manufacturer = "Acme", model = null, firmwareVersion = null)
        val properties = ThingState.Properties(timestamp, door, mapOf("floor" to "2"))

        val snapshot = ThingStateSnapshot(health, lock, openPosition, network, debugLog, battery, online, deviceType, properties)

        assertThat(snapshot.lock).isEqualTo(lock)
        assertThat(snapshot.openPosition).isEqualTo(openPosition)
        assertThat(snapshot.network).isEqualTo(network)
        assertThat(snapshot.debugLog).isEqualTo(debugLog)
        assertThat(snapshot.batteryStatus).isEqualTo(battery)
        assertThat(snapshot.online).isEqualTo(online)
        assertThat(snapshot.deviceType).isEqualTo(deviceType)
        assertThat(snapshot.properties).isEqualTo(properties)
    }

    @Test
    fun `State that has not been reported is null`() {
        val door = ThingId("front-door")
        val snapshot = ThingStateSnapshot(ThingState.Lock(timestamp, door, locked = true))

        assertThat(snapshot.online).isNull()
        assertThat(ThingStateSnapshot(door).lock).isNull()
    }

    @Test
    fun `Can't add state belonging to different thing`() {
        val frontDoor = ThingId("front-door")
        val backDoor = ThingId("back-door")
        val closedBackDoor = ThingState.OpenPosition(timestamp, backDoor, open = false)

        val ex = assertThrows<IllegalArgumentException> {
            ThingStateSnapshot(frontDoor) + closedBackDoor
        }

        assertThat(ex).hasMessage("Tried to add state belonging to thing: back-door to thing: front-door")
    }
}

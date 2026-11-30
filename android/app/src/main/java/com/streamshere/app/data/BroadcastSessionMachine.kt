package com.streamshere.app.data

/**
 * Machine à états d'une session de diffusion. Logique pure, partagée avec le futur serveur :
 * une seule interprétation des transitions, donc pas de divergence client/serveur.
 */
enum class BroadcastStatus {
    DRAFT,
    SCHEDULED,
    WAITING,
    CONNECTING,
    LIVE,
    RECONNECTING,
    ENDED,
    FAILED,
    CANCELLED;

    val isTerminal: Boolean
        get() = this == ENDED || this == FAILED || this == CANCELLED

    val isActive: Boolean
        get() = this == LIVE || this == RECONNECTING
}

enum class BroadcastEvent {
    SCHEDULE,
    ARM,
    CONNECT,
    CONNECTED,
    CONNECTION_LOST,
    RECONNECTED,
    STOP,
    FAIL,
    CANCEL
}

object BroadcastSessionMachine {

    /** Durée par défaut pendant laquelle une session survit à une coupure, avant d'être close. */
    const val RECONNECT_WINDOW_SECONDS = 30

    private val transitions: Map<BroadcastStatus, Map<BroadcastEvent, BroadcastStatus>> = mapOf(
        BroadcastStatus.DRAFT to mapOf(
            BroadcastEvent.SCHEDULE to BroadcastStatus.SCHEDULED,
            BroadcastEvent.ARM to BroadcastStatus.WAITING,
            BroadcastEvent.CANCEL to BroadcastStatus.CANCELLED
        ),
        BroadcastStatus.SCHEDULED to mapOf(
            BroadcastEvent.ARM to BroadcastStatus.WAITING,
            BroadcastEvent.CANCEL to BroadcastStatus.CANCELLED
        ),
        BroadcastStatus.WAITING to mapOf(
            BroadcastEvent.CONNECT to BroadcastStatus.CONNECTING,
            BroadcastEvent.CANCEL to BroadcastStatus.CANCELLED,
            BroadcastEvent.FAIL to BroadcastStatus.FAILED
        ),
        BroadcastStatus.CONNECTING to mapOf(
            BroadcastEvent.CONNECTED to BroadcastStatus.LIVE,
            BroadcastEvent.FAIL to BroadcastStatus.FAILED,
            BroadcastEvent.CANCEL to BroadcastStatus.CANCELLED
        ),
        BroadcastStatus.LIVE to mapOf(
            BroadcastEvent.CONNECTION_LOST to BroadcastStatus.RECONNECTING,
            BroadcastEvent.STOP to BroadcastStatus.ENDED,
            BroadcastEvent.FAIL to BroadcastStatus.FAILED
        ),
        BroadcastStatus.RECONNECTING to mapOf(
            BroadcastEvent.RECONNECTED to BroadcastStatus.LIVE,
            BroadcastEvent.STOP to BroadcastStatus.ENDED,
            BroadcastEvent.FAIL to BroadcastStatus.FAILED
        ),
        BroadcastStatus.ENDED to emptyMap(),
        BroadcastStatus.FAILED to emptyMap(),
        BroadcastStatus.CANCELLED to emptyMap()
    )

    fun next(current: BroadcastStatus, event: BroadcastEvent): BroadcastStatus? =
        transitions[current]?.get(event)

    fun canTransition(current: BroadcastStatus, event: BroadcastEvent): Boolean =
        next(current, event) != null

    /** Applique un événement ; renvoie l'état courant si la transition est interdite. */
    fun apply(current: BroadcastStatus, event: BroadcastEvent): BroadcastStatus =
        next(current, event) ?: current

    /**
     * Vrai si la coupure est encore réparable : au-delà de la fenêtre, la session doit être close
     * plutôt que maintenue ouverte indéfiniment.
     */
    fun canResume(disconnectedForSeconds: Long, windowSeconds: Int = RECONNECT_WINDOW_SECONDS): Boolean =
        disconnectedForSeconds in 0..windowSeconds.toLong()
}

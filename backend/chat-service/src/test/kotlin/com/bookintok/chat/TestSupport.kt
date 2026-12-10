package com.bookintok.chat

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import com.bookintok.chat.auth.TokenVerification
import com.bookintok.chat.exchange.AccessResult
import com.bookintok.chat.exchange.ExchangeAccess
import com.bookintok.chat.message.ChatMessage
import com.bookintok.chat.message.MessageRepository
import java.time.Instant
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicLong

object TestTokens {
    private val algorithm = Algorithm.HMAC256("test-secret")
    private const val ISSUER = "test-issuer"

    val verification = TokenVerification.Static(JWT.require(algorithm).withIssuer(ISSUER).build())

    fun forUser(uid: String, emailVerified: Boolean = true): String =
        JWT.create().withIssuer(ISSUER).withSubject(uid).withClaim("email_verified", emailVerified).sign(algorithm)
}

/** Exchanges as the API would describe them: id to (participants, open). [set] changes one later. */
class FakeExchangeAccess(exchanges: Map<Long, Pair<Set<String>, Boolean>>) : ExchangeAccess {
    private val state = java.util.concurrent.ConcurrentHashMap(
        exchanges.mapValues { (_, value) -> AccessResult.Allowed(value.second, value.first) },
    )

    fun set(exchangeId: Long, exchange: AccessResult.Allowed) {
        state[exchangeId] = exchange
    }

    override suspend fun check(exchangeId: Long, bearerToken: String): AccessResult {
        val uid = JWT.decode(bearerToken).subject
        val exchange = state[exchangeId] ?: return AccessResult.Denied
        return if (uid in exchange.participants) exchange else AccessResult.Denied
    }

    override suspend fun exchangeIdsOf(bearerToken: String): List<Long> {
        val uid = JWT.decode(bearerToken).subject
        return state.filterValues { uid in it.participants }.keys.toList()
    }
}

class InMemoryMessageRepository : MessageRepository {
    private val messages = CopyOnWriteArrayList<ChatMessage>()
    private val ids = AtomicLong()

    override suspend fun save(exchangeId: Long, senderUid: String, content: String, sentAt: Instant) =
        ChatMessage(ids.incrementAndGet().toString(), exchangeId, senderUid, content, sentAt).also { messages += it }

    override suspend fun history(exchangeId: Long, before: Instant?, limit: Int) = messages
        .filter { it.exchangeId == exchangeId && (before == null || it.sentAt < before) }
        .sortedByDescending { it.sentAt }
        .take(limit)

    override suspend fun find(id: String) = messages.firstOrNull { it.id == id }

    override suspend fun since(exchangeIds: Collection<Long>, after: Instant, limit: Int) = messages
        .filter { it.exchangeId in exchangeIds && it.sentAt > after }
        .sortedBy { it.sentAt }
        .take(limit)

    override suspend fun delete(id: String) {
        messages.removeIf { it.id == id }
    }

    override suspend fun deleteConversations(exchangeIds: Collection<Long>) {
        messages.removeIf { it.exchangeId in exchangeIds }
    }
}

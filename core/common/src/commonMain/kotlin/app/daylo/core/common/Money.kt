package app.daylo.core.common

import kotlin.jvm.JvmInline
import kotlin.math.abs

/**
 * An amount of money in piasters (1/100 of an Egyptian pound): EGP 12.50 is `Money(1250)`.
 * Money is never a Double, so sums never drift.
 */
@JvmInline
value class Money(val piasters: Long) : Comparable<Money> {
    operator fun plus(other: Money): Money = Money(piasters + other.piasters)
    operator fun minus(other: Money): Money = Money(piasters - other.piasters)
    operator fun times(factor: Int): Money = Money(piasters * factor)
    operator fun unaryMinus(): Money = Money(-piasters)
    override fun compareTo(other: Money): Int = piasters.compareTo(other.piasters)

    val isNegative: Boolean get() = piasters < 0

    /** Plain decimal text such as "12.50" or "-3.05", for formatters. Not for display. */
    fun toPlainString(): String {
        val absolute = abs(piasters)
        val text = "${absolute / 100}.${(absolute % 100).toString().padStart(2, '0')}"
        return if (piasters < 0) "-$text" else text
    }

    companion object {
        val Zero = Money(0)

        fun pounds(pounds: Long, piasters: Int = 0): Money {
            require(piasters in 0..99) { "piasters must be 0..99, was $piasters" }
            return Money(pounds * 100 + if (pounds < 0) -piasters else piasters)
        }
    }
}

fun Iterable<Money>.sum(): Money = fold(Money.Zero, Money::plus)

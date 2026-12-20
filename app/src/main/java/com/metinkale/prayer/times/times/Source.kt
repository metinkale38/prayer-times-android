package com.metinkale.prayer.times.times

import com.metinkale.prayer.R
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

@Serializable(with = SourceSerializer::class)
data class Source(val name: String, val fullName: String, val drawableId: Int? = null) {
    companion object {
        val Diyanet = Source("Diyanet", "Diyanet", R.drawable.ic_times_ditib)
        val IGMG = Source("IGMG", "IGMG", R.drawable.ic_times_igmg)
        val London = Source("London", "LondonPrayerTimes.com")
        val NVC = Source("NVC", "NamazVakti.com", R.drawable.ic_times_namazvakticom)
        val Semerkand = Source("Semerkand", "SemerkandTakvimi", R.drawable.ic_times_semerkand)
        val VaktijaEu = Source("VaktijaEu", "Vaktija.eu")
        val VaktijaBa = Source("VaktijaBa", "Vaktija.ba")
        val JAKIM = Source("JAKIM", "JAKIM e-Solat", R.drawable.ic_times_malaysia)
        val Calc = Source("Calc", "Calc")
        val CSV = Source("CSV", "CSV")

        private val known = listOf(Diyanet, IGMG, London, NVC, Semerkand, VaktijaEu, VaktijaBa, JAKIM, Calc, CSV)

        fun fromName(name: String): Source? =
            known.firstOrNull { it.name == name }
    }
}

object SourceSerializer : KSerializer<Source> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("Source", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: Source) {
        encoder.encodeString(value.name)
    }

    override fun deserialize(decoder: Decoder): Source {
        val name = decoder.decodeString()
        return Source.fromName(name) ?: throw SerializationException("Unknown provider: $name")
    }
}
